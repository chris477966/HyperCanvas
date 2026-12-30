package io.github.chris477966.hypercanvas;

import android.graphics.*;
import android.util.LruCache;
import java.io.*;

/** Single-threaded renderer shared by the preview and wallpaper service. */
final class Renderer implements Closeable {
    final Scene scene;
    float phase,sleep;
    float value(Scene.Layer layer,String key,float base,long ms,float home){
        return layer.blended(key,base,ms,home,sleep);
    }
    final java.util.Map<Scene.Layer,LinearGradient> gradients=new java.util.IdentityHashMap<>();
    final Matrix matrix=new Matrix();
    static int channel(float n){return Math.round(255*Math.min(1,Math.max(0,n)));}
    void gradient(Canvas c,Scene.Layer l,float w,float h,float alpha){
        LinearGradient shader=gradients.get(l);
        if(shader==null){
            int[] colors=new int[l.colors.children.size()];
            for(int i=0;i<colors.length;i++){
                Scene.Node n=l.colors.children.get(i);
                float[] rgb=Scene.tuple(n.get("value"),0,0,0);
                colors[i]=Color.argb(channel(n.number("opacity",1)),channel(rgb[0]),channel(rgb[1]),channel(rgb[2]));
            }
            float[] a=Scene.tuple(l.props.get("startPoint"),.5f,0);
            float[] b=Scene.tuple(l.props.get("endPoint"),.5f,1);
            shader=new LinearGradient(a[0],a[1],b[0],b[1],colors,null,Shader.TileMode.CLAMP);
            gradients.put(l,shader);
        }
        matrix.setScale(w,h);
        shader.setLocalMatrix(matrix);
        paint.setAlpha(channel(alpha));
        paint.setShader(shader);
        c.drawRect(0,0,w,h,paint);
        paint.setShader(null);
    }
    final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG|Paint.ANTI_ALIAS_FLAG);
    final boolean highResolution=Runtime.getRuntime().maxMemory()>=256L*1024*1024;
    final LruCache<String,Bitmap> cache=new LruCache<String,Bitmap>((highResolution?40:24)*1024*1024){
        protected int sizeOf(String key,Bitmap b){return b.getAllocationByteCount();}
    };
    static boolean night(android.content.Context c){
        return (c.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
            ==android.content.res.Configuration.UI_MODE_NIGHT_YES;
    }
    Renderer(File file)throws Exception{this(file,false);}
    Renderer(File file,boolean dark)throws Exception{scene=new Scene(file,dark);}
    final Paint composite=new Paint();
    int particles,remaining;
    final Path outline=new Path();
    final ColorFilter negative=new ColorMatrixColorFilter(new float[]{
        -1,0,0,0,255, 0,-1,0,0,255, 0,0,-1,0,255, 0,0,0,1,0});
    void children(Canvas c,Scene.Layer l,long ms,float alpha,float w,float h,boolean bottomUp)throws IOException{
        Scene.Copies copies=l.copies;
        int count=copies==null?1:copies.count;
        for(int i=0;i<count&&remaining>0;i++){
            if(i>0){
                remaining--;
                for(float[] step:copies.steps){
                    switch((int)step[0]){
                        case 0:c.translate(step[1],step[2]);break;
                        case 1:c.rotate(step[1]);break;
                        case 2:c.scale(step[1],step[2]);break;
                    }
                }
            }
            long time=i==0?ms:ms-Math.round(i*1000.0*copies.delay);
            float opacity=i==0?alpha:alpha*Math.max(0,Math.min(1,1+i*copies.alphaStep));
            if(opacity<=0)break;
            for(Scene.Layer child:l.children){
                if(remaining<=0)return;
                layer(c,child,time,opacity,w,h,false,bottomUp);
            }
        }
    }
    static BlendMode mode(String key){
        switch(key){
            case "sourceIn":return BlendMode.SRC_IN;
            case "destOut":case "destinationOut":return BlendMode.DST_OUT;
            case "sourceOut":return BlendMode.SRC_OUT;
            case "destIn":case "destinationIn":return BlendMode.DST_IN;
            case "multiplyBlendMode":return BlendMode.MULTIPLY;
            case "screenBlendMode":return BlendMode.SCREEN;
            default:return null;
        }
    }
    void emit(Canvas c,Scene.Layer l,long ms,float alpha,boolean bottomUp)throws IOException{
        double seconds=ms*.001*l.props.number("speed",1);
        for(Scene.Cell cell:l.cells){
            if(particles<=0)return;
            Bitmap b=texture(cell.image);
            long last=(long)Math.floor(seconds*cell.rate);
            int count=Math.min(128,(int)Math.ceil(cell.life*cell.rate));
            paint.setAlpha(channel(alpha));
            for(int i=0;i<count&&particles>0;i++,particles--){
                long id=last-i;
                float age=(float)(seconds-id/(double)cell.rate);
                if(age<0||age>=cell.life)continue;
                int seed=(int)(id*0x9e3779b9L)^cell.image.hashCode();
                seed=(seed^(seed>>>16))*0x45d9f3b;
                double angle=cell.angle+cell.spread*(seed/4294967296.0);
                float x=cell.x+age*((float)Math.cos(angle)*cell.speed+cell.ax*age*.5f);
                float y=cell.y+age*((float)Math.sin(angle)*cell.speed+cell.ay*age*.5f);
                int save=c.save();
                c.translate(x,y);c.rotate((float)Math.toDegrees(cell.rotation+age*cell.spin));
                c.scale(cell.scale,bottomUp?-cell.scale:cell.scale);
                c.drawBitmap(b,-b.getWidth()*.5f,-b.getHeight()*.5f,paint);
                c.restoreToCount(save);
            }
        }
    }
    public void close()throws IOException{cache.evictAll();scene.close();}

    Bitmap texture(String path)throws IOException{
        Bitmap b=cache.get(path);
        if(b!=null)return b;
        BitmapFactory.Options o=new BitmapFactory.Options();
        o.inJustDecodeBounds=true;
        try(InputStream in=scene.openImage(path)){
            BitmapFactory.decodeStream(in,null,o);
        }
        if(o.outWidth<=0||o.outHeight<=0||Math.max(o.outWidth,o.outHeight)>8192)
            throw new IOException("无法识别图片，或图片长边超过 8192 像素");
        o.inJustDecodeBounds=false;
        o.inSampleSize=1;
        int budget=highResolution?6000000:3000000;
        // Keep many simultaneous textures resident instead of decoding them every frame.
        if(scene.assets.size()>12)budget=Math.min(budget,cache.maxSize()/4/scene.assets.size());
        while((long)o.outWidth*o.outHeight/o.inSampleSize/o.inSampleSize>budget)o.inSampleSize*=2;
        try(InputStream in=scene.openImage(path)){
            b=BitmapFactory.decodeStream(in,null,o);
        }
        if(b==null)throw new IOException("图片解码失败");
        android.util.Log.d("HyperCanvas","texture "+b.getWidth()+"x"+b.getHeight());
        cache.put(path,b);
        return b;
    }
    Bitmap preview(long ms)throws IOException{
        Bitmap b=Bitmap.createBitmap(360,756,Bitmap.Config.ARGB_8888);
        phase=scene.previewAt(ms);
        draw(new Canvas(b),ms);
        return b;
    }
    void draw(Canvas canvas,long ms)throws IOException{
        draw(canvas,ms,canvas.getWidth(),canvas.getHeight());
    }
    // A preview View shares its parent window canvas, unlike a wallpaper Surface.
    void draw(Canvas canvas,long ms,int width,int height)throws IOException{
        particles=1024;remaining=8192;
        canvas.drawColor(Color.BLACK);
        for(Scene.Layer l:scene.roots){
            float w=l.bounds[2],h=l.bounds[3];
            if(w<=0||h<=0){
                String path=l.imageAt(ms);
                if(path==null)continue;
                Bitmap b=texture(path);
                w=b.getWidth();h=b.getHeight();
            }
            int save=canvas.save();
            float scale=Math.max(width/w,height/h);
            canvas.translate((width-w*scale)/2,(height-h*scale)/2);
            canvas.scale(scale,scale);
            boolean bottomUp=l.bottomUp();
            if(bottomUp){
                canvas.translate(0,h);
                canvas.scale(1,-1);
            }
            layer(canvas,l,ms,1,w,h,true,bottomUp);
            canvas.restoreToCount(save);
        }
    }
    void layer(Canvas c,Scene.Layer l,long ms,float parent,float width,float height,boolean root,boolean bottomUp)throws IOException{
        if(--remaining<0)return;
        float alpha=parent*Math.min(1,value(l,"opacity",1,ms,phase>=0&&(l.enter!=null||l.exit!=null)?l.alphaPhase:phase));
        if(alpha<=0||value(l,"hidden",l.props.flag("hidden")?1:0,ms,phase)>=.5f)return;
        float w=value(l,"bounds.size.width",l.bounds[2]>0?l.bounds[2]:width,ms,phase);
        float h=value(l,"bounds.size.height",l.bounds[3]>0?l.bounds[3]:height,ms,phase);
        int save=c.save();
        BlendMode blend=mode(l.blend);
        if(blend!=null||l.isolate||l.invert){
            composite.setColorFilter(l.invert?negative:null);
            composite.setBlendMode(blend);
            composite.setAlpha(channel(alpha));
            c.saveLayer(null,composite);
            alpha=1;
        }
        float ax=l.anchor[0]*w,ay=l.anchor[1]*h;
        c.translate(value(l,"position.x",root?ax:l.pos[0],ms,phase),value(l,"position.y",root?ay:l.pos[1],ms,phase));
        c.translate(l.dx,l.dy);
        c.rotate((float)Math.toDegrees(value(l,"transform.rotation.z",l.at("transform.rotation",0,ms),ms,phase)));
        float scale=value(l,"transform.scale.xy",l.at("transform.scale",1,ms),ms,phase);
        c.scale(scale*l.at("transform.scale.x",1,ms),scale*l.at("transform.scale.y",1,ms));
        c.translate(-ax,-ay);
        float radius=Math.max(0,Math.min(Math.min(w,h)*.5f,value(l,"cornerRadius",0,ms,phase)));
        float border=value(l,"borderWidth",0,ms,phase);
        if(l.props.flag("masksToBounds")){
            if(radius>0){
                outline.rewind();
                outline.addRoundRect(0,0,w,h,radius,radius,Path.Direction.CW);
                c.clipPath(outline);
            }else c.clipRect(0,0,w,h);
        }
        float[] bg=l.background;
        if(sleep>0 && l.sleepColor!=null){
            float[] mixed=new float[4];
            for(int i=0;i<4;i++){
                float base=bg==null?0:bg[i];
                mixed[i]=base+(l.sleepColor[i]-base)*sleep;
            }
            bg=mixed;
        }
        if(bg!=null && w>0 && h>0){
            paint.setColor(Color.argb(channel(alpha*bg[3]),channel(bg[0]),channel(bg[1]),channel(bg[2])));
            if(radius>0)c.drawRoundRect(0,0,w,h,radius,radius,paint);
            else c.drawRect(0,0,w,h,paint);
            paint.setColor(Color.WHITE);
        }
        if(l.colors!=null&&w>0&&h>0)gradient(c,l,w,h,alpha);
        String src=l.imageAt(ms);
        if(src!=null && w>0 && h>0 && !c.quickReject(0,0,w,h,Canvas.EdgeType.AA)){
            paint.setAlpha(Math.round(255*alpha));
            // Reverse only the image scan direction, preserving the layer transform.
            int imageSave=c.save();
            if(bottomUp){
                c.translate(0,h);
                c.scale(1,-1);
            }
            c.drawBitmap(texture(src),null,new RectF(0,0,w,h),paint);
            c.restoreToCount(imageSave);
        }
        int content=c.save();
        c.translate(-l.bounds[0],-l.bounds[1]);
        if(!l.cells.isEmpty())emit(c,l,ms,alpha,bottomUp);
        if(!l.children.isEmpty())children(c,l,ms,alpha,w,h,bottomUp);
        c.restoreToCount(content);
        // CALayer borders cover the inside of the bounds, above the sublayers.
        if(border>0&&w>0&&h>0){
            float[] color=l.border;
            paint.setColor(Color.argb(channel(alpha*color[3]),channel(color[0]),channel(color[1]),channel(color[2])));
            outline.rewind();
            outline.addRoundRect(0,0,w,h,radius,radius,Path.Direction.CW);
            if(2*border<Math.min(w,h)){
                float inner=Math.max(0,radius-border);
                outline.addRoundRect(border,border,w-border,h-border,inner,inner,Path.Direction.CCW);
            }
            c.drawPath(outline,paint);
            paint.setColor(Color.WHITE);
        }
        c.restoreToCount(save);
    }
}

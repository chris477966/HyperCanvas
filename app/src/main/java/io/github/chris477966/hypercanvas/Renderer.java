package io.github.chris477966.hypercanvas;

import android.graphics.*;
import android.util.LruCache;
import java.io.*;

/** Single-threaded renderer shared by the preview and wallpaper service. */
final class Renderer implements Closeable {
    final Scene scene;
    float phase;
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
    final LruCache<String,Bitmap> cache=new LruCache<String,Bitmap>(24*1024*1024){
        protected int sizeOf(String key,Bitmap b){return b.getAllocationByteCount();}
    };
    Renderer(File file)throws Exception{scene=new Scene(file);}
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
        while((long)o.outWidth*o.outHeight/o.inSampleSize/o.inSampleSize>3000000)o.inSampleSize*=2;
        try(InputStream in=scene.openImage(path)){
            b=BitmapFactory.decodeStream(in,null,o);
        }
        if(b==null)throw new IOException("图片解码失败");
        cache.put(path,b);
        return b;
    }
    Bitmap preview(long ms)throws IOException{
        Bitmap b=Bitmap.createBitmap(360,756,Bitmap.Config.ARGB_8888);
        phase=Scene.previewPhase(ms);
        draw(new Canvas(b),ms);
        return b;
    }
    void draw(Canvas canvas,long ms)throws IOException{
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
            float scale=Math.max(canvas.getWidth()/w,canvas.getHeight()/h);
            canvas.translate((canvas.getWidth()-w*scale)/2,(canvas.getHeight()-h*scale)/2);
            canvas.scale(scale,scale);
            layer(canvas,l,ms,1,w,h,true);
            canvas.restoreToCount(save);
        }
    }
    void layer(Canvas c,Scene.Layer l,long ms,float parent,float width,float height,boolean root)throws IOException{
        float alpha=parent*Math.min(1,l.pose("opacity",1,ms,phase));
        if(alpha<=0||l.at("hidden",l.props.flag("hidden")?1:0,ms)>0)return;
        float w=l.pose("bounds.size.width",l.bounds[2]>0?l.bounds[2]:width,ms,phase);
        float h=l.pose("bounds.size.height",l.bounds[3]>0?l.bounds[3]:height,ms,phase);
        int save=c.save();
        float ax=l.anchor[0]*w,ay=l.anchor[1]*h;
        c.translate(l.pose("position.x",root?ax:l.pos[0],ms,phase),l.pose("position.y",root?ay:l.pos[1],ms,phase));
        c.rotate((float)Math.toDegrees(l.at("transform.rotation.z",l.at("transform.rotation",0,ms),ms)));
        float scale=l.at("transform.scale.xy",l.at("transform.scale",1,ms),ms);
        c.scale(scale*l.at("transform.scale.x",1,ms),scale*l.at("transform.scale.y",1,ms));
        c.translate(-ax,-ay);
        if(l.props.flag("masksToBounds"))c.clipRect(0,0,w,h);
        if(l.colors!=null&&w>0&&h>0)gradient(c,l,w,h,alpha);
        String src=l.imageAt(ms);
        if(src!=null && w>0 && h>0 && !c.quickReject(0,0,w,h,Canvas.EdgeType.AA)){
            paint.setAlpha(Math.round(255*alpha));
            c.drawBitmap(texture(src),null,new RectF(0,0,w,h),paint);
        }
        c.translate(-l.bounds[0],-l.bounds[1]);
        for(Scene.Layer child:l.children)layer(c,child,ms,alpha,w,h,false);
        c.restoreToCount(save);
    }
}

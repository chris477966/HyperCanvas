package io.github.chris477966.hypercanvas;

import android.graphics.*;
import android.util.LruCache;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/** One renderer owns a resident set and a separate, bounded frame window. */
final class Textures implements Closeable {
    static final int MB=1024*1024;
    static final class Tile {
        final Bitmap bitmap;
        final float left,top,right,bottom;
        final int width,height;
        Tile(Bitmap b,int x,int y,int w,int h){
            bitmap=b;width=w;height=h;
            left=x/(float)w;top=y/(float)h;
            right=(x+b.getWidth())/(float)w;bottom=(y+b.getHeight())/(float)h;
        }
        Tile(Bitmap b,Tile original){
            bitmap=b;width=original.width;height=original.height;
            left=original.left;top=original.top;right=original.right;bottom=original.bottom;
        }
        int bytes(){return bitmap.getAllocationByteCount();}
    }
    static final class Pool extends LruCache<String,Tile>{
        Pool(int bytes){super(bytes);}
        protected int sizeOf(String key,Tile t){return t.bytes();}
    }
    final Scene scene;
    final Pool still,frames;
    final Set<String> sequence=new HashSet<>(),particles=new HashSet<>();
    final Map<Scene.Layer,Track> streams=new IdentityHashMap<>();
    final Map<Scene.Layer,Tile> last=new IdentityHashMap<>();
    final Set<String> pending=ConcurrentHashMap.newKeySet();
    final ThreadPoolExecutor workers=new ThreadPoolExecutor(3,3,5,TimeUnit.SECONDS,
        new ArrayBlockingQueue<>(16),r->new Thread(r,"HC-FrameDecode"));
    final AtomicInteger decoded=new AtomicInteger();
    final int framePixels,staticPixels;
    volatile boolean closed;
    int misses,cropped,fullSize,staticReads;
    final Set<String> bad=ConcurrentHashMap.newKeySet();
    final RectF dest=new RectF();
    final int[] rows=new int[65536];

    Textures(Scene scene){
        this.scene=scene;
        ArrayDeque<Scene.Layer> queue=new ArrayDeque<>(scene.roots);
        while(!queue.isEmpty()){
            Scene.Layer l=queue.remove();queue.addAll(l.children);
            for(Scene.Cell cell:l.cells)particles.add(cell.image);
            for(Track t:l.animations)if(!t.images.isEmpty()){
                sequence.addAll(t.images);streams.put(l,t);
            }
        }
        // Limit sustained pixel churn for concurrent movies, not the total frame count.
        double rate=0;
        for(Track t:streams.values())
            rate+=Math.min(120,t.images.size()*Math.abs(t.spec.number("speed",1))/t.duration);
        int heap=(int)(Runtime.getRuntime().maxMemory()/MB);
        int budget=Math.max(12,Math.min(104,heap*3/8));
        int moving=streams.isEmpty()?0:Math.min(budget*11/24,Math.max(10,streams.size()*9));
        still=new Pool((budget-moving)*MB);
        frames=new Pool(Math.max(1,moving*MB));
        int perFrame=(int)((heap>=256?60000000:30000000)/Math.max(1,rate));
        framePixels=Math.max(4096,Math.min(perFrame,frames.maxSize()/4/Math.max(1,streams.size())/2));
        staticPixels=Math.min(heap>=256?6000000:3000000,still.maxSize()/8);
        workers.allowCoreThreadTimeOut(true);
    }

    // Some packs animate by toggling full-canvas PNG layers instead of contents.
    // Warm these on the loader thread, before the first timed frame.
    void prepare()throws IOException{
        ArrayDeque<Scene.Layer> queue=new ArrayDeque<>(scene.roots);
        int count=0;
        while(!queue.isEmpty()&&count<64){
            Scene.Layer l=queue.remove();queue.addAll(l.children);
            if(l.image==null||sequence.contains(l.image))continue;
            if(!l.lock.containsKey("opacity")&&!l.home.containsKey("opacity")&&
               !l.sleep.containsKey("opacity")&&l.animations.stream().noneMatch(t->t.key.equals("opacity")))continue;
            get(l.image);count++;
        }
    }
    // Keep one transparent texel along each edge so linear filtering cannot smear the cut.
    Tile crop(Bitmap b){
        int w=b.getWidth(),h=b.getHeight();
        if(!b.hasAlpha()||w*h<65536)return new Tile(b,0,0,w,h);
        int left=w,right=-1,top=h,bottom=-1;
        for(int y=0;y<h;){
            int n=Math.min(rows.length/w,h-y);
            b.getPixels(rows,0,w,0,y,w,n);
            for(int i=0;i<n;i++){
                int start=i*w,end=start+w,x=start;
                while(x<end&&(rows[x]>>>24)==0)x++;
                if(x==end)continue;
                left=Math.min(left,x-start);
                int j=end-1;
                while(j>x&&(rows[j]>>>24)==0)j--;
                right=Math.max(right,j-start);top=Math.min(top,y+i);bottom=y+i;
            }
            y+=n;
        }
        if(right<0){left=top=right=bottom=0;}
        left=Math.max(0,left-1);top=Math.max(0,top-1);
        int cw=Math.min(w,right+2)-left,ch=Math.min(h,bottom+2)-top;
        if(cw*ch>w*h*.9f)return new Tile(b,0,0,w,h);
        Bitmap part=Bitmap.createBitmap(b,left,top,cw,ch);
        b.recycle();cropped++;
        return new Tile(part,left,top,w,h);
    }
    Tile decode(String path,boolean stream)throws IOException{
        BitmapFactory.Options o=new BitmapFactory.Options();
        o.inJustDecodeBounds=true;
        try(InputStream in=scene.openImage(path)){BitmapFactory.decodeStream(in,null,o);}
        int w=o.outWidth,h=o.outHeight;
        if(w<=0||h<=0||Math.max(w,h)>8192)throw new IOException("图片尺寸无效");
        int pixels=stream?framePixels:staticPixels;
        o.inJustDecodeBounds=false;o.inSampleSize=1;
        while((long)w*h/o.inSampleSize/o.inSampleSize>pixels)o.inSampleSize*=2;
        for(int attempt=0;attempt<3;attempt++){
            try(InputStream in=scene.openImage(path)){
                Bitmap b=BitmapFactory.decodeStream(in,null,o);
                if(b==null)throw new IOException("图片解码失败");
                decoded.incrementAndGet();
                if(!stream){staticReads++;if(o.inSampleSize==1)fullSize++;}
                if(stream||particles.contains(path))return new Tile(b,0,0,b.getWidth(),b.getHeight());
                return crop(b);
            }catch(OutOfMemoryError pressure){
                o.inSampleSize*=2;
            }
        }
        throw new IOException("图片内存不足");
    }
    // Only shrink if the cropped working set actually exceeds its byte limit.
    void retain(String path,Tile tile){
        while(still.size()+tile.bytes()>still.maxSize()){
            String largest=null;
            Tile big=tile;
            for(Map.Entry<String,Tile> e:still.snapshot().entrySet()){
                if(e.getValue().bytes()>big.bytes()&&!particles.contains(e.getKey())){
                    largest=e.getKey();big=e.getValue();
                }
            }
            Bitmap b=big.bitmap;
            if(big.bytes()<4096)break;
            Tile reduced;
            try{
                reduced=new Tile(Bitmap.createScaledBitmap(b,Math.max(1,b.getWidth()/2),
                    Math.max(1,b.getHeight()/2),true),big);
            }catch(OutOfMemoryError pressure){
                still.trimToSize(still.maxSize()/2);break;
            }
            if(largest==null)tile=reduced;
            else still.put(largest,reduced);
        }
        still.put(path,tile);
    }
    Tile get(String path)throws IOException{
        boolean stream=sequence.contains(path);
        Pool pool=stream?frames:still;
        Tile t=pool.get(path);
        if(t==null){
            t=decode(path,stream);
            if(stream)frames.put(path,t);
            else{retain(path,t);Tile kept=still.get(path);if(kept!=null)t=kept;}
        }
        return t;
    }
    void request(String path){
        if(closed||bad.contains(path)||frames.get(path)!=null||!pending.add(path))return;
        try{
            workers.execute(()->{
                try{
                    if(closed||frames.get(path)!=null)return;
                    Tile t=decode(path,true);
                    if(!closed)frames.put(path,t);
                }catch(IOException|RuntimeException ignored){
                    bad.add(path);
                }finally{pending.remove(path);}
            });
        }catch(RejectedExecutionException full){pending.remove(path);}
    }
    Tile frame(Scene.Layer layer,String path,long ms)throws IOException{
        Track t=streams.get(layer);
        if(t==null||!sequence.contains(path)||t.images.size()<=3)return get(path);
        Tile tile=frames.get(path);
        Tile previous=last.get(layer);
        if(tile==null&&previous!=null){
            // Pin at most one ready image per stream even after its LRU entry expires.
            // Waiting here would stall the entire wallpaper for a single late layer.
            misses++;request(path);tile=previous;
        }else{
            if(tile==null)tile=get(path);
            last.put(layer,tile);
        }
        long step=Math.max(1,Math.round(1000*t.duration/t.images.size()/Math.max(.01f,Math.abs(t.spec.number("speed",1)))));
        int ahead=Math.min(4,Math.max(1,frames.maxSize()/4/framePixels/streams.size()-1));
        // Additional headroom when power-of-two sampling yields smaller frames.
        if(streams.size()<=6&&tile.bytes()*5L*streams.size()<=frames.maxSize())ahead=4;
        for(int i=1;i<=ahead;i++){
            String next=layer.imageAt(ms+i*step);
            if(next!=null&&!next.equals(path)&&sequence.contains(next))request(next);
        }
        return tile;
    }
    void draw(Canvas c,Scene.Layer l,String path,long ms,float w,float h,Paint paint)throws IOException{
        Tile t=frame(l,path,ms);
        dest.set(w*t.left,h*t.top,w*t.right,h*t.bottom);
        c.drawBitmap(t.bitmap,null,dest,paint);
    }
    public void close(){
        closed=true;workers.shutdownNow();pending.clear();last.clear();
        frames.evictAll();still.evictAll();
    }
}

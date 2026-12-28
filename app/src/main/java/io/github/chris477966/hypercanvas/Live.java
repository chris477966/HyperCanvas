package io.github.chris477966.hypercanvas;

import android.graphics.*;
import android.os.*;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;
import java.io.*;

public class Live extends WallpaperService {
    static Bitmap decode(Scene scene,int index)throws IOException{
        byte[] data=scene.frame(index);
        BitmapFactory.Options o=new BitmapFactory.Options();
        o.inJustDecodeBounds=true;
        BitmapFactory.decodeByteArray(data,0,data.length,o);
        if(o.outWidth<=0 || o.outHeight<=0 || Math.max(o.outWidth,o.outHeight)>8192)
            throw new IOException("不支持的图片尺寸或格式");
        o.inJustDecodeBounds=false;
        o.inSampleSize=1; while((long)o.outWidth*o.outHeight/o.inSampleSize/o.inSampleSize>3000000) o.inSampleSize*=2;
        Bitmap b=BitmapFactory.decodeByteArray(data,0,data.length,o);
        if(b==null) throw new IOException("图片解码失败");
        return b;
    }
    @Override public Engine onCreateEngine(){return new Player();}
    class Player extends Engine implements Runnable {
        final HandlerThread thread=new HandlerThread("Frames");
        final Handler handler;
        final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
        volatile boolean visible,ready;
        Scene scene;
        long epoch;
        Player(){thread.start();handler=new Handler(thread.getLooper());}
        void schedule(){
            handler.removeCallbacks(this);
            if(visible && ready) handler.post(this);
            else handler.post(this::release);
        }
        public void onVisibilityChanged(boolean v){visible=v;schedule();}
        public void onSurfaceCreated(SurfaceHolder h){ready=true;schedule();}
        public void onSurfaceDestroyed(SurfaceHolder h){ready=false;schedule();}
        void release(){
            if(scene!=null) try{scene.close();}catch(IOException ignored){}
            scene=null;
        }
        public void onDestroy(){
            ready=false;handler.removeCallbacks(this);handler.post(this::release);
            thread.quitSafely();super.onDestroy();
        }
        public void run(){
            if(!visible || !ready)return;
            long now=SystemClock.uptimeMillis();
            try{
                if(scene==null){
                    scene=new Scene(new File(getFilesDir(),"current.zip"));
                    epoch=now;
                }
                Bitmap b=decode(scene,scene.index(now-epoch));
                SurfaceHolder h=getSurfaceHolder();
                try{
                    Canvas c=h.lockCanvas();
                    if(c!=null)try{
                        c.drawColor(Color.BLACK);
                        float s=Math.max((float)c.getWidth()/b.getWidth(),(float)c.getHeight()/b.getHeight());
                        float x=(c.getWidth()-b.getWidth()*s)/2,y=(c.getHeight()-b.getHeight()*s)/2;
                        c.drawBitmap(b,null,new RectF(x,y,c.getWidth()-x,c.getHeight()-y),paint);
                    }finally{h.unlockCanvasAndPost(c);}
                }finally{b.recycle();}
                handler.removeCallbacks(this);
                if(ready && visible)handler.postAtTime(this,now+Math.max(33,Math.round(scene.seconds*1000/scene.frames.size())));
            }catch(Exception ex){android.util.Log.w("HyperCanvas","Playback stopped",ex);release();}
        }
    }
}

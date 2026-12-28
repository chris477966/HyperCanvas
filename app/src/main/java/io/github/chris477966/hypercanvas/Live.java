package io.github.chris477966.hypercanvas;

import android.graphics.*;
import android.os.*;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;
import java.io.*;

public class Live extends WallpaperService {
    @Override public Engine onCreateEngine(){return new Player();}
    class Player extends Engine implements Runnable {
        final HandlerThread thread=new HandlerThread("Frames");
        final Handler handler;

        volatile boolean visible,ready;
        Renderer scene;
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
                    scene=new Renderer(new File(getFilesDir(),"current.zip"));
                    epoch=now;
                }
                SurfaceHolder h=getSurfaceHolder();
                Canvas c=h.lockCanvas();
                if(c!=null)try{
                    scene.draw(c,now-epoch);
                }finally{h.unlockCanvasAndPost(c);}
                handler.removeCallbacks(this);
                if(ready && visible)handler.postAtTime(this,now+scene.scene.interval);
            }catch(Exception ex){android.util.Log.w("HyperCanvas","Playback stopped",ex);release();}
        }
    }
}

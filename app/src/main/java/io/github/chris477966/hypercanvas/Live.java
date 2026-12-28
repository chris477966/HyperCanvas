package io.github.chris477966.hypercanvas;

import android.graphics.*;
import android.content.*;
import android.os.*;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;
import android.view.Choreographer;
import java.io.*;

public class Live extends WallpaperService {
    @Override public Engine onCreateEngine(){return new Player();}
    class Player extends Engine implements Runnable {
        final HandlerThread thread=new HandlerThread("Frames");
        final Handler handler;

        volatile boolean visible,ready;
        Renderer scene;
        long epoch;
        long lastPoll,changeAt;
        float from,target;
        boolean initialized,screenOff,wakePending,software;
        long inode=-1,lastFrameNs,reportAt;
        int frames;
        float requestedRate=-1;
        void requestRate(float rate){
            if(Build.VERSION.SDK_INT<30 || requestedRate==rate)return;
            android.view.Surface surface=getSurfaceHolder().getSurface();
            if(!surface.isValid())return;
            try{
                surface.setFrameRate(rate,android.view.Surface.FRAME_RATE_COMPATIBILITY_DEFAULT);
                requestedRate=rate;
            }catch(IllegalStateException|IllegalArgumentException ignored){
                requestedRate=-1;
            }
        }
        final PowerManager power=getSystemService(PowerManager.class);
        Choreographer clock;
        final Choreographer.FrameCallback tick=this::frame;
        void frame(long nanos){
            if(!visible||!ready||screenOff)return;
            if(nanos-lastFrameNs<8000000L){clock.postFrameCallback(tick);return;}
            lastFrameNs=nanos;
            run();
        }
        final android.app.KeyguardManager keyguard=getSystemService(android.app.KeyguardManager.class);
        void syncPose(long now){
            if(!scene.scene.hasUnlock)return;
            if(isPreview()){
                scene.phase=scene.scene.previewAt(now-epoch);
                initialized=false;
                return;
            }
            if(wakePending||!initialized||now-lastPoll>=80){
                lastPoll=now;
                float next=keyguard!=null&&keyguard.isKeyguardLocked()?0:1;
                if(!initialized){
                    from=target=next;initialized=true;
                    for(Scene.Layer l:scene.scene.fades)l.alphaFrom=next;
                }else if(wakePending||next!=target){
                    from=scene.phase;target=next;changeAt=now;
                    if((getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE)!=0)
                        android.util.Log.d("HyperCanvas","transition "+from+" -> "+next);
                    for(Scene.Layer l:scene.scene.fades)l.alphaFrom=l.alphaPhase;
                }
            }
            wakePending=false;
            for(Scene.Layer l:scene.scene.fades)l.fade(target==1,now-changeAt,l.alphaFrom);
            scene.phase=from+(target-from)*Scene.ease((now-changeAt)/900f);
        }
        // Freeze the last posted pose. Start the reverse transition on the
        // first visible wake frame, never against elapsed time spent asleep.
        final BroadcastReceiver screen=new BroadcastReceiver(){
            public void onReceive(Context context,Intent intent){
                String action=intent.getAction();
                handler.post(()->{
                    lastPoll=-100;
                    screenOff=Intent.ACTION_SCREEN_OFF.equals(action);
                    if(screenOff)wakePending=true;
                    reschedule();
                });
            }
        };
        Player(){
            thread.start();
            handler=new Handler(thread.getLooper());
            handler.post(()->clock=Choreographer.getInstance());
        }
        @Override public void onCreate(SurfaceHolder holder){
            super.onCreate(holder);
            IntentFilter filter=new IntentFilter(Intent.ACTION_SCREEN_OFF);
            filter.addAction(Intent.ACTION_SCREEN_ON);
            filter.addAction(Intent.ACTION_USER_PRESENT);
            registerReceiver(screen,filter);
        }
        void reschedule(){
            handler.removeCallbacks(this);
            clock.removeFrameCallback(tick);
            if(!ready){requestedRate=-1;return;}
            if(!visible||screenOff){requestRate(0);return;}
            lastPoll=-100;
            reportAt=SystemClock.uptimeMillis();
            frames=0;
            clock.postFrameCallback(tick);
        }
        void schedule(){
            handler.post(()->{
                if(!ready || (!visible && isPreview()))release();
                if(ready && visible && scene!=null){
                    try{
                        if(inode!=android.system.Os.stat(new File(getFilesDir(),"current.zip").getPath()).st_ino)release();
                    }catch(android.system.ErrnoException missing){release();}
                }
                reschedule();
            });
        }
        public void onVisibilityChanged(boolean v){visible=v;schedule();}
        public void onSurfaceCreated(SurfaceHolder h){ready=true;schedule();}
        public void onSurfaceDestroyed(SurfaceHolder h){ready=false;schedule();}
        void release(){
            if(scene!=null) try{scene.close();}catch(IOException ignored){}
            scene=null;initialized=false;
        }
        public void onDestroy(){
            unregisterReceiver(screen);
            ready=false;handler.post(()->{reschedule();release();});
            thread.quitSafely();super.onDestroy();
        }
        public void run(){
            if(!visible || !ready || screenOff)return;
            if(!power.isInteractive()){wakePending=true;screenOff=true;return;}
            long now=SystemClock.uptimeMillis();
            try{
                if(scene==null){
                    File file=new File(getFilesDir(),"current.zip");
                    inode=android.system.Os.stat(file.getPath()).st_ino;
                    scene=new Renderer(file);
                    epoch=now;
                }

                requestRate(!software && scene.scene.interval<=33?120f:0f);
                SurfaceHolder h=getSurfaceHolder();
                Canvas c;
                try{c=software?h.lockCanvas():h.lockHardwareCanvas();}
                catch(IllegalStateException|UnsupportedOperationException unavailable){
                    if(!ready||!h.getSurface().isValid())return;
                    software=true;c=h.lockCanvas();
                }
                if(c!=null)try{
                    syncPose(now);
                    scene.draw(c,now-epoch);
                    frames++;
                    if(now-reportAt>=3000){
                        if((getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE)!=0)
                            android.util.Log.d("HyperCanvas","gpu="+c.isHardwareAccelerated()+" request="+requestedRate+" fps="+(frames*1000L/(now-reportAt))+" phase="+scene.phase);
                        frames=0;reportAt=now;
                    }
                }finally{h.unlockCanvasAndPost(c);}
                handler.removeCallbacks(this);
                if(ready && visible){
                    if(scene.scene.interval<=33)clock.postFrameCallback(tick);
                    else handler.postAtTime(this,now+scene.scene.interval);
                }
            }catch(Exception ex){android.util.Log.w("HyperCanvas","Playback stopped",ex);release();}
        }
    }
}

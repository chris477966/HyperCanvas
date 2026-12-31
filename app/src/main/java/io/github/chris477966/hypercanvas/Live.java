package io.github.chris477966.hypercanvas;

import android.graphics.*;
import android.app.WallpaperColors;
import android.view.PixelCopy;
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
        volatile WallpaperColors colors;
        ColorSampling sampling = new ColorSampling();

        @Override public WallpaperColors onComputeColors(){return colors;}

        // Copy only our own posted surface, including GPU textures. Never read the desktop.
        void sampleColors(SurfaceHolder holder, long now){
            boolean home = visible && ready && !screenOff && !isPreview()
                && (keyguard == null || !keyguard.isKeyguardLocked())
                && (!scene.scene.hasUnlock || scene.phase >= .999f);
            ColorSampling job = sampling;
            if(!job.start(now,home))return;
            Rect size = holder.getSurfaceFrame();
            float scale = 112f / Math.max(1,Math.max(size.width(),size.height()));
            Bitmap image = Bitmap.createBitmap(Math.max(1,Math.round(size.width()*scale)),
                Math.max(1,Math.round(size.height()*scale)),Bitmap.Config.ARGB_8888);
            try{
                PixelCopy.request(holder.getSurface(),image,result->{
                    boolean success=false;
                    try{
                        if(result!=PixelCopy.SUCCESS || sampling!=job || !ready || screenOff)return;
                        WallpaperColors next=WallpaperColors.fromBitmap(image);
                        if(!next.equals(colors)){
                            colors=next;
                            notifyColorsChanged();
                        }
                        success=true;
                    }catch(RuntimeException failure){
                        colors=null;
                        android.util.Log.w("HyperCanvas","Wallpaper palette unavailable",failure);
                    }finally{
                        image.recycle();
                        job.finish(SystemClock.uptimeMillis(),success);
                    }
                },handler);
            }catch(RuntimeException unavailable){
                image.recycle();
                job.finish(now,false);
            }
        }
        long epoch;
        long lastPoll,changeAt;
        float from,target,fromSleep;
        long sleepStart=-1, frozenAt=-1;
        boolean settled;
        boolean initialized,screenOff,wakePending,software;
        File opened;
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
            if(!scene.scene.hasUnlock&&!scene.scene.hasSleep)return;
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
                    from=scene.phase;fromSleep=scene.sleep;target=next;changeAt=now;
                    if((getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE)!=0)
                        android.util.Log.d("HyperCanvas","transition "+from+" -> "+next);
                    for(Scene.Layer l:scene.scene.fades)l.alphaFrom=l.alphaPhase;
                }
            }
            wakePending=false;
            for(Scene.Layer l:scene.scene.fades)l.fade(target==1,now-changeAt,l.alphaFrom);
            float t=Scene.ease((now-changeAt)/900f);
            scene.phase=from+(target-from)*t;
            scene.sleep=fromSleep*(1-t);
        }
        void beginSleep(){
            if(isPreview()||!ready||screenOff)return;
            screenOff=true;
            wakePending=true;
            reschedule();
            sleepStart=SystemClock.uptimeMillis();
            settled=false;
            run();
        }
        void wake(){
            if(frozenAt>=0)epoch+=SystemClock.uptimeMillis()-frozenAt;
            frozenAt=-1;
            sleepStart=-1;
            settled=false;
            screenOff=false;
            lastPoll=-100;
            reschedule();
        }
        final BroadcastReceiver screen=new BroadcastReceiver(){
            public void onReceive(Context context,Intent intent){
                String action=intent.getAction();
                handler.post(()->{
                    if(Intent.ACTION_USER_UNLOCKED.equals(action)){
                        // Unlock changes storage availability, not the active animation.
                        lastPoll=-100;
                        if(power.isInteractive() && screenOff)wake();
                        // A running boot scene already polls Keyguard. Do not interrupt its clock.
                        if(scene==null)reschedule();
                        android.util.Log.i("HyperCanvas","user unlocked, retained="+(scene!=null));
                    }else if(!power.isInteractive())beginSleep();
                    else wake();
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
            filter.addAction(Intent.ACTION_USER_UNLOCKED);
            registerReceiver(screen,filter);
        }
        void reschedule(){
            handler.removeCallbacks(this);
            clock.removeFrameCallback(tick);
            if(!ready){requestedRate=-1;return;}
            if(!visible||screenOff){
                requestRate(0);
                if(screenOff&&!settled&&sleepStart>=0)handler.post(this);
                return;
            }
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
                        // Import removes boot.zip before replacing current.zip. Keep the loaded
                        // boot textures until the actual file changes, even across first unlock.
                        if(inode!=android.system.Os.stat(opened.getPath()).st_ino)release();
                    }catch(android.system.ErrnoException missing){release();}
                }
                reschedule();
            });
        }
        public void onVisibilityChanged(boolean v){visible=v;schedule();}
        public void onSurfaceCreated(SurfaceHolder h){ready=true;schedule();}
        public void onSurfaceDestroyed(SurfaceHolder h){ready=false;schedule();}
        void release(){
            sampling=new ColorSampling();
            if(scene!=null) try{scene.close();}catch(IOException ignored){}
            scene=null;initialized=false;fromSleep=0;screenOff=false;sleepStart=frozenAt=-1;settled=false;
        }
        public void onDestroy(){
            unregisterReceiver(screen);
            ready=false;handler.post(()->{reschedule();release();});
            thread.quitSafely();super.onDestroy();
        }
        public void run(){
            if(!ready||(!visible&&!screenOff))return;
            if(screenOff){
                if(power.isInteractive()){wake();return;}
                if(settled||sleepStart<0)return;
            }else if(!power.isInteractive()&&!isPreview()){beginSleep();return;}
            long now=SystemClock.uptimeMillis();
            try{
                if(scene!=null&&scene.scene.dark!=Renderer.night(Live.this))release();
                if(scene==null){
                    File file=BootScene.active(Live.this);
                    inode=android.system.Os.stat(file.getPath()).st_ino;
                    scene=new Renderer(file,Renderer.night(Live.this));
                    scene.textures.prepare();
                    opened=file;
                    epoch=now=SystemClock.uptimeMillis();
                }

                if(screenOff && !scene.scene.hasSleep){settled=true;return;}
                requestRate(!screenOff&&!software && scene.scene.interval<=33?120f:0f);
                SurfaceHolder h=getSurfaceHolder();
                Canvas c;
                try{c=software?h.lockCanvas():h.lockHardwareCanvas();}
                catch(IllegalStateException|UnsupportedOperationException unavailable){
                    if(!ready||!h.getSurface().isValid())return;
                    software=true;c=h.lockCanvas();
                }
                if(c!=null)try{
                    if(screenOff){
                        scene.sleep=Math.max(scene.sleep,Scene.ease(Math.min(1f,(now-sleepStart)/540f)));
                    }else syncPose(now);
                    scene.draw(c,now-epoch);
                    frames++;
                    if(now-reportAt>=3000){
                        if((getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE)!=0)
                            android.util.Log.d("HyperCanvas","gpu="+c.isHardwareAccelerated()+" request="+requestedRate+" fps="+(frames*1000L/(now-reportAt))+" phase="+scene.phase);
                        frames=0;reportAt=now;
                    }
                }finally{h.unlockCanvasAndPost(c);}
                if(c!=null && !screenOff)sampleColors(h,now);
                handler.removeCallbacks(this);
                if(screenOff){
                    if(c!=null&&scene.sleep>=1f){
                        settled=true;
                        frozenAt=now;
                        scene.phase=0;
                        for(Scene.Layer l:scene.scene.fades)l.alphaPhase=l.alphaFrom=0;
                        android.util.Log.i("HCSleep","native sleep settled in "+(now-sleepStart)+"ms");
                    }else if(ready&&now-sleepStart<900)handler.postAtTime(this,now+16);
                    return;
                }
                if(ready && visible){
                    if(scene.scene.interval<=33)clock.postFrameCallback(tick);
                    else handler.postAtTime(this,now+scene.scene.interval);
                }
            }catch(Exception ex){android.util.Log.w("HyperCanvas","Playback stopped",ex);release();}
        }
    }
}

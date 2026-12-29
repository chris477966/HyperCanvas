package io.github.chris477966.hypercanvas.aod;

import android.content.Context;
import android.graphics.Canvas;
import android.os.Handler;
import android.os.PowerManager;
import android.os.SystemClock;
import android.service.wallpaper.WallpaperService;
import android.util.Log;
import android.view.SurfaceHolder;
import de.robv.android.xposed.XC_MethodHook;
import static de.robv.android.xposed.XposedHelpers.*;

// Adapter for the existing testbed binary only. All drawing stays on Player.handler.
final class SleepTransition implements Runnable {
    static final String TAG = "HCSleep";
    static final String KEY = "hypercanvas.sleep.transition";
    static final long DURATION = 540;
    final WallpaperService.Engine player;
    final Handler handler;
    final PowerManager power;
    final Object renderer, blend;
    final float home, sleep;
    final long start;
    int frames;

    static void install(ClassLoader loader) {
        try {
            Class<?> playerType = findClass("io.github.chris477966.hypercanvas.Live$Player", loader);
            findAndHookMethod(playerType, "release", new XC_MethodHook() {
                @Override protected void beforeHookedMethod(MethodHookParam p) {
                    SleepTransition t = (SleepTransition)getAdditionalInstanceField(p.thisObject, KEY);
                    if (t != null) t.cancel();
                }
            });
            findAndHookMethod(playerType,
                "checkSleep", new XC_MethodHook() {
                    @Override protected void beforeHookedMethod(MethodHookParam p) {
                        try {
                            WallpaperService.Engine engine = (WallpaperService.Engine)p.thisObject;
                            if (engine.isPreview()) return;
                            Context app = (Context)getObjectField(engine, "this$0");
                            if (app.getApplicationInfo().targetSdkVersion != 35 ||
                                app.getPackageManager().getPackageInfo(app.getPackageName(), 0).getLongVersionCode() != 16) return;
                            SleepTransition old = (SleepTransition)getAdditionalInstanceField(engine, KEY);
                            PowerManager power = (PowerManager)getObjectField(engine, "power");
                            if (power.isInteractive()) {
                                if (old != null) old.cancel();
                                return; // original code rearms DozeCycle
                            }
                            Object r = getObjectField(engine, "scene");
                            if (old != null && old.renderer == r && getBooleanField(engine,"ready")) {
                                p.setResult(null);
                                return;
                            }
                            if (old != null) old.cancel();
                            if (r == null || !getBooleanField(engine,"ready") ||
                                !app.getSharedPreferences("player",0).getBoolean("sleepFrame",false)) return;
                            Object scene = getObjectField(r,"scene");
                            if (!getBooleanField(scene,"hasSleep") || !getBooleanField(scene,"hasUnlock")) return;
                            SleepTransition t = new SleepTransition(engine, power, r);
                            if (android.os.Looper.myLooper() != t.handler.getLooper()) return;
                            setAdditionalInstanceField(engine, KEY, t);
                            setBooleanField(engine,"wakePending",true);
                            Log.i(TAG,"begin home="+t.home+" sleep="+t.sleep);
                            t.run();
                            if (getAdditionalInstanceField(engine,KEY)==t) p.setResult(null);
                        } catch (Throwable e) { Log.w(TAG,"using original checkSleep",e); }
                    }
                });
            Log.i(TAG,"0.2.0 installed");
        } catch (Throwable e) { Log.w(TAG,"unsupported player",e); }
    }

    SleepTransition(WallpaperService.Engine p, PowerManager pm, Object r) {
        player=p; power=pm; renderer=r;
        handler=(Handler)getObjectField(p,"handler");
        blend=getObjectField(r,"blend");
        home=getFloatField(blend,"home");
        sleep=getFloatField(blend,"sleep");
        start=SystemClock.uptimeMillis();
    }

    void cancel() {
        handler.removeCallbacks(this);
        removeAdditionalInstanceField(player,KEY);
    }

    @Override public void run() {
        try {
            if (getAdditionalInstanceField(player,KEY)!=this) return;
            if (power.isInteractive() || !getBooleanField(player,"ready") ||
                renderer!=getObjectField(player,"scene")) { cancel(); return; }
            SurfaceHolder holder=player.getSurfaceHolder();
            long now=SystemClock.uptimeMillis();
            float t=Math.min(1f,(now-start)/(float)DURATION);
            float progress=t*t*(3f-2f*t);
            Canvas c=holder.getSurface().isValid() ?
                    (getBooleanField(player,"software") ? holder.lockCanvas() : holder.lockHardwareCanvas()) : null;
            if (c==null) {
                if (now-start<850) handler.postDelayed(this,32); else cancel();
                return;
            }
            try {
                callMethod(blend,"set",home*(1-progress),sleep+(1-sleep)*progress);
                callMethod(renderer,"draw",c,now-getLongField(player,"epoch"));
            } finally { holder.unlockCanvasAndPost(c); }
            frames++;
            if (t<1) {
                handler.postAtTime(this,now+16);
                return;
            }
            for (Object layer:(Iterable<?>)getObjectField(getObjectField(renderer,"scene"),"fades")) {
                setFloatField(layer,"alphaFrom",0f);
                setFloatField(layer,"alphaPhase",0f);
            }
            callMethod(getObjectField(player,"cycle"),"posted");
            Log.i(TAG,"settled home=0 sleep=1 frames="+frames+" elapsed="+(now-start));
        } catch (Throwable e) {
            cancel();
            Log.w(TAG,"transition stopped",e);
        }
    }
}

package io.github.chris477966.hypercanvas.aod;

import android.app.WallpaperInfo;
import android.app.WallpaperManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.BroadcastReceiver;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;
import android.os.UserManager;
import android.provider.Settings;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class Bridge implements IXposedHookLoadPackage {
    private static final String UI = "com.android.systemui";
    private static final String APP = "io.github.chris477966.hypercanvas";

    private static boolean matches(WallpaperInfo info) {
        if (info == null) return false;
        ComponentName c = info.getComponent();
        return (APP.equals(c.getPackageName()) || (APP + ".testbed").equals(c.getPackageName()))
                && (APP + ".Live").equals(c.getClassName());
    }

    private static void log(String message) {
        XposedBridge.log("HyperCanvasAOD: " + message);
    }

    private static boolean active(Context context) {
        WallpaperManager wm = context.getSystemService(WallpaperManager.class);
        WallpaperInfo lock = wm.getWallpaperInfo(WallpaperManager.FLAG_LOCK);
        if (lock != null) return matches(lock);
        return wm.getWallpaperId(WallpaperManager.FLAG_LOCK) < 0
                && matches(wm.getWallpaperInfo(WallpaperManager.FLAG_SYSTEM));
    }

    // On cold boot SystemUI can observe the fallback wallpaper before the real service binds.
    private static void watchUnlock(Object manager) {
        Context context = (Context) XposedHelpers.getObjectField(manager, "mContext");
        Handler main = new Handler(Looper.getMainLooper());
        Runnable retry = new Runnable() {
            int attempt;
            @Override public void run() {
                try {
                    if (!context.getSystemService(UserManager.class).isUserUnlocked()) return;
                    if (!XposedHelpers.getBooleanField(manager, "mUserSwitching") && active(context)) {
                        int reason = Settings.Secure.getInt(context.getContentResolver(),
                                "full_screen_aod_disable_reason", -1);
                        if (reason == 0 && XposedHelpers.getBooleanField(manager, "isFullAodSupport")) return;
                        if (reason != 4 && reason != 0) return;
                        Object kg = XposedHelpers.getObjectField(manager, "mMiuiKeyguardWallPaperManager");
                        if (!Boolean.TRUE.equals(XposedHelpers.callMethod(kg,"isDefaultLockScreenTheme"))) return;
                        XposedHelpers.callMethod(manager, "onWallpaperChanged");
                        if (XposedHelpers.getBooleanField(manager,"isWallpaperTypeSupport")
                                && XposedHelpers.getBooleanField(manager,"isDeviceSupport")
                                && XposedHelpers.getBooleanField(manager,"isLockScreenTemplateSupport")
                                && (!XposedHelpers.getBooleanField(manager,"isVideoDepthEnable")
                                    || XposedHelpers.getBooleanField(manager,"isSupportPlayBack"))
                                && active(context)) {
                            XposedHelpers.callMethod(manager, "updateSettings");
                            log("unlock refresh; support=" + XposedHelpers.getBooleanField(manager,"isFullAodSupport"));
                        }
                    }
                } catch (Throwable t) { log("refresh deferred: " + t.getClass().getSimpleName()); }
                if (++attempt < 5) main.postDelayed(this, 1000L << attempt);
            }
        };
        UserManager users = context.getSystemService(UserManager.class);
        if (!users.isUserUnlocked()) {
            BroadcastReceiver unlocked = new BroadcastReceiver() {
                @Override public void onReceive(Context c, Intent intent) {
                    if (!Intent.ACTION_USER_UNLOCKED.equals(intent.getAction())) return;
                    try { context.unregisterReceiver(this); } catch (IllegalArgumentException ignored) {}
                    main.removeCallbacks(retry);
                    main.postDelayed(retry, 1200);
                }
            };
            context.registerReceiver(unlocked, new IntentFilter(Intent.ACTION_USER_UNLOCKED),
                    Context.RECEIVER_NOT_EXPORTED);
        }
        if (users.isUserUnlocked()) main.postDelayed(retry, 1200);
    }

    @Override public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) {
        if ((APP + ".testbed").equals(lp.packageName) && lp.packageName.equals(lp.processName)) {
            SleepTransition.install(lp.classLoader);
            return;
        }
        if (!UI.equals(lp.packageName) || !UI.equals(lp.processName)) return;
        try {
            // Higher priority runs the after callback after Revived's default one.
            XposedHelpers.findAndHookMethod("com.android.keyguard.fullaod.MiuiFullAodManager",
                    lp.classLoader, "onWallpaperChanged", new XC_MethodHook(10000) {
                @Override protected void afterHookedMethod(MethodHookParam p) {
                    if (p.hasThrowable()) return;
                    try {
                        Object manager = p.thisObject;
                        Context context = (Context) XposedHelpers.getObjectField(manager, "mContext");
                        if (!active(context)) return;
                        Object keyguard = XposedHelpers.getObjectField(manager, "mMiuiKeyguardWallPaperManager");
                        if (!Boolean.TRUE.equals(XposedHelpers.callMethod(keyguard, "isDefaultLockScreenTheme"))) {
                            log("unchanged: non-default theme");
                            return;
                        }
                        XposedHelpers.setBooleanField(manager, "isWallpaperTypeSupport", true);
                        log("HyperCanvas eligible");
                    } catch (Throwable error) { log("unchanged: " + error.getClass().getName()); }
                }
            });
            XposedBridge.hookAllConstructors(XposedHelpers.findClass(
                    "com.android.keyguard.fullaod.MiuiFullAodManager", lp.classLoader),
                    new XC_MethodHook() {
                        @Override protected void afterHookedMethod(MethodHookParam p) {
                            if (p.hasThrowable()) return;
                            try { watchUnlock(p.thisObject); }
                            catch (Throwable e) { log("unlock observer unavailable: " + e.getClass().getSimpleName()); }
                        }
                    });
            log("0.2.1 installed in SystemUI");
        } catch (Throwable error) { log("unavailable: " + error.getClass().getName()); }
    }
}

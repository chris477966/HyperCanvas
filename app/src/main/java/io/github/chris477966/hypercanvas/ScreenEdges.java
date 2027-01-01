package io.github.chris477966.hypercanvas;

import android.graphics.Color;
import android.graphics.Insets;
import android.os.Build;
import android.view.*;

/** Keep backgrounds edge-to-edge while reserving space for interactive content. */
final class ScreenEdges {
    static void setup(Window window) {
        WindowManager.LayoutParams lp=window.getAttributes();
        lp.layoutInDisplayCutoutMode=Build.VERSION.SDK_INT>=30
                ?WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                :WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        window.setAttributes(lp);
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);
        window.setNavigationBarDividerColor(Color.TRANSPARENT);
        window.setNavigationBarContrastEnforced(true);
        if(Build.VERSION.SDK_INT>=30)window.setDecorFitsSystemWindows(false);
        bars(window,false);
    }
    static void bars(Window window,boolean full){bars(window,full,false);}
    static void bars(Window window,boolean full,boolean night){
        if(Build.VERSION.SDK_INT>=30){
            WindowInsetsController c=window.getDecorView().getWindowInsetsController();
            if(c==null)return;
            int light=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                    |WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            c.setSystemBarsAppearance(full||night?0:light,light);
            c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            if(full)c.hide(WindowInsets.Type.systemBars());
            else c.show(WindowInsets.Type.systemBars());
        }else{
            int layout=View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    |View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
            window.getDecorView().setSystemUiVisibility(layout|(full?
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION:
                    View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR));
        }
    }
    static Insets content(WindowInsets in){
        Insets bars,gestures;
        if(Build.VERSION.SDK_INT>=30){
            bars=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
            gestures=in.getInsets(WindowInsets.Type.mandatorySystemGestures());
        }else{
            bars=in.getSystemWindowInsets();
            gestures=in.getMandatorySystemGestureInsets();
        }
        DisplayCutout cut=in.getDisplayCutout();
        return Insets.of(Math.max(bars.left,cut==null?0:cut.getSafeInsetLeft()),
                Math.max(bars.top,cut==null?0:cut.getSafeInsetTop()),
                Math.max(bars.right,cut==null?0:cut.getSafeInsetRight()),
                Math.max(Math.max(bars.bottom,gestures.bottom),cut==null?0:cut.getSafeInsetBottom()));
    }
}

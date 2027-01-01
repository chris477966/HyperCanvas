package io.github.chris477966.hypercanvas;

import android.graphics.Typeface;
import android.view.View;

// Android ARGB equivalents of docs/design/squeegee.tokens.json
final class SqueegeeTokens {
    static final int ROOM=0xfff3f4f6, INK=0xff16151a, SECONDARY=0xa816151a,
            OPTION=0x8cffffff, GLASS=0x9ce8f1ff, BORDER=0xb3ffffff,
            SLIDER=0xb3f8fbff, ACTIVE=0xff31559a, PRIMARY=0xff171f2e;
    static final int GAP=24, WIDTH=210, PEEK=44, DOCK=240, ICON=24, CTA_GAP=20, BAR=60, SPACE=8, FEEDBACK=150, FADE=450;
    static final float CORNER_RATIO=.16f, SIDE=.92f, PRESS=.97f;
    static final int[] WALL={0xffd7e1ed,0xffcddfe1,0xffd3e4de,0xffe4ded3,
            0xffe3dad6,0xffcfdeea,0xffd6dfed,0xffe4ded4};
    static int wall(int hue){
        int[] hues={221,179,138,34,12,204,228,32};
        int best=0,distance=361;
        for(int i=0;i<hues.length;i++){
            int d=Math.abs(hue-hues[i]);
            d=Math.min(d,360-d);
            if(d<distance){distance=d;best=i;}
        }
        return WALL[best];
    }
    // Android anchors top drawables to paddingTop even when the label has center gravity.
    // Center the whole icon/label pair without shrinking the touch target.
    static void centerPair(android.widget.TextView item){
        item.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            android.graphics.drawable.Drawable icon=item.getCompoundDrawables()[1];
            if(icon==null||item.getLayout()==null)return;
            int pair=icon.getBounds().height()+item.getCompoundDrawablePadding()+item.getLayout().getHeight();
            int pad=Math.max(0,(b-t-pair)/2);
            if(pad!=item.getPaddingTop())item.setPadding(0,pad,0,pad);
        });
    }
    static void feedback(View v){
        v.setOnTouchListener((view,event)->{
            int action=event.getActionMasked();
            if(action==android.view.MotionEvent.ACTION_DOWN)
                view.animate().scaleX(PRESS).scaleY(PRESS).setDuration(85)
                        .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
            if(action==android.view.MotionEvent.ACTION_CANCEL||action==android.view.MotionEvent.ACTION_UP)
                view.animate().scaleX(1).scaleY(1).setDuration(245)
                        .setInterpolator(new android.view.animation.OvershootInterpolator(.8f)).start();
            return false;
        });
    }
    static final Typeface HEAVY=Typeface.create(Typeface.DEFAULT,900,false);
}

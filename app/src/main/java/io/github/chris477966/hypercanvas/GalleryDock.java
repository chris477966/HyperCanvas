package io.github.chris477966.hypercanvas;

import android.animation.ValueAnimator;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.*;
import android.widget.*;
import static io.github.chris477966.hypercanvas.SqueegeeTokens.*;

/** One persistent selection layer. Layout changes update geometry, never restart a transition. */
final class GalleryDock extends FrameLayout implements Choreographer.FrameCallback {
    final MainActivity a;
    final Lens slider;
    final TextView[] items=new TextView[3];
    final int barWidth,barHeight;
    int selected=-1;
    float velocity,target;
    long previous;
    boolean moving,dragging;
    final int slop;
    float downX,downY,offset;
    int hover=-1;
    VelocityTracker tracker;

    // Only draw the travelling highlight. No screenshots, blur passes or wallpaper sampling.
    final class Lens extends View {
        final Paint shine=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path boundary=new Path();
        final Paint rim=new Paint(Paint.ANTI_ALIAS_FLAG);
        float lightX;
        Lens(){super(a);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
            if(w==0||h==0)return;
            rim.setStyle(Paint.Style.STROKE);rim.setStrokeWidth(a.dp(2));
            rim.setShader(new LinearGradient(0,0,0,h,0xfaffffff,0x42ffffff,Shader.TileMode.CLAMP));
            boundary.reset();
            boundary.addRoundRect(0,0,w,h,h/2f,h/2f,Path.Direction.CW);
            shine.setShader(new RadialGradient(0,0,h*.94f,
                    a.night?0x44c8e3ff:0xacffffff,0x00ffffff,Shader.TileMode.CLAMP));
        }
        @Override protected void onDraw(Canvas canvas){
            if(!dragging)return;
            canvas.save();
            canvas.clipPath(boundary);
            canvas.translate(lightX,0);
            canvas.drawPaint(shine);
            canvas.restore();
            canvas.drawPath(boundary,rim);
        }
    }

    GalleryDock(MainActivity host){
        super(host);a=host;slop=ViewConfiguration.get(host).getScaledTouchSlop();
        setBackground(a.shape(a.night?0xce243244:GLASS,60,a.night?0x44ffffff:BORDER));
        setElevation(a.dp(3));setClipToPadding(false);
        int inset=a.dp(4);
        setPadding(inset,inset,inset,inset);
        slider=new Lens();
        slider.setBackground(a.shape(a.night?0x88637c9b:SLIDER,60,a.night?0x44ffffff:BORDER));
        addView(slider,1,-1);
        LinearLayout row=a.box(false);addView(row,-1,-1);
        String[] labels={"我的","预览","设置"};
        for(int i=0;i<3;i++){
            final int page=i;
            TextView item=items[i]=a.button(labels[i],11,()->navigate(page));
            item.setIncludeFontPadding(false);item.setForeground(null);
            item.setCompoundDrawablePadding(a.dp(1));
            item.setSingleLine(false);item.setMaxLines(2);
            item.setContentDescription(labels[i]);
            item.setAccessibilityDelegate(new AccessibilityDelegate(){
                @Override public void onInitializeAccessibilityNodeInfo(View v,android.view.accessibility.AccessibilityNodeInfo info){
                    super.onInitializeAccessibilityNodeInfo(v,info);
                    info.setClassName("android.widget.Button");
                }
            });
            row.addView(item,a.lp(0,-1,1));centerPair(item);
        }
        int label=(int)Math.ceil(items[0].getPaint().measureText(labels[0]));
        int available=a.dp(getResources().getConfiguration().screenWidthDp-24);
        barWidth=Math.min(available,Math.max(a.dp(DOCK),3*label+a.dp(36)));
        boolean wrap=(barWidth-inset*2)/3<label+a.dp(2);
        barHeight=Math.max(a.dp(BAR),a.dp(ICON+1+16)+(wrap?2:1)*items[0].getLineHeight());
        row.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            if(r-l==or-ol||selected<0)return;
            slider.setLayoutParams(new LayoutParams(items[selected].getWidth(),-1,Gravity.LEFT));
            target=items[selected].getLeft();
            if(!moving&&!dragging)slider.setTranslationX(target);
        });
    }
    void navigate(int page){
        if(a.busy||page==selected)return;
        if(page==0)a.browse();
        else if(page==1){
            if(a.dirty)a.detail();else a.gallery.carousel.open();
        }else a.showSettings();
    }

    void highlight(int page){
        if(hover==page)return;
        hover=page;
        int[] icons={R.drawable.ic_home,R.drawable.ic_play,R.drawable.ic_gear};
        for(int i=0;i<3;i++){
            TextView item=items[i];
            item.animate().scaleX(dragging&&i==page?1.07f:1f).scaleY(dragging&&i==page?1.07f:1f).setDuration(100).start();
            int color=i==page?a.highlight():a.ink;
            Drawable glyph=a.getDrawable(icons[i]).mutate();
            glyph.setTint(color);
            int offset=i==1?a.dp(1):0;
            glyph.setBounds(0,offset,a.dp(ICON),a.dp(ICON)+offset);
            item.setCompoundDrawables(null,glyph,null,null);item.setTextColor(color);
        }
    }

    void update(boolean animate){
        int page=a.gallery.getVisibility()==VISIBLE?0:a.preferences.getVisibility()==VISIBLE?2:1;
        if(selected==page)return;
        selected=page;
        for(int i=0;i<items.length;i++)items[i].setSelected(i==page);
        highlight(page);
        settle(page,animate);
    }

    void settle(int page,boolean animate){
        target=items[page].getLeft();
        if(!animate||!isLaidOut()||!ValueAnimator.areAnimatorsEnabled()){
            cancel();slider.setTranslationX(target);
        }else if(!moving){
            moving=true;previous=System.nanoTime();
            Choreographer.getInstance().postFrameCallback(this);
        }
    }
    int nearest(float left){
        int best=0;
        for(int i=1;i<items.length;i++)
            if(Math.abs(items[i].getLeft()-left)<Math.abs(items[best].getLeft()-left))best=i;
        return best;
    }

    // Leave taps and accessibility clicks with the original buttons. Once the gesture
    // becomes a drag Android cancels the pressed child, so it cannot also fire a click.
    @Override public boolean onInterceptTouchEvent(MotionEvent e){
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            releaseTracker();
            if(!a.busy&&selected>=0){
                downX=e.getX();downY=e.getY();
                tracker=VelocityTracker.obtain();tracker.addMovement(e);
                if(Math.abs(downX-getPaddingLeft()-slider.getTranslationX()-slider.getWidth()/2f)<slider.getWidth()/2f)
                    slider.animate().scaleX(1.04f).scaleY(1.08f).setDuration(110).start();
            }
            return false;
        }
        if(tracker==null)return false;
        if(action==MotionEvent.ACTION_POINTER_DOWN){finish(false);return true;}
        if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
            finish(false);return false;
        }
        if(action!=MotionEvent.ACTION_MOVE)return false;
        float dx=Math.abs(e.getX()-downX),dy=Math.abs(e.getY()-downY);
        if(Math.max(dx,dy)<=slop)return false;
        if(dy>dx||a.busy){finish(false);return true;}
        cancel();slider.animate().cancel();
        dragging=true;hover=-1;
        // Keep a small grab offset so grabbing the edge doesn't put the finger on a different tab.
        float center=getPaddingLeft()+slider.getTranslationX()+slider.getWidth()/2f;
        offset=downX-center;
        if(Math.abs(offset)>slider.getWidth()/2f)offset=0;
        else offset=Math.max(-a.dp(12),Math.min(a.dp(12),offset));
        follow(e);
        return true;
    }

    @Override public boolean onTouchEvent(MotionEvent e){
        if(!dragging){
            // A down on the glass rim has no child target. Still allow a slide from there.
            if(tracker!=null&&e.getActionMasked()!=MotionEvent.ACTION_DOWN)onInterceptTouchEvent(e);
            return true;
        }
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_MOVE: follow(e);break;
            case MotionEvent.ACTION_UP:
                follow(e);
                finish(!a.busy&&e.getY()>=-slop*2&&e.getY()<=getHeight()+slop*2);
                break;
            case MotionEvent.ACTION_CANCEL:
            case MotionEvent.ACTION_POINTER_DOWN: finish(false);break;
        }
        return true;
    }

    void follow(MotionEvent e){
        tracker.addMovement(e);tracker.computeCurrentVelocity(1000);
        int width=slider.getWidth();
        float x=e.getX()-getPaddingLeft()-width/2f-offset;
        float end=getWidth()-getPaddingLeft()-getPaddingRight()-width;
        float bounded=Math.max(0,Math.min(end,x));
        float speed=Math.min(1f,Math.abs(tracker.getXVelocity())/(width*8f));
        boolean motion=ValueAnimator.areAnimatorsEnabled();
        float rubber=motion?(float)Math.tanh((x-bounded)/width)*a.dp(4):0;
        slider.setTranslationX(bounded+rubber);
        slider.setScaleX(motion?1.055f+.105f*speed:1);
        slider.setScaleY(motion?1.095f-.055f*speed:1);
        slider.lightX=e.getX()-getPaddingLeft()-bounded;
        slider.invalidate();
        int page=nearest(bounded);
        if(page!=hover){
            if(hover>=0)performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            highlight(page);
        }
    }

    void releaseTracker(){
        if(tracker!=null){tracker.recycle();tracker=null;}
    }

    void finish(boolean commit){
        slider.animate().scaleX(1).scaleY(1).setDuration(210)
                .setInterpolator(new android.view.animation.OvershootInterpolator(.9f)).start();
        if(dragging){
            dragging=false;slider.invalidate();
            int page=commit?hover:selected;
            float limit=slider.getWidth()*4f;
            velocity=commit?Math.max(-limit,Math.min(limit,tracker.getXVelocity())):0;
            hover=-1;
            highlight(page);
            settle(page,true);
            if(commit&&page!=selected){
                navigate(page);
                // Opening an uncached wallpaper can be asynchronous.
                if(!a.busy&&selected!=page)restoreSelection();
            }
        }
        releaseTracker();
    }

    void restoreSelection(){
        highlight(selected);settle(selected,true);
    }

    @Override public void doFrame(long now){
        // Exact solution of the underdamped spring. Retarget without discarding velocity.
        double dt=Math.max(0,Math.min(.032,(now-previous)*1e-9));
        previous=now;
        double decay=.85*Math.sqrt(500),omega=Math.sqrt(500-decay*decay);
        double x=slider.getTranslationX()-target, v=velocity;
        double exp=Math.exp(-decay*dt),cos=Math.cos(omega*dt),sin=Math.sin(omega*dt)/omega;
        velocity=(float)(exp*(v*cos-(decay*v+500*x)*sin));
        float distance=(float)(exp*(x*cos+(v+decay*x)*sin));
        if((Math.abs(distance)<.35f&&Math.abs(velocity)<6)||!ValueAnimator.areAnimatorsEnabled()){
            slider.setTranslationX(target);cancel();return;
        }
        slider.setTranslationX(target+distance);
        Choreographer.getInstance().postFrameCallback(this);
    }
    void cancel(){
        if(moving)Choreographer.getInstance().removeFrameCallback(this);
        moving=false;velocity=0;
    }
    @Override protected void onDetachedFromWindow(){
        releaseTracker();dragging=false;cancel();super.onDetachedFromWindow();
    }
}

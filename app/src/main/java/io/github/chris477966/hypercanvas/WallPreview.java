package io.github.chris477966.hypercanvas;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.*;
import java.util.Calendar;
import java.util.Locale;

/** Only the UI preview owns this renderer. Live has its own clock and textures. */
final class WallPreview extends View {
    final MainActivity host;
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Drawable[] icons=new Drawable[7];
    final int[] dock={0xff23c864,0xff377afa,0xffff8037,0xff24252e};
    final Motion motion=new Motion();
    final PaperScene paper=new PaperScene();
    Renderer renderer;
    boolean running,full,controls=true;
    float brightness=.4f, speed=1;
    long last,elapsed,minute=-1;
    String date="",time="";
    float x,y;
    final Runnable clockTick=()->invalidate();

    static final class Motion {
        int target=1;
        final float[] state={0,1,0}, velocity={0,0,0};
        // Retarget the same springs. Do not restart from the last named pose.
        boolean step(float dt){
            float k=target==0?14:10;
            while(dt>0){
                float h=Math.min(.004f,dt);
                dt-=h;
                for(int i=0;i<3;i++){
                    float delta=(target==i?1:0)-state[i];
                    velocity[i]+=h*(k*k*delta-1.81f*k*velocity[i]);
                    state[i]+=h*velocity[i];
                }
            }
            for(int i=0;i<3;i++)
                if(Math.abs(state[i]-(target==i?1:0))>.00045f||Math.abs(velocity[i])>.006f)return true;
            for(int i=0;i<3;i++){state[i]=i==target?1:0;velocity[i]=0;}
            return false;
        }
    }
    WallPreview(MainActivity a){
        super(a);host=a;
        p.setTypeface(new android.widget.TextView(a).getTypeface());
        int[] ids={R.drawable.ic_finger,R.drawable.ic_torch,R.drawable.ic_camera,
            R.drawable.ic_call,R.drawable.ic_msg,R.drawable.ic_compass,R.drawable.ic_camera};
        for(int i=0;i<ids.length;i++)icons[i]=a.getDrawable(ids[i]).mutate();
        setContentDescription("轻点切换状态，左右滑动预览壁纸");
        setOnClickListener(v->host.select(motion.target+1,false));
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:x=e.getX();y=e.getY();return true;
            case MotionEvent.ACTION_UP:
                float dx=e.getX()-x,dy=e.getY()-y;
                if(Math.max(Math.abs(dx),Math.abs(dy))<host.dp(24))performClick();
                else host.select(motion.target+((Math.abs(dx)>Math.abs(dy)?dx:dy)>0?-1:1),false);
        }
        return true;
    }
    void icon(int i,int cx,int cy,int r,float alpha){
        Drawable d=icons[i];d.setAlpha((int)(255*clamp(alpha)));
        d.setBounds(cx-r,cy-r,cx+r,cy+r);
    }
    static float clamp(float x){return Math.max(0,Math.min(1,x));}
    void symbol(Canvas c,int i,int x,int y,int r,float a){
        icon(i,x,y,r,a);icons[i].draw(c);
    }
    void chrome(Canvas c,float a,float h){
        long now=System.currentTimeMillis();
        if(now/60000!=minute){
            minute=now/60000;
            Calendar t=Calendar.getInstance();
            time=String.format(Locale.ROOT,"%02d:%02d",t.get(Calendar.HOUR_OF_DAY),t.get(Calendar.MINUTE));
            date=(1+t.get(Calendar.MONTH))+"月"+t.get(Calendar.DATE)+"日  周"+"日一二三四五六".charAt(t.get(Calendar.DAY_OF_WEEK)-1);
        }
        float lock=(1-h)*(1-.32f*a),l=clamp(1-h-a);
        p.setTextAlign(Paint.Align.CENTER);
        c.save();c.translate(0,-70*h);c.scale(1-.05f*a,1-.05f*a,195,380);
        p.setShadowLayer(6,0,2,Color.argb((int)(78*lock),12,22,40));
        p.setColor(Color.WHITE);p.setAlpha((int)(255*lock));p.setTextSize(17);c.drawText(date,195,87,p);
        p.setTextSize(92);
        float width=p.measureText(time);
        if(width>320)p.setTextSize(92*320/width);
        c.drawText(time,195,172,p);
        c.restore();
        p.clearShadowLayer();
        symbol(c,0,195,754,28,lock);
        for(int i=0;i<2;i++){
            int cx=i==0?48:342;p.setColor(0x35ffffff);p.setAlpha((int)(60*l));c.drawCircle(cx,789,21,p);
            symbol(c,i+1,cx,789,11,l);
        }
        if(h>0){
            p.setShadowLayer(5,0,1,Color.argb((int)(110*h),12,22,40));
            p.setColor(Color.WHITE);p.setTextSize(16);p.setAlpha((int)(255*h));c.drawText(date+"  "+time,195,85,p);
            p.clearShadowLayer();
            c.save();c.translate(0,95*(1-h));p.setAlpha((int)(75*h));c.drawRoundRect(19,731,371,812,27,27,p);
            for(int i=0;i<4;i++){
                int cx=65+i*87;
                p.setColor(dock[i]);p.setAlpha((int)(255*h));c.drawRoundRect(cx-29,742,cx+29,800,17,17,p);
                symbol(c,3+i,cx,771,17,h);
            }
            c.restore();
        }
        if(!full){
            p.setColor(Color.WHITE);p.setAlpha((int)(225*(1-a)));
            c.drawRoundRect(133,830,257,834,2,2,p);
        }
    }
    @Override protected void onDraw(Canvas c){
        int w=getWidth(),h=getHeight();
        if(!running||w==0||h==0)return;
        removeCallbacks(clockTick);
        long now=SystemClock.uptimeMillis();
        long delta=last==0?0:Math.min(48,now-last);last=now;
        boolean moving=motion.step(delta*.001f*speed);
        float a=clamp(motion.state[0]),home=clamp(motion.state[2]);
        if(a<1)elapsed+=delta;
        if(renderer==null)paper.draw(c,w,h,a,home);
        else drawImported(c,w,h,a,home);
        c.drawColor(Color.argb((int)(255*a*(1-brightness)),8,6,6));
        c.save();c.scale(w/390f,h/844f);
        if(controls){
            chrome(c,a,home);
            p.clearShadowLayer();
        }
        if(!full){p.setColor(0xff131317);c.drawCircle(195,17,7,p);}
        c.restore();
        if(!running)return;
        if(moving)postInvalidateOnAnimation();
        else if(renderer!=null && a<1 && (renderer.scene.tracks>0 || renderer.scene.interval<33))
            postInvalidateDelayed(Math.max(16,renderer.scene.interval));
        else if(controls)postDelayed(clockTick,60030-System.currentTimeMillis()%60000);
    }
    private void drawImported(Canvas c,int w,int h,float a,float home){
        renderer.phase=home;renderer.sleep=a;
        for(Scene.Layer layer:renderer.scene.fades)layer.alphaPhase=home;
        int save=c.save();
        try{
            c.clipRect(0,0,w,h);
            renderer.draw(c,elapsed,w,h);
        }catch(Exception failure){
            running=false;
            android.util.Log.w("HCPreview","draw failed",failure);
            post(()->host.message("预览中断，请检查壁纸资源"));
        }finally{c.restoreToCount(save);}
    }
}

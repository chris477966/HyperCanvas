package io.github.chris477966.hypercanvas;

import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.util.ArrayList;
import static io.github.chris477966.hypercanvas.SqueegeeTokens.*;

/** One slot per shelf file, plus the built-in example. Only the detail page opens a renderer. */
final class PosterCarousel extends HorizontalScrollView {
    final MainActivity a;
    final LinearLayout rail;
    final TextView title,subtitle,count;
    final ArrayList<File> files=new ArrayList<>();
    int index,step,slot,active=-1;
    boolean touching,positionPending;
    File focus;
    boolean sampleFocused;
    final Runnable snap=()->{
        if(!touching&&step>0&&getScrollX()!=index*step)smoothScrollTo(index*step,0);
    };

    PosterCarousel(MainActivity host,LinearLayout body){
        super(host);a=host;
        setHorizontalScrollBarEnabled(false);setClipToPadding(false);
        setOverScrollMode(OVER_SCROLL_NEVER);
        rail=a.box(false);addView(rail,-2,-1);
        body.addView(this,a.lp(-1,a.stageMinimum(),1));
        LinearLayout meta=a.box(true);
        meta.setPadding(a.dp(20),0,a.dp(20),0);
        body.addView(meta,a.lp(-1,-2,0));
        title=a.text("",29,true);title.setTypeface(HEAVY);title.setGravity(Gravity.START);
        meta.addView(title,a.lp(-1,-2,0));
        LinearLayout line=a.box(getResources().getConfiguration().fontScale>1.35f);
        subtitle=a.text("正在读取…",14,false);count=a.text("",14,false);
        subtitle.setTextColor(a.muted);count.setTextColor(a.muted);
        subtitle.setGravity(Gravity.START);count.setGravity(Gravity.END);
        line.addView(subtitle,line.getOrientation()==LinearLayout.HORIZONTAL?a.lp(0,-2,1):a.lp(-1,-2,0));
        line.addView(count);meta.addView(line,a.lp(-1,-2,0));
        a.gap(meta,0,22);
    }

    void reset(File preferred,boolean sample){
        sampleFocused=sample;
        removeCallbacks(snap);files.clear();rail.removeAllViews();
        focus=preferred;active=-1;index=0;positionPending=true;
        title.setText("");subtitle.setText("正在读取…");count.setText("");
    }
    ImageView addCover(File file,String label,boolean current,OnLongClickListener remove){
        int i=files.size();files.add(file);
        if(current)active=i;
        if((file!=null&&file.equals(focus))||(file==null&&sampleFocused))index=i;
        FrameLayout frame=new FrameLayout(a);
        rail.addView(frame,new LinearLayout.LayoutParams(Math.max(1,step),-1));
        ImageView image=new ImageView(a);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        android.graphics.drawable.GradientDrawable cover=a.shape(OPTION,0,0);
        image.setBackground(cover);
        image.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            cover.setCornerRadius(Math.min(r-l,b-t)*CORNER_RATIO);
            v.invalidateOutline();
        });
        image.setClipToOutline(true);
        image.setElevation(a.dp(4));image.setContentDescription(label);
        image.setOnClickListener(v->{
            if(a.busy)return;
            if(i==index)open();else smoothScrollTo(i*step,0);
        });
        if(remove!=null)image.setOnLongClickListener(remove);
        feedback(image);
        frame.addView(image,new FrameLayout.LayoutParams(1,1,Gravity.CENTER));
        if(file==null)update();
        return image;
    }
    void loaded(ImageView image,Bitmap bitmap){
        if(bitmap==null){
            image.setTag("error");
            if(rail.getChildAt(index)==image.getParent())update();
            image.setImageResource(android.R.drawable.ic_dialog_alert);

            return;
        }
        image.setImageBitmap(bitmap);
        float[] hsv=new float[3];
        Color.colorToHSV(bitmap.getPixel(bitmap.getWidth()/2,bitmap.getHeight()/16),hsv);
        int hue=files.get(rail.indexOfChild((View)image.getParent()))==null?222:
                hsv[1]>.12f?Math.round(hsv[0]):215;
        image.setTag(wall(hue));
        if(rail.getChildAt(index)==image.getParent())update();
    }
    File centered(){return files.isEmpty()?null:files.get(index);}
    void open(){
        if(a.busy||files.isEmpty())return;
        removeCallbacks(snap);
        fling(0);scrollTo(index*step,0);
        File f=centered();
        if(java.util.Objects.equals(f,a.selected))a.detail();
        else a.openPack(f);
    }
    void tint(){
        if(files.isEmpty()||a.gallery.getVisibility()!=VISIBLE)return;
        Object color=((FrameLayout)rail.getChildAt(index)).getChildAt(0).getTag();
        if(color instanceof Integer)a.tint((Integer)color);
    }
    void update(){
        File f=centered();
        View cover=((FrameLayout)rail.getChildAt(index)).getChildAt(0);
        title.setText(f==null?"蓝调":cover.getContentDescription());
        Object state=cover.getTag();
        subtitle.setText(state==null?"正在读取封面…":"error".equals(state)?"封面不可用，点击重试":
                f==null?"互动示例":index==active?"当前方案":"长按可从收藏移除");
        count.setVisibility(files.size()>1?VISIBLE:GONE);
        count.setText(files.size()>1?(index+1)+"/"+files.size():"");
        tint();
    }
    @Override protected void onMeasure(int w,int h){
        int width=MeasureSpec.getSize(w),height=MeasureSpec.getSize(h);
        // Shelf thumbnails and the sample share the renderer's 360 x 756 viewport.
        slot=Math.max(1,Math.min(Math.min(a.dp(WIDTH),Math.round(width*.53f)),
                Math.round((height-a.dp(24))/2.1f)));
        int next=Math.max(slot+a.dp(GAP),Math.round(width*.5f+slot*SIDE*.5f)-a.dp(PEEK));
        if(next!=step){step=next;positionPending=true;rail.forceLayout();}
        int pad=Math.max(0,(width-step)/2);
        if(getPaddingLeft()!=pad)setPadding(pad,0,pad,0);
        for(int i=0;i<rail.getChildCount();i++){
            FrameLayout frame=(FrameLayout)rail.getChildAt(i);
            if(frame.getLayoutParams().width!=step||frame.getChildAt(0).getLayoutParams().width!=slot){
                frame.forceLayout();rail.forceLayout();
            }
            frame.getLayoutParams().width=step;
            ViewGroup.LayoutParams lp=frame.getChildAt(0).getLayoutParams();
            lp.width=slot;lp.height=Math.round(slot*2.1f);
        }
        super.onMeasure(w,h);
    }
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
        int target=index;
        super.onLayout(changed,l,t,r,b);
        if(positionPending&&!files.isEmpty()){
            positionPending=false;scrollTo(target*step,0);
        }
        scale();
    }
    void scale(){
        if(step==0)return;
        float pos=getScrollX()/(float)step;
        for(int i=Math.max(0,(int)pos-2);i<Math.min(files.size(),(int)pos+4);i++){
            View v=rail.getChildAt(i);
            float s=1-(1-SIDE)*Math.min(1,Math.abs(i-pos));
            v.setScaleX(s);v.setScaleY(s);
        }

    }
    @Override protected void onScrollChanged(int x,int y,int oldX,int oldY){
        super.onScrollChanged(x,y,oldX,oldY);
        if(step==0||files.isEmpty()||positionPending)return;
        int next=Math.max(0,Math.min(files.size()-1,Math.round(x/(float)step)));
        if(index!=next){index=next;update();}
        scale();removeCallbacks(snap);
        if(!touching)postDelayed(snap,65);
    }
    @Override public boolean dispatchTouchEvent(MotionEvent event){
        int action=event.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){touching=true;removeCallbacks(snap);}
        boolean handled=super.dispatchTouchEvent(event);
        if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
            touching=false;postDelayed(snap,65);
        }
        return handled;
    }
}

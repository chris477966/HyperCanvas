package io.github.chris477966.hypercanvas;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    static final ExecutorService IO=Executors.newSingleThreadExecutor();
    final Handler main=new Handler(Looper.getMainLooper());
    SharedPreferences prefs;
    File current,selected;
    WallpaperShelf shelf;
    Gallery gallery;
    boolean loaded,resumed,monet,playing,busy;
    int ground=0xff93d3f0;
    int hue=222,accent,ink,muted,pane,line,base,card;
    LinearLayout root,header,label,footer;
    FrameLayout safe,stage,phone,nav;
    WallPreview preview;
    TextView pick,apply,boot,info,gear,expand,play,title,name;
    TextView[] tabs=new TextView[3];
    View pill,importGap;
    final int[] icons={R.drawable.ic_moon,R.drawable.ic_lock,R.drawable.ic_home};
    final String[] names={"息屏","锁屏","桌面"};
    int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    void message(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    LinearLayout box(boolean vertical){
        LinearLayout v=new LinearLayout(this);v.setOrientation(vertical?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);v.setGravity(Gravity.CENTER_VERTICAL);return v;
    }
    TextView text(String s,int sp,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(ink);
        t.setGravity(Gravity.CENTER);t.setSingleLine();t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        if(bold)t.setTypeface(t.getTypeface(),Typeface.BOLD);
        return t;
    }
    TextView button(String s,int size,Runnable action){
        TextView v=text(s,size,true);v.setOnClickListener(w->action.run());
        v.setForeground(new RippleDrawable(ColorStateList.valueOf(0x24466491),null,shape(0xffffffff,30,0)));
        v.setFocusable(true);return v;
    }
    void icon(TextView v,int id,int size,int color){
        Drawable d=getDrawable(id).mutate();d.setBounds(0,0,dp(size),dp(size));d.setTint(color);
        v.setCompoundDrawablePadding(dp(6));v.setCompoundDrawables(d,null,null,null);
        v.setTextColor(color);
    }
    void centerGroup(TextView v){
        v.addOnLayoutChangeListener((t,l,top,r,b,a,y,e,f)->{
            Drawable d=v.getCompoundDrawables()[0];
            int width=d.getBounds().width()+v.getCompoundDrawablePadding()
                    +(int)Math.ceil(v.getPaint().measureText(v.getText().toString()));
            int pad=Math.max(0,(v.getWidth()-width)/2-1);
            v.setPadding(pad,0,pad,0);
        });
    }
    void roundIcon(TextView t,int id,int size,int side){
        icon(t,id,size,ink);int pad=dp((side-size)/2f);t.setPadding(pad,0,0,0);
        t.setBackground(shape(pane,40,line));
    }
    GradientDrawable shape(int color,int radius,int border){
        GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));
        if(border!=0)g.setStroke(Math.max(1,dp(1)),border);return g;
    }
    GradientDrawable gradient(int start,int end,int radius){
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{start,end});
        g.setCornerRadius(dp(radius));return g;
    }
    void primary(TextView t){
        t.setTextColor(Color.WHITE);t.setBackground(monet?shape(accent,22,0):shape(0xff1a1512,36,0));
        t.setElevation(monet?0:dp(4));t.setOutlineSpotShadowColor(accent);
    }
    LinearLayout.LayoutParams lp(int w,int h,float weight){
        return new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h),weight);
    }
    void gap(LinearLayout box,int x,int y){box.addView(new Space(this),lp(x,y,0));}
    int tone(float saturation,float value){return Color.HSVToColor(new float[]{hue,saturation,value});}
    void theme(){
        accent=monet?tone(.92f,.46f):0xff163bdf;
        base=monet?tone(.08f,1f):0xfff2f5ff;
        pane=monet?tone(.15f,.96f):0xabffffff;
        card=monet?tone(.095f,.99f):0xbaffffff;
        ink=monet?tone(.38f,.20f):0xff0c1733;
        muted=monet?tone(.36f,.42f):0xff586682;
        line=monet?0:0xbfffffff;
        if(!monet){
            ink=accent=0xff1a1512;muted=0xff514941;
            pane=0xcaffffff;
        }
        safe.setBackgroundColor(monet?base:ground);
        root.setBackgroundColor(monet?base:ground);
        title.setTextColor(ink);name.setTextColor(ink);info.setTextColor(muted);
        roundIcon(gear,R.drawable.ic_gear,22,48);
        roundIcon(expand,preview.full?R.drawable.ic_close:R.drawable.ic_expand,18,48);
        nav.setBackground(shape(pane,monet?22:36,line));
        pill.setBackground(shape(monet?tone(.46f,1):Color.WHITE,monet?18:30,0));
        pill.setElevation(monet?0:dp(2));pill.setOutlineSpotShadowColor(0xff7689b9);
        styleImport();
        if(monet)primary(apply);
        else{
            apply.setBackground(shape(Color.WHITE,36,0));apply.setTextColor(ink);apply.setElevation(0);
        }
        play.setBackground(shape(pane,22,line));playLabel();tabs();
    }
    void styleImport(){
        if(loaded){
            pick.setElevation(0);pick.setBackground(shape(pane,monet?22:36,line));
        }else primary(pick);
        icon(pick,R.drawable.ic_plus,21,loaded?ink:Color.WHITE);
    }
    void playLabel(){
        play.setText(playing?"暂停":"演示");
        icon(play,playing?R.drawable.ic_pause:R.drawable.ic_play,14,accent);
    }
    final Runnable next=new Runnable(){
        public void run(){
            if(playing && resumed){
                select(preview.motion.target+1,true);
                main.postDelayed(this,2100);
            }
        }
    };
    void stop(){playing=false;main.removeCallbacks(next);playLabel();}
    void toggle(){
        if(playing){stop();return;}
        if(busy)return;
        playing=true;playLabel();select(0,true);main.postDelayed(next,2100);
    }
    void tabs(){
        for(int i=0;i<3;i++){
            boolean selected=i==preview.motion.target;
            tabs[i].setSelected(selected);icon(tabs[i],icons[i],18,selected?accent:muted);
        }
    }
    void select(int i,boolean auto){
        if(!auto){
            stop();
            if(resumed && preview.motion.target!=(i+3)%3)nav.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        }
        preview.motion.target=(i+3)%3;
        preview.invalidate();tabs();
        if(!pill.isLaidOut())return;
        pill.animate().translationX(preview.motion.target*pill.getWidth()).setDuration(215)
                .setInterpolator(new android.view.animation.PathInterpolator(.22f,1f,.36f,1f)).start();
    }
    void immersive(){
        preview.full=!preview.full;
        for(int i=0;i<root.getChildCount();i++){
            View child=root.getChildAt(i);
            if(child!=stage)child.setVisibility(preview.full?View.GONE:View.VISIBLE);
        }
        ScreenEdges.bars(getWindow(),preview.full);
        safe.requestApplyInsets();
        if(preview.full)stage.setBackgroundColor(Color.BLACK);else stage.setBackground(null);
        phone.setElevation(preview.full?0:dp(11));
        roundIcon(expand,preview.full?R.drawable.ic_close:R.drawable.ic_expand,18,48);
        expand.setContentDescription(preview.full?"退出沉浸预览":"沉浸预览");
        applyEdges(edges);
        stage.requestLayout();
    }
    @Override public void onBackPressed(){if(preview.full)immersive();else if(root.getVisibility()==View.VISIBLE)browse();else super.onBackPressed();}
    Insets edges=Insets.NONE;
    void applyEdges(Insets in){
        edges=in;
        if(gallery!=null)gallery.setPadding(in.left,in.top,in.right,in.bottom);
        boolean full=preview.full;
        root.setPadding(full?0:in.left+dp(20),full?0:in.top+dp(8),
                full?0:in.right+dp(20),full?0:in.bottom+dp(12));
        FrameLayout.LayoutParams pos=(FrameLayout.LayoutParams)expand.getLayoutParams();
        pos.gravity=Gravity.END|(full?Gravity.TOP:Gravity.BOTTOM);
        pos.setMargins(0,full?in.top+dp(8):0,0,full?0:dp(5));
        pos.setMarginEnd(full?dp(12)+(root.getLayoutDirection()==View.LAYOUT_DIRECTION_RTL?in.left:in.right):0);
        expand.setLayoutParams(pos);
    }
    void build(){
        root=box(true);root.setClipChildren(false);root.setClipToPadding(false);root.setPadding(dp(20),0,dp(20),0);
        safe=new FrameLayout(this);
        safe.setBackgroundColor(0xfff6f8ff);
        safe.setOnApplyWindowInsetsListener((v,in)->{
            applyEdges(ScreenEdges.content(in));
            return in;
        });
        safe.addView(root,-1,-1);
        int gap=getResources().getConfiguration().screenHeightDp<720?9:16;
        header=box(false);root.addView(header,lp(-1,48,0));
        TextView back=button("‹",34,this::browse);back.setTextColor(0xff1a1512);
        back.setContentDescription("返回墙纸库");header.addView(back,lp(44,48,0));
        title=text("墙纸预览",22,true);title.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(title,lp(0,-1,1));gear=button("",14,this::settings);gear.setContentDescription("设置");
        header.addView(gear,lp(48,48,0));
        stage=new FrameLayout(this);stage.setClipChildren(false);root.addView(stage,lp(-1,0,1));
        phone=new FrameLayout(this);phone.setElevation(dp(11));phone.setClipToOutline(true);
        stage.addView(phone,new FrameLayout.LayoutParams(1,1,Gravity.CENTER));
        preview=new WallPreview(this);phone.addView(preview,-1,-1);
        preview.setClipToOutline(true);
        info=text("正在读取壁纸…",14,false);info.setSingleLine(false);info.setPadding(dp(12),0,dp(12),0);
        phone.addView(info,-1,-1);
        expand=button("",12,this::immersive);expand.setContentDescription("沉浸预览");
        stage.addView(expand,new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.BOTTOM|Gravity.END));
        stage.addOnLayoutChangeListener((v,left,top,right,bottom,ol,ot,or,ob)->{
            boolean full=preview.full;
            int w=full?v.getWidth():Math.min(v.getWidth()-dp(82),Math.round((v.getHeight()-dp(gap*2.6f))*.462f));
            int h=full?v.getHeight():Math.round(w/.462f);
            if(w<=0||h<=0)return;
            FrameLayout.LayoutParams params=(FrameLayout.LayoutParams)phone.getLayoutParams();
            if(params.width==w&&params.height==h)return;
            params.width=w;params.height=h;phone.setLayoutParams(params);
            int inset=full?0:Math.max(dp(3),w/60);
            phone.setPadding(inset,inset,inset,inset);
            GradientDrawable shell=shape(0xff1b1a20,0,0xffa3a4ac);
            shell.setCornerRadius(full?0:w*.13f);phone.setBackground(shell);
            GradientDrawable bg=shape(0xffe5ebf9,0,0);bg.setCornerRadius(full?0:w*.115f);
            preview.setBackground(bg);
        });
        label=box(false);label.setGravity(Gravity.CENTER);root.addView(label,lp(-1,48,0));
        name=text("蓝调 · 示例",17,true);name.setMaxWidth(dp(Math.max(84,Math.min(202,getResources().getConfiguration().screenWidthDp-160))));label.addView(name);gap(label,10,0);
        play=button("演示",13,this::toggle);play.setPadding(dp(12),0,dp(12),0);
        label.addView(play,lp(-2,48,0));gap(root,0,gap);
        nav=new FrameLayout(this);nav.setPadding(dp(5),dp(5),dp(5),dp(5));
        nav.addView(pill=new View(this),1,-1);
        LinearLayout row=box(false);nav.addView(row,-1,-1);row.setElevation(dp(3));
        for(int i=0;i<3;i++){
            int index=i;tabs[i]=button(names[i],15,()->select(index,false));centerGroup(tabs[i]);
            row.addView(tabs[i],lp(0,-1,1));
        }
        row.addOnLayoutChangeListener((v,l,t,r,b,a,d,e,f)->{
            int w=v.getWidth()/3;
            if(w!=pill.getLayoutParams().width){
                pill.animate().cancel();
                pill.setLayoutParams(new FrameLayout.LayoutParams(w,-1));pill.setTranslationX(w*preview.motion.target);
            }
        });
        root.addView(nav,lp(-1,58,0));gap(root,0,gap);
        footer=box(false);footer.setClipChildren(false);root.addView(footer,lp(-1,58,0));
        pick=button("导入",16,()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),1));
        centerGroup(pick);pick.setContentDescription("导入 .tendies");footer.addView(pick,lp(0,-1,1));footer.addView(importGap=new Space(this),lp(12,0,0));
        apply=button("应用壁纸",16,this::applyWallpaper);footer.addView(apply,lp(0,-1,1.6f));
        boot=button("",15,this::bootChoice);
        theme();gallery=new Gallery(this);safe.addView(gallery,-1,-1);setContentView(safe);
    }
    void bootChoice(){
        if(BootScene.copy(this).exists())setBoot(false);
        else new AlertDialog.Builder(this,android.R.style.Theme_Material_Light_Dialog_Alert)
            .setTitle("首次解锁前显示当前壁纸")
            .setMessage("将当前壁纸包复制到设备加密存储，重启后输入密码前即可显示。应用其他壁纸会移除这份副本。")
            .setPositiveButton("允许",(d,i)->setBoot(true)).setNegativeButton("取消",null).show();
    }
    private static final int CHANGE_WALLPAPER=41;
    private boolean usingHyperCanvas(){
        try{
            WallpaperManager wm=getSystemService(WallpaperManager.class);
            ComponentName ours=new ComponentName(this,Live.class);
            WallpaperInfo home=wm.getWallpaperInfo();
            if(home==null||!ours.equals(home.getComponent()))return false;
            if(wm.getWallpaperId(WallpaperManager.FLAG_LOCK)<0)return true;
            if(Build.VERSION.SDK_INT<34)return false;
            WallpaperInfo lock=wm.getWallpaperInfo(WallpaperManager.FLAG_LOCK);
            return lock!=null&&ours.equals(lock.getComponent());
        }catch(RuntimeException unavailable){return false;}
    }
    private void showApplied(){
        // Live checks the package inode when the wallpaper becomes visible again.
        message("HyperCanvas 已应用到桌面和锁屏");
        // Release the preview renderer and its working set once Live takes over.
        finish();
    }
    void applyWallpaper(){
        if(busy||selected==null)return;
        File pack=selected;
        busy=true;refresh();
        IO.execute(()->{
            try{
                shelf.apply(this,pack);
                runOnUiThread(()->{if(!isDestroyed()){busy=false;refresh();launchWallpaper();}});
            }catch(Exception e){runOnUiThread(()->{busy=false;refresh();message("无法切换墙纸");});}
        });
    }
    void launchWallpaper(){
        if(usingHyperCanvas()){showApplied();return;}
        Intent direct=new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,new ComponentName(this,Live.class));
        try{startActivityForResult(direct,CHANGE_WALLPAPER);}
        catch(ActivityNotFoundException|SecurityException e){offerPicker();}
    }
    private void offerPicker(){
        if(isFinishing()||isDestroyed())return;
        new AlertDialog.Builder(this,android.R.style.Theme_Material_Light_Dialog_Alert)
            .setTitle("设置动态壁纸")
            .setMessage("系统未完成直接应用。可以打开系统列表，选择 HyperCanvas 并应用到桌面和锁屏。")
            .setNegativeButton("取消",null)
            .setPositiveButton("打开系统列表",(dialog,which)->{
                try{startActivity(new Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER));}
                catch(ActivityNotFoundException|SecurityException missing){message("请在系统主题设置中选择 HyperCanvas");}
            }).show();
    }
    void heading(LinearLayout sheet,String s){
        TextView t=text(s,13,true);t.setTextColor(muted);t.setGravity(Gravity.START);t.setPadding(dp(6),dp(18),0,dp(8));sheet.addView(t,lp(-1,-2,0));
    }
    void slider(LinearLayout container,boolean rate){
        LinearLayout row=box(false);container.addView(row,lp(-1,34,0));
        TextView key=text(rate?"转场速度":"息屏亮度",15,false);key.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        row.addView(key,lp(0,-1,1));TextView val=text("",14,true);val.setTextColor(accent);row.addView(val);
        SeekBar bar=new SeekBar(this);bar.setPadding(dp(8),0,dp(8),0);
        bar.setContentDescription(key.getText());bar.setMax(rate?4:15);
        bar.setThumbTintList(ColorStateList.valueOf(accent));bar.setProgressTintList(ColorStateList.valueOf(accent));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(0x2775819c));
        int initial=rate?Math.round((preview.speed-.5f)*4):Math.round((preview.brightness-.1f)*20);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
            public void onProgressChanged(SeekBar b,int i,boolean changed){
                if(rate){preview.speed=.5f+i*.25f;val.setText(preview.speed+"×");}
                else{preview.brightness=(10+i*5)/100f;val.setText((10+i*5)+"%");preview.invalidate();}
                if(changed)prefs.edit().putFloat(rate?"speed":"light",rate?preview.speed:preview.brightness).apply();
            }
        });
        val.setText(rate?preview.speed+"×":Math.round(preview.brightness*100)+"%");
        bar.setProgress(initial);container.addView(bar,lp(-1,38,0));
    }
    void settings(){
        stop();
        Dialog dialog=new Dialog(this,android.R.style.Theme_Material_Light_Dialog_NoActionBar);
        Window w=dialog.getWindow();w.setBackgroundDrawableResource(android.R.color.transparent);
        w.setGravity(Gravity.BOTTOM);w.setDimAmount(.25f);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);
        ScreenEdges.setup(w);
        scroll.setOnApplyWindowInsetsListener((v,in)->{
            Insets e=ScreenEdges.content(in);
            v.setPadding(e.left,0,e.right,0);
            scroll.getChildAt(0).setPadding(dp(20),dp(12),dp(20),dp(12)+e.bottom);
            return in;
        });
        dialog.setContentView(scroll);
        settingsContent(dialog,scroll);dialog.show();
        w.setLayout(-1,-2);
    }
    void settingsContent(Dialog dialog,ScrollView scroll){
        scroll.removeAllViews();
        LinearLayout sheet=box(true);sheet.setPadding(dp(20),dp(12),dp(20),dp(12));
        GradientDrawable surface=monet?shape(base,30,0):gradient(0xfff6f8ff,0xffe6edff,30);
        float radius=dp(30);
        surface.setCornerRadii(new float[]{radius,radius,radius,radius,0,0,0,0});
        sheet.setBackground(surface);scroll.addView(sheet,-1,-2);
        scroll.requestApplyInsets();
        View handle=new View(this);handle.setBackground(shape(0x44808080,6,0));
        LinearLayout.LayoutParams center=lp(38,4,0);center.gravity=Gravity.CENTER;sheet.addView(handle,center);
        LinearLayout top=box(false);sheet.addView(top,lp(-1,52,0));
        TextView heading=text("设置",22,true);heading.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        top.addView(heading,lp(0,-1,1));
        TextView close=button("",14,dialog::dismiss);close.setContentDescription("关闭");roundIcon(close,R.drawable.ic_close,18,48);top.addView(close,lp(48,48,0));
        heading(sheet,"界面风格");
        LinearLayout choices=box(false);sheet.addView(choices,lp(-1,115,0));
        for(int i=0;i<2;i++){
            boolean warm=i==1;
            if(warm)gap(choices,12,0);
            LinearLayout tile=box(true);tile.setPadding(dp(8),dp(8),dp(8),0);
            tile.setBackground(shape(card,20,warm==monet?accent:0));tile.setSelected(warm==monet);
            LinearLayout sample=box(false);sample.setGravity(Gravity.CENTER);
            sample.setBackground(warm?shape(tone(.34f,1),14,0):gradient(0xff619dff,0xffddeaff,14));
            LinearLayout chip=box(false);chip.setGravity(Gravity.CENTER);
            chip.setBackground(shape(warm?tone(.48f,.93f):0xabffffff,20,warm?0:0xbbffffff));
            for(int j=0;j<3;j++){
                View dot=new View(this);dot.setBackground(shape(j==0?(warm?tone(.92f,.46f):0xff327aff):j==1?-1:0x88ffffff,20,0));
                if(j>0)gap(chip,10,0);chip.addView(dot,lp(20,20,0));
            }
            sample.addView(chip,lp(102,36,0));tile.addView(sample,lp(-1,70,0));
            TextView txt=text(warm?"莫奈原生":"液态玻璃",14,true);if(warm==monet)txt.setTextColor(accent);
            tile.addView(txt,lp(-1,48,0));choices.addView(tile,lp(0,-1,1));
            tile.setOnClickListener(v->{
                monet=warm;prefs.edit().putBoolean("monet",warm).apply();theme();
                settingsContent(dialog,scroll);
            });
        }
        heading(sheet,"实时预览");
        LinearLayout group=box(true);group.setPadding(dp(16),dp(9),dp(16),dp(9));group.setBackground(shape(card,22,0));
        sheet.addView(group,lp(-1,-2,0));slider(group,true);slider(group,false);
        Switch toggle=new Switch(this);toggle.setText("显示时钟与系统控件");toggle.setTextSize(15);toggle.setTextColor(ink);
        toggle.setChecked(preview.controls);
        toggle.setThumbTintList(ColorStateList.valueOf(Color.WHITE));
        toggle.setTrackTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked},{}},new int[]{accent,0xffbdc0c7}));
        toggle.setOnCheckedChangeListener((v,on)->{preview.controls=on;preview.invalidate();prefs.edit().putBoolean("controls",on).apply();});
        group.addView(toggle,lp(-1,48,0));
        heading(sheet,"壁纸服务");
        if(boot.getParent()!=null)((ViewGroup)boot.getParent()).removeView(boot);
        boot.setTextColor(ink);boot.setBackground(shape(card,19,0));updateBoot();sheet.addView(boot,lp(-1,49,0));
        gap(sheet,0,18);
        TextView done=button("完成",16,dialog::dismiss);primary(done);sheet.addView(done,lp(-1,52,0));
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        ScreenEdges.setup(getWindow());
        current=new File(getFilesDir(),"current.zip");prefs=getSharedPreferences("ui",0);
        monet=prefs.getBoolean("monet",false);
        shelf=new WallpaperShelf(this,current,prefs);
        build();
        preview.speed=prefs.getFloat("speed",1);
        preview.brightness=prefs.getFloat("light",.4f);
        preview.controls=prefs.getBoolean("controls",true);
        refresh();
        if(state!=null)select(state.getInt("pose",1),false);
        browse();
    }
    @Override protected void onSaveInstanceState(Bundle state){
        state.putInt("pose",preview.motion.target);
        super.onSaveInstanceState(state);
    }
    @Override protected void onResume(){super.onResume();resumed=true;preview.last=0;preview.running=true;preview.invalidate();}
    @Override protected void onPause(){resumed=false;stop();preview.running=false;preview.removeCallbacks(preview.clockTick);super.onPause();}
    @Override protected void onDestroy(){
        main.removeCallbacks(next);
        dispose(preview.renderer);preview.renderer=null;super.onDestroy();
    }
    void dispose(Renderer r){if(r!=null)IO.execute(()->{try{r.close();}catch(IOException ignored){}});}
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==CHANGE_WALLPAPER){
            if(usingHyperCanvas())showApplied();
            else if(result!=RESULT_OK)offerPicker();
            return;
        }
        if(request==1&&result==RESULT_OK&&data!=null&&data.getData()!=null)load(data.getData(),null);
    }
    void updateBoot(){
        boolean enabled=BootScene.copy(this).exists();
        boot.setText(enabled?"关闭首次解锁前显示":"首次解锁前显示当前壁纸");
        boot.setEnabled(!busy&&(enabled||current.exists()));boot.setAlpha(boot.isEnabled()?1:.45f);
    }
    void refresh(){
        gallery.add.setEnabled(!busy);gallery.add.setText(busy?"正在读取…":"＋  添加新墙纸");
        loaded=preview.renderer!=null;
        if(loaded && (getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE)!=0)
            android.util.Log.d("HCApply","shared or both active="+usingHyperCanvas());
        pick.setEnabled(!busy);apply.setEnabled(loaded&&!busy);apply.setAlpha(apply.isEnabled()?1:.45f);
        play.setEnabled(!busy);
        play.setAlpha(busy?.5f:1f);
        apply.setVisibility(loaded?View.VISIBLE:View.GONE);
        importGap.setVisibility(apply.getVisibility());
        pick.setText(loaded?"导入":"导入 .tendies 壁纸");
        styleImport();
        pick.setAlpha(busy?.55f:1f);
        info.setVisibility(!loaded && busy?View.VISIBLE:View.GONE);
        info.setBackgroundColor(0x99091636);info.setTextColor(Color.WHITE);
        preview.running=resumed;preview.invalidate();updateBoot();
    }
    void setBoot(boolean enable){
        busy=true;refresh();
        IO.execute(()->{
            try{BootScene.save(this,current,enable);}
            catch(IOException e){runOnUiThread(()->message("无法更新开机壁纸"));}
            runOnUiThread(()->{busy=false;refresh();});
        });
    }
    String displayName(android.net.Uri uri){
        if(uri==null)return prefs.getString("title","我的壁纸");
        try(android.database.Cursor c=getContentResolver().query(uri,new String[]{"_display_name"},null,null,null)){
            if(c!=null&&c.moveToFirst()&&c.getString(0)!=null)return c.getString(0).replaceFirst("(?i)\\.tendies$","");
        }catch(Exception ignored){}
        return "我的壁纸";
    }
    void browse(){
        if(busy)return;
        stop();dispose(preview.renderer);preview.renderer=null;selected=null;
        root.setVisibility(View.GONE);gallery.setVisibility(View.VISIBLE);
        gallery.reload();
    }
    void detail(){
        gallery.setVisibility(View.GONE);root.setVisibility(View.VISIBLE);
        root.setAlpha(0);root.animate().alpha(1).setDuration(180).start();
    }
    void openPack(File f){
        if(f!=null){load(null,f);return;}
        name.setText("蓝调 · 示例");ground=0xff93d3f0;hue=222;theme();refresh();select(1,false);detail();
    }
    void load(android.net.Uri uri,File file){
        stop();busy=true;refresh();info.setText("正在检查资源…");
        IO.execute(()->{
            File tmp=new File(getFilesDir(),"import.tmp");
            Renderer r=null;
            try{
                String title=uri==null?shelf.title(file):displayName(uri);
                if(uri!=null)try(InputStream in=getContentResolver().openInputStream(uri);
                                OutputStream out=new FileOutputStream(tmp)){
                    byte[] buf=new byte[65536];int n,total=0;
                    while((n=in.read(buf))!=-1){
                        if((total+=n)>128*1024*1024)throw new IOException("文件超过 128 MiB");
                        out.write(buf,0,n);
                    }
                }
                r=new Renderer(uri==null?file:tmp,shelf.dark);
                r.textures.prepare();
                Bitmap first=r.preview(0);
                float[] hsv=new float[3];
                Color.colorToHSV(first.getPixel(first.getWidth()/2,first.getHeight()/16),hsv);
                File pack;
                try{pack=uri==null?file:shelf.add(tmp,title,first);}
                finally{first.recycle();}
                Renderer ready=r;
                main.post(()->{
                    if(isDestroyed()){dispose(ready);return;}
                    dispose(preview.renderer);preview.renderer=ready;preview.elapsed=preview.last=0;
                    hue=hsv[1]>.12f?Math.round(hsv[0]):215;
                    ground=hsv[1]>.12f?tone(Math.min(.55f,hsv[1]),1):0xffc9c8ce;
                    String display=title;
                    if("我的壁纸".equals(title) && ready.scene.assets.size()==6
                            && ready.scene.assets.toString().contains("Birthday.png")
                            && ready.scene.assets.toString().contains("Grimicing.png"))display="Emoji 派对";
                    selected=pack;name.setText(display);theme();busy=false;refresh();select(1,false);detail();
                });
            }catch(Exception error){
                dispose(r);
                runOnUiThread(()->{
                    busy=false;refresh();
                    String msg=uri==null?"无法读取当前壁纸":"导入失败，请检查 .tendies 文件";
                    info.setText(msg);message(msg);
                });
            }finally{tmp.delete();}
        });
    }
}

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

import static io.github.chris477966.hypercanvas.SqueegeeTokens.*;

public class MainActivity extends Activity {
    static final ExecutorService IO=Executors.newSingleThreadExecutor();
    final Handler main=new Handler(Looper.getMainLooper());
    SharedPreferences prefs;
    File current,selected;
    WallpaperShelf shelf;
    Gallery gallery;
    GalleryDock dock;
    boolean dirty;
    ScrollView viewport,preferences;
    boolean night;
    int highlight(){return night?0xffdceaff:ACTIVE;}
    void showSettings(){
        if(busy)return;
        stop();
        if(preferences.getChildCount()==0)settingsContent();
        gallery.setVisibility(View.GONE);root.setVisibility(View.GONE);
        viewport.setVisibility(View.GONE);preferences.setVisibility(View.VISIBLE);
        dock.update(true);
    }
    Bundle restore;
    android.animation.ValueAnimator fade;
    int backdrop=ROOM;
    void tint(int color){
        if(night)color=Color.rgb(Color.red(color)/6-12,Color.green(color)/6-6,Color.blue(color)/6+5);
        if(fade!=null)fade.cancel();
        if(backdrop==color)return;
        fade=android.animation.ValueAnimator.ofArgb(backdrop,color);
        fade.setDuration(FADE);
        fade.addUpdateListener(v->{backdrop=(int)v.getAnimatedValue();safe.setBackgroundColor(backdrop);});
        fade.start();
    }
    boolean loaded,resumed,playing,busy;
    int hue=222,accent,ink,muted,pane,card;
    LinearLayout root;
    FrameLayout safe,stage,phone,nav;
    WallPreview preview;
    TextView fullscreenTool;
    TextView apply,info,expand,play;
    Switch boot;
    TextView[] tabs=new TextView[3];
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
    TextView pageTitle(String label){
        TextView title=text(label,26,true);
        title.setTypeface(HEAVY);
        title.setIncludeFontPadding(false);
        title.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        title.setAccessibilityHeading(true);
        title.setLayoutParams(lp(-1,60,0));
        title.setAutoSizeTextTypeUniformWithConfiguration(18,26,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        return title;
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
    void roundIcon(TextView t,int id,int size,int side){
        icon(t,id,size,ink);int pad=dp((side-size)/2f);t.setPadding(pad,0,0,0);
        t.setBackground(shape(pane,40,0));
    }
    GradientDrawable shape(int color,int radius,int border){
        GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));
        if(border!=0)g.setStroke(Math.max(1,dp(1)),border);return g;
    }
    void primary(TextView t){
        t.setTextColor(Color.WHITE);t.setBackground(shape(PRIMARY,36,0));
    }
    LinearLayout.LayoutParams lp(int w,int h,float weight){
        return new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h),weight);
    }
    void gap(LinearLayout box,int x,int y){box.addView(new Space(this),lp(x,y,0));}
    void palette(){
        ink=accent=night?0xfff4f7ff:INK;
        muted=night?0xffc1cee1:SECONDARY;
        card=night?0xff303e52:Color.WHITE;
        pane=night?0xff40536d:OPTION;
        backdrop=night?0xff182333:ROOM;
    }
    void playLabel(){
        play.setText(playing?"暂停":"演示");
        int symbol=playing?R.drawable.ic_pause:R.drawable.ic_play;
        toolIcon(play,symbol);
    }
    void toolIcon(TextView button,int icon){
        Drawable d=stateIcon(icon,false);
        button.setCompoundDrawables(null,d,null,null);
        button.setCompoundDrawablePadding(-dp(2));button.setTextColor(muted);
        button.setIncludeFontPadding(false);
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
    Drawable stateIcon(int icon,boolean selected){
        Drawable glyph=getDrawable(icon).mutate();
        glyph.setTint(selected?highlight():muted);
        LayerDrawable layers=new LayerDrawable(new Drawable[]{
                shape(selected?pane:Color.TRANSPARENT,19,0),glyph});
        int pad=dp(7);
        layers.setLayerInset(1,pad,pad,pad,pad);
        layers.setBounds(0,0,dp(38),dp(38));
        return layers;
    }
    void tabs(){
        for(int i=0;i<3;i++){
            boolean selected=i==preview.motion.target;
            tabs[i].setSelected(selected);
            int color=selected?highlight():muted;
            tabs[i].setCompoundDrawables(null,stateIcon(icons[i],selected),null,null);
            tabs[i].setCompoundDrawablePadding(-dp(2));
            tabs[i].setTextColor(color);
        }
    }
    void select(int i,boolean auto){
        if(!auto){
            stop();
            if(resumed && preview.motion.target!=(i+3)%3)nav.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        }
        preview.motion.target=(i+3)%3;
        preview.invalidate();tabs();
    }
    int stageMinimum(){
        android.content.res.Configuration c=getResources().getConfiguration();
        return c.fontScale>1.35f&&c.orientation==android.content.res.Configuration.ORIENTATION_PORTRAIT?184:240;
    }
    void immersive(){
        preview.full=!preview.full;
        for(int i=0;i<root.getChildCount();i++){
            View child=root.getChildAt(i);
            if(child!=stage)child.setVisibility(preview.full?View.GONE:View.VISIBLE);
        }
        expand.setVisibility(preview.full?View.VISIBLE:View.GONE);
        viewport.scrollTo(0,0);
        stage.setLayoutParams(lp(-1,preview.full?0:stageMinimum(),1));
        ScreenEdges.bars(getWindow(),preview.full,night);
        safe.requestApplyInsets();
        if(preview.full)stage.setBackgroundColor(Color.BLACK);else stage.setBackground(null);
        phone.setElevation(preview.full?0:dp(5));
        roundIcon(expand,preview.full?R.drawable.ic_close:R.drawable.ic_expand,18,48);
        expand.setContentDescription(preview.full?"退出沉浸预览":"沉浸预览");
        applyEdges(edges);
        stage.requestLayout();
    }
    @Override public void onBackPressed(){if(preview.full)immersive();else if(root.getVisibility()==View.VISIBLE||preferences.isShown())browse();else super.onBackPressed();}
    Insets edges=Insets.NONE;
    void applyEdges(Insets in){
        edges=in;
        int bottom=in.bottom;
        if(dock!=null){
            preferences.setPadding(in.left,in.top,in.right,bottom+dock.barHeight+dp(SPACE+CTA_GAP));
            dock.setVisibility(preview.full?View.GONE:View.VISIBLE);
            FrameLayout.LayoutParams bar=new FrameLayout.LayoutParams(dock.barWidth,dock.barHeight,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
            bar.setMargins(0,0,0,bottom+dp(SPACE));
            dock.setTranslationX((in.left-in.right)/2f);
            dock.setLayoutParams(bar);
            bottom+=dock.barHeight+dp(SPACE+CTA_GAP);
        }
        if(gallery!=null)gallery.setPadding(in.left,in.top,in.right,bottom);
        boolean full=preview.full;
        viewport.setPadding(0,full?0:in.top,0,full?0:bottom);
        root.setPadding(full?0:in.left+dp(20),0,
                full?0:in.right+dp(20),0);
        FrameLayout.LayoutParams pos=(FrameLayout.LayoutParams)expand.getLayoutParams();
        pos.gravity=Gravity.END|(full?Gravity.TOP:Gravity.BOTTOM);
        pos.setMargins(0,full?in.top+dp(8):0,0,full?0:dp(5));
        pos.setMarginEnd(full?dp(12)+(root.getLayoutDirection()==View.LAYOUT_DIRECTION_RTL?in.left:in.right):0);
        expand.setLayoutParams(pos);
    }
    void build(){
        root=box(true);root.setClipChildren(false);root.setClipToPadding(false);root.setPadding(dp(20),0,dp(20),0);
        safe=new FrameLayout(this);
        safe.setBackgroundColor(backdrop);
        safe.setOnApplyWindowInsetsListener((v,in)->{
            if(night&&!preview.full)ScreenEdges.bars(getWindow(),false,true);
            applyEdges(ScreenEdges.content(in));
            return in;
        });
        viewport=new ScrollView(this);viewport.setFillViewport(true);
        viewport.addView(root,-1,-2);safe.addView(viewport,-1,-1);
        root.addView(pageTitle("预览"));
        stage=new FrameLayout(this);stage.setClipChildren(false);root.addView(stage,lp(-1,stageMinimum(),1));
        phone=new FrameLayout(this);phone.setElevation(dp(5));phone.setClipToOutline(true);
        stage.addView(phone,new FrameLayout.LayoutParams(1,1,Gravity.CENTER));
        preview=new WallPreview(this);phone.addView(preview,-1,-1);
        preview.setClipToOutline(true);
        info=text("正在读取壁纸…",14,false);info.setSingleLine(false);info.setPadding(dp(12),0,dp(12),0);
        phone.addView(info,-1,-1);
        expand=button("",12,this::immersive);expand.setContentDescription("沉浸预览");
        expand.setVisibility(View.GONE);
        stage.addView(expand,new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.BOTTOM|Gravity.END));
        stage.addOnLayoutChangeListener((v,left,top,right,bottom,ol,ot,or,ob)->{
            boolean full=preview.full;
            int w=full?v.getWidth():Math.min(v.getWidth()-dp(82),Math.round((v.getHeight()-dp(24))*.462f));
            int h=full?v.getHeight():Math.round(w/.462f);
            if(w<=0||h<=0)return;
            FrameLayout.LayoutParams params=(FrameLayout.LayoutParams)phone.getLayoutParams();
            if(params.width==w&&params.height==h)return;
            params.width=w;params.height=h;phone.setLayoutParams(params);
            int inset=full?0:Math.max(1,Math.round(w*.012f));
            phone.setPadding(inset,inset,inset,inset);
            float radius=full?0:w*CORNER_RATIO;
            GradientDrawable shell=shape(0xff1b1a20,0,0);
            shell.setCornerRadius(radius);phone.setBackground(shell);
            GradientDrawable bg=shape(0xffe5ebf9,0,0);bg.setCornerRadius(Math.max(0,radius-inset));
            preview.setBackground(bg);
        });
        play=button("演示",11,this::toggle);
        nav=new FrameLayout(this);
        LinearLayout row=box(false);nav.addView(row,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));row.setElevation(dp(3));
        for(int i=0;i<3;i++){
            int index=i;tabs[i]=button(names[i],11,()->select(index,false));
            tabs[i].setIncludeFontPadding(false);centerPair(tabs[i]);feedback(tabs[i]);
            row.addView(tabs[i],lp(0,-1,1));
        }
        android.content.res.Configuration config=getResources().getConfiguration();
        boolean wrap=config.screenWidthDp<360||config.fontScale>1.35f;
        LinearLayout strip=box(wrap);strip.setGravity(Gravity.CENTER);
        int height=dp(50)+tabs[0].getLineHeight();
        strip.addView(nav,new LinearLayout.LayoutParams(wrap?dp(222):0,height,wrap?0:3));
        if(!wrap){
            View rule=new View(this);rule.setBackgroundColor(night?0x55ffffff:0x4031559a);
            strip.addView(rule,lp(1,28,0));
        }
        LinearLayout tools=box(false);
        fullscreenTool=button("全屏",11,this::immersive);
        play.setPadding(0,0,0,0);
        for(TextView t:new TextView[]{play,fullscreenTool}){
            centerPair(t);feedback(t);tools.addView(t,lp(0,-1,1));
        }
        strip.addView(tools,new LinearLayout.LayoutParams(wrap?dp(148):0,height,wrap?0:2));
        root.addView(strip,lp(-1,-2,0));gap(root,0,12);
        apply=button("应用壁纸",17,this::applyWallpaper);
        feedback(apply);primary(apply);root.addView(apply,lp(-1,50,0));
        toolIcon(fullscreenTool,R.drawable.ic_fullscreen);
        playLabel();tabs();
        gallery=new Gallery(this);safe.addView(gallery,-1,-1);
        preferences=new ScrollView(this);preferences.setVisibility(View.GONE);
        safe.addView(preferences,-1,-1);safe.addView(dock=new GalleryDock(this));
        setContentView(safe);
    }
    void pickWallpaper(){
        if(!busy)startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),1);
    }
    void bootChoice(boolean enable){
        // A tap requests a change. Only the committed device-protected copy determines the switch.
        updateBoot();
        if(busy||enable==boot.isChecked())return;
        if(!enable){setBoot(false);return;}
        new AlertDialog.Builder(this,night?android.R.style.Theme_Material_Dialog_Alert:
                android.R.style.Theme_Material_Light_Dialog_Alert)
            .setTitle("首次解锁前显示当前壁纸")
            .setMessage("将当前壁纸包复制到设备加密存储，重启后输入密码前即可显示。应用其他壁纸会移除这份副本。")
            .setPositiveButton("允许",(d,i)->setBoot(true)).setNegativeButton("取消",null)
            .setOnDismissListener(d->updateBoot()).show();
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
                shelf.apply(this,pack);dirty=true;
                runOnUiThread(()->{if(!isDestroyed()){busy=false;refresh();launchWallpaper();}});
            }catch(Exception e){runOnUiThread(()->{busy=false;refresh();message("无法切换壁纸");});}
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
    boolean compactSettings(){
        android.content.res.Configuration c=getResources().getConfiguration();
        return c.fontScale>1.35f&&c.screenHeightDp<740;
    }
    void heading(LinearLayout sheet,String s){
        TextView t=text(s,13,true);t.setTextColor(muted);t.setGravity(Gravity.START);t.setPadding(0,dp(compactSettings()?6:16),0,dp(compactSettings()?4:8));sheet.addView(t,lp(-1,-2,0));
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
    Switch settingSwitch(String label){
        Switch control=new Switch(this);
        control.setText(label);control.setTextSize(15);control.setTextColor(ink);
        control.setIncludeFontPadding(false);control.setMinimumHeight(dp(48));control.setSwitchPadding(dp(12));
        GradientDrawable track=shape(Color.WHITE,14,0);
        track.setSize(dp(44),dp(26));
        GradientDrawable thumb=shape(Color.WHITE,10,0);
        thumb.setSize(dp(20),dp(20));
        control.setSwitchMinWidth(dp(44));control.setShowText(false);
        control.setTrackDrawable(track);
        LayerDrawable handle=new LayerDrawable(new Drawable[]{thumb});
        handle.setLayerInset(0,dp(3),dp(3),dp(3),dp(3));
        control.setSplitTrack(false);control.setThumbDrawable(handle);
        control.setThumbTintList(ColorStateList.valueOf(Color.WHITE));
        control.setTrackTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked},{}},
                new int[]{night?0xff5279ba:ACTIVE,night?0xff647184:0xffa7b2c2}));
        return control;
    }
    LinearLayout settingsGroup(LinearLayout sheet){
        LinearLayout group=box(true);
        int inset=dp(compactSettings()?5:9);
        group.setPadding(dp(16),inset,dp(16),inset);
        group.setBackground(shape(card,22,0));
        sheet.addView(group,lp(-1,-2,0));
        return group;
    }
    void settingsContent(){
        LinearLayout sheet=box(true);sheet.setPadding(dp(20),0,dp(20),dp(12));
        preferences.addView(sheet,-1,-2);
        sheet.addView(pageTitle("设置"));
        heading(sheet,"实时预览");
        LinearLayout group=settingsGroup(sheet);
        slider(group,true);slider(group,false);
        Switch toggle=settingSwitch("显示时钟与系统控件");
        toggle.setChecked(preview.controls);
        toggle.setOnCheckedChangeListener((v,on)->{
            preview.controls=on;preview.invalidate();prefs.edit().putBoolean("controls",on).apply();
        });
        group.addView(toggle,lp(-1,-2,0));
        heading(sheet,"壁纸服务");
        boot=settingSwitch("首次解锁前显示当前壁纸");
        settingsGroup(sheet).addView(boot,lp(-1,-2,0));
        updateBoot();
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        ScreenEdges.setup(getWindow());
        current=new File(getFilesDir(),"current.zip");prefs=getSharedPreferences("ui",0);
        night=Renderer.night(this);
        palette();
        if(night)ScreenEdges.bars(getWindow(),false,true);
        shelf=new WallpaperShelf(this,current,prefs);
        build();
        preview.speed=prefs.getFloat("speed",1);
        preview.brightness=prefs.getFloat("light",.4f);
        preview.controls=prefs.getBoolean("controls",true);
        refresh();
        if(state!=null)select(state.getInt("pose",1),false);
        restore=state;
        browse();
    }
    void libraryReady(){
        if(restore==null)return;
        Bundle state=restore;restore=null;
        gallery.page.post(()->{
            gallery.page.scrollTo(0,state.getInt("y"));
        });
        String key=state.getString("pack");
        if(key!=null&&key.matches("[0-9a-f]+[.]zip")){
            File pack=new File(shelf.dir,key);
            if(pack.isFile()){restore=state;load(null,pack);return;}
        }
        restorePage(state);
    }
    void restorePage(Bundle state){
        if(state.getBoolean("settings")){
            showSettings();
            preferences.post(()->preferences.scrollTo(0,state.getInt("settingsY")));
        }else if(state.getBoolean("detail"))detail();
        viewport.post(()->viewport.scrollTo(0,state.getInt("previewY")));
    }
    @Override protected void onSaveInstanceState(Bundle state){
        if(restore!=null){state.putAll(restore);super.onSaveInstanceState(state);return;}
        state.putBoolean("settings",preferences.isShown());
        state.putInt("settingsY",preferences.getScrollY());
        state.putInt("previewY",viewport.getScrollY());
        state.putInt("pose",preview.motion.target);
        state.putBoolean("detail",root.isShown());
        if(selected!=null)state.putString("pack",selected.getName());
        if(!gallery.carousel.files.isEmpty())state.putBoolean("sample",gallery.carousel.centered()==null);
        if(gallery.carousel.centered()!=null)
            state.putString("center",gallery.carousel.centered().getName());
        state.putInt("y",gallery.page.getScrollY());
        super.onSaveInstanceState(state);
    }
    @Override protected void onResume(){super.onResume();updateBoot();resumed=true;preview.last=0;preview.running=true;preview.invalidate();}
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
        if(boot==null)return;
        boolean enabled=BootScene.copy(this).exists();
        boot.setOnCheckedChangeListener(null);
        boot.setChecked(enabled);
        boot.setEnabled(!busy&&(enabled||current.exists()));
        boot.setAlpha(boot.isEnabled()?1:.45f);
        boot.setOnCheckedChangeListener((v,on)->bootChoice(on));
    }
    void refresh(){
        gallery.add.setEnabled(!busy);gallery.add.setText(busy?"正在读取…":"＋  添加新壁纸");
        loaded=preview.renderer!=null;
        if(loaded && (getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE)!=0)
            android.util.Log.d("HCApply","shared or both active="+usingHyperCanvas());
        apply.setEnabled(loaded&&!busy);apply.setAlpha(apply.isEnabled()?1:.45f);
        play.setEnabled(!busy);
        play.setAlpha(busy?.5f:1f);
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
        stop();
        viewport.setVisibility(View.GONE);preferences.setVisibility(View.GONE);
        root.setVisibility(View.GONE);gallery.setVisibility(View.VISIBLE);
        dock.update(true);gallery.carousel.tint();
        if(dirty||gallery.generation==0){gallery.reload();dirty=false;}
    }
    void detail(){
        gallery.setVisibility(View.GONE);root.setVisibility(View.VISIBLE);
        preferences.setVisibility(View.GONE);viewport.setVisibility(View.VISIBLE);dock.update(true);tint(wall(hue));
        preview.last=0;preview.invalidate();
        root.setAlpha(0);root.animate().alpha(1).setDuration(180).start();
    }
    void openPack(File f){
        if(f!=null){load(null,f);return;}
        clearSelection();
        detail();
    }
    void clearSelection(){
        dispose(preview.renderer);preview.renderer=null;selected=null;
        hue=222;refresh();select(1,false);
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
                    selected=pack;busy=false;refresh();
                    if(uri!=null)dirty=true;
                    Bundle state=restore;restore=null;
                    select(state==null?1:state.getInt("pose",1),false);
                    if(state==null)detail();else restorePage(state);
                });
            }catch(Exception error){
                dispose(r);
                runOnUiThread(()->{
                    restore=null;busy=false;refresh();dock.restoreSelection();
                    String msg=uri==null?"无法读取当前壁纸":"导入失败，请检查 .tendies 文件";
                    info.setText(msg);message(msg);
                });
            }finally{tmp.delete();}
        });
    }
}

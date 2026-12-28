package io.github.chris477966.hypercanvas;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.widget.*;
import java.io.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    static final ExecutorService IO=Executors.newSingleThreadExecutor();
    Button pick,apply;
    TextView info;
    ImageView cover;
    File current;
    boolean resumed, loaded;
    Preview preview;

    @Override protected void onResume(){
        super.onResume();
        resumed=true;
        startPreview();
    }
    @Override protected void onPause(){
        resumed=false;
        stopPreview();
        super.onPause();
    }
    void stopPreview(){
        Preview old=preview;
        preview=null;
        if(old!=null){
            cover.removeCallbacks(old);
            IO.execute(old::close);
        }
    }
    void startPreview(){
        if(resumed && loaded && preview==null){
            preview=new Preview();
            cover.post(preview);
        }
    }
    // Main thread schedules one decode at a time. Scene access stays on IO.
    final class Preview implements Runnable {
        Scene scene;
        long epoch;
        void close(){
            if(scene!=null)try{scene.close();}catch(IOException ignored){}
        }
        public void run(){
            if(preview!=this)return;
            IO.execute(()->{
                try{
                    if(scene==null){
                        scene=new Scene(current);
                        epoch=SystemClock.uptimeMillis();
                    }
                    long now=SystemClock.uptimeMillis();
                    int index=scene.index(now-epoch);
                    Bitmap frame=Live.decode(scene,index);
                    long delay=Math.max(33,Math.round(scene.seconds*1000/scene.frames.size()));
                    runOnUiThread(()->{
                        if(preview!=this){frame.recycle();return;}
                        cover.setImageBitmap(frame);
                        cover.postDelayed(this,Math.max(1,now+delay-SystemClock.uptimeMillis()));
                    });
                }catch(Exception ex){
                    runOnUiThread(()->{
                        if(preview!=this)return;
                        stopPreview();
                        info.setText("预览中断，请检查图片序列");
                        apply.setEnabled(false);
                    });
                }
            });
        }
    }
    public void onCreate(Bundle b){
        super.onCreate(b);
        current=new File(getFilesDir(),"current.zip");
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xff10151e);
        int pad=(int)(22*getResources().getDisplayMetrics().density);
        root.setPadding(pad,pad*2,pad,pad*2);
        TextView title=new TextView(this);
        title.setText("HyperCanvas");title.setTextSize(30);title.setTextColor(0xffa0e5da);
        root.addView(title);
        cover=new ImageView(this);
        root.addView(cover,new LinearLayout.LayoutParams(-1,0,1));
        info=new TextView(this);info.setTextSize(16);info.setPadding(0,pad,0,pad);
        info.setText("选择 .tendies 文件\n支持 CAML 图片序列，离线读取。");
        root.addView(info);
        pick=new Button(this);pick.setText("导入 .tendies");
        pick.setOnClickListener(v->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),1));
        root.addView(pick);
        apply=new Button(this);
        apply.setText("打开系统动态壁纸列表");
        apply.setEnabled(false);
        apply.setOnClickListener(v->{
            // HyperOS 4 can accept CHANGE_LIVE_WALLPAPER and immediately finish.
            try{
                startActivity(new Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER));
            }catch(ActivityNotFoundException | SecurityException unavailable){
                try{
                    startActivity(new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                        .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                            new ComponentName(this,Live.class)));
                }catch(ActivityNotFoundException | SecurityException missing){
                    info.setText("系统未提供动态壁纸入口，请在主题设置中选择 HyperCanvas");
                }
            }
        });
        root.addView(apply);
        setContentView(root);
        if(current.exists()) load(null);
    }
    protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==1 && result==RESULT_OK && data!=null && data.getData()!=null)load(data.getData());
    }
    void load(android.net.Uri uri){
        stopPreview(); loaded=false;
        pick.setEnabled(false);apply.setEnabled(false);info.setText("正在检查资源…");
        IO.execute(()->{
            File tmp=new File(getFilesDir(),"import.tmp");
            try{
                if(uri!=null)try(InputStream in=getContentResolver().openInputStream(uri);
                                OutputStream out=new FileOutputStream(tmp)){
                    byte[] buf=new byte[65536];int n,total=0;
                    while((n=in.read(buf))!=-1){
                        if((total+=n)>128*1024*1024)throw new IOException("文件超过 128 MiB");
                        out.write(buf,0,n);
                    }
                }
                try(Scene s=new Scene(uri==null?current:tmp)){
                    Bitmap image=Live.decode(s,0);
                    String msg=String.format("%d 帧   ·   %.2f 秒   ·   %d 条序列\n仅循环最长序列，忽略其他图层、转场和脚本。\n在系统列表中点 HyperCanvas 预览。",s.frames.size(),s.seconds,s.tracks);
                    if(uri!=null && !tmp.renameTo(current)) throw new IOException("无法保存");
                    runOnUiThread(()->{cover.setImageBitmap(image);info.setText(msg);apply.setEnabled(true);loaded=true;startPreview();});
                }
            }catch(Exception e){
                runOnUiThread(()->info.setText("导入失败，保留原文件。\n"+(e instanceof java.util.zip.ZipException?"无效压缩包":e.getMessage())));
            }finally{tmp.delete();runOnUiThread(()->pick.setEnabled(true));}
        });
    }
}

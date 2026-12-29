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
    Button pick,apply,boot;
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
        Renderer scene;
        long epoch;
        void close(){
            if(scene!=null)try{scene.close();}catch(IOException ignored){}
        }
        public void run(){
            if(preview!=this)return;
            IO.execute(()->{
                try{
                    if(scene==null){
                        scene=new Renderer(current);
                        epoch=SystemClock.uptimeMillis();
                    }
                    long now=SystemClock.uptimeMillis();
                    Bitmap frame=scene.preview(now-epoch);
                    long delay=scene.scene.interval;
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
        boot=new Button(this);
        boot.setOnClickListener(v->{
            if(BootScene.copy(this).exists()) setBoot(false);
            else new AlertDialog.Builder(this).setTitle("首次解锁前显示当前壁纸")
                .setMessage("将当前壁纸包复制到设备加密存储，重启后无需输入密码即可展示。导入其他壁纸后自动清除副本。")
                .setPositiveButton("允许", (d,i)->setBoot(true)).setNegativeButton("取消",null).show();
        });
        root.addView(boot);
        updateBoot();
        setContentView(root);
        if(current.exists()) load(null);
    }
    protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==1 && result==RESULT_OK && data!=null && data.getData()!=null)load(data.getData());
    }
    void updateBoot(){
        boolean enabled=BootScene.copy(this).exists();
        boot.setText(enabled?"关闭首次解锁前显示":"首次解锁前显示当前壁纸");
        boot.setEnabled(enabled||loaded);
    }
    void setBoot(boolean enable){
        boot.setEnabled(false);pick.setEnabled(false);
        IO.execute(()->{
            try{BootScene.save(this,current,enable);}
            catch(IOException e){runOnUiThread(()->Toast.makeText(this,"无法更新开机壁纸",Toast.LENGTH_LONG).show());}
            runOnUiThread(()->{updateBoot();pick.setEnabled(true);});
        });
    }
    void load(android.net.Uri uri){
        boot.setEnabled(false);
        boolean restore=uri!=null && loaded && apply.isEnabled();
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
                Bitmap image;
                Scene s;
                try(Renderer renderer=new Renderer(uri==null?current:tmp)){
                    image=renderer.preview(0);
                    s=renderer.scene;
                }
                String msg=String.format("%d 图层 · %d 动画 · %d 渐变",s.layers,s.tracks,s.gradients)
                    +(s.hasUnlock?"\n仅预览循环演示。应用到锁屏和桌面后，转场跟随解锁。":"\n未识别到解锁姿态，仅播放普通动画。");
                // Commit only after validation and renderer cleanup both succeed.
                if(uri!=null)BootScene.save(this,current,false);
                if(uri!=null && !tmp.renameTo(current)) throw new IOException("无法保存");
                runOnUiThread(()->{
                    cover.setImageBitmap(image);
                    info.setText(msg);
                    apply.setEnabled(true);
                    loaded=true;
                    startPreview();
                });
            }catch(Exception e){
                runOnUiThread(()->{
                    String reason=e instanceof java.util.zip.ZipException?"无效压缩包":e.getMessage();
                    String status=uri==null?"无法读取当前壁纸":restore?"导入失败，继续预览原壁纸":"导入失败";
                    info.setText(reason==null?status:status+"\n"+reason);
                    loaded=restore;
                    apply.setEnabled(restore);
                    startPreview();
                });
            }finally{tmp.delete();runOnUiThread(()->{pick.setEnabled(true);updateBoot();});}
        });
    }
}

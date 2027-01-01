package io.github.chris477966.hypercanvas;

import android.app.AlertDialog;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.io.*;

import static android.view.Gravity.*;

final class Gallery extends LinearLayout {
    final MainActivity a;
    final WallpaperShelf shelf;
    final TextView add;
    final ScrollView page;
    final PosterCarousel carousel;
    volatile int generation;
    Gallery(MainActivity host){
        super(host);a=host;shelf=a.shelf;
        setOrientation(VERTICAL);
        page=new ScrollView(a);page.setVerticalScrollBarEnabled(false);
        setBackgroundColor(Color.TRANSPARENT);
        page.setFillViewport(true);addView(page,a.lp(-1,-1,0));
        LinearLayout body=a.box(true);page.addView(body,-1,-2);
        TextView brand=a.pageTitle("HyperCanvas");
        brand.setPadding(a.dp(20),0,a.dp(20),0);
        brand.setContentDescription("HyperCanvas，我的");
        body.addView(brand);
        carousel=new PosterCarousel(a,body);
        add=a.button("＋  添加新壁纸",17,a::pickWallpaper);
        a.primary(add);SqueegeeTokens.feedback(add);
        LayoutParams action=a.lp(-1,50,0);
        action.setMargins(a.dp(20),0,a.dp(20),0);body.addView(add,action);
    }
    void reload(){
        int id=++generation;
        File preferred=a.dirty?a.selected:carousel.centered();
        if(a.restore!=null&&a.restore.containsKey("center"))
            preferred=new File(shelf.dir,a.restore.getString("center"));
        boolean sample=a.restore!=null?a.restore.getBoolean("sample"):
                !a.dirty&&!carousel.files.isEmpty()&&preferred==null;
        carousel.reset(preferred,sample);
        a.busy=true;a.refresh();
        MainActivity.IO.execute(()->{
            try{
                java.util.List<File> files=shelf.list();
                boolean active=!files.isEmpty()&&shelf.active(files.get(0));
                a.runOnUiThread(()->{
                    if(id!=generation||a.isDestroyed())return;
                    a.busy=false;a.refresh();
                    int i=0;
                    for(File f:files){tile(f,id,active&&i==0);i++;}
                    tile(null,id,false);
                    a.libraryReady();
                });
            }catch(IOException e){a.runOnUiThread(()->{a.busy=false;a.refresh();a.message("无法读取壁纸库");});}
        });
    }
    void tile(File file,int id,boolean active){
        String name=file==null?"蓝调":shelf.title(file);
        if(file!=null&&(name.trim().isEmpty()||"我的壁纸".equals(name)))name="已导入壁纸";
        final String display=name;
        OnLongClickListener remove;
        if(file!=null&&!active){
            remove=v->{
                if(!a.busy)new AlertDialog.Builder(a,android.R.style.Theme_Material_Light_Dialog_Alert)
                    .setTitle("从收藏移除「"+display+"」？").setMessage("原始文件会保留。")
                    .setNegativeButton("取消",null).setPositiveButton("移除",(d,w)->remove(file)).show();
                return true;
            };
        }else remove=null;
        ImageView big=carousel.addCover(file,file==null?"蓝调 · 互动示例":name,active,remove);
        MainActivity.IO.execute(()->{
            if(id!=generation)return;
            Bitmap b;
            if(file==null){
                b=Bitmap.createBitmap(360,756,Bitmap.Config.ARGB_8888);
                new PaperScene().draw(new Canvas(b),360,756,0,0);
            }else b=shelf.read(file);
            a.runOnUiThread(()->{
                if(id!=generation||a.isDestroyed())return;
                carousel.loaded(big,b);
            });
        });
    }
    void remove(File f){
        a.busy=true;a.refresh();
        MainActivity.IO.execute(()->{
            try{
                if(shelf.active(f)||!f.delete())throw new IOException();
                shelf.cover(f).delete();a.prefs.edit().remove(f.getName()).apply();
            }catch(IOException e){a.runOnUiThread(()->a.message("无法移除壁纸"));}
            a.runOnUiThread(()->{if(f.equals(a.selected)&&!f.exists())a.clearSelection();reload();});
        });
    }
}

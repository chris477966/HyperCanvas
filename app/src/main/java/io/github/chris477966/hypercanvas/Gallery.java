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
    final LinearLayout rail, left,right;
    final TextView count,add;
    final HorizontalScrollView scroll;
    volatile int generation;
    static final int INK=0xff1a1512;
    Gallery(MainActivity host){
        super(host);a=host;shelf=a.shelf;
        setOrientation(VERTICAL);setBackgroundColor(Color.WHITE);
        LinearLayout bar=a.box(false);addView(bar,a.lp(-1,74,0));
        bar.setPadding(a.dp(20),0,a.dp(20),0);
        bar.addView(head("墙纸",36),a.lp(0,-1,1));
        TextView settings=a.button("",14,a::settings);settings.setContentDescription("设置");
        a.roundIcon(settings,R.drawable.ic_gear,22,48);bar.addView(settings,a.lp(48,48,0));
        ScrollView page=new ScrollView(a);page.setVerticalScrollBarEnabled(false);
        addView(page,a.lp(-1,0,1));
        LinearLayout body=a.box(true);page.addView(body,-1,-2);
        rail=a.box(false);
        scroll=new HorizontalScrollView(a){
            final Runnable snap=()->{
                if(getChildCount()==0||rail.getChildCount()==0)return;
                int step=rail.getChildAt(0).getWidth()+a.dp(12);
                smoothScrollTo(Math.round(getScrollX()/(float)step)*step,0);
            };
            @Override public void fling(int velocity){
                int step=rail.getChildAt(0).getWidth()+a.dp(12);
                int target=Math.round((getScrollX()+Math.signum(velocity)*step*.36f)/step);
                smoothScrollTo(target*step,0);
            }
            @Override public boolean onTouchEvent(MotionEvent event){
                removeCallbacks(snap);
                boolean handled=super.onTouchEvent(event);
                if(event.getActionMasked()==MotionEvent.ACTION_UP)postDelayed(snap,320);
                return handled;
            }
        };scroll.setHorizontalScrollBarEnabled(false);
        scroll.setPadding(a.dp(20),0,a.dp(8),0);scroll.setClipToPadding(false);
        scroll.addView(rail,-2,-1);body.addView(scroll,a.lp(-1,262,0));
        LinearLayout heading=a.box(false);heading.setPadding(a.dp(20),a.dp(14),a.dp(20),0);
        heading.addView(head("我的收藏",21),a.lp(0,-1,1));
        count=a.text("",14,false);count.setTextColor(0xff6a625c);heading.addView(count);
        body.addView(heading,a.lp(-1,68,0));
        LinearLayout grid=a.box(false);grid.setGravity(TOP);grid.setPadding(a.dp(20),0,a.dp(20),0);
        left=a.box(true);right=a.box(true);
        grid.addView(left,a.lp(0,-2,1));a.gap(grid,14,0);grid.addView(right,a.lp(0,-2,1));
        body.addView(grid,a.lp(-1,-2,0));
        add=a.button("＋  添加新墙纸",17,()->a.pick.performClick());
        add.setBackground(a.shape(INK,30,0));add.setTextColor(Color.WHITE);
        LayoutParams lp=a.lp(-1,54,0);lp.setMargins(a.dp(20),a.dp(8),a.dp(20),a.dp(12));addView(add,lp);
    }
    TextView head(String name,int size){
        TextView t=a.text(name,size,true);t.setTextColor(INK);t.setGravity(START|CENTER_VERTICAL);
        return t;
    }
    FrameLayout card(String title,Runnable click){
        FrameLayout v=new FrameLayout(a);v.setBackground(a.shape(0xffcbb6f2,24,0));v.setClipToOutline(true);
        v.setContentDescription(title);v.setOnClickListener(x->{if(!a.busy)click.run();});return v;
    }
    ImageView photo(FrameLayout frame){
        ImageView v=new ImageView(a);v.setScaleType(ImageView.ScaleType.CENTER_CROP);
        frame.addView(v,-1,-1);return v;
    }
    void reload(){
        int id=++generation;
        rail.removeAllViews();left.removeAllViews();right.removeAllViews();scroll.scrollTo(0,0);
        a.busy=true;a.refresh();
        MainActivity.IO.execute(()->{
            try{
                java.util.List<File> files=shelf.list();
                boolean active=!files.isEmpty()&&shelf.active(files.get(0));
                a.runOnUiThread(()->{
                    if(id!=generation||a.isDestroyed())return;
                    a.busy=false;a.refresh();
                    count.setText(files.size()+" 张");
                    int i=0;
                    for(File f:files){tile(f,i,id,active&&i==0);i++;}
                    tile(null,i,id,false);
                    if(files.isEmpty()){
                        TextView prompt=head("＋",40);prompt.setGravity(CENTER);
                        prompt.setBackground(a.shape(0xfff8b4c8,24,0));
                        prompt.setContentDescription("导入 .tendies");prompt.setOnClickListener(v->add.performClick());
                        right.addView(prompt,a.lp(-1,176,0));
                        right.addView(head("导入 .tendies",15),a.lp(-1,40,0));
                    }
                });
            }catch(IOException e){a.runOnUiThread(()->{a.busy=false;a.refresh();a.message("无法读取墙纸库");});}
        });
    }
    void tile(File file,int index,int id,boolean active){
        String name=file==null?"蓝调":shelf.title(file);
        Runnable open=()->a.openPack(file);
        FrameLayout hero=card(name,open);
        LayoutParams lp=a.lp(Math.max(224,Math.min(370,getResources().getConfiguration().screenWidthDp-68)),262,0);
        lp.rightMargin=a.dp(12);rail.addView(hero,lp);
        ImageView big=photo(hero);
        TextView tag=a.text(file==null?"互动示例":active?"当前方案":"预览",14,true);
        tag.setTextColor(INK);tag.setBackground(a.shape(Color.WHITE,24,0));
        FrameLayout.LayoutParams pill=new FrameLayout.LayoutParams(a.dp(96),a.dp(40),BOTTOM|START);
        pill.setMargins(a.dp(18),0,0,a.dp(18));hero.addView(tag,pill);
        LinearLayout column=index%2==0?left:right;
        FrameLayout tile=card(name,open);ImageView small=photo(tile);
        column.addView(tile,a.lp(-1,index%4==0||index%4==3?236:186,0));
        TextView caption=head(file==null?"蓝调 · 示例":name,16);
        column.addView(caption,a.lp(-1,42,0));a.gap(column,0,10);
        if(file!=null&&!active){
            OnLongClickListener remove=v->{
                if(!a.busy)new AlertDialog.Builder(a,android.R.style.Theme_Material_Light_Dialog_Alert)
                    .setTitle("从收藏移除「"+name+"」？").setMessage("原始文件会保留。")
                    .setNegativeButton("取消",null).setPositiveButton("移除",(d,w)->remove(file)).show();
                return true;
            };
            tile.setOnLongClickListener(remove);hero.setOnLongClickListener(remove);
        }
        MainActivity.IO.execute(()->{
            if(id!=generation)return;
            Bitmap b;
            if(file==null){
                b=Bitmap.createBitmap(360,756,Bitmap.Config.ARGB_8888);
                new PaperScene().draw(new Canvas(b),360,756,0,0);
            }else b=shelf.read(file);
            a.runOnUiThread(()->{
                if(id!=generation||a.isDestroyed())return;
                if(b!=null){big.setImageBitmap(b);small.setImageBitmap(b);}
                else tag.setText("无法预览");
                TextView title=head(name,33);title.setPadding(a.dp(18),0,a.dp(18),0);
                title.setTextColor(Color.WHITE);title.setShadowLayer(10,0,2,0x99000000);
                hero.addView(title,new FrameLayout.LayoutParams(-1,a.dp(78),TOP));
            });
        });
    }
    void remove(File f){
        a.busy=true;a.refresh();
        MainActivity.IO.execute(()->{
            try{
                if(shelf.active(f)||!f.delete())throw new IOException();
                shelf.cover(f).delete();a.prefs.edit().remove(f.getName()).apply();
            }catch(IOException e){a.runOnUiThread(()->a.message("无法移除墙纸"));}
            a.runOnUiThread(this::reload);
        });
    }
}

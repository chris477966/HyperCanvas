package io.github.chris477966.hypercanvas;

import android.app.Instrumentation;
import android.graphics.Bitmap;
import android.os.Bundle;
import java.io.File;

/** Offline, isolated APK only. Output counts; never export package assets or screenshots. */
public class RenderBench extends Instrumentation {
    public void onCreate(Bundle args){start();}
    public void onStart(){
        File[] files=getTargetContext().getFilesDir().listFiles();
        if(files!=null)for(File file:files){
            if(!file.getName().endsWith(".tendies"))continue;
            Bundle result=new Bundle();
            try(Renderer r=new Renderer(file)){
                int ok=0;
                for(String path:r.scene.assets){
                    try{r.texture(path);ok++;}catch(Exception ignored){}
                }
                Bitmap first=r.preview(0);
                if(r.scene.hasUnlock){
                    Bitmap end=r.preview(3000);
                    int delta=0;
                    for(int y=0;y<first.getHeight();y+=2)for(int x=0;x<first.getWidth();x+=2){
                        int a=first.getPixel(x,y),b=end.getPixel(x,y);
                        for(int shift=0;shift<=16;shift+=8){
                            if(Math.abs(((a>>shift)&255)-((b>>shift)&255))>=20){delta++;break;}
                        }
                    }
                    result.putInt("changedPercent",delta*400/(first.getWidth()*first.getHeight()));
                    result.putBoolean("returnsToStartPose",Scene.previewPhase(8000)==0);
                    end.recycle();
                }
                int changed=0;
                for(int t:new int[]{173,537,1245,2517,4321}){
                    Bitmap next=r.preview(t);
                    if(!first.sameAs(next))changed++;
                    next.recycle();
                }
                first.recycle();
                result.putString("sample",file.getName()+" "+ok+"/"+r.scene.assets.size()+" changed="+changed);
            }catch(Exception e){
                result.putString("sample",file.getName()+" skipped "+e.getMessage());
            }
            sendStatus(0,result);
        }
        finish(0,new Bundle());
    }
}

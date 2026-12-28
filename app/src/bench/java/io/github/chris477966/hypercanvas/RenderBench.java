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

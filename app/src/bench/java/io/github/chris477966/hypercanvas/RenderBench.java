package io.github.chris477966.hypercanvas;

import android.app.Instrumentation;
import android.graphics.Bitmap;
import android.os.Bundle;
import java.io.File;
import java.io.IOException;

/** Offline, isolated APK only. Output counts; never export package assets or screenshots. */
public class RenderBench extends Instrumentation {
    boolean checkImport;
    public void onCreate(Bundle args){
        checkImport=args!=null && "true".equals(args.getString("checkImport"));
        start();
    }
    // Only for a fresh disposable testbed with the generated demo fixture.
    void verifyRecovery() throws Exception {
        File dir=getTargetContext().getFilesDir();
        File current=new File(dir,"current.zip");
        File demo=new File(dir,"demo.tendies");
        if(current.exists() || !demo.isFile()) throw new IOException("Need fresh testbed and demo");
        android.content.Intent launch=new android.content.Intent(getTargetContext(),MainActivity.class)
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
        MainActivity a=(MainActivity)startActivitySync(launch);
        try{
            for(File input:new File[]{demo,new File(dir,"missing.tendies")}){
                runOnMainSync(()->a.load(android.net.Uri.fromFile(input)));
                MainActivity.IO.submit(()->{}).get(15,java.util.concurrent.TimeUnit.SECONDS);
                boolean[] ready={false};
                runOnMainSync(()->ready[0]=a.loaded && a.apply.isEnabled() && a.preview!=null
                    && (input==demo || a.info.getText().toString().contains("导入失败")));
                if(!ready[0] || !java.util.Arrays.equals(java.nio.file.Files.readAllBytes(current.toPath()),
                        java.nio.file.Files.readAllBytes(demo.toPath()))) throw new IOException("Recovery failed");
            }
        }finally{runOnMainSync(a::finish);}
    }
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
                    result.putInt("springLayers",r.scene.fades.size());
                    Bitmap middle=r.preview(1600);
                    result.putBoolean("transitionVisible",!first.sameAs(middle));
                    if(!r.scene.fades.isEmpty()){
                        // Hold ambient animation time fixed and substitute legacy easing.
                        for(Scene.Layer l:r.scene.fades)l.alphaPhase=r.phase;
                        Bitmap legacy=Bitmap.createBitmap(middle.getWidth(),middle.getHeight(),Bitmap.Config.ARGB_8888);
                        r.draw(new android.graphics.Canvas(legacy),1600);
                        result.putBoolean("springChangesPixels",!legacy.sameAs(middle));
                        legacy.recycle();
                    }
                    middle.recycle();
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
        Bundle result=new Bundle();
        if(checkImport)try{
            verifyRecovery();
            result.putString("recovery","PASS");
        }catch(Exception e){
            result.putString("recovery",e.toString());
            finish(1,result);
            return;
        }
        finish(0,result);
    }
}

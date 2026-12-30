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
                runOnMainSync(()->a.load(android.net.Uri.fromFile(input),null));
                MainActivity.IO.submit(()->{}).get(15,java.util.concurrent.TimeUnit.SECONDS);
                boolean[] ready={false};
                runOnMainSync(()->ready[0]=a.loaded && a.apply.isEnabled() && a.preview!=null
                    && (input==demo || a.info.getText().toString().contains("导入失败")));
                if(!ready[0] || current.exists() || !java.util.Arrays.equals(java.nio.file.Files.readAllBytes(a.selected.toPath()),
                        java.nio.file.Files.readAllBytes(demo.toPath()))) throw new IOException("Recovery failed");
            }
        }finally{runOnMainSync(a::finish);}
    }
    // Measures frame recording, not GPU presentation. Use the device's native display size.
    void profile(Renderer r,Bundle result)throws IOException{
        Textures tex=r.textures;
        android.util.DisplayMetrics dm=getTargetContext().getResources().getDisplayMetrics();
        android.graphics.RenderNode node=new android.graphics.RenderNode("benchmark");
        node.setPosition(0,0,dm.widthPixels,dm.heightPixels);
        int[] samples=new int[300];
        int startReads=tex.staticReads,peak=0;
        long epoch=android.os.SystemClock.uptimeMillis();
        for(int i=0;i<samples.length;i++){
            long due=epoch+i*1000L/60;
            android.os.SystemClock.sleep(Math.max(0,due-android.os.SystemClock.uptimeMillis()));
            long start=System.nanoTime();
            android.graphics.Canvas canvas=node.beginRecording();
            try{r.draw(canvas,i*1000L/60);}finally{node.endRecording();}
            samples[i]=(int)((System.nanoTime()-start)/1000);
            peak=Math.max(peak,tex.still.size()+tex.frames.size());
        }
        node.discardDisplayList();
        java.util.Arrays.sort(samples);
        result.putInt("recordP95us",samples[284]);
        result.putInt("recordMaxUs",samples[299]);
        result.putInt("peakCacheKiB",peak/1024);
        result.putInt("lateFrames",tex.misses);
        result.putInt("residentReloads",tex.staticReads-startReads);
        result.putInt("decoded",tex.decoded.get());
        result.putInt("fullSize",tex.fullSize);
        result.putInt("cropped",tex.cropped);
        result.putInt("streams",tex.streams.size());
        result.putLong("pssKiB",android.os.Debug.getPss());
        int widest=0,largest=0;
        for(Textures.Tile t:tex.still.snapshot().values())if(t.bitmap.getWidth()>widest){
            widest=t.bitmap.getWidth();largest=t.bitmap.getHeight();
        }
        result.putString("widest",widest+"x"+largest);
    }
    public void onStart(){
        File[] files=getTargetContext().getFilesDir().listFiles();
        if(files!=null)for(File file:files){
            if(!file.getName().endsWith(".tendies"))continue;
            for(boolean night:new boolean[]{false,true}){
            Bundle result=new Bundle();
            try(Renderer r=new Renderer(file,night)){
                result.putBoolean("night",night);
                result.putBoolean("hasSleep",r.scene.hasSleep);
                result.putBoolean("hasUnlock",r.scene.hasUnlock);
                if(r.textures.sequence.size()>100){
                    long started=android.os.SystemClock.uptimeMillis();
                    r.textures.prepare();
                    r.preview(0).recycle();
                    result.putLong("warmMs",android.os.SystemClock.uptimeMillis()-started);
                    profile(r,result);
                    result.putString("sample",file.getName());
                    sendStatus(0,result);
                    continue;
                }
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
                Bitmap still=Bitmap.createBitmap(360,756,Bitmap.Config.ARGB_8888);
                android.graphics.Canvas c=new android.graphics.Canvas(still);
                r.preview(0).recycle();
                r.sleep=1;r.draw(c,0);
                result.putBoolean("sleepChangesPixels",!first.sameAs(still));
                r.sleep=0;r.phase=1;
                for(Scene.Layer l:r.scene.fades)l.alphaPhase=1;
                r.draw(c,0);
                result.putBoolean("homeChangesPixels",!first.sameAs(still));
                if(file.getName().equals("Cipher.tendies")&&!night){
                    result.putBoolean("clockFilled",(first.getPixel(180,122)&0xffffff)==0);
                    result.putBoolean("clockRounded",(first.getPixel(20,50)&0xffffff)!=0);
                    Bitmap grid=Bitmap.createBitmap(360,756,Bitmap.Config.ARGB_8888);
                    r.draw(new android.graphics.Canvas(grid),60000);
                    int lines=0;
                    boolean darker=false;
                    for(int x=0;x<360;x++){
                        boolean dark=android.graphics.Color.red(grid.getPixel(x,400))<175;
                        if(dark&&!darker)lines++;
                        darker=dark;
                    }
                    result.putInt("verticalLines",lines);
                    r.draw(c,180000);
                    result.putBoolean("cycleMatches",grid.sameAs(still));
                    r.draw(c,181000);
                    result.putBoolean("stillMoving",!grid.sameAs(still));
                    grid.recycle();
                }
                still.recycle();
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

package io.github.chris477966.hypercanvas;
import java.io.*;
import javax.imageio.ImageIO;
public class Check {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        ColorSampling colors = new ColorSampling();
        check(!colors.start(1,false) && !colors.start(5,true));
        check(!colors.start(254,true) && colors.start(255,true));
        check(!colors.start(900,true));
        colors.finish(901,false);
        check(!colors.start(1400,true) && colors.start(1401,true));
        colors.finish(1420,true);
        check(!colors.start(5000,true));
        ColorSampling retry = new ColorSampling();
        check(!retry.start(1,true));
        for(int i=1;i<=3;i++){
            check(retry.start(i*1000,true));
            retry.finish(i*1000,false);
        }
        check(!retry.start(5000,true));
        Scene.Spring spring=new Scene.Spring(2,50,300,.8);
        check(spring.progress(0)==0 && spring.progress(800)==1);
        check(Math.abs(spring.progress(200)-(1-3*Math.exp(-2)+2*Math.exp(-3)))<1e-5);
        check(Math.abs(new Scene.Spring(1,20,100,1).progress(100)-(1-2/Math.E))<1e-5);
        check(new Scene.Spring(1,10,100,1).progress(100)>.3);
        Scene.Node node=new Scene.Node("CALayer");
        node.put("transform","rotate(90deg) scale(0.25, 0.5, 1)");
        Scene.Layer test=new Scene.Layer(node);
        check(Math.abs(test.at("transform.rotation.z",0,0)-Math.PI/2)<1e-5);
        check(test.at("transform.scale.x",1,0)==.25f && test.at("transform.scale.y",1,0)==.5f);
        Scene.Node spec=new Scene.Node("CAKeyframeAnimation");
        spec.put("duration","1");spec.put("additive","1");
        Track offset=new Track(spec);offset.values.add(1f);offset.values.add(3f);
        check(offset.value(500,10)==12);
        spec.put("repeatDuration","inf");
        check(offset.value(1500,10)==12 && offset.value(2000,10)==11);
        spec.put("autoreverses","1");
        check(offset.value(2750,10)==12.5f && offset.value(3250,10)==12.5f);
        Scene.Node replicator=new Scene.Node("CAReplicatorLayer");
        replicator.put("instanceCount","45");replicator.put("instanceDelay","0.25");
        replicator.put("instanceTransform","translate(0, 50, 0) rotate(45deg) scale(0.5)");
        Scene.Copies copies=new Scene.Layer(replicator).copies;
        check(copies.count==45 && copies.delay==.25f && copies.steps.size()==3);
        check(copies.steps.get(0)[2]==50 && copies.steps.get(1)[1]==45 && copies.steps.get(2)[2]==.5f);
        for(String path:args){
            File file=new File(path);
            try(Scene s=new Scene(file)){
                if(file.getName().equals("Cipher.tendies")){
                    check(s.hasSleep&&s.hasUnlock&&s.assets.size()==47);
                    try(Scene night=new Scene(file,true)){
                        check(night.hasSleep&&night.hasUnlock);
                        java.util.Map<String,Scene.Layer> dayIds=new java.util.HashMap<>(),nightIds=new java.util.HashMap<>();
                        s.roots.get(0).index(dayIds);night.roots.get(0).index(nightIds);
                        check(dayIds.get("#1").lock.get("opacity")==0 && nightIds.get("#1").lock.get("opacity")==1);
                    }
                }
                if(file.getName().equals("emoji.zip")){
                    check(s.hasSleep && s.hasUnlock);
                    float[] yellow={.9083f,.7409f,.2974f,1},black={0,0,0,1};
                    check(Scene.keepBaseColor("false",yellow,black));
                    check(!Scene.keepBaseColor("true",yellow,black));
                    check(!Scene.keepBaseColor("",yellow,black));
                    check(!Scene.keepBaseColor("false",yellow,yellow));
                    int different=0, backgrounds=0;
                    java.util.ArrayDeque<Scene.Layer> all=new java.util.ArrayDeque<>(s.roots);
                    while(!all.isEmpty()){
                        Scene.Layer l=all.remove();
                        all.addAll(l.children);
                        if(java.util.Arrays.equals(l.background,yellow)){
                            check(l.sleepColor==null);
                            backgrounds++;
                        }
                        for(String k:l.sleep.keySet()){
                            float end=l.pose(k,0,0,-1);
                            check(l.blended(k,0,0,1,1)==end && l.blended(k,0,0,0,1)==end);
                            if(l.pose(k,0,0,1)!=end)different++;
                        }
                    }
                    check(different>0 && backgrounds>0);
                }
                if(file.getName().equals("demo.tendies")){
                    check(!s.roots.get(0).bottomUp());
                    check(s.interval==500);
                    Scene.Layer l=s.roots.get(0);
                    check(l.imageAt(0).endsWith("a.png")&&l.imageAt(500).endsWith("b.png")&&l.imageAt(1000).endsWith("a.png"));
                }
                if(file.getName().equals("orbit.tendies")){
                    Scene.Layer l=s.roots.get(1).children.get(0);
                    check(s.tracks==4&&s.layers==3&&s.assets.size()==2);
                    check(l.at("position.x",0,500)==300&&l.at("position.x",0,250)==200);
                    check(l.at("opacity",0,0)==1&&l.at("opacity",0,2000)==.5f&&l.at("opacity",0,4000)==1);
                }
                if(file.getName().equals("Apollo15.tendies")){
                    check(s.hasUnlock&&s.gradients==3&&s.fades.size()==3);
                    s.previewAt(1600);
                    for(Scene.Layer l:s.fades)check(Math.abs(l.alphaPhase-spring.progress(200))<1e-5);
                    s.previewAt(6100);
                    for(Scene.Layer l:s.fades)check(Math.abs(l.alphaPhase+spring.progress(200)-1)<1e-5);
                    s.previewAt(8000);
                    for(Scene.Layer l:s.fades)check(l.alphaPhase==0);
                    check(s.roots.get(1).bottomUp());
                    Scene.Layer craft=s.roots.get(1).children.get(1);
                    check(s.roots.get(1).bounds[3]-craft.pose("position.y",0,0,0)==683);
                    check(s.hasSleep);
                    check(craft.pose("position.x",0,0,-1)==76);
                    check(craft.pose("position.x",0,0,-.5f)==96);
                    check(craft.pose("position.x",0,0,Scene.previewPhase(0))==116);
                    check(craft.pose("position.x",0,3000,Scene.previewPhase(3000))==-401);
                    check(craft.pose("bounds.size.width",0,3000,1)>1600);
                    check(Scene.previewPhase(8000)==0);
                }
                if(file.getName().equals("HarmonyOSEmoji.tendies")){
                    Scene.Layer backdrop=s.roots.get(0).children.get(0);
                    check(backdrop.background[0]==.9083f && backdrop.sleepColor==null);
                    Scene.Layer group=s.roots.get(1).children.get(0);
                    check(group.children.size()==6);
                    int left=0,right=0;
                    for(Scene.Layer emoji:group.children){
                        float x=emoji.pose("position.x",0,0,1)-group.bounds[0];
                        float scale=emoji.pose("transform.scale.xy",1,0,1);
                        float size=scale*emoji.pose("bounds.size.width",0,0,1);
                        check(Math.abs(size-103.6464f)<.01f);
                        if(x<40)left++;
                        if(x>350)right++;
                    }
                    check(left==3 && right==3);
                    Scene.Layer first=group.children.get(0);
                    check(first.pose("transform.scale.xy",1,0,0)==.7f);
                    check(Math.abs(first.pose("transform.rotation.z",0,0,1)-.69648f)<.001);
                    check(Math.abs(first.pose("transform.scale.xy",1,0,-1)-.9f)<.001);
                }
                int count=0;
                for(String asset:s.assets){
                    try(InputStream data=s.openImage(asset)){
                        if(ImageIO.read(data)!=null)count++;
                        else System.out.println("unreadable "+file.getName()+" "+asset.substring(asset.lastIndexOf('/')+1));
                    }
                }
                if(file.getName().equals("large.tendies"))check(count==2);
                System.out.printf("%s layers=%d tracks=%d decoded=%d/%d%n",file.getName(),s.layers,s.tracks,count,s.assets.size());
            }catch(IOException ex){
                if(!path.contains("/packs/"))throw ex;
                System.out.println(file.getName()+" skipped "+ex.getMessage());
            }
        }
    }
}

package io.github.chris477966.hypercanvas;
import java.io.*;
import javax.imageio.ImageIO;
public class Check {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args)throws Exception{
        for(String path:args){
            File file=new File(path);
            try(Scene s=new Scene(file)){
                if(file.getName().equals("demo.tendies")){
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
                    check(s.hasUnlock&&s.gradients==3);
                    Scene.Layer craft=s.roots.get(1).children.get(1);
                    check(craft.pose("position.x",0,0,Scene.previewPhase(0))==116);
                    check(craft.pose("position.x",0,3000,Scene.previewPhase(3000))==-401);
                    check(craft.pose("bounds.size.width",0,3000,1)>1600);
                    check(Scene.previewPhase(8000)==0);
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

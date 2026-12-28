package io.github.chris477966.hypercanvas;
import java.io.*;
import javax.imageio.ImageIO;
public class Check {
    public static void main(String[] args)throws Exception{
        for(String path:args){
            File f=new File(path);
            try(Scene s=new Scene(f)){
                if(s.index(0)!=0 || s.index(500)!=1 && f.getName().equals("demo.tendies"))
                    throw new AssertionError();
                for(int i=0;i<s.frames.size();i++)
                    if(ImageIO.read(new ByteArrayInputStream(s.frame(i)))==null) throw new AssertionError(path);
                System.out.println(f.getName()+" "+s.frames.size()+" "+s.seconds);
            }catch(IOException e){
                if(f.getName().equals("demo.tendies"))throw e;
                System.out.println(f.getName()+" "+e.getMessage());
            }
        }
    }
}

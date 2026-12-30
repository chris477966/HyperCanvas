package io.github.chris477966.hypercanvas;

import android.content.*;
import android.graphics.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.security.MessageDigest;

/** All disk operations run on MainActivity.IO. Packs are immutable after import. */
final class WallpaperShelf {
    final File dir,current;
    final boolean dark;
    final SharedPreferences prefs;
    WallpaperShelf(Context c,File active,SharedPreferences p){
        dark=Renderer.night(c);
        dir=new File(c.getFilesDir(),"shelf");current=active;prefs=p;
    }
    static String key(File file)throws IOException{
        try{
            MessageDigest hash=MessageDigest.getInstance("SHA-256");
            try(InputStream in=new FileInputStream(file)){
                byte[] buf=new byte[65536];int n;
                while((n=in.read(buf))!=-1)hash.update(buf,0,n);
            }
            return new java.math.BigInteger(1,hash.digest()).toString(16);
        }catch(java.security.NoSuchAlgorithmException e){throw new AssertionError(e);}
    }
    File cover(File f){return new File(dir,f.getName()+(dark?".v5-night.jpg":".v5-day.jpg"));}
    String title(File f){return prefs.getString(f.getName(),"我的壁纸");}
    String activeName;
    boolean active(File f)throws IOException{
        if(!current.exists())return false;
        if(activeName==null)activeName=key(current)+".zip";
        return activeName.equals(f.getName());
    }
    File add(File src,String name,Bitmap bitmap)throws IOException{
        Files.createDirectories(dir.toPath());
        if(src.equals(current)&&activeName==null)activeName=key(src)+".zip";
        File f=new File(dir,src.equals(current)?activeName:key(src)+".zip");
        if(!f.exists()){
            if(src.equals(current)){
                File tmp=new File(dir,"migration.tmp");
                try{
                    Files.copy(src.toPath(),tmp.toPath(),StandardCopyOption.REPLACE_EXISTING);
                    Files.move(tmp.toPath(),f.toPath(),StandardCopyOption.ATOMIC_MOVE);
                }finally{tmp.delete();}
            }else Files.move(src.toPath(),f.toPath(),StandardCopyOption.ATOMIC_MOVE);
            prefs.edit().putString(f.getName(),name).commit();
        }
        if(bitmap!=null)saveCover(f,bitmap);
        return f;
    }
    void saveCover(File f,Bitmap b){
        try(OutputStream out=new FileOutputStream(cover(f))){b.compress(Bitmap.CompressFormat.JPEG,90,out);}
        catch(IOException ignored){cover(f).delete();}
    }
    List<File> list()throws IOException{
        Files.createDirectories(dir.toPath());
        File[] entries=dir.listFiles((d,n)->n.endsWith(".zip"));
        if(entries==null)throw new IOException();
        Arrays.sort(entries,Comparator.comparingLong(File::lastModified).reversed());
        List<File> files=new ArrayList<>(Arrays.asList(entries));
        if(current.exists()){
            for(File f:entries)if(active(f)){files.remove(f);files.add(0,f);return files;}
            File old=add(current,prefs.getString("title","我的壁纸"),null);
            files.remove(old);files.add(0,old);
        }
        return files;
    }
    Bitmap read(File f){
        Bitmap b=BitmapFactory.decodeFile(cover(f).getPath());
        if(b!=null)return b;
        try(Renderer r=new Renderer(f,dark)){
            b=r.preview(0);saveCover(f,b);return b;
        }catch(Exception e){return null;}
    }
    void apply(Context c,File f)throws IOException{
        if(active(f))return;
        File tmp=new File(dir,"apply.tmp");
        Files.deleteIfExists(tmp.toPath());
        try{
            Files.copy(f.toPath(),tmp.toPath());
            BootScene.save(c,current,false);
            Files.move(tmp.toPath(),current.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            activeName=f.getName();
            prefs.edit().putString("title",title(f)).commit();
        }finally{tmp.delete();}
    }
}

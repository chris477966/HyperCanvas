package io.github.chris477966.hypercanvas;

import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.net.URLDecoder;
import javax.xml.parsers.SAXParserFactory;
import org.xml.sax.*;
import org.xml.sax.helpers.DefaultHandler;

/** Read only, no filesystem extraction or script evaluation. */
final class Scene implements Closeable {
    final ZipFile zip;
    final List<String> frames = new ArrayList<>();
    double seconds;
    boolean scripts;
    int tracks;

    Scene(File file) throws Exception {
        zip = new ZipFile(file);
        try {
            long budget = 0;
            if (zip.size()>6000) throw new IOException("文件数量超限");
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while(entries.hasMoreElements()){
                ZipEntry e = entries.nextElement();
                String name = e.getName();
                if(name.startsWith("__MACOSX/")) continue;
                if(name.endsWith(".js")) scripts = true;
                if(!name.equals("main.caml") && !name.endsWith("/main.caml")) continue;
                if(e.getSize()<0 || e.getSize()>4194304 || (budget+=e.getSize())>16777216)
                    throw new IOException("CAML 超限");
                byte[] raw = read(e,4194304);
                String xml = new String(raw,"UTF-8");
                if(xml.contains("<!DOCTYPE") || xml.contains("<!ENTITY")) throw new IOException("不允许 DTD");
                SAXParserFactory factory = SAXParserFactory.newInstance();
                factory.setNamespaceAware(true);
                String base = name.substring(0,name.lastIndexOf('/')+1);
                factory.newSAXParser().parse(new InputSource(new StringReader(xml)),new DefaultHandler(){
                    List<String> seq;
                    double time;
                    int depth,start;
                    public void startElement(String uri,String tag,String q,Attributes a)throws SAXException{
                        if(++depth>96) throw new SAXException("XML 层级超限");
                        if(seq==null && "contents".equals(a.getValue("keyPath"))
                                && "CAKeyframeAnimation".equals(a.getValue("type"))){
                            seq=new ArrayList<>();
                            start=depth;
                            time=Double.parseDouble(a.getValue("duration"));
                        } else if(seq!=null && "CGImage".equals(tag) && a.getValue("src")!=null){
                            if(seq.size()>=1500) throw new SAXException("帧数超限");
                            try{
                                String src=URLDecoder.decode(a.getValue("src").replace("+","%2B"),"UTF-8");
                                if(src.length()>512 || src.contains("..") || src.contains(":") || src.startsWith("/"))
                                    throw new IOException("非法资源引用");
                                seq.add(base+src);
                            } catch(IOException ex){throw new SAXException(ex);}
                        }
                    }
                    public void endElement(String uri,String tag,String q){
                        if(seq!=null && depth==start){
                            if(seq.size()>1 && time>0 && time<=3600){
                                tracks++;
                                if(seq.size()>frames.size()){
                                    frames.clear(); frames.addAll(seq); seconds=time;
                                }
                            }
                            seq=null;
                        }
                        depth--;
                    }
                });
            }
            if(frames.isEmpty()) throw new IOException("未找到可播放的图片序列，暂不支持此包");
            for(String path:frames) if(zip.getEntry(path)==null) throw new IOException("帧资源缺失");
        } catch(Exception ex){zip.close();throw ex;}
    }
    byte[] read(ZipEntry entry,int limit)throws IOException{
        long size=entry.getSize();
        if(size<1 || size>limit) throw new IOException("资源大小超限");
        try(DataInputStream in=new DataInputStream(zip.getInputStream(entry))){
            byte[] data=new byte[(int)size];
            in.readFully(data);
            if(in.read()!=-1) throw new IOException("资源长度异常");
            return data;
        }
    }
    byte[] frame(int n)throws IOException{return read(zip.getEntry(frames.get(n)),8388608);}
    int index(long millis){return (int)((millis%(seconds*1000))/(seconds*1000)*frames.size())%frames.size();}
    public void close()throws IOException{zip.close();}
}

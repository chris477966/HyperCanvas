package io.github.chris477966.hypercanvas;

import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.net.URLDecoder;
import javax.xml.parsers.SAXParserFactory;
import org.xml.sax.*;
import org.xml.sax.helpers.DefaultHandler;

/** Parses only declarative layer content. No extraction, scripting or external references. */
final class Scene implements Closeable {
    final ZipFile zip;
    final List<Layer> roots=new ArrayList<>();
    final Set<String> assets=new HashSet<>();
    int tracks,layers,unsupported,groups;
    boolean scripts;
    int nodes;
    boolean hasUnlock,hasSleep;
    int gradients;
    // The app demonstrates the original poses. The service normally follows Keyguard.
    static float previewPhase(long ms){
        long t=ms%8000;
        return ease(Math.min(t-1400,6800-t)/900f);
    }
    static float ease(float t){
        t=Math.max(0,Math.min(1,t));
        return t*t*(3-2*t);
    }
    // Normalized displacement from rest, with time in seconds.
    static final class Spring {
        final double decay, discriminant, duration;
        Spring(double mass,double damping,double stiffness,double duration){
            decay=damping/(2*mass);
            discriminant=decay*decay-stiffness/mass;
            this.duration=duration;
        }
        static Spring read(Node n){
            if(n==null || !"CASpringAnimation".equals(n.attr("type")) ||
               !"opacity".equals(n.attr("keyPath")) || n.number("velocity",0)!=0)return null;
            double m=n.number("mass",1), d=n.number("damping",10),
                   k=n.number("stiffness",100), t=n.number("duration",0);
            if(!(m>0 && d>0 && k>0 && t>0 && t<=1.2 && Double.isFinite(m+d+k)))return null;
            return new Spring(m,d,k,t);
        }
        float progress(long ms){
            double t=ms/1000.0;
            if(t<=0)return 0;
            if(t+1e-7>=duration)return 1;
            double w=Math.sqrt(Math.abs(discriminant)), residual;
            if(w<1e-6)residual=Math.exp(-decay*t)*(1+decay*t);
            else if(discriminant<0)
                residual=Math.exp(-decay*t)*(Math.cos(w*t)+decay/w*Math.sin(w*t));
            else residual=((decay+w)*Math.exp((w-decay)*t)
                          -(decay-w)*Math.exp(-(w+decay)*t))/(2*w);
            return (float)Math.max(0,Math.min(1,1-residual));
        }
    }
    final List<Layer> fades=new ArrayList<>();
    void bindFades(Node root,Map<String,Layer> byId){
        Node transitions=root.child("stateTransitions");
        if(transitions==null)return;
        for(Node tr:transitions.children){
            String to=tr.attr("toState"),from=tr.attr("fromState");
            boolean unlock=to.equals("Unlock");
            if(!unlock&&!to.equals("Locked"))continue;
            boolean exact=from.equals(unlock?"Locked":"Unlock");
            Node elements=tr.child("elements");
            if((!exact&&!from.equals("*"))||elements==null)continue;
            for(Node e:elements.children){
                Layer l=byId.get(e.attr("targetId"));
                if(l==null||!l.home.containsKey("opacity")||!"opacity".equals(e.attr("key")))continue;
                Spring spring=Spring.read(e.child("animation"));
                if(spring==null)continue;
                if(l.enter==null&&l.exit==null)fades.add(l);
                if(unlock){if(exact||l.enter==null)l.enter=spring;}
                else if(exact||l.exit==null)l.exit=spring;
            }
        }
    }
    float previewAt(long ms){
        long t=ms%8000;
        boolean unlock=t>=1400&&t<5900;
        long elapsed=unlock?t-1400:t<1400?t+2100:t-5900;
        for(Layer l:fades)l.fade(unlock,elapsed,unlock?0:1);
        return previewPhase(ms);
    }
    void bindStates(Node root,Layer layer){
        Node states=root.child("states");
        if(states==null)return;
        layer.wallpaperStates=true;
        Map<String,Layer> byId=new HashMap<>();
        layer.index(byId);
        for(Node state:states.children){
            String name=state.attr("name");
            boolean home=name.equals("Unlock")||name.equals("Home");
            boolean sleep=name.equals("Sleep");
            if(!home&&!sleep&&!name.equals("Locked")&&!name.equals("Lock"))continue;
            Node elements=state.child("elements");
            if(elements==null)continue;
            for(Node e:elements.children){
                Layer target=byId.get(e.attr("targetId"));
                Node v=e.child("value");
                if(target==null||v==null||!e.tag.equals("LKStateSetValue"))continue;
                String key=e.attr("keyPath");
                if(key.equals("backgroundColor") && sleep){
                    float[] color=tuple(v.get("value"),0,0,0,1);
                    // Emoji compatibility: do not latch a non-final black transition
                    // over a colored layer. Explicit final black remains a valid pose.
                    if(!keepBaseColor(e.attr("final"),target.background,color))
                        target.sleepColor=color;
                    hasSleep=true;
                    continue;
                }
                if(!Arrays.asList("position.x","position.y","bounds.size.width","bounds.size.height","opacity","transform.scale.xy","transform.rotation.z").contains(key))continue;
                float n=v.number("value",Float.NaN);
                if(!Float.isFinite(n))continue;
                (sleep?target.sleep:home?target.home:target.lock).put(key,n);
                if(sleep)hasSleep=true;
                if(home){hasUnlock=true;interval=33;}
            }
        }
        bindFades(root,byId);
    }
    long interval=500;
    void add(Layer layer,Track track){
        if(track==null){unsupported++;return;}
        tracks++;
        layer.animations.add(track);
        // Uniform image sequences need no redraw between changes.
        long delay=33;
        if(!track.images.isEmpty() && track.times.isEmpty() && track.spec.number("speed",1)==1)
            delay=Math.max(33,Math.round(track.duration*1000/track.images.size()));
        interval=Math.min(interval,delay);
    }

    static class Node extends HashMap<String,String>{
        String tag;
        List<Node> children=new ArrayList<>();
        Node(String name){tag=name;}
        Node child(String name){
            for(Node c:children)if(c.tag.equals(name))return c;
            return null;
        }
        String attr(String key){return getOrDefault(key,"");}
        float number(String key,float fallback){return scalar(get(key),fallback);}
        boolean flag(String key){return "1".equals(get(key))||"true".equals(get(key));}
    }
    static float scalar(String s,float fallback){
        if(s!=null)try{
            float v=Float.parseFloat(s);
            if(Float.isFinite(v) && Math.abs(v)<1e8)return v;
        }catch(NumberFormatException ignored){}
        return fallback;
    }
    static boolean keepBaseColor(String flag,float[] base,float[] sleep){
        return "false".equals(flag) && base!=null && base[3]>0
            && (base[0]>0||base[1]>0||base[2]>0)
            && sleep[0]==0 && sleep[1]==0 && sleep[2]==0 && sleep[3]==1;
    }
    static float[] tuple(String s,float... defaults){
        if(s==null)return defaults;
        String[] parts=s.trim().split("[ ,]+",6);
        for(int i=0;i<Math.min(parts.length,defaults.length);i++)
            defaults[i]=scalar(parts[i],defaults[i]);
        return defaults;
    }
    static class Layer {
        final Node props;
        final List<Layer> children=new ArrayList<>();
        final List<Track> animations=new ArrayList<>();
        String image;
        // Stateful wallpaper exports may explicitly use a bottom-left origin.
        boolean wallpaperStates;
        boolean bottomUp(){
            return ("0".equals(props.get("geometryFlipped"))||"false".equals(props.get("geometryFlipped")))
                && wallpaperStates;
        }
        Node colors;
        Spring enter,exit;
        float alphaPhase,alphaFrom;
        void fade(boolean unlock,long elapsed,float start){
            Spring spring=unlock?enter:exit;
            float p=spring==null?ease(elapsed/900f):spring.progress(elapsed);
            alphaPhase=start+((unlock?1:0)-start)*p;
        }
        final Map<String,Float> lock=new HashMap<>(),home=new HashMap<>(),sleep=new HashMap<>();
        void index(Map<String,Layer> byId){
            if(props.containsKey("id"))byId.put(props.get("id"),this);
            for(Layer c:children)c.index(byId);
        }
        float blended(String key,float fallback,long ms,float phase,float amount){
            if(amount<=0)return pose(key,fallback,ms,phase);
            float end=pose(key,fallback,ms,-1);
            if(amount>=1)return end;
            float start=pose(key,fallback,ms,phase);
            return start+(end-start)*amount;
        }
        float pose(String key,float fallback,long ms,float phase){
            float base=at(key,fallback,ms);
            float a=lock.getOrDefault(key,base), b=home.getOrDefault(key,a);
            // Negative phase interpolates from Locked (0) to Sleep (-1).
            if(phase<0)return a+(sleep.getOrDefault(key,a)-a)*Math.min(1,-phase);
            // Retain ambient opacity animation while fading between poses.
            if(key.equals("opacity")&&a>0&&lock.containsKey(key)){
                for(Track t:animations)if(t.key.equals(key))
                    return Math.min(1,base*(a+(b-a)*phase)/a);
            }
            return a+(b-a)*phase;
        }
        float[] bounds,pos,anchor,background,sleepColor;
        Layer(Node n){
            props=n;
            if(n.containsKey("backgroundColor"))background=tuple(n.get("backgroundColor"),0,0,0,1);
            bounds=tuple(n.get("bounds"),0,0,0,0);
            pos=tuple(n.get("position"),bounds[2]/2,bounds[3]/2);
            anchor=tuple(n.get("anchorPoint"),.5f,.5f);
        }
        float at(String key,float fallback,long ms){
            float value=props.number(key,fallback);
            for(Track t:animations)if(t.key.equals(key))value=t.value(ms,value);
            return value;
        }
        String imageAt(long ms){
            String result=image;
            for(Track t:animations)if(!t.images.isEmpty()){
                float p=t.progress(ms);
                if(p>=0)result=t.images.get(t.slot(p,t.images.size(),true));
            }
            return result;
        }
    }

    Scene(File file)throws Exception{
        zip=new ZipFile(file);
        try{
            if(zip.size()>6000)throw new IOException("文件数量超限");
            Map<String,List<String>> sets=new TreeMap<>();
            long budget=0;
            Enumeration<? extends ZipEntry> it=zip.entries();
            while(it.hasMoreElements()){
                ZipEntry entry=it.nextElement();
                String path=entry.getName();
                if(path.startsWith("__MACOSX/"))continue;
                if(path.endsWith(".js"))scripts=true;
                if(!path.equals("main.caml")&&!path.endsWith("/main.caml"))continue;
                if(entry.getSize()<0||(budget+=entry.getSize())>16777216)throw new IOException("CAML 超限");
                String dir=path.substring(0,path.lastIndexOf('/')+1);
                String group=dir.substring(0,dir.lastIndexOf('/',dir.length()-2)+1);
                sets.computeIfAbsent(group,k->new ArrayList<>()).add(path);
            }
            groups=sets.size();
            for(List<String> files:sets.values()){
                files.sort(Comparator.comparingInt(Scene::order));
                for(String path:files){
                    Node doc=parse(new String(read(zip.getEntry(path),4194304),"UTF-8"));
                    for(Node n:doc.children)if(isLayer(n)){
                        Layer root=layer(n,path.substring(0,path.lastIndexOf('/')+1));
                        bindStates(n,root);
                        n.children.clear();
                        roots.add(root);
                    }
                }
                if((tracks>0||hasUnlock)&&!assets.isEmpty())return;
                fades.clear();roots.clear();assets.clear();hasUnlock=hasSleep=false;gradients=0;tracks=layers=unsupported=0;interval=500;
            }
            throw new IOException("未找到支持的图片动画，未替换原壁纸");
        }catch(Exception ex){zip.close();throw ex;}
    }
    static int order(String path){
        String name=path.toLowerCase(Locale.ROOT);
        return name.contains("_background")?0:name.contains("_foreground")?2:1;
    }
    static boolean isLayer(Node n){return n.tag.startsWith("CA")&&n.tag.endsWith("Layer");}
    Node parse(String xml)throws Exception{
        if(xml.contains("<!DOCTYPE")||xml.contains("<!ENTITY"))throw new IOException("不允许 DTD");
        SAXParserFactory factory=SAXParserFactory.newInstance();
        factory.setNamespaceAware(true);
        Deque<Node> stack=new ArrayDeque<>();
        stack.push(new Node("doc"));
        factory.newSAXParser().parse(new InputSource(new StringReader(xml)),new DefaultHandler(){
            public void startElement(String uri,String tag,String q,Attributes a)throws SAXException{
                if(stack.size()>80||++nodes>45000||a.getLength()>100)throw new SAXException("场景过大");
                Node n=new Node(tag);
                for(int i=0;i<a.getLength();i++)n.put(a.getLocalName(i),a.getValue(i));
                stack.peek().children.add(n);stack.push(n);
            }
            public void endElement(String uri,String tag,String q){stack.pop();}
        });
        Node doc=stack.pop();
        return doc.child("caml")==null?doc:doc.child("caml");
    }
    String asset(String base,Node n)throws IOException{
        if(n==null)return null;
        if(!n.containsKey("src"))n=n.child("CGImage");
        if(n==null||!n.containsKey("src"))return null;
        String src=URLDecoder.decode(n.get("src").replace("+","%2B"),"UTF-8");
        if(src.length()>512||src.contains("..")||src.contains(":")||src.startsWith("/"))
            throw new IOException("非法资源引用");
        String path=base+src;
        if(zip.getEntry(path)==null){unsupported++;return null;}
        assets.add(path);return path;
    }
    Layer layer(Node n,String base)throws IOException{
        if(++layers>512)throw new IOException("图层超限");
        Layer l=new Layer(n);
        l.image=asset(base,n.child("contents"));
        Node animations=n.child("animations");
        if(animations!=null)for(Node a:animations.children){
            if("position".equals(a.get("keyPath"))){
                add(l,Track.component(this,base,a,0));
                add(l,Track.component(this,base,a,1));
            }else add(l,Track.create(this,base,a));
        }
        Node children=n.child("sublayers");
        if(children!=null)for(Node c:children.children)if(isLayer(c))l.children.add(layer(c,base));
        l.children.sort(Comparator.comparingDouble(c->c.props.number("zPosition",0)));
        if(n.tag.equals("CAGradientLayer")){
            Node colors=n.child("colors");
            if(colors!=null&&colors.children.size()>=2&&colors.children.size()<=128){
                l.colors=colors;gradients++;
            }
        }
        n.children.removeIf(child->!child.tag.equals("states")&&!child.tag.equals("stateTransitions"));
        return l;
    }
    // BitmapFactory reads the header and pixels in separate passes. Reopen the
    // entry instead of buffering the complete encoded image on the Java heap.
    InputStream openImage(String path)throws IOException{
        ZipEntry e=zip.getEntry(path);
        if(e==null||e.getSize()<1)throw new IOException("图片缺失或为空");
        if(e.getSize()>64L*1024*1024)throw new IOException("单张图片超过 64 MiB，壁纸包总大小限制为 128 MiB");
        return new FilterInputStream(zip.getInputStream(e)){
            long left=e.getSize();
            public int read()throws IOException{
                if(left==0)return -1;
                int v=super.read();
                if(v>=0)left--;
                return v;
            }
            public int read(byte[] b,int off,int len)throws IOException{
                if(len==0)return 0;
                if(left==0)return -1;
                int n=super.read(b,off,(int)Math.min(left,len));
                if(n>0)left-=n;
                return n;
            }
            public long skip(long count)throws IOException{
                long n=super.skip(Math.max(0,Math.min(count,left)));
                left-=n;
                return n;
            }
        };
    }
    byte[] read(ZipEntry entry,int limit)throws IOException{
        long size=entry.getSize();
        if(size<1||size>limit)throw new IOException("资源大小超限");
        try(DataInputStream in=new DataInputStream(zip.getInputStream(entry))){
            byte[] data=new byte[(int)size];
            in.readFully(data);
            if(in.read()!=-1)throw new IOException("资源长度异常");
            return data;
        }
    }
    public void close()throws IOException{zip.close();}
}

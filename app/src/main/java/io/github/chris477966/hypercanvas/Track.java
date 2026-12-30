package io.github.chris477966.hypercanvas;

import java.io.IOException;
import java.util.*;
import static io.github.chris477966.hypercanvas.Scene.Node;

final class Track {
    final String key;
    final Node spec;
    final List<String> images=new ArrayList<>();
    final List<Float> values=new ArrayList<>(),times=new ArrayList<>();
    final float duration;
    Track(Node a){
        spec=a;key=a.attr("keyPath");duration=a.number("duration",0);
    }
    static Track component(Scene scene,String base,Node original,int axis)throws IOException{
        Node a=new Node(original.tag);
        a.putAll(original);
        a.put("keyPath",axis==0?"position.x":"position.y");
        Node values=original.child("values");
        if(values==null)return null;
        Node projected=new Node("values");
        for(Node v:values.children){
            float[] point=Scene.tuple(v.get("value"),Float.NaN,Float.NaN);
            Node num=new Node("real");
            num.put("value",Float.toString(point[axis]));
            projected.children.add(num);
        }
        a.children.add(projected);
        if(original.child("keyTimes")!=null)a.children.add(original.child("keyTimes"));
        return create(scene,base,a);
    }
    static Track create(Scene scene,String base,Node a)throws IOException{
        Track t=new Track(a);
        String type=a.getOrDefault("type",a.tag);
        if(t.duration<=0||t.duration>3600||
            !(type.equals("CAKeyframeAnimation")||type.equals("CABasicAnimation")))return null;
        if(!Arrays.asList("contents","opacity","cornerRadius","borderWidth","position.x","position.y","transform.rotation.z",
            "transform.rotation","transform.scale","transform.scale.xy","transform.scale.x",
            "transform.scale.y","bounds.size.width","bounds.size.height","hidden").contains(t.key))return null;
        Node list=a.child("values");
        if(list!=null){
            if(list.children.size()>1500)throw new IOException("关键帧超限");
            for(Node v:list.children){
                if(t.key.equals("contents")){
                    String path=scene.asset(base,v);
                    if(path==null)return null;
                    t.images.add(path);
                }else t.values.add(v.number("value",Float.NaN));
            }
        }else if(!t.key.equals("contents")){
            for(String k:new String[]{"fromValue","toValue"}){
                Node v=a.child(k);
                t.values.add(v==null?a.number(k,Float.NaN):v.number("value",Float.NaN));
            }
        }
        int count=t.images.size()+t.values.size();
        if(count<2||t.values.contains(Float.NaN))return null;
        Node kt=a.child("keyTimes");
        if(kt!=null&&kt.children.size()==count){
            float last=0;
            for(Node v:kt.children){
                float x=v.number("value",-1);
                if(x<last||x>1){t.times.clear();break;}
                t.times.add(x);last=x;
            }
        }
        return t;
    }
    static boolean infinite(String s){
        return "inf".equalsIgnoreCase(s)||"infinity".equalsIgnoreCase(s)||"+inf".equalsIgnoreCase(s);
    }
    float progress(long ms){
        double age=(ms*.001-spec.number("beginTime",0))*spec.number("speed",1)+spec.number("timeOffset",0);
        if(age<0)return -1;
        boolean reverse=spec.flag("autoreverses");
        double cycle=duration*(reverse?2:1);
        String repeat=spec.attr("repeatCount");
        double loops=infinite(repeat)?Double.POSITIVE_INFINITY:spec.number("repeatCount",1);
        if(loops<=0)loops=1;
        double limit=infinite(spec.attr("repeatDuration"))?Double.POSITIVE_INFINITY:spec.number("repeatDuration",0);
        if(limit<=0)limit=cycle*loops;
        double time=age>=limit?limit:age;
        double phase=time%cycle;
        if(age>=limit&&phase==0)phase=cycle;
        float p=(float)(phase/duration);
        if(p>1)p=2-p;
        switch(spec.attr("timingFunction")){
            case "easeIn":return p*p;
            case "easeOut":return p*(2-p);
            case "easeInEaseOut":return p*p*(3-2*p);
            default:return p;
        }
    }
    int slot(float p,int size,boolean discrete){
        if(times.isEmpty())return Math.min(size-1,(int)(p*(discrete?size:size-1)));
        int i=Collections.binarySearch(times,p);
        return i<0?Math.max(0,-i-2):i;
    }
    float value(long ms,float fallback){
        float p=progress(ms);
        if(p<0)return fallback;
        int n=values.size();
        boolean discrete="discrete".equals(spec.get("calculationMode"));
        int i=slot(p,n,discrete);
        float a=values.get(i);
        float offset=spec.flag("additive")?fallback:0;
        if(i==n-1||discrete)return offset+a;
        float start=times.isEmpty()?(float)i/(n-1):times.get(i);
        float end=times.isEmpty()?(float)(i+1)/(n-1):times.get(i+1);
        float f=end<=start?0:Math.max(0,Math.min(1,(p-start)/(end-start)));
        return offset+a+(values.get(i+1)-a)*f;
    }
}

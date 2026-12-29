package io.github.chris477966.hypercanvas;

import android.graphics.*;

/** Preview-only artwork. Does not write or replace a user's wallpaper. */
final class PaperScene {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path page=new Path();
    private final Shader sky=new LinearGradient(0,0,270,690,
            new int[]{0xff071555,0xff2557dc,0xff8dcfff,0xffffdfbc},null,Shader.TileMode.CLAMP);
    private final Shader sun=new LinearGradient(0,-82,32,90,0xfffffef5,0xffffb474,Shader.TileMode.CLAMP);
    private final Shader[] inks={
        gradient(0xffecfcff,0xff71adff),gradient(0xff9ae1ff,0xff3264e8),
        gradient(0xff548fff,0xff1222a5),gradient(0xff3347db,0xff070e50)};
    private static Shader gradient(int a,int b){
        return new LinearGradient(0,0,80,180,a,b,Shader.TileMode.CLAMP);
    }
    void draw(Canvas c,int w,int h,float sleep,float home){
        c.save();c.scale(w/390f,h/844f);
        paint.setShader(sky);c.drawRect(0,0,390,844,paint);
        c.save();c.translate(261-72*sleep+28*home,344+77*sleep-94*home);
        paint.setShader(sun);c.drawCircle(0,0,80+32*sleep-27*home,paint);c.restore();
        for(int i=0;i<4;i++){
            c.save();c.translate(0,408+82*i+(45+i*13)*sleep+(64-i*12)*home);
            if(i%2==1)c.scale(-1,1,195,0);
            page.rewind();page.moveTo(-1,113);
            page.cubicTo(130,94,176,-62,391,-15-i*5);
            page.lineTo(391,850);page.lineTo(-1,850);page.close();
            paint.setShader(inks[i]);c.drawPath(page,paint);c.restore();
        }
        c.restore();
    }
}

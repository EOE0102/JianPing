package local.simplehomelite;

/** The boats share the same monotonic clock as the water. No frame allocations. */
final class Boats {
    static final long FIRST=180000, PERIOD=540000, CROSS=96000;
    static float dragonX(long galleryMs){
        if(galleryMs<FIRST)return Float.NaN;
        long n=(galleryMs-FIRST)%PERIOD;
        return n<CROSS?1280-n/60f:Float.NaN;
    }
    static void draw(Lake l,Lake.Brush g,long now,long galleryMs,boolean rich){
        float t=(now%3600000)*.001f;
        if(!l.storm){
            float u=((now%180000)/180000f+.49f)%1;
            ferry(g,l,1350-1420*u,355,t,1,.82f);
            if(rich){
                float v=((now%144000)/144000f+.43f)%1;
                ferry(g,l,1420*v-70,382,t+9,-1,1.15f);
            }
        }
        float x=dragonX(galleryMs);
        if(Float.isNaN(x)||!(g instanceof Lake.BoatInk))return;
        float y=650+(float)Math.sin(t*1.35)*1.75f;
        // Reflected lantern light is broken up by the bow and stern waves.
        for(int i=0;i<(rich?42:18);i++){
            float d=i*47%67,b=(float)Math.sin(t*2.47+i*3.381);
            float a=x+23+i*97%266+b*(3+.19f*d);
            int c=i%4==0?l.ink:l.day?0xac5a26:0xffc36e;
            g.stroke(a-4-d*.11f,y+4+d+b,a+7+d*.08f,y+4+d+b,1.5f+b*.55f,
                Lake.tint(c,(int)((1-d/85f)*(l.day?88:152)*(1+b*.68f))));
        }
        for(int i=0;i<7;i++){
            float w=(t*.34f+i/7f)%1;
            float px=x+287+100*w;
            float py=y+2+w*19;
            g.stroke(px-13,py,px+6,py+2,1.7f,Lake.tint(l.light,(int)(133*(1-w))));
            g.stroke(x+10+38*w,py-2,x+51+53*w,py,.95f,Lake.tint(l.edge,(int)(168*(1-w))));
        }
        ((Lake.BoatInk)g).dragon(x,y,!l.day);
    }
    // Sculling sampan. The oar pivots at the stern, the rower moves with its handle.
    private static void ferry(Lake.Brush g,Lake l,float x,float water,float t,int dir,float s){
        if(x < -65||x>1345)return;
        float k=dir*s,y=water+s*(float)Math.sin(1.75*t);
        int ink=Lake.color(l.ink,l.haze,l.fog?.69f:.08f);
        int awning=Lake.color(l.day?0xe3b365:0xc48747,l.haze,l.fog?.72f:.15f);
        int lamp=Lake.tint(l.day?0xffcf72:0xffdb88,l.fog?86:223);
        float shift=(float)Math.sin(2*t);
        g.oval(x,y+3,25*s,1.6f*s,Lake.tint(ink,92));
        g.stroke(x-22*k,y-2*s,x+21*k,y-2*s,4*s,ink);
        g.stroke(x-25*k,y-5*s,x+23*k,y-5*s,2*s,ink);
        g.stroke(x-28*k,y-7*s,x-22*k,y-3*s,2*s,ink);
        g.stroke(x-20*k,y-3*s,x+15*k,y-3*s,.85f*s,awning);
        g.stroke(x-12*k,y-6*s,x-12*k,y-12*s,1.6f*s,ink);
        g.stroke(x+10*k,y-6*s,x+10*k,y-12*s,1.6f*s,ink);
        g.oval(x-k,y-13*s,14*s,3.5f*s,awning);
        g.stroke(x-15*k,y-12*s,x+13*k,y-12*s,1.4f*s,ink);
        g.stroke(x+19*k,y-6*s,x+(18+2*shift)*k,y-14*s,3*s,ink);
        g.oval(x+(18+2*shift)*k,y-16*s,1.75f*s,2*s,ink);
        g.stroke(x+(15+2*shift)*k,y-13*s,x+(35-4*shift)*k,y+3*s,1.3f*s,ink);
        g.oval(x-9*k,y-9*s,1.4f*s,1.95f*s,lamp);
        if(!l.day)g.stroke(x-12*k,y+4*s,x-7*k,y+4*s,1.2f*s,Lake.tint(lamp,(int)(137+56*shift)));
        for(int i=0;i<3;i++){
            float p=(t*.48f+i/3f)%1;
            g.stroke(x+(19+28*p)*k,y+(2+3*p)*s,x+(30+31*p)*k,y+(2+5*p)*s,
                1.15f,Lake.tint(l.light,(int)(148*(1-p))));
        }
    }
}

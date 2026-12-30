package local.simplehomelite;

/** The boats share the same monotonic clock as the water. No frame allocations. */
final class Boats {
    static final long FIRST=180000, PERIOD=540000, CROSS=96000;
    static float dragonX(long galleryMs){
        if(galleryMs<FIRST)return Float.NaN;
        long n=(galleryMs-FIRST)%PERIOD;
        return n<CROSS?1280-n/60f:Float.NaN;
    }
    // Only the waiting time changes with density. Preserve the original crossing speed.
    static float dragonX(long age,int rate){
        if(rate==0)return Float.NaN;
        long delay=rate==1?FIRST*2:rate==2?FIRST:FIRST/2;
        long interval=rate==1?PERIOD*2:rate==2?PERIOD:PERIOD/2;
        if(age<delay)return Float.NaN;
        long step=(age-delay)%interval;
        return step<CROSS?dragonX(FIRST+step):Float.NaN;
    }
    static float ferryPass(long now,long span,long lead,int rate,boolean quiet){
        if(rate==0)return -1;
        long rest=rate==1?span*2:rate==2?span/2:0;
        long age=(now+lead)%(span+rest+(quiet?span:0));
        return age>=span?-1:age/(float)span;
    }
    static float fishPass(float seconds,int rate){
        if(rate==0)return -1;
        float span=rate==1?900:rate==2?450:225;
        float age=(seconds+span-64)%span;
        return age>=18?-1:age/18;
    }
    static void draw(Lake l,Lake.Brush g,long now,long galleryMs,boolean rich){
        draw(l,g,now,galleryMs,rich,null);
    }
    static void draw(Lake l,Lake.Brush g,long now,long galleryMs,boolean rich,SeasonFrame f){
        float t=(now%3600000)*.001f;
        if(l.storm||(l.rain||l.snow)&&l.intensity>=3)return;
        int near=f==null?2:f.boatDensity(true),far=f==null?2:f.boatDensity(false);
        float x=dragonX(galleryMs,near);
        if(Float.isNaN(x)){
            if(f!=null){
                float p=fishPass(t,f.fishDensity());
                if(p>0&&SeasonArt.calm(l)){
                    SeasonArt.fish(g,l,p,rich);
                    if(p>.08f&&p<.94f)f.ambient=8;
                }
            }
            if(rich&&(f==null||f.density>0)&&l.morning&&l.altitude>0&&l.altitude<26&&!l.rain&&!l.snow&&!l.fog&&l.breeze<.73f){
                float p=(now%120000)/1000f;
                if(p<32){
                    egret(g,p*43-46,407,t);
                    egret(g,p*43-108,396,t+.45f);
                }
            }
        }
        // Each course starts and ends off screen, including in sparse and night modes.
        if(far>0){
            float u=ferryPass(now,180000,88200,far,l.quiet);
            if(u>=0)ferry(g,l,1350-1420*u,355,t,1,.82f);
            if(rich&&!l.quiet){
                float v=ferryPass(now,144000,61920,far,false);
                if(v>=0)ferry(g,l,1420*v-70,382,t+9,-1,1.15f);
            }
        }
        if(Float.isNaN(x))return;
        if(!(g instanceof Lake.BoatInk))return;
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
        if(f!=null&&x<1270&&x>-290)f.ambient=7;
    }
    static void egret(Lake.Brush g,float x,float y,float t){
        float dy=(float)Math.sin(1.5*t+x*.01)*3,v=y+dy-21;
        float flap=(float)Math.sin(t*4.8);
        int silk=0xfff6f6e5;
        g.stroke(x-12,v+2,x,v,1,0xe4435c63);
        g.oval(x,v,6,2,silk);
        g.stroke(x+2,v,x+5,v-3,1.8f,silk);
        g.stroke(x+5,v-3,x+9,v-3,1.7f,silk);
        g.stroke(x+10,v-3,x+15,v-3,1,0xe6c07930);
        g.stroke(x,v,x-4,v-flap*7,3.6f,silk);
        g.stroke(x-4,v-flap*7,x-13,v-flap*13+2,1.9f,silk);
        g.stroke(x-7,y-dy+11,x+4,y-dy+11,2,0x79fff7d8);
        g.stroke(x-4,y-dy+15,x+5,y-dy+15,1,0x68fff7e8);
    }
    // Sculling sampan. The oar pivots at the stern, the rower moves with its handle.
    static void ferry(Lake.Brush g,Lake l,float x,float water,float t,int dir,float s){
        if(x < -65||x>1345)return;
        float k=dir*s,y=water+s*(float)Math.sin(1.75*t);
        int ink=Lake.color(l.ink,l.haze,l.fog?.69f:.08f);
        int awning=Lake.color(l.day?0xe3b365:0xc48747,l.haze,l.fog?.72f:.15f);
        float glow=Math.max(0,Math.min(1,(l.lamps-.26f)*1.7f));
        int lamp=Lake.tint(0xffdb88,(int)((l.fog?86:223)*glow));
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
        if(glow>0)for(int i=0;i<5;i++){
            float u=x-8*k+shift*(i+1),v=y+(4+i*3+shift)*s;
            g.stroke(u-7*s,v,u+5*s,v,1.35f*s,Lake.tint(lamp,(int)((143-i*25+17*shift)*glow)));
        }
        for(int i=0;i<3;i++){
            float p=(t*.48f+i/3f)%1;
            g.stroke(x+(19+28*p)*k,y+(2+3*p)*s,x+(30+31*p)*k,y+(2+5*p)*s,
                1.15f,Lake.tint(l.light,(int)(148*(1-p))));
        }
    }
}

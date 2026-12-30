package local.simplehomelite;

import java.util.Random;

/** Three Pools Mirroring the Moon. Coordinates use the launcher's 1280 x 720 canvas.
 * Still art is rendered once off the UI thread. The animation pass allocates nothing. */
final class Lake {
    interface Brush {
        void fade(float from,float to,int top,int bottom);
        void oval(float x,float y,float rx,float ry,int color);
        void stroke(float x,float y,float u,float v,float width,int color);
        void fill(float[] points,int color);
        void glow(float x,float y,float radius,int color);
    }
    interface BoatInk extends Brush { void dragon(float x,float water,boolean night); }
    static final int H=311;
    final Shore shore;
    static final double PI=Math.PI;
    final int code,top,edge,water,ink,haze,light;
    final boolean valid,day,sun,moon,rain,snow,fog,storm,hail,ice,showers;
    final float cover,breeze,wind,phase,shine;
    final float sx,sy,mx,my;
    final int intensity;
    final Weather weather;
    final long minute;
    final boolean classic;
    final int[] hills=new int[641];
    private static float limit(double v){return (float)Math.max(0,Math.min(1,v));}
    static int color(int a,int b,float f){
        float r=1-f;
        return 0xff000000|((int)(((a>>16)&255)*r+((b>>16)&255)*f)<<16)
            |((int)(((a>>8)&255)*r+((b>>8)&255)*f)<<8)|(int)((a&255)*r+(b&255)*f);
    }
    static int tint(int rgb,int a){return (rgb&0xffffff)|(Math.max(0,Math.min(255,a))<<24);}
    private static float arcX(double az){return (float)(750-230*Math.sin(az*PI/180));}
    private static float arcY(double alt){return 211-137*limit(alt/68);}
    Lake(long now,Weather w,boolean classic){
        this.classic=classic;
        valid=classic||Weather.trusted(now);minute=valid&&!classic?now/60000:-1;
        weather=valid&&!classic&&w!=null?w:Weather.EMPTY;
        code=classic?0:weather.code;
        storm=code>=95;hail=code==96||code==99;fog=code==45||code==48;
        ice=code==56||code==57||code==66||code==67;
        snow=code>=71&&code<=77||code==85||code==86;
        showers=code>=80&&code<=86;
        rain=code>=51&&code<=67||code>=80&&code<=82||storm;
        intensity=code==55||code==57||code==65||code==67||code==75||code==82||code==86||code==97||code==99?3:
            code==53||code==63||code==73||code==81||code==95||code==96?2:1;
        float cloud=weather.cloud<0?(code==3?1:code==2?.65f:code==1?.24f:0):limit(weather.cloud*.01);
        cover=Math.max(storm?1:fog?.96f:rain||snow?.78f:code==3?.84f:0,cloud);
        breeze=limit(Math.max(weather.wind,weather.gust*.72)/11);
        wind=breeze*(weather.direction>=0&&weather.direction<=180?-1:1);
        Sky a=valid&&!classic?Sky.at(now):null;
        double alt=a==null?-60:a.sunAlt;
        sun=a!=null&&alt>=Sky.HORIZON;
        day=valid&&!classic&&alt>=-5;
        phase=a==null?.5f:(float)a.phase;
        shine=(float)((1-Math.cos(phase*2*PI))*.5);
        moon=classic||(a!=null&&a.moonAlt>=Sky.HORIZON&&shine>.006f);
        sx=a==null?580:arcX(a.sunAz);sy=a==null?140:arcY(alt);
        float x=a==null?836:arcX(a.moonAz);
        my=a==null?127:arcY(a.moonAlt);
        // Keep both luminaries apart in this compressed landscape projection.
        mx=moon&&sun&&Math.abs(x-sx)<90&&Math.abs(my-sy)<75?x+(x>700?-112:112):x;
        float dusk=1-limit(Math.abs(alt+1)/14),lit=limit((alt+13)/20);
        int t=color(color(0x081632,0x2576a2,lit),0x535586,dusk*.7f);
        int h=color(color(0x5985a7,0xe4f6ec,lit),alt<0?0xffae85:0xffd699,dusk);
        float grey=limit(cover*(storm?.98f:.88f));
        t=color(t,color(0x101d32,ice?0x748caa:snow?0x8da3b4:storm?0x344561:0x657f93,lit),grey);
        h=color(h,color(0x475d76,storm?0x84959e:0xd6e0df,lit),grey);
        top=valid?t:0xff345d76;edge=valid?h:0xffd2dbce;
        water=color(top,0xff032437,valid?.58f:.38f);
        ink=color(water,0xff031925,.69f);
        haze=color(edge,top,.14f);
        light=sun?color(0xfffecb85,0xfffffbd8,limit(alt/22)):0xffffedc5;
        shore=new Shore(this);
    }
    void still(Brush g){
        Random r=new Random(199803);
        g.fade(0,H,top,edge);
        if(valid&&!day&&cover<.75f){
            for(int j=0;j<160;j++){
                float x=r.nextInt(1280),y=r.nextInt(248),size=j%12==0?1.15f:.58f;
                g.oval(x,y,size,size,tint(0xdcefff,(int)((1-cover)*(40+r.nextInt(140)))));
            }
        }
        if(sun&&!rain&&!snow&&!fog)disc(g,sx,sy,true);
        if(moon)disc(g,mx,my,false);
        for(int j=0;j<12+cover*30;j++){
            float x=r.nextInt(1480)-100,y=r.nextInt(217)+35;
            float width=30+r.nextInt(144),height=1+r.nextFloat()*(2+cover*11);
            int col=storm||j%3==0?top:edge;
            for(int k=0;k<7;k++){
                float cy=y+height*(r.nextFloat()-.5f);
                g.oval(x+width*(r.nextFloat()-.5f),cy,width*(.25f+.48f*r.nextFloat()),
                    height*(.4f+r.nextFloat()),tint(col,(int)(3+cover*8)));
            }
            g.stroke(x-width,y+height,x+width,y+height,.8f,tint(edge,26));
        }
        for(int l=0;l<3;l++)range(g,l);
        shore.bank(g);
        if(fog)g.fade(220,H,0x00cbd7dd,tint(haze,150));
        int rim=color(haze,water,day?.32f:.53f);
        g.fade(H,720,rim,water);
        for(int j=0;j<2060;j++){
            int x=r.nextInt(1280),dy=r.nextInt(720-H);
            float len=1+r.nextFloat()*(8+dy*.12f);
            int c=(dy<(H-hills[x/2])*.84f||j%2==0)?ink:edge;
            g.stroke(x,H+dy,x+len,H+dy,.3f+r.nextFloat()*.9f,tint(c,5+r.nextInt(26)));
        }
        g.stroke(0,H,1280,H,1,tint(edge,86));
        if(sun&&!rain&&!snow&&!fog)path(g,r,sx,1);
        if(moon)path(g,r,mx,shine*(day?.13f:1));
        shore.reflections(g);
        if(fog)g.fade(H,528,tint(haze,135),tint(haze,0));
        tower(g,1089,454,.49f);
        tower(g,917,597,.67f);
        tower(g,1145,602,1.10f);
        Willow.still(this,g);
    }
    private void disc(Brush g,float x,float y,boolean solar){
        float radius=solar?29:classic?34:day?22:30;
        float power=(1-cover*.86f)*(solar?1:day?.42f:1);
        int tint=solar?light:0xfffff3cf;
        g.glow(x,y,radius*5.6f,tint(tint,(int)(power*117*(solar?1:shine))));
        g.glow(x,y,radius*2.1f,tint(tint,(int)(power*54*(solar?1:shine))));
        if(solar)g.oval(x,y,radius,radius,tint(tint,(int)(249*power)));
        else{
            // Trace the visible limb and elliptical terminator. Waxing lights the right.
            float[] p=new float[196];
            double k=Math.cos(phase*2*PI),flip=phase<=.5?1:-1;
            for(int i=0;i<=48;i++){
                double angle=PI*i/48;
                float u=(float)(radius*Math.sin(angle)*flip),v=y-(float)(radius*Math.cos(angle));
                p[i*2]=x+u;p[i*2+1]=v;p[194-i*2]=x+(float)(k*u);p[195-i*2]=v;
            }
            g.fill(p,tint(tint,(int)(245*power)));
        }
    }
    private void path(Brush g,Random r,float x,float strength){
        for(int i=0;i<340;i++){
            float dy=r.nextFloat()*397,p=dy/397;
            float u=x+(r.nextFloat()-r.nextFloat())*(15+137*p);
            int a=(int)((1-cover*.95f)*strength*(1-.83f*p)*r.nextFloat()*197);
            float half=1+r.nextFloat()*(3+12*p);
            g.stroke(u-half,H+dy,u+half,H+dy,.7f+r.nextFloat()*1.65f,tint(light,a));
        }
    }
    private static double noise(double x,int k){
        return Math.sin(x*.019+k*5)+Math.sin(x*.041+k*7)*.53+Math.sin(x*.104-k)*.24+
               Math.sin(x*.26+k*9)*.11+Math.sin(x*1.17+k*7)*.043;
    }
    private void range(Brush g,int l){
        float[] p=new float[1286];
        float a=(fog?.43f:1)*(.27f+l*.26f);
        int c=color(edge,ink,a);
        int min=H;
        for(int i=0;i<=640;i++){
            int x=i*2;
            double ridge=Math.max(0,Math.min(1,(437-x-78*l)/207.));
            double distant=(.5+.5*Math.cos(x*.009+l*1.68));
            double flank=Math.max(0,Math.min(1,(x-976-l*90)/216.));
            double height=5+(2-l)*(6+distant*10) + ridge*(42-l*4+noise(x*.55,l)*7)
                    +flank*(25+8*distant)
                    +Math.sin(x*.014+l*2)*4+noise(x*.71,l)*2.5;
            int y=H-(int)Math.max(6,height);
            hills[i]=y;
            p[i*2]=x;p[2*i+1]=y;min=Math.min(y,min);
        }
        p[1282]=1280;p[1283]=H;p[1284]=0;p[1285]=H;
        g.fill(p,c);
        if(l<2)g.fade(min,H,tint(haze,0),tint(haze,94));
    }
    private void tower(Brush g,float x,float y,float s){
        int b=color(ink,haze,fog?.38f:.04f),rim=color(b,edge,.34f);
        int hole=valid&&!day?0xffffdf99:color(b,edge,.14f);
        for(int i=1;i<97;i+=2){
            double w=i<11?24:i<45?16:i<54?10:i<65?23-(i-54)*1.6:i<81?6:2;
            float z=(float)(Math.sin(.82*i+x)*2+Math.sin(i*.34)*1.7);
            float k=y+i*s*.97f;
            g.stroke(x+z-s*(float)w,k,x+z+s*(float)w,k,1.9f*s,tint(b,172-i));
            if(i>17&&i<34&&valid&&!day)g.stroke(x+z-3*s,k,x+z+3*s,k,s,tint(light,95));
        }
        g.oval(x,y+2*s,42*s,1.6f*s,tint(edge,133));
        g.oval(x,y+1*s,31*s,1.5f*s,b);
        g.stroke(x-21*s,y-3*s,x+21*s,y-3*s,7*s,b);
        g.stroke(x-16*s,y-9*s,x+16*s,y-9*s,5*s,b);
        g.stroke(x-16*s,y-11*s,x+16*s,y-11*s,1*s,rim);
        g.oval(x,y-28*s,17*s,20*s,b);
        g.oval(x-3*s,y-29*s,14*s,17*s,color(b,rim,.16f));
        g.stroke(x-12*s,y-45*s,x+12*s,y-45*s,5*s,b);
        g.stroke(x-11*s,y-49*s,x+11*s,y-49*s,5*s,rim);
        for(int i=-1;i<=1;i++){
            float u=x+i*12*s,v=y-(28-Math.abs(i))*s;
            g.oval(u,v,(i==0?4:2.5f)*s,4.3f*s,ink);
            g.oval(u,v,(i==0?3:1.7f)*s,3.3f*s,hole);
            if(!day&&valid)g.glow(u,v,9*s,0x67ffa452);
        }
        g.oval(x,y-56*s,16*s,8*s,b);
        float[] roof={-25,60,-18,60,-8,65,-3,71,3,71,8,65,18,60,25,60,20,56,12,55,-12,55,-20,56};
        for(int i=0;i<roof.length;i+=2){roof[i]=x+s*roof[i];roof[i+1]=y-s*roof[i+1];}
        g.fill(roof,b);
        g.stroke(x-18*s,y-60*s,x-6*s,y-65*s,s,rim);
        g.oval(x,y-70*s,6*s,3*s,b);
        g.oval(x,y-77*s,5.8f*s,7*s,b);
        g.oval(x,y-85*s,3.8f*s,4.6f*s,b);
        g.stroke(x,y-86*s,x,y-92*s,1.6f*s,b);
        g.oval(x-2*s,y-78*s,1.3f*s,3*s,rim);
    }
    /** Absolute time prevents accumulated drift. Same seeds make changes of density stable. */
    void motion(Brush g,long ms,int level){
        motion(g,ms,level,-1);
    }
    void motion(Brush g,long ms,int level,long galleryMs){
        if(level==0||!valid)return;
        float t=(ms%3600000L)*.001f;
        boolean rich=level==2;
        shore.flicker(g,t,rich);
        int many=rich?42:19;
        for(int i=1;i<=many;i++){
            float q=t*(.8f+breeze*1.7f)+i*31.52f;
            float f=.5f+.5f*(float)Math.sin(q);
            float y=H+9+(i*97)%385+(float)Math.cos(q)*1.4f;
            float x=(i*131)%1270+wind*f*12;
            g.stroke(x,y,x+4+(i%22+8*breeze)*f,y,1.12f,tint(edge,(int)(f*100)));
        }
        if((sun||moon)&&!rain&&!snow&&!fog){
            float brightness=(sun?1:shine)*(1-.88f*cover);
            float center=sun?sx:mx;
            for(int i=0;i<(rich?108:41);i++){
                float p=((i*157)%391)/391f;
                float phase=t*(1.8f+.26f*(i%7)+breeze)+i*15.87f;
                float wave=(float)Math.sin(phase),pulse=.5f+.5f*wave;
                float x=center+((i*71%101)-50)*(.28f+2.35f*p)*(i%3==1?1:.54f)
                     +(float)Math.cos(phase*.73f)*(1.5f+7*p);
                float y=H+5+391*p+wave*(.7f+1.3f*p);
                float w=1+(.32f+.68f*pulse)*(4+11*p);
                int alpha=(int)(brightness*(36+218*pulse*pulse)*(1-.36f*p));
                g.stroke(x-w,y,x+w,y,.84f+1.42f*pulse,tint(0xfffff5d3,alpha));
                if(pulse>.84f&&i%3==0)g.stroke(x,y-2.9f,x,y+2.9f,1.2f,tint(light,alpha/2));
            }
        }
        if(!day)for(int j=0;j<3;j++){
            float x=j==0?1089:j==1?917:1145;
            float y=j==0?454:j==1?597:602;
            float s=j==0?.49f:j==1?.67f:1.1f;
            for(int i=0;i<(rich?5:2);i++){
                float u=(float)Math.cos(t*2.55+i*3.43+j);
                float a=x+s*(u*6+i-2),b=y+s*(13+i*6+u);
                g.stroke(a-3*s,b,a+4*s,b,s*1.4f,tint(0xffce7e,(int)(88+61*u)));
            }
        }
        Boats.draw(this,g,ms,galleryMs,rich);
        if(fog||cover>.2f)for(int i=0;i<(rich?8:4);i++){
            float y=fog?270+i*13:68+i*21;
            float x=((i*419+t*(2+Math.abs(wind)*9))%1740)-230;
            g.oval(x,y,130+i*8,3+i,tint(haze,fog?21:10));
        }
        Willow.motion(this,g,t,rich);
        if(!(snow||rain))return;
        int n=(rich?36:18)*intensity+(showers?(int)(8*(1+Math.sin(t*1.8))):0);
        for(int i=1;i<=n;i++){
            float speed=(snow?19:ice?132:195)+(snow?i%36:i%7*17);
            float y=(i*241+t*speed)%784-32;
            float slant=wind*(snow?1.2f:.62f)-(snow?.07f:.12f);
            float x=(i*277+1900+y*slant)%1300-10;
            if(snow){
                x+=(float)Math.sin(t*.84+i)*(8+Math.abs(wind)*18);
                float s=(i%4)*.56f+.8f;
                g.oval(x,y,s,s,0xb4f7fcff);
            }else if(hail&&i%3==0)g.oval(x,y,2,2,0xc0efffff);
            else {
                float l=code<=57?7:11+i%9;
                g.stroke(x,y,x+l*slant,y+l,i%4==0?1.3f:.85f,ice?0x94c6edff:0x82ecfbff);
            }
        }
        if(rain)for(int i=0;i<(rich?14:6);i++){
            float p=(t*(.8f+i%3*.23f)+i*.73f)%1;
            float x=30+i*193%1200,y=H+15+i*131%292;
            g.oval(x,y,p*16,p*3,tint(edge,(int)(98*(1-p))));
            g.oval(x,y,p*14,p*2,tint(water,(int)(96*(1-p))));
        }
    }
}

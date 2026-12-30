package local.simplehomelite;

import java.util.Random;
import static local.simplehomelite.Lake.color;
import static local.simplehomelite.Lake.tint;

/** Jade Belt Bridge across Yue Lake. Only the three nearest leaves move. */
final class LotusPond {
    final Lake l;
    final int stem,shade,green,glint;
    final boolean wet,dragonfly;
    final float bloom,leafArea;
    private static final int N=40;
    private final float[] pad=new float[N*2],fold=new float[N+2];
    private final float[] xx=new float[N],yy=new float[N],curl=new float[N];
    LotusPond(Lake lake){
        l=lake;
        // Buds in early summer, dense through late July, a few flowers into early autumn.
        bloom=l.season==1?Math.min(1,Math.max(0,(l.growth-.24f)*1.95f)):
            l.season==2?Math.max(0,.94f-l.growth*2.25f):0;
        leafArea=l.season==0?.08f+.38f*l.growth:l.season==1?.46f+.54f*Math.min(1,l.growth*2):
            l.season==2?1-.93f*l.growth:0;
        int base=l.season==2?color(0x78a635,0xab6d38,l.growth):l.season==0?0x8aba51:0x78a635;
        shade=color(l.ink,0x104e3e,l.day?.85f:.38f);
        stem=color(l.ink,l.season>=2?0x755735:0x345834,l.day?.85f:.25f);
        green=color(shade,base,l.day?.83f:.12f);
        glint=color(green,l.light,l.day?.44f:.16f);
        wet=l.rain||l.afterRain||l.classic||l.morning&&l.altitude>0&&l.altitude<23;
        dragonfly=(l.afterRain||l.classic)&&l.day&&l.breeze<.55f&&l.season==1;
        for(int i=0;i<N;i++){
            double a=2*i*Math.PI/N;
            xx[i]=(float)Math.cos(a);
            yy[i]=(float)Math.sin(a);
            curl[i]=(float)(.034*Math.sin(7*a)+.019*Math.cos(11*a)+.06*Math.cos(4*a));
        }
    }
    static float channel(float y){return 639+(float)Math.sin((y-252)*.014)*78;}
    private void bridge(Lake.Brush g){
        int dark=color(l.ink,l.haze,l.fog?.53f:.16f);
        int granite=color(dark,l.edge,.47f);
        for(int i=0;i<4;i++){
            float x=564+i*108;
            g.stroke(x,327,x,296,14,dark);
            g.stroke(x-4,327,x-4,296,6,granite);
            g.stroke(x-11,300,x+11,300,6,dark);
            g.stroke(x-11,326,x+11,326,4,dark);
            g.stroke(x,328,x,353,13,tint(dark,122));
        }
        for(int i=0;i<2;i++){
            float x=i==0?0:884;
            g.stroke(x,315,x+(i==0?560:415),315,22,dark);
            g.stroke(x,305,x+(i==0?560:415),305,5,granite);
            g.stroke(x,334,x+(i==0?560:415),334,15,tint(dark,111));
        }
        g.stroke(549,294,903,294,10,dark);
        g.stroke(550,290,903,290,5,granite);
        g.stroke(551,279,901,279,3,granite);
        for(int x=554;x<=902;x+=16)g.stroke(x,288,x,277,3,granite);
        Garden.pavilion(l,g,726,287,1.14f,false);
        Random r=new Random(2193);
        for(int i=0;i<194;i++){
            float d=r.nextFloat()*101,x=726+(r.nextFloat()-.5f)*(158+d*.45f);
            int c=i%3==0?0x93371c:dark;
            if(l.lamps>0&&i%4==0)c=0xffcb74;
            g.stroke(x,326+d,x+5+r.nextInt(15),326+d,1.8f,tint(c,(int)(104*(1-d/120))));
        }
        for(int i=0;i<21;i++){
            float x=i<13?r.nextInt(513):940+r.nextInt(360);
            Garden.tree(l,g,r,x,303,40+r.nextInt(79),false);
        }
        Garden.shrubs(l,g,0,525,305,0,false);
        Garden.shrubs(l,g,928,1295,305,0,false);
        for(int i=0;i<132;i++){
            float a=r.nextFloat()*1280;
            if(a>533&&a<916)continue;
            float y=309+r.nextFloat()*16;
            g.stroke(a,y,a+r.nextFloat()*26,y,.83f,tint(granite,95));
            g.stroke(a,y+23,a+r.nextFloat()*18,y+23,1.22f,tint(dark,77));
        }
        if(l.fog)g.fade(182,359,tint(l.haze,75),tint(l.haze,136));
    }
    void still(Lake.Brush g){
        bridge(g);
        Random r=new Random(301);
        for(int row=0;row<12;row++){
            float y=352+row*row*2.96f;
            float scale=.14f+row*row*.0084f;
            for(float x=-18;x<1356;x+=scale*(76+r.nextFloat()*84)){
                float w=(45+r.nextFloat()*50)*scale;
                float a=x+r.nextFloat()*16,b=y+scale*(r.nextFloat()-.5f)*43;
                if(Math.abs(a-channel(b))<94+w*.84f)continue;
                float h=(15+r.nextFloat()*77)*scale;
                float rank=((int)(a*13+b*3)%101+101)%101*.01f;
                if(l.season==3||rank>leafArea){
                    if(l.season==0||l.season==1)continue;
                    if(r.nextInt(3)==0)pod(g,a,b,scale,h);
                    continue;
                }
                w*=.54f+.46f*leafArea;h*=.3f+.7f*leafArea;
                g.oval(a+(l.morning?1:-1)*h*.36f,b,w*1.08f,w*.17f,tint(shade,82));
                g.stroke(a-6*scale,b,a,b-h,Math.max(.7f,2*scale),stem);
                if(row<6){
                    g.oval(a,b-h,w,w*.28f,color(shade,green,.2f+r.nextFloat()*.74f));
                    g.stroke(a-w*.6f,b-h-w*.14f,a+w*.3f,b-h-w*.17f,.85f,tint(glint,152));
                }else leaf(g,a,b-h,w,r.nextFloat()*.32f-.16f,.22f+r.nextFloat()*.77f,false);
                if(row>1&&row<9&&rank<bloom*.16f)
                    flower(g,a,b,h+61*scale,scale*.88f,r.nextBoolean());
            }
        }
        if(bloom>0){
            flower(g,956,550,112+42*bloom,.79f+.39f*bloom,bloom<.16f);
            if(bloom>.16f)flower(g,1102,567,156+49*bloom,.88f,true);
            if(bloom>.25f)flower(g,363,556,123,.79f,bloom<.53f);
            if(bloom>.46f)flower(g,117,683,188,1.06f,bloom<.68f);
            if(bloom>.66f)flower(g,1207,713,163,1.31f,bloom<.75f);
        }
        if(l.season==2||l.season==3){
            pod(g,1018,593,1.53f,184);pod(g,217,652,1.48f,169);pod(g,936,652,1.13f,122);
        }
        if(leafArea>.15f){
            leaf(g,214,708,171*leafArea,-.11f,.36f,false);
            leaf(g,1002,692,167*leafArea,.14f,.74f,false);
        }
    }
    private void pod(Lake.Brush g,float x,float y,float s,float h){
        int c=color(stem,0xb58854,l.day?.59f:.14f);
        g.oval(x,y+1,19*s,2*s,tint(l.edge,87));
        g.stroke(x,y+2,x+2*s,y+h*.41f,2*s,tint(stem,84));
        g.stroke(x,y,x+6*s,y-h*.73f,2*s,stem);
        g.stroke(x+6*s,y-h*.73f,x,y-h,2*s,stem);
        y-=h;
        g.fill(new float[]{x-13*s,y-10*s,x+12*s,y-14*s,x+6*s,y,x-2*s,y+3*s},stem);
        g.oval(x,y-12*s,13*s,4*s,c);
        for(int i=0;i<6;i++)g.oval(x+(i*3.5f-9)*s,y+(i%2-13)*s,1.5f*s,1.1f*s,stem);
    }
    private void leaf(Lake.Brush g,float x,float y,float w,float tilt,float tone,boolean moving){
        int c=color(shade,green,tone);
        for(int i=0;i<N;i++){
            float u=xx[i]*(1+curl[i]);
            pad[2*i]=x+u*w;
            pad[2*i+1]=y+w*(.32f*yy[i]+tilt*u+curl[i]-.08f*u*u);
        }
        g.fill(pad,c);
        // A rolled leading edge and fan of branching veins radiating from the stem.
        for(int i=0;i<=N/2;i++){
            fold[2*i]=pad[2*i];fold[2*i+1]=pad[2*i+1];
        }
        g.fill(fold,tint(shade,74));
        for(int i=0;i<N;i+=moving?5:4){
            float u=pad[2*i],v=pad[2*i+1],dx=u-x,dy=v-y;
            g.stroke(x,y,u,v,Math.max(.62f,w*.008f),tint(glint,78));
            if(!moving){
                int j=(i+2)%N;
                g.stroke(x+dx*.52f,y+dy*.52f,pad[2*j],pad[2*j+1],.7f,tint(glint,57));
            }
        }
        for(int i=22;i<35;i++)
            g.stroke(pad[2*i],pad[2*i+1],pad[2*i+2],pad[2*i+3],Math.max(.7f,w*.012f),tint(glint,139));
        g.oval(x,y,w*.045f,w*.021f,tint(glint,142));
        if(wet&&w>41){
            drop(g,x+w*.19f,y-w*.07f,w*.029f);
            drop(g,x+w*.24f,y-w*.09f,w*.013f);
        }
    }
    private void drop(Lake.Brush g,float x,float y,float s){
        g.oval(x,y,s,s*.76f,tint(l.haze,172));
        g.oval(x-s*.28f,y-s*.25f,s*.39f,s*.26f,0xe6f5ffff);
    }
    private void flower(Lake.Brush g,float x,float y,float h,float s,boolean bud){
        float a=x+12*s,b=y-h;
        g.stroke(x,y,x+3*s,y-h*.42f,s*2.7f,stem);
        g.stroke(x+3*s,y-h*.42f,a,b,s*2.2f,stem);
        int rose=color(l.ink,0xdc4475,l.day?.97f:.53f);
        int silk=color(rose,0xfff9e4,l.day?.88f:.25f);
        float lean=(float)Math.sin(x*1.7f)*.23f;
        for(int layer=0;layer<(bud?1:3);layer++){
            int n=layer==1?7:5;
            if(layer==2)g.oval(a,b-10*s,12*s,6*s,color(rose,0xffcf5e,l.day?.96f:.5f));
            for(int i=0;i<n;i++){
                float f=(i*2f/(n-1))-1;
                double angle=lean+f*(bud?.34:.76+layer*.34);
                float len=s*(bud?37-7*Math.abs(f):49-11*layer-3*Math.abs(f));
                if(!bud)len*=1+.14f*(float)Math.sin(i*1.36+x);
                float u=len*(float)Math.sin(angle),v=-len*(float)Math.cos(angle);
                float w=(bud?.15f:.23f+layer*.05f);
                float[] petal=new float[48];
                for(int j=0;j<12;j++){
                    float p=j/11f;
                    float rib=(float)Math.sin(Math.PI*p)*w*(1.12f-.42f*p);
                    float px=a+p*u,py=b+p*v+3*s*(float)Math.sin(Math.PI*p);
                    petal[j*2]=px+rib*v;petal[j*2+1]=py-rib*u;
                    petal[46-j*2]=px-rib*v;petal[47-j*2]=py+rib*u;
                }
                int c=color(rose,silk,.36f+.39f*(i%3)/2+.08f*layer);
                g.fill(petal,c);
                g.stroke(a+u*.55f,b+v*.55f+2*s,a+u,b+v,.85f*s,tint(rose,115));
                g.stroke(a+u*.75f,b+v*.75f+s,a+u,b+v,1.55f*s,tint(rose,103));
            }
        }
    }
    void motion(Lake.Brush g,float t,boolean rich,int density){
        if(leafArea<.15f)return;
        float p=t%(density==1?120:density==2?60:30);
        for(int i=0;i<3;i++){
            float w=(i==0?116:i==1?135:101)*leafArea;
            float wave=(float)Math.sin(t*(.78f+l.breeze)+i*1.58f);
            float x=(i==0?396:i==1?920:1162)+(wave+1.5f*l.wind)*(2+6*l.breeze);
            float y=i==0?625:i==1?572:667;
            float bend=l.rain?l.intensity*(1+(float)Math.sin(t*3+i))*.013f:0;
            boolean active=density>0&&i==0&&dragonfly&&rich&&p<15;
            float settle=active?Math.max(0,Math.min(1,Math.min(p-4,11-p))):0;
            float tilt=.07f*wave*(1+l.breeze)+bend+.08f*settle;
            y+=wave*2+bend*32+settle*5;
            g.stroke(x-9,y+48,x,y,2.7f,stem);
            leaf(g,x,y,w,tilt,.52f+i*.16f,true);
            if(active){
                float a=pad[0],b=pad[1],flight=Math.max(0,Math.max(4-p,p-11));
                float dx=a+(p<4?-1:1)*flight*49;
                float dy=b-4-flight*(27+8*(float)Math.sin(3*t));
                int wing=tint(l.edge,(int)(Math.min(1,Math.min(p,15-p))*190));
                float flap=4+(float)Math.sin(t*13)*flight;
                g.stroke(dx-10,dy-flap,dx+12,dy+flap,3,wing);
                g.stroke(dx-10,dy+flap,dx+10,dy-flap,2,wing);
                g.stroke(dx-17,dy-3,dx+3,dy,2,tint(0xcb4728,wing>>>24));
                g.oval(dx+4,dy,2,2,tint(l.ink,wing>>>24));
                if(p>5&&p<=8){
                    float u=Math.min(1,(p-5)*.5f);
                    drop(g,x+(a-x)*u,y+(b-y)*u+Math.max(0,p-7)*Math.max(0,p-7)*(674-b),3.3f);
                }else if(p>8&&p<9.5)l.ring(g,a,674,(p-8)/1.5f);
            }
        }
    }
}

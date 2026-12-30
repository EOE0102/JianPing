package local.simplehomelite;

import java.util.Random;
import static local.simplehomelite.Lake.color;
import static local.simplehomelite.Lake.tint;

/** Shared garden architecture, drawn into the minute bitmap only. */
final class Garden {
    static void bank(Lake l,Lake.Brush g){
        Random r=new Random(819);
        int mist=color(l.edge,l.ink,l.fog?.18f:.5f);
        int green=color(l.ink,leaf(l),l.day?.38f:.1f);
        for(int layer=0;layer<2;layer++){
            for(int x=0;x<1300;x+=6+r.nextInt(8)){
                float ht=8+(float)Math.pow(Math.cos(.006*x+layer*.8),2)*18+(layer==0?9:0);
                float w=7+r.nextInt(14),y=Lake.H-r.nextFloat()*ht;
                int c=color(green,mist,(layer==0?.6f:.22f)+r.nextFloat()*.25f);
                g.oval(x,y+7,w,8,c);
                g.stroke(x,y+9,x,Lake.H,Math.min(20,w*1.7f),c);
            }
        }
        if(l.lamps>0)for(int i=0;i<29;i++){
            float x=r.nextInt(1280);
            g.oval(x,Lake.H-r.nextFloat()*8,1.2f,.85f,tint(0xffd181,(int)(140*l.lamps)));
        }
    }
    static int leaf(Lake l){
        switch(l.season){
            case 0:return color(0x8a9b65,0x61a349,l.growth);
            case 1:return color(0x61a349,0x517437,l.growth);
            case 2:return color(0x517437,0xc96b38,l.growth);
            default:return color(0x654e40,0x788465,l.growth);
        }
    }
    static void tree(Lake l,Lake.Brush g,Random r,float x,float y,float h,boolean snow){
        int trunk=color(l.ink,0x5f483b,l.day?.69f:.12f);
        int shade=color(l.ink,leaf(l),l.day?.39f:.14f),sun=color(shade,leaf(l),l.day?.65f:.11f);
        boolean peach=l.season==0&&r.nextInt(3)==0;
        if(peach)sun=color(sun,0xffafae,(l.day?.93f:.22f)*Math.max(0,1-2.1f*Math.abs(l.growth-.5f)));
        float k=h*.1f;
        float dx=(r.nextFloat()-.5f)*k*3;
        float mid=x+dx*.74f, fork=y-h*.42f;
        g.fill(new float[]{x-.33f*k,y,x+.32f*k,y,mid+.16f*k,fork,x+dx,y-h*.86f,mid-.17f*k,fork},trunk);
        boolean bare=l.season==3&&h>101;
        for(int i=0;i<7;i++){
            float u=x+dx+(r.nextFloat()-.5f)*h*.81f,v=y-h*(.46f+r.nextFloat()*.49f);
            float w=k*(1.07f+r.nextFloat()*1.34f);
            float a=u+(x-u)*.44f,b=v+(fork-v)*.37f;
            g.stroke(mid,fork,a,b,k*.15f,trunk);
            g.stroke(a,b,u,v,k*.09f,trunk);
            if(bare){
                float end=u+(u-a)*.42f;
                g.stroke(u,v,end,v-1.42f*k,.82f,trunk);
                g.stroke(u,v,u-k*.51f,v-k*.89f,.74f,trunk);
                g.stroke(a,b,a+k*.52f,b-1.04f*k,.79f,trunk);
                if(snow&&i%2==0)g.stroke(a,b-1,u,v-1,1.3f,0xc0f2fcff);
                continue;
            }
            int c=color(shade,sun,r.nextFloat());
            crown(g,r,u,v,w,w*.64f,c);
            crown(g,r,u-w*.22f,v-w*.42f,w*.66f,w*.43f,color(c,sun,.58f));
            if(snow)crown(g,r,u-w*.29f,v-w*.72f,w*.48f,w*.093f,0xd6e9f6ff);
        }
    }
    static void crown(Lake.Brush g,Random r,float x,float y,float w,float h,int c){
        float[] edge=new float[70];
        for(int i=0;i<35;i++){
            double a=i*2*Math.PI/35;
            float f=.81f+r.nextFloat()*.36f;
            edge[2*i]=x+w*f*(float)Math.cos(a);
            edge[2*i+1]=y+h*f*(float)Math.sin(a);
        }
        g.fill(edge,c);
    }
    static void shrubs(Lake l,Lake.Brush g,float from,float to,float y,float slope,boolean snow){
        Random r=new Random(619);
        int base=color(l.ink,leaf(l),l.day?.45f:.09f);
        for(float x=from;x<to;x+=7+r.nextInt(8)){
            float h=7+r.nextFloat()*17,w=9+r.nextFloat()*18,v=y+(x-from)*slope;
            crown(g,r,x,v-h*.6f,w,h*.7f,color(base,l.ink,r.nextFloat()*.48f));
            if(snow)crown(g,r,x,v-h*1.25f,w*.69f,h*.13f,0xdeedf7ff);
        }
    }
    /** A double-eaved hip-and-gable roof, tapering rafters and open timber bays. */
    static void pavilion(Lake l,Lake.Brush g,float x,float y,float s,boolean snow){
        int dark=color(l.ink,l.haze,.09f),red=color(l.ink,0xab4028,l.day?.89f:.49f);
        int lit=color(red,0xffae50,l.lamps*.79f);
        int tiles=color(l.ink,0x587887,l.day?.72f:.25f);
        int trim=color(tiles,l.edge,.48f);
        for(int i=-2;i<=2;i++){
            float a=x+i*24*s;
            g.stroke(a,y,a,y-43*s,5*s,dark);
            g.stroke(a-s,y,a-s,y-42*s,3.3f*s,red);
            g.stroke(a-4*s,y-39*s,a+4*s,y-39*s,4*s,lit);
            g.stroke(a,y-34*s,a+Math.signum(-i)*7*s,y-40*s,2*s,red);
            if(i==-2||i==2){
                int lamp=color(0xb83c22,0xffbd63,l.lamps);
                float u=a+Math.signum(-i)*9*s;
                g.stroke(u,y-31*s,u,y-18*s,s,red);
                g.oval(u,y-27*s,3.5f*s,5*s,lamp);
                if(l.lamps>0)g.glow(u,y-27*s,19*s,tint(lamp,(int)(151*l.lamps)));
            }
        }
        g.stroke(x-55*s,y-41*s,x+55*s,y-41*s,7*s,red);
        g.stroke(x-48*s,y-38*s,x+48*s,y-38*s,s,lit);
        g.stroke(x-36*s,y-59*s,x+36*s,y-59*s,14*s,dark);
        for(int j=0;j<2;j++){
            float w=(j==0?79:56)*s,z=y-(44+22*j)*s;
            float[] roof={-1,-13,-.96f,-9,-.86f,-8,-.68f,-10,-.48f,-14,-.30f,-22,.30f,-22,
                .48f,-14,.68f,-10,.86f,-8,.96f,-9,1,-13,.96f,-5,.83f,1,-.83f,1,-.96f,-5};
            for(int i=0;i<roof.length;i+=2){roof[i]=x+w*roof[i];roof[i+1]=z+s*roof[i+1];}
            g.fill(roof,tiles);
            for(int i=-19;i<=19;i++){
                float u=i/20f;
                float height=21-14*Math.abs(u*u);
                g.stroke(x+u*w*.66f,z-height*s,x+u*w*.88f,z-3*s,.84f*s,tint(trim,118));
            }
            g.stroke(x-w*.83f,z,x+w*.83f,z,4.6f*s,dark);
            for(int i=-1;i<=1;i+=2){
                g.stroke(x+i*w*.82f,z,x+i*w*.97f,z-7*s,3*s,dark);
                g.stroke(x+i*w*.97f,z-7*s,x+i*w,z-13*s,1.6f*s,dark);
                g.stroke(x+i*w*.27f,z-22*s,x+i*w*.42f,z-26*s,2.4f*s,dark);
                if(snow)g.stroke(x+i*w*.55f,z-12*s,x+i*w*.91f,z-9*s,3*s,0xfff4fbff);
            }
            g.stroke(x-w*.31f,z-22*s,x+w*.31f,z-22*s,4*s,dark);
            g.stroke(x-w*.3f,z-24*s,x+w*.3f,z-24*s,snow?3*s:s,snow?0xfff4fbff:trim);
        }
        g.stroke(x-52*s,y-9*s,x+52*s,y-9*s,2*s,red);
        g.stroke(x-57*s,y,x+57*s,y,4*s,dark);
        for(int i=-10;i<=10;i++)g.stroke(x+i*5*s,y,x+i*5*s,y-9*s,1.3f*s,red);
    }
}

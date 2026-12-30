package local.simplehomelite;

import java.util.Random;
import static local.simplehomelite.Lake.color;
import static local.simplehomelite.Lake.tint;

/** The opening is cut out of the masonry. Snow is a separate layer over the deck. */
final class BrokenBridge {
    private final Lake l;
    private final float[] canopy=new float[36];
    private final int stone,dark,rim;
    private static final int C=662,R=166;
    BrokenBridge(Lake lake){
        l=lake;
        dark=color(l.ink,l.haze,l.fog?.41f:.19f);
        stone=color(dark,0x938a76,l.day?.82f:.14f);
        rim=color(stone,l.edge,l.day?.48f:.31f);
    }
    private static float base(float x){return 392-(x-C)*.045f;}
    static float deck(float x){
        float k=Math.abs((x-C)/432);
        // A low crest, with two long, nearly straight approaches into the causeway.
        return base(x)-113+70*(k<.45f?k*k*1.43f:1.29f*k-.29f);
    }
    private static float arch(float x){
        float k=(x-C)/R;
        return base(x)-85*(float)Math.sqrt(Math.max(0,1-k*k));
    }
    void still(Lake.Brush g){
        Random r=new Random(318);
        boolean snow=l.snowCover;
        int white=color(l.edge,0xf3fbff,.77f);
        // Far side of the arch, offset so that sunlight reaches the inner soffit.
        for(int i=0;i<165;i++){
            float d=i*.61f,u=i<139?R*(float)Math.sqrt(1-d*d/(85*85)):0;
            float wobble=2*(float)Math.sin(d*.7)+r.nextFloat()*4;
            float left=C-u+wobble,right=C+u+wobble;
            int c=tint(dark,(int)(136*(1-i/187f)));
            float y=392+d;
            g.stroke(182+wobble,y+18,left,y+u*.045f,1.5f,c);
            g.stroke(right,y-u*.045f,1130+wobble,y-19,1.5f,c);
            if(i%3==0)g.stroke(left-26,y,left+12,y,1,tint(l.edge,57));
        }
        g.oval(90,437,280,26,tint(dark,126));
        g.oval(1200,377,232,18,tint(dark,136));
        for(int i=0;i<25;i++){
            boolean left=i<12;
            float x=left?r.nextInt(290):1015+r.nextInt(290);
            Garden.tree(l,g,r,x,base(x)-46,52+r.nextInt(106),snow);
        }
        Garden.shrubs(l,g,0,278,373,-.045f,snow);
        Garden.shrubs(l,g,1016,1290,332,-.045f,snow);
        Garden.pavilion(l,g,1170,base(1170)-51,1.04f,snow);
        for(int k=0;k<2;k++){
            float x=k==0?0:1010,y=base(x);
            g.fill(new float[]{x,y-47,x+275,y-60,x+275,y-8,x,y+8},dark);
            for(int i=0;i<85;i++){
                float u=x+r.nextFloat()*276,v=base(u)-5-r.nextFloat()*36;
                g.oval(u,v,r.nextFloat()*18+6,r.nextFloat()*7+3,color(dark,stone,r.nextFloat()));
            }
            g.stroke(x,y-47,x+274,y-59,8,snow?white:rim);
        }
        // One continuous polygon, even when visibility is poor.
        float[] wall=new float[172*4];
        for(int i=0;i<172;i++){
            float x=C-427.5f+i*5;
            wall[2*i]=x;wall[2*i+1]=deck(x);
            wall[686-2*i]=x;wall[687-2*i]=arch(x);
        }
        g.fill(wall,stone);
        for(int j=0;j<12;j++){
            for(float x=C-418+j%2*14;x<C+405;x+=28){
                float y=base(x)-j*10-5;
                if(y>deck(x)+7&&y<arch(x)-7&&y<arch(x+24)-6){
                    float z=y-1;
                    g.stroke(x,y,x+24,z,8.5f,tint(r.nextBoolean()?dark:rim,34+r.nextInt(49)));
                    g.stroke(x,y+4,x+26,z+4,.9f,tint(dark,103));
                    g.stroke(x,y-4,x,y+4,.85f,tint(dark,98));
                }
            }
        }
        // Wedge stones along the arch with a shadowed inner edge.
        for(int i=0;i<42;i++){
            double a=Math.PI*i/42,b=Math.PI*(i+1)/42;
            float x=(float)Math.cos(a),u=(float)Math.cos(b);
            float y=(float)Math.sin(a),v=(float)Math.sin(b);
            float px=C+R*x,py=base(px)-85*y,qx=C+R*u,qy=base(qx)-85*v;
            g.stroke(px,py+4,qx,qy+4,9,dark);
            g.fill(new float[]{px,py,qx,qy,qx+15*u,qy-13*v,px+15*x,py-13*y},
                color(stone,rim,.29f+r.nextFloat()*.6f));
            g.stroke(px,py,px+15*x,py-13*y,1.1f,dark);
            g.stroke(px,py,qx,qy,1.8f,stone);
        }
        float[] road=new float[196];
        for(int i=0;i<=48;i++){
            float x=C-432+i*18,y=deck(x);
            road[i*2]=x;road[i*2+1]=y-11;
            road[194-i*2]=x;road[195-i*2]=y+2;
        }
        g.fill(road,l.rain||l.afterRain?color(dark,stone,.45f):stone);
        float last=C-432;
        for(int i=0;i<=48;i++){
            float x=C-432+i*18,y=deck(x);
            if(i>0){
                float z=deck(last);

                g.stroke(last,z+2,x,y+2,2,dark);
                float frost=Math.min(1,Math.max(0,(Math.abs(x-C+42)-64)/95));
                if(snow&&frost>0){
                    g.fill(new float[]{last-1,z-10,x+1,y-10,x+1,y-r.nextFloat()*3,last-1,z-r.nextFloat()*3},
                            tint(white,(int)(255*frost)));
                }
            }
            last=x;
        }
        for(int i=0;i<185;i++){
            float x=r.nextInt(1280),y=base(x)+r.nextInt(104);
            g.stroke(x,y,x+r.nextFloat()*36,y,.5f+r.nextFloat(),tint(l.edge,57));
        }
        for(int j=0;j<2;j++){
            float x=j==0?0:1094,b=j==0?230:1282;
            float a=base(x)-43,z=base(b)-43;
            // The causeway meets the paving flush. Only its low stone edge continues.
            g.stroke(x,a-4,b,z-4,12,snow?white:rim);
            g.stroke(x,a+1,b,z+1,2.6f,stone);
            for(int i=0;i<23;i++){
                float u=x+(b-x)*i/23,v=base(u)-39;
                g.stroke(u,v,u+(b-x)/24,v-.55f,2,color(dark,rim,.32f+r.nextFloat()*.48f));
                if(!snow && (u<168||u>1168))g.oval(u,v-1,6+r.nextFloat()*7,2.9f,tint(Garden.leaf(l),135));
            }
        }
        parapet(g,258,1067);
        if(l.fog)g.fade(234,437,tint(l.haze,0),tint(l.haze,72));
        Willow.still(l,g);
    }
    /** Low solid parapet with raised square posts stops before the shore. Draw over walkers. */
    void parapet(Lake.Brush g,float from,float to){
        int cap=l.snowCover||l.snow||l.ice?color(l.edge,0xf3fbff,.8f):rim;
        int panel=color(stone,rim,.36f),shadow=color(stone,dark,.31f);
        for(int i=0;i<=16;i++){
            float x=C+(i-8)*45,y=deck(x),u=x+45,v=deck(u);
            if(u<from||x>to)continue;
            if(i<16){
                g.stroke(x,y-10,u,v-10,15,panel);
                g.stroke(x,y-4,u,v-4,2.7f,shadow);
                g.stroke(x+6,y-8,u-6,v-8,4.8f,stone);
                g.stroke(x+7,y-7,u-7,v-7,1,rim);
                g.stroke(x,y-15,u,v-15,2.7f,shadow);
                g.stroke(x,y-17,u,v-17,3,cap);
            }
            g.stroke(x+2,y-4,x+2,y-19,6,dark);
            g.stroke(x-1,y-4,x-1,y-19,5,rim);
            g.stroke(x-2,y-21,x+3,y-21,4,stone);
            g.stroke(x-3,y-23,x+3,y-23,2,cap);
        }
    }
    void motion(Lake.Brush g,float t,boolean rich,int density){
        Willow.motion(l,g,t,rich);
        if(!rich||density<=0||!l.rain||l.ice||l.intensity>1||l.breeze>.74f)return;
        float p=t%(density==1?180:density==2?90:60);
        if(p>53)return;
        float approach=Math.min(1,p/26),out=Math.max(0,(p-29)/24);
        float x=C+361*out;
        float scale=Math.max(0,Math.min(1,Math.min(p,53-p)/3));
        float merge=Math.min(1,Math.max(0,(p-26)/3));
        walker(g,x-7-368*(1-approach),scale,1+merge*.26f,0xbf382d);
        walker(g,x+7+368*(1-approach),scale,1-merge,0x639f9c);
        parapet(g,x-18-368*(1-approach),x-368*(1-approach)+4);
        if(approach<1)parapet(g,x+368*(1-approach)-4,x+368*(1-approach)+19);
    }
    private void walker(Lake.Brush g,float x,float s,float size,int dye){
        float y=deck(x)-6;
        int c=color(l.ink,dye,l.day?.85f:.55f);
        if(s<=0)return;
        g.stroke(x,y,x,y-20*s,6*s,l.ink);
        g.oval(x,y-24*s,3.5f*s,4*s,l.ink);
        if(size<=0)return;
        g.stroke(x+2,y-18*s,x+2,y-39*s,s,l.ink);
        for(int i=0;i<18;i++){
            double angle=i*Math.PI/17;
            canopy[2*i]=x+16*size*s*(float)Math.cos(angle);
            canopy[2*i+1]=y-s*(30+8*(float)Math.sin(angle)+i%2*.58f);
        }
        g.fill(canopy,c);
        g.stroke(x,y-37*s,x-8*size*s,y-31*s,s,tint(l.light,139));
    }
}

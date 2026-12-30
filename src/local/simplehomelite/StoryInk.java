package local.simplehomelite;

import static local.simplehomelite.Lake.color;
import static local.simplehomelite.Lake.tint;

/** Original paper-cut figures. Everything moves around joints in scene coordinates.
 * One reusable workspace per Lake, no path, bitmap or shader allocation during motion. */
class StoryInk {
    final Lake l;
    Lake.Brush g;
    float t,alpha=1;
    boolean rich;
    final float[] four=new float[8],sail=new float[42];
    int ink,rice,jade,blue,red,gold,skin,wood;
    StoryInk(Lake lake){
        l=lake;
        ink=0xff102133;rice=0xfffff9e7;jade=0xff48aba2;blue=0xff81b3cf;
        red=0xffc54029;gold=0xffffcf6c;skin=0xfffbd7ab;wood=0xff854331;
    }
    static float sin(float x){return (float)Math.sin(x);}
    static float cos(float x){return (float)Math.cos(x);}
    static float unit(float x){return x<0?0:x>1?1:x;}
    static float smooth(float a,float b,float p){
        float x=unit((p-a)/(b-a));return x*x*(3-2*x);
    }
    static float window(float a,float b,float duration,float p){
        return smooth(a,a+duration,p)*(1-smooth(b-duration,b,p));
    }
    private int shade(int c){return alpha>=1?c:tint(c,(int)((c>>>24)*alpha));}
    void line(float x,float y,float u,float v,float w,int c){
        g.stroke(x,y,u,v,w,shade(c));
    }
    void oval(float x,float y,float w,float h,int c){
        g.oval(x,y,w,h,shade(c));
    }
    void polygon(float[] points,int c){g.fill(points,shade(c));}
    void quad(float x,float y,float i,float j,float u,float v,float m,float n,int c){
        four[0]=x;four[1]=y;four[2]=i;four[3]=j;four[4]=u;four[5]=v;four[6]=m;four[7]=n;
        polygon(four,c);
    }
    void halo(float x,float y,float w,int c,float power){
        if(power<.005f)return;
        for(int i=rich?4:2;i>0;i--)oval(x,y,w*i*.3f,w*i*.29f,tint(c,(int)(power*(i==1?50:54/(i*i)))));
    }
    void spark(float x,float y,float k){
        if(k<.02f)return;
        halo(x,y,13,0xffb02d,k);
        line(x-8*k,y,x+8*k,y,1,gold);
        line(x,y-12*k,x,y+12*k,1,rice);
        oval(x,y,2*k,2*k,0xfffffbba);
    }
    void lantern(float x,float y,float s,float light){
        halo(x,y,s*34,0xff9216,light);
        line(x,y-15*s,x,y+16*s,s,gold);
        oval(x,y,s*8.5f,s*10,0xff8e2519);
        oval(x,y,s*7,s*10,color(red,0xff9034,light));
        oval(x,y,s*4,s*9,color(0xffeb5622,0xffffd376,light));
        line(x-4*s,y-10*s,x+4*s,y-10*s,s*2,gold);
        line(x-4*s,y+10*s,x+4*s,y+10*s,s*2,gold);
        line(x,y+12*s,x+s*sin(t*2),y+19*s,s*2.4f,red);
    }
    // s=1 is a 56px figure. Signed turn separates body facing and head turn.
    void figure(float x,float y,float s,float turn,int robe,float walk,float bend,float reach){
        float u=x+turn*bend*s*18,v=y-(34-19*bend)*s;
        float hx=u+turn*s*(1+bend*5),hy=v-(10-bend*5)*s;
        float foot=s*walk*7;
        int shade=color(robe,ink,.35f),trim=color(robe,rice,.57f);
        line(x-4*s+foot,y-s,x+foot,y-s,2.6f*s,ink);
        line(x+4*s-foot,y-s,x-foot,y-s,2.6f*s,ink);
        quad(x-4*s,y-24*s,x+5*s,y-22*s,x+12*s-foot*.48f,y-3*s,x-10*s+foot*.48f,y-3*s,shade);
        quad(u-6*s,v-2*s,u+6*s,v-2*s,x+8*s,y-4*s,x-9*s,y-6*s,robe);
        line(u+turn*3*s,v-2*s,u-turn*1.5f*s,v+7*s,1.4f*s,trim);
        line(x-6*s+turn*bend*6*s,y-23*s,x+6*s+turn*bend*6*s,y-23*s,2*s,
            robe==rice?jade:robe==jade?gold:wood);
        float handX=u+turn*(7+10*reach)*s,handY=v+(14-17*reach)*s;
        line(u,v+2*s,handX,handY,s*6.7f,shade);
        line(u,v+2*s,handX-s*turn,handY-s,s*4.8f,robe);
        oval(handX+s*turn,handY,2.1f*s,2.1f*s,skin);
        line(hx,hy+3*s,u,v,s*3,skin);
        oval(hx,hy,5.8f*s,7*s,ink);
        oval(hx+turn*s*2.5f,hy+1.5f*s,4*s,4.8f*s,skin);
        oval(hx-turn*s*1.6f,hy-3.5f*s,5.8f*s,4.4f*s,ink);
        if(robe==blue||robe==wood){
            line(hx-turn*4*s,hy-7*s,hx+turn*2*s,hy-7*s,6*s,ink);
            line(hx-turn*4*s,hy-8*s,hx-turn*10*s,hy+3*s,1.5f*s,ink);
        }else{
            oval(hx-turn*3*s,hy-8*s,4.4f*s,4.2f*s,ink);
            line(hx-turn*5*s,hy-6*s,u-turn*6*s,v+7*s,3.4f*s,ink);
            line(hx-turn*9*s,hy-6*s,hx+3*s*turn,hy-8*s,1.1f*s,gold);
            oval(hx-turn*8*s,hy-6*s,2.1f*s,2*s,robe);
        }
    }
    void parasol(float x,float y,float s,float open,int dye,float tilt){
        if(open<=.025f)return;
        float w=s*open*37,cy=y-42*s;
        line(x,y,x+tilt*18,cy-4*s,1.8f*s,wood);
        float cx=x+tilt*14;
        for(int i=0;i<=20;i++){
            float a=i*.15707963f;
            sail[i*2]=cx+w*cos(a);
            sail[i*2+1]=cy+s*(18-13*open*sin(a)+(i%2)*1.2f)+tilt*w*.35f*cos(a);
        }
        polygon(sail,dye);
        for(int i=0;i<=20;i+=4){
            line(cx,cy+s*(18-13*open),sail[i*2],sail[i*2+1],.85f*s,tint(wood,119));
        }
        line(cx-w,cy+s*18-tilt*w*.35f,cx+w,cy+s*18+tilt*w*.35f,1.4f*s,wood);
        oval(cx,cy+3*s,s*2.1f,s*2,gold);
    }
    // A narrow West Lake sampan. The sweep pivots at the raised stern.
    void sampan(float x,float y,float s,boolean roof,boolean lanterns,float lift){
        int timber=l.day?0xff5b382b:0xff231f27;
        float row=sin(t*2.7f),h=cos(t*2.7f);
        int strips=rich?15:7;
        for(int i=0;i<strips;i++){
            float dx=(i*37%127-64)*s;
            float d=s*(4+17*i/(float)strips+sin(t*2+i));
            line(x+dx-s*10,y+d,x+dx+s*9,y+d,s*1.9f,tint(i%4==0?gold:ink,112-i*4));
        }
        for(int i=0;i<4;i++){
            float p=(t*.5f+i*.25f)%1;
            line(x+(38+93*p)*s,y+2*s,x+(69+110*p)*s,y+(2+8*p)*s,1.3f*s,tint(l.light,(int)(134*(1-p))));
        }
        quad(x-s*83,y-s*15,x+s*79,y-s*12,x+s*59,y-s,x-s*62,y-s,timber);
        line(x-83*s,y-15*s,x-56*s,y-10*s,2*s,gold);
        line(x-56*s,y-10*s,x+77*s,y-12*s,2*s,wood);
        line(x-57*s,y-4*s,x+57*s,y-4*s,1.05f*s,0xffcd844d);
        if(roof){
            for(int j=-1;j<=1;j+=2)line(x+j*35*s,y-11*s,x+j*35*s,y-49*s,3*s,timber);
            quad(x-35*s,y-46*s,x+35*s,y-46*s,x+32*s,y-13*s,x-35*s,y-13*s,0xa01a2331);
            oval(x,y-47*s,47*s,9*s,0xffce9154);
            line(x-47*s,y-46*s,x+47*s,y-46*s,3*s,wood);
            for(int j=-3;j<=3;j++)line(x+(j*11+3)*s,y-54*s,x+j*11*s,y-47*s,s,tint(gold,144));
            quad(x-32*s,y-46*s,x+29*s,y-46*s,x+(23+15*lift)*s,y-(23+16*lift)*s,
                x-(19-13*lift)*s,y-(16+25*lift)*s,0xff49636a);
            line(x-19*s+13*lift*s,y-(16+25*lift)*s,x+(23+15*lift)*s,y-(23+16*lift)*s,s,rice);
            if(lanterns)lantern(x-37*s,y-36*s,.62f*s,.95f);
        }
        float u=x+(53+row*3)*s,v=y-32*s;
        line(x+57*s,y-11*s,x+55*s,y-24*s,4*s,ink);
        line(x+55*s,y-23*s,u,v,7*s,0xff395567);
        oval(u,v-6*s,3.9f*s,4.5f*s,ink);
        quad(u-10*s,v-7*s,u,v-13*s,u+10*s,v-7*s,u,v-6*s,0xffd39245);
        float end=x+(85-row*12)*s,bottom=y+(6+h*6)*s;
        line(u,v,x+53*s+5*s*row,y-26*s,4*s,wood);
        line(x+(50+5*row)*s,y-25*s,end,bottom,1.9f*s,0xffb77742);
        line(end-6*s,bottom-5*s,end,bottom,3*s,timber);
        if(h>-.4f)oval(end,bottom+2,8*s,1.4f*s,tint(l.light,139));
    }
}

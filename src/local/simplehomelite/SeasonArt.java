package local.simplehomelite;

import static local.simplehomelite.Lake.color;
import static local.simplehomelite.Lake.tint;

/** Calendar and story layers. The same normalized timeline works at low frame rates.
 * Motion is composed after scenery and before precipitation. */
final class SeasonArt extends StoryInk {
    final TermDetails terms;
    SeasonArt(Lake lake){super(lake);terms=new TermDetails(lake);}

    void draw(Lake.Brush brush,float seconds,SeasonFrame frame,boolean detailed){
        g=brush;t=seconds;rich=detailed;alpha=1;
        float p=unit(frame.progress);
        if(frame.story==0){
            if(frame.term>0&&frame.term<=24)terms.draw(g,seconds,frame.term,frame.termDay,rich);
            if(frame.holiday!=0)festival(frame.holiday,frame.manual?p:(t%26)/26);
        }else if(l.bridge!=null){
            if(frame.story==2)surprise(p);
            else if(frame.story==3)reunion(p);
            else encounter(p,frame.story==6);
        }else if(l.lotus!=null&&frame.story==4)riddle(p,false);
        else if(l.shore!=null){
            if(frame.story==5)moon(p,false);
            else if(frame.story==7)cruise(p);
            else if(frame.story==8&&calm(l))fish(g,l,p,rich);
        }
        g=null;
    }

    private void walker(float x,int robe,float dir,float speed,float bend,float arm){
        float y=BrokenBridge.deck(x)-6;
        float step=sin(t*6+x*.005f)*speed;
        figure(x,y,1.05f,dir,robe,step,bend,arm);
        if(l.lamps>.32f&&robe==blue&&bend<.08f)lantern(x+dir*13,y-16,.48f,l.lamps);
    }
    private void meeting(float p,boolean pairOnly){
        float ingress=smooth(0,.4f,p),leave=smooth(.67f,1,p);
        float x=405+225*ingress+239*leave;
        float y=885-205*ingress+249*leave;
        float speed=sin(ingress*3.1416f)+sin(leave*3.1416f);
        float bow=pairOnly?0:window(.38f,.62f,.095f,p);
        float reach=window(.47f,.83f,.11f,p);
        float turn=1-2*smooth(.39f,.51f,p)+2*smooth(.65f,.76f,p);
        walker(x,blue,1,speed,bow,reach*(1-bow));
        walker(y,rice,turn,speed,0,reach);
        if(!pairOnly){
            walker(y+41,jade,-1+2*smooth(.72f,.82f,p),speed,0,0);
            float a=651+3*reach,b=BrokenBridge.deck(651)-24-(1-bow)*18*smooth(.47f,.58f,p);
            line(a-5,b+1,a+5,b-2,2,gold);
            spark(a+5,b-2,window(.22f,.73f,.13f,p)*(.7f+.3f*sin(t*5)));
        }
        l.bridge.parapet(g,x-13,x+14);
        l.bridge.parapet(g,y-13,y+(pairOnly?14:55));
    }
    private void encounter(float p,boolean full){
        boolean waiting=l.cover>.4f&&l.code>=0, rain=full||l.rain;
        float bridgeEnd=rain||waiting?.49f:1;
        if(p<bridgeEnd){
            alpha=window(0,bridgeEnd,.055f,p);
            meeting(p/bridgeEnd,false);
        }
        if(!rain&&!waiting||p<.39f)return;
        float board=smooth(.49f,.68f,p);
        float leave=smooth(.7f,1,p);
        float x=999+218*(1-smooth(.39f,.55f,p))-877*leave;
        float y=459+1.5f*sin(t*1.6f)+34*leave;
        float s=1.34f;
        alpha=window(.39f,1,.06f,p);
        // Landing steps and ramp meet both the causeway and the gunwale.
        if(board<1||p<.78f){
            float keep=alpha;
            alpha*=1-smooth(.70f,.78f,p);
            for(int i=0;i<12;i++){
                float a=1175-i*8,b=332+i*10;
                line(a,b,a+77,b,12,color(l.ink,0x97836b,l.day?.9f:.52f));
                line(a-4,b-3,a+70,b-3,2,tint(l.edge,178));
            }
            alpha=keep;
        }
        float z=y-16;
        if(p<.71f){
            float dock=alpha;
            alpha*=window(.47f,.71f,.055f,p);
            line(1102,439,1015,z,7,wood);
            line(1102,435,1015,z-3,2,gold);
            alpha=dock;
        }
        boolean shelter=l.rain&&l.intensity>1&&!full;
        sampan(x,y,s,shelter,!l.day,board*.93f);
        // Staggered steps bring each figure aboard in turn. At the last step
        // the white robe turns back towards the scholar.
        for(int i=0;i<3;i++){
            float enter=.47f+i*.048f,step=smooth(enter,enter+.11f,p);
            if(p<=enter)continue;
            float settle=waiting&&!rain?step*.41f:step;
            float feet=z-(1-settle)*13,px=x+(i*37-42)*s;
            float u=px+(1116-px)*(1-settle);
            if(!rain){u=1088+i*24;feet=437-i*9;}
            float keep=alpha;
            alpha*=smooth(enter,enter+.025f,p);
            int robe=i==0?jade:i==1?rice:blue;
            float facing=i==1?1:i==2?-1:1;
            if(!shelter||step<.98f)figure(u,feet,1.19f,facing,robe,sin(t*6)*(1-step),0,step*.58f);
            else{
                oval(px,feet-27,5,6,skin);
                line(px,feet-21,px,feet-5,9,robe);
            }
            alpha=keep;
        }
        if(rain&&!shelter)parasol(x+7-31*leave,z-32,1.39f,smooth(.65f,.76f,p),rice,-.32f+sin(t)*.09f);
        alpha=1;
    }
    private void surprise(float p){
        alpha=window(0,1,.08f,p);
        float lift=window(.27f,.78f,.12f,p),x=906-smooth(0,1,p)*372;
        float y=473+sin(t*1.7f)*2+lift*3;
        sampan(x,y,1.8f,true,true,lift);
        float turn=smooth(.34f,.83f,p);
        if(turn>0&&turn<1){
            float keep=alpha;alpha*=sin(turn*3.14159f);
            for(int i=0;i<21;i++){
                float u=x+68-turn*394+i*9;
                float v=y+34+turn*77+sin(i*.34f+t*2)*11;
                line(u-5,v,u+5,v+sin(.34f*i+t*2+1)*2,1+6*sin(i*.148f),0xbdeaffdc);
                line(u-12,v+6,u+14,v+6,.8f,tint(l.light,122));
            }
            alpha=keep;
        }
        if(p>.49f){
            float k=smooth(.49f,.67f,p);
            float u=x-95-k*63,v=y-13+33*k+sin(2*t);
            line(u-22,v-7,u+25,v+3,2,wood);
            quad(u-21,v-7,u+7,v-4,u+8,v+3,u-21,v-4,rice);
            if(k>.92f)line(u-29,v+5,u+29,v+5,1,tint(l.light,145));
        }
        alpha=1;
    }
    private void reunion(float p){
        alpha=window(0,1,.08f,p);
        meeting(p,true);
        float x=680+249*smooth(.67f,1,p);
        parasol(x-12,BrokenBridge.deck(x)-36,1.18f,smooth(.53f,.69f,p),rice,-.42f);
        alpha=1;
    }
    private void rabbit(float x,float y,float s,int c,boolean lit){
        if(lit)halo(x,y,s*34,gold,.47f+.45f*l.lamps);
        line(x-1*s,y-5*s,x-10*s,y-18*s,4.5f*s,c);
        line(x+3*s,y-5*s,x+2*s,y-20*s,4.8f*s,c);
        oval(x,y,8*s,8*s,c);
        oval(x-5*s,y+7*s,s*11,s*7,c);
        oval(x-16*s,y+4*s,s*3,s*3,c);
        if(lit){
            line(x-5*s,y-9*s,x-9*s,y-16*s,1.6f*s,red);
            oval(x+3*s,y-1*s,s*1.35f,s*1.35f,ink);
            line(x-6*s,y+13*s,x-5*s,y+20*s,s*1.9f,red);
        }
    }
    private void riddle(float p,boolean small){
        float k=smooth(.15f,.4f,p),lift=window(.51f,.81f,.12f,p),exit=smooth(.77f,.99f,p);
        float deck=490;
        int dark=color(l.ink,wood,.47f),light=color(wood,red,.36f+.39f*l.lamps);
        if(small){
            float x=726+sin(t*1.4f)*4;
            line(726,247,x,265,1,gold);
            rabbit(x,267,.83f,0xffffedc3,true);
            quad(761,246,773,246,770+5*sin(t),271,758+5*sin(t),271,red);
            return;
        }
        alpha=window(0,1,.065f,p);
        // Near edge of an open gallery. A covered space even on a rainy night.
        quad(491,deck-6,1280,deck-6,1280,deck+20,458,deck+20,dark);
        line(462,deck+11,1280,deck+11,7,wood);
        for(int i=0;i<6;i++){
            float x=480+154*i;
            line(x,deck+18,x-4,deck+60,16,dark);
            line(x+5,deck+19,x+2,deck+58,3,light);
            line(x-9,deck+56,x+12,deck+56,4,tint(l.haze,147));
        }
        // Curled eave tips, a row of tile ends, beam brackets and an open rail behind the family.
        int roof=color(ink,0x556674,l.day?.89f:.31f);
        quad(428,277,457,302,512,314,490,335,roof);
        quad(428,277,445,304,488,335,512,314,roof);
        quad(486,332,538,304,1280,304,1280,335,roof);
        line(429,277,451,304,4,ink);
        line(450,304,489,329,5,ink);
        line(489,329,1280,329,7,ink);
        line(520,313,1280,313,2,tint(l.edge,133));
        line(536,303,1280,303,4,ink);
        for(int j=0;j<(rich?48:28);j++){
            float x=492+j*(rich?17:29);
            line(x,325,x+26,307,1.7f,tint(l.edge,93));
            oval(x,327,4,3,color(roof,ink,.18f));
        }
        line(507,462,1280,462,6,dark);
        line(507,459,1280,459,2,light);
        for(int i=0;i<23;i++){
            float u=511+i*34;
            line(u,463,u,486,4,dark);
            if(rich)line(u,470,u+15,486,2,light);
        }
        line(488,489,1280,489,5,light);
        line(497,336,1280,336,13,dark);
        line(500,332,1280,332,4,light);
        line(403,295,493,325,4,dark);
        for(int i=0;i<8;i++){
            float x=535+102*i;
            float y=360+3*sin(t+i);
            line(x,336,x+sin(t*2+i)*3,y,1.5f,gold);
            lantern(x+sin(t*2+i)*3,y,1.24f,.59f+.4f*l.lamps);
            if(i!=2){
                float dx=sin(i+t*2)*6;
                quad(x-5,y+21,x+5,y+21,x+6+dx,y+44,x-4+dx,y+44,red);
            }
        }
        for(int i=0;i<2;i++){
            float x=505+i*632;
            line(x,341,x,deck,17,dark);
            line(x-3,339,x-3,deck,10,light);
            line(x,379,x+(i==0?37:-37),342,8,dark);
            line(x-17,345,x+19,345,8,dark);
            line(x-14,351,x+15,351,6,light);
            line(x-10,480,x+10,480,9,ink);
        }
        float swing=sin(t*2.6f)*6*(1-lift);
        float q=739+swing,flip=1-.97f*sin(smooth(.27f,.39f,p)*3.14159265f),w=26*flip;
        line(739,374,q,387,1.4f,gold);
        quad(q-w,386,q+w,386,q+w,454,q-w,454,0xffaf2822);
        line(q-w,386,q+w,386,2,gold);
        line(q-w,453,q+w,453,2,gold);
        if(p>.33f&&flip>.53f)rabbit(q+4,425,1.32f,0xff521c21,false);
        float family=294*(1-k)+410*exit;
        float walk=sin(t*6)*(sin(3.14159f*k)+sin(3.14159f*exit));
        float bend=window(.67f,.84f,.065f,p);
        float x=789+family;
        float keep=alpha;alpha*=window(.12f,.985f,.08f,p);
        figure(x+68,deck,1.76f,-1,blue,walk,bend*.7f,.29f);
        figure(x+123,deck,1.64f,-1,jade,-walk,bend*.68f,.48f);
        figure(x,deck-lift*5,1.12f,-1,red,walk,(1-lift)*.14f,lift);
        float lx=x-46,ly=468-43*lift;
        line(x-14,deck-29-20*lift,lx,ly-27,2,gold);
        rabbit(lx,ly,1.32f,0xffffedbd,true);
        alpha=keep;
        if(rich)for(int i=0;i<18;i++){
            float d=i*2.8f,b=sin(t*2+i*3.47f)*5;
            float a=633+b,u=672+b-(k*36)+exit*60;
            int glow=tint(gold,(int)((155-i*6)*(.41f+l.lamps*.54f)));
            line(a-6,517+d,a+8,517+d,1.65f,glow);
            line(u-8,518+d,u+5,518+d,1.75f,tint(red,glow>>>24));
        }
        alpha=1;
    }

    private void moon(float p,boolean small){
        // Only project the real moon if it is actually over this part of the lake.
        float cx=l.mx,cy=507;
        float boat=1510-1800*smooth(.19f,.885f,p);
        float crossing=unit((1510-cx)/1800f);
        float lead=.19f+.695f*(float)(Math.acos(1-2*crossing)/Math.PI);
        float visibility=window(.015f,1,.085f,p);
        boolean brightMoon=l.lunar&&!l.day&&l.direct>.14f;
        for(int i=0;i<3;i++){
            float x=i==0?1089:i==1?917:1145;
            float y=i==0?454:i==1?597:602;
            float s=i==0?.49f:i==1?.67f:1.10f;
            float lamp=smooth(i*.072f,.078f+i*.072f,p)*(1-smooth(.91f,1,p));
            if(lamp<=0)continue;
            float pulses=lamp*(.87f+.12f*sin(2.6f*t+i*1.5f));
            alpha=lamp;
            halo(x,y-27*s,32*s,0xffaf39,pulses);
            for(int z=-1;z<=1;z++)
                oval(x+12*z*s,y-(28-Math.abs(z))*s,(z==0?3:1.7f)*s,3.3f*s,0xffffed9b);
            int n=small?5:rich?21:10;
            float peak=.39f+i*.07f;
            for(int k=0;k<n;k++){
                float d=k/(float)n;
                float split=window(peak+d*.09f,peak+.31f+d*.09f,.105f,p);
                float u=x+(4+d*5+split*31)*sin(k*13.8f+t*2.8f);
                float v=y+s*(5+d*91);
                line(u-4*s-d*4,v,u+6*s,v,s*1.6f,tint(gold,(int)(pulses*(197-130*d))));
            }
        }
        alpha=1;
        if(small)return;
        if(brightMoon){
            alpha=visibility*l.direct;
            int slices=rich?46:24;
            float terminator=cos(l.phase*6.2831853f);
            for(int k=0;k<slices;k++){
                float d=2*k/(float)slices-1;
                float spread=window(lead-.053f+.058f*d,lead+.215f+.045f*d,.058f,p);
                float u=cx+(1.5f+spread*74)*sin(k*2.71f+t*2.4f),v=cy+32*d;
                float w=39*(float)Math.sqrt(1-d*d);
                float a=l.phase<.5f?u+terminator*w:u-w;
                float b=l.phase<.5f?u+w:u-terminator*w;
                float ripple=.55f+.38f*sin(t*3+k*11.17f);
                int silver=tint(0xfff1ca,(int)((134+ripple*98)*(1-.42f*spread)));
                line(a,v,b,v,65f/slices,silver);
                if(spread>.12f)line(a-12,v-2,a-7,v-2,1.3f,tint(rice,(int)(spread*201)));
            }
            alpha=1;
        }
        if(boat>-123&&boat<1400){
            sampan(boat,505+sin(t*1.67f)*1.7f,1.12f,true,!l.day,.4f);
            for(int k=0;k<6;k++){
                float r=(t*.48f+k*.1667f)%1;
                float x=boat+92+r*164,y=511+r*19;
                line(x-r*24,y,x+20,y+3,1.35f,tint(l.light,(int)(167*(1-r))));
            }
        }
    }
    static boolean calm(Lake l){
        return !l.storm&&!l.ice&&l.breeze<.73f&&(!(l.rain||l.snow)||l.intensity==1);
    }
    // Folklore vignette: the wavering reflections briefly suggest three upturned
    // feet and the bowl of a submerged censer. Never draw over the stone towers.
    static void fish(Lake.Brush g,Lake l,float p,boolean rich){
        if(p<=0||p>=1)return;
        float t=18*p;
        float join=window(.18f,.83f,.23f,p);
        float breakUp=smooth(.57f,.82f,p);
        int rim=l.day?0xffe5cd:0xffcc7e;
        if(join>0){
            int bands=rich?15:9;
            for(int i=0;i<3;i++){
                float u=i==0?1089:i==1?917:1145;
                float v=i==0?457:i==1?600:606;
                float foot=i==0?1039:i==1?961:1117;
                float end=i==0?630:649;
                for(int j=0;j<bands;j++){
                    float d=j/(float)bands;
                    float gain=unit(join*2-d);
                    if(gain<=0)continue;
                    float x=u+(foot-u)*smooth(0,1,d)*join;
                    x+=sin(t*2+j*4.7f+i)*(3+breakUp*36);
                    float y=v+(end-v)*d;
                    float w=3+d*10;
                    g.stroke(x-w,y,x+w,y,1+d*2,tint(rim,(int)(gain*(94+34*sin(t+j)))));
                }
            }
            float cast=window(.31f,.765f,.135f,p);
            if(cast>0){
                int n=rich?19:11;
                for(int j=0;j<n;j++){
                    float d=j/(float)n;
                    float y=626+d*51;
                    float dx=1039+sin(t*2+j*2.3f)*(2+breakUp*64);
                    float width=(float)Math.sqrt(1-(d-1)*(d-1))*92;
                    int bronze=tint(0x221c12,(int)(cast*(l.day?74:93)));
                    g.stroke(dx-width,y,dx+width,y,52f/n,bronze);
                    int glint=tint(rim,(int)(cast*(79+42*sin(t*3+j*5))));
                    g.stroke(dx-width,y,dx-width+7,y,1.6f,glint);
                    g.stroke(dx+width-7,y,dx+width,y,1.6f,glint);
                }
                float x=1039+breakUp*51*sin(t*2);
                g.stroke(x-98,677,x+98,677,3,tint(rim,(int)(cast*114)));
                g.stroke(x-93,681,x+91,681,2,tint(l.ink,(int)(cast*175)));
            }
        }

        // A travelling wave grows towards the tail. The shadow slows down over
        // the lamp reflections, flicks its tail, then sinks into open water.
        float glide=.56f*p+.26f*smooth(0,.415f,p)+.18f*smooth(.61f,1,p);
        float x=1350-735*glide;
        float flick=window(.54f,.75f,.092f,p);
        float y=637+17*cos(p*8.3f)+4*sin(t*1.33f);
        float a=window(.046f,.975f,.17f,p);
        if(a<=0)return;
        float beat=t*3.4f+4*breakUp;
        int shade=tint(0x020f15,(int)(a*(l.day?146:189)));
        int silver=tint(l.edge,(int)(a*(l.day?96:119)));
        int parts=rich?16:9;
        float prevX=x,prevY=y;
        for(int k=1;k<=parts;k++){
            float d=k/(float)parts;
            float u=x+d*101;
            float v=y+sin(beat-d*4.4f)*(1+d*d*(10+flick*13));
            float width=3+21*(float)Math.sqrt(d*(1-d))*2*(1-d*.77f);
            g.stroke(prevX,prevY,u,v,width,shade);
            if(k%3==1)g.stroke(u-7,v-width*.36f,u+3,v-width*.36f,1,silver);
            prevX=u;prevY=v;
        }
        float sweep=sin(beat-5.1f);
        float fin=sin(beat-.76f)*4;
        g.stroke(x+24,y+4,x+47,y+14+fin,3.8f,shade);
        g.stroke(x+31,y-5,x+56,y-12+fin,3,shade);
        g.stroke(prevX,prevY,prevX+20,prevY-9+8*sweep,5,shade);
        g.stroke(prevX,prevY,prevX+20,prevY+9+8*sweep,5,shade);
        g.stroke(prevX,prevY,prevX+14,prevY+7*sweep,8,shade);
        g.stroke(x-11,y-1,x+1,y-5,1,silver);
        g.stroke(x-11,y+2,x+11,y+11,1,silver);
        if(rich)for(int i=0;i<6;i++){
            float q=(t*.49f+i/6f)%1;
            float u=prevX+17+q*85;
            float v=y+sin(beat-q*7)*(6+q*5);
            g.stroke(u-4,v,u+5+q*10,v,1,tint(rim,(int)(a*(1-q)*105)));
        }
        if(flick>0){
            float r=1+112*breakUp;
            int wake=tint(rim,(int)(128*flick));
            g.stroke(1039-r,655,1048-r,655,1.45f,wake);
            g.stroke(1039+r,655,1057+r,655,1.45f,wake);
            g.stroke(1028,655+16*breakUp,1055,655+16*breakUp,1.33f,wake);
        }
    }
    private void cruise(float p){
        float x=1280-p*1600;
        if(g instanceof Lake.BoatInk){
            float y=650+sin(t*1.5f)*1.6f;
            ((Lake.BoatInk)g).dragon(x,y,!l.day);
            for(int i=0;i<21;i++){
                float u=x+(i*97)%274+21,v=y+5+(i*23)%60;
                line(u-9,v,u+9,v+sin(t+i),1.6f,tint(i%2==0?gold:l.edge,113));
            }
        }else sampan(x+160,570,1.65f,true,!l.day,.2f);
    }
    private void festival(int id,float p){
        // A short quiet pause between gestures. Keep these small enough for Home.
        switch(id){
            case 1:case 3:case 5:case 8:case 11:
                if(l.bridge==null)return;
                float join=smooth(.08f,.33f,p);
                float salute=id==3?window(.32f,.65f,.14f,p):0;
                float x=585+33*join;
                float y=725-50*(id==11?smooth(.26f,.74f,p):join);
                alpha=window(.01f,.96f,.12f,p);
                walker(x,id==5?blue:wood,1,1-join,salute*.6f,salute);
                walker(y,id==5?rice:id==3?red:jade,-1,1-join,salute*.55f,salute);
                if(id==5){
                    spark(641,253,window(.33f,.57f,.08f,p));
                    walker(y+37,jade,-1,1-join,0,0);
                }
                if(id==11)line(y-10,BrokenBridge.deck(y)-35,y-16,BrokenBridge.deck(y)-7,1.8f,wood);
                l.bridge.parapet(g,x-12,y+(id==5?47:14));
                if(id==1&&l.morning&&l.direct>.3f){
                    float u=574+168*join;
                    spark(u,BrokenBridge.deck(u)-17,1);
                    spark(u,495,window(.39f,.74f,.15f,p));
                }
                if(id==8)for(int k=0;k<8;k++){
                    float v=482+3*k,u=sin(t*2+k)*3;
                    line(x+u+join*17,v,x+u+16+join*17,v,2,tint(ink,119));
                    line(y+u-join*24,v,y+u+12-join*24,v,2,tint(jade,113));
                }
                break;
            case 4:if(l.lotus!=null)riddle(p,true);break;
            case 12:
                if(l.lotus!=null){
                    halo(724,263,29,gold,.8f);
                    figure(724,287,.61f,1,red,0,0,.62f);
                    oval(733,272,4,1.7f,rice);
                    line(731,269,731+sin(t)*2,262,1,tint(rice,156));
                    for(int i=0;i<6;i++)line(716+sin(t+i)*4,337+i*4,729,337+i*4,1.8f,tint(gold,147));
                }
                break;
            case 9:if(l.shore!=null)moon(p,true);break;
            case 2:case 6:case 7:case 10:
                if(l.shore==null||l.storm)return;
                float u=1410-1550*p,v=397+sin(t*1.3f)*1.2f;
                if(id==2){
                    float s=1.4f-p;
                    Boats.ferry(g,l,1055-p*721,421-103*p,t,1,s);
                    halo(1055-p*721-9*s,421-112*p,16*s,gold,.9f);
                    break;
                }
                if(id==7){
                    regatta(u,v);break;
                }
                sampan(u,v,.91f,id==10,!l.day,.85f);
                if(id==6){
                    float h=sin(t*1.4f),b=v+6+23*(h-1);
                    line(u-66,v-10,u-52,v-26,4,blue);
                    oval(u-52,v-31,4,4,ink);
                    line(u-57,v-19,u-97,b,2.4f,wood);
                    oval(u-101,b,9,3,tint(jade,174));
                    if(h<.37f)for(int k=0;k<4;k++)oval(u-105+k*4,b+(1-h)*((t*14+k*3)%13),1,1.5f,l.light);
                }else{
                    line(u-49,v-9,u-49,v-75,1.8f,wood);
                    float w=sin(4*t)*3;
                    quad(u-48,v-74,u-19,v-74+w,u-19,v-57+w,u-48,v-57,red);
                    oval(u-43,v-69,2,2,gold);
                    line(u-42,v+13,u-20,v+12+w,2.2f,tint(red,164));
                }
                break;
            default:break;
        }
        alpha=1;
    }
    private void regatta(float x,float y){
        quad(x-112,y-12,x+102,y-14,x+78,y-2,x-89,y,0xff8b2820);
        line(x-99,y-9,x+91,y-11,2,gold);
        line(x-91,y-7,x-112,y-29,9,jade);
        oval(x-113,y-31,12,7,gold);
        oval(x-120,y-27,9,4,red);
        oval(x-116,y-33,2,2,ink);
        line(x-106,y-35,x-99,y-42,2,gold);
        for(int i=0;i<9;i++){
            float u=x-75+i*18,h=sin(t*4.3f+i*.11f);
            line(u,y-14,u+h*4,y-24,7,red);
            oval(u+h*4,y-31,3.6f,4.4f,ink);
            line(u-4,y-34,u+5,y-34,2,gold);
            line(u+4*h,y-24,u-14*h,y+7,2.4f,wood);
            line(u-14*h,y+7,u-14*h+11,y+7,1.55f,tint(rice,193));
        }
    }
}

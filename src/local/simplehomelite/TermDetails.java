package local.simplehomelite;

import static local.simplehomelite.Lake.tint;
import static local.simplehomelite.Lake.color;

/** Term numbers follow the solar year from Minor Cold. Always use local weather for water/ice. */
final class TermDetails extends StoryInk {
    TermDetails(Lake lake){super(lake);}
    void draw(Lake.Brush brush,float seconds,int term,boolean day,boolean detailed){
        g=brush;t=seconds;rich=detailed;
        float p=(t%16)/16,w=sin(t*(.58f+l.breeze));
        float x=l.lotus!=null?604:435,y=l.lotus!=null?502:531;
        int sprout=color(l.ink,0x9cb834,l.day?.94f:.51f);
        alpha=(day?1:.74f)*(l.fog?.67f:1);
        switch(term){
            case 1:
                if(!l.storm)duck(x+35*w,y+sin(t)*2,1);break;
            case 2:case 3:case 6:case 20:case 21:
                branch(term,w,sprout);break;
            case 4:
                if(l.afterRain||l.rain){
                    float d=t%3;
                    oval(25,393+Math.min(1,d*d)*153,2,3,l.edge);
                    if(d>=1)l.ring(g,25,546,(d-1)*.5f);
                }else for(int i=0;i<5;i++)line(62+i*3,460+i*9,97+w*6,461+i*9,1.4f,tint(sprout,145));
                break;
            case 5:
                if(l.breeze<.73f)fish(x,y,p);
                else line(12,462,4+l.wind*19,418,2,sprout);
                break;
            case 7:
                for(int i=0;i<4;i++){
                    float a=22+i*7,b=266+i*24;
                    line(a,b,a+13*w,b+81,1.2f,sprout);
                    for(int j=1;j<5;j++)line(a+w*j*2.6f,b+j*16,a+5+w*j*2.6f,b+13+j*16,1.4f,sprout);
                }
                break;
            case 8:
                for(int i=0;i<(rich?5:2);i++){
                    float k=(p+i*.19f)%1;
                    oval(653+43*cos(k*6.28f),477+sin(k*6.28f)*12,4,1.85f,l.season==0?0xffffbcb8:sprout);
                }break;
            case 9:case 10:case 11:case 12:case 13:case 14:
                summer(term,w,p,sprout);break;
            case 15:case 18:
                float intercept=l.shore!=null?912:656;
                float u=intercept-116+p*187,v=l.shore!=null?634:520;
                if(l.lotus!=null)u=601+p*56;
                alpha*=window(0,1,.13f,p);
                line(u-15,v,u+14,v-2,1.25f,tint(l.ink,133));
                quad(u-13,v-1,u+1,v-4-3*w,u+11,v-3,u+2,v+1+2*w,w>0?0xffcf8832:0xfff0b853);
                line(u-14,v,u+6,v-3,1,wood);break;
            case 16:
                if(l.lotus!=null){
                    line(765,572,752+9*w,475,2.5f,wood);
                    oval(752+9*w,472,17,7,0xff9e7234);
                    for(int i=-1;i<=1;i++)oval(752+9*w+i*8,471,2,2,ink);
                }else for(int i=0;i<5;i++)line(x+6*i,y+3*i,x+33+11*w,y+4*i,1.4f,tint(l.edge,146));
                break;
            case 17:
                if(l.morning&&l.altitude>0&&l.altitude<28){
                    if(l.lotus!=null&&l.lotus.wet)oval(240,695,4,3,l.light);
                    else line(x,y,x+24+11*w,y,1.5f,l.light);
                }break;
            case 19:
                if(l.storm||!l.day)break;
                alpha*=window(0,1,.09f,p);
                if(l.breeze>.7f||p<.49f)Boats.egret(g,x+550-1100*p,y+16-149*(1-smooth(0,.51f,p)),t);
                else{
                    duck(x-190*(p-.49f),y,.35f);
                    if(p<.61f)l.ring(g,x,y,(p-.49f)/.12f);
                }break;
            case 22:case 23:
                if(l.bridge!=null){
                    int c=l.snow||l.snowCover?0xfffafafd:tint(l.edge,141);
                    for(int i=0;i<4;i++){
                        float a=303+i*43;
                        line(a,BrokenBridge.deck(a)-18,a+40,BrokenBridge.deck(a+40)-18,1.8f,c);
                    }
                    if(term==23&&l.solar)line(549,330,587,311,2.1f,tint(l.light,177));
                }else line(x-17,y+1,x+23,y,1.1f,tint(l.edge,109));
                break;
            case 24:
                float h=l.bridge!=null?1170:l.lotus!=null?726:430;
                float height=l.bridge!=null?296:l.lotus!=null?258:293;
                if(l.lamps>.24f)halo(h,height,25,0xffac36,l.lamps);
                for(int i=0;i<6;i++){
                    float a=h+sin(t+2*i)*4,b=(l.bridge!=null?391:346)+i*5;
                    line(a-5,b,a+6,b,1.6f,tint(l.lamps>.24f?gold:l.ink,147-i*11));
                }
                break;
        }
        g=null;
    }
    private void branch(int term,float w,int green){
        float a=115,b=38;
        line(a-19,b-4,a+48,b-18,2.6f,ink);
        for(int i=0;i<5;i++){
            float x=a+i*11,y=b-2.2f*i,u=x+9+w*2,v=y+17+5*sin(i*8.4f);
            line(x,y,u,v,1.5f,ink);
            if(term==21)continue;
            if(term==2||term==6){
                if(term==2&&i%3!=0)continue;
                int c=term==2?0xffc92b4b:0xffffb6bc;
                for(int j=0;j<5;j++)oval(u+sin(j*1.26f)*3,v+cos(j*1.26f)*3,2.7f,2.7f,c);
                oval(u,v,1.45f,1.4f,gold);
            }else{
                int c=term==20?0xffcc4f23:green;
                quad(u-1,v-4,u+6,v+5,u+7,v+17,u+1,v+11,c);
                if(term==20&&(l.ice||l.snow))line(u+2,v,u+6,v+6,.9f,rice);
            }
        }
    }
    private void duck(float x,float y,float neck){
        y+=sin(t*2)*1.3f;
        oval(x,y+4,14,2,tint(l.ink,167));
        oval(x,y-2,11,5,0xffebe7d4);
        oval(x+3,y-4,7,3.5f,tint(l.ink,112));
        float u=x-9+neck*4,v=y-15+neck*7;
        line(x-7,y-5,u,v,3.8f,rice);oval(u,v,4,3,ink);
        line(u-3,v+1,u-9,v+3,1.6f,gold);
        line(x+8,y+2,x+26,y+4,1.2f,l.haze);
    }
    private void fish(float x,float y,float p){
        if(p>.37f)return;
        alpha*=window(0,.37f,.09f,p);
        float u=x-42+p*239;
        oval(u,y,16,4.2f,tint(l.ink,181));
        oval(u+11,y-2,8,2,tint(0xda894a,147));
        line(u-12,y,u-22,y+5*sin(t*8),3,l.ink);
        line(u-16,y-1,u+14,y,1.3f,l.edge);
        if(p>.22f)l.ring(g,x+21,y,(p-.22f)/.15f);
    }
    private void summer(int term,float w,float p,int young){
        float x=l.lotus!=null?444:91,y=l.lotus!=null?577:678;
        if(l.lotus==null){
            for(int i=0;i<4;i++){
                float u=x+i*7+w*2,v=y+5*sin(i*12+t*.7f);
                line(u-5,748,u,v,1.6f,young);
                quad(u,v-1,u-5,v-8,u+2,v-28-i,u+4,v-10,young);
            }
            return;
        }
        if(term==9||term==10){
            line(x,y+66,x+w*7,y,2.3f,young);
            if(term==9)quad(x-2+w*7,y,x-9+w*7,y-37,x+6+w*7,y-24,x+3+w*7,y,young);
            else oval(x+w*7,y,46,13,young);
        }else if(term==11||term==13){
            float u=969,v=412;
            if(l.lotus.bloom==0){
                line(u,550,u,v,2,l.lotus.stem);oval(u,v,8,18,0xffcc5d76);
            }
            if(term==11&&!l.storm&&!l.rain&&l.day&&l.breeze<.65f){
                float h=v-35-w*12;
                line(u-15,h-5,u+10,h+4,3,tint(rice,171));
                line(u+10,h-4,u-15,h+4,3,tint(rice,171));
                line(u-17,h,u+3,h,2.4f,red);
            }else if(term==13)line(x-26,y+17,x+11+w*9,y+13,1.65f,tint(l.lotus.glint,146));
        }else if(term==12){
            for(int i=0;i<8;i++){
                float a=315+i*18,b=629+9*sin(i*3);
                oval(a,b,8+3*sin(t+i),2,tint(l.solar?l.light:l.ink,85));
            }
        }else if(l.lotus.wet){
            float q=smooth(.05f,.36f,p),d=smooth(.35f,.5f,p);
            if(p<.5f)oval(453+59*q,624-9*q+57*d*d,4,3,0xccf2fffe);
            else if(p<.81f){l.ring(g,512,672,(p-.5f)/.31f);fish(560,676,p-.5f);}
        }
    }
}

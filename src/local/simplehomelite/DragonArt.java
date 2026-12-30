package local.simplehomelite;

/** Quanrao, West Lake. Transparent 320 x 122 side elevation, waterline y=118.
 * Reference: https://hznews.hangzhou.com.cn/wghz/content/2024-03/04/content_8696313.htm
 * Intended for offline sprite generation, not per-frame rendering. */
final class DragonArt {
    private final Lake.Brush g;
    private final boolean night;
    private final int gold, light, bronze, ink, red, jade, glass;
    private DragonArt(Lake.Brush b, boolean n) {
        g=b; night=n;
        gold=n?0xffda8725:0xffecad37;
        light=n?0xffffdf75:0xffffeb87;
        bronze=n?0xff703415:0xff965122;
        ink=n?0xff1f1522:0xff352029;
        red=n?0xff892214:0xffae3626;
        jade=n?0xff17354a:0xff1f5171;
        glass=n?0xffffb431:0xff92bbb5;
    }
    static void draw(Lake.Brush g, boolean night) {
        DragonArt a=new DragonArt(g,night);
        a.stern();
        a.cabin();
        a.hull();
        a.bow();
    }
    private void p(int c,float... v){g.fill(v,c);}
    private void line(float a,float b,float c,float d,float w,int col){g.stroke(a,b,c,d,w,col);}
    private void dot(float x,float y,float r,int col){g.oval(x,y,r,r,col);}
    private void curve(float x,float y,float a,float b,float u,float v,float w,int color){
        float ox=x,oy=y;
        for(int i=1;i<=12;i++){
            float t=i/12f,s=1-t;
            float dx=x*s*s+2*a*s*t+u*t*t,dy=y*s*s+2*b*s*t+v*t*t;
            line(ox,oy,dx,dy,w,color);ox=dx;oy=dy;
        }
    }
    private void lamp(float x,float y){
        line(x,y-5,x,y+5,.9f,ink);
        g.oval(x,y,2.9f,3.5f,0xffa62819);
        g.oval(x,y,1.9f,3,night?0xffffce5c:0xffff6932);
        line(x,y+4,x,y+6,.8f,gold);
        if(night)g.glow(x,y,10,0x98ff9e17);
    }
    private void eave(float x,float y,float h,float w,boolean upper){
        // Each half of the tiled roof curls back upwards at the outer corner.
        for(int d=-1;d<=1;d+=2){
            float tip=x+d*w, mid=x+d*w*.64f, lip=x+d*w*.22f;
            p(ink,x,y-h,lip,y-7,mid,y-3,tip-d*4,y-6,tip,y-12,
                tip-d*2,y-3,tip-d*11,y+3,mid,y+6,x,y+6);
            p(gold,x,y-h,lip,y-9,mid,y-5,tip-d*5,y-7,tip,y-12,
                tip-d*4,y-5,tip-d*11,y-1,mid,y+1,x,y+2);
            for(int k=1;k<14;k++){
                float f=k/14f;
                float y0=f<.22f?y-h+(h-9)*f/.22f:y-9+Math.min(4,(f-.22f)*10);
                if(f>.65f)y0-=(f-.65f)*9;
                float v=x+w*f*d;
                line(v,y0+.4f,v+d*(1.2f+2*f),y+1-f*f*5,.85f,bronze);
                line(v-d,y0+.5f,v+d*2*f,y+1-f*f*5,.77f,light);
            }
            curve(x,y+2,tip-d*7,y+4,tip,y-10,1.4f,light);
            curve(x,y+5,tip-d*8,y+6,tip,y-9,.9f,red);
            curve(x,y-h,mid,y-1,tip-d*4,y-8,1.35f,bronze);
            curve(x,y-h-1,mid,y-2,tip-d*4,y-9,1.25f,light);
            line(tip-d*2,y-7,tip,y-14,1.2f,gold);
            dot(tip,y-14,1.1f,light);
            if(night)g.glow(tip,y-11,6,0x80ffac33);
        }
        if(!upper)return;
        p(ink,x-17,y-3,x,y-h-3,x+17,y-3);
        p(red,x-13,y-5,x,y-h,x+13,y-5);
        for(int d=-1;d<=1;d+=2){
            line(x,y-h-3,x+17*d,y-3,2.2f,bronze);
            line(x,y-h-4,x+17*d,y-4,1.3f,light);
            curve(x,y-8,x+3*d,y-12,x+7*d,y-7,1,gold);
        }
        line(x,y-h-3,x,y-h-12,1.4f,gold);
        g.oval(x,y-h-6,3.1f,1.4f,bronze);
        dot(x,y-h-8,2.1f,light);
        dot(x,y-h-12,1,light);
    }
    private void rail(int l,int r,int y) {
        line(l,y,r,y,7,ink);
        for(int i=l+2;i<r-3;i+=10){
            line(i,y-4,i,y+3,1.4f,red);
            dot(i,y-5,.95f,gold);
            line(i+2,y-1,i+5,y+1,.8f,bronze);
            line(i+5,y+1,i+8,y-1,.8f,bronze);
        }
        line(l,y-3,r,y-3,1,gold);
        line(l,y+3,r,y+3,1.7f,red);
        line(l,y+5,r,y+5,1.1f,night?light:bronze);
    }
    private void cabin() {
        for(int level=0;level<2;level++){
            int y=level==0?49:76;
            int left=level==0?69:62, right=level==0?261:268;
            p(ink,left-3,y-4,right+3,y-4,right+3,y+23,left-3,y+23);
            for(int x=left;x+10<=right;x+=12){
                p(glass,x,y+4,x+10,y+4,x+10,y+21,x,y+21);
                p(night?0xffffdd7e:0xff54797b,x,y+4,x+9,y+4,x,y+17);
                line(x+5,y+4,x+5,y+20,1f,ink);
                line(x,y+7,x+10,y+7,1,bronze);
                line(x,y+17,x+10,y+17,1,bronze);
                if((x-left)%24==0){
                    line(x-1,y,x-1,y+21,3,red);
                    line(x-2,y+3,x-2,y+18,.7f,gold);
                    p(bronze,x-5,y+2,x+3,y+2,x-1,y+7);
                }
                if(night)g.glow(x+5,y+10,9,0x6cffb82e);
            }
            line(left-5,y,right+5,y,5,red);
            for(int i=left;i<right;i+=12)g.oval(i+3,y,3,.9f,gold);
            for(int i=left+11;i<right;i+=48)lamp(i,y+6);
            if(level==0)rail(57,273,69);
        }
        eave(165,44,15,61,false);
        eave(108,44,16,61,false);
        eave(218,44,16,61,false);
        eave(108,32,17,53,true);
        eave(218,32,15,53,true);
        for(int i=71;i<273;i+=46){
            line(i,73,i-4,84,.7f,gold);
            p(i%4==1?red:light,i,74,i+9,75,i-3,81);
        }
    }
    private void stern(){
        p(bronze,263,103,275,79,274,60,282,41,299,47,307,62,308,81,305,109,289,117);
        p(gold,267,102,279,81,276,57,283,44,297,48,304,62,307,79,304,100);
        p(light,294,49,301,54,305,62,307,79,305,88,302,65);
        for(int y=65;y<102;y+=6){
            line(277,y,304,y+2,1.1f,bronze);
            line(279,y+1,303,y+3,.85f,light);
        }
        for(int j=0;j<3;j++){
            float ox=0,oy=0;
            for(int k=0;k<=65;k++){
                double a=k*.136+1.34;
                float r=19-k*.26f;
                float u=284+(float)Math.cos(a)*r,v=53+(float)Math.sin(a)*r;
                if(k>0)line(ox,oy,u,v,j==0?12:j==1?8:1.7f,j==0?bronze:j==1?gold:light);
                ox=u;oy=v;
            }
        }
    }
    private void hull(){
        p(ink,33,92,307,93,305,109,297,117,277,118,39,118,30,113);
        p(bronze,33,94,306,94,304,107,296,115,41,116,32,112);
        p(gold,30,100,304,100,303,107,299,112,41,113,33,108);
        line(39,104,302,104,2,light);
        line(46,114,295,114,1.5f,bronze);
        line(43,100,304,100,4,ink);
        for(int x=48;x<295;x+=12){
            p(ink,x,100,x+5,96,x+8,90,x+13,90,x+10,94,x+12,100);
            p(jade,x,99,x+7,94,x+8,92,x+11,91,x+9,96,x+10,100);
            curve(x+2,99,x+6,91,x+12,91,1,0xffe0efeb);
        }
        line(45,101,305,101,1.5f,red);
        line(48,103,303,103,1,night?light:gold);
        for(int i=76;i<290;i+=32)g.oval(i,108,2.5f,1.4f,bronze);
    }
    private void bow(){
        p(bronze,26,111,34,94,39,76,35,54,51,48,58,58,55,76,62,90,78,106,72,116,34,116);
        p(gold,29,109,36,92,41,75,39,58,52,54,52,78,58,91,74,107,63,113,34,113);
        p(light,31,104,40,78,41,65,45,67,42,90,35,111);
        for(int i=0;i<7;i++){
            int y=80+5*i;
            for(int j=0;j<=1+i/2;j++){
                float x=40-i*1.2f+7*j;
                curve(x,y,x+4,y+4,x+7,y,.75f,0x996e3814);
            }
            p(ink,51+i,y-5,57+2*i,y-5,54+i,y-1);
            p(gold,52+i,y-5,56+2*i,y-5,54+i,y-3);
        }
        p(0xffd2ecef,49,117,58,108,70,105,77,96,90,94,83,99,80,105,90,104,101,99,96,106,84,111,74,109,67,117);
        p(jade,49,117,61,109,71,107,80,97,84,97,78,102,78,107,89,106,96,104,86,109,73,108,64,117);
        // Open jaw, ivory teeth and curled whiskers surround the nose.
        p(ink,12,52,20,51,29,46,49,47,55,60,47,70,16,77,15,71,33,65,33,58,17,60);
        p(red,16,74,30,68,39,60,46,62,40,68);
        curve(24,71,23,65,20,64,1,red);
        p(bronze,8,50,13,45,21,45,24,39,34,36,48,37,61,46,56,53,62,58,51,60,42,56,26,57,12,59);
        p(gold,9,49,16,45,21,46,26,40,34,36,45,38,54,48,49,55,34,53,14,56,10,54);
        p(light,11,49,15,45,21,46,26,40,35,36,29,43,26,49);
        g.oval(23,44,8,7,gold);g.oval(22,41,6,3.2f,light);
        curve(11,55,21,53,32,55,3,bronze);
        for(int x=14;x<33;x+=4)p(light,x,56,x+3,56,x+2,x==26?65:60);
        p(light,20,72,20,67,23,71,27,69,29,65,32,70);
        p(gold,13,72,30,70,45,61,54,62,51,67,38,70,31,76,18,76);
        line(16,74,28,73,5,bronze);
        line(16,73,28,72,4,gold);
        line(16,72,28,71,2,light);
        curve(28,73,34,78,29,85,2,bronze);
        p(ink,26,43,24,36,34,39,40,33,39,39,48,38,44,42,49,46,44,46,47,51,37,51);
        dot(33,45,6,bronze);dot(33,45,4.8f,light);dot(31,45,2.8f,ink);dot(30,44,1,0xffffffff);
        g.oval(17,49,7,5,gold);g.oval(17,47,6,2,light);
        g.oval(12,51,4.5f,5,gold);dot(11,51,2.7f,bronze);
        curve(28,41,24,39,27,34,1.6f,ink);
        curve(30,40,34,35,41,36,2.1f,ink);
        curve(31,38,34,33,38,34,1.3f,light);
        line(17,46,22,48,2,light);
        for(int i=0;i<5;i++){
            int x=42+i*3;
            p(bronze,x,47+i*5,x+10,42+i*5,x+6,49+i*5,x+9,53+i*5);
            line(x+1,47+i*5,x+7,45+i*5,1.4f,light);
        }
        curve(38,39,50,27,64,30,3.6f,bronze);
        curve(39,37,52,26,65,29,2.5f,light);
        line(48,32,51,24,2.2f,gold);line(55,30,61,24,2,gold);
        curve(12,54,2,85,24,65,1.8f,bronze);
        curve(12,54,3,84,24,65,.9f,light);
        curve(22,52,29,77,47,59,1.7f,light);
        curve(47,59,56,54,57,63,1.4f,gold);
        if(night){g.glow(35,48,29,0x60ffb32e);g.glow(46,94,24,0x45ff9526);}
    }
}

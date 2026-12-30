package local.simplehomelite;

import java.util.Random;

/** A tree-lined causeway with a narrow glimpse of Hubin through the haze. */
final class Shore {
    private static final int H=Lake.H;
    private static final int[] LAMP={0xfffed388,0xffffeed6,0xffffad62,0xffbae4ff,0xffffdb91,0xffeee2ff};
    private static final int[] BEACON={125,206,340,409,439,502,673,881,931,1016,1105,1173};
    private final float[] litX=new float[46],litY=new float[46];
    private final Lake l;
    private final boolean night;
    private final float lightPower;
    Shore(Lake lake){
        l=lake;night=lake.lamps>0;
        lightPower=l.lamps*(l.fog?.26f:l.storm?.48f:l.rain||l.snow?.74f:1f)*(l.quiet?.71f:1);
    }
    private int lit(int i,int a){return Lake.tint(LAMP[i%6],(int)(lightPower*a));}
    private static void rect(Lake.Brush g,float x,float top,float w,float h,int c){
        g.fill(new float[]{x,top,x+w,top,x+w,top+h,x,top+h},c);
    }
    void bank(Lake.Brush g){
        Random r=new Random(777);
        if(night){
            g.fade(H-83,H,0x00ffa65c,lit(0,39));
            g.glow(992,H,145,lit(0,33));
        }
        // Only two low, distant clusters. No row of towers above the tree line.
        for(int i=0;i<15;i++){
            int x=i<9?863+i*14:1062+(i-9)*12;
            int w=10+r.nextInt(15),z=i==4?29:i==11?26:10+r.nextInt(12);
            int wall=Lake.color(l.ink,l.haze,(night?.41f:.62f)+r.nextFloat()*.12f);
            rect(g,x,H-z,w,z,wall);
            rect(g,x+w*.76f,H-z,w*.24f,z,Lake.color(wall,l.ink,.18f));
            if(night){
                for(int j=0;j<5;j++){
                    int a=x+r.nextInt(w-2),b=H-z+2+r.nextInt(z-3);
                    g.stroke(a,b,a+1,b,.8f,lit(i+j,66+r.nextInt(61)));
                }
            }else g.stroke(x,H-z,x+w,H-z,.7f,Lake.tint(l.edge,106));
        }
        // Irregular clusters of trees frame the open water and the low pavilion.
        for(int k=0;k<2;k++)for(int x=-6;x<1290;){
            double f=.56+.21*Math.sin(x*.023+k)+.1*Math.sin(x*.045)+.13*Math.sin(x*.099);
            double flank=Math.max(0,Math.abs(x-641)-375)/255.;
            float z=(float)((6+11*f+flank*17)*(k==0?1:.65));
            if(Math.abs(x-421)<44)z*=.52f;
            float radius=2+r.nextFloat()*6,top=H-z+r.nextFloat()*5;
            int c=Lake.color(l.ink,l.haze,(k==0?.22f:.03f)+r.nextFloat()*.12f);
            g.oval(x,top+radius,radius*1.45f,radius,c);
            g.stroke(x,top+radius,x,H-3,radius*1.61f,c);
            x+=2+r.nextInt(4);
        }
        rect(g,0,H-5,1280,5,Lake.color(l.ink,l.haze,.09f));
        pavilion(g,421,H-5);
        int x=123,y=l.hills[x/2]+3;
        int dark=Lake.color(l.ink,l.haze,.18f),lit=night?lit(0,225):Lake.color(l.haze,l.ink,.72f);
        g.fill(new float[]{x-5,y,x-2,y-30,x+2,y-30,x+5,y},dark);
        for(int i=0;i<7;i++){
            float w=5-i*.48f,z=y-i*4-4;
            g.stroke(x-w,z,x+w,z,1.1f,lit);
            g.stroke(x-1,z+1,x-1,z+3,1.5f,lit);
        }
        g.stroke(x,y-29,x,y-37,1.2f,lit);
        if(!night)return;
        g.glow(x,y-15,22,lit(0,70));
        for(int i=0;i<litX.length;i++){
            int j=i%BEACON.length;
            float px=BEACON[j]+r.nextFloat()*46-23,py=H-2-r.nextFloat()*4;
            litX[i]=px;litY[i]=py;
            g.oval(px,py,1.2f,.76f,lit(i,82+r.nextInt(89)));
            if(i%3==0)g.glow(px,py,9,lit(i,77));
        }
        for(int a=0;a<1280;a+=6+r.nextInt(15)){
            g.oval(a,H-3,.84f,.61f,lit(a,90+r.nextInt(120)));
        }
    }
    private void pavilion(Lake.Brush g,int x,int y){
        int c=Lake.color(l.ink,l.haze,.03f),wall=night?lit(2,206):Lake.color(l.haze,l.ink,.36f);
        rect(g,x-13,y-13,26,13,wall);
        for(int j=-12;j<=12;j+=6)g.stroke(x+j,y-13,x+j,y,2.2f,c);
        g.stroke(x-19,y,x+19,y,4,c);
        for(int i=0;i<2;i++){
            float w=i==0?23:14,z=y-13-i*8;
            g.fill(new float[]{x-w,z-5,x-w+5,z-3,x-6,z-6,x,z-10,x+6,z-6,x+w-5,z-3,
                    x+w,z-5,x+w-6,z+1,x-w+6,z+1},c);
            g.stroke(x-w+5,z-2,x-3,z-6,.85f,wall);
            g.stroke(x+w-5,z-2,x+3,z-6,.85f,wall);
        }
        g.stroke(x,y-29,x,y-35,1.2f,c);
        if(night)g.glow(x,y-8,29,lit(0,77));
    }
    void reflections(Lake.Brush g){
        if(!night)return;
        Random r=new Random(843);
        for(int j=0;j<BEACON.length;j++){
            int reach=j==3||j==4?113:37+(j*73)%67;
            for(int k=0;k<60;k++){
                float p=r.nextFloat(),y=H+1+p*reach;
                float x=BEACON[j]+(r.nextFloat()-r.nextFloat())*(5+16*p);
                float w=(.5f+r.nextFloat())*(1+p*6);
                g.stroke(x-w,y,x+w,y,1.05f,lit(j==3?2:j,(int)(105*(1-p))));
            }
        }
        for(int i=0;i<litX.length;i++)for(int j=0;j<8;j++){
            float x=litX[i]+r.nextInt(9)-4,y=H+1+r.nextInt(20);
            g.stroke(x-1,y,x+1+r.nextFloat()*2,y,.8f,lit(i,51));
        }
    }
    void flicker(Lake.Brush g,float t,boolean rich){
        if(!night)return;
        for(int i=0;i<litX.length;i+=rich?1:2){
            float u=.5f+.5f*(float)Math.sin(t*(.65+i%7*.14)+i*22.3);
            float x=litX[i],y=litY[i];
            g.oval(x,y,.72f+.91f*u,.66f+.54f*u,lit(i,(int)(41+211*u)));
            if(u>.75f&&i%2==0)g.oval(x,y,3.4f,2.7f,lit(i,(int)(165*(u-.75f))));
        }
        for(int i=0;i<BEACON.length;i++)for(int j=0;j<(rich?4:2);j++){
            float wave=(float)Math.sin(2.2*t+i*1.45+j*3.92);
            float u=(j+1)*10+(float)Math.cos(t*.84+i+j)*8;
            float x=BEACON[i]+wave*(j+2);
            g.stroke(x-2-j,H+u,x+3+j,H+u,1.12f,lit(i,(int)(64+48*wave)));
        }
        // Short glimpses through the trees. Deep night has only one car per pass.
        if(!l.fog&&!l.storm){
            int cars=l.quiet?1:rich?3:2;
            for(int i=0;i<cars;i++){
                float x=((t*(l.quiet?11:28)+i*377)%1610)-165;
                if(i==1)x=1280-x;
                if(x<10||x>1260)continue;
                float slit=(float)Math.sin(.089*x+3*i)+.61f*(float)Math.sin(.21*x);
                if(slit<.28f)continue;
                int c=lit(i==1?2:1,(int)(196*Math.min(1,slit-.28f)));
                g.oval(x,H-7,1.62f,.91f,c);
                g.oval(x+4,H-7,1.35f,.78f,c);
                if(rich)g.stroke(x-1,H+3,x+5,H+3,1.1f,Lake.tint(c,(c>>>24)/2));
            }
        }
        if(!l.day&&l.cover<.52f)for(int i=1;i<15;i++){
            float b=.5f+.5f*(float)Math.cos(t*(.7+i*.036)+i*5);
            g.oval(i*271%1229+18,i*173%205+12,.65f+b*.5f,.65f+b*.5f,Lake.tint(0xffd6edff,(int)(172*b)));
        }
    }
}

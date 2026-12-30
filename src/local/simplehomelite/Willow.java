package local.simplehomelite;

import java.util.Random;

/** Foreground silhouette based on the old, kinked waterside willows at
 * Liulang Wenying. The crown frames the time instead of crossing it. */
final class Willow {
    // Root x/y, shoulder (horizontal), fall, end drift. The leading shoots
    // end at the three anchors used by the low-cost moving tips below.
    private static final int[][] SPRAYS={
        {5,85,11,234,-16},{11,78,15,181,-6},{24,59,1,217,-7},
        {34,48,10,119,-18},{43,35,12,152,-3},{56,34,10,112,-10},
        {31,46,13,249,-14},{25,60,6,325,-15},{50,34,9,224,11},
        {4,93,6,358,-16},{15,78,12,335,7},
        {14,76,9,240,-6},{37,43,5,202,13},{56,34,5,128,-1}
    };
    private static final int[] AX={17,55,60}, AY={316,245,162};

    private static void leaf(Lake.Brush g,float x,float y,float w,float h,int c){
        // Long, tapered, slightly hooked lanceolate leaves.
        g.fill(new float[]{x,y,x+w*.63f-1.25f,y+h*.31f,
            x+w-1.1f,y+h*.73f,x+w,y+h,x+w+1.15f,y+h*.62f,
            x+w*.62f+.95f,y+h*.29f},c);
    }
    private static int leafColor(Lake l,float lit){
        int dark=Lake.color(l.ink,0xff142f21,l.day?.74f:.19f);
        int bright=l.snow?0xffa4b9a9:l.day?l.season==2?0xffb48c41:l.season==0?0xffa3c765:0xff9ba943:0xff497073;
        return Lake.color(dark,bright,lit*(l.day?.89f:.57f));
    }
    private static void spray(Lake l,Lake.Brush g,Random r,int i){
        int[] p=SPRAYS[i];
        float x=p[0],y=p[1],fall=p[3],u=x,v=y;
        float sway=(r.nextFloat()-.5f)*8;
        int n=1+(int)(fall/7.7f);
        float lit=.08f+.49f*r.nextFloat();
        int stem=Lake.tint(leafColor(l,lit*.5f),212);
        int side=i%2==0?-1:1;
        for(int j=1;j<=n;j++){
            float t=j/(float)n;
            float f=1-t;
            float a=x+p[2]*(1-f*f*f*f*f)+p[4]*t*t+sway*(float)Math.sin(t*6.283185);
            float b=y+t*fall;
            g.stroke(u,v,a,b,1.22f-.65f*t,stem);
            if(l.season!=3&&r.nextFloat()>.10f){
                float dx=side*(2.3f+r.nextFloat()*6f);
                float dy=8+r.nextFloat()*14;
                int c=leafColor(l,Math.min(1,lit+r.nextFloat()*.33f));
                leaf(g,u,v,dx,dy,c);
                if(j%5==2)leaf(g,u,v+2,-dx*.79f,dy*.83f,leafColor(l,lit));
                side=-side;
            }
            u=a;v=b;
        }
    }
    static void still(Lake l,Lake.Brush g){
        Random r=new Random(237);
        for(int i=0;i<6;i++)spray(l,g,r,i);
        int bark=Lake.color(l.ink,0xff402f1e,l.day?.58f:.14f);
        int rim=Lake.color(bark,l.snow?0xfff5fffa:l.edge,l.snow?.64f:.18f);
        // Twisted old limb with a broken spur, widening at the fork.
        g.fill(new float[]{-4,129,7,99,18,87,25,69,37,54,42,43,58,39,
            64,36,73,37,88,22,104,21,118,24,128,20,142,3,153,-6,
            138,-6,121,12,113,14,94,8,83,12,71,23,54,23,44,27,
            39,22,34,22,35,31,17,37,4,59,-4,63},bark);
        g.fill(new float[]{-3,98,14,65,23,46,43,31,31,43,18,66,13,81},rim);
        g.fill(new float[]{5,93,23,62,24,67,15,84},l.ink);
        g.fill(new float[]{28,54,51,33,72,29,45,38},l.ink);
        g.fill(new float[]{32,33,49,26,70,26,52,29},rim);
        g.fill(new float[]{75,24,83,13,96,10,117,17,96,14},rim);
        g.fill(new float[]{28,50,28,25,19,12,15,-3,22,-3,30,15,34,32},bark);
        g.fill(new float[]{86,19,113,6,135,8,171,4,194,8,219,-2,
            234,-1,195,11,161,9,138,14,118,10},bark);
        g.fill(new float[]{131,10,162,18,185,18,217,26,187,21,160,21},bark);
        if(l.season==3||l.ice||l.snow){
            int frost=l.classic||l.snow?0xdbf0f8ff:l.ice?0xbdd7eeff:0x78566e72;
            g.stroke(3,58,17,38,3.2f,frost);
            g.stroke(17,38,45,28,3.4f,frost);
            g.stroke(46,28,72,24,3.2f,frost);
            g.stroke(82,13,97,9,2.8f,frost);
            g.stroke(134,8,186,7,2.3f,frost);
        }
        for(int k=0;k<30;k++){
            float x=72+r.nextInt(184),len=8+r.nextFloat()*17;
            float y=x<120?16:x<156?10:x<195?18:x<212?22:-4;
            if(k%3==0)y=-4;
            float u=x;
            for(int j=1;j<=4;j++){
                float a=x+(float)Math.sin(j*.5f)*4;
                float b=y+len*j/4;
                g.stroke(u,b-len/4,a,b,.85f,bark);
                if(l.season!=3)leaf(g,u,b-len/4,(j%2==0?1:-1)*(2+r.nextFloat()*5),5+r.nextFloat()*7,
                     leafColor(l,.1f+r.nextFloat()*.68f));
                u=a;
            }
        }
        for(int i=6;i<SPRAYS.length;i++)spray(l,g,r,i);
    }
    /** 27 / 54 strokes. All three tips remain attached when quality changes. */
    static void motion(Lake l,Lake.Brush g,float t,boolean rich){
        int n=rich?6:3;
        int stem=leafColor(l,.15f),edge=leafColor(l,.58f);
        for(int i=0;i<3;i++){
            float x=AX[i],y=AY[i],a=x,b=y;
            float phase=t*(.94f+.55f*l.breeze)+.72f*i;
            float bend=(float)Math.sin(phase)*(3+6*l.breeze)+5*l.wind;
            float len=i==0?87:i==1?71:48;
            if(i==2)bend*=.43f;
            for(int j=1;j<=n;j++){
                float q=j/(float)n;
                float u=x+(i==1?12:-4)*q+bend*q*q;
                float v=y+q*len;
                float s=(j%2==1?-1:1)*(4.5f+.9f*(j%3));
                float shift=bend*q*.35f;
                g.stroke(a,b,u,v,.88f,stem);
                if(l.season==3){a=u;b=v;continue;}
                g.stroke(a,b,a+s+shift,b+14,1.7f,stem);
                g.stroke((a+u)*.5f,(b+v)*.5f,(a+u)*.5f-s+shift,(b+v)*.5f+10,1.34f,edge);
                a=u;b=v;
            }
        }
    }
}

package local.simplehomelite;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.*;
import javax.imageio.stream.ImageOutputStream;

/** Draw the wallpaper at double resolution, then antialias for 720p TVs. */
public final class Landscape {
    static final int W=1280,H=720,S=2;
    static final Random random=new Random(67526);
    static final BufferedImage paper=new BufferedImage(W*S,H*S,BufferedImage.TYPE_INT_RGB);
    static final Graphics2D g=paper.createGraphics();
    static double rand(){return random.nextDouble();}
    static int clamp(double x){return Math.min(255,Math.max(0,(int)(x+.5)));}
    static int rgb(double r,double b,double c){return (clamp(r)<<16)|(clamp(b)<<8)|clamp(c);}
    static int mix(int a,int b,double u){
        u=Math.max(0,Math.min(1,u)); double v=1-u;
        return rgb((a>>16&255)*v+(b>>16&255)*u,(a>>8&255)*v+(b>>8&255)*u,(a&255)*v+(b&255)*u);
    }
    static double bell(double x){return Math.exp(-x*x);}
    static double noise(double x,int seed){
        double q=0;
        for(int i=0;i<8;i++){
            q+=Math.sin(x+seed*4.433)*Math.pow(.53,i);
            x=x*2.207+seed*2.1;
        }
        return q;
    }
    static void sky(){
        for(int j=0;j<450*S;j++)for(int i=0;i<W*S;i++){
            double x=i/(double)S,y=j/(double)S;
            double d=Math.hypot(x-895,y-150);
            double f=y+noise(x*.009,1)*5;
            int c=f<185?mix(0x141f3c,0x686b9b,f/185):mix(0x686b9b,0xf3bcc2,(f-185)/130);
            c=mix(c,0xffb47e,.95*bell((x-873)/358)*bell((y-260)/65));
            c=mix(c,0x051932,.42*bell(x/457));
            c=mix(c,0xffd8af,.42*bell(d/153)+.16*bell(d/54));
            paper.setRGB(i,j,c);
        }
        for(int i=0;i<118;i++){
            double x=rand()*W,y=rand()*192,r=.22+rand()*.63;
            if(Math.hypot(x-895,y-150)<73)continue;
            g.setColor(new Color(230,244,255,56+(int)(134*rand())));
            g.fill(new Ellipse2D.Double(x-r,y-r,2*r,2*r));
            if(i%21==0){
                g.setStroke(new BasicStroke(.37f)); g.draw(new Line2D.Double(x-2,y,x+2,y));
                g.draw(new Line2D.Double(x,y-2.6,x,y+2.6));
            }
        }
        g.setPaint(new GradientPaint(895,113,new Color(0xfff4db),895,187,new Color(0xffdfb4)));
        g.fill(new Ellipse2D.Double(858,113,74,74));
        for(int i=0;i<230;i++){
            double x=480+rand()*840,y=175+rand()*86,w=40+rand()*260,h=.45+4*rand();
            g.setColor(new Color(255,223,192,(int)(rand()*14)));
            g.fill(new Ellipse2D.Double(x-w/2,y,w,h));
        }
    }
    static void bird(double x,double y,double s,double angle){
        AffineTransform old=g.getTransform();g.translate(x,y);g.rotate(angle);g.scale(s,s);
        Path2D p=new Path2D.Double();p.moveTo(-10,-4);p.quadTo(-4,-4,0,0);
        p.quadTo(4,-4,10,-3.2);p.quadTo(4,-2.8,0,2);p.quadTo(-4,-2.7,-10,-4);
        g.setColor(new Color(29,58,83,202));g.fill(p);g.setTransform(old);
    }
    static void fir(double x,double y,double h,int color){
        g.setColor(new Color(color));
        double lean=h*(rand()-.5)*.09,tip=x+lean;
        Path2D p=new Path2D.Double();p.moveTo(tip,y-h);p.lineTo(x+.009*h,y);p.lineTo(x-.009*h,y);p.closePath();g.fill(p);
        for(int dir=-1;dir<=1;dir+=2){
            for(double t=.03;t<.94;t+=.012+rand()*.044){
                double base=tip-lean*t,a=y-h+t*h;
                double w=h*(.018+.16*t)*(.42+rand()*.58)*dir;
                p.reset();p.moveTo(base-dir*.004*h,a-h*.065);
                for(int j=1;j<=8;j++){
                    double f=j/8.;
                    p.lineTo(base+w*f,a+h*(.115*f-.056*f*f-.036*rand()));
                }
                p.lineTo(base,a+h*.045);p.closePath();g.fill(p);
            }
        }
    }
    static void ridge(int seed,int top,int mist,double depth,int... xy){
        int k=0;
        for(int i=0;i<W*S;i++){
            double x=i/(double)S;
            while(x>xy[k+2])k+=2;
            double f=(x-xy[k])/(xy[k+2]-xy[k]);
            f=.69*f+.31*f*f*(3-2*f);
            double y=xy[k+1]+(xy[k+3]-xy[k+1])*f+noise(x*.083,seed)*4+noise(x*.35,seed+5)*1.55;
            double drift=noise(x*.018,seed+11)*3+.87*(noise(x*.083,seed)*4+noise(x*.35,seed+5)*1.55);
            for(int j=(int)(y*S);j<440*S;j++){
                double v=j/(double)S;
                int c=mix(top,mist,(v-y+drift)/depth);
                if(seed<=3)c=mix(c,0xffd8b1,.40*bell((x-869)/243)*bell((v-273)/75));
                paper.setRGB(i,j,c);
            }
            if(seed>=5&&rand()<.31)fir(x,y+2,3+rand()*rand()*17,top);
        }
    }
    static void lake(){
        for(int j=0;j<280*S;j++) for(int i=0;i<W*S;i++){
            double x=i/(double)S,y=j/(double)S;
            int c=mix(0x435476,0x081b33,Math.pow(y/252,.55));
            int v=(int)(y*.73+noise(y*1.3+Math.sin(x*.035)*.5,8)*4);
            int ref=paper.getRGB(i,Math.min(439,428-v)*S);
            c=mix(c,ref,.31*bell(y/91));
            c=mix(c,0xffdaa4,.32*bell((x-895)/(44+y*.32))*bell(y/71));
            paper.setRGB(i,j+440*S,c);
        }
        for(int i=0;i<3200;i++){
            double y=rand()*240,x=i<2600?rand()*W:895+random.nextGaussian()*(19+y*.35);
            double a=bell((x-895)/(32+y*.48))*bell(y/78);
            g.setColor(new Color(255,232,184,(int)((4+rand()*18+rand()*a*164)*bell(y/175))));
            g.fill(new Ellipse2D.Double(x,y+440,2+rand()*(10+y*.22),.3+rand()*1.13));
        }
    }
    static void shore(boolean right){
        AffineTransform old=g.getTransform();
        if(right){g.translate(W,0);g.scale(-1,1);}
        for(int layer=0;layer<3;layer++){
            int c=new int[]{0x14334c,0x0c253e,0x071c31}[layer];
            double end=(right?365:483)-layer*90;
            g.setColor(new Color(c));
            for(int i=0;i<end;i++){
                double q=i/end;
                double y=335+layer*87+(right?17:0)+(1-Math.pow(1-q,1.46))*137+noise(i*.037,layer+1)*7;
                double bottom=480+layer*96+4*noise(i*.024,2);
                y=y+(bottom-y)*Math.pow(q,13);
                g.fill(new Rectangle2D.Double(i,y,1.5,Math.max(0,bottom-y)));
                if(rand()<.34)fir(i,y+4,(1-q)*(.45+rand())*(28+34*layer),c);
            }
        }
        fir(right?50:34,612,right?301:248,0x05192f);
        fir(right?96:85,612,right?233:199,0x05192f);
        fir(129,646,175,0x05192f);
        for(int i=0;i<290;i++){
            double y=555+168*(i/290.)+noise(i*.065,2)*6;
            g.fill(new Rectangle2D.Double(i,y,1.3,260));
            if(rand()<.21)fir(i,y+10,rand()*75,0x05192f);
        }
        g.setTransform(old);
    }
    public static void main(String[] args)throws Exception{
        g.scale(S,S); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        sky();
        bird(669,152,.56,-.24);bird(701,159,.83,.12);bird(724,145,.47,-.14);bird(689,143,.35,.32);
        ridge(1,0x829eb0,0xb2bfc5,60,0,223,175,191,277,228,373,197,545,249,613,233,691,253,744,227,770,241,806,232,876,263,996,203,1034,217,1116,175,1280,243);
        ridge(2,0x5d829c,0xaac0cd,80,0,231,150,267,270,238,428,276,479,242,521,226,544,241,563,236,602,259,653,266,711,293,805,270,851,278,984,248,1080,221,1160,256,1280,202);
        ridge(3,0x426889,0x96afc2,89,0,195,72,214,124,196,178,233,239,251,319,286,380,278,524,315,685,339,823,301,915,287,1035,238,1090,251,1197,206,1280,229);
        ridge(4,0x315476,0x7a9db3,116,0,231,88,268,170,256,267,299,344,310,489,335,551,319,682,363,817,337,937,303,1012,311,1116,289,1220,249,1280,235);
        ridge(5,0x234565,0x648aa5,121,0,276,113,312,173,298,276,339,398,352,508,391,703,420,842,386,929,392,1066,328,1160,308,1280,274);
        lake();shore(false);shore(true);
        g.setPaint(new GradientPaint(0,460,new Color(4,16,35,0),0,720,new Color(4,16,35,119)));
        g.fillRect(0,460,W,260);g.dispose();
        BufferedImage out=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);
        for(int j=0;j<H;j++)for(int i=0;i<W;i++){
            int r=0,b=0,a=0;
            for(int u=0;u<4;u++){
                int p=paper.getRGB(i*2+u%2,j*2+u/2);
                r+=p>>16&255;b+=p>>8&255;a+=p&255;
            }
            double grain=random.nextGaussian()*1.95;
            out.setRGB(i,j,rgb(r*.25+grain,b*.25+grain,a*.25+grain));
        }
        File file=new File("res/drawable-nodpi/landscape.jpg");file.getParentFile().mkdirs();
        ImageWriter writer=ImageIO.getImageWritersByFormatName("jpeg").next();
        ImageWriteParam p=writer.getDefaultWriteParam();p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);p.setCompressionQuality(.91f);
        try(ImageOutputStream s=ImageIO.createImageOutputStream(file)){
            writer.setOutput(s);writer.write(null,new IIOImage(out,null,null),p);
        } finally{writer.dispose();}
    }
}

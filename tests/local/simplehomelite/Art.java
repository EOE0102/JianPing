package local.simplehomelite;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Build-time art. All shapes use logical pixels, supersampled for crisp edges on TV. */
public final class Art {
    private static final File DIR = new File("res/drawable-nodpi");
    private static final int SCALE = 4;
    private static BufferedImage image;
    private static Graphics2D g;
    private static void start(int w,int h) {
        image = new BufferedImage(w*SCALE,h*SCALE,BufferedImage.TYPE_INT_ARGB_PRE);
        g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.scale(SCALE,SCALE);
    }
    private static void finish(String name) throws Exception {
        g.dispose();
        int w=image.getWidth()/SCALE, h=image.getHeight()/SCALE;
        BufferedImage dest=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        Graphics2D painter=dest.createGraphics();
        painter.drawImage(image.getScaledInstance(w,h,Image.SCALE_AREA_AVERAGING),0,0,null);
        painter.dispose();
        ImageIO.write(dest,"png",new File(DIR,name+".png"));
    }
    private static GradientPaint gradient(int x,int y,int a,int u,int v,int b) {
        return new GradientPaint(x,y,new Color(a),u,v,new Color(b));
    }
    private static void disk(double x,double y,double r) {
        g.fill(new Ellipse2D.Double(x-r,y-r,2*r,2*r));
    }
    private static void poly(double... p) {
        Path2D q=new Path2D.Double();
        q.moveTo(p[0],p[1]);
        for(int i=2;i<p.length;i+=2)q.lineTo(p[i],p[i+1]);
        q.closePath();g.fill(q);
    }
    private static Font labelFont() {
        for(String name:new String[]{"Microsoft YaHei","Noto Sans CJK SC","PingFang SC",
                "Source Han Sans SC","SimHei","DengXian","SansSerif"}) {
            Font f=new Font(name,Font.BOLD,54);
            if(f.canDisplayUpTo("简屏")==-1)return f;
        }
        throw new IllegalStateException("Install a Chinese font to render the banner.");
    }
    private static void landscape(boolean banner) throws Exception {
        int w=banner?320:192,h=banner?180:192;
        start(w,h);
        if(!banner)g.setClip(new RoundRectangle2D.Double(1,1,190,190,86,86));
        g.setPaint(gradient(0,0,0x1e235a,0,161,0xee8382));g.fillRect(0,0,w,h);
        double x=banner?82:112,y=banner?73:75,r=banner?32:38;
        g.setPaint(new RadialGradientPaint((float)x,(float)y,87,new float[]{0,1},
            new Color[]{new Color(255,224,176,111),new Color(255,224,176,0)}));
        disk(x,y,87);
        g.setPaint(gradient(0,38,0xfff9e3,0,105,0xffd59e));disk(x,y,r);
        g.setColor(new Color(0xd1edf7));disk(29,67,1.5);disk(58,36,1.7);disk(135,28,1.15);
        poly(38,43,39.6,48.4,45,50,39.6,51.6,38,57,36.4,51.6,31,50,36.4,48.4);
        g.setPaint(gradient(0,75,0xf8c4ae,0,156,0x996881));
        poly(-1,117,38,77,75,110,102,88,117,101,157,68,199,99,220,82,321,113,321,195,-1,195);
        g.setPaint(gradient(0,90,0x9380bc,0,185,0x473774));
        poly(-1,82,31,103,58,94,113,134,166,106,201,121,235,107,260,119,321,90,321,195,-1,195);
        g.setPaint(gradient(0,120,0x164771,0,170,0x112e53));
        poly(-1,122,33,135,85,150,138,122,183,104,225,136,265,124,321,149,321,195,-1,195);
        g.setColor(new Color(0x071f40));poly(-1,129,49,142,96,166,155,148,189,139,223,153,258,169,321,153,321,195,-1,195);
        if(banner) {
            g.setPaint(new GradientPaint(111,0,new Color(7,30,62,0),215,0,new Color(7,30,62,208)));
            g.fillRect(111,0,209,180);
            g.setFont(labelFont());g.setColor(Color.WHITE);
            g.drawString("简屏",170,94);
            g.setFont(labelFont().deriveFont(23f)); g.drawString("轻 量 版",177,132);
        }
        finish(banner?"banner":"icon");
    }
    public static void main(String[] args) throws Exception {
        DIR.mkdirs();
        // The three app icons come from the TV backup. Preserve them unchanged.
        landscape(false);landscape(true);
    }
}
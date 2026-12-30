package local.simplehomelite;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import java.util.Calendar;
import java.util.TimeZone;

/** Headless artwork check. This file and the simulated forecasts never enter the APK. */
final class LakeArt implements Lake.BoatInk {
    private final Graphics2D g;
    LakeArt(Graphics2D g){this.g=g;}
    private static final BufferedImage[] sprites=new BufferedImage[2];
    private static BufferedImage boat(boolean night){
        int slot=night?1:0;
        if(sprites[slot]==null){
            BufferedImage sprite=new BufferedImage(320,122,BufferedImage.TYPE_INT_ARGB);
            Graphics2D paint=sprite.createGraphics();
            paint.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            DragonArt.draw(new LakeArt(paint),night);
            paint.dispose();
            sprites[slot]=sprite;
        }
        return sprites[slot];
    }
    public void dragon(float x,float water,boolean night){
        g.drawImage(boat(night),AffineTransform.getTranslateInstance(x,water-118),null);
    }
    // Preview.Ink draws source colours directly. Composite the clock and cards in
    // separate passes, exactly once each, to mirror CanvasPanel's independent fades.
    void ui(Preview p,int cards,int clock){
        Screen s=p.screen;
        Composite saved=g.getComposite();
        if(clock>0){
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,clock/255f));
            fade(0,281,0x9e001935,0x00001935);
            glow(180,153,290,0x60001a34);
            s.alpha=0;s.clockAlpha=clock;s.draw();
        }
        if(cards>0){
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,cards/255f));
            fade(488,720,0x00041931,0x66041931);
            s.alpha=cards;s.clockAlpha=0;s.draw();
        }
        s.alpha=cards;s.clockAlpha=clock;
        g.setComposite(saved);
    }
    public void fade(float from,float to,int top,int bottom){
        g.setPaint(new GradientPaint(0,from,new Color(top,true),0,to,new Color(bottom,true)));
        g.fill(new Rectangle2D.Float(0,from,1280,to-from));
    }
    public void glow(float x,float y,float r,int c){
        g.setPaint(new RadialGradientPaint(x,y,r,new float[]{0,1},new Color[]{new Color(c,true),new Color(c&0xffffff,true)}));
        g.fill(new Ellipse2D.Float(x-r,y-r,2*r,2*r));
    }
    public void stroke(float x,float y,float u,float v,float w,int c){
        g.setColor(new Color(c,true));g.setStroke(new BasicStroke(w,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Float(x,y,u,v));
    }
    public void oval(float x,float y,float w,float h,int c){
        g.setColor(new Color(c,true));g.fill(new Ellipse2D.Float(x-w,y-h,2*w,2*h));
    }
    public void fill(float[] p,int c){
        GeneralPath path=new GeneralPath();path.moveTo(p[0],p[1]);
        for(int i=2;i<p.length;i+=2)path.lineTo(p[i],p[i+1]);
        path.closePath();g.setColor(new Color(c,true));g.fill(path);
    }
    static long at(int m,int d,int h){
        Calendar t=Calendar.getInstance(TimeZone.getTimeZone("GMT+08:00"));
        t.clear();t.set(2026,m-1,d,h,0);return t.getTimeInMillis();
    }
    static void shot(String file,long ms,int code,int cloud,int temp,boolean classic,boolean gallery,int pos)throws Exception{
        Preview p=new Preview();
        p.g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        p.g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        p.g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        LakeArt art=new LakeArt(p.g);
        Weather w=new Weather(code,cloud,4,9,65,temp,temp-3,temp+7);
        Lake lake=new Lake(ms,w,classic);
        lake.still(art);
        if(ms==0){
            BufferedImage neutral=new BufferedImage(960,540,BufferedImage.TYPE_INT_RGB);
            Graphics2D g=neutral.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(p.image,0,0,960,540,null);g.dispose();
            ImageIO.write(neutral,"jpg",new File("res/drawable-nodpi/santan.jpg"));
        }
        long galleryMs=file.startsWith("boat")?222000L:gallery?42000L:-1L;
        lake.motion(art,25456,gallery?2:1,galleryMs);
        Screen s=p.screen;
        if(ms>0){
            java.text.SimpleDateFormat f=new java.text.SimpleDateFormat("HH:mm",java.util.Locale.CHINA);
            f.setTimeZone(TimeZone.getTimeZone("GMT+08:00"));
            s.time=f.format(ms);f.applyPattern("M 月 d 日");
            s.date=f.format(ms);s.phase.update(ms);
            if(file.equals("range")||file.equals("options"))s.options.value[3]=1;
            if(file.equals("both"))s.options.value[3]=2;
            s.weather=w.line(s.options.value[3]);
        }
        if(gallery){
            p.nav.go(Nav.GALLERY,classic?0:1);
            art.ui(p,0,LakeOptions.DIM_ALPHA);
        }else{
            for(int i=0;i<3;i++)p.tiles[i]=ImageIO.read(new File("res/drawable-nodpi/app"+i+".png"));
            p.shelf.restore(null);p.nav.sizes(3,0);
            if(pos==6){
                s.feedStatus="Open-Meteo 20:30";s.monitor="Open-Meteo · CC BY 4.0   /   WMO 世界天气信息服务   /   NOAA · ZSHC     ·     最近绘制 待采样     ·     Java 堆 12 MB";
                p.nav.go(Nav.DISPLAY,3);
                s.draw();
            }else{
                p.nav.go(Nav.HOME,pos);
                art.ui(p,255,255);
            }
        }
        p.g.dispose();ImageIO.write(p.image,"png",new File("lake_"+file+".png"));
    }
    public static void main(String[] args)throws Exception{
        ImageIO.write(boat(false),"png",new File("res/drawable-nodpi/dragon_day.png"));
        ImageIO.write(boat(true),"png",new File("res/drawable-nodpi/dragon_night.png"));
        shot("boat",at(9,25,21),0,0,23,true,true,0);
        shot("boat_day",at(6,18,14),1,25,28,false,true,0);
        shot("fallback",0,-1,-1,0,false,false,0);
        shot("moon",at(9,25,21),0,0,23,true,true,0);
        shot("home",at(9,25,21),0,0,23,false,false,0);
        shot("range",at(12,30,20),2,38,6,false,false,0);
        shot("both",at(4,21,10),1,16,16,false,false,1);
        shot("morning",at(4,12,6),1,25,15,false,false,1);
        shot("day",at(6,18,14),1,25,28,false,true,0);
        shot("rain",at(6,7,13),63,96,19,false,false,2);
        shot("snow",at(12,30,14),75,95,0,false,true,0);
        shot("dusk",at(9,22,18),2,38,26,false,true,0);
        shot("menu",at(7,12,21),1,15,27,false,false,8);
        shot("options",at(8,10,21),2,70,25,false,false,6);
    }
}

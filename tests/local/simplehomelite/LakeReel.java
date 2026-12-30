package local.simplehomelite;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.Locale;
import javax.imageio.ImageIO;

/** Optional host-only preview of the same Lake.motion, Rest opacity and Screen geometry.
 * Run from the staging directory with the ffmpeg path and a new output path. */
public final class LakeReel {
    private final Preview p=new Preview();
    private final BufferedImage base=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);
    private final LakeArt artist=new LakeArt(p.g);
    private final LakeOptions.Rest timer=new LakeOptions.Rest();
    private final DataOutputStream pipe;
    private final int[] pixels=((java.awt.image.DataBufferInt)p.image.getRaster().getDataBuffer()).getData();
    private final byte[] rgb=new byte[1280*3];
    private Lake scene;
    private static final int FPS=30;
    private void send()throws Exception{
        for(int y=0;y<720;y++){
            for(int i=0;i<1280;i++){
                int color=pixels[1280*y+i];
                rgb[i*3]=(byte)(color>>16);rgb[i*3+1]=(byte)(color>>8);rgb[i*3+2]=(byte)color;
            }
            pipe.write(rgb);
        }
    }
    private LakeReel(OutputStream dest)throws Exception{
        pipe=new DataOutputStream(new BufferedOutputStream(dest,131072));
        smooth(p.g);
        for(int i=0;i<3;i++)p.tiles[i]=ImageIO.read(new File("icons/app"+i+".png"));
        p.shelf.restore(null);p.nav.sizes(3,0);p.nav.go(Nav.HOME,1);
        timer.begin(0);
    }
    static void smooth(Graphics2D g){
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    }
    private void sky(int m,int d,int h,int code,int cloud,int temp,boolean classic){
        Weather w=new Weather(code,cloud,4,9,65,temp,temp-3,temp+7);
        scene=new Lake(LakeArt.at(m,d,h),w,classic);
        Graphics2D g=base.createGraphics();smooth(g);scene.still(new LakeArt(g));g.dispose();
        p.screen.time=String.format(Locale.US,"%02d:00",h);
        p.screen.date=m+" 月 "+d+" 日";p.screen.weather=w.line(2);
        p.screen.phase.update(LakeArt.at(m,d,h));
    }
    private void compose(long age,long ticks,long galleryMs){
        Screen s=p.screen;
        p.g.setComposite(AlphaComposite.SrcOver);p.g.drawImage(base,0,0,null);
        boolean gallery=p.nav.page==Nav.GALLERY;
        boolean art=gallery||timer.hidden(age,s.options);
        scene.motion(artist,ticks,s.options.motion(art),art?galleryMs:-1);
        if(gallery)artist.ui(p,0,LakeOptions.DIM_ALPHA);
        else artist.ui(p,timer.opacity(age,s.options,false),timer.opacity(age,s.options,true));
    }
    private void play()throws Exception{
        sky(6,7,13,63,94,19,false);
        BufferedImage outgoing=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);
        long dissolve=-1000;
        // Only the wait is skipped. All animation, including both boats,
        // runs in real time, with 12 seconds devoted to the moonlit pass.
        for(int j=0;j<24*FPS;j++){
            long ms=j*1000L/FPS;
            if(j==6*FPS||j==12*FPS){
                Graphics2D grab=outgoing.createGraphics();
                grab.drawImage(p.image,0,0,null);grab.dispose();
                dissolve=ms;
                boolean classic=j==12*FPS;
                p.nav.go(Nav.GALLERY,classic?0:1);
                if(classic)sky(9,25,21,0,0,23,true);
                else sky(6,18,14,1,24,28,false);
            }
            long age=p.screen.options.duration()-2500L+ms;
            long galleryMs=ms<6000?ms-2500:ms<12000?42000+ms-6000:222000+ms-12000;
            compose(age,ms+24000,galleryMs);
            if(ms-dissolve<640){
                float t=(ms-dissolve)/640f;
                p.g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,1-t*t*(3-2*t)));
                p.g.drawImage(outgoing,0,0,null);
                p.g.setComposite(AlphaComposite.SrcOver);
            }
            send();
        }
        pipe.close();p.g.dispose();
    }
    public static void main(String[] args)throws Exception{
        LakeReel reel;
        if(new File(args[1]).exists())throw new IOException("Preview already exists.");
        Process ff=new ProcessBuilder(args[0],"-hide_banner","-loglevel","error","-n",
                "-f","rawvideo","-pixel_format","rgb24","-video_size","1280x720","-framerate",Integer.toString(FPS),
                "-i","pipe:0","-an","-c:v","libx264","-crf","17","-pix_fmt","yuv420p",
                "-movflags","+faststart",args[1]).redirectError(ProcessBuilder.Redirect.INHERIT).start();
        try{reel=new LakeReel(ff.getOutputStream());reel.play();}
        finally{ff.getOutputStream().close();}
        if(ff.waitFor()!=0)throw new IOException("Video preview failed");
    }
}

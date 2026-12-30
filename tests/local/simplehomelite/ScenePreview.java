package local.simplehomelite;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Generate the three classic views plus live rain and seasonal fixtures. */
public final class ScenePreview {
    public static void main(String[] args) throws Exception {
        File dir=new File(args.length>0?args[0]:"build/scenes");
        dir.mkdirs();
        for(int i=0;i<3;i++)for(int j=0;j<5;j++){
            int code=j==2?51:0;
            long wall=LakeArt.at(7,12,j==3?21:j==4?6:10);
            Lake l=new Lake(wall,new Weather(code,-1,2,4,90,24,19,27),j==0,
                    i,30.25,120.15,j==4?3:j==2?0:1,j==1?66000:-1);
            BufferedImage image=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);
            Graphics2D g=image.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            LakeArt art=new LakeArt(g);
            l.still(art);
            l.motion(art,i==1?25400:6450,2,12000);
            g.dispose();
            ImageIO.write(image,"png",new File(dir,"scene-"+i+"-"+j+".png"));
        }
    }
}

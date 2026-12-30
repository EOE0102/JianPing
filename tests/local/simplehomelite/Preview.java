package local.simplehomelite;
import java.io.File;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import javax.imageio.ImageIO;

public final class Preview implements Screen.Ink {
    final Shelf shelf=new Shelf();
    final Nav nav=new Nav();
    final Screen screen=new Screen(this,shelf,nav);
    final BufferedImage image=new BufferedImage(1280,720,BufferedImage.TYPE_INT_RGB);
    final BufferedImage[] tiles=new BufferedImage[3];
    BufferedImage scene;
    final Graphics2D g=image.createGraphics();
    public void moon(int x,int y,MoonMark mark){
        LakeArt ink=new LakeArt(g);
        g.translate(x,y);
        ink.oval(0,0,13.5f,13.5f,MoonMark.RIM);
        ink.oval(0,0,12.3f,12.3f,MoonMark.SHADE);
        ink.fill(mark.lit,MoonMark.LIGHT);
        g.translate(-x,-y);
    }
    public void box(int x,int y,int w,int h,int r,int color){
        g.setColor(new Color(color,true));g.fillRoundRect(x,y,w,h,2*r,2*r);
    }
    public void line(int x,int y,int x2,int y2,int z,int color){
        g.setColor(new Color(color,true));g.setStroke(new BasicStroke(z,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.drawLine(x,y,x2,y2);
    }
    Font font(int z,boolean bold){return new Font("Microsoft YaHei",bold?Font.BOLD:Font.PLAIN,z);}
    public float width(String s,int z,boolean bold){return g.getFontMetrics(font(z,bold)).stringWidth(s);}
    public void text(String s,int x,int y,int z,int color,boolean bold){
        g.setFont(font(z,bold));g.setColor(new Color(color,true));g.drawString(s,x,y);
    }
    public void icon(String p,int x,int y,int size){
        int i=Shelf.featured(p);if(i>=0)g.drawImage(tiles[i].getScaledInstance(size,size,Image.SCALE_AREA_AVERAGING),x,y,null);
    }
    void save(int page,int pos,String name)throws Exception {
        nav.go(page,pos);g.drawImage(scene,0,0,null);screen.draw();ImageIO.write(image,"png",new File(name+".png"));
    }
    void render() throws Exception {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        File base=new File("res/drawable-nodpi");
        scene=ImageIO.read(new File(base,"landscape.jpg"));
        for(int i=0;i<3;i++)tiles[i]=ImageIO.read(new File(base,"app"+i+".png"));
        shelf.restore(null);shelf.keys.addAll(shelf.pins);shelf.labels.addAll(Arrays.asList(Shelf.LABELS));
        nav.sizes(shelf.pins.size(),shelf.keys.size());
        screen.time="20:34";screen.date="12 月 29 日    星期二";screen.state=HomeState.sample();screen.loading=false;
        screen.keyOn=true;screen.bootOn=true;screen.listening=true;
        screen.lastKey="12-29 20:34:10";screen.lastBoot="12-29 20:14:05";
        screen.bootSeconds=6;
        screen.keyDetail="发出 14 毫秒 · 到达 4710 毫秒 · 绘制 120 毫秒";
        screen.bootDetail="开机 6 秒后请求 · 已绘制 · 随后离开";
        screen.options.read(0,1);
        save(Nav.HOME,0,"preview");save(Nav.HOME,3,"menu");save(Nav.PREFS,0,"settings");
        screen.instantOn=true;screen.instantPanel=true;
        screen.instantDetail="即时主页绘制 82 毫秒 · 获焦 44 毫秒";
        screen.keyDetail="完整主页绘制 · 5215 毫秒";
        save(Nav.HOME,1,"instant");
        save(Nav.HOME,3,"instant_menu");
        screen.instantPanel=false;
        save(Nav.BRIDGE,0,"bridge");
        save(Nav.BRIDGE,5,"bridge_instant");
        screen.instantDetail="未获得悬浮窗权限，已用普通模式";
        screen.keyDetail="发出 2 毫秒 · 到达 5045 毫秒 · 绘制 65 毫秒";
        save(Nav.BRIDGE,4,"bridge_denied");
        screen.instantOn=false;screen.instantDetail="";
        screen.bootSeconds=0;
        screen.bootDetail="屏幕未亮，等候亮屏";
        save(Nav.BRIDGE,2,"bridge_immediate");
        screen.lastBoot="尚未收到";screen.bootDetail="本次启动未收到通知";
        save(Nav.BRIDGE,1,"bridge_no_boot");
        save(Nav.EDIT,1,"edit");save(Nav.CONFIRM,0,"confirm");save(Nav.ALL,1,"list");
        screen.names=new String[]{"夏普桌面","当贝桌面","简屏","央视频","云视听","Kodi"};
        nav.sizes(3,screen.names.length);screen.checking=true;save(Nav.ALL,0,"review");
        g.dispose();
    }
    static void check(boolean x){if(!x)throw new AssertionError();}
    static void test(){
        Shelf a=new Shelf();a.restore(null);
        check(a.serialize().equals("com.newtv.cboxtv,com.xiaodianshi.tv.yst,org.xbmc.kodi"));
        a.set(0,Shelf.KEYS[2]);check(a.pins.get(2).equals(Shelf.KEYS[0]));a.set(2,null);check(a.pins.size()==2);
        a.set(5,"other");a.set(3,"four");a.set(4,"five");a.set(5,"six");a.set(6,"seven");check(a.pins.size()==6);
        String x=a.serialize();a.restore(x);check(a.serialize().equals(x));a.restore("");check(a.pins.size()==0);
        a.restore("a,a,b,c,d,e,f,g");check(a.serialize().equals("a,b,c,d,e,f"));
        System.out.println("Shortcut order, swap, unpin, empty and 6-pin profile tests passed.");
    }
    public static void main(String[] args)throws Exception {
        test();Landscape.main(args);Art.main(args);new Preview().render();
    }
}

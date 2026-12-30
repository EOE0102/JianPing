package local.simplehomelite;

import android.content.*;
import android.graphics.*;
import android.os.SystemClock;
import android.view.KeyEvent;
import java.lang.ref.SoftReference;
import java.text.SimpleDateFormat;
import java.util.*;

/** A foreground-only clock, scheduler and still-frame cache. The short Home window
 * can reuse a cached frame, but never starts its own animation or network request. */
final class LakeSurface implements Runnable {
    private static final class Frame {
        final Lake lake;
        final Bitmap bitmap;
        Frame(Lake l,Bitmap b){lake=l;bitmap=b;}
    }
    private static SoftReference<Frame> parked;
    private final FramePace pace=new FramePace();
    private boolean frameTick;
    private long gallerySince;
    private final CanvasPanel panel;
    private final Screen screen;
    private final Nav nav;
    private final LakeOptions opt;
    private final LakeOptions.Rest idle=new LakeOptions.Rest();
    private final LakeBrush brush=new LakeBrush();
    private final Context app;
    private final SharedPreferences prefs;
    private boolean running,started,awake=true,scheduled,failed,working;
    private boolean guideOff;
    private long refreshAt,guideUntil,stamp=-2,blendAt;
    private int page=-1;
    private Frame frame,blend;
    private Weather last=Weather.EMPTY;
    // Used only by the UI thread. Reuse these on each short-lived Home surface.
    private static final SimpleDateFormat hour=new SimpleDateFormat("HH:mm",Locale.US);
    private static final SimpleDateFormat date=new SimpleDateFormat("M 月 d 日",Locale.CHINA);
    static {
        TimeZone hz=TimeZone.getTimeZone("GMT+08:00");hour.setTimeZone(hz);date.setTimeZone(hz);
    }
    private static long now(){return SystemClock.elapsedRealtime();}
    LakeSurface(CanvasPanel host){
        panel=host;screen=host.screen;nav=host.nav;opt=screen.options;
        app=host.getContext().getApplicationContext();prefs=BridgeService.prefs(app);
        read();
    }
    private void read(){
        for(int i=0;i<opt.value.length;i++)opt.read(i,prefs.getInt(LakeOptions.KEYS[i],opt.value[i]));
    }
    void adjust(int delta){
        int k=nav.pos;
        opt.cycle(k,delta);
        prefs.edit().putInt(LakeOptions.KEYS[k],opt.value[k]).apply();
        if(k==0){panel.background();stamp=-2;failed=false;}
        if(k==3)screen.weather=WeatherFeed.peek(System.currentTimeMillis()).line(opt.value[3]);
        panel.invalidate();
    }
    private boolean manual(){return nav.page==Nav.GALLERY;}
    private boolean classic(){return manual()&&nav.pos==0;}
    private boolean lake(){return opt.lake()||manual();}
    private void clock(long time){
        long m=Weather.trusted(time)?time/60000:-1;
        if(stamp==m)return;
        stamp=m;
        screen.phase.update(time);
        if(m<0){screen.time=screen.date="";return;}
        Date d=new Date(time);
        screen.time=hour.format(d);screen.date=date.format(d);
    }
    void prepare(){
        read();long t=System.currentTimeMillis();
        clock(t);
        if(parked!=null&&frame==null)frame=parked.get();
        if(frame!=null){
            long age=t/60000-frame.lake.minute;
            if(!Weather.trusted(t)||age<0||age>2||frame.lake.classic||
                frame.lake.weather!=WeatherFeed.peek(t))frame=null;
            else{
                last=frame.lake.weather;
                if(Weather.localDay(t)!=Weather.localDay(frame.lake.minute*60000))frame=null;
            }
        }
        screen.weather=!opt.lake()||frame==null?"":frame.lake.weather.line(opt.value[3]);
    }
    void release(){stop();frame=blend=null;}
    void start(boolean b){
        started=b;if(b){awake=((android.os.PowerManager)app.getSystemService(Context.POWER_SERVICE)).isScreenOn();}
        visibility();
    }
    void power(boolean b){awake=b;visibility();}
    void visibility(){
        boolean allowed=started&&awake&&!screen.instantPanel&&panel.hasWindowFocus()&&panel.isShown()
            &&panel.getWindowVisibility()==android.view.View.VISIBLE;
        if(!allowed){stop();return;}
        if(running)return;
        running=true;page=-1;refreshAt=0;failed=false;change();
    }
    private void stop(){
        running=false;idle.stop();cancel();blend=null;
        screen.alpha=screen.clockAlpha=255;screen.guide=false;
    }
    private void cancel(){
        if(scheduled){panel.removeCallbacks(this);scheduled=false;}
        frameTick=false;pace.reset();
    }
    private void nextFrame(){
        if(!running||scheduled)return;
        scheduled=true;frameTick=true;panel.postOnAnimation(this);
    }
    private void schedule(long delay){
        if(!running||scheduled)return;
        scheduled=true;panel.postDelayed(this,Math.max(16,delay));
    }
    void change(){
        cancel();page=nav.page;
        gallerySince=now();guideUntil=gallerySince+3900;guideOff=false;
        if(running&&page==Nav.HOME)idle.begin(now());else idle.stop();
        screen.alpha=screen.clockAlpha=255;screen.guide=manual();
        if(frame!=null&&frame.lake.classic!=classic()){
            frame=blend=null;
            if(!classic()&&lake())prepare();
        }
        screen.weather=WeatherFeed.peek(System.currentTimeMillis()).line(opt.value[3]);
        refreshAt=0;
        if(running){
            // First paint must not wait for TLS, weather parsing or mountain generation.
            schedule(page==Nav.HOME?120:20);
        }
        panel.invalidate();
    }
    void guide(){
        guideOff=screen.guide;guideUntil=now()+3900;
        screen.guide=!guideOff;cancel();schedule(32);panel.invalidate();
    }
    boolean input(KeyEvent e){
        int k=e.getKeyCode();
        switch(k){
            case KeyEvent.KEYCODE_DPAD_UP:case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_DPAD_LEFT:case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_DPAD_CENTER:case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:case KeyEvent.KEYCODE_MENU:
            case KeyEvent.KEYCODE_BACK:case KeyEvent.KEYCODE_ESCAPE:break;
            default:return false;
        }
        if(nav.page!=Nav.HOME||!running)return false;
        boolean down=e.getAction()==KeyEvent.ACTION_DOWN;
        boolean eat=idle.navigation(now(),opt,k,down,down&&e.getRepeatCount()==0);
        if(down){screen.alpha=screen.clockAlpha=255;panel.invalidate();cancel();schedule(200);}
        return eat;
    }
    boolean touch(){
        if(!running||nav.page!=Nav.HOME)return false;
        boolean wake=idle.hidden(now(),opt);
        idle.begin(now());screen.alpha=screen.clockAlpha=255;panel.invalidate();cancel();schedule(200);
        return wake;
    }
    private void request(final long wall,final Weather w,final boolean example){
        if(working||failed)return;
        final Frame f=frame;
        if(f!=null&&f.lake.classic==example&&(example||(f.lake.minute==wall/60000&&f.lake.weather==w)))return;
        working=true;
        new Thread("Santan-still"){
            @Override public void run(){
                Frame result=null;
                try{
                    android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);
                    Lake scene=new Lake(wall,w,example);
                    Bitmap image=Bitmap.createBitmap(1280,720,Bitmap.Config.ARGB_8888);
                    LakeBrush bg=new LakeBrush();bg.c=new Canvas(image);scene.still(bg);
                    image.setHasAlpha(false);result=new Frame(scene,image);
                    LakeBrush.prepareBoat(app,!scene.day);
                }catch(OutOfMemoryError ignored){}catch(RuntimeException ignored){}
                final Frame done=result;
                new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable(){
                    public void run(){
                        working=false;
                        if(!running||!lake()||(nav.page!=Nav.HOME&&!manual()))return;
                        long current=System.currentTimeMillis();
                        if(example!=classic()||(!example&&(!Weather.trusted(current)||
                                wall/60000!=current/60000||w!=WeatherFeed.peek(current)))){
                            refreshAt=0;cancel();schedule(32);return;
                        }
                        if(done==null){
                            failed=true;frame=blend=null;parked=null;screen.weather="";
                            panel.invalidate();return;
                        }
                        if(!example)parked=new SoftReference<Frame>(done);
                        blend=frame;blendAt=now();frame=done;
                        screen.weather=WeatherFeed.peek(current).line(opt.value[3]);
                        cancel();schedule(30);panel.invalidate();
                    }
                });
            }
        }.start();
    }
    @Override public void run(){
        scheduled=false;
        if(!running)return;
        if(nav.page!=page){change();return;}
        boolean home=page==Nav.HOME, gallery=manual();
        if(!home&&!gallery&&page!=Nav.DISPLAY)return;
        long time=now();
        if(frameTick){
            frameTick=false;
            if(opt.motion(false)>0&&!pace.due(time,opt.value[4])){nextFrame();return;}
        }
        long wall=System.currentTimeMillis();
        boolean valid=Weather.trusted(wall);
        boolean refresh=time>=refreshAt||stamp!=(valid?wall/60000:-1);
        if(refresh){
            clock(wall);
            if(lake()||page==Nav.DISPLAY)last=WeatherFeed.get(app,wall);
            screen.weather=(lake()||page==Nav.DISPLAY)?last.line(opt.value[3]):"";
            refreshAt=time+8500;
            if(page==Nav.DISPLAY){
                screen.feedStatus=WeatherFeed.status(app,wall);
                Runtime r=Runtime.getRuntime();
                screen.monitor="Open-Meteo · CC BY 4.0   /   WMO 世界天气信息服务   /   NOAA · ZSHC     ·     最近绘制 "+
                    (pace.fps()>0?pace.fps()+" 帧/秒":"待采样")+"     ·     Java 堆 "+
                    ((r.totalMemory()-r.freeMemory())/1048576)+" MB"+(failed?"     ·     使用静态图":"");
            }
            if(!classic()&&frame!=null&&(!valid||frame.lake.weather!=last&&last==Weather.EMPTY)){
                frame=blend=null;screen.weather="";
            }
            panel.invalidate();
        }
        long delay=Math.min(refreshAt-time,60050-wall%60000);
        if(!home&&!gallery){schedule(delay);return;}
        if(lake()&&(valid||classic())&&(refresh||frame==null))request(wall,last,classic());
        if(gallery){
            long age=time-gallerySince;
            int opacity=LakeOptions.Rest.fade(age,opt.clock());
            if(screen.clockAlpha!=opacity){screen.clockAlpha=opacity;panel.invalidate();}
            long begin=Math.max(0,opt.clock());
            if(opt.clock()!=-1000&&age<begin+LakeOptions.Rest.FADE)
                delay=Math.min(delay,Math.max(32,begin-age));
            boolean g=!guideOff&&time<guideUntil;
            if(screen.guide!=g){screen.guide=g;panel.invalidate();}
            if(g)delay=Math.min(delay,guideUntil-time);
        }else if(opt.duration()>0){
            int a=idle.opacity(time,opt,false),b=idle.opacity(time,opt,true);
            if(a!=screen.alpha||b!=screen.clockAlpha){screen.alpha=a;screen.clockAlpha=b;panel.invalidate();}
            long left=opt.duration()-idle.age(time);
            if(left>0)delay=Math.min(delay,left);
            else if(a>0)delay=42;
            else if(b>0&&opt.clock()>=0)delay=Math.min(delay,Math.max(42,left+opt.clock()));
        }
        if(blend!=null){
            if(time-blendAt>460)blend=null;
            else delay=42;
            panel.invalidate();
        }
        if(lake()&&frame!=null&&opt.motion(false)>0){
            if(home&&idle.age(time)<2000)delay=Math.min(delay,2000-idle.age(time));
            else{panel.invalidate();nextFrame();return;}
        }
        schedule(delay);
    }
    void paint(Canvas canvas){
        if(!screen.instantPanel&&page!=nav.page&&running)change();
        boolean home=nav.page==Nav.HOME;
        if(!lake())return;
        brush.c=canvas;
        long time=now();
        if(frame!=null&&frame.lake.classic==classic()){
            if(blend!=null&&time-blendAt<460){
                brush.blit(blend.bitmap,255);brush.blit(frame.bitmap,(int)((time-blendAt)*255/460));
            }else brush.blit(frame.bitmap,255);
            if(running&&(manual()||home&&idle.age(time)>=2000)){
                int mode=opt.motion(manual()||idle.hidden(time,opt));
                if(mode>0){
                    long age=manual()?time-gallerySince:idle.hidden(time,opt)?idle.age(time)-opt.duration():-1;
                    frame.lake.motion(brush,time,mode,age);
                    pace.painted(time);
                }
            }
        }
        if(home||manual())brush.shade(screen.clockAlpha,home?screen.alpha:0);
        brush.c=null;
    }
    boolean hasStill(){return lake()&&frame!=null&&frame.lake.classic==classic();}
}

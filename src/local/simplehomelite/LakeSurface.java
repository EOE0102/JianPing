package local.simplehomelite;

import android.content.*;
import android.graphics.*;
import android.os.SystemClock;
import android.view.KeyEvent;
import java.lang.ref.SoftReference;
import static local.simplehomelite.Choices.*;
import java.util.*;

/** A foreground-only clock, scheduler and still-frame cache. The short Home window
 * can reuse a cached frame, but never starts its own animation or network request. */
final class LakeSurface implements Runnable {
    private static final class Frame {
        final Lake lake;
        final Bitmap bitmap;
        final Place origin;
        final SeasonFrame art;
        Frame(Lake l,Bitmap b,Place p,SeasonFrame a){lake=l;bitmap=b;origin=p;art=a;}
    }
    private static SoftReference<Frame> parked;
    private static Place parkedSelection;
    private void remember(Frame f){
        if(f.art.story!=0||manual()||screen.drawer()||idle.hidden(now(),opt)||nav.page!=Nav.HOME)return;
        if(parked==null||parked.get()!=f)parked=new SoftReference<Frame>(f);
    }
    private final Stage show;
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
    private final Choices choices;
    private final Cycle desktop=new Cycle(System.nanoTime()),auto=new Cycle(System.nanoTime()+123);
    private final Calendar calendar=Calendar.getInstance();
    private int manualScene,revision;
    private long hintsUntil,lastRain=-1,nextCheck;
    private Place place;
    private int lastSource=-1;
    private static final long WAIT_WEATHER=11000;
    private boolean dimPreview(){
        return screen.drawer()&&(choices.draft==OPACITY||choices.draft==DIM);
    }
    private static long now(){return SystemClock.elapsedRealtime();}
    LakeSurface(CanvasPanel host){
        panel=host;screen=host.screen;nav=host.nav;opt=screen.options;
        app=host.getContext().getApplicationContext();prefs=BridgeService.prefs(app);
        show=new Stage(app);choices=screen.choices;read();
    }
    private void read(){
        if(choices.dirty())return;
        for(int i=0;i<Choices.KEYS.length;i++)choices.load(i,prefs.getInt(Choices.KEYS[i],choices.get(i)));
        choices.independentSaved=prefs.getBoolean("saved_idle_playlist",false);choices.commit();
        choices.setGroup(choices.group);nav.displayCount=choices.count;
        Place current=WeatherFeed.selected(app);
        if(parkedSelection!=current){parked=null;parkedSelection=current;}
        if(place!=current){
            lastRain=-1;revision++;frame=blend=null;
            if(choices.get(MODE)==0)desktop.reset();
            if(choices.get(AUTO)==0)auto.reset();
        }
        place=current;screen.offline=place==null;
        screen.city=place==null?"未设置":place.name;
    }
    private void changed(int k){
        if(k==BACK)panel.background();
        if(k>=MODE&&k<=AFAV||k==SOURCE||k==SEASON){
            if(!choices.dirty()){desktop.reset();auto.reset();}
            failed=false;
        }
        nav.displayCount=choices.count;nav.clamp();stamp=-2;revision++;refreshAt=0;
        screen.clockAlpha=dimPreview()?(opt.clock()==LakeOptions.CLOCK_DIM?choices.dimAlpha():opt.clock()==0?0:255):255;
        cancel();schedule(20);panel.invalidate();
    }
    void adjust(int delta){
        int k=choices.row(nav.pos);
        if(k>=CITY)return;
        choices.tryValue(k,delta);screen.lastSaved="";changed(k);
    }
    void revert(){
        int k=choices.draft;
        if(k<0)return;
        choices.undo();screen.lastSaved="已撤销本次调整";changed(k);
    }
    void save(){
        int k=choices.draft;if(k<0)return;
        choices.commit();
        SharedPreferences.Editor e=prefs.edit().putInt(Choices.KEYS[k],choices.get(k));
        if(k>=MODE&&k<=FAV||k==SOURCE||k==SEASON||k==BACK)parked=null;
        if(k==LINK&&!choices.linked()){
            for(int i=AUTO;i<=AFAV;i++)e.putInt(Choices.KEYS[i],choices.get(i));
            e.putBoolean("saved_idle_playlist",true);
        }
        e.apply();screen.lastSaved="已保存  ·  "+choices.text(k,screen.city);changed(k);
    }
    private boolean manual(){return nav.page==Nav.GALLERY;}
    private boolean classic(){
        return !Weather.trusted(System.currentTimeMillis())||
            (manual()?nav.pos==0:choices.get(SOURCE)==2);
    }
    private boolean lake(){return opt.lake()||manual();}
    void beginGallery(){
        if(frame==null)prepare();
        manualScene=choices.get(MODE)==3?choices.get(FIXED):screen.sceneId;
    }
    void browse(int dx){
        show.away();manualScene=(manualScene+dx+3)%3;revision++;refreshAt=0;gallerySince=now();showGuide();
    }
    void showGuide(){
        guideUntil=now()+4100;guideOff=false;screen.guide=true;cancel();schedule(20);panel.invalidate();
    }
    private void clock(long time){
        long m=Weather.trusted(time)?time/60000:-1;
        if(stamp==m)return;
        stamp=m;
        ClockArt clock=screen.clock;clock.showWeekday=choices.get(WEEK)==0;
        clock.update(time,choices.get(STYLE),choices.get(ZONE),choices.get(HOURS),choices.get(DATE),
            choices.get(LUNAR)==1,choices.get(MOON)==0);
        screen.clockReady=true;
    }
    private void weatherLine(long wall){
        screen.weather=WeatherFeed.line(app,wall,choices.get(TEMP),ClockArt.zone(choices.get(ZONE)));
        if(screen.offline&&screen.hints&&nav.page==Nav.HOME&&!screen.instantPanel&&Weather.trusted(wall))
            screen.weather="在「时间与天气」中设置城市";
        screen.feedStatus=WeatherFeed.status(app,wall);
    }
    void prepare(){
        read();long t=System.currentTimeMillis();stamp=-2;clock(t);
        if(parked!=null&&frame==null)frame=parked.get();
        if(frame!=null){
            Lake l=frame.lake;
            if(l.classic!=classic()||choices.get(MODE)==3&&l.sceneId!=choices.get(FIXED)||
                    !l.classic&&(frame.origin!=(choices.get(SOURCE)==1||place==null?Place.HANGZHOU:place)||
                    t/60000-l.minute>2||l.minute>t/60000))frame=null;
            else screen.sceneId=l.sceneId;
        }
        screen.classicScene=classic();
        screen.hints=choices.get(HINT)!=4;
        weatherLine(t);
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
        show.resume();running=true;page=-1;refreshAt=0;failed=false;change();
    }
    private void stop(){
        show.away();running=false;revision++;desktop.pause(now());auto.pause(now());idle.stop();cancel();blend=null;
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
    private void hints(long t){
        int ms=Choices.HINT_MS[choices.get(HINT)];
        hintsUntil=ms<0?Long.MAX_VALUE:t+ms;screen.hints=ms!=0;
    }
    void change(){
        if(pace.fps()>0)screen.monitor="最近绘制约 "+pace.fps()+" 帧/秒";
        if(page!=nav.page)show.away();
        cancel();revision++;page=nav.page;
        if(page!=Nav.HOME){desktop.pause(now());auto.pause(now());}
        gallerySince=now();guideUntil=gallerySince+3900;guideOff=false;hints(gallerySince);
        if(running&&page==Nav.HOME)idle.begin(now());else idle.stop();
        screen.alpha=screen.clockAlpha=255;screen.guide=manual();
        screen.classicScene=classic();refreshAt=0;nextCheck=0;
        if(running)schedule(page==Nav.HOME?100:18);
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
        if(running&&e.getAction()==KeyEvent.ACTION_DOWN&&e.getRepeatCount()==0){
            if(manual()){show.away();refreshAt=0;}
            else if(nav.page==Nav.HOME)show.input(!idle.hidden(now(),opt));
        }
        if(nav.page!=Nav.HOME||!running)return false;
        boolean down=e.getAction()==KeyEvent.ACTION_DOWN;
        boolean eat=idle.navigation(now(),opt,k,down,down&&e.getRepeatCount()==0);
        if(down){hints(now());refreshAt=0;screen.alpha=screen.clockAlpha=255;panel.invalidate();cancel();schedule(200);}
        return eat;
    }
    boolean touch(){
        if(!running||nav.page!=Nav.HOME)return false;
        boolean wake=idle.hidden(now(),opt);show.input(!wake);
        hints(now());idle.begin(now());screen.alpha=screen.clockAlpha=255;panel.invalidate();cancel();schedule(200);
        return wake;
    }
    private void request(final long wall,final Weather w,final boolean example,
                         final int id,final Place origin,final int season,final long rainAge){
        if(working||failed)return;
        final Frame f=frame;
        if(f!=null&&show.live.sameStill(f.art)&&f.lake.sceneId==id&&f.lake.classic==example&&
           (example||f.lake.season==season&&f.lake.minute==wall/60000&&f.lake.weather==w&&f.origin==origin)){
            screen.sceneId=id;remember(f);return;
        }
        final int generation=revision;
        final SeasonFrame art=show.live.copy();
        working=true;
        new Thread("Lake-still"){
            @Override public void run(){
                Frame result=null;
                try{
                    android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);
                    Lake scene=new Lake(wall,w,example,id,origin.lat,origin.lon,season,rainAge,art);
                    Bitmap image=Bitmap.createBitmap(1280,720,Bitmap.Config.ARGB_8888);
                    LakeBrush bg=new LakeBrush();bg.c=new Canvas(image);scene.still(bg);
                    image.setHasAlpha(false);result=new Frame(scene,image,origin,art);
                    if(id==0)LakeBrush.prepareBoat(app,!scene.day);
                }catch(OutOfMemoryError ignored){}catch(RuntimeException ignored){}
                final Frame done=result;
                new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable(){
                    public void run(){
                        working=false;
                        if(!running||!lake()||(nav.page!=Nav.HOME&&!manual()&&!screen.drawer()))return;
                        long current=System.currentTimeMillis();
                        if(!art.sameStill(show.live)||generation!=revision||example!=classic()||(!example&&(!Weather.trusted(current)||
                                wall/60000!=current/60000||w!=last))){
                            refreshAt=0;cancel();schedule(32);return;
                        }
                        if(done==null){
                            failed=true;frame=blend=null;parked=null;screen.weather="";
                            panel.invalidate();return;
                        }
                        remember(done);
                        blend=frame;blendAt=now();frame=done;screen.sceneId=id;
                        weatherLine(current);
                        cancel();schedule(30);panel.invalidate();
                    }
                });
            }
        }.start();
    }
    private int season(long wall){
        int choice=choices.get(SEASON);
        if(choice>=2)return choice-2;
        Place model=choice==1&&place!=null?place:Place.HANGZHOU;
        calendar.setTimeZone(model.tz);calendar.setTimeInMillis(wall);
        return ((calendar.get(Calendar.MONTH)+10)/3+(model.lat<0?2:0))%4;
    }
    private void updateScene(long wall,long time,boolean idleNow){
        boolean example=classic();screen.classicScene=example;
        int source=choices.get(SOURCE);
        Place origin=source==1||place==null?Place.HANGZHOU:place;
        screen.sceneArea=origin.name;
        if(source!=lastSource){lastSource=source;lastRain=-1;}
        Weather w=Weather.EMPTY;
        if(place!=null&&Weather.trusted(wall)){
            // A pending background location must not trigger an extra request.
            Weather primary=WeatherFeed.get(app,wall);
            if(!example)w=source==1&&choices.draft==SOURCE?Weather.EMPTY:
                source==1?WeatherFeed.scene(app,wall,true):primary;
        }
        last=w;
        int code=w.code;
        if(code>=51&&code<=67||code>=80&&code<=82||code>=95)lastRain=time;
        weatherLine(wall);
        int season=season(wall);calendar.setTimeZone(origin.tz);calendar.setTimeInMillis(wall);
        int hour=Weather.trusted(wall)?calendar.get(Calendar.HOUR_OF_DAY):0;
        int id;
        if(manual())id=manualScene;
        else if(screen.drawer()){
            int draft=choices.draft,base=draft>=AUTO&&draft<=AFAV?AUTO:MODE;
            int kind=choices.get(base);
            if(kind==3)id=choices.get(base+1);
            else if(kind==4)id=Integer.numberOfTrailingZeros(choices.get(base+3)+1);
            else id=desktop.active();
        }else{
            boolean own=idleNow&&!choices.linked();
            (own?desktop:auto).pause(time);
            Cycle current=own?auto:desktop;
            id=show.playing()?current.active():current.update(choices,own?AUTO:MODE,time,code,season,hour);
        }
        if(lake()){
            int surface=screen.drawer()||opt.motion(false)==0||failed?-1:manual()?2:idleNow?1:0;
            id=show.select(wall,time,surface,id,choices,place,season);
            if(show.playing())(idleNow&&!choices.linked()?auto:desktop).pause(time);
            screen.termSeal=show.stamp();
            request(wall,w,example,id,origin,show.live.season,lastRain<0?-1:time-lastRain);
        }
    }
    private int fadeClock(long age){
        int delay=opt.clock();
        if(delay!=LakeOptions.CLOCK_DIM)return LakeOptions.Rest.fade(age,delay);
        int target=choices.dimAlpha();
        return target+(255-target)*LakeOptions.Rest.fade(age,0)/255;
    }
    private boolean wasHidden;
    @Override public void run(){
        scheduled=false;
        if(!running)return;
        if(nav.page!=page){change();return;}
        boolean home=page==Nav.HOME,gallery=manual();
        if(!home&&!gallery&&!screen.drawer())return;
        long time=now();
        if(frameTick){
            frameTick=false;
            if(opt.motion(false)>0&&!pace.due(time,opt.value[4])){nextFrame();return;}
        }
        long wall=System.currentTimeMillis();
        boolean hidden=home&&idle.hidden(time,opt);
        if(show.tick(time))refreshAt=0;
        if(wasHidden!=hidden){
            if(!hidden&&show.playing())show.input(false);
            wasHidden=hidden;refreshAt=0;revision++;blend=null;
        }
        if(home&&screen.hints&&time>=hintsUntil){screen.hints=false;panel.invalidate();}
        if(home&&time>=hintsUntil&&!screen.hints&&screen.offline&&!screen.weather.isEmpty()){
            screen.weather="";panel.invalidate();
        }
        if(time>=refreshAt||stamp!=(Weather.trusted(wall)?wall/60000:-1)||time>=nextCheck){
            clock(wall);
            if(time>=refreshAt||time>=nextCheck)updateScene(wall,time,hidden);
            refreshAt=time+(place!=null&&WeatherFeed.peek(wall)==Weather.EMPTY?3000:WAIT_WEATHER);
            nextCheck=time+2500;panel.invalidate();
        }
        long delay=Math.min(Math.min(refreshAt-time,nextCheck-time),60050-wall%60000);
        if(home&&screen.hints)delay=Math.min(delay,hintsUntil-time);
        if(!home&&!gallery){if(blend!=null){if(time-blendAt>=460)blend=null;else delay=42;panel.invalidate();}schedule(delay);return;}
        if(gallery){
            long age=time-gallerySince;
            int opacity=fadeClock(age);
            if(screen.clockAlpha!=opacity){screen.clockAlpha=opacity;panel.invalidate();}
            long begin=Math.max(0,opt.clock());
            if(opt.clock()!=-1000&&age<begin+LakeOptions.Rest.FADE)
                delay=Math.min(delay,Math.max(32,begin-age));
            boolean g=!guideOff&&time<guideUntil;
            if(screen.guide!=g){screen.guide=g;panel.invalidate();}
            if(g)delay=Math.min(delay,guideUntil-time);
        }else if(opt.duration()>0){
            int a=idle.opacity(time,opt,false),b=hidden?fadeClock(idle.age(time)-opt.duration()):255;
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
            if(home&&!show.playing()&&idle.age(time)<2000)delay=Math.min(delay,2000-idle.age(time));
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
        if(frame!=null){
            if(blend!=null&&time-blendAt<460){
                brush.blit(blend.bitmap,255);brush.blit(frame.bitmap,(int)((time-blendAt)*255/460));
            }else brush.blit(frame.bitmap,255);
            if(running&&(manual()||home&&(show.playing()||idle.age(time)>=2000))){
                int mode=opt.motion(manual()||idle.hidden(time,opt));
                if(mode>0){
                    long age=manual()?time-gallerySince:idle.hidden(time,opt)?idle.age(time)-opt.duration():-1;
                    if(frame.art.story==show.live.story){
                        show.shown(frame.art,time);
                        if(frame.art.story!=show.live.story)refreshAt=0;
                        else{
                            frame.art.progress=show.live.progress;
                            frame.art.inherit(show.live);frame.art.ambient=0;
                            frame.lake.motion(brush,time,mode,age,frame.art);
                            if(frame.art.ambient>0&&Stage.recent!=frame.art.ambient)Stage.recent=frame.art.ambient;
                        }
                    }
                    pace.painted(time);
                }
            }
        }
        if(home||manual()||screen.drawer())brush.shade(screen.clockAlpha,home?screen.alpha:0);
        brush.c=null;
    }
    boolean hasStill(){return lake()&&frame!=null;}
}

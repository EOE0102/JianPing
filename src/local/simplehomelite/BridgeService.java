package local.simplehomelite;

import android.app.Service;
import android.content.*;
import android.os.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Android 4.4 sends CLOSE_SYSTEM_DIALOGS to dynamically registered receivers.
 * No task inspection, global key capture, accessibility or polling.
 * The receiver and delayed launches run on the app main thread.
 */
public final class BridgeService extends Service {
    private static final String KEY="accept_home",BOOT="open_at_boot",DELAY="boot_seconds",
            SEEN_KEY="last_home",SEEN_BOOT="last_boot",INTRO="bridge_configured",
            FROM_BOOT="local.simplehomelite.OPEN_AFTER_BOOT";
    static final String VIA="local.simplehomelite.FROM_COMPAT";
    private static BridgeService current;
    private static boolean bootObserved;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final ReturnRule rule=new ReturnRule();
    private boolean registered,watchingLight;
    private static final String TICKET="local.simplehomelite.REQUEST";
    private static final String KEY_STAGE="key_stage", BOOT_STAGE="boot_stage", BOOT_AT="boot_at";
    private static Timing inFlight;
    private static long bootSignal;
    private long keySignal;
    private static final String INSTANT="instant_enabled",DETAIL="instant_detail",EXPLAINED="instant_intro";
    private InstantWindow surface;

    // Private KitKat build with the immediate Home behaviour requested by owner.
    private static boolean instant(SharedPreferences p){return p.getBoolean(INSTANT,true);}
    static boolean announce(Context c){
        SharedPreferences p=prefs(c);
        if(p.getBoolean(EXPLAINED,false)||!key(p)||!instant(p))return false;
        p.edit().putBoolean(EXPLAINED,true).apply();
        return InstantWindow.permitted(c);
    }
    void noteInstant(String value){data.edit().putString(DETAIL,value).apply();}
    void chosen(String name){stage(data,ReturnRule.KEY,"已请求打开 "+name);}
    boolean canShow(){return registered&&key(data)&&instant(data)&&awake();}
    void detach(InstantWindow window){if(surface==window)surface=null;}
    private void hide(){if(surface!=null)surface.close();}
    static void pageArrived(Timing timing){
        if(current!=null&&(timing==null||!timing.instant))current.hide();
        cancelPending();
    }
    private boolean display(long signal){
        hide();
        if(!instant(data)){noteInstant("");return false;}
        if(!InstantWindow.unlocked(this)){noteInstant("锁屏状态，未显示窗口");return false;}
        if(!InstantWindow.permitted(this)){noteInstant("未获得悬浮窗权限，已用普通模式");return false;}
        try{
            Shelf pins=new Shelf();
            pins.restore(data.getString("pinned",null));
            InstantState model=new InstantState(pins.pins.size(),signal);
            surface=new InstantWindow(this,pins,model);
            stage(data,ReturnRule.KEY,"即时主页");
            noteInstant("正在显示即时主页");
            surface.show();
            return true;
        }catch(RuntimeException denied){
            hide();noteInstant("悬浮窗不可用，已用普通模式");
        }catch(OutOfMemoryError low){
            hide();noteInstant("内存不足，已用普通模式");
        }
        return false;
    }
    boolean regular(long signal,InstantState model){
        return launch(ReturnRule.KEY,signal,model);
    }
    private boolean launch(int source,long signal,InstantState model){
        try{
            Intent home=new Intent(this,Home.class)
                    .setAction(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_HOME)
                    .putExtra(VIA,true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_NO_ANIMATION);
            Timing t=new Timing(source,signal,now());
            if(model!=null){t.instant=true;t.page=model.page();t.position=model.position();t.transfer=model;}
            inFlight=t;
            home.putExtra(TICKET,t.requested);
            startActivity(home);
            report(this,t);
            return true;
        }catch(RuntimeException denied){
            inFlight=null;stage(data,source,"请求失败 · "+denied.getClass().getSimpleName());
            return false;
        }
    }

    private static long now(){return SystemClock.elapsedRealtime();}
    private static void stage(SharedPreferences p,int source,String mark){
        p.edit().putString(source==ReturnRule.KEY?KEY_STAGE:BOOT_STAGE,mark).apply();
    }
    static Timing delivered(Intent i){
        Timing t=inFlight;
        if(t==null||i==null||!i.getBooleanExtra(VIA,false)||
                i.getLongExtra(TICKET,-1)!=t.requested||!t.arrive(now()))return null;
        inFlight=null;return t;
    }
    static void report(Context c,Timing t){
        if(t!=null)stage(prefs(c),t.source,t.summary());
    }
    static void resumed(Timing t){
        BridgeService s=current;
        if(t!=null&&t.instant&&s!=null&&s.surface!=null)s.surface.resumed(t.received);
    }
    static void firstDraw(Context c,Timing t){
        if(t!=null&&t.draw(now())){
            report(c,t);
            BridgeService s=current;
            if(t.instant&&s!=null&&s.surface!=null)s.surface.finished(t.received);
        }
    }
    static void leaving(Context c,Timing t){
        if(t!=null&&t.earlyExit(now()))report(c,t);
    }
    private SharedPreferences data;

    static SharedPreferences prefs(Context c){return c.getSharedPreferences("home",MODE_PRIVATE);}
    private static boolean key(SharedPreferences p){return p.getBoolean(KEY,false);}
    private static boolean boot(SharedPreferences p){return p.getBoolean(BOOT,false);}
    private static int delay(SharedPreferences p){return ReturnRule.seconds(p.getInt(DELAY,6));}

    // On this private TV build the owner chose both options. Arm on first opening only.
    static boolean init(Context c){
        SharedPreferences p=prefs(c);
        if(p.getBoolean(INTRO,false))return false;
        p.edit().putBoolean(INTRO,true).putBoolean(KEY,true).putBoolean(BOOT,true).apply();
        return true;
    }

    static boolean listening(){return current!=null&&current.registered;}
    private static String when(long ms){
        if(ms<=0)return "尚未收到";
        return new SimpleDateFormat("MM-dd HH:mm:ss",Locale.US).format(new Date(ms));
    }
    static void show(Context c,Screen screen){
        SharedPreferences p=prefs(c);
        screen.keyOn=key(p);screen.bootOn=boot(p);screen.bootSeconds=delay(p);
        screen.listening=listening();
        screen.instantOn=instant(p);
        screen.instantDetail=!screen.instantOn?"即时主页已关闭":!key(p)?"主页键已关闭":
            !InstantWindow.permitted(c)?"未获得悬浮窗权限，使用普通模式":p.getString(DETAIL,"等待下一次主页键");
        screen.lastKey=when(p.getLong(SEEN_KEY,0));
        screen.lastBoot=when(p.getLong(SEEN_BOOT,0));
        screen.keyDetail=p.getString(KEY_STAGE,"等待下一次主页键");
        screen.bootDetail=p.getString(BOOT_STAGE,"等待下一次完整开机");
        if(p.getLong(BOOT_AT,-1)>now())screen.bootDetail="本次启动尚未收到通知";
    }

    static void cancelPending(){
        BridgeService s=current;
        if(s!=null){
            if(s.rule.bootPending())stage(s.data,ReturnRule.BOOT,"已取消 · 手动打开或操作");
            s.clearLight();
            s.handler.removeCallbacks(s.open);
            s.rule.cancel();
            if(!key(s.data))s.stopSelf();
        }
    }
    private static boolean start(Context c,boolean startup){
        Intent service=new Intent(c,BridgeService.class);
        if(startup)service.setAction(FROM_BOOT);
        try{return c.startService(service)!=null;}
        catch(RuntimeException unavailable){return false;}
    }
    static boolean ensure(Context c){
        return !key(prefs(c))||listening()||start(c,false);
    }
    static boolean change(Context c,int position){
        cancelPending();
        SharedPreferences p=prefs(c);
        SharedPreferences.Editor e=p.edit();
        if(current!=null)current.hide();
        switch(position){
            case 0:e.putBoolean(KEY,!key(p));break;
            case 1:e.putBoolean(BOOT,!boot(p));break;
            case 2:e.putInt(DELAY,ReturnRule.next(delay(p)));break;
            case 4:e.putBoolean(KEY,false).putBoolean(BOOT,false);break;
            case 5:e.putBoolean(INSTANT,!instant(p)).remove(DETAIL);break;
            default:return false;
        }
        e.apply();
        if(!key(p)){
            if(current!=null)current.unlisten();
            try{c.stopService(new Intent(c,BridgeService.class));}catch(RuntimeException ignored){}
            return true;
        }
        return ensure(c);
    }
    static void afterBoot(Context c){
        SharedPreferences p=prefs(c);
        if(bootObserved||(!key(p)&&!boot(p)))return;
        bootObserved=true;bootSignal=now();
        p.edit().putLong(SEEN_BOOT,System.currentTimeMillis()).putLong(BOOT_AT,bootSignal)
            .putString(BOOT_STAGE,boot(p)?"已收信 · 等待启动服务":"开机自动打开已关闭").apply();
        if(!start(c,true))stage(p,ReturnRule.BOOT,"系统未启动服务");
    }

    private final BroadcastReceiver receiver=new BroadcastReceiver(){
        @Override public void onReceive(Context c,Intent i){
            if(i==null)return;
            if(Intent.ACTION_SCREEN_OFF.equals(i.getAction())){
                hide();
                if(!rule.bootPending())cancelPending();
                return;
            }
            if(!Intent.ACTION_CLOSE_SYSTEM_DIALOGS.equals(i.getAction()))return;
            String reason;
            try{reason=i.getStringExtra("reason");}catch(RuntimeException bad){return;}
            if(reason!=null&&!"homekey".equals(reason)){hide();return;}
            long signal=now();
            boolean pendingBoot=rule.bootPending();
            if(rule.home(key(data),reason,signal)){
                keySignal=signal;
                long wall=System.currentTimeMillis();
                handler.removeCallbacks(open);
                clearLight();
                // Deliver immediately, before storage or UI work on this signal.
                open.run();
                data.edit().putLong(SEEN_KEY,wall).apply();
                if(pendingBoot)stage(data,ReturnRule.BOOT,"已取消 · 收到主页键");
            }
        }
    };
    private void schedule(int delayMs){
        handler.removeCallbacks(open);
        handler.postDelayed(open,delayMs);
    }
    @SuppressWarnings("deprecation")
    private boolean awake(){
        PowerManager pm=(PowerManager)getSystemService(POWER_SERVICE);
        return pm==null||pm.isScreenOn();
    }
    // One bounded wake wait only for an already received BOOT_COMPLETED.
    // No action on ordinary standby or when the deadline has passed.
    private final BroadcastReceiver light=new BroadcastReceiver(){
        @Override public void onReceive(Context c,Intent i){
            if(!watchingLight||i==null||!Intent.ACTION_SCREEN_ON.equals(i.getAction()))return;
            if(!rule.mayResume(now())){expire.run();return;}
            clearLight();
            schedule(350);
        }
    };
    private final Runnable expire=new Runnable(){public void run(){
        clearLight();
        if(rule.bootPending()){
            rule.cancel();stage(data,ReturnRule.BOOT,"等待亮屏超时");
        }
        if(!registered)stopSelf();
    }};
    private void clearLight(){
        handler.removeCallbacks(expire);
        if(watchingLight){
            watchingLight=false;
            try{unregisterReceiver(light);}catch(IllegalArgumentException ignored){}
        }
    }
    private void waitForLight(){
        if(rule.waiting()){expire.run();return;}
        rule.waitForLight(now());
        try{
            registerReceiver(light,new IntentFilter(Intent.ACTION_SCREEN_ON));
            watchingLight=true;
        }catch(RuntimeException blocked){
            rule.cancel();stage(data,ReturnRule.BOOT,"未能等候亮屏");
            if(!registered)stopSelf();
            return;
        }
        stage(data,ReturnRule.BOOT,"屏幕未亮，等候亮屏");
        handler.postDelayed(expire,ReturnRule.LIGHT_WINDOW);
        if(awake()){clearLight();schedule(350);}
    }
    private final Runnable open=new Runnable(){
        @Override public void run(){
            boolean ready=awake();
            if(rule.bootPending()){
                if(!boot(data)){cancelPending();return;}
                if(rule.waiting()&&!rule.mayResume(now())){expire.run();return;}
                if(!ready){waitForLight();return;}
            }
            int kind=rule.take(key(data),boot(data),ready);
            if(kind!=ReturnRule.IDLE){
                long signal=kind==ReturnRule.KEY?keySignal:bootSignal;
                if(kind!=ReturnRule.KEY||!display(signal))launch(kind,signal,null);
            }else if(!ready)stage(data,ReturnRule.KEY,"屏幕未亮，已取消");
            if(!registered)stopSelf();
        }
    };
    private void listen(){
        if(registered||!key(data))return;
        IntentFilter f=new IntentFilter(Intent.ACTION_CLOSE_SYSTEM_DIALOGS);
        f.addAction(Intent.ACTION_SCREEN_OFF);
        try{registerReceiver(receiver,f);registered=true;}
        catch(RuntimeException unavailable){registered=false;}
    }
    private void unlisten(){
        if(!registered)return;
        registered=false;
        try{unregisterReceiver(receiver);}catch(IllegalArgumentException ignored){}
    }
    @Override public void onCreate(){
        super.onCreate();
        data=prefs(this);current=this;
    }
    @Override public int onStartCommand(Intent i,int flags,int startId){
        if(key(data))listen();else unlisten();
        boolean isBoot=i!=null&&FROM_BOOT.equals(i.getAction());
        if(isBoot&&rule.boot(boot(data))){
            int ms=1000*delay(data);
            stage(data,ReturnRule.BOOT,"已收信 · 等待 "+delay(data)+" 秒");
            schedule(ms);
        }
        else if(!registered)stopSelf(startId);
        return registered?START_STICKY:START_NOT_STICKY;
    }
    @Override public IBinder onBind(Intent i){return null;}
    @Override public void onDestroy(){
        hide();
        if(rule.bootPending())stage(data,ReturnRule.BOOT,"等待时服务已停止");
        handler.removeCallbacks(open);clearLight();rule.cancel();unlisten();
        if(current==this)current=null;
        super.onDestroy();
    }
}

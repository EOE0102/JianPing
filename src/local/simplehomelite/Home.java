package local.simplehomelite;
import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.*;
import java.util.*;

public final class Home extends Activity {
    private final Nav nav=new Nav();
    private final Shelf shelf=new Shelf();
    private Apps apps;
    private Screen screen;
    private Panel panel;
    private SharedPreferences memory;
    private HomeResolver resolver;
    private volatile boolean closed;
    private boolean scanning, resumed;
    private int scanId;
    private boolean intro,announceInstant;
    private Timing timing;
    private boolean interacted;
    private final Runnable updateBridge=new Runnable(){public void run(){
        if(!resumed||closed)return;
        BridgeService.show(Home.this,screen);
        panel.invalidate();
        if(screen.keyOn&&!screen.listening)message("主页监听尚未就绪，请在「主页与开机」中关闭再开启主页键。");
    }};
    private void syncBridge(){
        BridgeService.show(this,screen);
        panel.removeCallbacks(updateBridge);
        if(screen.keyOn&&!screen.listening)panel.postDelayed(updateBridge,900);
    }
    private final Map<String,Apps.Item> byId=new HashMap<String,Apps.Item>();
    private final android.util.LruCache<String,Drawable> icons=new android.util.LruCache<String,Drawable>(12);
    private final Set<String> attempted=new HashSet<String>();
    private int galleryFocus,settingsReturn;

    private final BroadcastReceiver power=new BroadcastReceiver(){
        @Override public void onReceive(Context c,Intent i){
            if(resumed)panel.lake.power(Intent.ACTION_SCREEN_ON.equals(i.getAction()));
        }
    };
    private final Runnable clear=new Runnable(){public void run(){screen.status="";panel.invalidate();}};

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        timing=b==null?BridgeService.delivered(getIntent()):null;
        BridgeService.report(this,timing);
        // A regular Home delivers the screen behind the temporary choice window.
        BridgeService.pageArrived(timing);
        apps=new Apps(this);
        resolver=new HomeResolver(this);
        memory=BridgeService.prefs(this);
        intro=BridgeService.init(this);
        announceInstant=BridgeService.announce(this);
        shelf.restore(memory.getString("pinned",null));
        panel=new Panel();screen=panel.screen;
        screen.names=Review.NAMES;
        size();setContentView(panel);panel.requestFocus();
        if(timing!=null&&timing.instant)enterRequestedPage();
    }

    // Only customised pins and the app drawer need enumeration. The stock three
    // shortcuts and their icons work without waiting for a scan on cold boot.
    private boolean customPins(){
        for(String p:shelf.pins)if(Shelf.featured(p)<0)return true;
        return false;
    }
    private void load(){
        if(screen.loading||screen.listed||closed)return;
        screen.loading=true;
        final int id=++scanId;
        new Thread(new Runnable(){public void run(){
            java.util.List<Apps.Item> found;
            try{found=apps.list();}catch(RuntimeException e){found=Collections.emptyList();}
            final java.util.List<Apps.Item> items=found;
            if(!closed)runOnUiThread(new Runnable(){public void run(){
                if(closed||id!=scanId)return;
                byId.clear();shelf.keys.clear();shelf.labels.clear();
                for(Apps.Item item:items){
                    byId.put(item.pkg,item);shelf.keys.add(item.pkg);shelf.labels.add(item.label);
                }
                screen.loading=false;
                screen.listed=!items.isEmpty();
                size();panel.invalidate();queueIcons();
                if(!screen.listed&&resumed)message("没有读到应用，请返回后重试。");
            }});
        }},"Lite-list").start();
    }
    private final Runnable loadPinned=new Runnable(){public void run(){
        if(closed||!resumed||nav.page!=Nav.HOME||screen.listed||screen.loading)return;
        final int id=scanId;
        final ArrayList<String> keys=new ArrayList<String>(shelf.pins);
        if(keys.isEmpty())return;
        new Thread(new Runnable(){public void run(){
            for(final String key:keys){
                if(closed)return;
                try{
                    final Drawable image=apps.iconFor(apps.pinned(key));
                    if(image!=null&&!closed)runOnUiThread(new Runnable(){public void run(){
                        if(!closed&&id==scanId){icons.put(key,image);panel.invalidate();}
                    }});
                }catch(RuntimeException ignored){}catch(OutOfMemoryError ignored){return;}
            }
        }},"Lite-stock").start();
    }};
    private final Runnable loadIcons=new Runnable(){public void run(){
        if(closed||!resumed||!screen.listed||screen.checking)return;
        java.util.List<String> targets=shelf.pins;
        if(nav.page==Nav.ALL||nav.page==Nav.PICK){
            int offset=nav.page==Nav.PICK?1:0;
            int lo=Math.max(0,nav.start()-offset),hi=Math.min(shelf.keys.size(),nav.start()+6-offset);
            if(lo>=hi)return;
            targets=shelf.keys.subList(lo,hi);
        }else if(nav.page!=Nav.HOME&&nav.page!=Nav.EDIT)return;
        final java.util.List<Apps.Item> batch=new ArrayList<Apps.Item>();
        for(String name:targets)if(byId.containsKey(name)&&
                icons.get(name)==null&&attempted.add(name))batch.add(byId.get(name));
        if(batch.isEmpty())return;
        final int id=scanId;
        new Thread(new Runnable(){public void run(){
            for(final Apps.Item item:batch){
                if(closed)return;
                Drawable art=null;
                try{art=apps.iconFor(item);}catch(RuntimeException ignored){}catch(OutOfMemoryError ignored){}
                final Drawable image=art;
                if(!closed)runOnUiThread(new Runnable(){public void run(){
                    if(closed||id!=scanId)return;
                    if(image!=null){icons.put(item.pkg,image);attempted.remove(item.pkg);panel.invalidate();}
                }});
            }
        }},"Lite-thumbnails").start();
    }};
    private void queueIcons(){
        panel.removeCallbacks(loadIcons);
        if(screen.listed&&resumed)panel.postDelayed(loadIcons,120);
    }
    private void size(){nav.sizes(shelf.pins.size(),screen.checking?Review.NAMES.length:shelf.keys.size());}
    @Override protected void onRestart(){
        super.onRestart();
        ++scanId;screen.loading=false;screen.listed=false;attempted.clear();icons.evictAll();
    }
    @Override protected void onNewIntent(Intent i){
        super.onNewIntent(i);setIntent(i);
        interacted=false;timing=BridgeService.delivered(i);
        BridgeService.report(this,timing);
        BridgeService.pageArrived(timing);
        enterRequestedPage();
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=ToolbarActivity.REQUEST||screen==null)return;
        reloadBar();
        if(result==RESULT_FIRST_USER){
            if(nav.page==Nav.HOME)openSettings();
            else go(Nav.SETTINGS,0);
        }
        panel.invalidate();
    }
    private void reloadBar(){
        Toolbar.Strip old=nav.strip;
        boolean fromStrip=nav.page!=Nav.HOME&&(settingsReturn>=nav.favorites||galleryFocus>=nav.favorites);
        nav.replace(ToolbarActivity.load(this,nav.favorites==0||nav.inBar()||fromStrip));
        settingsReturn=nav.remap(old,settingsReturn);
        galleryFocus=nav.remap(old,galleryFocus);
    }
    private void enterRequestedPage(){
        if(timing!=null&&timing.transfer!=null)nav.strip=timing.transfer.nav.strip;
        else reloadBar();
        nav.anchor=timing!=null&&timing.transfer!=null?timing.transfer.nav.anchor:0;
        settingsReturn=timing!=null&&timing.transfer!=null?timing.transfer.nav.pos:0;
        screen.homeFocus=settingsReturn<nav.favorites?settingsReturn:nav.anchor;
        if(timing!=null&&timing.instant&&(timing.page==Nav.ATLAS||timing.page==Nav.TOOLBAR))
            go(Nav.HOME,settingsReturn);
        else if(timing!=null&&timing.instant&&timing.page==Nav.GALLERY)gallery(timing.position);
        else if(timing!=null&&timing.instant)go(timing.page,timing.position);
        else go(Nav.HOME,0);
    }
    @Override protected void onResume(){
        super.onResume();panel.loadImages();resumed=true;
        if(timing==null||timing.transfer==null)reloadBar();
        IntentFilter signals=new IntentFilter(Intent.ACTION_SCREEN_ON);
        signals.addAction(Intent.ACTION_SCREEN_OFF);registerReceiver(power,signals);
        panel.lake.start(true);
        if(!BridgeService.ensure(this))message("主页监听未能启动，请在「主页与开机」中重试。");
        else if(announceInstant)message("即时主页已开启。按 Home 后可直接选应用，按返回关闭浮窗。菜单键可调整。");
        else if(intro)message("按菜单键设置天气、外观与主页键。按上键进入赏景。");
        intro=false;announceInstant=false;
        BridgeService.resumed(timing);
        syncBridge();
        if(nav.page==Nav.PREFS)detect();
        if(screen.checking)scan();
        else if(nav.page==Nav.ALL||nav.page==Nav.PICK||customPins())load();
        else if(nav.page==Nav.HOME)panel.postDelayed(loadPinned,650);
        queueIcons();
    }
    @Override public void onUserInteraction(){
        super.onUserInteraction();
        interacted=true;
    }
    @Override protected void onPause(){
        if(!interacted)BridgeService.leaving(this,timing);
        timing=null;
        if(screen.choices.dirty())panel.lake.revert();
        resumed=false;panel.lake.start(false);unregisterReceiver(power);
        panel.removeCallbacks(updateBridge);panel.removeCallbacks(loadIcons);panel.removeCallbacks(loadPinned);super.onPause();
    }
    @Override protected void onStop(){
        super.onStop();
        icons.evictAll();
        // Make the artwork reclaimable but avoid decoding it again on short trips.
        panel.parkImages();
    }
    @Override protected void onDestroy(){
        closed=true;panel.lake.release();panel.removeCallbacks(updateBridge);panel.removeCallbacks(clear);panel.removeCallbacks(loadIcons);
        icons.evictAll();super.onDestroy();
    }
    private void message(String s){
        panel.removeCallbacks(clear);screen.status=s;panel.invalidate();panel.postDelayed(clear,5200);
    }
    private void detect(){
        try{screen.state=resolver.read();}catch(RuntimeException ex){
            screen.state=HomeState.pending();message("暂时无法核实系统主页。");
        }
        panel.invalidate();
    }
    private void scan(){
        if(scanning)return;
        scanning=true;screen.samples=new String[0];panel.invalidate();
        new Thread(new Runnable(){public void run(){
            final String[] samples=Review.read(getApplicationContext());
            if(!closed)runOnUiThread(new Runnable(){public void run(){
                if(closed)return;
                screen.samples=samples;scanning=false;panel.invalidate();
            }});
        }},"Lite-memory").start();
    }
    private void go(int page,int pos){
        panel.removeCallbacks(clear);screen.status="";screen.checking=false;
        if(screen.choices.dirty())panel.lake.revert();
        screen.lastSaved="";
        size();nav.go(page,pos);
        panel.lake.change();
        if(page==Nav.BRIDGE||page==Nav.PREFS)syncBridge();
        if(page==Nav.PREFS)detect();
        if(page==Nav.PICK||page==Nav.ALL)load();
        queueIcons();panel.invalidate();
    }
    private void launch(String pkg){
        if(!apps.launchPackage(this,pkg))message(nav.strip.column(Toolbar.PINS)<0?
            "未找到应用。请在「桌面外观 → 快捷栏」显示「编辑常用」后重新选择。":
            "未找到可用入口。按下方向键，在「编辑常用」中重新选择。");
    }
    private void action(){
        int p=nav.pos;
        BridgeService.cancelPending();
        screen.status="";
        switch(nav.page){
            case Nav.HOME:
                if(p<nav.favorites){launch(shelf.pins.get(p));break;}
                switch(nav.action()){
                    case Toolbar.APPS:go(Nav.ALL,0);break;
                    case Toolbar.PINS:go(Nav.EDIT,0);break;
                    case Toolbar.PREFS:openSettings();break;
                    case Toolbar.SYSTEM:if(!apps.settings(this))message("电视设置未打开，请使用电视遥控器设置键。");break;
                    case Toolbar.ORIGINAL:openOriginal();break;
                    case Toolbar.ATLAS:FestivalUI.openAtlas(this);break;
                    default:ToolbarActivity.open(this);break;
                }break;
            case Nav.SETTINGS:
                if(p<3){
                    screen.choices.setGroup(p);nav.displayCount=screen.choices.count;
                    go(Nav.DISPLAY,0);
                }else go(p==3?Nav.BRIDGE:Nav.PREFS,0);
                break;
            case Nav.DISPLAY:
                if(screen.choices.row(p)==Choices.BAR)ToolbarActivity.open(this);
                else if(screen.choices.row(p)==Choices.CELEBRATE)startActivity(new Intent(this,FestivalUI.class));
                else if(screen.choices.row(p)==Choices.CITY)startActivity(new Intent(this,CityActivity.class));
                else if(screen.choices.dirty())panel.lake.save();
                else panel.lake.adjust(1);
                break;
            case Nav.GALLERY:panel.lake.guide();break;
            case Nav.EDIT:
                screen.slot=p;go(Nav.PICK,0);break;
            case Nav.PICK:
                if(screen.loading){message("应用正在加载，请稍候。");break;}
                if(p>shelf.keys.size())break;
                shelf.set(screen.slot,p==0?null:shelf.keys.get(p-1));
                memory.edit().putString("pinned",shelf.serialize()).apply();
                go(Nav.EDIT,screen.slot);break;
            case Nav.ALL:
                if(screen.checking)scan();
                else if(!screen.loading&&p<shelf.keys.size())launch(shelf.keys.get(p));
                break;
            case Nav.BRIDGE:
                if(p==3){
                    if(!resolver.request(this))message("系统未响应主页请求。请按遥控器主页键测试。");
                }else if(p==4){go(Nav.EXIT,0);}
                else{
                    boolean ok=BridgeService.change(this,p);
                    syncBridge();
                    if(!ok)message("主页监听未能启动，请关闭后重新开启。");
                }
                break;
            case Nav.EXIT:
                if(p==1){BridgeService.change(this,4);syncBridge();go(Nav.HOME,settingsReturn);openOriginal();}
                else go(Nav.BRIDGE,4);
                break;
            case Nav.PREFS:
                if(p==0)startActivity(new Intent(this,Notices.class));
                else if(p==1){detect();}
                else if(p==2){screen.checking=true;size();nav.go(Nav.ALL,0);scan();}
                else if(p==3){if(!apps.manage(this))message("请从电视设置进入「应用管理 → 我的应用」。");}
                else{
                    detect();
                    if(screen.state.canClear)go(Nav.CONFIRM,0);
                    else message("未确认可回退的简屏首选项，已保留现状。");
                }
                break;
            case Nav.CONFIRM:
                boolean ok=p==1&&resolver.clearOwn();
                go(Nav.PREFS,4);
                if(p==1)message(ok?"请按主页键复核，若出现选择框，可选夏普原厂桌面。":"未确认取消成功。请保留现有桌面。");
                break;
        }
        panel.invalidate();
    }
    private void openOriginal(){
        if(!apps.sharp(this)&&!apps.myApps(this))message("未找到夏普原厂桌面，请使用电视设置。");
    }
    private void returnToHome(int oldPosition){
        Toolbar.Strip old=nav.strip;
        nav.replace(ToolbarActivity.load(this,oldPosition>=nav.favorites));
        go(Nav.HOME,nav.remap(old,oldPosition));
    }
    private void openSettings(){
        settingsReturn=nav.pos;
        screen.homeFocus=nav.pos<nav.favorites?nav.pos:nav.anchor;
        go(Nav.SETTINGS,0);
    }
    @Override public void onBackPressed(){
        BridgeService.cancelPending();
        switch(nav.page){
            case Nav.DISPLAY:
                if(screen.choices.dirty())panel.lake.revert();
                else go(Nav.SETTINGS,screen.choices.group);
                break;
            case Nav.SETTINGS:returnToHome(settingsReturn);break;
            case Nav.EXIT:go(Nav.BRIDGE,4);break;
            case Nav.GALLERY:returnToHome(galleryFocus);break;
            case Nav.BRIDGE:go(Nav.SETTINGS,3);break;
            case Nav.CONFIRM:go(Nav.PREFS,4);break;
            case Nav.PICK:go(Nav.EDIT,screen.slot);break;
            case Nav.PREFS:go(Nav.SETTINGS,4);break;
            case Nav.ALL:if(screen.checking)go(Nav.PREFS,2);
                else returnToHome(nav.positionOf(Toolbar.APPS,0));break;
            case Nav.EDIT:returnToHome(nav.positionOf(Toolbar.PINS,0));break;
            default:
                if(nav.pos>=nav.favorites&&nav.favorites>0)go(Nav.HOME,Math.min(nav.anchor,nav.favorites-1));
                else if(getIntent().hasCategory(Intent.CATEGORY_HOME)||
                        getIntent().getBooleanExtra(BridgeService.VIA,false)||resolver.read().ours)go(Nav.HOME,0);
                else finish();
        }
    }
    private void gallery(int focus){
        galleryFocus=focus;BridgeService.cancelPending();panel.lake.beginGallery();go(Nav.GALLERY,screen.classicScene?0:1);
    }
    @Override public boolean dispatchKeyEvent(KeyEvent e){
        if(e.getAction()==KeyEvent.ACTION_DOWN)applyTransfer();
        if(panel!=null&&panel.lake.input(e))return true;
        return super.dispatchKeyEvent(e);
    }
    private void applyTransfer(){
        if(!resumed||closed||isFinishing()||timing==null||timing.transfer==null||
            !hasWindowFocus()||timing.received!=timing.transfer.signal)return;
        InstantState pending=timing.transfer;
        timing.transfer=null;
        // The selected activity opens only after the underlying Home owns input.
        if(timing.page==Nav.ATLAS||timing.page==Nav.TOOLBAR){
            interacted=true;
            int late;
            while((late=pending.take(android.os.SystemClock.elapsedRealtime()))>=0)
                if(late==KeyEvent.KEYCODE_BACK||late==KeyEvent.KEYCODE_ESCAPE)return;
            if(timing.page==Nav.ATLAS)FestivalUI.openAtlas(this);
            else ToolbarActivity.open(this);
            return;
        }
        int key;
        while((key=pending.take(android.os.SystemClock.elapsedRealtime()))>=0){
            interacted=true;
            if(key==KeyEvent.KEYCODE_BACK||key==KeyEvent.KEYCODE_ESCAPE){finish();return;}
            onKeyDown(key,new KeyEvent(KeyEvent.ACTION_DOWN,key));
        }
    }
    @Override public void onWindowFocusChanged(boolean focus){
        super.onWindowFocusChanged(focus);
        if(focus)applyTransfer();
    }
    @Override public boolean onKeyDown(int key,KeyEvent e){
        boolean first=e.getRepeatCount()==0;
        if(nav.page==Nav.HOME&&key==KeyEvent.KEYCODE_DPAD_DOWN){
            if(first){screen.status="";panel.revealBar();}
            return true;
        }
        if(nav.page==Nav.HOME&&key==KeyEvent.KEYCODE_DPAD_UP&&(nav.pos<nav.favorites||nav.favorites==0)){
            if(first)gallery(nav.pos);
            return true;
        }
        if(nav.page==Nav.GALLERY){
            if(key==KeyEvent.KEYCODE_DPAD_DOWN||key==KeyEvent.KEYCODE_DPAD_UP){
                if(first){if(screen.offline)panel.lake.showGuide();else go(Nav.GALLERY,1-nav.pos);}return true;
            }
            if(key==KeyEvent.KEYCODE_DPAD_LEFT||key==KeyEvent.KEYCODE_DPAD_RIGHT){
                if(first)panel.lake.browse(key==KeyEvent.KEYCODE_DPAD_LEFT?-1:1);return true;
            }
        }
        if(nav.page==Nav.DISPLAY&&(key==KeyEvent.KEYCODE_DPAD_LEFT||key==KeyEvent.KEYCODE_DPAD_RIGHT)){
            if(first)panel.lake.adjust(key==KeyEvent.KEYCODE_DPAD_LEFT?-1:1);
            return true;
        }
        if(nav.page==Nav.DISPLAY){
            if(screen.choices.dirty()&&(key==KeyEvent.KEYCODE_DPAD_DOWN||key==KeyEvent.KEYCODE_DPAD_UP||key==KeyEvent.KEYCODE_MENU))return true;
            screen.lastSaved="";
        }
        switch(key){
            case KeyEvent.KEYCODE_MENU:
                if(e.getRepeatCount()==0){
                    BridgeService.cancelPending();
                    if(nav.page==Nav.SETTINGS)onBackPressed();
                    else if(nav.page==Nav.HOME)openSettings();
                    else{
                        if(nav.page==Nav.GALLERY)settingsReturn=galleryFocus;
                        else if(nav.page==Nav.ALL&&!screen.checking)settingsReturn=nav.positionOf(Toolbar.APPS,0);
                        else if(nav.page==Nav.EDIT||nav.page==Nav.PICK)settingsReturn=nav.positionOf(Toolbar.PINS,0);
                        screen.homeFocus=settingsReturn<nav.favorites?settingsReturn:nav.anchor;
                        go(Nav.SETTINGS,0);
                    }
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_LEFT:nav.move(-1,0);break;
            case KeyEvent.KEYCODE_DPAD_RIGHT:nav.move(1,0);break;
            case KeyEvent.KEYCODE_DPAD_UP:nav.move(0,-1);break;
            case KeyEvent.KEYCODE_DPAD_DOWN:nav.move(0,1);break;
            case KeyEvent.KEYCODE_DPAD_CENTER:case KeyEvent.KEYCODE_ENTER:case KeyEvent.KEYCODE_NUMPAD_ENTER:
                if(e.getRepeatCount()==0)action();return true;
            default:return super.onKeyDown(key,e);
        }
        screen.status="";queueIcons();panel.invalidate();return true;
    }
    final class Panel extends CanvasPanel {
        Panel(){super(Home.this,Home.this.nav,Home.this.shelf,Home.this.icons);}
        @Override void pressed(){action();}
        @Override void editBar(){BridgeService.cancelPending();ToolbarActivity.open(Home.this);}
        @Override void painted(){
            if(timing!=null&&timing.drawn<0&&resumed){
                BridgeService.firstDraw(Home.this,timing);
                if(timing.transfer!=null)post(new Runnable(){public void run(){applyTransfer();}});
                if(nav.page==Nav.BRIDGE)post(updateBridge);
            }
        }
    }
}

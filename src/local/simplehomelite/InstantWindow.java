package local.simplehomelite;

import android.app.KeyguardManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.os.*;
import android.view.*;
import android.widget.Toast;
import java.util.List;

/**
 * A short, labelled and dismissible Home surface on this KitKat TV.
 * Only a foreground window receives navigation. No key or task monitoring.
 */
final class InstantWindow extends CanvasPanel {
    private final BridgeService owner;
    private final WindowManager wm;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final InstantState state;
    private final Apps apps;
    private boolean attached,readyLogged;
    private volatile boolean disposed;

    static boolean unlocked(Context c){
        try{
            KeyguardManager kg=(KeyguardManager)c.getSystemService(Context.KEYGUARD_SERVICE);
            return kg!=null&&!kg.isKeyguardLocked();
        }catch(RuntimeException ignored){return false;}
    }
    static boolean permitted(Context c){
        return Build.VERSION.SDK_INT==19&&c.checkPermission(
                android.Manifest.permission.SYSTEM_ALERT_WINDOW,android.os.Process.myPid(),android.os.Process.myUid())
                ==PackageManager.PERMISSION_GRANTED;
    }
    private static long now(){return SystemClock.elapsedRealtime();}

    InstantWindow(BridgeService host,Shelf shortcuts,InstantState model){
        super(host,model.nav,shortcuts,new android.util.LruCache<String,Drawable>(6));
        owner=host;state=model;apps=new Apps(host);
        wm=(WindowManager)host.getSystemService(Context.WINDOW_SERVICE);
        screen.instantPanel=true;
    }

    void show(){
        loadImages();
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|
                WindowManager.LayoutParams.FLAG_FULLSCREEN,PixelFormat.TRANSLUCENT);
        p.setTitle("简屏 · 即时主页");
        p.gravity=Gravity.TOP|Gravity.LEFT;
        p.windowAnimations=0;
        p.softInputMode=WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN;
        wm.addView(this,p);
        attached=true;
        requestFocus();
        plan();
        for(String pkg:shelf.pins)if(Shelf.featured(pkg)<0){customArt();break;}
    }
    private void customArt(){
        new Thread(new Runnable(){public void run(){
            try{
                List<Apps.Item> list=apps.list();
                for(final Apps.Item item:list){
                    if(disposed)return;
                    if(Shelf.featured(item.pkg)>=0||!shelf.pins.contains(item.pkg))continue;
                    final Drawable d=apps.iconFor(item);
                    if(!disposed)main.post(new Runnable(){public void run(){
                        if(disposed)return;
                        shelf.keys.add(item.pkg);shelf.labels.add(item.label);
                        if(d!=null)icons.put(item.pkg,d);
                        invalidate();
                    }});
                }
            }catch(RuntimeException ignored){}catch(OutOfMemoryError ignored){}
        }},"Instant-pins").start();
    }
    void close(){
        if(!state.close())return;
        disposed=true;
        main.removeCallbacksAndMessages(null);
        owner.detach(this);
        if(attached){
            attached=false;
            // Let KitKat finish dispatching the current input before tearing down the channel.
            try{wm.removeView(this);}
            catch(RuntimeException gone){setVisibility(GONE);}
        }
        icons.evictAll();
        parkImages();
    }
    @Override protected void onDetachedFromWindow(){
        super.onDetachedFromWindow();
        attached=false;
        if(!disposed)close();
    }
    private void measured(){
        if(!readyLogged&&state.ready()){
            readyLogged=true;
            owner.noteInstant(state.detail());
            plan();
        }
    }
    @Override void painted(){
        if(state.paint(now()))measured();
    }
    @Override public void onWindowFocusChanged(boolean hasFocus){
        super.onWindowFocusChanged(hasFocus);
        if(disposed)return;
        if(hasFocus){
            if(!isFocused())requestFocus();
            if(isFocused()&&state.focus(now()))measured();
        }else if(state.focused>=0){close();}
    }
    private void plan(){
        main.removeCallbacks(check);
        if(!disposed)main.postDelayed(check,state.remaining(now()));
    }
    private final Runnable check=new Runnable(){public void run(){
        if(disposed)return;
        if(!owner.canShow()||!unlocked(owner)){close();return;}
        switch(state.due(now())){
            case InstantState.FALLBACK:
                close();
                owner.noteInstant("窗口未就绪，已用普通模式");
                owner.regular(state.signal,null);
                return;
            case InstantState.CLOSE:close();return;
            case InstantState.ENTER:
                if(!hasWindowFocus()||!isFocused()){close();return;}
                if(!owner.regular(state.signal,state)){close();return;}
                main.postDelayed(new Runnable(){public void run(){
                    if(disposed)return;
                    screen.status="正在切换到完整主页…";
                    invalidate();
                }},190);
                break;
        }
        plan();
    }};
    // An opaque OEM window can defer drawing underneath it. Release on first
    // paint, or shortly after Activity resume even if that paint is deferred.
    void resumed(long signal){
        if(!disposed&&state.signal==signal)main.postDelayed(new Runnable(){public void run(){close();}},100);
    }
    void finished(long signal){
        if(!disposed&&state.signal==signal)main.post(new Runnable(){public void run(){close();}});
    }
    private void choose(boolean menu){
        if(!state.active()||disposed)return;
        if(!hasWindowFocus()||!owner.canShow()||!unlocked(owner)){close();return;}
        int action=state.choose(menu);
        if(action==InstantState.CHOSEN){
            screen.status="已选择「"+state.selected()+"」 · 正在切换，按方向键可改选";
            invalidate();return;
        }
        boolean ok=false;
        String name="";
        if(action==InstantState.PIN){
            String pkg=shelf.pins.get(nav.pos);
            name=shelf.label(pkg);
            ok=apps.launchPackage(owner,pkg);
        }else if(action==InstantState.SETTINGS){
            name="电视设置";ok=apps.settings(owner);
        }else if(action==InstantState.SHARP){
            close();return;
        }else return;
        if(ok){
            close();
            owner.chosen(name);
            if(now()-state.signal<4500)Toast.makeText(owner,"正在打开 "+name,Toast.LENGTH_SHORT).show();
        }else{
            screen.status="暂时无法打开，请选择其他应用或按返回退出。";
            invalidate();
        }
    }
    @Override void pressed(){choose(false);}
    @Override public boolean dispatchKeyEvent(KeyEvent e){
        final int k=e.getKeyCode();
        boolean down=e.getAction()==KeyEvent.ACTION_DOWN;
        boolean first=down&&e.getRepeatCount()==0;
        if(disposed)return false;
        if(state.transferring()&&hasWindowFocus()){
            switch(k){
                case KeyEvent.KEYCODE_DPAD_LEFT:case KeyEvent.KEYCODE_DPAD_RIGHT:
                case KeyEvent.KEYCODE_DPAD_UP:case KeyEvent.KEYCODE_DPAD_DOWN:
                    if(first)state.hold(k,false);return true;
                case KeyEvent.KEYCODE_BACK:case KeyEvent.KEYCODE_ESCAPE:
                case KeyEvent.KEYCODE_DPAD_CENTER:case KeyEvent.KEYCODE_ENTER:
                case KeyEvent.KEYCODE_NUMPAD_ENTER:case KeyEvent.KEYCODE_MENU:
                    if(first)state.hold(k,true);return true;
            }
        }
        switch(k){
            case KeyEvent.KEYCODE_BACK:case KeyEvent.KEYCODE_ESCAPE:
                if(e.getAction()==KeyEvent.ACTION_UP&&!e.isCanceled())close();
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:case KeyEvent.KEYCODE_ENTER:case KeyEvent.KEYCODE_NUMPAD_ENTER:
                if(first)choose(false);return true;
            case KeyEvent.KEYCODE_MENU:
                if(first)choose(true);return true;
            case KeyEvent.KEYCODE_DPAD_LEFT:case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_DPAD_UP:case KeyEvent.KEYCODE_DPAD_DOWN:
                if(down&&state.active()){
                    if(k==KeyEvent.KEYCODE_DPAD_UP&&nav.pos<nav.favorites){
                        if(first){
                            state.viewLake(now());screen.status="已选择「三潭印月」 · 正在切换到赏景";
                            invalidate();plan();
                        }
                        return true;
                    }
                    int dx=k==KeyEvent.KEYCODE_DPAD_LEFT?-1:k==KeyEvent.KEYCODE_DPAD_RIGHT?1:0;
                    int dy=k==KeyEvent.KEYCODE_DPAD_UP?-1:k==KeyEvent.KEYCODE_DPAD_DOWN?1:0;
                    state.move(dx,dy,now());
                    screen.status="";invalidate();plan();
                }
                return true;
            default:return super.dispatchKeyEvent(e);
        }
    }
}

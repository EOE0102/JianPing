package local.simplehomelite;

/** Main-thread transitions shared by the window and the desktop. All times
 * use elapsedRealtime. Do not enqueue the regular Home during the choice. */
final class InstantState {
    static final int WAIT=0, FALLBACK=1, CLOSE=2, ENTER=3;
    static final int PIN=4, SETTINGS=5, SHARP=6, CHOSEN=7;
    static final int FOCUS_LIMIT=1350, HANDOVER=5150, HARD_LIMIT=7200;
    final Nav nav=new Nav();
    final long signal;
    long drawn=-1,focused=-1,lastMove;
    private boolean closed,handing;
    private int target=Nav.HOME;
    // Tiny per-signal queue for the interval between startActivity and input focus.
    // It is never persisted, nor replayed to a different screen or application.
    private final int[] late=new int[6];
    private int lateSize,lateRead;
    private boolean finalKey;
    boolean transferring(){return handing&&!closed;}
    void hold(int code,boolean terminal){
        if(!transferring()||finalKey||lateSize==late.length)return;
        late[lateSize++]=code;finalKey=terminal;
    }
    int take(long now){
        if(now<signal||now-signal>=HARD_LIMIT||lateRead>=lateSize)return -1;
        return late[lateRead++];
    }
    InstantState(int count,long start){
        nav.sizes(count,0);
        signal=lastMove=start;
    }
    boolean active(){return !closed&&!handing;}
    boolean ready(){return focused>=0&&drawn>=0;}
    boolean focus(long time){
        if(!active()||time<signal||focused>=0)return false;
        focused=time;return true;
    }
    boolean paint(long time){
        if(!active()||time<signal||drawn>=0)return false;
        drawn=time;return true;
    }
    String detail(){
        if(!ready())return "等待窗口显示和遥控器焦点";
        return "即时主页绘制 "+(drawn-signal)+" 毫秒 · 获焦 "+(focused-signal)+" 毫秒";
    }
    boolean close(){
        if(closed)return false;
        closed=true;return true;
    }
    long remaining(long time){
        if(closed)return 0;
        long due=handing?signal+HARD_LIMIT:!ready()?signal+FOCUS_LIMIT:
            Math.min(signal+6100,Math.max(signal+HANDOVER,lastMove+330));
        return Math.max(0,due-time);
    }
    int due(long time){
        if(closed||remaining(time)>0)return WAIT;
        if(handing||time-signal>=HARD_LIMIT)return CLOSE;
        if(!ready())return FALLBACK;
        handing=true;return ENTER;
    }
    int page(){return target;}
    int position(){return target==Nav.HOME||target==Nav.GALLERY?nav.pos:0;}
    void viewLake(long time){if(active()){lastMove=time;target=Nav.GALLERY;}}
    void move(int dx,int dy,long time){
        if(!active())return;
        target=Nav.HOME;
        lastMove=time;
        nav.move(dx,dy);
    }
    int choose(boolean menu){
        if(!active())return WAIT;
        if(menu){target=Nav.BRIDGE;return CHOSEN;}
        if(target==Nav.GALLERY)return CHOSEN;
        target=Nav.HOME;
        int tool=nav.pos-nav.favorites;
        if(tool<0)return PIN;
        switch(tool){
            case 0:target=Nav.PREFS;break;
            case 1:target=Nav.ALL;break;
            case 2:target=Nav.EDIT;break;
            case 3:return SETTINGS;
            case 4:return SHARP;
            case 5:target=Nav.DISPLAY;break;
            default:return WAIT;
        }
        return CHOSEN;
    }
    String selected(){
        if(target==Nav.BRIDGE)return "主页与开机";
        if(target==Nav.GALLERY)return "三潭印月";
        return target==Nav.HOME?"":Screen.tools[nav.pos-nav.favorites];
    }
}

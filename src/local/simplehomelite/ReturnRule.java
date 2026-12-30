package local.simplehomelite;

/** One pending transition at a time. Called on the main thread. */
final class ReturnRule {
    static final int IDLE=0, KEY=1, BOOT=2;
    static final int LIGHT_WINDOW=20000;
    private long lightDeadline;
    boolean bootPending(){return pending==BOOT;}
    boolean waiting(){return lightDeadline!=0;}
    void waitForLight(long now){
        if(bootPending()&&!waiting())lightDeadline=now+LIGHT_WINDOW;
    }
    boolean mayResume(long now){
        return bootPending()&&waiting()&&now<lightDeadline;
    }
    private boolean receivedBoot;
    private int pending;
    private long lastKey=-1;

    static int seconds(int value){
        return value==0||value==1||value==3||value==6||value==10 ? value : 6;
    }
    static int next(int value){
        switch(seconds(value)){
            case 1:return 3;
            case 3:return 6;
            case 6:return 10;
            case 10:return 0;
            default:return 1;
        }
    }
    boolean boot(boolean enabled){
        if(receivedBoot)return false;
        receivedBoot=true;
        if(!enabled||lastKey>=0)return false;
        pending=BOOT;
        return true;
    }
    boolean home(boolean enabled,String reason,long now){
        if(!enabled||!"homekey".equals(reason))return false;
        if(lastKey>=0&&now>=lastKey&&now-lastKey<660)return false;
        lightDeadline=0;lastKey=now;pending=KEY;
        return true;
    }
    void cancel(){pending=IDLE;lightDeadline=0;}
    int take(boolean keyEnabled,boolean bootEnabled,boolean screenOn){
        int kind=pending;cancel();
        if(!screenOn)return IDLE;
        if(kind==KEY&&keyEnabled)return KEY;
        if(kind==BOOT&&bootEnabled)return BOOT;
        return IDLE;
    }
}

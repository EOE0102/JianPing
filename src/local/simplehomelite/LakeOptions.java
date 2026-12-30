package local.simplehomelite;

/** Persisted choices. The timer uses only monotonic milliseconds. */
final class LakeOptions {
    static final String[] KEYS={"lake_theme","lake_idle","lake_clock_v2","lake_temp","lake_motion"};
    static final String[] LABELS={"主页背景","自动赏景","时钟与天气","气温显示","湖景动效"};
    static final String[][] NAMES={{"西湖三景","原版山色"},{"关闭","30 秒","1 分钟","3 分钟","5 分钟","10 分钟"},
        {"同时隐藏","保留 30 秒","保留 1 分钟","保留 5 分钟","始终显示","淡显常驻"},
        {"当前气温","今日最低至最高","当前与今日范围","隐藏气温"},{"流畅 · 自适应","省电 · 轻动","关闭","高帧 · 60 上限"}};
    static final String[] TIPS={"保留旧主题与应用顺序","仅简屏主页空闲时生效","从应用卡片淡出时计时","天气缺失时自动隐藏","操作时暂停，离开时停止"};
    static final int DIM_ALPHA=100, CLOCK_DIM=-2000;
    static final int[] IDLE={0,30,60,180,300,600}, CLOCK={0,30000,60000,300000,-1000,CLOCK_DIM};
    final int[] value={0,3,5,0,0};
    void read(int k,int choice){if(choice>=0&&choice<NAMES[k].length)value[k]=choice;}
    void cycle(int k,int delta){int n=NAMES[k].length;value[k]=(value[k]+n+delta)%n;}
    boolean lake(){return value[0]==0;}
    int duration(){return IDLE[value[1]]*1000;}
    int clock(){return CLOCK[value[2]];}
    int motion(boolean art){return value[4]==2?0:art&&value[4]!=1?2:1;}

    static final class Rest {
        static final int FADE=520;
        long start;
        boolean active;
        int held=-1;
        void stop(){active=false;held=-1;}
        void begin(long now){start=now;active=true;held=-1;}
        long age(long now){return active?Math.max(0,now-start):0;}
        boolean hidden(long now,LakeOptions o){return active&&o.duration()>0&&age(now)>=o.duration();}
        int opacity(long now,LakeOptions o,boolean clock){
            if(!hidden(now,o))return 255;
            return fade(age(now)-o.duration(),clock?o.clock():0);
        }
        static int fade(long elapsed,int delay){
            if(delay<0&&delay!=CLOCK_DIM)return 255;
            int target=delay==CLOCK_DIM?DIM_ALPHA:0;
            long t=elapsed-Math.max(0,delay);
            return t<=0?255:t>=FADE?target:target+(int)((255-target)*(FADE-t)/FADE);
        }
        boolean navigation(long now,LakeOptions o,int key,boolean down,boolean first){
            if(!active)return false;
            if(!down){if(held==key){held=-1;return true;}return false;}
            if(held==key&&!first){start=now;return true;}
            boolean eat=hidden(now,o);
            held=eat?key:-1;
            start=now;return eat;
        }
    }
}

package local.simplehomelite;

/** One draft at a time. Side effects and preference writes belong to Home. */
final class Choices {
    static final int BACK=0,IDLE=1,DIM=2,TEMP=3,MOTION=4,THEME=5,ICON=6,CARD=7,TINT=8,BORDER=9,HINT=10,
        STYLE=11,ZONE=12,HOURS=13,DATE=14,LUNAR=15,MOON=16,WEEK=17,SOURCE=18,SEASON=19,MODE=20,
        FIXED=21,INTERVAL=22,FAV=23,LINK=24,AUTO=25,AFIXED=26,AINTERVAL=27,AFAV=28,OPACITY=29,
        CITY=30,CELEBRATE=31,BAR=32;
    static final String[] GROUPS={"桌面外观","时间与天气","西湖与赏景","主页键与开机","帮助与诊断"};
    static final String[] SUBS={"卡片、图标、快捷栏","时钟、日期、天气城市、气温","选景、动效、彩蛋管理","设置主页与打开方式","查看状态、隐私与许可"};
    static final String[] SCENES={"三潭印月","断桥残雪","曲院风荷"};
    static final String[] KEYS={"lake_theme","lake_idle","lake_clock_v2","lake_temp","lake_motion",
        "card_theme","icon_size","card_size","card_tint","card_border","hide_hints",
        "clock_style","clock_zone","clock_hours","clock_date","clock_lunar","clock_moon","clock_week",
        "scene_source","scene_season","scene_mode","scene_fixed","scene_period","scene_favs",
        "scene_link","idle_mode","idle_fixed","idle_period","idle_favs","dim_amount"};
    static final String[] LABEL={"主页背景","闲置后赏景","赏景时钟","气温显示","湖景动效","卡片风格",
        "图标大小","卡片尺寸","底色深浅","边框","按键提示","时钟样式","主时区","时间格式","公历日期",
        "农历日期","月相","星期","景色实况","草木与飞鸟","桌面选景","固定景色","换景间隔","收藏景色",
        "自动赏景","赏景选景","固定景色","换景间隔","收藏景色","时钟淡显亮度","天气城市","彩蛋管理","快捷栏"};
    static final String[] MODES={"智能应景","顺序轮播","随机轮播","固定单景","收藏轮播"};
    static final String[] PERIOD={"30 秒","1 分钟","3 分钟","5 分钟","10 分钟","15 分钟","30 分钟","1 小时"};
    static final int[] SECONDS={30,60,180,300,600,900,1800,3600}, HINT_MS={5000,10000,20000,-1,0};
    static final String[] FAVORITES={"三潭","断桥","三潭、断桥","曲院","三潭、曲院","断桥、曲院","三景全选"};
    static final String[] SCALE={"70%","85%","100%","115%","125%"};
    static final int[] PERCENT={70,85,100,115,125};
    static final String[] YES={"开启","关闭"};
    static final String[][] TITLES={
        LakeOptions.NAMES[0],LakeOptions.NAMES[1],LakeOptions.NAMES[2],LakeOptions.NAMES[3],LakeOptions.NAMES[4],
        {"轻透卡片","墨色卡片","纯图标"},SCALE,SCALE,{"清浅","适中","浓墨"},{"无","细线","清晰"},
        {"5 秒后隐藏","10 秒后隐藏","20 秒后隐藏","常驻","隐藏"},
        ClockArt.STYLES,ClockArt.ZONES,ClockArt.HOURS,ClockArt.DATES,{"关闭","开启"},YES,YES,
        {"跟随所选城市","跟随杭州","经典景色"},{"杭州四季","所选城市","春","夏","秋","冬"},
        MODES,SCENES,PERIOD,FAVORITES,{"跟随桌面","单独设置"},MODES,SCENES,PERIOD,FAVORITES,{"25%","40%","55%","70%","85%"}
    };
    private final int[] values={0,3,5,0,0, 0,2,2,1,1,0, 0,0,0,0,0,0,0, 0,0,0,0,4,6,0,0,0,4,6,1};
    private final int[] saved=new int[KEYS.length];
    private final LakeOptions options;
    boolean independentSaved;
    int draft=-1;
    private final int[] rows=new int[24];
    int count,group;
    Choices(LakeOptions o){options=o;commit();setGroup(0);}
    int get(int k){return values[k];}
    int percent(int k){return PERCENT[get(k)];}
    int dimAlpha(){return (25+get(OPACITY)*15)*255/100;}
    boolean linked(){return get(LINK)==0;}
    boolean dirty(){return draft>=0;}
    void load(int k,int v){if(v>=0&&v<TITLES[k].length)values[k]=v;}
    void sync(){System.arraycopy(values,0,options.value,0,5);}
    void tryValue(int k,int delta){
        if(k<0||k>=KEYS.length)return;
        if(dirty()&&draft!=k)undo();
        int n=TITLES[k].length;
        values[k]=(get(k)+delta+n)%n;
        draft=get(k)==saved[k]?-1:k;
        if(k==LINK&&!independentSaved){
            System.arraycopy(linked()?saved:values,linked()?AUTO:MODE,values,AUTO,4);
        }
        sync();setGroup(group);
    }
    void undo(){System.arraycopy(saved,0,values,0,values.length);draft=-1;sync();setGroup(group);}
    void commit(){
        if(!linked())independentSaved=true;
        System.arraycopy(values,0,saved,0,values.length);draft=-1;sync();
    }
    int row(int p){return rows[Math.max(0,Math.min(count-1,p))];}
    int index(int k){for(int i=0;i<count;i++)if(rows[i]==k)return i;return 0;}
    private void add(int k){rows[count++]=k;}
    private void rotation(int base){
        add(base);int mode=get(base);
        if(mode==3)add(base+1);
        else{if(mode==4)add(base+3);add(base+2);}
    }
    void setGroup(int g){
        group=g;count=0;
        if(g==0){add(THEME);add(ICON);add(CARD);add(TINT);add(BORDER);add(HINT);add(BACK);add(BAR);}
        if(g==1){add(CITY);add(TEMP);add(STYLE);add(HOURS);add(DATE);add(WEEK);add(LUNAR);add(MOON);add(ZONE);}
        if(g==2){
            add(CELEBRATE);rotation(MODE);add(SOURCE);add(SEASON);add(MOTION);add(IDLE);
            add(DIM);if(get(DIM)==5)add(OPACITY);add(LINK);if(!linked())rotation(AUTO);
        }
    }
    String text(int k,String city){return k==CITY?city:k==CELEBRATE?"杭州图鉴与岁时":k==BAR?"显示和排序":TITLES[k][get(k)];}
}

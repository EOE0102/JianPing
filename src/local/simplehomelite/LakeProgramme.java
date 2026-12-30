package local.simplehomelite;

/** Stable ids are used by the renderer, the catalogue and the scheduled programme. */
final class LakeProgramme {
    static final int OPEN=0, ZONE=1, STRATEGY=2, PACE=3, RANGE=4, SELECT=5, GAP=6, LIMIT=7,
        SNAKE=8, MODE=9, AM=10, AM_END=11, PM=12, PM_END=13, FIRST=14, EVERY=15,
        DENSITY=16, POOLS=17, BRIDGE=18, LOTUS=19, NEAR=20, FAR=21, FISH=22, RESET=23;
    static final String[] NAMES={"打开杭州图鉴","节日与节气时区","节气与季节","景物变化节奏","剧情自动播放","节日选景","最短间隔","每日上限",
        "白蛇传","年度大戏排期","上午开始","上午结束","晚场开始","晚场结束","每天首次","循环间隔",
        "场景彩蛋","三潭印月","断桥残雪","曲院风荷","近景画舫","远处小舟","黑鱼影","恢复播放偏好"};
    static final int[] GAP_MIN={15,30,60,120}, LIMIT_N={1,2,3,5,0}, EVERY_N={1,2,3,4,6,8,12};
    static final String[] LEVEL={"关闭","稀疏","标准","活跃"}, LOCAL={"跟随全局","关闭","稀疏","标准","活跃"};
    static final String[][] TEXT={{"进入"},{"跟随桌面主时钟","杭州时间","天气所在地"},
        {"所选季节与节气","跟随杭州节气","仅应季节气"},{"全年连续渐变","每个节气一景","仅节气当天"},
        {"主页小景，赏景完整","主页与赏景都完整","仅赏景","全部关闭"},{"自动赏景临时切换","节日当天优先","保持原选景"},
        {"15 分钟","30 分钟","60 分钟","120 分钟"},{"1 次","2 次","3 次","5 次","不限"},
        {"随天气演绎","经典烟雨","全年分章"},{"分时段","操作后闲置赏景","全天定时循环","完全手动点播"},
        null,null,null,null,null,{"1 小时","2 小时","3 小时","4 小时","6 小时","8 小时","12 小时"},
        LEVEL,LOCAL,LOCAL,LOCAL,LOCAL,LOCAL,LOCAL,{"恢复"}};
    static final String[] HELP={"按景色或节日选片，全年都能看","用于节日、节气、排期和每日计次","决定节气与景色季节不一致时的表现","预览当前时节的草木与湖面",
        "关闭后仍可在图鉴里点播","手动赏景不为节目临时切景","按实际经过时间计算，中断也会等待","只计播完的自动剧情，点播不限次数",
        "全年分章在清明、端午和七夕各演一章","只在对应节日安排，错过不补播",
        "选定时段内，首次符合条件时开演","结束时刻不含在内","若每日只有一次，优先保留晚场","结束时刻不含在内","当天错过的场次不会补播","仍受最短间隔和每日上限约束",
        "湖光、风雨和日月不受此项影响","单独调整三潭印月的场景小动作","单独调整桥上与岸边的小动作","单独调整荷塘附近的小动作",
        "只影响三潭的日常近景画舫","只影响日常小舟，故事仍保留必要道具","三潭塔影下的鱼影，可在图鉴单独点播","保留时区、节气选项、本机收藏和已用次数"};
    static final int[] DEFAULTS={0,0,0,0,0,0,2,1,0,0,8,12,18,23,0,1,2,0,0,0,0,0,0,0};
    final int[] values=DEFAULTS.clone();
    int muted,starred;
    static int cap(int k){return TEXT[k]==null?(k==PM_END?25:24):TEXT[k].length;}
    int get(int k){return values[k];}
    void load(int k,int v){if(v>=0&&v<cap(k))values[k]=v;}
    void reset(){
        System.arraycopy(DEFAULTS,RANGE,values,RANGE,values.length-RANGE);
        muted=0;
    }
    boolean boat(int key){return get(key)!=1&&(muted&bit(7))==0;}
    String text(int k){return TEXT[k]==null?(values[k]<10?"0":"")+values[k]+":00":TEXT[k][values[k]];}
    int next(int k,int step,boolean city){
        int n=cap(k),i=values[k];
        for(int tries=0;tries<n;tries++){
            i=(i+n+step)%n;
            if(k==ZONE&&i==2&&!city||k==AM&&i>=get(AM_END)||k==AM_END&&(i<=get(AM)||i>get(PM))||
               k==PM&&(i<get(AM_END)||i>=get(PM_END))||k==PM_END&&i<=get(PM))continue;
            return i;
        }
        return values[k];
    }
    int density(int scene){
        int local=values[POOLS+scene];
        return get(DENSITY)==0?0:local==0?get(DENSITY):local-1;
    }
    boolean visible(int k){
        if(k>=AM&&k<=PM_END)return get(MODE)==0;
        if(k==FIRST||k==EVERY)return get(MODE)==2;
        return true;
    }
    void configure(StorySchedule s){
        s.mode=get(MODE);s.selection=get(SELECT);s.range=get(RANGE);s.snake=get(SNAKE);
        s.limit=LIMIT_N[get(LIMIT)];s.gap=GAP_MIN[get(GAP)];s.muted=muted;
        s.amStart=get(AM);s.amEnd=get(AM_END);s.pmStart=get(PM);s.pmEnd=get(PM_END);
        s.firstHour=get(FIRST);s.everyHours=EVERY_N[get(EVERY)];
    }
    boolean festivalAllowed(int id,int surface){
        return id>0&&get(RANGE)!=3&&(surface!=0||get(RANGE)!=2)&&(muted&(1<<(10+id)))==0;
    }
    static int length(int id){return id==2||id==3?22000:id==7||id==8?18000:id>=11?15000:32000;}
    static int scene(int id){return id>10?Almanac.scene(id-10):id==4?2:id==5||id==7||id==8?0:1;}
    static int bit(int id){return id==1||id==6?(1<<1)|(1<<6):1<<id;}
    static int dateOf(int story){return story==1||story==6?5:story==2?7:story==3?8:story==4?4:story==5?9:0;}
    static final String[] TITLES={"","断桥初见","端阳惊变","断桥重逢","灯下猜谜","月入三潭","烟雨借伞","一叶过塔","塔下鱼影","","",
        "白堤迎曦","归舟灯火","新岁相揖","兔灯摇谜","金钗回首","清湖人","龙舟过塔","桥心并影","三塔点灯","画舫红旗","登高回望","暖窗冬至"};
    static final String[] NOTES={"","白衣与青衣并肩而行。一点金色落在石桥上，许仙拾起金钗，桥上的人回头了。",
        "端阳的篷舟轻摇。帘角突然翻起，白影掠过水面，一把收拢的伞留在舟边。",
        "两人沿着不同方向登上断桥。在相隔一步的地方，白娘子停下，转身与许仙同行。",
        "一张谜笺在风里翻了个面。孩子把兔灯举到剪影旁，水里的两双兔耳终于合在一起。",
        "月色落到三座石塔之间。一叶小舟经过，桨痕打碎月影，波纹散去，水中又是一轮圆月。",
        "雨丝斜落，船篷靠岸。一把伞在几人之间撑开，旁人渐远，伞沿消失在桥畔。",
        "从桨尖入水到船尾离开，留意远舟怎样划过塔影。","黑鱼贴着湖面掠过，三道塔影在水波里合拢。看看能不能认出一只倒扣的香炉。","","",
        "新年的第一束光，先停在石栏边。","远处的船灯渐渐靠向归家的岸灯。","白堤相逢，拱手相让。","水榭的兔灯与一张红谜笺。",
        "春风吹过，一支金钗把几个人的脚步留在桥上。","网兜提起水草，湖水从网眼落回湖里。","几支桨一齐划开塔影，侧浪慢慢荡开。",
        "桥上两人并肩，水里的影子连在一起。","三座石塔依次亮起，暖光落入水中。","游船驶过，一小片红色在水面铺开。",
        "前面的人停脚，等身后的长者走到身旁。","暖灯亮起，一碗热气从窗边升起。"};
    static String origin(int id){
        if(id<=3||id==6||id==15||id==18)return "西湖民间传说 · 参考中国戏曲数字博物馆《白蛇传》。拾钗、分章和七夕重逢的日期是简屏改编。";
        if(id==8)return "杭州民间传说 · 鲁班兄妹以倒扣的石香炉镇住黑鱼精，三只炉脚露出水面。以塔影暗示香炉是简屏的演绎。";
        if(id==5||id==19)return "西湖十景 · 取材于三潭印月的石塔与水面灯影。小舟破月、波纹复圆为原创编排。";
        if(id==4||id==14)return "民俗演绎 · 元宵观灯、猜灯谜。水榭里这一家人与两双兔耳，是为曲院风荷创作的无声故事。";
        if(id==16)return "杭州日常 · 取材于杭州网关于西湖清湖人的报道，工作船动作经简化。";
        if(id==17)return "端午民俗 · 杭州蒋村龙舟胜会在西溪，这里借用齐桨的动作，在西湖画面中作节日演绎。";
        return "西湖生活 · 根据杭州湖岸、节令风俗与游船姿态创作的短景。人物和情节为艺术演绎。";
    }
}

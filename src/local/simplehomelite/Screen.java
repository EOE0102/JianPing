package local.simplehomelite;
final class Screen {
    interface Ink {
        void box(int x,int y,int w,int h,int radius,int argb);
        void text(String text,int x,int y,int size,int color,boolean heavy);
        float width(String text,int size,boolean heavy);
        void icon(String pkg,int x,int y,int side);
        void moon(int x,int y,MoonMark mark);
        void line(int x,int y,int x2,int y2,int thickness,int color);
    }
    static final int WHITE=0xfff9fcff,INK=0xff071c32,ICE=0xffa9e1f6,
        SUB=0xffc1d6e9,ROW=0xde203c55,DARK=0xed081d31;
    static final String[] tools={"默认桌面","全部应用","编辑常用","电视设置","夏普桌面","赏景与显示"};
    final LakeOptions options=new LakeOptions();
    final MoonMark phase=new MoonMark();
    String weather="",feedStatus="等待更新",monitor="";
    int alpha=255,clockAlpha=255;
    boolean guide;
    static final String[] actions={"主页与开机","刷新检测","后台用量","应用管理","恢复桌面选择"};
    static final String[] bridgeLabels={"主页键打开简屏","开机自动打开","开机等待时间","请求系统主页","回到夏普桌面","即时主页"};
    boolean keyOn,bootOn,listening;
    boolean instantOn,instantPanel;
    String instantDetail="";
    int bootSeconds=3;
    String lastKey="尚未收到",lastBoot="尚未收到";
    String keyDetail="",bootDetail="";
    HomeState state=HomeState.pending();
    final Ink g;
    final Shelf shelf;
    final Nav nav;
    String time="",date="",status="";
    boolean checking=false,loading=false,listed=false;

    int slot;
    String[] samples=new String[0],names=new String[0];
    Screen(Ink g,Shelf shelf,Nav nav){this.g=g;this.shelf=shelf;this.nav=nav;}
    void b(int x,int y,int w,int h,int r,int c){g.box(x,y,w,h,r,c);}
    void t(String s,int x,int y,int z,int c,boolean f){g.text(s,x,y,z,c,f);}
    void center(String s,int cx,int y,int z,int color,boolean f){t(s,cx-(int)(g.width(s,z,f)/2),y,z,color,f);}
    void right(String s,int x,int y,int z,int c){t(s,x-(int)g.width(s,z,false),y,z,c,false);}
    String fit(String s,int w,int z,boolean f){
        if(g.width(s,z,f)<=w)return s;
        int n=0;while(n<s.length()&&g.width(s.substring(0,n+1)+"…",z,f)<=w)n++;
        if(n>0 && Character.isHighSurrogate(s.charAt(n-1)))n--;
        return s.substring(0,n)+"…";
    }
    static int span(int n){return n<4?236:n==4?220:n==5?196:160;}
    static int step(int n){return span(n)+(n<5?34:23);}
    static int startX(int n){return 640-((n-1)*step(n)+span(n))/2;}
    private void card(int j,int n,boolean editor){
        boolean focus=j==nav.pos;
        int w=span(n),x=startX(n)+step(n)*j,mid=x+w/2;
        int y=editor?239:options.lake()?339:306;
        if(focus)y-=10;
        int h=editor?182:178;
        if(focus){
            b(x-8,y-8,w+16,h+16,31,0x484697bf);
            b(x-4,y-4,w+8,h+8,28,WHITE);
        }else b(x-1,y-1,w+2,h+2,25,0x60bcd8e7);
        b(x,y,w,h,24,focus?0xfff4f8fb:0xe110293e);
        int color=focus?INK:WHITE;
        if(j<shelf.pins.size()){
            String pkg=shelf.pins.get(j);
            int side=editor?70:82;
            g.icon(pkg,mid-side/2,y+25,side);
            String label=shelf.label(pkg);
            int z=n>4?22:26;
            center(fit(label,w-16,z,true),mid,y+144,z,color,true);
            if(listed&&!loading&&!shelf.keys.contains(pkg))center("未找到",mid,y+169,16,color,false);
        }else{
            g.line(mid-16,y+66,mid+16,y+66,3,color);g.line(mid,y+50,mid,y+82,3,color);
            center("添加",mid,y+144,22,color,false);
        }
        if(editor)center("0"+(j+1),mid,470,20,focus?WHITE:SUB,false);
    }
    void draw(){
        if(nav.page==Nav.HOME)drawHome();
        else if(nav.page==Nav.GALLERY){
            drawClock();
            if(guide){
                b(372,590,536,78,24,0xd8082134);
                center(nav.pos==0?"三潭印月    /    经典景色":"三潭印月    /    今日杭州",640,622,22,WHITE,true);
                center("↑ ↓  切换景色        确定  隐藏提示        返回  主页",640,651,17,SUB,false);
            }
        }
        else{
            b(0,0,1280,720,0,0xdf071827);
            if(nav.page==Nav.DISPLAY)display();
            if(nav.page==Nav.EDIT)edit();
            if(nav.page==Nav.PREFS)prefs();
            if(nav.page==Nav.BRIDGE)bridge();
            if(nav.page==Nav.PICK||nav.page==Nav.ALL)list();
            if(nav.page==Nav.CONFIRM)confirm();
        }
        if(!status.isEmpty()){
            b(80,616,1120,68,14,0xff0f344b);
            center(fit(status,1070,22,true),640,659,22,WHITE,true);
        }
    }
    private void display(){
        title("赏景与显示","三潭印月   /   1.2.2");
        t(fit("杭州天气 · "+feedStatus,1088,20,false),92,174,20,ICE,false);
        for(int i=0;i<5;i++){
            int y=202+i*76;boolean on=i==nav.pos;
            b(88,y,1104,68,15,on?WHITE:ROW);
            t(LakeOptions.LABELS[i],114,y+44,23,on?INK:WHITE,true);
            String tip=i==3? (weather.isEmpty()?"等待有效天气数据":fit(weather,451,19,false)):LakeOptions.TIPS[i];
            t(tip,346,y+43,19,on?0xff365067:SUB,false);
            center(LakeOptions.NAMES[i][options.value[i]],986,y+43,22,on?INK:ICE,true);
            if(on){t("‹",819,y+44,28,INK,true);t("›",1146,y+44,28,INK,true);}
        }
        center(monitor,640,608,18,SUB,false);
        foot("上下选择      左右或确定调整并保存      返回主页");
    }
    private void drawClock(){
        if(clockAlpha<=0)return;
        if(!time.isEmpty())t(time,84,136,80,WHITE,false);
        if(options.lake()||nav.page==Nav.GALLERY){
            if(!date.isEmpty()){
                int left=101+(int)g.width(time,80,false);
                t(date,left,132,21,WHITE,false);
                if(phase.valid)g.moon(left+(int)g.width(date,21,false)+29,124,phase);
            }
            if(!weather.isEmpty())t(fit(weather,680,25,false),90,182,25,WHITE,false);
        }else if(!date.isEmpty())t(date,94,184,24,WHITE,false);
    }
    private void drawHome(){
        drawClock();
        if(alpha==0)return;
        if(options.lake()){
            right("三潭印月",1146,94,24,WHITE);
            b(1162,68,30,34,7,0xffb44735);
            center("杭",1177,92,19,WHITE,true);
        }else right("简屏",1192,91,21,0xe5fff6ee);
        if(instantPanel){
            String hint="即时主页 · 返回关闭";
            int left=1192-(int)g.width(hint,21,false);
            b(left-24,119,11,11,6,0xff42e4c1);
            right(hint,1192,132,21,WHITE);
        }
        int n=nav.favorites;
        for(int i=0;i<n;i++)card(i,n,false);
        if(n==0)center("在「编辑常用」中添加常用应用",640,404,28,WHITE,true);
        if(nav.pos>=n){
            b(98,538,1084,87,24,0xe0091b2e);
            for(int i=0;i<6;i++){
                boolean active=nav.pos==n+i;
                int x=109+i*177;
                if(active)b(x,549,173,65,17,WHITE);
                center(tools[i],x+86,590,22,active?INK:WHITE,true);
            }
            center(n>0?"向上返回常用应用":"左右选择      确定打开",640,670,20,SUB,false);
        }else{
            b(483,602,314,55,27,0x99061e34);
            center("↑  赏景       ·       ↓  桌面选项",640,638,21,WHITE,false);
        }
    }
    void title(String heading,String r) {
        t(heading,87,101,39,WHITE,true);right(r,1192,98,22,ICE);
        b(88,128,1104,1,0,0x6684b6ce);
    }
    void foot(String s){center(s,640,660,21,SUB,false);}
    private void edit(){
        title("编辑常用","最多 6 个应用");
        t("选择位置，再选择应用。选中已有应用可交换位置。",90,182,24,SUB,false);
        for(int i=0;i<6;i++)card(i,6,true);
        center("移除只会取消固定，应用仍在电视里。",640,553,23,ICE,false);
        foot("左右选择      确定修改      返回主页");
    }
    private void prefs(){
        title("默认桌面","简屏    /    1.2.2");
        t("系统主页",92,179,21,SUB,false);
        t(fit(state.resolved,412,27,true),202,181,27,WHITE,true);
        t("首选记录",655,179,21,SUB,false);
        t(fit(state.preferred,382,24,true),773,180,24,WHITE,true);
        StringBuilder candidates=new StringBuilder("候选桌面   ");
        for(int j=0;j<state.candidates.length;j++){
            if(j!=0)candidates.append("   /   ");
            candidates.append(state.candidates[j]);
        }
        t(fit(state.candidates.length==0?"候选桌面   暂未读取":candidates.toString(),1090,20,false),92,222,20,ICE,false);
        String[] captions={
          "主页键 "+(keyOn?"已开启":"已关闭")+"      开机自动打开 "+(bootOn?"已开启":"已关闭")+"      按确定调整",
          "重新核对系统主页、首选记录和候选列表。",
          "查看应用当前占用的内存，按确定可重新采样。",
          "进入电视设置。要试停应用，请仅选「强制停止」，保留应用和数据。",
          state.canClear?"仅清除简屏自己的主页首选。操作前会再次确认。":"需确认简屏为首选且夏普桌面可用，才能恢复。"};
        for(int i=0;i<5;i++){
            boolean active=nav.pos==i;
            int y=246+74*i;
            b(88,y,1104,67,15,active?WHITE:ROW);
            int col=active?INK:WHITE;
            t(actions[i],111,y+43,23,col,true);
            t(fit(captions[i],820,19,false),313,y+42,19,active?0xff32506a:SUB,false);
            t("›",1142,y+44,29,col,false);
        }
        foot("上下选择      确定打开      返回主页");
    }
    private void toggle(int y,boolean on,boolean focus){
        int label=focus?INK:WHITE;
        right(on?"开启":"关闭",1071,y+41,21,label);
        int track=on?(focus?0xff007565:0xff27d6b2):(focus?0xff738599:0xff60768b);
        b(1087,y+17,74,34,17,track);
        b(on?1131:1091,y+21,26,26,13,on&&!focus?INK:WHITE);
    }
    private void signal(int x,String label,String time,String detail){
        t(label,x,173,20,SUB,false);
        t(fit(time,354,22,true),x+161,174,22,ICE,true);
        int z=22;
        while(z>18&&g.width(detail,z,false)>526)z--;
        t(fit(detail,526,z,false),x,217,z,WHITE,false);
    }
    private void bridge(){
        String listener=!keyOn?"主页键监听已关闭":listening?"主页键监听已就绪":"主页键监听未就绪";
        title("主页与开机",listener);
        t("1.2.2",111+(int)g.width("主页与开机",39,true),99,21,SUB,false);
        int indicator=!keyOn?SUB:listening?0xff42e4c1:0xffffc875;
        b(1163-(int)g.width(listener,22,false),82,13,13,7,indicator);
        signal(92,"上次主页键信号",lastKey,keyDetail);
        b(639,153,1,70,0,0x6684b6ce);
        signal(663,"上次开机信号",lastBoot,bootDetail);
        String[] captions={
            "收到遥控器主页键信号时，打开简屏。",
            "电视完成启动后打开一次，待机唤醒时可能不触发。",
            !bootOn?"按确定切换时长，开启「开机自动打开」后生效。":
            bootSeconds==0?"收到开机信号后立即打开。按确定切换时长。":"收到开机信号后开始计时。按确定切换时长。",
            state.ours?"系统当前已将简屏设为主页。":state.chooser?"若系统弹出选择框，请选「简屏」和「始终」。":"打开系统首选主页。自动打开简屏时可能先短暂显示夏普桌面。",
            "关闭主页键和开机自动打开，进入夏普原厂桌面。",
            keyOn?"按主页键悬浮显示简屏，按返回关闭悬浮窗口。":"需先开启「主页键打开简屏」，才会显示悬浮窗口。"
        };
        for(int i=0;i<bridgeLabels.length;i++){
            boolean focus=nav.pos==i;
            int y=232+64*i;
            int col=focus?INK:WHITE;
            b(88,y,1104,58,14,focus?WHITE:ROW);
            t(bridgeLabels[i],111,y+38,23,col,true);
            t(fit(captions[i],i<3||i==5?650:785,20,false),338,y+37,20,focus?0xff32506a:SUB,false);
            if(i<2||i==5)toggle(y-5,i==0?keyOn:i==1?bootOn:instantOn,focus);
            else if(i==2)right(bootSeconds==0?"立即":bootSeconds+" 秒",1158,y+37,23,focus?INK:ICE);
            else t("›",1142,y+39,29,col,false);
        }
        String ok=nav.pos<2||nav.pos==5?"确定切换开关":nav.pos==2?"确定切换时长":nav.pos==3?"确定打开":"确定关闭并返回夏普";
        String hints="上下选择      "+ok+"      返回上一级";
        if(instantDetail==null||instantDetail.isEmpty())foot(hints);
        else{
            t(fit(instantDetail,540,21,false),92,658,21,ICE,false);
            right(hints,1188,658,21,SUB);
        }
    }
    private void confirm(){
        title("恢复桌面选择","保留全部应用");
        t("取消简屏的默认主页设置？",107,227,32,WHITE,true);
        t("之后请按主页键。若出现选择窗口，选择夏普原厂桌面或其他桌面。",108,302,25,SUB,false);
        t("只清除简屏自己的首选项，保留布局和应用数据。",108,359,25,SUB,false);
        for(int i=0;i<2;i++){
            boolean active=nav.pos==i;int x=330+i*326;
            b(x,469,294,77,20,active?WHITE:ROW);
            center(i==0?"返回":"取消默认",x+147,518,26,active?INK:WHITE,true);
        }
        foot("左右选择      确定确认      返回取消");
    }
    private void list(){
        boolean pick=nav.page==Nav.PICK;
        title(checking?"后台核对":pick?"选择应用":"应用列表",
            nav.count()==0?"暂无记录":(nav.pos+1)+" / "+nav.count());
        String hint=checking?"按进程 PSS 合计。仅显示当前可见用量，按确定刷新，不会结束进程。":
            pick?"更改位置 "+(slot+1)+"     ·     选择应用后立即保存":"选择要打开的应用。已隐藏工厂、调试与维护工具。";
        t(hint,90,171,21,ICE,false);
        for(int i=nav.start();i<Math.min(nav.start()+6,nav.count());i++){
            int y=190+(i-nav.start())*69;
            boolean f=i==nav.pos;
            b(88,y,1104,61,13,f?WHITE:ROW);
            int col=f?INK:WHITE,col2=f?0xff365067:SUB;
            int idx=i-(pick?1:0);
            if(checking){
                t(names[i],116,y+40,24,col,true);
                right(i<samples.length?samples[i]:"读取中…",1160,y+39,22,col2);
            }else if(idx<0){
                t("取消固定",116,y+40,23,col,true);
                right("保留已安装的应用",1160,y+38,20,col2);
            }else if(idx<shelf.keys.size()){
                String p=shelf.keys.get(idx);
                g.icon(p,108,y+9,43);
                t(fit(shelf.labels.get(idx),465,22,true),170,y+39,22,col,true);
                right(fit(p,485,19,false),1158,y+37,19,col2);
            }
        }
        if(loading&&!checking&&shelf.keys.isEmpty())center("正在读取应用…",640,370,26,WHITE,false);
        else if(nav.count()==0)center("没有获取到公开应用入口",640,370,26,WHITE,false);
        foot("上下选择      左右翻页      确定"+(checking?"刷新":pick?"保存":"打开")+"      返回上一级");
    }
}

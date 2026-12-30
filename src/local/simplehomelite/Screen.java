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
    static final String[] tools=Toolbar.NAMES;
    static final int PAPER=0xffffecc8,GOLD=0xffe4c68a,PANEL=0xf6092030;
    interface Outline {void strokeBox(int x,int y,int w,int h,int r,int color,int width);}
    void outline(int x,int y,int w,int h,int r,int color,int width){
        if(g instanceof Outline)((Outline)g).strokeBox(x,y,w,h,r,color,width);
        else{
            g.line(x+r,y,x+w-r,y,width,color);g.line(x+r,y+h,x+w-r,y+h,width,color);
            g.line(x,y+r,x,y+h-r,width,color);g.line(x+w,y+r,x+w,y+h-r,width,color);
        }
    }
    final LakeOptions options=new LakeOptions();
    final Choices choices=new Choices(options);
    final ClockArt clock=new ClockArt();
    boolean drawingClock,clockReady,hints=true,offline,classicScene;
    int sceneId,homeFocus;
    String city="未设置",sceneArea="",lastSaved="",termSeal="";
    final MoonMark phase=new MoonMark();
    String weather="",feedStatus="等待更新",monitor="";
    int alpha=255,clockAlpha=255;
    boolean guide;
    static final String[] actions={"隐私与许可","刷新检测","后台用量","应用管理","恢复桌面选择"};
    static final String[] bridgeLabels={"主页键打开简屏","开机自动打开","开机等待时间","请求系统主页","关闭自动打开","即时主页"};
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
    int span(int n){return Math.min((1090-(n-1)*22)/Math.max(1,n),190*choices.percent(Choices.CARD)/100);}
    int step(int n){return span(n)+24;}
    int startX(int n){return 640-((n-1)*step(n)+span(n))/2;}
    int cardH(){return 146*choices.percent(Choices.CARD)/100;}
    int cardTop(){return 490-cardH()/2;}
    boolean drawer(){return nav.page==Nav.DISPLAY||nav.page==Nav.SETTINGS;}
    private void card(int j,int n,boolean editor){
        boolean focus=j==(drawer()?homeFocus:nav.pos);
        int w=editor?158:span(n),x=editor?106+j*182:startX(n)+step(n)*j;
        if(!editor&&drawer()){
            int count=Math.min(n,Math.max(1,687/step(n)));
            int start=Math.max(0,Math.min(n-count,homeFocus-count/2));
            if(j<start||j>=start+count)return;
            x=364-((count-1)*step(n)+w)/2+step(n)*(j-start);
        }
        int mid=x+w/2;
        int h=editor?182:cardH(),y=(editor?239:cardTop())-(focus?5:0);
        int style=editor?1:choices.get(Choices.THEME);
        int tint=choices.get(Choices.TINT),border=choices.get(Choices.BORDER);
        int r=Math.min(19,w/7);
        int opacity=(style==1?168:style==2?0:63)+tint*(style==2?0:39);
        if(focus)opacity=Math.max(94,opacity-16);
        if(opacity>0)b(x,y,w,h,r,opacity<<24|0x071c30);
        if(focus||border>0&&style!=2)
            outline(x,y,w,h,r,focus?0xfffff5de:border==1?0x60c7dce1:0xb7f3f7ff,focus?4:border);
        if(j<shelf.pins.size()){
            String pkg=shelf.pins.get(j);
            int side=editor?70:Math.min(Math.min(w-22,h-45),76*choices.percent(Choices.ICON)/100);
            int z=editor?22:Math.min(24,h/5);
            g.icon(pkg,mid-side/2,y+(h-z-side)/2-4,side);
            String label=fit(shelf.label(pkg),w-12,z,true);
            center(label,mid+1,y+h-15,z,0x99041a24,true);
            center(label,mid,y+h-17,z,focus?PAPER:WHITE,true);
        }else{
            g.line(mid-16,y+66,mid+16,y+66,3,WHITE);g.line(mid,y+50,mid,y+82,3,WHITE);
            center("添加",mid,y+144,22,WHITE,false);
        }
        if(editor)center("0"+(j+1),mid,470,20,focus?PAPER:SUB,false);
    }
    void draw(){
        if(nav.page==Nav.HOME)drawHome();
        else if(nav.page==Nav.GALLERY){
            drawClock();
            if(guide){
                b(282,572,716,94,21,0xe2082134);
                center(Choices.SCENES[sceneId]+"    /    "+(classicScene?"经典景色":fit(sceneArea,240,23,true)+"实况"),640,610,23,PAPER,true);
                center(offline?"左右换景   ·   设置天气城市后可查看实况   ·   返回主页":
                    "左右换景    上下切换经典与实况    确定隐藏提示    返回主页",640,645,19,SUB,false);
            }
        }else if(drawer()){
            drawHome();display();
        }else{
            b(0,0,1280,720,0,0xed071827);
            if(nav.page==Nav.EDIT)edit();
            if(nav.page==Nav.PREFS)prefs();
            if(nav.page==Nav.BRIDGE)bridge();
            if(nav.page==Nav.PICK||nav.page==Nav.ALL)list();
            if(nav.page==Nav.CONFIRM||nav.page==Nav.EXIT)confirm();
        }
        if(!status.isEmpty()){
            int y=nav.page==Nav.HOME&&nav.pos>=nav.favorites?312:616;
            b(80,y,1120,68,14,0xff0f344b);
            center(fit(status,1070,22,true),640,y+43,22,WHITE,true);
        }
    }
    int firstRow(){return Math.max(0,Math.min(nav.pos-3,choices.count-7));}
    private void display(){
        boolean root=nav.page==Nav.SETTINGS;
        int x=728;
        b(x,0,552,720,0,PANEL);
        b(x,0,1,720,0,0x55bdd5db);
        t(root?"简屏设置":Choices.GROUPS[choices.group],771,85,32,PAPER,true);
        right(root?"1.4.0":(nav.pos+1)+" / "+choices.count,1220,82,19,SUB);
        if(root){
            for(int i=0;i<5;i++){
                boolean active=i==nav.pos;int y=116+i*89,c=active?INK:WHITE;
                if(active)b(763,y,469,84,14,PAPER);
                glyph(i,795,y+41,c,true);
                t(Choices.GROUPS[i],827,y+35,24,c,true);
                t(Choices.SUBS[i],827,y+63,18,active?0xff345568:SUB,false);
                t("›",1194,y+50,29,c,false);
            }
        }else{
            int first=firstRow();
            for(int i=first;i<Math.min(first+7,choices.count);i++){
                int k=choices.row(i);boolean on=i==nav.pos;int y=109+67*(i-first),col=on?INK:WHITE;
                if(on)b(763,y,470,62,13,PAPER);
                t(Choices.LABEL[k],781,y+39,21,col,on);
                String value=choices.text(k,city);
                String shown=fit(value,211,20,false);
                right(shown,1187,y+39,20,on?0xff183c49:0xffb6d4d9);
                if(on){
                    if(k<Choices.CITY)t("‹",1167-(int)g.width(shown,20,false),y+40,25,INK,true);
                    t("›",1201,y+40,25,INK,true);
                }
            }
            int k=choices.row(nav.pos);
            String help=choices.dirty()?"正在预览，尚未保存":!lastSaved.isEmpty()?lastSaved:
                k==Choices.CELEBRATE?"按确定浏览故事、设置节气和演出时段":
                k==Choices.BAR?"设置下键入口和节日图鉴":
                k==Choices.CITY?(offline?"确认地点后才获取天气":feedStatus):k==Choices.SOURCE?"只改变景色，天气行仍跟随所选城市":
                k==Choices.INTERVAL||k==Choices.AINTERVAL?"每处景色的展示时长":k==Choices.IDLE?"仅在主页空闲时计时":
                k==Choices.LINK?"可让自动赏景采用独立的轮换规则":k==Choices.TEMP?(offline?"先选择天气城市，气温才会显示":feedStatus):
                k==Choices.ZONE?"两地跨日时，天气行补充当地日期":
                k==Choices.MOTION?(monitor.isEmpty()?"动效仅在桌面可见时运行":monitor):
                k==Choices.DIM?"赏景时可淡显、常驻或定时隐藏时钟":
                k==Choices.STYLE?"左右切换六种样式，日期和月相可单独设置":"";
            t(fit(help,460,18,false),773,610,18,GOLD,false);
        }
        b(770,634,452,1,0,0x5079a3b0);
        t(root?"上下选择     确定进入     返回主页":
            choices.dirty()?"左右预览      确定保存      返回撤销":
            choices.row(nav.pos)>=Choices.CITY?"确定进入      返回上一级":"左右试调      确定编辑      返回上一级",772,674,19,SUB,false);
    }
    private void drawClock(){
        if(clockAlpha<=0)return;
        drawingClock=true;
        if(clockReady)clock.draw(g,weather,clockAlpha);
        if(!termSeal.isEmpty()&&!drawer()){
            b(1116,118,76,40,8,0xc5964135);
            center(termSeal,1154,146,21,0xfffff5da,true);
        }
        else if(!time.isEmpty()){
            t(time,84,136,80,WHITE,false);t(date,94,184,24,WHITE,false);
            if(!weather.isEmpty())t(weather,90,219,24,WHITE,false);
        }
        drawingClock=false;
    }
    private void glyph(int i,int x,int y,int c,boolean group){
        if(group&&i==0||!group&&i==2){
            for(int j=0;j<3;j++){int h=y+j*8-8;g.line(x-10,h,x+10,h,2,c);b(x+(j==1?2:-7),h-3,6,6,3,c);}
        }else if(group&&i==1){
            outline(x-11,y-11,22,22,11,c,2);g.line(x,y,x,y-6,2,c);g.line(x,y,x+5,y+3,2,c);
        }else if(group&&i==2){
            g.line(x-12,y+8,x-4,y-5,2,c);g.line(x-4,y-5,x+6,y+8,2,c);g.line(x+2,y+1,x+6,y-4,2,c);
            g.line(x+6,y-4,x+13,y+8,2,c);g.line(x-12,y+8,x+13,y+8,2,c);b(x+1,y-11,5,5,3,c);
        }else if(group&&i==4){outline(x-12,y-12,24,24,12,c,2);center("?",x,y+6,17,c,true);}
        else if(i==0){
            for(int j=0;j<4;j++)outline(x-10+j%2*12,y-10+j/2*12,8,8,1,c,2);
        }else if(i==1){
            g.line(x-7,y+6,x+6,y-7,6,c);g.line(x-10,y+10,x-8,y+8,2,c);g.line(x+8,y-9,x+9,y-10,5,c);
        }else if(i==3&&!group){outline(x-11,y-9,22,15,2,c,2);g.line(x,y+6,x,y+10,2,c);g.line(x-5,y+10,x+5,y+10,2,c);}
        else if(!group&&i==Toolbar.ATLAS){
            if(nav.strip.festival){
                g.line(x-12,y+1,x-8,y-6,2,c);g.line(x-8,y-6,x,y-9,2,c);
                g.line(x,y-9,x+8,y-6,2,c);g.line(x+8,y-6,x+12,y+1,2,c);
                g.line(x-12,y+1,x+12,y+1,2,c);g.line(x,y-11,x,y+9,2,c);g.line(x,y+9,x-4,y+8,2,c);
            }else{
                outline(x-11,y-9,22,18,3,c,2);
                g.line(x,y-9,x,y+10,2,c);g.line(x-7,y-4,x-4,y-4,2,c);g.line(x+3,y-4,x+6,y-4,2,c);
            }
        }else{
            g.line(x-12,y,x,y-10,2,c);g.line(x,y-10,x+12,y,2,c);g.line(x-8,y-1,x-8,y+10,2,c);
            g.line(x+8,y-1,x+8,y+10,2,c);g.line(x-8,y+10,x+8,y+10,2,c);g.line(x,y+10,x,y+3,3,c);
        }
    }
    private void drawHome(){
        drawClock();
        if(alpha==0)return;
        if(!drawer()&&options.lake()){
            right(Choices.SCENES[sceneId],1140,94,24,WHITE);
            b(1157,67,31,34,6,0xffae4939);
            center("杭",1172,92,20,WHITE,true);
        }else if(!drawer())right("简屏",1192,91,21,0xe5fff6ee);
        if(instantPanel)right("即时主页 · 返回关闭",1190,135,19,WHITE);
        int n=nav.favorites;
        for(int i=0;i<n;i++)card(i,n,false);
        if(n==0)center(nav.strip.column(Toolbar.PINS)<0?"按 ↓ 编辑快捷栏，显示「编辑常用」":"在「编辑常用」中添加常用应用",drawer()?364:640,484,26,WHITE,true);
        if(drawer())return;
        if(nav.inBar()){
            int start=nav.strip.left(),step=nav.strip.step(),width=step*nav.strip.count+12;
            b(start-8,595,width,79,20,0xf20a2130);outline(start-8,595,width,79,20,0x50c9dfef,1);
            for(int i=0;i<nav.strip.count;i++){
                boolean active=nav.pos==n+i;
                int id=nav.strip.id(i),x=start+i*step,c=active?INK:WHITE;
                if(active)b(x,603,step-4,63,14,PAPER);
                int left=x+step/2-19-(int)g.width(tools[id],22,active)/2;
                glyph(id,left,635,c,false);
                t(tools[id],left+24,643,22,c,active);
            }
            center("↓  编辑快捷栏",640,698,18,WHITE,false);
        }else if(hints||n==0){
            b(486,610,308,48,24,0x73061e34);
            center(nav.strip.count==0?"↑  赏景    ·    ↓  编辑快捷栏":"↑  赏景     ·     ↓  快捷栏",640,642,20,WHITE,false);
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
        title("帮助与诊断","简屏    /    1.4.0");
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
          "联网说明、天气与地名来源、完整软件许可。",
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
        t(monitor.isEmpty()?"绘制帧率待采样":monitor,92,654,20,ICE,false);
        right("上下选择      确定打开      返回设置",1192,654,20,SUB);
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
        t("1.4.0",111+(int)g.width("主页与开机",39,true),99,21,SUB,false);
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
        if(nav.page==Nav.EXIT){
            title("关闭自动打开","保留全部应用");
            t("关闭主页键监听和开机自动打开？",108,240,32,WHITE,true);
            t(nav.strip.column(Toolbar.ORIGINAL)<0?"如只想暂时离开，请先在「桌面外观 → 快捷栏」显示「打开原桌面」。":
                "如只想暂时离开，请返回并在快捷栏选择「打开原桌面」。",108,311,24,SUB,false);
            for(int i=0;i<2;i++){
                boolean on=nav.pos==i;int x=330+i*326;
                b(x,469,294,77,20,on?PAPER:ROW);
                center(i==0?"取消":"确定关闭",x+147,518,26,on?INK:WHITE,true);
            }
            foot("左右选择      确定确认      返回取消");return;
        }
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

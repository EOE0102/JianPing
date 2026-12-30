package local.simplehomelite;

import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import java.util.concurrent.*;
import static local.simplehomelite.LakeProgramme.*;

/** Remote-first settings, local catalogue and full-screen replay. No remote media. */
public final class FestivalUI extends Activity {
    static boolean showAtlas(Context c){
        LakeProgramme r=new LakeProgramme();
        Stage.read(BridgeService.prefs(c),r);
        return Stage.today(c,r,System.currentTimeMillis()).festival!=0;
    }
    static void openAtlas(Activity a){a.startActivity(new Intent(a,FestivalUI.class).putExtra("atlas",true));}
    private Books view;
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        view=new Books();setContentView(view);
    }
    @Override protected void onResume(){super.onResume();view.active(true);}
    @Override protected void onPause(){view.active(false);super.onPause();}
    @Override protected void onDestroy(){
        if(view!=null)view.previews.shutdownNow();
        super.onDestroy();
    }
    @Override public void onBackPressed(){if(!view.back())finish();}
    @Override public boolean onKeyDown(int k,KeyEvent e){
        if(k==KeyEvent.KEYCODE_BACK||k==KeyEvent.KEYCODE_ESCAPE||k==KeyEvent.KEYCODE_MENU){
            if(e.getRepeatCount()==0)onBackPressed();
            return true;
        }
        boolean ok=k==23||k==66||k==160;
        if(ok||k>=19&&k<=22){
            if(!ok||e.getRepeatCount()==0)view.act(k==21?-1:k==22?1:0,k==19?-1:k==20?1:0,ok);
            return true;
        }
        return super.onKeyDown(k,e);
    }

    private static final int SETUP=0,BOOK=1,DETAIL=2,PLAY=3;
    private static final int PAPER=0xfffff5dd, INK=0xff112f39, SUB=0xffaecac9,
        AQUA=0xff84dfc8, GOLD=0xffffd99a, WHITE=0xfff3faf3, STONE=0xff1d414c;
    private static final String[] TABS={"今日","按景色","故事","年度大戏","本机收藏"};
    private static final String[] GROUP={"图鉴与节气","自动播放","年度大戏","场景彩蛋"};
    private static final int[][] ROWS={{OPEN,ZONE,STRATEGY,PACE},{RANGE,SELECT,GAP,LIMIT,RESET},
        {SNAKE,MODE,AM,AM_END,PM,PM_END,FIRST,EVERY},{DENSITY,POOLS,BRIDGE,LOTUS,NEAR,FAR,FISH}};
    private static final int[] ALL={1,6,2,3,4,5,7,8,11,12,13,14,15,16,17,18,19,20,21,22};
    private static final String[] CHAPTER={"","第一章","第二章","第三章"};
    private static final int[] TRILOGY={6,2,3};
    private final class Books extends View {
        final SharedPreferences prefs=BridgeService.prefs(FestivalUI.this);
        final int movement=prefs.getInt("lake_motion",0);
        final ThreadPoolExecutor previews=new ThreadPoolExecutor(0,1,2,TimeUnit.SECONDS,
            new ArrayBlockingQueue<Runnable>(1),new ThreadPoolExecutor.DiscardOldestPolicy());
        final LakeProgramme r=new LakeProgramme();
        final StorySchedule schedule=new StorySchedule();
        final boolean direct=getIntent().getBooleanExtra("atlas",false);
        final Place city=WeatherFeed.selected(FestivalUI.this);
        final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
        final RectF box=new RectF();
        final LakeBrush brush=new LakeBrush();
        final FramePace playback=new FramePace();
        final int[] ids=new int[32], rows=new int[16];
        final String[] actions=new String[7];
        final LinearGradient background=new LinearGradient(0,0,1280,720,0xff1b444c,0xff071926,Shader.TileMode.CLAMP);

        int page=direct?BOOK:SETUP,group,pos,tab,idx,n,rc,sceneFilter;
        int edit=-1,old,id,button,actionCount,current,chapter=-1;
        int generation,preparedId=-1,preparedScene=-1,prepKey;
        boolean running,reset,failed,caption;
        long start,captionTo,lastMinute=-1;
        String note="",date="",zone="",scheduleText="";
        Almanac day;
        Bitmap still;
        Lake lake;
        SeasonFrame art;
        float ratio=1,dx,dy;
        Books(){
            super(FestivalUI.this);
            Stage.read(prefs,r);
            schedule.restore(prefs.getString(Stage.LOG,""));r.configure(schedule);
            setFocusable(true);setFocusableInTouchMode(true);
            checkDay();rows();list();
        }
        private void checkDay(){
            long wall=System.currentTimeMillis();
            day=Stage.today(getContext(),r,wall);lastMinute=wall/60000;
            date=day.valid?(day.date/100%100)+" 月 "+(day.date%100)+" 日":"等待校时";
            zone=r.get(ZONE)==2?(city==null?"暂随主时钟":city.name):r.get(ZONE)==1?"杭州":"主时钟";
            if(day.valid)date+="   ·   "+zone+(day.termDay?"   ·   "+Almanac.TERMS[day.term]:"");
            r.configure(schedule);
            scheduleText="今日已自动播完 "+schedule.count(day)+" 次";
            if(r.get(RANGE)==3)scheduleText="自动播放已关闭";
            else if(r.get(MODE)==3)scheduleText="年度故事仅手动点播";
            else if(r.get(MODE)==1)scheduleText=prefs.getInt("lake_idle",3)==0?"闲置赏景已关，只能点播":"操作后，下次闲置赏景检查";
            else if(r.get(MODE)==2)scheduleText=r.text(FIRST)+" 起，每 "+r.text(EVERY)+" 检查";
            else if(group==2)scheduleText=r.text(AM)+" – "+r.text(AM_END)+"    /    "+r.text(PM)+" – "+r.text(PM_END);
        }
        private void rows(){
            rc=0;for(int k:ROWS[group])if(r.visible(k))rows[rc++]=k;
            pos=Math.max(0,Math.min(rc-1,pos));
        }
        private void add(int item){
            if(item<=0)return;
            for(int i=0;i<n;i++)if(ids[i]==item)return;
            ids[n++]=item;
        }
        private void list(){
            n=0;
            if(tab==0){
                add(schedule.today(day));
                for(int i=1;i<=12;i++)if(day.has(i))add(10+i);
                add(Stage.recent);
                if(day.festival==0){add(5);add(1);add(4);add(7);}
            }else if(tab==1){
                for(int x:ALL)if(scene(x)==sceneFilter)add(x);
            }else if(tab==2){ for(int x:ALL)add(x); }
            else if(tab==3){add(1);add(2);add(3);add(6);}
            else for(int x:ALL)if((r.starred&(1<<x))!=0)add(x);
            idx=Math.max(0,Math.min(idx,n-1));if(n>0)id=ids[idx];else id=0;
        }
        private int lead(){
            if(page==PLAY)return current;
            if(page!=SETUP)return id;
            int k=rows[pos];
            if(group==2)return r.get(SNAKE)==1?6:1;
            if(group==3)return 0;
            if(k==STRATEGY||k==PACE)return 0;
            int s=schedule.today(day);
            return s>0?s:day.festival>0?10+day.festival:5;
        }
        private int sceneFor(int item){
            if(page==SETUP&&group==3)return rows[pos]==BRIDGE?1:rows[pos]==LOTUS?2:0;
            if(page==SETUP&&item==0)return 2;
            return scene(item);
        }
        private void prepare(){
            if(!running)return;
            int item=lead(),sc=sceneFor(item);
            int key=page==PLAY?-1:page==SETUP?1+group+r.get(PACE)*5+r.get(STRATEGY)*15:0;
            if(preparedId==item&&preparedScene==sc&&key==prepKey&&!failed)return;
            preparedId=item;preparedScene=sc;prepKey=key;
            generation++;
            failed=false;lake=null;still=null;start=0;playback.reset();
            removeCallbacks(loader);
            postDelayed(loader,page==PLAY?0:65);
        }
        final Runnable loader=new Runnable(){public void run(){
            if(!running||isFinishing())return;
            final int token=generation,item=preparedId,sc=preparedScene;
            final boolean big=page==PLAY,action=big||page!=SETUP||group<3;
            final long wall=System.currentTimeMillis();
            final SeasonFrame f=new SeasonFrame();
            int which=prefs.getInt("scene_season",0);
            Almanac.Look look=day.look(which>=2?which-2:which==1&&city!=null&&city.lat<0?-2:-1,r.get(STRATEGY),r.get(PACE));
            f.season=look.season;f.mood=look.mood;f.term=look.term;f.termDay=look.termDay;
            f.density=r.density(sc);f.subjects(r);
            f.manual=action&&item>0&&item!=1;f.story=item>0&&item<10?item:0;f.holiday=item>=11?item-10:0;
            if(item==7||item==8){f.nearBoat=f.farBoat=true;f.density=2;f.nearRate=f.farRate=f.fishRate=0;}
            final boolean weatherStory=item==1&&city!=null&&Weather.trusted(wall);
            final Place from=weatherStory?city:Place.HANGZHOU;
            final Weather w=weatherStory?WeatherFeed.peek(wall):Weather.EMPTY;
            final boolean classic=item!=0&&item!=1&&item!=6;
            final int size=big?1280:640;
            previews.execute(new Runnable(){
                public void run(){
                    Bitmap b=null; Lake l=null;
                    try{
                        android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);
                        l=new Lake(wall,w,classic,sc,from.lat,from.lon,f.season,-1,f);
                        b=Bitmap.createBitmap(size,size*9/16,Bitmap.Config.ARGB_8888);
                        LakeBrush bg=new LakeBrush();bg.c=new Canvas(b);bg.c.scale(size/1280f,size/1280f);
                        l.still(bg);bg.c=null;b.setHasAlpha(false);
                        if(sc==0)LakeBrush.prepareBoat(getContext().getApplicationContext(),!l.day);
                    }catch(RuntimeException ignored){l=null;}catch(OutOfMemoryError ignored){l=null;}
                    final Bitmap done=b;final Lake scene= l;
                    post(new Runnable(){ public void run(){
                        if(!running||token!=generation)return;
                        failed=scene==null;still=failed?null:done;lake=scene;art=f;
                        start=SystemClock.elapsedRealtime();captionTo=start+2500;invalidate();
                    }});
                }
            });
        }};
        private void updateDay(){
            int before=day.date,selected=id;
            checkDay();
            if(before!=day.date&&page!=PLAY)preparedId=-1;
            if(page==BOOK){
                list();
                for(int i=0;i<n;i++)if(ids[i]==selected){idx=i;id=selected;break;}
            }
            prepare();invalidate();
        }
        private void active(boolean value){
            running=value;
            if(value){
                updateDay();post(tick);
            }else{
                removeCallbacks(tick);removeCallbacks(loader);previews.getQueue().clear();
                generation++;preparedId=-1;lake=null;still=null;
                if(page==PLAY){page=DETAIL;chapter=-1;}
            }
        }
        private final Runnable tick=new Runnable(){public void run(){
            if(!running)return;
            long t=SystemClock.elapsedRealtime();
            if(page==PLAY&&lake!=null&&t-start>=length(current)){
                if(chapter>=0&&chapter<2){current=TRILOGY[++chapter];prepare();}
                else exitPlay();
            }
            if(page!=PLAY&&lastMinute!=System.currentTimeMillis()/60000){
                updateDay();
            }
            if(page==PLAY&&movement!=2&&lake!=null){
                if(playback.due(t,movement))invalidate();
                postOnAnimation(this);
            }else{
                if(lake!=null&&(movement!=2||page==PLAY))invalidate();
                postDelayed(this,movement==2?1000:movement==1?200:100);
            }
        }};
        private void write(){
            r.configure(schedule);checkDay();schedule.syncDay(day);
            Stage.write(prefs,r);
            prefs.edit().putString(Stage.LOG,schedule.save()).apply();
        }
        private void changeRow(int delta){
            int k=rows[pos];if(k==OPEN||k==RESET)return;
            if(edit<0){edit=k;old=r.get(k);}
            r.values[k]=r.next(k,delta,city!=null);
            if(r.get(k)==old)edit=-1;
            rows();checkDay();note="";preparedId=-1;prepare();
        }
        private void openBook(){tab=idx=0;page=BOOK;list();prepare();}
        private boolean back(){
            note="";
            if(page==PLAY){exitPlay();return true;}
            if(page==DETAIL){page=BOOK;list();prepare();invalidate();return true;}
            if(page==BOOK){
                if(direct)return false;
                page=SETUP;prepare();invalidate();return true;
            }
            if(reset){reset=false;invalidate();return true;}
            if(edit>=0){
                r.values[edit]=old;edit=-1;checkDay();rows();preparedId=-1;prepare();
                note="已撤销";invalidate();return true;
            }
            return false;
        }
        private void exitPlay(){page=DETAIL;chapter=-1;prepare();invalidate();}
        private void play(boolean all){
            chapter=all?0:-1;current=all?TRILOGY[0]:id;
            page=PLAY;caption=true;prepare();
        }
        private void labels(){
            actionCount=0;
            actions[actionCount++]="播放";
            if(id<=3||id==6)actions[actionCount++]="从头连看";
            actions[actionCount++]=(r.starred&(1<<id))==0?"收藏":"取消收藏";
            if(id==7)actions[actionCount++]=(r.muted&bit(7))==0?"停播日常船景":"恢复日常船景";
            else actions[actionCount++]=(r.muted&bit(id))==0?"停播这段":"允许自动";
        }
        private void perform(){
            String key=actions[button];
            if(button==0||key.equals("从头连看")){play(button!=0);return;}
            if(key.contains("收藏")){
                r.starred^=1<<id;note=(r.starred&(1<<id))==0?"已从本机收藏移除":"已加入这台电视的收藏";
            }else if(id==7){
                r.muted^=bit(7);
                note=(r.muted&bit(7))==0?"已恢复船景偏好，仍遵循密度和游船设置":"已暂停三潭日常船景，保留密度设置";
            }else{
                r.muted^=bit(id);
                note=(r.muted&bit(id))==0?(id==8?"已恢复鱼影偏好，仍遵循密度设置":"跟随全局排期"):"仅手动播放，仍可随时回顾";
            }
            write();labels();
        }
        private void act(int x,int y,boolean ok){
            note="";
            if(page==PLAY){
                if(ok){caption=!(caption&&SystemClock.elapsedRealtime()<captionTo);captionTo=Long.MAX_VALUE;}
                if(x!=0&&chapter>=0){int next=chapter+x;if(next>=0&&next<=2){chapter=next;current=TRILOGY[chapter];prepare();}}
            }else if(page==DETAIL){
                if(x!=0)button=(button+x+actionCount)%actionCount;
                if(ok)perform();
            }else if(page==BOOK){
                if(x!=0){tab=(tab+x+5)%5;idx=0;list();prepare();}
                if(y!=0&&n>0){if(tab==1&&(idx+y<0||idx+y>=n)){sceneFilter=(sceneFilter+y+3)%3;idx=0;list();if(y<0)idx=n-1;}else idx=(idx+y+n)%n;list();prepare();}
                if(ok&&n>0){page=DETAIL;button=0;labels();}
            }else if(reset){
                if(ok){reset=false;r.reset();write();note="已恢复播放偏好";rows();preparedId=-1;prepare();}
            }else if(edit>=0){
                if(x!=0)changeRow(x);
                else if(ok){edit=-1;write();note="已保存";rows();prepare();}
            }else if(ok){
                int k=rows[pos];
                if(k==OPEN)openBook();
                else if(k==RESET)reset=true;
                else changeRow(1);
            }else if(y!=0){
                pos+=y;
                if(pos<0){group=(group+3)%4;pos=99;}
                else if(pos>=rc){group=(group+1)%4;pos=0;}
                rows();checkDay();prepare();
            }else if(x!=0)changeRow(x);
            invalidate();
        }
        private void box(Canvas c,float x,float y,float w,float h,float radius,int color){
            ink.setColor(color);box.set(x,y,x+w,y+h);c.drawRoundRect(box,radius,radius,ink);
        }
        private void txt(Canvas c,String s,float x,float y,float size,int color,boolean strong){
            ink.setTextSize(size);ink.setColor(color);ink.setFakeBoldText(strong);c.drawText(s,x,y,ink);
        }
        private void right(Canvas c,String s,int right,int y,int size,int color){
            ink.setTextSize(size);ink.setFakeBoldText(false);txt(c,s,right-ink.measureText(s),y,size,color,false);
        }
        private int lines(Canvas c,String s,int x,int y,int w,int z,int color){
            ink.setTextSize(z);ink.setFakeBoldText(false);ink.setColor(color);
            int i=0;
            while(i<s.length()){
                int end=Math.min(s.length(),i+Math.max(1,ink.breakText(s,i,s.length(),true,w,null)));
                c.drawText(s,i,end,x,y,ink);i=end;y+=z+10;
            }
            return y;
        }
        private void scenePanel(Canvas c,int x,int y,int width,int height,boolean big){
            c.save();c.clipRect(x,y,x+width,y+height);
            if(lake!=null&&still!=null){
                float zoom=Math.max(width/1280f,height/720f);
                c.translate(x+(width-1280*zoom)/2,y+(height-720*zoom)/2);c.scale(zoom,zoom);
                box.set(0,0,1280,720);ink.setAlpha(255);c.drawBitmap(still,null,box,ink);
                long t=SystemClock.elapsedRealtime(),passed=t-start;
                art.progress=movement==2?.55f:big?Math.min(1f,passed/(float)length(current)):(.4f+(passed%18000)/18000f)%1f;
                brush.c=c;lake.motion(brush,movement==2?12000:t,big&&movement!=1?2:1,
                        movement==2?12000:big?passed:5000,art);brush.c=null;
            }else{
                box(c,x,y,width,height,0,STONE);
                txt(c,failed?"画面暂不可用，按返回退出":"西 湖",x+45,y+height/2,23,SUB,false);
            }
            c.restore();
        }
        @Override protected void onDraw(Canvas c){
            ratio=Math.min(getWidth()/1280f,getHeight()/720f);
            dx=(getWidth()-1280*ratio)/2;dy=(getHeight()-720*ratio)/2;
            c.drawColor(0xff071926);c.save();c.translate(dx,dy);c.scale(ratio,ratio);
            ink.setShader(background);ink.setAlpha(255);c.drawRect(0,0,1280,720,ink);ink.setShader(null);
            if(page==PLAY){player(c);c.restore();return;}
            txt(c,page==SETUP?"彩蛋管理":"杭州图鉴",63,80,37,PAPER,true);
            box(c,239,48,32,35,5,0xffa84637);txt(c,"杭",245,73,21,PAPER,true);
            right(c,date,1218,76,21,SUB);
            if(page==SETUP)settings(c);
            else if(page==BOOK)book(c);
            else detail(c);
            c.restore();
        }
        private void settings(Canvas c){
            for(int i=0;i<4;i++){
                boolean focus=i==group;
                txt(c,GROUP[i],65+i*173,139,23,focus?PAPER:SUB,focus);
                if(focus)box(c,65+i*173,152,49,3,1,AQUA);
            }
            scenePanel(c,64,189,530,299,false);
            int k=rows[pos];
            txt(c,zone+"   ·   "+(group==2?"年度大戏":day.valid?Almanac.TERMS[day.term]+"时节":"西湖三景"),65,535,23,PAPER,true);
            lines(c,k==ZONE&&city==null?"未选天气地点，可用主时钟或杭州时间":HELP[k],65,576,529,20,SUB);
            txt(c,scheduleText,65,650,19,GOLD,false);
            for(int i=0;i<rc;i++){
                int row=rows[i],y=189+i*(rc>6?61:66);boolean on=pos==i;
                box(c,639,y,574,59,11,on?PAPER:0x80224450);
                txt(c,NAMES[row],660,y+38,22,on?INK:WHITE,on);
                String value=row==OPEN?"浏览故事   ›":row==RESET?"›":r.text(row);
                if(row==ZONE&&r.get(row)==2&&city==null)value="暂随主时钟";
                if(((row==NEAR||row==FAR)&&(r.muted&bit(7))!=0||row==FISH&&(r.muted&bit(8))!=0))
                    value="停播  ·  "+value;
                right(c,on&&row!=OPEN&&row!=RESET?"‹  "+value+"  ›":value,1190,y+38,20,on?INK:SUB);
            }
            txt(c,edit>=0?"左右预览     确定保存     返回撤销":!note.isEmpty()?note:"上下换项及分组     左右调整     确定进入",644,650,19,edit>=0?GOLD:SUB,false);
            if(reset){
                c.drawColor(0xbb031827);box(c,301,218,678,263,20,STONE);
                txt(c,"恢复「自然沉浸」？",352,289,30,PAPER,true);
                txt(c,"保留时区、节气选项、本机收藏和已用次数。",352,353,23,WHITE,false);
                txt(c,"确定恢复      返回取消",352,426,23,GOLD,false);
            }
        }
        private String label(int item){
            if(item==0)return "";
            if(item==7||item==8)return "场景彩蛋";
            if(item>10)return Almanac.FEST[item-10]+"  ·  节日短景";
            if(item<4||item==6)return "白蛇传   "+(item==6?"经典烟雨":CHAPTER[item]);
            return Almanac.FEST[dateOf(item)]+"  ·  完整故事";
        }
        private void book(Canvas c){
            for(int i=0;i<5;i++){
                boolean on=i==tab;
                txt(c,TABS[i],65+i*169,144,23,on?PAPER:SUB,on);
                if(on)box(c,65+i*169,156,48,3,1,AQUA);
            }
            if(n==0){
                txt(c,"还没有收藏",72,301,34,PAPER,true);
                txt(c,"打开一段故事，选择「收藏」，家人就能在这里找到它。",72,366,23,SUB,false);
                txt(c,"按左右键浏览其他栏目",72,617,22,GOLD,false);return;
            }
            scenePanel(c,66,190,643,362,false);
            txt(c,TITLES[id],66,602,31,PAPER,true);
            right(c,label(id),709,599,20,GOLD);
            txt(c,tab==1?"上下浏览三景    左右换栏目    确定查看":"左右换栏目    上下选故事    确定查看    返回",66,653,19,SUB,false);
            int first=Math.max(0,Math.min(idx-2,n-5));
            for(int i=first;i<Math.min(n,first+5);i++){
                int k=ids[i],y=190+(i-first)*86;boolean on=i==idx;
                box(c,753,y,460,77,11,on?PAPER:0x85214350);
                txt(c,TITLES[k],775,y+33,24,on?INK:WHITE,on);
                String tag=Choices.SCENES[scene(k)]+"    "+(tab==0&&k==Stage.recent?"刚才那一幕":label(k));
                txt(c,tag,775,y+61,17,on?0xff3f6063:SUB,false);
                if((r.starred&(1<<k))!=0)right(c,"已收藏",1193,y+32,17,on?INK:GOLD);
            }
            String context=tab==1?Choices.SCENES[sceneFilter]:tab==0&&day.festival==0?"此景故事":tab==3?"白蛇传 · 全年可点播":TABS[tab];
            txt(c,context,756,653,19,AQUA,false);right(c,(idx+1)+" / "+n,1210,653,18,SUB);
        }
        private void detail(Canvas c){
            scenePanel(c,65,143,565,318,false);
            txt(c,Choices.SCENES[scene(id)]+"     /     "+label(id),65,507,22,GOLD,false);
            txt(c,TITLES[id],682,194,38,PAPER,true);
            int y=lines(c,NOTES[id],683,248,515,23,WHITE);
            y=Math.max(y+28,366);txt(c,"典故与改编",683,y,21,AQUA,true);
            lines(c,origin(id),683,y+39,517,20,SUB);
            int x=66;
            for(int i=0;i<actionCount;i++){
                boolean on=button==i;int width=actions[i].length()*24+74;
                box(c,x,559,width,62,14,on?PAPER:STONE);
                txt(c,actions[i],x+37,598,23,on?INK:WHITE,on);
                x+=width+14;
            }
            txt(c,!note.isEmpty()?note:"左右选择     确定执行     返回图鉴",67,666,19,note.isEmpty()?SUB:GOLD,false);
            right(c,movement==2?"静态模式  ·  定格欣赏":"约 "+(length(id)/1000)+" 秒    ·    无声",1211,665,19,SUB);
        }
        private void player(Canvas c){
            scenePanel(c,0,0,1280,720,true);
            long now=SystemClock.elapsedRealtime();
            if(lake!=null&&movement!=2)playback.painted(now);
            if(caption&&now<captionTo&&lake!=null){
                box(c,61,555,513,100,18,0xc2082331);
                txt(c,(chapter<0?"":CHAPTER[chapter+1]+"    ")+TITLES[current],87,598,28,PAPER,true);
                txt(c,chapter<0?"确定显示或隐藏标题    返回图鉴":"左右换章    确定隐藏标题    返回图鉴",87,633,18,WHITE,false);
            }
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            if(e.getAction()!=MotionEvent.ACTION_UP)return true;
            int x=(int)((e.getX()-dx)/ratio),y=(int)((e.getY()-dy)/ratio);
            if(page==PLAY){act(0,0,true);return true;}
            if(y<103){onBackPressed();return true;}
            if(page==BOOK){
                if(y<173&&x>=60&&x<905){tab=(x-60)/169;idx=0;list();prepare();}
                else if(x>=753&&y>=190&&y<620){
                    int i=Math.max(0,Math.min(idx-2,n-5))+(y-190)/86;
                    if(i<n){idx=i;list();prepare();act(0,0,true);}
                }else if(x<730&&n>0)act(0,0,true);
            }else if(page==DETAIL&&y>=548&&y<637){
                int cur=66;
                for(int i=0;i<actionCount;i++){int w=actions[i].length()*24+74;
                    if(x>=cur&&x<cur+w){button=i;perform();break;}cur+=w+14;}
            }else if(page==SETUP){
                if(reset){
                    if(x>=331&&x<466&&y>=385&&y<=447)act(0,0,true);
                    else if(x>=477&&x<632&&y>=385&&y<=447)back();
                }
                else if(edit<0&&y<172&&x>=62&&x<754){group=(x-62)/173;pos=0;rows();checkDay();prepare();}
                else if(x>630&&y>=189&&y<189+(rc>6?61:66)*rc){
                    int i=(y-189)/(rc>6?61:66);if(edit>=0&&i!=pos)return true;pos=i;
                    if(rows[pos]==OPEN||rows[pos]==RESET||x<915)act(0,0,true);
                    else changeRow(x<1030?-1:1);
                }
            }
            invalidate();return true;
        }
    }
}

package local.simplehomelite;

import android.content.*;
import android.os.SystemClock;
import java.util.TimeZone;

/** Owned only by the visible Home surface. No alarms, background listener or viewer history. */
final class Stage {
    static final String LOG="story_schedule_v1";
    static volatile int recent;
    final LakeProgramme rules=new LakeProgramme();
    final StorySchedule schedule=new StorySchedule();
    final SeasonFrame live=new SeasonFrame();
    private final SharedPreferences p;
    private final Context app;
    private Almanac day,pendingDay;
    private long minute=Long.MIN_VALUE,visibleAt,pendingAt;
    private int story,previousScene=-1,previousHoliday;
    Stage(Context c){app=c;p=BridgeService.prefs(c);}
    static void read(SharedPreferences p,LakeProgramme r){
        for(int i=1;i<LakeProgramme.RESET;i++)r.load(i,p.getInt("annual_"+i,LakeProgramme.DEFAULTS[i]));
        r.muted=p.getInt("annual_mute",0);
        r.starred=p.getInt("annual_stars",0);
    }
    static void write(SharedPreferences p,LakeProgramme r){
        SharedPreferences.Editor e=p.edit();
        for(int i=1;i<LakeProgramme.RESET;i++)e.putInt("annual_"+i,r.get(i));
        e.putInt("annual_mute",r.muted).putInt("annual_stars",r.starred).apply();
    }
    static TimeZone zone(Context app,LakeProgramme r){
        Place pl=WeatherFeed.selected(app);
        TimeZone local=ClockArt.zone(BridgeService.prefs(app).getInt("clock_zone",0));
        return Almanac.zone(r.get(LakeProgramme.ZONE),local,pl==null?null:pl.tz);
    }
    static Almanac today(Context app,LakeProgramme r,long wall){
        return Almanac.at(Weather.trusted(wall)?wall:0,zone(app,r));
    }
    void resume(){
        read(p,rules);rules.configure(schedule);minute=Long.MIN_VALUE;
        schedule.restore(p.getString(LOG,""));
    }
    void input(boolean deliberate){
        finish(false);
        if(deliberate){schedule.homeKey();}
    }
    void away(){finish(false);schedule.away();previousHoliday=0;}
    boolean playing(){return story>0;}
    private void save(){p.edit().putString(LOG,schedule.save()).apply();}
    private void finish(boolean done){
        if(story==0)return;
        schedule.finish(done,System.currentTimeMillis(),SystemClock.elapsedRealtime());
        story=0;pendingDay=null;visibleAt=pendingAt=0;minute=Long.MIN_VALUE;live.story=0;live.progress=0;save();
    }
    boolean tick(long now){
        if(story==0)return false;
        if(visibleAt==0){
            if(now-pendingAt>7000){finish(false);return true;}
            return false;
        }
        live.progress=Math.min(1f,(now-visibleAt)/(float)LakeProgramme.length(story));
        if(live.progress>=1){finish(true);return true;}
        return false;
    }
    void shown(SeasonFrame loaded,long now){
        if(story!=0&&story==loaded.story&&visibleAt==0){
            long wall=System.currentTimeMillis();
            Almanac first=today(app,rules,wall);
            if(!first.valid||first.date!=pendingDay.date||!first.zoneId.equals(pendingDay.zoneId)){
                finish(false);
                return;
            }
            schedule.start(first,wall,now);
            visibleAt=now;recent=story;save();
        }
        if(loaded.holiday>0&&previousHoliday!=loaded.holiday){recent=10+loaded.holiday;}
        previousHoliday=loaded.holiday;
    }
    // Surface 0 = home, 1 = idle, 2 = manual panorama, -1 = preview or static art.
    int select(long wall,long elapsed,int surface,int scene,Choices choices,Place city,int fallback){
        long m=wall/60000;
        if(day==null||minute!=m){
            day=today(app,rules,wall);minute=m;
            if(day.valid&&!playing()&&surface>=0){
                String prev=schedule.save();schedule.syncDay(day);
                if(!schedule.save().equals(prev))save();
            }
        }
        int selected=choices.get(Choices.SEASON);
        int season=selected>=2?selected-2:selected==1&&city!=null&&city.lat<0?-2:-1;
        if(day.valid){
            Almanac.Look look=day.look(season,rules.get(LakeProgramme.STRATEGY),rules.get(LakeProgramme.PACE));
            live.season=look.season;live.mood=look.mood;live.term=look.term;live.termDay=look.termDay;
        }else{live.term=0;live.termDay=false;live.mood=500;live.season=fallback;}
        if(surface<0||!day.valid)finish(false);
        int fest=day.valid?day.festival:0;
        if(day.valid&&surface>=0&&surface!=2&&rules.get(LakeProgramme.SELECT)==1&&fest>0)
            scene=Almanac.scene(fest);
        if(story==0&&surface>=0&&day.valid){
            int id=schedule.poll(day,wall,elapsed,surface,scene);
            if(id>0){
                story=id;pendingAt=elapsed;visibleAt=0;live.progress=0;
                pendingDay=day;
            }
        }
        if(story!=0)scene=LakeProgramme.scene(story);
        live.story=story;
        live.holiday=surface>=0&&story==0&&rules.festivalAllowed(fest,surface)&&scene==Almanac.scene(fest)?fest:0;
        live.subjects(rules);
        live.density=rules.density(scene);
        if(scene!=previousScene){previousHoliday=0;previousScene=scene;}
        return scene;
    }
    String stamp(){
        return live.termDay&&live.term>0?Almanac.TERMS[live.term]:"";
    }
}

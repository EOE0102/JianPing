package local.simplehomelite;

public final class StoryScheduleTest {
    private static final long MINUTE=60000L;
    private static final int QINGMING=20260405, LANTERNS=20260303;
    private static void check(boolean b,String reason) {if(!b) throw new AssertionError(reason);}
    private static long at(int date,int hour,int minute) {
        return AlmanacTest.stamp(AlmanacTest.HZ,date,hour,minute);
    }
    private static Almanac day(long time){return Almanac.at(time,AlmanacTest.HZ);}
    private static int ask(StorySchedule s,long time,int surface,int scene) {
        return s.poll(day(time),time,time,surface,scene);
    }
    private static void run(StorySchedule s,long time,boolean complete) {
        s.start(day(time),time,time);
        check(ask(s,time,1,0)==0,"no stacked stories");
        s.finish(complete,time+MINUTE,time+MINUTE);
    }

    private static void windows() {
        StorySchedule s=new StorySchedule();
        long am=at(QINGMING,8,0), pm=at(QINGMING,18,0);
        check(ask(s,am-MINUTE,1,0)==0 && ask(s,pm+5*60*MINUTE,1,1)==0,"out of window");
        check(ask(s,am,0,1)==0 && ask(s,am,2,2)==0,"home and manual gallery");
        check(ask(s,am,1,0)==1,"temporary bridge in idle");
        run(s,am,true);
        check(s.count(day(am))==1,"count one");
        StorySchedule r=new StorySchedule();
        r.restore(s.save());
        check(ask(r,am+120*MINUTE,1,1)==0,"first window consumed across restart");
        check(ask(r,pm,1,1)==1,"evening window");
        run(r,pm,true);
        r.mode=2;
        check(ask(r,pm+120*MINUTE,1,1)==0,"limit shared across modes");
        check(r.count(day(pm+24*60*MINUTE))==0,"new day");
        s=new StorySchedule();s.limit=1;
        check(ask(s,am,1,1)==0 && ask(s,pm,1,1)==1,"reserve evening");
        s.range=1;
        check(ask(s,pm,0,1)==1 && ask(s,pm,0,0)==0,"home allowed in matching scene");
        s.selection=2;
        check(ask(s,pm,1,0)==0,"keep fixed");
        s.selection=1;
        check(ask(s,pm,2,0)==0 && ask(s,pm,2,1)==1,"user gallery wins over holiday");
        check(ask(s,pm,1,0)==1,"holiday priority in idle");
        s.selection=0;s.range=3;
        check(ask(s,pm,1,1)==0,"global off");
        s.range=2;s.muted=1<<1;
        check(ask(s,pm,1,1)==0,"mute");
        s.snake=1;
        check(ask(s,pm,1,1)==6 && StorySchedule.scene(6)==1,"rain version");
    }

    private static void calendarModes() {
        StorySchedule s=new StorySchedule();
        check(s.today(AlmanacTest.noon(20260619))==0 && s.today(AlmanacTest.noon(20260819))==0,
                "no chapter in default");
        s.snake=2;
        check(s.today(AlmanacTest.noon(20260619))==2 && s.today(AlmanacTest.noon(20260819))==3,
                "chapter dates");
        check(s.today(AlmanacTest.noon(20311001))==5,"two holidays");
        check(s.today(AlmanacTest.noon(20260624))==0,"deferred pearl");
        s.mode=1;
        long am=at(QINGMING,10,0);
        check(ask(s,am,1,1)==0,"no key at boot");
        s.homeKey();s.homeKey();s.homeKey();
        check(ask(s,am,0,1)==0 && ask(s,am,1,1)==1,"once per idle");
        run(s,am,false);
        check(ask(s,am+120*MINUTE,1,1)==0 && s.count(day(am))==0,"no idle loop");
        s.homeKey();s.away();
        check(ask(s,am+121*MINUTE,1,1)==0,"video and sleep cancel pending");
        s.homeKey();
        check(ask(s,am+122*MINUTE,2,1)==0 && ask(s,am+122*MINUTE,1,1)==0,"manual cancels pending");
        s.mode=2;
        check(ask(s,am+150*MINUTE,1,1)==0 && ask(s,am+240*MINUTE,1,1)==1,"skip missed slot");
        s.mode=3;
        check(ask(s,am,1,1)==0 && s.today(day(am))==1,"annual manual only");
        check(ask(s,at(20260925,18,0),1,0)==5,"manual annual does not block other stories");
        check(ask(s,0,1,1)==0,"untrusted time");
    }

    private static void countAndCooldown() {
        StorySchedule s=new StorySchedule();
        long a=at(LANTERNS,9,0);
        check(ask(s,a,1,0)==4,"lanterns");
        run(s,a,false);
        check(s.count(day(a))==0 && ask(s,a+60*MINUTE,1,0)==0,"interrupted delays but not counted");
        StorySchedule restored=new StorySchedule();
        restored.restore(s.save());
        check(ask(restored,a+60*MINUTE,1,0)==0,"cooldown across restart");
        check(ask(s,a+61*MINUTE,1,0)==4,"first eligible minute");
        run(s,a+61*MINUTE,true);
        check(ask(s,a+122*MINUTE,1,0)==4,"second show");
        run(s,a+122*MINUTE,true);
        check(ask(s,a+183*MINUTE,1,0)==0,"limit");
        Almanac preview=Almanac.at(a,java.util.TimeZone.getTimeZone("Pacific/Honolulu"));
        String before=s.save();
        check(preview.date!=LANTERNS && s.count(preview)==2 && before.equals(s.save()),"preview");
        s.syncDay(preview);
        check(s.count(preview)==2,"zone switch is not a fresh day");
        s.restore("1|20260303|oops");check(s.count(day(a))==0,"malformed");
        s.restore(null);
        long late=at(LANTERNS,23,59);
        check(ask(s,late,1,0)==4,"late show");
        run(s,late,true);
        check(s.count(day(late))==1 && s.count(day(late+2*MINUTE))==0,"charge start day");
    }

    private static void repeatedHour() {
        // In Auckland this Qingming coincides with the end of daylight saving time.
        java.util.TimeZone nz=java.util.TimeZone.getTimeZone("Pacific/Auckland");
        long t=AlmanacTest.stamp(AlmanacTest.UTC,20260404,13,0);
        Almanac one=Almanac.at(t,nz), two=Almanac.at(t+60*MINUTE,nz);
        check(one.hour==2 && two.hour==2 && one.date==two.date,"DST fixture");
        StorySchedule s=new StorySchedule();
        s.mode=2;s.limit=0;s.gap=15;
        check(s.poll(one,t,t,1,1)==1,"first 02:00");
        s.start(one,t,t);s.finish(true,t+MINUTE,t+MINUTE);
        check(s.poll(two,t+60*MINUTE,t+60*MINUTE,1,1)==0,"second 02:00 skipped");
    }

    public static void main(String[] args) {
        windows();
        calendarModes();
        countAndCooldown();
        repeatedHour();
        System.out.println("StorySchedule OK: windows, remote, cyclic, manual, cooldown, zones, restart");
    }
}

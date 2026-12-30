package local.simplehomelite;

import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

public final class AlmanacTest {
    static final TimeZone HZ=TimeZone.getTimeZone("Asia/Shanghai");
    static final TimeZone TOKYO=TimeZone.getTimeZone("Asia/Tokyo");
    static final TimeZone UTC=TimeZone.getTimeZone("UTC");

    static long stamp(TimeZone tz,int ymd,int hour,int minute) {
        Calendar cal=Calendar.getInstance(tz,Locale.US);
        cal.clear();
        cal.set(ymd/10000,ymd/100%100-1,ymd%100,hour,minute);
        return cal.getTimeInMillis();
    }

    static Almanac noon(int ymd) {
        return Almanac.at(stamp(HZ,ymd,12,0),HZ);
    }

    private static void check(boolean b,String reason) {
        if (!b) throw new AssertionError(reason);
    }

    private static void ephemeris() {
        // Rounded Tokyo times for all crossings were checked against the 2026 NAOJ table:
        // https://eco.mtk.nao.ac.jp/koyomi/yoko/2026/rekiyou262.html
        int[] tokyo={1051723,1201045,2040502,2190052,3052259,3202346,4050340,4201039,
                5052049,5210937,6060048,6211725,7071057,7230413,8072043,8231119,
                9072341,9230905,10081529,10231838,11071852,11221623,12071153,12220550};
        for (int i=0;i<24;i++) {
            long utc=SolarCrossings.utc((2026-SolarCrossings.FIRST)*24+i);
            Almanac d=Almanac.at(utc+30000,TOKYO);
            int mmddhhmm=(d.date%10000)*10000+d.hour*100+d.minute;
            check(mmddhhmm==tokyo[i],"Tokyo minute at "+i+": "+mmddhhmm);
        }
        long boundary=stamp(HZ,20260218,12,0);
        Almanac rain=Almanac.at(boundary,HZ), previous=Almanac.at(boundary,TOKYO);
        check(rain.termDay && rain.term==4 && !previous.termDay && previous.term==3,"rain date");
        check(Almanac.at(stamp(TOKYO,20260219,0,0),TOKYO).termDay,"all of Feb 19");
        check(noon(20260405).has(5) && noon(20260405).term==7,"Qingming in China");
        check(Almanac.at(stamp(UTC,20260404,1,0),UTC).has(5),"Qingming UTC");
        check(Almanac.at(stamp(HZ,20261222,1,0),HZ).has(12),"winter solstice");
        for (TimeZone zone : new TimeZone[]{HZ,TimeZone.getTimeZone("Pacific/Kiritimati"),
                TimeZone.getTimeZone("America/St_Johns")}) {
            long last=0;
            for (int y=2000;y<=2100;y++) {
                for (int i=0;i<24;i++) {
                    long time=SolarCrossings.utc((y-SolarCrossings.FIRST)*24+i);
                    Almanac d=Almanac.at(time,zone);
                    check(d.termDay && d.term==i+1 && d.date/10000==y,"coverage "+y+" / "+i);
                    check(d.season>=0 && d.season<4 && d.mood>=0 && d.mood<1000,"range");
                    check(last==0 || time-last>14L*86400000 && time-last<16L*86400000,"gap");
                    last=time;
                }
            }
        }
    }

    private static void holidays() {
        int[] festivalDates={20260101,20260216,20260217,20260303,20260405,20260501,20260619,
                20260819,20260925,20261001,20261018,20261222};
        int[] scenes={1,0,1,2,1,0,0,1,0,0,1,2};
        for (int i=0;i<12;i++) {
            Almanac d=noon(festivalDates[i]);
            check(d.has(i+1) && d.festival==i+1,"festival "+i);
            check(Almanac.scene(d.festival)==scenes[i],"scene "+i);
        }
        check(noon(20250128).has(2) && noon(20240209).has(2),"29th and 30th lunar eve");
        check(!noon(20060830).has(8),"do not repeat Qixi on leap seventh month");
        check(noon(20311001).has(9) && noon(20311001).festival==10,"double holiday");
        check(Almanac.at(stamp(HZ,20311001,20,0),HZ).festival==9,"moon at night");
        check(!Almanac.at(0,HZ).valid && noon(20000101).term==24,"clock boundary");
        check(!noon(19991231).valid && !noon(21010101).valid && noon(21001231).valid,"range");
        check(Almanac.zone(2,TOKYO,null).equals(TOKYO),"city missing");
        check(Almanac.zone(0,HZ,TOKYO).equals(HZ) && Almanac.zone(2,HZ,TOKYO).equals(TOKYO),"zones");
    }

    private static void foliage() {
        Almanac d=noon(20261222), later=noon(20261223);
        for(int strategy=0;strategy<3;strategy++) for(int pace=0;pace<3;pace++){
            Almanac.Look l=d.look(1,strategy,pace);
            check(l.season==(strategy==1?3:1),"season strategy");
            check(l.termDay==(strategy!=2),"winter badge on fixed summer");
            check(later.look(1,strategy,pace).term==(strategy==2||pace==2?0:24),"pace");
        }
        check(d.look(-2,0,0).season==1,"southern summer");
        check(d.look(-1,0,0).season==3,"Hangzhou winter");
        check(d.mood<later.mood && d.look(-1,0,1).mood==later.look(-1,0,1).mood,"interpolation");
    }

    public static void main(String[] args) {
        ephemeris();
        holidays();
        foliage();
        System.out.println("Almanac OK: 24 Tokyo minute checks, 101 years x 3 zones, 12 holidays, 9 looks");
    }
}

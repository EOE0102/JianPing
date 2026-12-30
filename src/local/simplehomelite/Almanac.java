package local.simplehomelite;

import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

/**
 * One civil minute for the festival clock. Callers pass 0 until wall time is trusted.
 * The instant of a solar crossing is converted with the offset at that instant, not
 * the present offset. The entire local date carries the term, including before noon.
 */
final class Almanac {
    static final String[] FEST = {"","元旦","除夕","春节","元宵","清明","劳动节","端午",
            "七夕","中秋","国庆节","重阳","冬至"};
    static final String[] TERMS = {"","小寒","大寒","立春","雨水","惊蛰","春分","清明","谷雨",
            "立夏","小满","芒种","夏至","小暑","大暑","立秋","处暑","白露","秋分",
            "寒露","霜降","立冬","小雪","大雪","冬至"};
    private static final int[] SCENES = {-1,1,0,1,2,1,0,0,1,0,0,1,2};
    private static final String[] LUNAR = {"","","","正月初一","正月十五","","","五月初五",
            "七月初七","八月十五","","九月初九"};
    private static final TimeZone HANGZHOU=TimeZone.getTimeZone("Asia/Shanghai");
    private static final long DAY=86400000L;
    final boolean valid,termDay;
    final int date,hour,minute,mask,festival,term,season,mood;
    final String zoneId;
    private final int step;
    private static final Almanac UNKNOWN = new Almanac();
    private static Almanac cached;
    private static long cachedMinute;
    private static int cachedOffset;

    static TimeZone zone(int choice, TimeZone clock, TimeZone city) {
        if (choice==1) return (TimeZone) HANGZHOU.clone();
        if (choice==2 && city!=null) return city;
        return clock!=null?clock:TimeZone.getDefault();
    }

    static synchronized Almanac at(long wallMs, TimeZone zone) {
        if (wallMs<=0) return UNKNOWN;
        if (zone==null) zone=TimeZone.getDefault();
        int offset=zone.getOffset(wallMs);
        if (cached!=null && cachedMinute==wallMs/60000L && cachedOffset==offset
                && cached.zoneId.equals(zone.getID())) return cached;
        Calendar c=Calendar.getInstance(zone,Locale.US);
        c.setTimeInMillis(wallMs);
        int year=c.get(Calendar.YEAR);
        if (year<2000 || year>2100) return UNKNOWN;
        cached=new Almanac(c,wallMs,zone);
        cachedMinute=wallMs/60000L;
        cachedOffset=offset;
        return cached;
    }

    private Almanac() {
        valid=termDay=false;
        date=hour=minute=mask=festival=term=step=0;
        season=1;
        mood=500;
        zoneId="";
    }

    private static long crossingDay(int index, TimeZone zone) {
        long time=SolarCrossings.utc(index);
        return (time+zone.getOffset(time))/DAY;
    }

    private Almanac(Calendar c, long wall, TimeZone zone) {
        valid=true;
        zoneId=zone.getID();
        int y=c.get(Calendar.YEAR), m=c.get(Calendar.MONTH)+1, day=c.get(Calendar.DAY_OF_MONTH);
        date=y*10000+m*100+day;
        hour=c.get(Calendar.HOUR_OF_DAY);
        minute=c.get(Calendar.MINUTE);
        long localDay=(wall+zone.getOffset(wall))/DAY;
        // At most two crossings per calendar month, plus last December's winter solstice.
        int i=(y-SolarCrossings.FIRST)*24+2*m-1;
        while (crossingDay(i,zone)>localDay) i--;
        long first=crossingDay(i,zone), next=crossingDay(i+1,zone);
        term=i%24+1;
        termDay=localDay==first;
        int phase=(term+21)%24; // Lichun is the first spring step.
        season=phase/6;
        step=phase%6;
        mood=(int)((step*1000+(localDay-first)*1000/(next-first))/6);

        int f=0;
        if (m==1 && day==1) f|=1<<1;
        if (m==5 && day==1) f|=1<<6;
        if (m==10 && day==1) f|=1<<10;
        if (termDay && term==7) f|=1<<5;
        if (termDay && term==24) f|=1<<12;
        String lunar=Lunar.date(y,m,day);
        for (int k=3;k<LUNAR.length;k++)
            if (LUNAR[k].length()!=0 && LUNAR[k].equals(lunar)) f|=1<<k;
        // Lunar new year's eve can be either the 29th or 30th of the month.
        if (m<=2) {
            c.add(Calendar.DAY_OF_MONTH,1);
            if (LUNAR[3].equals(Lunar.date(c.get(Calendar.YEAR),c.get(Calendar.MONTH)+1,
                                         c.get(Calendar.DAY_OF_MONTH)))) f|=1<<2;
        }
        mask=f;
        // On overlapping National Day and Mid-Autumn show flags by day and lanterns at night.
        festival=f==0?0:has(10)&&has(9)&&hour>=6&&hour<18?10:Integer.numberOfTrailingZeros(f);
    }

    boolean has(int id) {return id>0 && id<FEST.length && (mask&(1<<id))!=0;}
    static int scene(int id) {return id>0 && id<SCENES.length?SCENES[id]:-1;}

    static final class Look {
        final int season,mood,term;
        final boolean termDay;
        private Look(int season,int mood,int term,boolean day) {
            this.season=season;
            this.mood=mood;
            this.term=term;
            this.termDay=day;
        }
    }

    // selection = -1 natural north, -2 southern hemisphere, or fixed 0..3.
    // strategy = keep selected + badge, use West Lake calendar, or only matching terms.
    // pace = interpolate by day, one state per term, or only on the date of the crossing.
    Look look(int selection,int strategy,int pace) {
        int chosen=selection>=0 && selection<=3?selection:selection==-2?(season+2)%4:season;
        if (!valid) return new Look(chosen,500,0,false);
        if (strategy==1) chosen=season;
        boolean mismatch=chosen!=season;
        boolean hidden=(strategy==2 && mismatch) || (pace==2 && !termDay);
        int detail=pace==1?step*1000/6:mood;
        if (hidden) detail=500;
        return new Look(chosen,detail,hidden?0:term,termDay && !hidden);
    }
}

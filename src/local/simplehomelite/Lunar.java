package local.simplehomelite;

/** Offline conversion of a Gregorian civil date, independent of UTC offset and DST. */
final class Lunar {
    private Lunar(){}
    // Lunar years from 2000. Bits 0..12 in chronological order: 1 for 30 days, 0 for 29.
    // Upper bits name the month repeated, or zero. Derived from civil month lengths using
    // System.Globalization.ChineseLunisolarCalendar.GetDaysInMonth and GetLeapMonth - 1.
    // Anchor: Gregorian 2000-02-05 = lunar 2000-01-01.
    private static final int[] YEARS={
        0x00693, 0x0952b, 0x0052b, 0x00a5b, 0x0555a, 0x0056a, 0x0fb55, 0x00ba4, 0x00b49, 0x0ba93,
        0x00a95, 0x0052d, 0x08aad, 0x00ab5, 0x135aa, 0x005d2, 0x00da5, 0x0dd4a, 0x00d4a, 0x00c95,
        0x0952e, 0x00556, 0x00ab5, 0x055b2, 0x006d2, 0x0cea5, 0x00725, 0x0064b, 0x0ac97, 0x00cab,
        0x0055a, 0x06ad6, 0x00b69, 0x17752, 0x00b52, 0x00b25, 0x0da4b, 0x00a4b, 0x004ab, 0x0a55b,
        0x005ad, 0x00b6a, 0x05b52, 0x00d92, 0x0fd25, 0x00d25, 0x00a55, 0x0b4ad, 0x004b6, 0x005b5,
        0x06daa, 0x00ec9, 0x11e92, 0x00e92, 0x00d26, 0x0ca56, 0x00a57, 0x004d6, 0x086d5, 0x00755,
        0x00749, 0x06e93, 0x00693, 0x0f52b, 0x0052b, 0x00a5b, 0x0b55a, 0x0056a, 0x00b65, 0x0974a,
        0x00b4a, 0x11a95, 0x00a95, 0x0052d, 0x0caad, 0x00ab5, 0x005aa, 0x08ba5, 0x00da5, 0x00d4a,
        0x07c95, 0x00c96, 0x0f94e, 0x00556, 0x00ab5, 0x0b5b2, 0x006d2, 0x00ea5, 0x08e4a, 0x0068b,
        0x10c97, 0x004ab, 0x0055b, 0x0cad6, 0x00b6a, 0x00752, 0x09725, 0x00b45, 0x00a8b, 0x0549b,
        0x004ab
    };
    private static final int[] START={0,31,59,90,120,151,181,212,243,273,304,334,365};
    private static final String[] MONTH={"","正","二","三","四","五","六","七","八","九","十","十一","腊"};
    private static String day(int n){
        if(n==10)return "初十";
        if(n==20)return "二十";
        if(n==30)return "三十";
        return (n<10?"初":n<20?"十":"廿")+"〇一二三四五六七八九".charAt(n%10);
    }
    static String date(int year,int month,int day){
        if(year<2000||year>2100||month<1||month>12)return "";
        boolean leap=year%4==0&&year!=2100;
        if(day<1||day>START[month]-START[month-1]+(leap&&month==2?1:0))return "";
        int y=year-2000;
        int days=y*365+(y+3)/4+START[month-1]+(month>2&&leap?1:0)+day-1-35;
        if(days<0)return "";
        for(int info:YEARS){
            int duplicate=info>>>13,count=duplicate==0?12:13;
            int length=count*29+Integer.bitCount(info&8191);
            if(days>=length){days-=length;continue;}
            for(int i=0;i<count;i++){
                int span=29+((info>>>i)&1);
                if(days<span){
                    int m=duplicate!=0&&i>=duplicate?i:i+1;
                    return (duplicate!=0&&i==duplicate?"闰":"")+MONTH[m]+"月"+day(days+1);
                }
                days-=span;
            }
        }
        return "";
    }
}

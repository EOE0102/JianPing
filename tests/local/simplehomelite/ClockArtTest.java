package local.simplehomelite;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.TimeZone;

public final class ClockArtTest implements Screen.Ink {
    private int calls,moons,phase;
    private final StringBuilder labels=new StringBuilder();

    private static void check(boolean ok,String message){
        if(!ok)throw new AssertionError(message);
    }
    private void bounds(int x,int y){
        check(x>=78&&x<=915&&y>=35&&y<=215,"Out of clock bounds "+x+", "+y);
        calls++;
    }
    @Override public void box(int x,int y,int w,int h,int r,int color){
        bounds(x,y);bounds(x+w,y+h);
    }
    @Override public void line(int x,int y,int x2,int y2,int thickness,int color){
        bounds(x,y);bounds(x2,y2);
    }
    @Override public float width(String s,int size,boolean bold){
        float w=0;
        for(int i=0;i<s.length();i++)w+=s.charAt(i)<128?.66f:1;
        return w*size;
    }
    @Override public void text(String s,int x,int y,int size,int color,boolean heavy){
        bounds(x,y-(int)(size*.85));bounds(x+(int)width(s,size,heavy),y+size/4);
        if((color>>>24)==255)labels.append(s);
    }
    @Override public void icon(String name,int x,int y,int side){throw new AssertionError(name);}
    @Override public void moon(int x,int y,MoonMark mark){
        check(mark.valid,"Invalid phase rendered");
        bounds(x-14,y-14);bounds(x+14,y+14);
        moons++;phase=mark.step;
    }
    private String paint(ClockArt art,String weather,int alpha){
        calls=moons=0;phase=-1;labels.setLength(0);
        art.draw(this,weather,alpha);
        return labels.toString();
    }
    private static long utc(int month,int day,int hour,int minute){
        Calendar c=new GregorianCalendar(TimeZone.getTimeZone("UTC"),Locale.US);
        c.clear();c.set(2026,month-1,day,hour,minute);
        return c.getTimeInMillis();
    }
    private static void lunar(int y,int m,int d,String expected){
        String value=Lunar.date(y,m,d);
        check(value.equals(expected),y+"-"+m+"-"+d+" got "+value+", expected "+expected);
    }
    private static void calendar(){
        // Hong Kong Observatory civil tables, https://www.hko.gov.hk/sc/gts/time/conversion.htm
        lunar(2000,2,5,"正月初一");
        lunar(2024,2,29,"正月二十");
        lunar(2024,9,17,"八月十五");
        lunar(2025,7,24,"六月三十");
        lunar(2025,7,25,"闰六月初一");
        lunar(2025,8,22,"闰六月廿九");
        lunar(2025,8,23,"七月初一");
        lunar(2026,2,16,"腊月廿九");
        lunar(2026,2,17,"正月初一");
        lunar(2033,12,22,"闰十一月初一");
        lunar(2026,2,29,"");lunar(2100,2,29,"");lunar(2101,1,1,"");
    }
    private void instants(ClockArt art){
        // USNO UTC quarter phases, https://aa.usno.navy.mil/calculated/moon/phases?year=2026
        long[] utcPhases={utc(1,18,19,52),utc(1,26,4,47),utc(2,1,22,9),utc(2,9,12,43)};
        for(int i=0;i<4;i++){
            art.update(utcPhases[i],1,1,0,0,false,true);
            paint(art,"",255);
            int diff=Math.abs(phase-180*i);
            check(moons==1&&Math.min(diff,720-diff)<=2,"Moon "+i+" step "+phase);
        }
        long crossing=utc(2,16,16,0);
        art.update(crossing,3,1,1,2,true,true);
        String east=paint(art,"",255);
        check(east.contains("12:00上午2026-02-17")&&east.contains("周二")&&east.contains("农历正月初一"),east);
        int sameInstant=phase;
        art.update(crossing,3,14,0,2,true,true);
        String west=paint(art,"",255);
        check(west.contains("08:002026-02-16")&&west.contains("周一")&&west.contains("农历腊月廿九"),west);
        check(phase==sameInstant,"Zone affected moon phase");
        TimeZone original=TimeZone.getDefault();
        try{
            TimeZone.setDefault(ClockArt.zone(13));
            art.update(utc(3,8,6,59),3,0,0,3,false,false);
            check(paint(art,"",255).startsWith("01:59"),"Before DST jump");
            art.update(utc(3,8,7,0),3,0,0,3,false,false);
            check(paint(art,"",255).startsWith("03:00"),"After DST jump");
            TimeZone.setDefault(ClockArt.zone(3));
            art.update(utc(3,8,7,0),3,0,1,3,false,false);
            check(paint(art,"",255).startsWith("4:00下午"),"System zone refresh");
        }finally{TimeZone.setDefault(original);}
    }
    private void layouts(ClockArt art){
        String longCity="呼和浩特市新城区呼和浩特市新城区呼和浩特市新城区呼和浩特市新城区呼和浩特市新城区 12月30日 中到大雪 -12°C 低-18° 高-6°";
        for(int style=0;style<6;style++)for(int date=0;date<4;date++)for(int flags=0;flags<16;flags++){
            art.showWeekday=(flags&1)!=0;
            art.update(utc(12,31,15,59),style,1,flags>>3,date,(flags&2)!=0,(flags&4)!=0);
            String drawn=paint(art,longCity,100);
            check(drawn.endsWith("高-6°")&&drawn.contains("…"),"Long forecast "+drawn);
            check(moons==((flags>>2)&1),"Moon switch "+style);
            if((flags&1)==0)check(!drawn.contains("周"),"Weekday switch");
            if((flags&2)==0)check(!drawn.contains("农历"),"Lunar switch");
            paint(art,null,0);check(calls==0,"Hidden clock");
            art.update(0,style,1,0,0,true,true);
            paint(art,longCity,255);check(calls==0,"Pre-sync clock");
        }
    }
    public static void main(String[] args){
        ClockArt art=new ClockArt();
        ClockArtTest test=new ClockArtTest();
        calendar();test.instants(art);test.layouts(art);
        System.out.println("ClockArtTest PASS: lunar leap months, 4 USNO instants, civil day/DST, 384 settings combinations");
    }
}

package local.simplehomelite;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.TimeZone;

/** Shared by Home and Gallery. The host applies clockAlpha once to all Ink calls. */
final class ClockArt {
    static final String[] STYLES={"宋韵小印","月映平湖","金桂时盘","原版并排","日期在上","大号时间"};
    static final String[] HOURS={"24 小时","12 小时"};
    static final String[] DATES={"中文月日","月 / 日","年-月-日","隐藏日期"};
    static final String[] ZONES={"跟随系统","北京","新加坡","东京","首尔","香港","台北","曼谷","新德里",
        "迪拜","悉尼","伦敦","巴黎","纽约","洛杉矶","协调世界时"};
    private static final String[] IDS={"","Asia/Shanghai","Asia/Singapore","Asia/Tokyo","Asia/Seoul",
        "Asia/Hong_Kong","Asia/Taipei","Asia/Bangkok","Asia/Kolkata","Asia/Dubai","Australia/Sydney",
        "Europe/London","Europe/Paris","America/New_York","America/Los_Angeles","UTC"};
    static TimeZone zone(int index){
        return index>0&&index<IDS.length?TimeZone.getTimeZone(IDS[index]):TimeZone.getDefault();
    }

    private static final int PAPER=0xfffff8e8, GOLD=0xffffd990, LIGHT=0xfff8fdff, SHADOW=0x660a1c32;
    private final GregorianCalendar local=new GregorianCalendar(Locale.US);
    private final MoonMark phase=new MoonMark();
    boolean showWeekday=true;
    private boolean valid;
    private int style,hour,minute,format;
    private String hh,mm,time,period,week,weekdayGlyph,date,lunar,fullDate,secondRow,year,month,day;
    private String[] script,extraDay,almanac,lunarDay;
    private static final String[] LUNAR_CAPTION={"农","历"};
    private boolean wideDial;
    private String cachedWeather,weatherLine;
    private int weatherSize;

    private static String pair(int n){return n<10?"0"+n:Integer.toString(n);}
    private static String han(int n){
        String units="〇一二三四五六七八九";
        if(n<10)return units.substring(n,n+1);
        return (n<20?"":han(n/10))+"十"+(n%10==0?"":han(n%10));
    }
    private static String[] column(String value){
        String[] glyphs=new String[value.length()];
        for(int i=0;i<value.length();i++)glyphs[i]=value.substring(i,i+1);
        return glyphs;
    }
    private static String join(String a,String b){return a.isEmpty()?b:b.isEmpty()?a:a+"  "+b;}

    /** Refresh on minute, settings, time or system zone changes, outside the paint loop. */
    void update(long wall,int style,int zone,int hours,int dateFormat,boolean lunar,boolean moon){
        valid=Weather.trusted(wall);
        phase.valid=false;
        if(!valid)return;
        if(moon)phase.update(wall);
        cachedWeather=null;
        this.style=style<0||style>=STYLES.length?0:style;
        format=dateFormat<0||dateFormat>=DATES.length?0:dateFormat;
        local.setTimeZone(zone(zone));
        local.setTimeInMillis(wall);
        hour=local.get(Calendar.HOUR_OF_DAY);
        minute=local.get(Calendar.MINUTE);
        hh=hours==1?Integer.toString(hour%12==0?12:hour%12):pair(hour);
        mm=pair(minute);
        time=hh+":"+mm;
        period=hours==1?(hour<12?"上午":"下午"):"";
        int y=local.get(Calendar.YEAR),m=local.get(Calendar.MONTH)+1,d=local.get(Calendar.DAY_OF_MONTH);
        year=Integer.toString(y);month=pair(m);day=pair(d);
        weekdayGlyph=String.valueOf("日一二三四五六".charAt(local.get(Calendar.DAY_OF_WEEK)-1));
        week=showWeekday?"周"+weekdayGlyph:"";
        date=format==0?m+" 月 "+d+" 日":format==1?month+" / "+day:format==2?year+"-"+month+"-"+day:"";
        String value=lunar?Lunar.date(y,m,d):"";
        this.lunar=value.isEmpty()?"":"农历"+value;
        secondRow=join(week,this.lunar);
        fullDate=join(date,secondRow);
        if(this.style==0){
            String civil=han(m)+"月"+han(d);
            boolean split=civil.length()>4;
            script=column(split?han(m)+"月":civil);
            extraDay=column(split?han(d)+"日":"");
            split=value.length()>4;
            almanac=column(split?value.substring(0,value.length()-2):value);
            lunarDay=column(split?value.substring(value.length()-2):"");
        }
    }

    private static int width(Screen.Ink g,String s,int size){return (int)Math.ceil(g.width(s,size,false));}
    private static void text(Screen.Ink g,String s,int x,int y,int size,int color){
        if(s.isEmpty())return;
        g.text(s,x+1,y+2,size,SHADOW,false);
        g.text(s,x,y,size,color,false);
    }
    private static void middle(Screen.Ink g,String s,int cx,int y,int size,int color){
        text(g,s,cx-width(g,s,size)/2,y,size,color);
    }
    private static void vertical(Screen.Ink g,String[] chars,int x,int center,int color){
        int size=19, step=22;
        int y=center-(chars.length-1)*step/2+size*3/8;
        for(String c:chars){middle(g,c,x,y,size,color);y+=step;}
    }
    private static void diamond(Screen.Ink g,int x,int y,int size){
        for(int i=0;i<size;i++)g.line(x-i,y-size+1+i,x-i,y+size-1-i,2,GOLD);
        for(int i=1;i<size;i++)g.line(x+i,y-size+1+i,x+i,y+size-1-i,2,GOLD);
    }
    private int prefix(Screen.Ink g){
        if(period.isEmpty())return 90;
        text(g,hour<12?"上":"下",90,92,18,PAPER);
        text(g,"午",90,115,18,PAPER);
        return 118;
    }
    private void scroll(Screen.Ink g){
        int x=prefix(g);
        text(g,hh,x,129,92,PAPER);
        x+=width(g,hh,92)+9;
        diamond(g,x,83,5);diamond(g,x,111,5);
        x+=10;
        text(g,mm,x,129,92,PAPER);
        x+=width(g,mm,92)+18;
        if(fullDate.isEmpty()&&!phase.valid)return;
        g.line(x,58,x,112,1,GOLD);
        g.line(x,119,x,128,1,GOLD);
        g.box(x-2,132,5,5,3,0xffe78d66);
        x+=16;
        if(format==0){
            vertical(g,script,x+10,96,PAPER);
            if(extraDay.length>0){x+=22;vertical(g,extraDay,x+10,96,PAPER);}
            x+=34;
        }else if(format!=3){
            int center=x+(format==2?24:15);
            if(format==2)middle(g,year,center,72,19,PAPER);
            middle(g,month,center,format==2?101:91,25,PAPER);
            middle(g,day,center,format==2?130:121,25,PAPER);
            x+=format==2?62:43;
        }
        if(almanac.length!=0){
            if(date.isEmpty()){vertical(g,LUNAR_CAPTION,x+10,96,GOLD);x+=23;}
            vertical(g,almanac,x+10,96,GOLD);
            if(lunarDay.length>0){x+=22;vertical(g,lunarDay,x+10,96,GOLD);}
            x+=35;
        }
        if(phase.valid)g.moon(x+14,week.isEmpty()?96:67,phase);
        if(week.isEmpty())return;
        int top=phase.valid?87:70;
        g.box(x-1,top-1,30,53,4,0xffe49270);
        g.box(x,top,28,51,3,0xffb34230);
        g.box(x+3,top+3,22,45,1,0xd4ffd6a4);
        g.box(x+4,top+4,20,43,1,0xffb34230);
        middle(g,"周",x+14,top+22,17,PAPER);
        middle(g,weekdayGlyph,x+14,top+42,17,PAPER);
    }

    private void water(Screen.Ink g){
        int x=prefix(g);
        text(g,hh,x,121,78,LIGHT);
        x+=width(g,hh,78);
        if(phase.valid){
            int cx=x+31;
            g.moon(cx,78,phase);
            g.line(x+6,102,x+20,96,2,0xffb1d8d3);
            g.line(x+20,96,x+33,100,2,0xffb1d8d3);
            g.line(x+33,100,x+45,95,2,0xffb1d8d3);
            g.line(x+45,95,x+56,101,2,0xffb1d8d3);
            g.line(x+5,104,x+56,104,1,PAPER);
            g.line(cx-12,109,cx+9,109,2,GOLD);g.line(cx+15,109,cx+18,109,2,GOLD);
            g.line(cx-19,115,cx-15,115,1,GOLD);g.line(cx-8,115,cx+13,115,1,GOLD);
            g.line(cx-10,121,cx+4,121,2,GOLD);g.line(cx-2,127,cx+3,127,1,GOLD);
            x+=62;
        }else{
            g.box(x+8,77,7,7,4,GOLD);g.box(x+8,103,7,7,4,GOLD);x+=23;
        }
        text(g,mm,x,121,78,LIGHT);
        x+=width(g,mm,78)+20;
        text(g,date,x,secondRow.isEmpty()?102:86,24,LIGHT);
        text(g,secondRow,x,date.isEmpty()?102:119,21,LIGHT);
    }

    // Cache tick positions so a redraw never needs 60 pairs of trig functions.
    private static final int[] SIN=new int[60],COS=new int[60];
    static {
        for(int i=0;i<60;i++){
            SIN[i]=(int)Math.round(1000*Math.sin(i*Math.PI/30));
            COS[i]=(int)Math.round(1000*Math.cos(i*Math.PI/30));
        }
    }
    private static final int CX=151,CY=113;
    private static void dialMark(Screen.Ink g,int i,int r,int len,int weight,int color){
        g.line(CX+SIN[i]*r/1000,CY-COS[i]*r/1000,CX+SIN[i]*(r-len)/1000,CY-COS[i]*(r-len)/1000,weight,color);
    }
    private void dial(Screen.Ink g){
        g.box(CX-59,CY-59,118,118,59,0x66092337);
        for(int i=0;i<60;i++){
            int j=(i+1)%60;
            g.line(CX+SIN[i]*59/1000,CY-COS[i]*59/1000,CX+SIN[j]*59/1000,CY-COS[j]*59/1000,1,GOLD);
            if(i==0)continue;
            if(i%15==0)dialMark(g,i,53,11,4,GOLD);
            else if(i%5==0)dialMark(g,i,52,6,3,GOLD);
            else dialMark(g,i,52,1,1,PAPER);
        }
        int flower=CY-46;
        for(int dx=-4;dx<=4;dx+=8)for(int dy=-4;dy<=4;dy+=8)
            g.box(CX+dx-4,flower+dy-4,8,8,4,0xfff9ce73);
        g.box(CX-2,flower-2,5,5,3,PAPER);
        double a=(hour%12+minute/60.0)*Math.PI/6;
        g.line(CX,CY,CX+(int)Math.round(Math.sin(a)*31),CY-(int)Math.round(Math.cos(a)*31),5,GOLD);
        dialMark(g,minute,43,50,3,PAPER);
        g.box(CX-5,CY-5,10,10,5,GOLD);g.box(CX-2,CY-2,4,4,2,0xff493d30);
        int x=234;
        int y=fullDate.isEmpty()?119:100;
        if(!period.isEmpty()){text(g,period,x,y,20,PAPER);x+=50;}
        text(g,time,x,y,54,PAPER);
        if(phase.valid)g.moon(x+width(g,time,54)+29,y-21,phase);
        text(g,fullDate,234,135,22,PAPER);
    }

    private void simple(Screen.Ink g){
        boolean upper=style==4,large=style==5;
        boolean any=!fullDate.isEmpty()||phase.valid;
        int size=upper?68:large?94:78;
        int y=upper&&any?140:large?129:121;
        text(g,time,88,y,size,LIGHT);
        int x=88+width(g,time,size);
        if(!period.isEmpty()){
            text(g,period,x+8,y-3,21,LIGHT);x+=8+width(g,period,21);
        }
        if(!any)return;
        if(large){
            x+=21;
            g.line(x,60,x,134,1,0x99fdfbf4);
            x+=18;
            boolean two=!date.isEmpty()&&!secondRow.isEmpty();
            if(two){
                text(g,date,x,86,26,LIGHT);
                text(g,secondRow,x,123,23,LIGHT);
                if(phase.valid)g.moon(x+width(g,secondRow,23)+27,114,phase);
            }else{
                text(g,fullDate,x,105,26,LIGHT);
                if(phase.valid)g.moon(x+width(g,fullDate,26)+19,96,phase);
            }
        }else{
            x=upper?92:x+20;
            int row=upper?71:117;
            int z=upper?22:23;
            text(g,fullDate,x,row,z,LIGHT);
            if(phase.valid)g.moon(x+width(g,fullDate,z)+26,row-9,phase);
        }
    }

    // Preserve the right-hand date and temperatures, shortening only on overflow.
    private void prepareWeather(Screen.Ink g,String s){
        cachedWeather=s;
        wideDial=style==2&&width(g,s,22)>470;
        int limit=720;
        weatherSize=style==5?26:style==2?22:24;
        while(weatherSize>19&&width(g,s,weatherSize)>limit)weatherSize--;
        weatherLine=s;
        if(width(g,s,weatherSize)<=limit)return;
        int prefix=s.offsetByCodePoints(0,Math.min(7,s.codePointCount(0,s.length())));
        String start=s.substring(0,prefix)+"…";
        int end=s.length();
        while(end>prefix){
            int before=s.offsetByCodePoints(end,-1);
            if(width(g,start+s.substring(before),weatherSize)>limit)break;
            end=before;
        }
        weatherLine=start+s.substring(end);
    }
    void draw(Screen.Ink g,String weather,int alpha){
        if(alpha<=0||!valid)return;
        if(style==0)scroll(g);
        else if(style==1)water(g);
        else if(style==2)dial(g);
        else simple(g);
        if(weather==null||weather.isEmpty())return;
        if(!weather.equals(cachedWeather))prepareWeather(g,weather);
        int y=wideDial?204:style==4?185:style==1||style==3?165:172;
        text(g,weatherLine,style==2&&!wideDial?234:92,y,weatherSize,style==0?PAPER:LIGHT);
    }
}

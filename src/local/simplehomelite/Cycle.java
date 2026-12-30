package local.simplehomelite;

import java.util.Random;

/** Three-scene playlist. Timing comes from monotonic foreground time. */
final class Cycle {
    private final Random rng;
    private int bag,previous=-1;
    private int mode=-1,slot=-1,mask=-1;
    private long due,pausedAt=-1;
    private int preferred=-1;
    private static int best(int code,int season,int hour){
        boolean snow=(code>=71&&code<=77)||code==85||code==86;
        boolean rain=code>=51&&code<=67||code>=80&&code<=82||code>=95;
        return snow?1:rain?2:hour<6||hour>=17?0:season==1?2:season==3?1:0;
    }
    void pause(long time){if(pausedAt<0)pausedAt=time;}
    int active(){return Math.max(0,previous);}
    Cycle(long seed){rng=new Random(seed);}
    int choose(int m,int fixed,int favorites,int code,int season,int hour){
        int next=(previous+1)%3;
        if(m==3)next=fixed;
        else if(m==4){for(int i=0;i<3&&(favorites&(1<<next))==0;i++)next=(next+1)%3;}
        else if(m==2){
            if(bag==0)bag=7;
            int eligible=previous<0?bag:bag&~(1<<previous);
            if(eligible==0)eligible=bag;
            int n=rng.nextInt(Integer.bitCount(eligible));
            for(next=0;next<3;next++)if((eligible&(1<<next))!=0&&n--==0)break;
            bag&=~(1<<next);
        }else if(m==0){
            int best=best(code,season,hour);
            next=previous!=best?best:(best+1+rng.nextInt(2))%3;
        }
        return previous=next;
    }
    void reset(){mode=-1;bag=0;previous=-1;preferred=-1;pausedAt=-1;}

    int update(Choices o,int base,long now,int weather,int season,int hour){
        int m=o.get(base),f=o.get(base+1),bits=o.get(base+3)+1;
        if(m!=mode||slot!=f||mask!=bits){reset();mode=m;slot=f;mask=bits;}
        if(pausedAt>=0){due+=Math.max(0,now-pausedAt);pausedAt=-1;}
        int ideal=m==0?best(weather,season,hour):-1;
        if(ideal!=preferred||previous<0||now>=due){
            if(ideal!=preferred&&ideal>=0)previous=ideal;
            else choose(m,f,bits,weather,season,hour);
            preferred=ideal;
            due=now+Choices.SECONDS[o.get(base+2)]*1000L;
        }
        return previous;
    }
}

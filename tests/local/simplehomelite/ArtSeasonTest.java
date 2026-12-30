package local.simplehomelite;

/** Replays synthetic dates and per-frame paths with a JVM brush. No network or clock changes. */
public final class ArtSeasonTest {
    static void require(boolean result,String reason){
        if(!result)throw new AssertionError(reason);
    }
    static final long noon=LakeArt.at(4,5,12);
    static int calls;
    static int stamp(Lake l,SeasonFrame f,long time){
        LakeTest.Probe brush=new LakeTest.Probe();
        l.motion(brush,time,2,230000,f);
        calls=Math.max(calls,brush.calls);
        require(brush.calls<950,"motion budget "+brush.calls);
        return brush.stamp;
    }
    static int still(Lake l){
        LakeTest.Probe g=new LakeTest.Probe();l.still(g);
        require(g.calls<13000,"still budget "+g.calls);
        return g.stamp;
    }
    static Lake lake(int scene,SeasonFrame f,Weather w,boolean classic){
        return new Lake(noon,w,classic,scene,30.25,120.15,f.season,0,f);
    }
    static void onWater(){
        SeasonFrame f=new SeasonFrame();
        Lake l=lake(0,f,Weather.EMPTY,false);
        // Each rate has a different duty cycle, tested for two complete longest cycles.
        for(int item=0;item<3;item++){
            int previous=0;
            for(int rate=0;rate<=3;rate++){
                f.nearRate=item==0?rate+1:1;
                f.farRate=item==1?rate+1:1;
                f.fishRate=item==2?rate+1:1;
                int visible=0;
                for(int ms=500;ms<2160000;ms+=3000){
                    LakeTest.Probe g=new LakeTest.Probe();
                    Boats.draw(l,g,ms,ms,false,f);
                    if(g.calls!=0)visible++;
                    if(item!=0)require(g.boats==0,"near override ignored");
                }
                require(rate==0?visible==0:visible>previous,"rate "+rate+" item "+item);
                previous=visible;
            }
        }
        require(Boats.dragonX(228000,2)==480&&Boats.dragonX(408000,1)==480&&
            Boats.dragonX(138000,3)==480,"crossing speed");
        f.ambient=0;f.nearRate=3;f.farRate=1;f.fishRate=3;
        Boats.draw(l,new LakeTest.Probe(),73000,230000,true,f);
        require(f.ambient==7,"dragon boat has priority");
        f.ambient=0;f.nearRate=1;
        Boats.draw(l,new LakeTest.Probe(),73000,230000,true,f);
        require(f.ambient==8,"fish attribution");
        SeasonFrame off=f.copy();off.fishRate=1;
        require(stamp(l,f,73000)!=stamp(l,off,73000),"automatic fish");
        f.holiday=off.holiday=9;
        require(stamp(l,f,73000)==stamp(l,off,73000),"holiday overlap");
        f.holiday=off.holiday=0;
        f.story=off.story=5;f.progress=off.progress=.5f;
        require(stamp(l,f,73000)==stamp(l,off,73000),"story overlap");
        f.story=off.story=0;
        for(int code:new int[]{65,75,99,0}){
            Lake bad=lake(0,f,new Weather(code,100,code==0?11:2,3,180,15,11,22),false);
            require(stamp(bad,f,73000)==stamp(bad,off,73000),"rough lake");
        }
    }
    public static void main(String[] args){
        int[] sites={1,1,1,2,0,1,0,0};
        int[] holidays={1,0,1,2,1,0,0,1,0,0,1,2};
        Weather drizzle=new Weather(61,87,2,3,176,15,11,22);
        for(int n=1;n<=8;n++){
            for(Weather sample:new Weather[]{Weather.EMPTY,drizzle,new Weather(99,100,2,4,160,15,10,17)}){
                SeasonFrame f=new SeasonFrame();
                f.story=n;f.manual=true;
                Lake l=lake(sites[n-1],f,sample,n==5);
                if(n==1&&sample==Weather.EMPTY)require(!l.rain&&!l.snowCover,"unknown weather");
                if(n==6)require(l.rain&&!l.snowCover,"misty replay");
                int different=0;
                for(int i=0;i<=60;i++){
                    f.progress=i/60f;
                    int a=stamp(l,f,8700+i*340);
                    require(a==stamp(l,f,8700+i*340),"deterministic");
                    SeasonFrame inactive=f.copy();inactive.story=0;inactive.density=0;
                    if(a!=stamp(l,inactive,8700+i*340))different++;
                }
                // Full scenes independently reduce the rain particle budget during stories.
                if(n==8&&sample.code==99){
                    LakeTest.Probe brush=new LakeTest.Probe();
                    f.progress=.5f;
                    new SeasonArt(l).draw(brush,9,f,true);
                    require(brush.calls==0,"fish in storm");
                }else require(different>20,"missing story "+n);
            }
        }
        for(int i=1;i<=12;i++){
            SeasonFrame f=new SeasonFrame();f.holiday=i;f.manual=true;f.density=0;
            Lake l=lake(holidays[i-1],f,Weather.EMPTY,false);
            int visible=0;
            for(int k=0;k<=24;k++){
                f.progress=k/24f;
                SeasonFrame ordinary=f.copy();ordinary.holiday=0;
                if(stamp(l,f,k*500)!=stamp(l,ordinary,k*500))visible++;
            }
            require(visible>=10,"holiday "+i+" missing");
        }
        for(int site=1;site<=2;site++){
            SeasonFrame f=new SeasonFrame();f.season=1;
            Lake l=lake(site,f,site==1?drizzle:Weather.EMPTY,site==2);
            int previous=0;
            for(int density=0;density<=3;density++){
                f.density=density;
                int different=0;
                SeasonFrame disabled=f.copy();disabled.density=0;
                for(int time=700;time<360000;time+=2100)
                    if(stamp(l,f,time)!=stamp(l,disabled,time))different++;
                require(density==0?different==0:different>previous,"density "+density+" site "+site);
                previous=different;
            }
        }
        for(int scene=0;scene<3;scene++){
            SeasonFrame f=new SeasonFrame();f.season=1;f.density=0;
            Lake l=lake(scene,f,Weather.EMPTY,false);
            for(int term=1;term<=24;term++){
                f.termDay=true;f.term=term;
                for(int i=0;i<12;i++)stamp(l,f,1250*i);
            }
            // The common probe hashes only geometry. The bridge changes tree color,
            // while the pond additionally changes the number and size of its flowers.
            if(scene==2){
                f.mood=0;int a=still(lake(scene,f,Weather.EMPTY,false));
                f.mood=1000;require(a!=still(lake(scene,f,Weather.EMPTY,false)),"growth");
            }
        }
        onWater();
        System.out.println("ArtSeasonTest PASS: 8 timelines, 12 holidays, 24 terms, independent boat and fish rates, peak "+calls+" primitives");
    }
}

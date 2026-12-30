package local.simplehomelite;

/** Host-only tests of scene selection, local sky, weather and drawing cost. */
public final class SceneArtTest {
    private static int still,light,rich;
    private static final long NOON=LakeArt.at(7,12,12);
    private static Weather sample(int code){
        return new Weather(code,-1,2,5,100,23,19,29);
    }
    private static void check(boolean ok,String message){
        if(!ok)throw new AssertionError(message);
    }
    private static Lake lake(int scene,int season,int hour,int code,long afterRain){
        return new Lake(NOON+(hour-12)*3600000L,sample(code),false,scene,30.25,120.15,season,afterRain);
    }
    private static int draw(Lake l){
        LakeTest.Probe g=new LakeTest.Probe();
        l.still(g);
        still=Math.max(still,g.calls);
        check(g.calls<13000,"still operations "+g.calls);
        for(int level=0;level<=2;level++){
            LakeTest.Probe m=new LakeTest.Probe();
            l.motion(m,6450,level,224000);
            check(m.calls<=level*256,"motion operations "+m.calls+" for "+l.sceneId+" "+level);
            if(l.sceneId!=0)check(m.boats==0,"no boats in pond or bridge");
            if(level==1)light=Math.max(light,m.calls);
            if(level==2)rich=Math.max(rich,m.calls);
        }
        return g.stamp;
    }
    public static void main(String[] args){
        Sky east=Sky.at(NOON,30.25,120.15),west=Sky.at(NOON,30.25,-59.85);
        check(east.sunAlt>75&&west.sunAlt<0,"longitude changes local day");
        check(east.sunAlt==Sky.at(NOON).sunAlt,"Hangzhou default");
        check(Sky.at(NOON,90,0).sunAlt>0&&Sky.at(NOON,-90,0).sunAlt<0,"polar day/night");
        int[] classic={2,3,1};
        int last=0;
        for(int scene=0;scene<3;scene++){
            Lake c=new Lake(0,sample(99),true,scene,-45,-90,0);
            check(c.valid&&!c.storm&&c.season==classic[scene]&&c.day==(scene!=0),"classic "+scene);
            int stamp=draw(c);
            check(stamp!=last,"distinct scene geometry");
            last=stamp;
            for(int hour:new int[]{0,5,6,9,12,15,18,20})for(int season=0;season<4;season++){
                Lake l=lake(scene,season,hour,0,-1);
                check(l.season==season&&l.sceneId==scene,"live season");
                check(l.altitude==(float)Sky.at(NOON+(hour-12)*3600000L).sunAlt,"sky independent of season");
                draw(l);
            }
            for(int code:new int[]{0,1,2,3,45,48,51,53,55,56,57,61,63,65,66,67,71,73,75,77,80,81,82,85,86,95,96,97,99}){
                Lake wet=lake(scene,1,12,code,20000);
                draw(wet);
                draw(lake(scene,1,22,code,-1));
                if(wet.rain||wet.snow||wet.fog||code==3)check(!wet.solar&&!wet.lunar,"obscured light");
            }
        }
        check(lake(2,1,10,1,0).lotus.dragonfly,"rain has just stopped");
        check(!lake(2,1,10,51,0).lotus.dragonfly,"still raining");
        check(!lake(2,1,10,1,1800000).lotus.dragonfly,"drying");
        check(!lake(2,1,0,1,0).lotus.dragonfly,"night");
        check(!lake(2,3,10,1,0).lotus.dragonfly,"winter");
        check(!new Lake(0,sample(99),false,2,0,0,1,0).lotus.dragonfly,"unsynced");
        System.out.println("SceneArtTest PASS: 3 scenes, 8 hours x 4 seasons, 29 weather codes x day/night. Peak primitives "
                +still+"/"+light+"/"+rich);
    }
}

package local.simplehomelite;

public class BoatTest {
    private static int peak;
    private static void sample(Lake lake,long time,int level,int expected) {
        LakeTest.Probe g=new LakeTest.Probe();
        lake.motion(g,38901,level,time);
        if(g.boats!=expected)throw new AssertionError("dragon count "+time+" "+level);
        peak=Math.max(peak,g.calls);
        if(g.calls>512)throw new AssertionError("excessive strokes "+g.calls);
    }
    public static void main(String[] args){
        Lake l=new Lake(0,null,true);
        l.still(new LakeTest.Probe());
        for(long n:new long[]{-1,0,32000,179999,276000,719999})sample(l,n,2,0);
        for(long n:new long[]{180000,225000,275999,720000,815999}){
            sample(l,n,1,1);sample(l,n,2,1);sample(l,n,0,0);
        }
        assert Boats.dragonX(180000)==1280&&Boats.dragonX(228000)==480;
        assert Boats.dragonX(275999)<-319&&Boats.dragonX(720000)==1280;
        for(int i=0;i<96000;i+=280){
            float x=Boats.dragonX(180000+i);
            assert x>Boats.dragonX(180001+i);
            assert x==Boats.dragonX(720000+i);
        }
        for(int code:new int[]{0,3,63,65,73,75,82,95,99}){
            Lake n=new Lake(1767283200000L,new Weather(code,-1,3,6,300,12,5,13),false);
            n.still(new LakeTest.Probe());
            sample(n,220000,2,code==65||code==75||code==82||code>=95 ? 0 : 1);
        }
        System.out.println("BoatTest PASS: timing, movement, repeat, off and 9 night conditions, peak "+peak);
    }
}

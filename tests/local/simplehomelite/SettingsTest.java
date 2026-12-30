package local.simplehomelite;
public class SettingsTest {
    public static void main(String[] args){
        Choices o=new Choices(new LakeOptions());
        int k=Choices.ICON;
        assert o.percent(k)==100;
        o.tryValue(k,1);assert o.percent(k)==115;
        o.undo();assert o.percent(k)==100;
        o.tryValue(k,1);o.commit();o.tryValue(k,1);o.undo();assert o.percent(k)==115;
        o.tryValue(Choices.MODE,1);o.commit();o.tryValue(Choices.LINK,1);
        o.undo();assert o.linked();
        o.tryValue(Choices.LINK,1);o.commit();
        assert !o.linked() && o.get(Choices.AUTO)==o.get(Choices.MODE);
        o.tryValue(Choices.AUTO,1);o.commit();
        o.tryValue(Choices.LINK,1);o.commit();o.tryValue(Choices.LINK,1);o.commit();
        assert o.get(Choices.AUTO)!=o.get(Choices.MODE);
        Cycle c=new Cycle(8);
        for(int i=0;i<30;i++){
            int a=c.choose(2,0,7,0,0,0),b=c.choose(2,0,7,0,0,0),z=c.choose(2,0,7,0,0,0);
            assert a!=b&&b!=z&&a!=z;
        }
        assert c.choose(3,2,7,0,0,0)==2;
        assert c.choose(4,0,2,0,0,0)==1;
        c.reset(); // switching to a new playlist resets the recent-scene history
        assert c.choose(0,0,7,73,0,0)==1;
        assert c.choose(0,0,7,61,1,0)==2;
        Choices smart=new Choices(new LakeOptions());
        c.reset();
        assert c.update(smart,Choices.MODE,0,-1,0,8)==0;
        assert c.update(smart,Choices.MODE,5000,71,0,8)==1;
        assert c.update(smart,Choices.MODE,6500,85,0,8)==1;
        assert c.update(smart,Choices.MODE,7000,61,0,8)==2;
        c.pause(8000);
        assert c.update(smart,Choices.MODE,1000000,61,0,8)==2;
        assert c.update(smart,Choices.MODE,1600000,61,0,8)!=2;
        System.out.println("SettingsTest PASS");
    }
}

package local.simplehomelite;

import static local.simplehomelite.LakeProgramme.*;

public final class LakeProgrammeTest {
    private static void verify(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        LakeProgramme p=new LakeProgramme();
        StorySchedule s=new StorySchedule();
        p.configure(s);
        verify(s.range==0&&s.mode==0&&s.selection==0&&s.gap==60&&s.limit==2);
        verify(p.get(STRATEGY)==0&&p.get(PACE)==0&&p.density(1)==2);
        for(int k=0;k<=RESET;k++){
            int saved=p.get(k);p.load(k,-1);p.load(k,cap(k));
            verify(saved==p.get(k)&&!p.text(k).isEmpty()&&!NAMES[k].isEmpty()&&!HELP[k].isEmpty());
        }
        for(int i=0;i<2000;i++){
            int k=AM+(i*7/13)%4;
            p.load(k,p.next(k,i%3==0?-1:1,true));p.configure(s);
            verify(s.amStart<s.amEnd&&s.amEnd<=s.pmStart&&s.pmStart<s.pmEnd&&s.pmEnd<=24);
        }
        verify(p.next(ZONE,-1,false)==1&&p.next(ZONE,-1,true)==2);
        p.load(ZONE,1);p.load(STRATEGY,2);p.load(PACE,2);p.load(MODE,2);
        verify(p.visible(FIRST)&&!p.visible(AM));
        p.load(POOLS,4);p.muted=bit(7);p.starred=1<<4;
        verify(!p.boat(NEAR)&&!p.boat(FAR)&&p.density(0)==3);
        p.load(DENSITY,0);verify(p.density(0)==0&&p.density(1)==0&&p.density(2)==0);
        p.reset();
        verify(p.get(ZONE)==1&&p.get(PACE)==2&&p.get(STRATEGY)==2&&p.starred==(1<<4));
        verify(p.boat(NEAR)&&p.boat(FAR)&&p.density(0)==2&&!p.visible(FIRST)&&p.visible(AM));
        verify(bit(1)==bit(6)&&scene(8)==0&&length(8)==18000);
        SeasonFrame frame=new SeasonFrame();
        p.load(NEAR,2);p.load(FAR,3);p.load(FISH,4);frame.subjects(p);
        verify(frame.boatDensity(true)==1&&frame.boatDensity(false)==2&&frame.fishDensity()==3);
        p.muted=bit(8);frame.subjects(p);
        verify(frame.fishDensity()==0&&frame.boatDensity(true)==1);
        frame.density=0;verify(frame.boatDensity(true)==0&&frame.boatDensity(false)==0);
        p.reset();
        for(int id=1;id<=7;id++)verify(scene(id)==StorySchedule.scene(id)&&length(id)>0);
        for(int h=1;h<=12;h++){
            int id=10+h;verify(scene(id)==Almanac.scene(h)&&length(id)>0);
            verify(!TITLES[id].isEmpty()&&!NOTES[id].isEmpty()&&!origin(id).isEmpty());
            p.muted=bit(id);
            verify(!p.festivalAllowed(h,1));p.muted=0;
            verify(p.festivalAllowed(h,0)&&p.festivalAllowed(h,1));
        }
        p.load(RANGE,2);verify(!p.festivalAllowed(5,0)&&p.festivalAllowed(5,1));
        p.load(RANGE,3);verify(!p.festivalAllowed(5,1));
        System.out.println("LakeProgrammeTest passed. Defaults, windows, 12 holiday clips, 8 story and ambient entries, mute and reset.");
    }
}

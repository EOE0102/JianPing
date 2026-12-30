package local.simplehomelite;

/** Immutable to the still worker. Only the foreground owner updates progress. */
final class SeasonFrame {
    int holiday,term,season,mood=500,story,density=2;
    boolean termDay,manual,nearBoat=true,farBoat=true;
    float progress;
    int nearRate,farRate,fishRate,ambient;
    // Per-subject controls: inherit, off, sparse, standard, lively.
    private int rate(int override){
        return density==0?0:override==0?density:override-1;
    }
    int boatDensity(boolean near){return (near?nearBoat:farBoat)?rate(near?nearRate:farRate):0;}
    int fishDensity(){return rate(fishRate);}
    void subjects(LakeProgramme r){
        nearBoat=r.boat(LakeProgramme.NEAR);farBoat=r.boat(LakeProgramme.FAR);
        nearRate=r.get(LakeProgramme.NEAR);farRate=r.get(LakeProgramme.FAR);
        fishRate=(r.muted&LakeProgramme.bit(8))==0?r.get(LakeProgramme.FISH):1;
    }
    void inherit(SeasonFrame source){
        nearBoat=source.nearBoat;farBoat=source.farBoat;density=source.density;
        nearRate=source.nearRate;farRate=source.farRate;fishRate=source.fishRate;
    }

    SeasonFrame copy(){
        SeasonFrame f=new SeasonFrame();
        f.holiday=holiday;f.term=term;f.season=season;f.mood=mood;f.story=story;f.density=density;
        f.termDay=termDay;f.manual=manual;f.inherit(this);f.progress=progress;
        return f;
    }
    boolean sameStill(SeasonFrame f){
        return f!=null&&f.term==term&&f.termDay==termDay&&f.mood==mood&&f.season==season
              && f.story==story && f.manual==manual && f.holiday==holiday;
    }
}

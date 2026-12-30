package local.simplehomelite;

/**
 * Foreground-only eligibility for full stories. A poll never starts an activity,
 * switches scenes or writes a preference. Small ambient actions and manual replays
 * are deliberately outside this class. All calls belong to the UI thread.
 */
final class StorySchedule {
    // Range: home snippets, full everywhere, gallery only, or disabled.
    int range=0, selection=0, snake=0, mode=0, gap=60, limit=2;
    int amStart=8, amEnd=12, pmStart=18, pmEnd=23, firstHour=0, everyHours=2;
    int muted=0;

    private int day, used, windows, playedHours;
    private String zone="";
    private long lastWall, lastElapsed=-1;
    private boolean pendingKey, active;
    private int candidate, offeredWindow, offeredHour;

    /** Full story on this local date. Does not apply auto restrictions to the atlas. */
    int today(Almanac d) {
        if (d==null || !d.valid) return 0;
        if (d.has(5)) return snake==1?6:1;
        if (snake==2 && d.has(7)) return 2;
        if (snake==2 && d.has(8)) return 3;
        if (d.has(4)) return 4;
        if (d.has(9)) return 5;
        return 0;
    }

    static int scene(int story) {
        switch(story) {
            case 1: case 2: case 3: case 6: return 1;
            case 4: return 2;
            case 5: case 7: return 0;
            default: return -1;
        }
    }

    void homeKey() {pendingKey=true;}
    void away() {pendingKey=false; candidate=0;}

    /** Keep the number of used slots when a zone change itself changes the date.
     * Reading a preview must not advance this cursor or affect the real schedule. */
    int count(Almanac d) {
        if (d==null || !d.valid) return 0;
        return day==d.date || !zone.equals(d.zoneId)?used:0;
    }

    /** Call after a committed timezone change, and store save() with the settings. */
    void syncDay(Almanac d) {
        if (active || d==null || !d.valid) return;
        if (day!=d.date && zone.equals(d.zoneId)) {
            used=windows=playedHours=0;
        }
        day=d.date;
        zone=d.zoneId;
    }

    private boolean cooling(long wall,long elapsed) {
        if (lastWall==0 || gap<=0) return false;
        long delta=lastElapsed>=0 && elapsed>=lastElapsed?elapsed-lastElapsed:wall-lastWall;
        return delta<gap*60000L;
    }

    /**
     * Surface 0 = desktop, 1 = automatically entered gallery, 2 = manually entered gallery.
     * Do not poll in the background, in settings, during a preview or while busy.
     * Consume the remote opportunity exactly once, even if the cooldown rejects the slot.
     */
    int poll(Almanac d,long wallMs,long elapsedMs,int surface,int currentScene) {
        candidate=offeredWindow=offeredHour=0;
        boolean key=pendingKey;
        if (surface!=0) pendingKey=false;
        if (active || d==null || !d.valid || wallMs<=0) return 0;
        syncDay(d);
        if (surface<0 || surface>2 || range<0 || range>=3 || (surface==0 && range!=1)) return 0;
        int story=today(d);
        if (story==0 || (muted&(1<<story))!=0 || (limit>0 && used>=limit)
                || cooling(wallMs,elapsedMs)) return 0;
        if (scene(story)!=currentScene && (surface==2 || (selection!=1 && !(selection==0 && surface==1))))
            return 0;
        // Only White Snake chapters use the annual scheduler. The ordinary short
        // stories keep their own holiday and the shared cooldown/count constraints.
        if (story<=3 || story==6) {
            int h=d.hour;
            switch(mode) {
                case 0:
                    boolean evening=pmEnd>pmStart;
                    if (h>=pmStart && h<pmEnd) offeredWindow=2;
                    else if (h>=amStart && h<amEnd) {
                        // The last daily allowance belongs to the upcoming evening.
                        if (evening && h<pmStart && (windows&2)==0
                                && limit>0 && used>=limit-1) return 0;
                        offeredWindow=1;
                    } else return 0;
                    if ((windows&offeredWindow)!=0) return 0;
                    break;
                case 1:
                    if (!key || surface!=1) return 0;
                    break;
                case 2:
                    // A civil hour can occur twice when daylight saving time ends.
                    // Missing hours are not replayed. Use one bit per wall-clock hour.
                    if (d.minute!=0 || h<firstHour || everyHours<=0
                            || (h-firstHour)%everyHours!=0) return 0;
                    offeredHour=1<<h;
                    if ((playedHours&offeredHour)!=0) return 0;
                    break;
                default: return 0; // fully manual
            }
        }
        candidate=story;
        return story;
    }

    /** Confirm only after the requested scene was accepted by the renderer. */
    void start(Almanac d,long wallMs,long elapsedMs) {
        if (active || candidate==0 || d==null || !d.valid || day!=d.date
                || !zone.equals(d.zoneId) || candidate!=today(d)) return;
        active=true;
        windows|=offeredWindow;
        playedHours|=offeredHour;
        candidate=0;
        // If killed before finish(), a restart must not immediately repeat this show.
        lastWall=wallMs;
        lastElapsed=elapsedMs;
    }

    void finish(boolean completed,long wallMs,long elapsedMs) {
        if (!active) return;
        active=false;
        if (completed) used++;
        // The day above is still the start date even if the end falls after midnight.
        if (wallMs>0) lastWall=wallMs;
        lastElapsed=elapsedMs;
    }

    /** Compact local counters. No viewing log, user identifier or input events. */
    String save() {
        return "1|"+day+"|"+used+"|"+windows+"|"+playedHours+"|"+lastWall+"|"+zone;
    }

    void restore(String value) {
        day=used=windows=playedHours=candidate=0;
        lastWall=0;
        lastElapsed=-1;
        zone="";
        active=pendingKey=false;
        if (value==null || value.length()>160) return;
        try {
            String[] fields=value.split("\\|",-1);
            if (fields.length!=7 || !"1".equals(fields[0])) return;
            int date=Integer.parseInt(fields[1]), count=Integer.parseInt(fields[2]);
            int slots=Integer.parseInt(fields[3]), hours=Integer.parseInt(fields[4]);
            long last=Long.parseLong(fields[5]);
            if (date<20000101 || date>21001231 || count<0 || count>10000
                    || slots<0 || slots>3 || hours<0 || hours>0xffffff
                    || last<0 || last>4200000000000L || fields[6].length()==0) return;
            day=date;
            used=count;
            windows=slots;
            playedHours=hours;
            lastWall=last;
            zone=fields[6];
        } catch (NumberFormatException malformed) {
            // Unknown or corrupted counters are treated as an empty schedule.
        }
    }
}

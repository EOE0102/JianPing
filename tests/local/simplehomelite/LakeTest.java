package local.simplehomelite;

/** Host-side contracts for the Android-free timer, scene and drawing passes. */
public final class LakeTest {
    // 2026-01-01 12:00 in Hangzhou. Do not use the test machine's time zone.
    private static final long NOON = 1767240000000L;
    private static int maxStill, maxLight, maxRich;

    private static void require(boolean ok, String why) {
        if (!ok) throw new AssertionError(why);
    }

    private static void settings() {
        LakeOptions o = new LakeOptions();
        require(o.lake() && o.duration() == 180000 && o.value[2] == 5 && o.clock() == -2000,
                "default idle / dim clock");
        require("lake_clock_v2".equals(LakeOptions.KEYS[2]), "old preference cannot override new default");
        require(o.value[3] == 0 && o.motion(false) == 1 && o.motion(true) == 2, "default temperature / motion");
        o.cycle(4, 1);
        require(o.motion(false) == 1 && o.motion(true) == 1, "light only");
        o.cycle(4, 1);
        require(o.motion(false) == 0 && o.motion(true) == 0, "no animation");
        o.cycle(4, 1);
        require(o.value[4] == 3 && o.motion(false) == 1 && o.motion(true) == 2, "high frame option");
        o.cycle(0, 1);
        require(!o.lake(), "legacy theme");
        for (int i = 0; i < LakeOptions.KEYS.length; i++) {
            int n = LakeOptions.NAMES[i].length;
            o.read(i, 0);
            o.cycle(i, -1);
            require(o.value[i] == n - 1, "left wrap " + i);
            o.read(i, -1);
            o.read(i, n);
            require(o.value[i] == n - 1, "invalid preference " + i);
            o.cycle(i, 1);
            require(o.value[i] == 0, "right wrap " + i);
            for (int j = 0; j < n; j++) {
                o.read(i, j);
                require(o.value[i] == j, "stored choice " + i);
            }
        }
    }

    private static void fade(LakeOptions.Rest r, LakeOptions o, long begin, boolean clock, int target) {
        int previous = 255;
        require(r.opacity(begin, o, clock) == previous, "opaque at fade start");
        for (int i = 1; i <= LakeOptions.Rest.FADE; i++) {
            int alpha = r.opacity(begin + i, o, clock);
            require(alpha <= previous && alpha >= target, "monotone fade");
            if (i == LakeOptions.Rest.FADE / 2) require(alpha > target && alpha < 255, "fade midpoint");
            previous = alpha;
        }
        require(previous == target && r.opacity(begin + 86400000L, o, clock) == target,
                "final opacity holds");
    }

    private static void timer() {
        LakeOptions o = new LakeOptions();
        LakeOptions.Rest r = new LakeOptions.Rest();
        final long t = 4294967296L; // uptime exceeds signed int range
        int[] seconds = {0, 30, 60, 180, 300, 600};
        int[] keep = {0, 30, 60, 300, -1, -2};
        require(LakeOptions.Rest.FADE == 520, "fade duration");
        for (int i = 0; i < seconds.length; i++) {
            for (int j = 0; j < keep.length; j++) {
                o.read(1, i);
                o.read(2, j);
                require(o.clock() == keep[j] * 1000, "clock setting " + j);
                r.begin(t);
                require(r.age(t - 1) == 0, "clock rollback");
                if (seconds[i] == 0) {
                    require(!r.hidden(t + 86400000L, o) && r.opacity(t + 86400000L, o, false) == 255
                            && r.opacity(t + 86400000L, o, true) == 255,
                            "never hide");
                    continue;
                }
                long hide = t + seconds[i] * 1000;
                require(!r.hidden(hide - 1, o) && r.hidden(hide, o), "idle threshold " + i);
                fade(r, o, hide, false, 0);
                if (keep[j] == -2) {
                    fade(r, o, hide, true, 100);
                } else if (keep[j] == -1) {
                    require(r.opacity(t + 86400000L, o, true) == 255, "clock always visible");
                } else {
                    long clock = hide + keep[j] * 1000;
                    require(r.opacity(clock - 1, o, true) == 255, "clock delay " + j);
                    fade(r, o, clock, true, 0);
                }
                require(r.age(hide) == seconds[i] * 1000, "drawing does not reset idle");
            }
        }
        o.read(1, 1);
        for (int key : new int[]{19, 20, 21, 22, 23, 66, 4, 82}) {
            r.begin(t);
            require(!r.navigation(t + 29999, o, key, true, true), "early press passes through");
            require(!r.hidden(t + 59998, o), "early press resets timer");
            long wake = t + 59999;
            require(r.navigation(wake, o, key, true, true), "first press at threshold consumed");
            require(!r.hidden(wake, o) && r.opacity(wake, o, false) == 255, "instant wake");
            for (int ms = 200; ms <= 36000; ms += 200) {
                require(r.navigation(wake + ms, o, key, true, false), "no repeats while waking");
                require(!r.hidden(wake + ms, o), "long press keeps controls visible");
            }
            require(r.navigation(wake + 36001, o, key, false, false), "consume release");
            require(!r.navigation(wake + 36200, o, key, true, true), "second press passes through");
            require(!r.navigation(wake + 36210, o, key, false, false), "second release passes through");
            require(r.opacity(wake + 80000, o, true) == 100, "clock remains dim");
            require(r.navigation(wake + 80000, o, key, true, true), "wake after complete fade");
            require(r.opacity(wake + 80000, o, true) == 255, "wake restores clock immediately");
            r.stop();
            require(!r.hidden(wake + 150000, o) && !r.navigation(wake + 150000, o, key, true, true),
                    "suspended outside home");
            r.begin(wake + 150000);
            require(!r.navigation(wake + 150001, o, key, true, false), "new session clears held key");
        }
    }

    // Count primitives, not frames per second. Bounds guard against accidental redraw of still art.
    static final class Probe implements Lake.BoatInk {
        int boats;
        public void dragon(float x,float water,boolean night){
            boats++;calls++;xy(x,water);
            require(x>=-320&&x<=1280&&water>=648&&water<=652,"dragon is in the lake");
        }
        int calls, stamp = 1;
        private void xy(float x, float y) {
            require(Math.abs(x) <= 4096 && Math.abs(y) <= 4096, "invalid coordinate");
            stamp = stamp * 31 + Float.floatToIntBits(x);
            stamp = stamp * 31 + Float.floatToIntBits(y);
        }
        public void fade(float from, float to, int top, int bottom) {
            calls++; xy(from, to);
            require(from <= to, "gradient order");
        }
        public void oval(float x, float y, float rx, float ry, int color) {
            calls++; xy(x, y); xy(rx, ry);
            require(rx >= 0 && ry >= 0, "negative radius");
        }
        public void stroke(float x, float y, float u, float v, float width, int color) {
            calls++; xy(x, y); xy(u, v);
            require(width > 0 && width <= 128, "stroke width");
        }
        public void fill(float[] p, int color) {
            calls++;
            require(p.length >= 6 && p.length % 2 == 0, "polygon");
            for (int i = 0; i < p.length; i += 2) xy(p[i], p[i + 1]);
        }
        public void glow(float x, float y, float radius, int color) {
            calls++; xy(x, y);
            require(radius > 0 && radius <= 1024, "glow");
        }
    }

    private static Probe motion(Lake scene, long ms, int mode) {
        Probe g = new Probe();
        scene.motion(g, ms, mode);
        return g;
    }

    private static void draw(Lake scene) {
        Probe g = new Probe();
        scene.still(g);
        maxStill = Math.max(maxStill, g.calls);
        require(g.calls > 0 && g.calls <= 8192, "still budget "+g.calls);
        require(motion(scene, 0, 0).calls == 0, "motion off");
        if (!scene.valid) {
            require(motion(scene, 5000, 2).calls == 0, "unsynced fallback");
            return;
        }
        for (long ms : new long[]{0, 877, 3599999, 3600000, 4294967296L}) {
            Probe light = motion(scene, ms, 1), rich = motion(scene, ms, 2);
            maxLight = Math.max(maxLight, light.calls);
            maxRich = Math.max(maxRich, rich.calls);
            require(light.calls > 0 && rich.calls > light.calls, "two levels of motion");
            require(light.calls <= 256 && rich.calls <= 512, "motion budget for code " + scene.code+" "+light.calls+"/"+rich.calls);
            require(light.stamp != motion(scene, ms + 250, 1).stamp, "moving geometry");
        }
    }

    private static void scenery() {
        // Explicit WMO families, independent of any numeric range shortcuts in the renderer.
        int[] codes = {0,1,2,3, 45,48, 51,53,55,56,57,61,63,65,66,67, 71,73,75,77,
                       80,81,82,85,86, 95,96,97,99};
        String[] flags = {"","","","", "f","f", "r","r","r","ri","ri","r","r","r","ri","ri",
                          "s","s","s","s", "ra","ra","ra","sa","sa", "rt","rth","rt","rth"};
        for (int i = 0; i < codes.length; i++) {
            int c = codes[i];
            Weather w = new Weather(c, -1, 5, 20, 90, 8, 1, 12);
            Lake l = new Lake(NOON, w, false);
            require(l.valid && l.day && l.sun && l.code == c, "daytime code " + c);
            String f = (l.rain ? "r" : "") + (l.snow ? "s" : "") + (l.ice ? "i" : "")
                    + (l.fog ? "f" : "") + (l.showers ? "a" : "")
                    + (l.storm ? "t" : "") + (l.hail ? "h" : "");
            require(flags[i].equals(f), "effects for code " + c);
            require(l.breeze == 1 && l.wind < 0, "gust clamp / direction");
            require(l.cover >= 0 && l.cover <= 1 && l.intensity >= 1 && l.intensity <= 3,
                    "bounded intensity");
            draw(l);
            Lake night = new Lake(NOON + 43200000L, w, false);
            require(!night.sun && !night.day, "midnight");
            draw(night);
        }
        Weather storm = new Weather(99, 100, 10, 20, 270, 20, 10, 25);
        Lake classic = new Lake(0, storm, true);
        require(classic.valid && classic.moon && !classic.sun && !classic.rain
                && classic.shine > .99 && classic.weather == Weather.EMPTY, "classic independent of live data");
        draw(classic);
        Lake fallback = new Lake(0, storm, false);
        require(!fallback.valid && !fallback.moon && !fallback.sun && !fallback.rain
                && fallback.weather == Weather.EMPTY, "untrusted clock hides live data");
        draw(fallback);
        Weather bad = new Weather(999, 120, Float.NaN, -3, 1000, Float.NaN, -100, 100);
        for (Weather w : new Weather[]{bad, Weather.EMPTY, null}) {
            Lake l = new Lake(NOON, w, false);
            require(l.valid && l.code == -1 && !l.rain && !l.snow && !l.storm && !l.fog && l.sun,
                    "missing weather keeps solar position");
            draw(l);
        }
        boolean seenMoon = false, seenMoonless = false;
        for (int day = 0; day < 30; day++) {
            long night = NOON + 43200000L + day * 86400000L;
            Lake clear = new Lake(night, Weather.EMPTY, false);
            Lake cloud = new Lake(night, storm, false);
            require(clear.phase == cloud.phase && clear.moon == cloud.moon, "weather-independent phase");
            require(clear.phase >= 0 && clear.phase <= 1 && clear.shine >= 0 && clear.shine <= 1,
                    "moon fields");
            seenMoon |= clear.moon;
            seenMoonless |= !clear.moon;
            draw(clear);
        }
        require(seenMoon && seenMoonless, "moon rises and sets");
    }

    public static void main(String[] args) {
        settings();
        timer();
        scenery();
        System.out.println("LakeTest PASS: 36 idle/clock combinations, 8 wake keys, 29 codes by day/night"
                + ", missing data, 30 lunar samples. Peak primitives still/light/rich "
                + maxStill + "/" + maxLight + "/" + maxRich);
    }
}

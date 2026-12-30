package local.simplehomelite;

/** JVM tests using virtual monotonic time. No sleeps, SDK or device required. */
public final class FrameTest {
    private static void check(boolean ok, String why) {
        if (!ok) throw new AssertionError(why);
    }

    private static int run(FramePace p, int mode, long start, int count, boolean alternate) {
        int rendered = 0;
        for (int frame = 0; frame < count; frame++) {
            // 16,17 alternating, or the 16,17,17 pattern of a 60 Hz panel.
            long t = start + (alternate ? frame * 33L / 2 : frame * 1000L / 60);
            if (p.due(t, mode)) {
                rendered++;
                check(!p.due(t, mode), "duplicate deadline");
                p.painted(t);
            }
        }
        return rendered;
    }

    public static void main(String[] args) {
        long start = 4294967296L;
        int[] caps = {30, 12, 0, 60};
        for (int mode = 0; mode < caps.length; mode++) {
            for (int test = 0; test < 2; test++) {
                FramePace p = new FramePace();
                check(p.fps() == 0, "no measurement before first frame");
                int count = run(p, mode, start, 600, test == 1);
                double seconds = test == 1 ? 9.9 : 10.0;
                check(Math.abs(count - seconds * caps[mode]) <= 1, "cadence " + mode + ": " + count);
                check(Math.abs(p.fps() - caps[mode]) <= 1, "measured " + mode + ": " + p.fps());
                check(p.target() == caps[mode], "unexpected adaptation");
            }
        }

        FramePace p = new FramePace();
        check(run(p, 0, start, 180, false) == 90 && p.fps() == 30, "default");
        p.reset();
        check(p.fps() == 30 && p.target() == 0, "settings retain completed observation");
        check(!p.due(start + 3000, 2), "disabled");
        p.painted(start + 3000);
        check(run(p, 3, start + 3010, 180, false) == 180 && p.fps() == 60, "enable high");
        check(run(p, 1, start + 6010, 180, false) == 36 && p.fps() == 12, "switch to economy");
        check(p.due(start + 50000, 1) && p.fps() == 12, "fresh start after long pause");
        p.painted(start + 50000);
        check(!p.due(start + 50001, 1), "no catch-up burst");
        check(p.due(1, 1), "reset on clock reversal");

        // Callback flow is smooth, but only every fourth repaint reaches the screen.
        p.reset();
        for (int i = 0; i <= 360; i++) {
            long t = start + i * 1000L / 60;
            if (p.due(t, 3) && i % 4 == 0) p.painted(t);
            if (i == 120) check(p.target() == 30 && p.fps() == 15, "downgrade 60 to 30");
            if (i == 240) check(p.target() == 20, "downgrade 30 to 20");
        }
        check(p.target() == 15, "downgrade to 15");
        run(p, 3, start + 6000, 179, false);
        check(p.target() == 15, "one good window cannot promote");
        run(p, 3, start + 9000, 660, false);
        check(p.target() == 60, "recover up to requested cap");

        // A consistently slow callback source also adapts. A long suspension must
        // not poison the first subsequent measurement with inactive time.
        p.reset();
        for (int i = 0; i <= 50; i++) {
            long t = start + i * 100L;
            if (p.due(t, 0)) p.painted(t);
        }
        check(p.target() == 15 && p.fps() == 10, "slow callbacks");
        run(p, 0, start + 60000, 180, false);
        check(p.target() == 30 && p.fps() == 30, "exclude suspended time");
        System.out.println("FrameTest PASS: cadence, four modes, painted fps, downshift, recovery, reset");
    }
}

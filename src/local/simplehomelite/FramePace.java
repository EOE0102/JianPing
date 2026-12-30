package local.simplehomelite;

/** One instance per visible scene. All timestamps come from the same monotonic clock. */
final class FramePace {
    // 60 units per millisecond represents exact 60, 30, 20, 15 and 12 Hz deadlines.
    private static final long TOLERANCE = 2 * 60, PAUSE_MS = 1000, SAMPLE_MS = 2000;
    private int mode = -1, rate, measured, paintedIntervals, stable;
    private long lastTick = -1, next, firstPaint = -1, lastPaint = -1;

    void reset() {
        mode = -1;
        rate = stable = paintedIntervals = 0;
        lastTick = firstPaint = lastPaint = -1;
        // Keep the last completed measurement for the settings panel.
    }

    int fps() { return measured; }
    int target() { return rate; }

    private static int cap(int mode) {
        return mode == 3 ? 60 : mode == 2 ? 0 : mode == 1 ? 12 : 30;
    }

    boolean due(long timeMs, int choice) {
        long tick = timeMs * 60L;
        if (mode != choice || lastTick < 0 || timeMs < lastTick || timeMs - lastTick > PAUSE_MS) {
            reset();
            mode = choice;
            rate = cap(mode);
            next = tick;
        } else if (timeMs == lastTick) return false;
        lastTick = timeMs;
        if (rate == 0 || tick + TOLERANCE < next) return false;
        // Advance from the original deadline, never from a rounded 16/17 ms callback.
        // A late callback skips missed frames rather than scheduling a catch-up burst.
        long step = 60000L / rate;
        next += ((tick - next) / step + 1) * step;
        return true;
    }

    void painted(long timeMs) {
        if (rate == 0 || timeMs == lastPaint) return;
        if (lastPaint < 0 || timeMs < lastPaint || timeMs - lastPaint > PAUSE_MS) {
            firstPaint = lastPaint = timeMs;
            paintedIntervals = stable = 0;
            return;
        }
        lastPaint = timeMs;
        paintedIntervals++;
        long elapsed = timeMs - firstPaint;
        if (elapsed < SAMPLE_MS) return;
        measured = (int)((paintedIntervals * 1000L + elapsed / 2) / elapsed);
        firstPaint = timeMs;
        paintedIntervals = 0;

        // Step down after one poor two-second window. Require two healthy windows
        // to step up again so a short stall does not repeatedly change the cadence.
        int before = rate;
        if (measured * 5 < rate * 4) {
            stable = 0;
            if (rate > 15) rate = rate == 60 ? 30 : rate == 30 ? 20 : 15;
        } else if (rate < cap(mode) && measured * 10 >= rate * 9) {
            if (++stable >= 2) {
                rate = rate == 15 ? 20 : rate == 20 ? 30 : 60;
                stable = 0;
            }
        } else stable = 0;
        if (rate != before) next = timeMs * 60L + 60000L / rate;
    }
}

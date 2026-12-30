package local.simplehomelite;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.TimeZone;

/** Offline samples transcribed from the 2026 Hangzhou calendars.
 * https://www.timeanddate.com/sun/china/hangzhou?month=3 (also 6, 9, 12)
 * https://www.timeanddate.com/moon/china/hangzhou?month=3 (also 6, 9, 12)
 * Times are local UTC+8. These fixtures are not shipped in the APK.
 */
public final class SkyTest {
    private static double maxSun, maxMoon, maxAz, maxPhase;
    private static int events;

    private static void check(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }

    private static long instant(int month, int day, int hhmm) {
        Calendar c = new GregorianCalendar(TimeZone.getTimeZone("GMT+08:00"), Locale.US);
        c.clear();
        c.set(2026, month - 1, day, hhmm / 100, hhmm % 100);
        return c.getTimeInMillis();
    }

    private static double delta(double a, double b, double period) {
        double gap = Math.abs(a - b);
        return Math.min(gap, period - gap);
    }

    private static boolean up(Sky sky, int body) {
        return (body == 0 ? sky.sunAlt : sky.moonAlt) >= Sky.HORIZON;
    }

    // Expected arguments in pairs of clock time (HHmm), azimuth (deg), in order
    // sunrise, sunset, moonrise, moonset. -1 means no crossing that local day.
    private static void day(int month, int day, int... expected) {
        long start = instant(month, day, 0);
        Sky last = Sky.at(start);
        boolean[] seen = new boolean[4];
        for (int minute = 1; minute <= 1440; minute++) {
            long to = start + minute * 60000L;
            Sky now = Sky.at(to);
            check(Math.abs(now.sunAlt) <= 90 && Math.abs(now.moonAlt) <= 90, "altitudes");
            check(now.sunAz >= 0 && now.sunAz < 360 && now.moonAz >= 0 && now.moonAz < 360, "azimuths");
            check(now.phase >= 0 && now.phase < 1, "phase wraps");
            for (int body = 0; body < 2; body++) {
                boolean rising = up(now, body);
                if (rising == up(last, body)) continue;
                int index = 2 * body + (rising ? 0 : 1);
                int hhmm = expected[2 * index];
                String label = month + "/" + day + " event " + index;
                check(hhmm >= 0 && !seen[index], "Unexpected crossing " + label);
                seen[index] = true;
                long from = to - 60000, hi = to;
                while (hi - from > 500) {
                    long mid = (from + hi) / 2;
                    if (up(Sky.at(mid), body) == rising) hi = mid;
                    else from = mid;
                }
                Sky event = Sky.at(hi);
                double error = Math.abs(hi - instant(month, day, hhmm)) / 60000.0;
                double bearing = body == 0 ? event.sunAz : event.moonAz;
                double azError = delta(bearing, expected[2 * index + 1], 360);
                check(error <= (body == 0 ? 10 : 20), label + " time error " + error);
                check(azError <= 2, label + " azimuth error " + azError);
                if (body == 0) maxSun = Math.max(error, maxSun);
                else maxMoon = Math.max(error, maxMoon);
                maxAz = Math.max(azError, maxAz);
                events++;
            }
            last = now;
        }
        for (int i = 0; i < seen.length; i++) {
            check(seen[i] == (expected[i * 2] >= 0), "Missing event " + i);
        }
    }

    private static void phase(int day, int hhmm, double expected) {
        Sky sky = Sky.at(instant(3, day, hhmm));
        double error = delta(sky.phase, expected, 1.0);
        check(error < 0.005, "phase on March " + day + " was " + sky.phase);
        maxPhase = Math.max(maxPhase, error);
    }

    public static void main(String[] args) {
        day(3, 21, 602, 89, 1811, 271, 702, 75, 2042, 289);
        day(6, 19, 457, 62, 1903, 298, 914, 73, 2243, 283);
        day(6, 22, 458, 62, 1904, 298, 1217, 95, -1, -1);
        day(9, 23, 548, 89, 1755, 270, 1559, 108, 209, 248);
        day(12, 22, 651, 117, 1703, 243, 1500, 60, 441, 299);
        phase(3, 1937, 0.5);
        phase(11, 1738, 0.75);
        phase(19, 923, 0);
        phase(26, 317, 0.25);
        Sky early = Sky.at(instant(3, 20, 2000)), late = Sky.at(instant(3, 27, 2000));
        check(early.phase > 0 && early.phase < 0.25 && late.phase > 0.25 && late.phase < 0.5,
                "waxing crescent to gibbous");
        System.out.printf(Locale.US, "SkyTest: %d events, max error sun %.2f min, moon %.2f min, "
                + "azimuth %.2f deg, phase %.5f turns%n", events, maxSun, maxMoon, maxAz, maxPhase);
    }
}

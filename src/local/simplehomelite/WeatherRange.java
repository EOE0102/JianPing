package local.simplehomelite;

import java.text.SimpleDateFormat;
import java.text.ParsePosition;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A dated forecast expires independently of current conditions. */
final class WeatherRange {
    final long received, until;
    final boolean taf;
    final Weather base, combined, only;

    private WeatherRange(long now, long expires, boolean airport, int low, int high, Weather current) {
        if (!Weather.trusted(now) || expires <= now || low > high || low < -60 || high > 60)
            throw new IllegalArgumentException("Bad temperature range");
        received = now;
        until = expires;
        taf = airport;
        base = current;
        combined = current.withRange(low, high);
        only = Weather.EMPTY.withRange(low, high);
    }

    boolean valid(long now) {
        return now >= received && now < until && Weather.localDay(now) == Weather.localDay(received);
    }

    Weather merge(Weather current, long now) {
        if (current.hasRange || !valid(now)) return current;
        return current == base ? combined : current == Weather.EMPTY ? only : current;
    }

    private static long stamp(String date, String format, String zone) {
        SimpleDateFormat parser = new SimpleDateFormat(format, Locale.US);
        parser.setTimeZone(TimeZone.getTimeZone(zone));
        parser.setLenient(false);
        ParsePosition pos = new ParsePosition(0);
        Date d = parser.parse(date, pos);
        if (d == null || pos.getIndex() != date.length()) throw new IllegalArgumentException("Bad date");
        return d.getTime();
    }

    static WeatherRange city(String issue, String day, int low, int high, long now, Weather current) {
        long midnight = stamp(day, "yyyy-MM-dd", "GMT+08:00");
        long published = stamp(issue, "yyyy-MM-dd HH:mm:ss", "GMT+08:00");
        if (Weather.localDay(midnight) != Weather.localDay(now) || now < published ||
                now - published >= 36 * Weather.HOUR) throw new IllegalArgumentException("Not today's forecast");
        return new WeatherRange(now, Math.min(midnight + 24 * Weather.HOUR, published + 36 * Weather.HOUR),
                false, low, high, current);
    }

    private static final Pattern REPORT = Pattern.compile(
            "(\\d{4}/\\d{2}/\\d{2} \\d\\d:\\d\\d)\\s+TAF\\s+(?:(?:AMD|COR)\\s+)?ZSHC\\s+"
            + "(\\d{6})Z\\s+(\\d{4})/(\\d{4})\\s+");
    private static final Pattern EXTREME = Pattern.compile("\\bT([NX])(M?\\d{2})/(\\d{4})Z\\b");

    // Resolve DDHH[MM] around the actual report date, including month/year changes.
    private static long resolve(String token, long reference) {
        int day = Integer.parseInt(token.substring(0,2));
        int hour = Integer.parseInt(token.substring(2,4));
        int minute = token.length() == 6 ? Integer.parseInt(token.substring(4)) : 0;
        if (hour > 24 || minute > 59 || (hour == 24 && minute != 0))
            throw new IllegalArgumentException("Bad UTC time");
        Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US);
        cal.setTimeInMillis(reference);
        cal.add(Calendar.DATE, -2);
        for (int i=0; i<6; i++, cal.add(Calendar.DATE,1)) {
            if (cal.get(Calendar.DAY_OF_MONTH) != day) continue;
            cal.set(Calendar.HOUR_OF_DAY, 0);
            cal.set(Calendar.MINUTE, minute);
            return cal.getTimeInMillis() + hour * Weather.HOUR;
        }
        throw new IllegalArgumentException("Bad UTC day");
    }

    static WeatherRange airport(String text, long now, Weather current) {
        Matcher report = REPORT.matcher(text);
        if (!report.lookingAt() || text.contains(" CNL") || text.contains(" NIL"))
            throw new IllegalArgumentException("Unavailable TAF");
        long header = stamp(report.group(1), "yyyy/MM/dd HH:mm", "UTC");
        long issued = resolve(report.group(2), header);
        long start = resolve(report.group(3), header), end = resolve(report.group(4), header);
        if (header > now || issued > now || now - issued > 30 * Weather.HOUR ||
                now < start || now >= end || end - start > 30 * Weather.HOUR)
            throw new IllegalArgumentException("TAF out of date");
        Matcher m = EXTREME.matcher(text);
        int low = 100, high = -100;
        while (m.find()) {
            long time = resolve(m.group(3), header);
            if (time < start || time > end || Weather.localDay(time) != Weather.localDay(now)) continue;
            int degrees = Integer.parseInt(m.group(2).replace('M','-'));
            if ("N".equals(m.group(1))) low = Math.min(low, degrees);
            else high = Math.max(high, degrees);
        }
        return new WeatherRange(now, end, true, low, high, current);
    }
}

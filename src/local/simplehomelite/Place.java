package local.simplehomelite;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** One user-confirmed point. No device location or previous selections. */
final class Place {
    static final Place HANGZHOU = new Place("1808925", "杭州", "Asia/Shanghai",
            30.29365, 120.16142, "浙江省 · 杭州市");
    final String id, name, zone, label;
    final double lat, lon;
    final TimeZone tz;

    Place(String id, String name, String zone, double lat, double lon, String label) {
        if (!id.matches("[0-9]{1,12}") || !valid(name) || !valid(label)
                || !zone.matches("[A-Za-z0-9_+/-]{3,64}") || !(lat >= -90 && lat <= 90)
                || !(lon >= -180 && lon <= 180)) throw new IllegalArgumentException("Bad place");
        this.id = id;
        this.name = name;
        this.zone = zone;
        this.lat = lat;
        this.lon = lon;
        this.label = label;
        TimeZone resolved = TimeZone.getTimeZone(zone);
        // KitKat predates a few IANA renames. Never silently treat an unknown zone as UTC.
        if ("GMT".equals(resolved.getID()) && !"GMT".equals(zone)) {
            String alias = "Europe/Kyiv".equals(zone) ? "Europe/Kiev"
                    : "America/Nuuk".equals(zone) ? "America/Godthab"
                    : "Asia/Yangon".equals(zone) ? "Asia/Rangoon" : null;
            if (alias == null || "GMT".equals(TimeZone.getTimeZone(alias).getID()))
                throw new IllegalArgumentException("Unknown place timezone");
            resolved = TimeZone.getTimeZone(alias);
        }
        tz = resolved;
    }

    private static boolean valid(String text) {
        return text.length() <= 256 && text.trim().length() > 0
                && text.matches("[^\\p{Cc}\\u202a-\\u202e\\u2066-\\u2069]+");
    }

    boolean hangzhou() {
        return "1808925".equals(id) || "1808926".equals(id);
    }

    String encode() {
        return id + "\t" + name + "\t" + zone + "\t" + lat + "\t" + lon + "\t" + label;
    }

    static Place decode(String value) {
        String[] f = value.split("\t", -1);
        if (f.length != 6) throw new IllegalArgumentException("Incomplete place");
        return new Place(f[0], f[1], f[2], Double.parseDouble(f[3]), Double.parseDouble(f[4]), f[5]);
    }

    static long day(long wall, TimeZone zone) {
        return (wall + zone.getOffset(wall)) / 86400000L;
    }

    String date(long wall, String pattern) {
        SimpleDateFormat fmt = new SimpleDateFormat(pattern, Locale.CHINA);
        fmt.setTimeZone(tz);
        return fmt.format(new Date(wall));
    }
}

package local.simplehomelite;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Only the current ZSHC observation, never METAR trend forecasts or preceding conditions. */
final class WeatherMetar {
    private static final Pattern HEADER = Pattern.compile(
            "(\\d{4})/(\\d{2})/(\\d{2}) (\\d{2}):(\\d{2})\\s+(?:METAR |SPECI )?ZSHC (\\d{6})Z\\s+");
    private static final Pattern WIND = Pattern.compile("(\\d{3}|VRB)(\\d{2,3})(?:G(\\d{2,3}))?(MPS|KT)");
    private static final Pattern TEMP = Pattern.compile("(M?\\d{2})/(?:M?\\d{2}|//)?");
    private static final Pattern SKY = Pattern.compile("(FEW|SCT|BKN|OVC)(?:\\d{3}|///)(?:CB|TCU|///)?");
    private static final Pattern PRECIP = Pattern.compile("([-+]?)(FZ|SH|TS)?((?:RA|DZ|SN|SG|GR|GS){1,3})");

    static Weather.Sample parse(String text, long fetched) {
        Matcher header = HEADER.matcher(text);
        if (!header.lookingAt() || !header.group(6).equals(header.group(3) + header.group(4)
                + header.group(5))) throw new IllegalArgumentException("Unexpected station or report time");
        Calendar utc = new GregorianCalendar(TimeZone.getTimeZone("UTC"), Locale.US);
        utc.clear();
        utc.setLenient(false);
        utc.set(Integer.parseInt(header.group(1)), Integer.parseInt(header.group(2)) - 1,
                Integer.parseInt(header.group(3)), Integer.parseInt(header.group(4)),
                Integer.parseInt(header.group(5)));
        long measured = utc.getTimeInMillis();
        int cloud = -1, code = -1;
        String condition = "";
        float speed = -1, gust = -1, direction = -1, current = Float.NaN;
        for (String token : text.substring(header.end()).split("\\s+|=")) {
            if ("RMK".equals(token) || "NOSIG".equals(token) || "BECMG".equals(token)
                    || "TEMPO".equals(token) || token.startsWith("PROB") || token.startsWith("FM")) break;
            if ("NIL".equals(token)) throw new IllegalArgumentException("No observation");
            Matcher m = WIND.matcher(token);
            if (m.matches()) {
                float factor = "KT".equals(m.group(4)) ? .514444f : 1;
                speed = factor * Integer.parseInt(m.group(2));
                if (m.group(3) != null) gust = factor * Integer.parseInt(m.group(3));
                if (!"VRB".equals(m.group(1))) direction = Integer.parseInt(m.group(1));
                continue;
            }
            m = TEMP.matcher(token);
            if (m.matches()) {
                current = Integer.parseInt(m.group(1).replace('M', '-'));
                break; // End of observed weather; pressure and trend groups follow.
            }
            m = SKY.matcher(token);
            if (m.matches()) {
                String amount = m.group(1);
                // Midpoints of reported octa ranges for drawing only. NSC/CAVOK do not mean clear sky.
                cloud = Math.max(cloud, "OVC".equals(amount) ? 100 : "BKN".equals(amount) ? 75
                        : "SCT".equals(amount) ? 44 : 19);
                continue;
            }
            if (code >= 51) continue;
            m = PRECIP.matcher(token);
            if (m.matches()) {
                boolean light = "-".equals(m.group(1)), heavy = "+".equals(m.group(1));
                String kind = m.group(2), water = m.group(3);
                if ("TS".equals(kind) && water.contains("RA")) {
                    code = water.contains("GR") || water.contains("GS") ? (heavy ? 99 : 96) : heavy ? 97 : 95;
                    condition = code == 99 || code == 96 ? "雷雨伴冰雹" : Weather.description(code);
                } else if (water.contains("SN") && water.contains("RA")) {
                    // The first type predominates. Keep the mixed observation in the label.
                    code = (water.startsWith("RA") ? 63 : 73) + (light ? -2 : heavy ? 2 : 0);
                    condition = "雨夹雪";
                } else if (water.contains("SN") || water.contains("SG")) {
                    code = water.contains("SG") ? 77 : "SH".equals(kind) ? (heavy ? 86 : 85)
                            : light ? 71 : heavy ? 75 : 73;
                    condition = code == 85 && !light ? "阵雪" : Weather.description(code);
                } else if (water.contains("RA") || water.contains("DZ")) {
                    boolean fine = water.contains("DZ");
                    if ("FZ".equals(kind)) code = (fine ? 56 : 66) + (heavy ? 1 : 0);
                    else if ("SH".equals(kind)) code = light ? 80 : heavy ? 82 : 81;
                    else code = (fine ? 53 : 63) + (light ? -2 : heavy ? 2 : 0);
                    condition = "FZ".equals(kind) && !light && !heavy ? (fine ? "冻细雨" : "冻雨")
                            : Weather.description(code);
                }
            } else if ("BR".equals(token) || "FG".equals(token) || "FZFG".equals(token)) {
                code = 45;
                condition = "BR".equals(token) ? "轻雾" : "FG".equals(token) ? "雾" : "冻雾";
            }
        }
        if (code == -1 && cloud >= 0) {
            code = cloud == 100 ? 3 : cloud == 19 ? 1 : 2;
            condition = Weather.description(code);
        }
        Weather report = new Weather(code, cloud, speed, gust, direction, current,
                Float.NaN, Float.NaN, condition);
        Weather.Sample result = new Weather.Sample(measured, fetched, 0L, report);
        if (result.at(fetched) == Weather.EMPTY || report.line(2).length() == 0)
            throw new IllegalArgumentException("Stale or incomplete observation");
        return result;
    }
}

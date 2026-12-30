package local.simplehomelite;

/** Units are Celsius, m/s and degrees from north. The same snapshot drives text and scenery. */
final class Weather {
    static final long HOUR = 3600000L;
    static final Weather EMPTY = new Weather(-1, -1, -1, -1, -1, Float.NaN, Float.NaN, Float.NaN);
    final int code, cloud;
    final float wind, gust, direction;
    final boolean airport, hasRange;
    private final String city, observation;
    private final float current;
    private final String[] lines;

    Weather(int code, int cloud, float wind, float gust, float direction,
            float current, float low, float high) {
        this(code, cloud, wind, gust, direction, current, low, high, null);
    }

    Weather(int code, int cloud, float wind, float gust, float direction,
            float current, float low, float high, String airportObservation) {
        this(code, cloud, wind, gust, direction, current, low, high, airportObservation, "杭州");
    }

    Weather(int code, int cloud, float wind, float gust, float direction, float current,
            float low, float high, String airportObservation, String city) {
        this.city = city;
        airport = airportObservation != null;
        observation = airportObservation;
        this.current = current;
        String name = airport ? airportObservation : description(code);
        this.code = description(code).length() == 0 ? -1 : code;
        this.cloud = cloud >= 0 && cloud <= 100 ? cloud : -1;
        this.wind = wind >= 0 && wind <= 120 ? wind : -1;
        this.gust = gust >= 0 && gust <= 150 ? gust : -1;
        this.direction = direction >= 0 && direction <= 360 ? direction : -1;
        String now = validTemp(current) ? Math.round(current) + "°C" : "";
        String range = validTemp(low) && validTemp(high) && low <= high
                ? Math.round(low) + "～" + Math.round(high) + "°C" : "";
        hasRange = range.length() != 0;
        lines = new String[] { format(name, now), format(name, range),
                format(name, now.length() > 0 && range.length() > 0
                        ? now + "  今日 " + range : now + range), format(name, "") };
    }

    private Weather(Weather currentOnly) {
        city = currentOnly.city;
        airport = currentOnly.airport;
        observation = currentOnly.observation;
        current = currentOnly.current;
        hasRange = false;
        code = currentOnly.code;
        cloud = currentOnly.cloud;
        wind = currentOnly.wind;
        gust = currentOnly.gust;
        direction = currentOnly.direction;
        String[] old = currentOnly.lines;
        lines = new String[] {old[0], old[3], old[0], old[3]};
    }

    private static boolean validTemp(float value) { return value >= -60 && value <= 60; }

    private String format(String name, String degrees) {
        if (name.length() == 0 && degrees.length() == 0) return "";
        return city + (name.length() == 0 ? "" : "  " + name)
                + (degrees.length() == 0 ? "" : "  " + degrees);
    }

    String line(int mode) { return lines[mode >= 0 && mode < lines.length ? mode : 0]; }

    Weather withRange(int low, int high) {
        return new Weather(code, cloud, wind, gust, direction, current, low, high, observation, city);
    }

    // Reject the TV's pre-sync factory date and implausible years.
    static boolean trusted(long time) { return time >= 1767225600000L && time < 4102444800000L; }

    static long localDay(long time) { return (time + 8 * HOUR) / (24 * HOUR); }

    static final class Sample {
        final long measured, fetched, forecastDay;
        final Weather full, currentOnly;
        private final java.util.TimeZone zone;

        Sample(long measured, long fetched, long midnight, Weather full) {
            this(measured, fetched, midnight, full, java.util.TimeZone.getTimeZone("Asia/Shanghai"));
        }

        Sample(long measured, long fetched, long midnight, Weather full, java.util.TimeZone zone) {
            this.zone = zone;
            this.measured = measured;
            this.fetched = fetched;
            forecastDay = trusted(midnight) && (midnight + zone.getOffset(midnight)) % (24 * HOUR) == 0
                    ? Place.day(midnight, zone) : -1;
            this.full = full;
            currentOnly = new Weather(full);
        }

        Weather at(long now) {
            if (!trusted(now) || !trusted(measured) || !trusted(fetched) || fetched > now
                    || measured > fetched || now - measured >= 2 * HOUR) return EMPTY;
            return Place.day(now, zone) == forecastDay ? full : currentOnly;
        }
    }

    // Open-Meteo weather_code, https://open-meteo.com/en/docs
    static String description(int code) {
        switch (code) {
            case 0: return "晴";
            case 1: return "少云";
            case 2: return "多云";
            case 3: return "阴";
            case 45: return "雾";
            case 48: return "雾伴雾凇";
            case 51: return "零星细雨";
            case 53: return "细雨";
            case 55: return "密集细雨";
            case 56: return "轻微冻细雨";
            case 57: return "较强冻细雨";
            case 61: return "小雨";
            case 63: return "中雨";
            case 65: return "大雨";
            case 66: return "小冻雨";
            case 67: return "强冻雨";
            case 71: return "小雪";
            case 73: return "中雪";
            case 75: return "大雪";
            case 77: return "米雪";
            case 80: return "小阵雨";
            case 81: return "中阵雨";
            case 82: return "强阵雨";
            case 85: return "小阵雪";
            case 86: return "强阵雪";
            case 95: return "雷雨";
            case 96: return "雷雨伴小冰雹";
            case 97: return "强雷雨";
            case 99: return "雷雨伴强冰雹";
            default: return "";
        }
    }
}

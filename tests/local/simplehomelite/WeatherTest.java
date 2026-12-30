package local.simplehomelite;

import java.util.HashSet;

public final class WeatherTest {
    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }

    public static void main(String[] args) {
        int[] codes = {0,1,2,3,45,48,51,53,55,56,57,61,63,65,66,67,71,73,75,77,80,81,82,
                85,86,95,96,97,99};
        HashSet<String> seen = new HashSet<String>();
        for (int code : codes) {
            Weather w = new Weather(code, 61, 4, 7, 30, 18, 11, 25);
            check(w.code == code && seen.add(w.line(3)) && w.line(3).startsWith("杭州  "),
                    "code " + code);
        }
        check(seen.size() == 29, "supported code count");
        for (int i = 0; i < 100; ++i) {
            if (java.util.Arrays.binarySearch(codes, i) < 0)
                check(Weather.description(i).length() == 0, "unsupported code " + i);
        }
        Weather w = new Weather(61, 80, 4, 8, 90, 3.1f, -1.8f, 14.4f);
        check(w.line(0).equals("杭州  小雨  3°C"), "current");
        check(w.line(1).equals("杭州  小雨  -2～14°C"), "range");
        check(w.line(2).equals("杭州  小雨  3°C  今日 -2～14°C"), "both");
        check(w.line(3).equals("杭州  小雨"), "no temperature");
        check(w.wind == 4 && w.gust == 8 && w.direction == 90 && w.cloud == 80, "wind and cloud");
        Weather missing = new Weather(112, 200, Float.NaN, 900, -55, Float.NaN, 2, -8);
        check(missing.code == -1 && missing.wind == -1 && missing.direction == -1
                && missing.gust == -1 && missing.cloud == -1, "unknown values");
        for (int i = 0; i < 4; ++i)
            check(missing.line(i).equals("") && Weather.EMPTY.line(i).equals(""), "empty " + i);
        Weather freezing = new Weather(44, 35, 0, 0, 0, 0, Float.NaN, 3);
        check(freezing.line(2).equals("杭州  0°C") && freezing.line(1).equals(""), "zero vs missing");
        long h = Weather.HOUR;
        long midnight = 1798560000000L; // 2026-12-30 00:00 in Hangzhou
        long measured = midnight - h / 4, fetched = measured + 1000;
        Weather.Sample s = new Weather.Sample(measured, fetched, midnight - 24*h, w);
        check(s.at(midnight - 1) == w, "before midnight");
        check(s.at(midnight).line(1).equals(w.line(3)) && s.at(midnight).line(2).equals(w.line(0)),
                "yesterday's forecast hidden without losing current");
        check(s.at(fetched - 1) == Weather.EMPTY && s.at(1) == Weather.EMPTY, "clock rollback");
        check(s.at(measured + 2*h - 1).code == 61 && s.at(measured + 2*h) == Weather.EMPTY, "expiry");
        check(new Weather.Sample(fetched + 1, fetched, midnight, w).at(midnight) == Weather.EMPTY,
                "future measurement");
        check(new Weather.Sample(measured, fetched, 0, w).at(fetched).line(2).equals(w.line(0)),
                "missing daily timestamp");
        airportChecks();
        forecastChecks();
        System.out.println("WeatherTest OK: 29 codes, 4 modes, units, midnight, expiry, ZSHC, TAF, WMO");
    }

    private static void forecastChecks() {
        long now = 1798569000000L, h = Weather.HOUR;
        String report = "2026/12/29 18:12\nTAF ZSHC 291501Z 2918/3018 09003MPS 3000 BR SCT030 ";
        Weather base = WeatherMetar.parse("2026/12/29 18:30\nZSHC 291830Z 00000MPS 4000 BR NSC 06/04",
                now).at(now);
        WeatherRange pair = WeatherRange.airport(report + "TX14/3006Z TN04/2921Z", now, base);
        check(pair.merge(base, now).line(1).equals("杭州  轻雾  4～14°C"), "TAF same day");
        check(pair.merge(base, now).line(2).equals("杭州  轻雾  6°C  今日 4～14°C"), "current plus pair");
        check(pair.merge(Weather.EMPTY, now+3*h).line(1).equals("杭州  4～14°C"), "range independent");
        check(pair.merge(Weather.EMPTY, now+22*h) == Weather.EMPTY, "midnight reset");
        check(!pair.valid(now - 1), "forecast rollback");
        for (String broken : new String[]{"TX14/3006Z", "TX14/3006Z TN04/3017Z", "TX01/3006Z TN04/2921Z"}) {
            try { WeatherRange.airport(report + broken, now, base); throw new AssertionError(broken); }
            catch (IllegalArgumentException ok) { }
        }
        WeatherRange next = WeatherRange.airport("2026/12/31 18:12\nTAF ZSHC 311501Z 3118/0118 "
                + "TX05/0106Z TNM03/3121Z", now + 48*h, base);
        check(next.merge(base, now+48*h).line(1).contains("-3～5°C"), "year rollover");
        WeatherRange city = WeatherRange.city("2026-12-29 20:00:00", "2026-12-30", -1, 17, now, base);
        check(city.merge(base, now).line(1).contains("-1～17°C") && !city.valid(now + 22*h), "WMO");
    }

    private static void airportChecks() {
        long utc = 1798569000000L;  // 2026-12-29 18:30 UTC
        String header = "2026/12/29 18:30\r\nZSHC 291830Z ";
        String report = header + "06002MPS 4000 BR NSC 06/04 Q1024 NOSIG";
        Weather.Sample airport = WeatherMetar.parse(report, utc + 30_000);
        Weather mist = airport.at(utc + 30_000);
        check(airport.measured == utc && mist.airport && mist.code == 45, "station and UTC");
        check(mist.wind == 2 && mist.direction == 60 && mist.cloud == -1, "airport wind, NSC");
        check(mist.line(0).equals("杭州  轻雾  6°C")
                && mist.line(2).equals(mist.line(0)) && mist.line(1).equals(mist.line(3))
                && mist.line(1).equals("杭州  轻雾"), "no invented daily range");
        Weather snow = WeatherMetar.parse(header + "VRB12G20KT 2000 -SN FEW008 OVC017 M02/M05 Q1020 "
                + "TEMPO TSRA", utc).at(utc);
        check(snow.code == 71 && snow.cloud == 100 && snow.direction == -1
                && Math.abs(snow.wind - 6.17f) < .02f && Math.abs(snow.gust - 10.29f) < .02f
                && snow.line(0).contains("-2°C"), "light snow, wind, gust and temp");
        Weather unknown = WeatherMetar.parse(header + "AUTO 00000MPS CAVOK 00/M02 Q1004 BECMG RA",
                utc).at(utc);
        check(unknown.code == -1 && unknown.line(0).equals("杭州  0°C")
                && unknown.line(3).length() == 0, "CAVOK, zero and trend");
        String[] tokens = {"FG", "FZFG", "-RA", "RA", "+RA", "SHRA", "-DZ",
                "FZRA", "SN", "+SN", "+SHSN", "TSRA", "+TSRA", "TSRAGR", "RASN"};
        int[] codes = {45,45,61,63,65,81,51,66,73,75,86,95,97,96,63};
        for (int i = 0; i < tokens.length; ++i) {
            Weather wet = WeatherMetar.parse(header + "10004MPS 0600 " + tokens[i]
                    + " BKN005 03/02 Q1001", utc).at(utc);
            check(wet.code == codes[i], "weather group " + tokens[i]);
        }
        reject(report, utc - 1);
        reject(report, utc + 2 * Weather.HOUR);
        reject(report.replace("ZSHC", "ZSPD"), utc);
        reject(report.replace("291830", "291831"), utc);
        reject(report.replace("12/29", "13/29"), utc);
        reject(header + "NIL", utc);
        reject(header + "00000MPS 9999 NSC TEMPO +RA", utc);
        reject("<html>Bad gateway</html>", utc);
    }

    private static void reject(String input, long now) {
        try {
            WeatherMetar.parse(input, now);
            throw new AssertionError("accepted invalid observation " + input);
        } catch (IllegalArgumentException expected) {
            // Correct station but missing or invalid data must not be painted.
        }
    }
}

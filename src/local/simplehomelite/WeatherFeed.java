package local.simplehomelite;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.security.GeneralSecurityException;
import javax.net.ssl.SSLException;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Process-wide snapshot for both Home windows. No alarm, service or polling worker. */
final class WeatherFeed {
    private static volatile Weather.Sample sample;
    private static volatile WeatherRange range;
    private static volatile String rangeError = "";
    private static volatile String error = "";
    private static volatile boolean busy;
    private static long nextCheck;

    // Only visible pages ask for fresh data. Both preferences and HTTPS run on the worker.
    static synchronized Weather get(Context context, long now) {
        if (!Weather.trusted(now)) return Weather.EMPTY;
        long elapsed = SystemClock.elapsedRealtime();
        if (!busy && elapsed >= nextCheck) {
            final Context app = context.getApplicationContext();
            busy = true;
            nextCheck = elapsed + Weather.HOUR;
            new Thread("WestLakeWeather") {
                public void run() {
                    try {
                        update(app);
                    } catch (RuntimeException e) {
                        error = "天气缓存异常";
                    } finally {
                        busy = false;
                    }
                }
            }.start();
        }
        return peek(now);
    }

    static Weather peek(long now) {
        Weather.Sample saved = sample;
        Weather current = saved == null ? Weather.EMPTY : saved.at(now);
        WeatherRange extra = range;
        return extra == null ? current : extra.merge(current, now);
    }

    static String status(Context context, long now) {
        if (!Weather.trusted(now)) return "等待电视校时";
        Weather.Sample saved = sample;
        String note = busy ? "正在更新" : error;
        WeatherRange extra = range;
        String forecast = extra != null && extra.valid(now) ? extra.taf ? "机场预报" : "WMO预报"
                : "无高低温" + (busy ? "" : rangeError);
        if (saved == null || saved.at(now) == Weather.EMPTY)
            return (note.length() > 0 ? note : saved == null ? "等待获取天气" : "天气已过期") + " · " + forecast;
        long minute = (saved.measured / 60000L + 480) % 1440;
        String stamp = two(minute / 60) + ":" + two(minute % 60);
        String source = saved.full.airport ? "萧山机场" : "Open-Meteo";
        return source + " " + stamp + (saved.at(now).hasRange ? "" : " · " + forecast)
                + (note.length() == 0 ? "" : " · " + note);
    }

    private static String two(long n) { return n < 10 ? "0" + n : Long.toString(n); }

    private static void update(Context app) {
        SharedPreferences store = app.getSharedPreferences("weather_hangzhou_v1", Context.MODE_PRIVATE);
        long now = System.currentTimeMillis();
        if (!Weather.trusted(now)) {
            synchronized (WeatherFeed.class) { nextCheck = 0; }
            return;
        }
        long fetched = store.getLong("fetched", 0);
        if (sample == null && fetched > 0 && fetched <= now && now - fetched < 2 * Weather.HOUR) {
            try {
                String old = store.getString("data", "");
                Weather.Sample cached = store.getBoolean("airport", false)
                        ? WeatherMetar.parse(old, fetched) : parse(old, fetched);
                if (cached.at(now) != Weather.EMPTY) sample = cached;
            } catch (JSONException ignored) {
                // Ignore corrupt cached JSON.
            } catch (IllegalArgumentException ignored) {
                // Ignore corrupt cached station reports.
            }
        }
        // Preserve the v1.2.0 attempt timestamp. Its failed calls did not save the reason.
        String primary = refresh(store, false);
        if (primary.length() == 0) {
            error = "";
        } else {
            String backup = refresh(store, true);
            error = "主源" + primary + (backup.length() == 0 ? "" : " · 机场" + backup);
        }
        updateRange(store);
    }

    static WeatherRange parseRange(String payload, boolean taf, long now, Weather base) throws JSONException {
        if (taf) return WeatherRange.airport(payload, now, base);
        JSONObject city = new JSONObject(payload).getJSONObject("city");
        JSONObject forecast = city.getJSONObject("forecast");
        if (whole(city, "cityId") != 556 || !"Hangzhou".equals(city.opt("cityName"))
                || !"+0800".equals(city.opt("timeZone")) || !"Local".equals(forecast.opt("timeZone")))
            throw new JSONException("Unexpected WWIS city");
        JSONArray days = forecast.getJSONArray("forecastDay");
        for (int i=0; i<days.length(); i++) {
            JSONObject day = days.getJSONObject(i);
            try {
                return WeatherRange.city(forecast.getString("issueDate"), day.getString("forecastDate"),
                        Integer.parseInt(day.optString("minTemp")), Integer.parseInt(day.optString("maxTemp")),
                        now, base);
            } catch (IllegalArgumentException ignored) { /* Only accept today's valid pair. */ }
        }
        throw new JSONException("No temperature pair");
    }

    private static void updateRange(SharedPreferences store) {
        long now = System.currentTimeMillis();
        Weather base = sample == null ? Weather.EMPTY : sample.at(now);
        if (base.hasRange || !Weather.trusted(now)) return;
        long saved = store.getLong("rangeTime", 0);
        if (saved > 0 && saved <= now && Weather.localDay(saved) == Weather.localDay(now)) {
            try {
                WeatherRange cached = parseRange(store.getString("rangeText", ""),
                        store.getBoolean("rangeTaf", false), saved, base);
                if (cached.valid(now)) {
                    range = cached;
                    return;
                }
            } catch (JSONException ignored) {
            } catch (IllegalArgumentException ignored) {
            }
        }
        long last = store.getLong("rangeAttempt", 0);
        if (last <= now && now - last < Weather.HOUR) {
            rangeError = store.getString("rangeFailure", "待重试");
            synchronized (WeatherFeed.class) {
                nextCheck = Math.min(nextCheck, SystemClock.elapsedRealtime() + Weather.HOUR - (now - last));
            }
            return;
        }
        if (!store.edit().putLong("rangeAttempt", now).commit()) {
            rangeError = "缓存异常";
            return;
        }
        String detail = "";
        for (int i=0; i<2; i++) {
            boolean taf = i == 1;
            try {
                String text = WeatherHttps.range(taf);
                long received = System.currentTimeMillis();
                range = parseRange(text, taf, received, base);
                rangeError = "";
                store.edit().putLong("rangeTime", received).putString("rangeText", text)
                        .putBoolean("rangeTaf", taf).remove("rangeFailure").apply();
                return;
            } catch (SSLException e) {
                detail += taf ? "机场TLS" : "WMO握手/";
            } catch (GeneralSecurityException e) {
                detail += taf ? "机场证书" : "WMO证书/";
            } catch (IOException e) {
                detail += taf ? "机场断连" : "WMO断连/";
            } catch (JSONException e) {
                detail += "WMO缺报/";
            } catch (IllegalArgumentException e) {
                detail += taf ? "机场缺报" : "WMO缺报/";
            } catch (RuntimeException e) {
                detail += taf ? "机场异常" : "WMO异常/";
            }
        }
        rangeError = " " + detail;
        store.edit().putString("rangeFailure", rangeError).apply();
    }

    private static final long[] retryAfter = new long[2]; // Only accessed by the single worker.

    private static String refresh(SharedPreferences store, boolean airport) {
        String key = airport ? "stationAttempt" : "attempt";
        int index = airport ? 1 : 0;
        long now = System.currentTimeMillis(), elapsed = SystemClock.elapsedRealtime();
        if (!Weather.trusted(now)) return "待校时";
        long attempt = store.getLong(key, 0);
        long remaining = retryAfter[index] - elapsed;
        if (now >= attempt) remaining = Math.max(remaining, Weather.HOUR - (now - attempt));
        if (remaining > 0) {
            synchronized (WeatherFeed.class) {
                nextCheck = Math.min(nextCheck, elapsed + remaining);
            }
            Weather.Sample saved = sample;
            if (saved != null && saved.full.airport == airport && saved.fetched >= attempt
                    && saved.at(now) != Weather.EMPTY) return "";
            return store.getString(key + "Error", "暂不可用");
        }
        // Persist each source independently before starting I/O, even on connection errors.
        retryAfter[index] = elapsed + Weather.HOUR;
        if (!store.edit().putLong(key, now).remove(key + "Error").commit()) return "缓存异常";
        String failure;
        try {
            String payload = airport ? WeatherHttps.airport() : WeatherHttps.download();
            long received = System.currentTimeMillis();
            Weather.Sample result = airport ? WeatherMetar.parse(payload, received) : parse(payload, received);
            sample = result;
            store.edit().putLong("fetched", received).putString("data", payload)
                    .putBoolean("airport", airport).apply();
            return "";
        } catch (SSLException e) {
            failure = "TLS失败";
        } catch (GeneralSecurityException e) {
            failure = "证书异常";
        } catch (SocketTimeoutException e) {
            failure = "超时";
        } catch (IOException e) {
            failure = "连接失败";
        } catch (JSONException e) {
            failure = "数据无效";
        } catch (IllegalArgumentException e) {
            failure = "数据无效";
        } catch (RuntimeException e) {
            failure = "更新失败";
        }
        store.edit().putString(key + "Error", failure).apply();
        return failure;
    }

    static Weather.Sample parse(String payload, long fetched) throws JSONException {
        JSONObject root = new JSONObject(payload);
        if (whole(root, "utc_offset_seconds") != 28800 || !"Asia/Shanghai".equals(root.opt("timezone")))
            throw new JSONException("Unexpected time zone");
        JSONObject c = root.getJSONObject("current");
        JSONObject d = root.optJSONObject("daily");
        JSONObject cu = root.getJSONObject("current_units");
        JSONObject du = root.optJSONObject("daily_units");
        if (!"unixtime".equals(cu.opt("time"))) throw new JSONException("Unexpected time units");
        long measured = epoch(c.opt("time"));
        long midnight = du != null && "unixtime".equals(du.opt("time")) ? epoch(first(d, "time")) : 0;
        Weather weather = new Weather(
                "wmo code".equals(cu.opt("weather_code")) ? whole(c, "weather_code") : -1,
                "%".equals(cu.opt("cloud_cover")) ? whole(c, "cloud_cover") : -1,
                read(c, cu, "wind_speed_10m", "m/s"), read(c, cu, "wind_gusts_10m", "m/s"),
                read(c, cu, "wind_direction_10m", "°"), read(c, cu, "temperature_2m", "°C"),
                read(d, du, "temperature_2m_min", "°C"), read(d, du, "temperature_2m_max", "°C"));
        Weather.Sample data = new Weather.Sample(measured, fetched, midnight, weather);
        if (data.at(fetched) == Weather.EMPTY || data.at(fetched).line(2).length() == 0)
            throw new JSONException("Incomplete or stale forecast");
        return data;
    }

    private static Object first(JSONObject obj, String key) {
        JSONArray values = obj == null ? null : obj.optJSONArray(key);
        return values == null ? null : values.opt(0);
    }

    private static double number(Object value) {
        return value instanceof Number ? ((Number) value).doubleValue() : Double.NaN;
    }

    private static long epoch(Object value) {
        double seconds = number(value);
        return seconds == (long) seconds && seconds > 0 && seconds < 4102444800L
                ? (long) seconds * 1000L : 0;
    }

    private static int whole(JSONObject data, String key) {
        double value = number(data.opt(key));
        return value == (int) value ? (int) value : -1;
    }

    private static float read(JSONObject data, JSONObject units, String key, String expected) {
        if (data == null || units == null || !expected.equals(units.opt(key))) return Float.NaN;
        Object value = data.opt(key);
        return (float) number(value instanceof JSONArray ? first(data, key) : value);
    }
}

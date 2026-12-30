package local.simplehomelite;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.security.GeneralSecurityException;
import java.util.TimeZone;
import javax.net.ssl.SSLException;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Selection and both feeds are a single generation, guarded by WeatherFeed.class.
 * Every change, including A -> B -> A, retires the old workers and their cache keys. */
final class WeatherFeed {
    private static final class Feed {
        final Place point;
        final String key;
        Weather.Sample sample;
        boolean busy, restored;
        long next;
        long dateDay = Long.MIN_VALUE;
        String dateLabel, cachedLine;
        Weather cachedWeather;
        int cachedMode;
        String error = "";

        Feed(Place point, String key) { this.point = point; this.key = key; }
        Weather peek(long now) { return sample == null ? Weather.EMPTY : sample.at(now); }
    }

    private static SharedPreferences store;
    private static Feed primary, lake;

    static synchronized Place selected(Context context) {
        if (store == null) {
            store = context.getApplicationContext().getSharedPreferences("weather_v2", Context.MODE_PRIVATE);
            // v1.2.2's fixed location was never chosen by the user. Never import its report.
            try {
                String saved = store.getString("point", "");
                if (!saved.isEmpty()) reset(Place.decode(saved));
            } catch (RuntimeException invalid) {
                store.edit().clear().apply();
            }
        }
        return primary == null ? null : primary.point;
    }

    private static void reset(Place point) {
        primary = point == null ? null : new Feed(point, "city_");
        lake = point == null || point.hangzhou() ? primary : new Feed(Place.HANGZHOU, "lake_");
    }

    static synchronized void choose(Context context, Place point) {
        Place old = selected(context);
        if (old != null && point != null && old.encode().equals(point.encode())) return;
        long pause = store.getLong("limited", 0);
        SharedPreferences.Editor edit = store.edit().clear();
        if (point != null) edit.putString("point", point.encode());
        if (pause > 0) edit.putLong("limited", pause);
        edit.apply();
        reset(point);
    }

    static synchronized Weather get(Context context, long now) {
        if (selected(context) == null || !Weather.trusted(now)) return Weather.EMPTY;
        request(primary);
        return primary.peek(now);
    }

    static synchronized Weather scene(Context context, long now, boolean hangzhou) {
        Weather chosen = get(context, now);
        if (!hangzhou || primary == null || lake == primary || !Weather.trusted(now)) return chosen;
        request(lake);
        return lake.peek(now);
    }

    static synchronized Weather peek(long now) {
        return primary == null ? Weather.EMPTY : primary.peek(now);
    }

    static synchronized String line(Context context, long now, int mode, TimeZone clock) {
        Place p = selected(context);
        if (p == null || !Weather.trusted(now)) return "";
        Weather current = primary.peek(now);
        String line = current.line(mode);
        if (line.isEmpty()) line = p.name;
        long local = Place.day(now, p.tz);
        if (local == Place.day(now, clock == null ? TimeZone.getDefault() : clock)) return line;
        if (primary.dateDay != local) {
            primary.dateDay = local;
            primary.dateLabel = p.name + "  " + p.date(now, "M月d日");
            primary.cachedWeather = null;
        }
        if (primary.cachedWeather != current || primary.cachedMode != mode) {
            primary.cachedMode = mode;
            primary.cachedWeather = current;
            primary.cachedLine = primary.dateLabel + line.substring(p.name.length());
        }
        return primary.cachedLine;
    }

    static synchronized String status(Context context, long now) {
        Place p = selected(context);
        if (p == null) return "未设置城市 · 离线";
        if (!Weather.trusted(now)) return "等待电视校时";
        Weather w = primary.peek(now);
        String note = primary.busy ? "正在更新" : primary.error;
        if (w == Weather.EMPTY) return note.isEmpty() ? "等待获取天气" : note;
        return "Open-Meteo " + p.date(primary.sample.measured, "HH:mm")
                + (w.hasRange ? "" : " · 暂无高低温") + (note.isEmpty() ? "" : " · " + note);
    }

    private static void request(final Feed feed) {
        if (feed.busy || SystemClock.elapsedRealtime() < feed.next) return;
        feed.busy = true;
        new Thread("JianPingWeather") {
            public void run() {
                try {
                    update(feed);
                } catch (Exception e) {
                    synchronized (WeatherFeed.class) {
                        if (feed != primary && feed != lake) return;
                        if (e instanceof WeatherHttps.Limited) {
                            feed.error = "服务限流，已暂停请求";
                            limited();
                        } else if (e instanceof SSLException || e instanceof GeneralSecurityException)
                            feed.error = "天气安全连接失败";
                        else if (e instanceof SocketTimeoutException) feed.error = "天气连接超时";
                        else if (e instanceof IOException) feed.error = "天气服务不可用";
                        else feed.error = "天气数据无效";
                        // Retry temporary transport errors after five minutes. A service
                        // rate limit instead uses the full persisted cooldown.
                        if (e instanceof IOException && !(e instanceof WeatherHttps.Limited)) {
                            feed.next = SystemClock.elapsedRealtime() + 300000L;
                            store.edit().putLong(feed.key + "retry", System.currentTimeMillis() + 300000L).apply();
                        }
                    }
                } finally {
                    synchronized (WeatherFeed.class) { feed.busy = false; }
                }
            }
        }.start();
    }

    static synchronized void limited() {
        if (store != null) store.edit().putLong("limited", System.currentTimeMillis() + 24 * Weather.HOUR).apply();
    }

    static synchronized long paused() {
        long left = store.getLong("limited", 0) - System.currentTimeMillis();
        return left > 0 && left <= 24 * Weather.HOUR ? left : 0;
    }

    private static void update(Feed feed) throws Exception {
        String key = feed.key;
        long now = System.currentTimeMillis();
        Weather.Sample restored = null;
        if (!feed.restored) {
            long fetched = store.getLong(key + "time", 0);
            if (fetched > 0 && fetched <= now && now - fetched < 2 * Weather.HOUR) {
                try {
                    restored = parse(store.getString(key + "data", ""), fetched, feed.point);
                } catch (JSONException invalid) { /* Discard damaged or obsolete cached data. */ }
            }
        }
        synchronized (WeatherFeed.class) {
            if (feed != primary && feed != lake) return;
            if (!feed.restored) {
                feed.restored = true;
                feed.sample = restored;
            }
            long elapsed = SystemClock.elapsedRealtime();
            long age = now - store.getLong(key + "attempt", 0);
            long wait = paused();
            if (wait > 0) feed.error = "服务限流，已暂停请求";
            long retry = store.getLong(key + "retry", 0);
            if (retry > 0 && age >= 0) wait = Math.max(wait, Math.min(300000L, retry - now));
            else if (age >= 0) wait = Math.max(wait, Weather.HOUR - age);
            if (wait > 0 && restored == null && feed.error.isEmpty()) feed.error = "暂未获取天气，稍后重试";
            feed.next = elapsed + (wait > 0 ? wait : Weather.HOUR);
            if (wait > 0 || !Weather.trusted(now)) return;
            store.edit().remove(key + "retry").putLong(key + "attempt", now).apply();
        }
        String payload = WeatherHttps.download(feed.point);
        long fetched = System.currentTimeMillis();
        Weather.Sample result = parse(payload, fetched, feed.point);
        synchronized (WeatherFeed.class) {
            if (feed != primary && feed != lake) return;
            feed.sample = result;
            feed.error = "";
            store.edit().putLong(key + "time", fetched).putString(key + "data", payload).apply();
        }
    }

    static Weather.Sample parse(String payload, long fetched, Place point) throws JSONException {
        JSONObject root = new JSONObject(payload);
        double lat = number(root.opt("latitude")), lon = number(root.opt("longitude"));
        if (!(Math.abs(lat - point.lat) < 1.0 && Math.abs(lon - point.lon) < 1.0))
            throw new JSONException("Unexpected forecast grid");
        int offset = whole(root, "utc_offset_seconds");
        if (offset * 1000L != point.tz.getOffset(fetched))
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
                read(d, du, "temperature_2m_min", "°C"), read(d, du, "temperature_2m_max", "°C"), null, point.name);
        Weather.Sample data = new Weather.Sample(measured, fetched, midnight, weather, point.tz);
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

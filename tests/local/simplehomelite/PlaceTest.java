package local.simplehomelite;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.TimeZone;

public final class PlaceTest {
    public static void main(String[] args) throws Exception {
        byte[] data = Files.readAllBytes(Paths.get("assets/places.dat"));
        ArrayDeque<Integer> work = new ArrayDeque<Integer>();
        work.add(0);
        work.add(1);
        HashSet<String> ids = new HashSet<String>();
        HashSet<Integer> pages = new HashSet<Integer>();
        boolean west = false, south = false;
        boolean zhejiang = false, jiangxi = false, hangzhou = false, singapore = false;
        while (!work.isEmpty()) {
            int page = work.remove();
            if (!pages.add(page)) throw new AssertionError("duplicate link");
            for (PlaceCatalog item : PlaceCatalog.read(new ByteArrayInputStream(data), page)) {
                if (item.page >= 0) { work.add(item.page); continue; }
                Place p = item.place;
                if (p == null || !ids.add(p.id)) throw new AssertionError(item.title);
                assert Place.decode(p.encode()).encode().equals(p.encode());
                if (p.id.equals("5128581")) {
                    west = p.lat == 40.71427 && p.lon == -74.00597 && p.zone.equals("America/New_York")
                            && p.label.endsWith("纽约  New York City");
                }
                south |= p.lat < -30 && p.lon > 100 && p.zone.equals("Australia/Sydney");
                assert p.label.indexOf(1) < 0 && p.label.indexOf(2) < 0 : "unexpanded label";
                zhejiang |= p.label.equals("浙江省 · 杭州市 · 西湖区");
                jiangxi |= p.label.equals("江西省 · 南昌市 · 西湖区");
                hangzhou |= p.hangzhou() && p.name.equals("杭州") && p.lat > 30.2 && p.lon > 120.1;
                singapore |= p.name.equals("新加坡") && p.zone.equals("Asia/Singapore");
            }
        }
        assert zhejiang && jiangxi && hangzhou && singapore && west && south;
        assert ids.size() == 35497 : ids.size();
        TimeZone ny = TimeZone.getTimeZone("America/New_York");
        long midnight = 1798606800000L; // Dec 30, 2026 05:00 UTC
        long before = midnight - 1000;
        assert Place.day(before, ny) != Place.day(before, Place.HANGZHOU.tz);
        Weather report = new Weather(3, 90, 3, 6, 7, 2, -5, 5, null, "纽约");
        Weather.Sample sample = new Weather.Sample(before, before, midnight - 24 * Weather.HOUR, report, ny);
        assert sample.at(before).line(2).equals("纽约  阴  2°C  今日 -5～5°C");
        assert sample.at(midnight).line(2).equals("纽约  阴  2°C");
        System.out.println("PlaceTest OK: " + ids.size() + " points, " + pages.size() + " pages, two Xihu districts, midnight");
    }
}

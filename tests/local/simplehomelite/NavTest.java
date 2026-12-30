package local.simplehomelite;

/** Runs on a plain JVM with the production Nav class. No Android or test libraries needed. */
public final class NavTest {
    private static int checks;

    private static void expect(Nav n, int page, int count, int pos) {
        int start = (page == Nav.ALL || page == Nav.PICK) ? (pos / 6) * 6 : 0;
        if (n.page != page || n.count() != count || n.pos != pos || n.start() != start) {
            throw new AssertionError("expected page=" + page + " count=" + count
                    + " pos=" + pos + " start=" + start + ", got page=" + n.page
                    + " count=" + n.count() + " pos=" + n.pos + " start=" + n.start()
                    + " favorites=" + n.favorites + " apps=" + n.apps);
        }
        checks++;
    }

    private static void step(Nav n, int page, int count, int from, int dx, int dy, int to) {
        n.go(page, from);
        n.move(dx, dy);
        expect(n, page, count, to);
    }

    private static void bounds(Nav n, int page, int count) {
        n.go(page, -1);
        expect(n, page, count, 0);
        n.go(page, count + 1);
        expect(n, page, count, Math.max(0, count - 1));
    }

    private static void home() {
        Nav n = new Nav();
        for (int fav = 0; fav <= 6; fav++) {
            n.sizes(fav, 24);
            int count = fav + 5;
            bounds(n, Nav.HOME, count);
            for (int i = 0; i < fav; i++) {
                step(n, Nav.HOME, count, i, -1, 0, Math.max(0, i - 1));
                step(n, Nav.HOME, count, i, 1, 0, Math.min(fav - 1, i + 1));
                step(n, Nav.HOME, count, i, 0, -1, i);
                step(n, Nav.HOME, count, i, 0, 1, fav);
            }
            n.anchor=0;
            for (int col = 0; col < 5; col++) {
                int i = fav + col;
                step(n, Nav.HOME, count, i, -1, 0, Math.max(fav, i - 1));
                step(n, Nav.HOME, count, i, 1, 0, Math.min(fav + 4, i + 1));
                step(n, Nav.HOME, count, i, 0, -1, fav == 0 ? i : 0);
                step(n, Nav.HOME, count, i, 0, 1, i);
            }
        }
    }

    private static void appList(int page, int apps) {
        Nav n = new Nav();
        n.sizes(3, apps);
        int count = apps + (page == Nav.PICK ? 1 : 0);
        int last = Math.max(0, count - 1);
        bounds(n, page, count);
        for (int i = 0; i <= last; i++) {
            step(n, page, count, i, 0, -1, Math.max(0, i - 1));
            step(n, page, count, i, 0, 1, Math.min(last, i + 1));
            step(n, page, count, i, -1, 0, Math.max(0, i - 6));
            step(n, page, count, i, 1, 0, Math.min(last, i + 6));
        }
        n.go(page, 0);
        for (int i = 0; i <= last; i += 6) n.move(1, 0);
        expect(n, page, count, last);
        for (int i = 0; i <= last; i += 6) n.move(-1, 0);
        expect(n, page, count, 0);
    }

    private static void singleAxis(int page, int count, boolean horizontal) {
        Nav n = new Nav();
        n.sizes(0, 0);
        bounds(n, page, count);
        for (int i = 0; i < count; i++) {
            int prev = Math.max(0, i - 1), next = Math.min(count - 1, i + 1);
            step(n, page, count, i, -1, 0, horizontal ? prev : i);
            step(n, page, count, i, 1, 0, horizontal ? next : i);
            step(n, page, count, i, 0, -1, horizontal ? i : prev);
            step(n, page, count, i, 0, 1, horizontal ? i : next);
        }
    }

    private static void refresh() {
        Nav n = new Nav();
        n.sizes(6, 20);
        n.go(Nav.HOME, 10);
        n.sizes(1, 20);
        expect(n, Nav.HOME, 6, 5);
        n.go(Nav.ALL, 15);
        n.sizes(1, 7);
        expect(n, Nav.ALL, 7, 6);
        n.sizes(1, 0);
        expect(n, Nav.ALL, 0, 0);
        n.sizes(2, 17);
        expect(n, Nav.ALL, 17, 0);
        n.go(Nav.PICK, 17);
        n.sizes(0, 6);
        expect(n, Nav.PICK, 7, 6);
        n.sizes(0, 0);
        expect(n, Nav.PICK, 1, 0);
    }

    public static void main(String[] args) {
        home();
        Nav n=new Nav();n.sizes(5,8);n.go(Nav.HOME,4);
        n.move(0,1);expect(n,Nav.HOME,10,5);
        n.move(1,0);n.move(0,-1);expect(n,Nav.HOME,10,4);
        for (int apps : new int[] {0, 1, 5, 6, 7, 11, 12, 13, 23, 128}) {
            appList(Nav.ALL, apps);
            appList(Nav.PICK, apps);
        }
        singleAxis(Nav.EDIT, 6, true);
        singleAxis(Nav.PREFS, 5, false);
        singleAxis(Nav.BRIDGE, 6, false);
        singleAxis(Nav.DISPLAY, 5, false);
        singleAxis(Nav.CONFIRM, 2, true);
        refresh();
        System.out.println("NavTest PASS: " + checks + " JVM checks");
    }
}

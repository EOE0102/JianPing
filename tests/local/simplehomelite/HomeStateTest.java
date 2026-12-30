package local.simplehomelite;

import java.util.Arrays;
import local.simplehomelite.HomeState.Entry;

/** Pure Java tests. No device, installed package or Android runtime required. */
public final class HomeStateTest {
    private static final Entry FACTORY = new Entry(HomeState.SHARP, "Sharp", null, false, true);
    private static final Entry LITE = new Entry(HomeState.SELF, "Lite", null, false, false);
    private static final Entry SAVED = new Entry(HomeState.SELF, "Lite", null, true, false);
    private static final String RESOLVER = "com.android.internal.app.ResolverActivity";
    private static int checks;

    private static void check(boolean ok, String scenario) {
        if (!ok) throw new AssertionError(scenario);
        checks++;
    }

    private static HomeState state(String pkg, String activity, Entry... entries) {
        return new HomeState(Arrays.asList(entries), pkg, activity);
    }

    public static void main(String[] args) {
        HomeState s = HomeState.pending();
        check(!s.ours && !s.canClear && !s.eligible && !s.chooser, "empty query");
        check("未确认".equals(s.resolved) && "未查到".equals(s.preferred)
                && s.candidates.length == 0, "no result is not a chooser");
        s = HomeState.sample();
        check(s.eligible && !s.ours && !s.canClear && !s.chooser, "preview before selection");
        check("夏普原厂桌面".equals(s.resolved), "preview stock label");
        s = state("android", RESOLVER, FACTORY, LITE);
        check(s.chooser && "等待选择".equals(s.resolved) && !s.ours && !s.canClear, "system picker");
        check(!state("android", RESOLVER, FACTORY).chooser, "one entry is insufficient");
        check(!state("vendor", RESOLVER, FACTORY, LITE).chooser, "unknown picker package");
        check(!state("android", "Other", FACTORY, LITE).chooser, "unknown system activity");
        s = state(null, null, SAVED, FACTORY);
        check(!s.ours && !s.canClear && s.eligible && "简屏".equals(s.preferred),
                "saved choice does not imply resolution");
        s = state(HomeState.SELF, "Lite", LITE, FACTORY);
        check(s.ours && !s.canClear && "未查到".equals(s.preferred), "resolved by ranking only");
        s = state(HomeState.SELF, "Lite", SAVED, FACTORY);
        check(s.ours && s.eligible && s.canClear && !s.chooser, "confirmed self with stock fallback");
        check("简屏".equals(s.resolved) && s.resolved.equals(s.preferred), "confirmed labels");
        check(!state(HomeState.SELF, "Lite", SAVED).canClear, "no stock fallback");
        Entry restored = new Entry(HomeState.SHARP, "Sharp", null, false, false);
        check(!state(HomeState.SELF, "Lite", SAVED, restored).canClear, "stock is not a system app");
        s = state(HomeState.SELF, "Missing", SAVED, FACTORY);
        check(!s.ours && !s.canClear && "未确认".equals(s.resolved), "missing exact activity");
        Entry alternate = new Entry(HomeState.SELF, "Alternate", null, true, false);
        s = state(HomeState.SELF, "Lite", LITE, alternate, FACTORY);
        check(s.ours && !s.canClear && s.candidates.length == 2, "different activity in same package");
        Entry old = new Entry("local.simplehome", "Home", null, true, false);
        s = state(old.pkg, old.activity, FACTORY, old, LITE);
        check(!s.ours && !s.canClear && "简屏 1.0".equals(s.resolved), "legacy launcher");
        s = state(HomeState.SELF, "Lite", SAVED, old, FACTORY);
        check(!s.canClear && s.preferred.contains("简屏 1.0"), "conflicting records");
        Entry dangbei = new Entry("com.dangbei.tvlauncher", "Home", null, false, false);
        s = state(dangbei.pkg, dangbei.activity, FACTORY, dangbei);
        check(!s.eligible && "当贝桌面".equals(s.resolved), "no Lite entry");
        Entry other = new Entry("elsewhere", "Launcher", "简屏", true, false);
        s = state(other.pkg, other.activity, FACTORY, other);
        check(!s.ours && !s.eligible && !s.canClear, "labels never confer identity");
        System.out.println("HomeStateTest OK (" + checks + " checks)");
    }
}

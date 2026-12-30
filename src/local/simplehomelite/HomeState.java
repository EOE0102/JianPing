package local.simplehomelite;

import java.util.LinkedHashMap;
import java.util.List;

/** Snapshot of three different signals: usable HOME entries, resolution and stored preferences. */
final class HomeState {
    static final String SELF = "local.simplehomelite";
    static final String SHARP = "com.sharp.launcher3";
    private static final String UNKNOWN = "未确认";
    private static final String NO_RECORD = "未查到";

    final String resolved, preferred;
    final String[] candidates;
    final boolean ours, canClear, chooser, eligible;

    static final class Entry {
        final String pkg, activity, label;
        final boolean preferred, system;

        Entry(String pkg, String activity, String label, boolean preferred, boolean system) {
            this.pkg = pkg;
            this.activity = activity;
            this.preferred = preferred;
            this.system = system;
            if (SELF.equals(pkg)) this.label = "简屏";
            else if (SHARP.equals(pkg)) this.label = "夏普原厂桌面";
            else if ("local.simplehome".equals(pkg)) this.label = "简屏 1.0";
            else if ("com.dangbei.tvlauncher".equals(pkg)) this.label = "当贝桌面";
            else this.label = label == null || label.trim().isEmpty() ? pkg : label.trim();
        }
    }

    HomeState(List<Entry> entries, String resolvedPackage, String resolvedClass) {
        LinkedHashMap<String, String> names = new LinkedHashMap<String, String>();
        StringBuilder saved = new StringBuilder();
        Entry active = null;
        boolean factory = false;
        int records = 0;
        for (Entry e : entries) {
            if (!names.containsKey(e.pkg)) names.put(e.pkg, e.label);
            if (e.pkg.equals(resolvedPackage) && e.activity.equals(resolvedClass)) active = e;
            if (SHARP.equals(e.pkg) && e.system) factory = true;
            if (e.preferred) {
                if (records++ > 0) saved.append("、");
                saved.append(e.label);
            }
        }
        candidates = names.values().toArray(new String[names.size()]);
        eligible = names.containsKey(SELF);
        // An unknown OEM activity or a failed query is not evidence of a chooser.
        chooser = active == null && entries.size() >= 2 && "android".equals(resolvedPackage)
                && "com.android.internal.app.ResolverActivity".equals(resolvedClass);
        resolved = active != null ? active.label : chooser ? "等待选择" : UNKNOWN;
        preferred = records == 0 ? NO_RECORD : saved.toString();
        ours = active != null && SELF.equals(active.pkg);
        canClear = ours && factory && active.preferred && records == 1;
    }

    static HomeState pending() {
        return new HomeState(java.util.Collections.<Entry>emptyList(), null, null);
    }

    static HomeState sample() {
        return new HomeState(java.util.Arrays.asList(
                new Entry(SHARP, "Original", null, false, true),
                new Entry("com.dangbei.tvlauncher", "Launcher", null, false, false),
                new Entry("local.simplehome", "Home", null, false, false),
                new Entry(SELF, "Home", null, false, false)), SHARP, "Original");
    }
}

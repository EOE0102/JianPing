package local.simplehomelite;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Standard KitKat HOME requests only. No fallback launches or background activity. */
final class HomeResolver {
    private final PackageManager pm;
    private final String caller;

    HomeResolver(Context c) {
        pm = c.getPackageManager();
        caller = c.getPackageName();
    }

    private static Intent home() {
        return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
    }

    private boolean usable(ActivityInfo a) {
        return a != null && a.packageName != null && a.name != null && a.exported
                && a.enabled && a.applicationInfo != null && a.applicationInfo.enabled
                && (a.permission == null || a.permission.isEmpty()
                || pm.checkPermission(a.permission, caller) == PackageManager.PERMISSION_GRANTED);
    }

    private String label(ResolveInfo item) {
        try {
            CharSequence label = item.loadLabel(pm);
            if (label != null) return label.toString().replace('\n', ' ').replace('\r', ' ');
        } catch (RuntimeException ignored) {}
        return item.activityInfo.packageName;
    }

    @SuppressWarnings("deprecation")
    private void preferences(String pkg, Intent home, Set<ComponentName> saved) {
        // In 4.4.2 a null package also includes "last chosen". The int result may
        // be zero even when the two output lists contain stored preferences.
        ArrayList<IntentFilter> filters = new ArrayList<IntentFilter>();
        ArrayList<ComponentName> targets = new ArrayList<ComponentName>();
        pm.getPreferredActivities(filters, targets, pkg);
        if (filters.size() != targets.size()) return;
        for (int i = 0; i < filters.size(); i++) {
            IntentFilter f = filters.get(i);
            ComponentName target = targets.get(i);
            if (target != null && pkg.equals(target.getPackageName()) && f != null
                    && f.hasAction(Intent.ACTION_MAIN) && f.hasCategory(Intent.CATEGORY_HOME)
                    && f.hasCategory(Intent.CATEGORY_DEFAULT)
                    && f.match(Intent.ACTION_MAIN, null, null, null, home.getCategories(),
                            "HomeResolver") >= 0) saved.add(target);
        }
    }

    HomeState read() {
        Intent intent = home();
        LinkedHashMap<ComponentName, ResolveInfo> entries =
                new LinkedHashMap<ComponentName, ResolveInfo>();
        try {
            List<ResolveInfo> items = pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY);
            if (items == null) return HomeState.pending();
            for (ResolveInfo item : items) {
                if (item == null || !usable(item.activityInfo)) continue;
                ActivityInfo a = item.activityInfo;
                entries.put(new ComponentName(a.packageName, a.name), item);
            }
        } catch (RuntimeException unavailable) {
            return HomeState.pending();
        }
        if (entries.isEmpty()) return HomeState.pending();

        // Android can invalidate a stale preference during resolution. Read the
        // saved entries afterwards so that the snapshot reflects that result.
        ActivityInfo resolved = null;
        try {
            ResolveInfo result = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY);
            if (result != null) resolved = result.activityInfo;
        } catch (RuntimeException ignored) {}
        Set<String> queried = new HashSet<String>();
        Set<ComponentName> saved = new HashSet<ComponentName>();
        ArrayList<HomeState.Entry> result = new ArrayList<HomeState.Entry>();
        for (Map.Entry<ComponentName, ResolveInfo> entry : entries.entrySet()) {
            ComponentName name = entry.getKey();
            String pkg = name.getPackageName();
            if (queried.add(pkg)) {
                try {
                    preferences(pkg, intent, saved);
                } catch (RuntimeException ignored) {}
            }
            ResolveInfo item = entry.getValue();
            int flags = item.activityInfo.applicationInfo.flags;
            boolean system = (flags & (ApplicationInfo.FLAG_SYSTEM
                    | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0;
            result.add(new HomeState.Entry(pkg, name.getClassName(), label(item),
                    saved.contains(name), system));
        }
        return new HomeState(result, resolved == null ? null : resolved.packageName,
                resolved == null ? null : resolved.name);
    }

    // Invoke from a foreground key action only. The system may simply open an existing default.
    boolean request(Activity a) {
        if (a == null || a.isFinishing() || a.isDestroyed()) return false;
        try {
            a.startActivity(home().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        } catch (RuntimeException unavailable) {
            return false;
        }
    }

    // Recheck on the user's confirmation, never rely on the displayed snapshot.
    boolean clearOwn() {
        if (!HomeState.SELF.equals(caller) || !read().canClear) return false;
        try {
            pm.clearPackagePreferredActivities(caller);
            HomeState after = read();
            return after.eligible && !after.ours && !"未确认".equals(after.resolved);
        } catch (RuntimeException unavailable) {
            return false;
        }
    }
}

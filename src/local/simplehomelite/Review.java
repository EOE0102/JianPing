package local.simplehomelite;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Debug;
import android.util.SparseIntArray;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Read-only process snapshot for the selected packages. Call off the main thread. */
final class Review {
    static final String[] IDS = {
            "com.dangbei.tvlauncher",
            "cn.icntv.sharp.tv.vstoresubclient",
            "com.tencent.tvgamehall",
            "com.dangbei.lerad.videoposter",
            "com.yingyongguanjia",
            "com.ktcp.message.center",
            "com.ktcp.tvvideo",
            "com.sharp.launcher3",
            "local.simplehomelite",
            "local.simplehome",
            "com.newtv.cboxtv",
            "com.xiaodianshi.tv.yst",
            "org.xbmc.kodi"
    };

    static final String[] NAMES = {
            "当贝桌面", "未来应用", "腾讯电视游戏", "当贝播放器",
            "电视应用管家", "消息中心", "中国互联网电视", "夏普原厂桌面",
            "简屏", "简屏 1.0", "央视频TV版", "云视听小电视", "Kodi"
    };

    private Review() {}

    private static int owner(String name) {
        int colon = name.indexOf(':');
        String base = colon < 0 ? name : name.substring(0, colon);
        for (int i = 0; i < IDS.length; i++) {
            if (IDS[i].equals(base) || (IDS[i].equals("com.tencent.tvgamehall") && "com.tencent.tvgamehall.bgservice".equals(base))) return i;
        }
        return -1;
    }

    static String[] read(Context c) {
        String[] result = new String[IDS.length];
        Arrays.fill(result, "未获取");
        if (c == null) return result;
        try {
            ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
            if (am == null) return result;
            List<ActivityManager.RunningAppProcessInfo> processes = am.getRunningAppProcesses();
            if (processes == null || processes.isEmpty()) return result;

            SparseIntArray owners = new SparseIntArray();
            boolean visible = false;
            for (ActivityManager.RunningAppProcessInfo p : processes) {
                if (p == null || p.pid <= 0 || p.processName == null || p.processName.isEmpty()) continue;
                visible = true;
                int index = owner(p.processName);
                if (index >= 0) owners.put(p.pid, index);
            }
            if (!visible) return result;
            Arrays.fill(result, "本次未见进程");
            int n = owners.size();
            if (n == 0) return result;
            int[] pids = new int[n];
            int[] counts = new int[IDS.length];
            long[] totals = new long[IDS.length];
            for (int i = 0; i < n; i++) {
                pids[i] = owners.keyAt(i);
                counts[owners.valueAt(i)]++;
            }
            for (int i = 0; i < IDS.length; i++) {
                if (counts[i] > 0) result[i] = counts[i] + " 个进程   ·   内存未获取";
            }

            Debug.MemoryInfo[] info = am.getProcessMemoryInfo(pids);
            if (info == null || info.length != n) return result;
            // A process may disappear after enumeration. Never display a partial total.
            for (int i = 0; i < n; i++) {
                int index = owners.valueAt(i);
                int kb = info[i] == null ? 0 : info[i].getTotalPss();
                if (kb <= 0) totals[index] = -1;
                else if (totals[index] >= 0) totals[index] += kb;
            }
            for (int i = 0; i < IDS.length; i++) {
                if (totals[i] > 0) {
                    result[i] = String.format(Locale.US, "%d 个进程   ·   %.1f MB",
                            counts[i], totals[i] / 1024.0);
                }
            }
        } catch (RuntimeException ignored) {
            // Some vendor builds restrict either query. Keep only what was observed.
        }
        return result;
    }
}

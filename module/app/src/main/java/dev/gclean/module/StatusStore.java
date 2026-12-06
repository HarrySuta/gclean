package dev.gclean.module;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 模块 App 侧的状态快照存储。
 *
 * <p>数据由注入进程通过 {@link ConfigProvider#M_PUSH_STATUS} 推来，
 * 只在模块自己的 SP 里落一份；主页双状态卡、扫描诊断弹窗、复制诊断信息读的都是它。
 *
 * <p>快照带 versionName/versionCode —— 宿主升级后版本对不上，界面直接判「未连接」，
 * 不展示旧版本的命中记录。
 *
 * @author HarrySuta (GitHub: HarrySuta)
 */
public final class StatusStore {

    /** remote prefs 组名：注入侧写状态，模块 App 读。 */
    public static final String REMOTE_STATUS = "gclean_status";
    /** remote prefs 组名：模块 App 写命令，注入侧读。 */
    public static final String REMOTE_COMMANDS = "gclean_commands";

    private static final String SP = "gclean_status";
    private static final String F_FLAG_CLEAR = "pending_clear";
    private static final String P_HOST = "host.";
    private static final char SEP = '\u0001';
    private static final char REC = '\u0002';
    private static final char INNER = '\u0003';

    private StatusStore() {
    }

    /** 一个宿主的注入快照。 */
    public static final class Host {
        public String pkg = "";
        public String version = "";
        public int code;
        public long time;
        public String framework = "";
        public int api;
        public String process = "";
        public String summary = "";
        /** 宿主运行日志尾部（注入侧自读，免 root；换行以 \\u0004 编码）。 */
        public String log = "";
        /** capKey → {state, reason, hits} */
        public final Map<String, String[]> keys = new LinkedHashMap<>();
    }

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(SP, Context.MODE_PRIVATE);
    }

    public static String encode(Host h) {
        StringBuilder sb = new StringBuilder();
        sb.append(san(h.pkg)).append(SEP)
                .append(san(h.version)).append(SEP)
                .append(h.code).append(SEP)
                .append(h.time).append(SEP)
                .append(san(h.framework)).append(SEP)
                .append(h.api).append(SEP)
                .append(san(h.process)).append(SEP)
                .append(san(h.summary)).append(SEP)
                .append(logEsc(h.log));
        for (Map.Entry<String, String[]> e : h.keys.entrySet()) {
            String[] v = e.getValue();
            sb.append(REC).append(san(e.getKey())).append(INNER)
                    .append(san(v[0])).append(INNER)
                    .append(san(v.length > 1 ? v[1] : "")).append(INNER)
                    .append(v.length > 2 ? v[2] : "0");
        }
        return sb.toString();
    }

    public static Host decode(String blob) {
        Host h = new Host();
        if (blob == null || blob.isEmpty()) {
            return h;
        }
        String[] recs = blob.split(String.valueOf(REC));
        String[] f = recs[0].split(String.valueOf(SEP));
        if (f.length >= 8) {
            h.pkg = f[0];
            h.version = f[1];
            h.code = parseInt(f[2]);
            h.time = parseLong(f[3]);
            h.framework = f[4];
            h.api = parseInt(f[5]);
            h.process = f[6];
            h.summary = f[7];
            if (f.length >= 9) {
                h.log = f[8].replace('\u0004', '\n');
            }
        }
        for (int i = 1; i < recs.length; i++) {
            String[] kv = recs[i].split(String.valueOf(INNER));
            if (kv.length >= 3) {
                h.keys.put(kv[0], new String[]{kv[1], kv.length > 2 ? kv[2] : "",
                        kv.length > 3 ? kv[3] : "0"});
            }
        }
        return h;
    }

    public static void save(Context c, String pkg, String blob) {
        if (c == null || pkg == null || blob == null) {
            return;
        }
        sp(c).edit().putString(P_HOST + pkg, blob).commit();
    }

    public static Host get(Context c, String pkg) {
        return decode(sp(c).getString(P_HOST + pkg, ""));
    }

    /**
     * 从框架 remote prefs 同步注入侧推送的状态快照（每次进主页/回前台调用）。
     * 框架未连接时静默跳过。
     */
    public static void pullFromFramework(Context c) {
        try {
            io.github.libxposed.service.XposedService svc = dev.gclean.module.ui.SettingsStore.service();
            if (svc == null) {
                return;
            }
            android.content.SharedPreferences rp =
                    svc.getRemotePreferences(REMOTE_STATUS);
            if (rp == null) {
                return;
            }
            for (String pkg : Constants.TARGET_PACKAGES) {
                String blob = rp.getString(pkg, "");
                if (blob != null && !blob.isEmpty()) {
                    save(c, pkg, blob);
                }
            }
        } catch (Throwable t) {
            // 通道不可用时保留本地旧快照（界面会按版本/时间判未连接）
        }
    }

    /** 详细调试日志当前状态（默认开）。 */
    public static boolean verboseEnabled(Context c) {
        try {
            io.github.libxposed.service.XposedService svc = dev.gclean.module.ui.SettingsStore.service();
            if (svc == null) {
                return true;
            }
            android.content.SharedPreferences rp = svc.getRemotePreferences(REMOTE_COMMANDS);
            return rp == null || !"0".equals(rp.getString("verbose", "1"));
        } catch (Throwable t) {
            return true;
        }
    }

    /** 写详细调试日志开关（注入侧下次启动读取）。 */
    public static boolean setVerbose(Context c, boolean on) {
        try {
            io.github.libxposed.service.XposedService svc = dev.gclean.module.ui.SettingsStore.service();
            if (svc == null) {
                return false;
            }
            android.content.SharedPreferences rp = svc.getRemotePreferences(REMOTE_COMMANDS);
            return rp != null && rp.edit().putString("verbose", on ? "1" : "0").commit();
        } catch (Throwable t) {
            return false;
        }
    }

    /** 写一条命令给注入侧（下次宿主启动时执行）。 */
    public static boolean requestClearCache(Context c) {
        try {
            io.github.libxposed.service.XposedService svc = dev.gclean.module.ui.SettingsStore.service();
            if (svc == null) {
                return false;
            }
            android.content.SharedPreferences rp =
                    svc.getRemotePreferences(REMOTE_COMMANDS);
            if (rp == null) {
                return false;
            }
            return rp.edit().putString("clear", "1").commit();
        } catch (Throwable t) {
            return false;
        }
    }

    public static void clearAll(Context c) {
        sp(c).edit().clear().commit();
    }

    public static void clear(Context c, String pkg) {
        sp(c).edit().remove(P_HOST + pkg).commit();
    }

    public static void setPendingClear(Context c, boolean v) {
        sp(c).edit().putBoolean(F_FLAG_CLEAR, v).commit();
    }

    public static boolean pendingClear(Context c) {
        return sp(c).getBoolean(F_FLAG_CLEAR, false);
    }

    /** 版本是否在 README 兼容表内。 */
    public static boolean inCompat(String pkg, String version) {
        String[] known = Constants.COMPAT.get(pkg);
        if (known == null || version == null || version.isEmpty()) {
            return false;
        }
        for (String v : known) {
            if (v.equals(version)) {
                return true;
            }
        }
        return false;
    }

    /** 日志字段专用：保留换行（编码成 \u0004），其余分隔符照常打散。 */
    private static String logEsc(String s) {
        if (s == null) {
            return "";
        }
        return s.replace('\n', '\u0004')
                .replace(SEP, ' ').replace(REC, ' ').replace(INNER, ' ');
    }

    private static String san(String s) {
        if (s == null) {
            return "";
        }
        return s.replace(SEP, ' ').replace(REC, ' ').replace(INNER, ' ').replace('\n', ' ');
    }

    private static int parseInt(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Throwable t) {
            return 0;
        }
    }

    private static long parseLong(String s) {
        try {
            return Long.parseLong(s.trim());
        } catch (Throwable t) {
            return 0L;
        }
    }
}

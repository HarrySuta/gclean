package dev.gclean.module;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 配置存在**宿主自己的 SharedPreferences** 里。
 *
 * <h3>为什么不用 ContentProvider</h3>
 * 模块 App 的 provider 在红果进程里根本找不到：
 * <pre>
 * E ActivityThread: Failed to find provider info for io.github.harrysuta.gclean.config
 * </pre>
 * 这是 Android 11+ 的包可见性限制——宿主没声明要查我们的包，PackageManager 就解析不到。
 * 而宿主的 manifest 我们改不了。
 *
 * <h3>为什么这个方案可行</h3>
 * 注入代码、宿主内面板都跑在**宿主进程**里，读写宿主自己的 SharedPreferences 不需要任何权限，
 * 也不需要跨进程。remote file 只读的问题也就不存在了。
 *
 * <p>代价：配置跟着宿主走，清除宿主数据会丢。这是模块圈的常见取舍
 * （XSharedPreferences 系方案也是类似性质）。
 *
 * @author HarrySuta (GitHub: HarrySuta)
 */
public final class HostConfig {

    /** 宿主里那份配置的文件名。 */
    public static final String PREF_NAME = "gclean_conf";

    /** 元数据（迁移标记等）单独存，**不能**和用户配置混在一起——
     *  否则「恢复默认」清掉配置时会把迁移标记一起清掉，下次读取又从 remote file 把旧配置搬回来。 */
    private static final String META_NAME = "gclean_meta";

    private HostConfig() {
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    private static SharedPreferences meta(Context ctx) {
        return ctx.getSharedPreferences(META_NAME, Context.MODE_PRIVATE);
    }

    /**
     * 读全部配置（key = {@code <scope>.<key>}）。
     *
     * @return 读到的快照；<b>读失败返回 {@code null}</b>（不是空 map）——
     *         调用方必须区分"没有配置"和"读失败"：后者若当空配置处理，
     *         会把用户关掉的开关静默变成"默认开"（历史缺陷 D1）。
     */
    public static Map<String, String> readAll(Context ctx) {
        Map<String, String> map = new LinkedHashMap<>();
        if (ctx == null) {
            return map;
        }
        try {
            for (Map.Entry<String, ?> e : prefs(ctx).getAll().entrySet()) {
                Object v = e.getValue();
                map.put(e.getKey(), v == null ? "" : String.valueOf(v));
            }
        } catch (Throwable t) {
            return null;
        }
        return map;
    }

    public static boolean put(Context ctx, String key, String value) {
        if (ctx == null) {
            return false;
        }
        try {
            return prefs(ctx).edit().putString(key, value).commit();
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean putAll(Context ctx, Map<String, String> values) {
        if (ctx == null) {
            return false;
        }
        try {
            SharedPreferences.Editor ed = prefs(ctx).edit();
            for (Map.Entry<String, String> e : values.entrySet()) {
                ed.putString(e.getKey(), e.getValue());
            }
            return ed.commit();
        } catch (Throwable t) {
            return false;
        }
    }

    /** 单个键的布尔值（缺省用 def）。 */
    public static boolean getBool(Context ctx, String key, boolean def) {
        if (ctx == null) {
            return def;
        }
        try {
            String v = prefs(ctx).getString(key, null);
            return v == null ? def : "1".equals(v);
        } catch (Throwable t) {
            return def;
        }
    }

    /** 是否已经做过「remote file → 宿主」的一次性迁移。 */
    public static boolean isMigrated(Context ctx) {
        if (ctx == null) {
            return false;
        }
        try {
            return meta(ctx).getBoolean("legacy_migrated", false);
        } catch (Throwable t) {
            return false;
        }
    }

    /** 标记迁移已完成（只做一次，避免「清空配置后又被旧配置写回」）。 */
    public static void markMigrated(Context ctx) {
        if (ctx == null) {
            return;
        }
        try {
            meta(ctx).edit().putBoolean("legacy_migrated", true).commit();
        } catch (Throwable ignored) {
            // 标记失败只影响下次是否再尝试迁移
        }
    }

    /** 读元数据（与用户配置分离，避免被「恢复默认」一起清掉）。 */
    public static String getMeta(Context ctx, String key) {
        if (ctx == null) {
            return "";
        }
        try {
            String v = meta(ctx).getString(key, null);
            return v == null ? "" : v;
        } catch (Throwable t) {
            return "";
        }
    }

    /** 写元数据。 */
    public static void putMeta(Context ctx, String key, String value) {
        if (ctx == null) {
            return;
        }
        try {
            meta(ctx).edit().putString(key, value).commit();
        } catch (Throwable ignored) {
            // 写失败只影响去重，不影响功能
        }
    }

    /** 清空全部开关配置（恢复默认：全部开启、无隐藏 tab）。 */
    public static boolean clearAll(Context ctx) {
        if (ctx == null) {
            return false;
        }
        try {
            return prefs(ctx).edit().clear().commit();
        } catch (Throwable t) {
            return false;
        }
    }
}

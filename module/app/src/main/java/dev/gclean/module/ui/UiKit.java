package dev.gclean.module.ui;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * 模块 App 侧的 UI 小工具：dp、圆角、深浅色调色板、文本工厂。
 *
 * <p>只服务「模块 App 主页 + 扫描诊断弹窗」这两个界面（宿主内面板有自己的 Palette）。
 *
 * @author HarrySuta (GitHub: HarrySuta)
 */
public final class UiKit {

    public static final class Palette {
        public final int bg;
        public final int card;
        public final int title;
        public final int sub;
        public final int line;
        public final int accent;
        public final int warn;
        public final int warnBg;
        public final int okBg;
        public final int chipText;

        Palette(int bg, int card, int title, int sub, int line, int accent,
                int warn, int warnBg, int okBg, int chipText) {
            this.bg = bg;
            this.card = card;
            this.title = title;
            this.sub = sub;
            this.line = line;
            this.accent = accent;
            this.warn = warn;
            this.warnBg = warnBg;
            this.okBg = okBg;
            this.chipText = chipText;
        }
    }

    private UiKit() {
    }

    public static boolean night(Context ctx) {
        return (ctx.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    public static Palette palette(Context ctx) {
        // 模块 App 统一深色（内核安装页风格）；宿主内面板走宿主配色不受影响
        if ("io.github.harrysuta.gclean".equals(ctx.getPackageName())) {
            return new Palette(0xFFF7F7F7, 0xFFFFFFFF, 0xFF0B0B0C, 0xFF6B7280, 0xFFECEFEF,
                    0xFF36D16C, 0xFFE5484D, 0x33E5484D, 0x3336D16C, 0xFFFFFFFF);
        }
        if (night(ctx)) {
            return new Palette(0xFF15171A, 0xFF1F2225, 0xFFF5F7FA, 0xFFA7AFBA, 0xFF2A2E33,
                    0xFF3DBE84, 0xFFFF6B6B, 0x33221F1F, 0x33204A32, 0xFFF5F7FA);
        }
        return new Palette(0xFFF5F5F7, 0xFFFFFFFF, 0xFF141414, 0xFF9A9AA0, 0xFFEFEFF2,
                0xFF1F8A4C, 0xFFC0392B, 0x14C0392B, 0x141F8A4C, 0xFFFFFFFF);
    }

    public static int dp(Context ctx, float v) {
        return (int) (v * ctx.getResources().getDisplayMetrics().density + 0.5f);
    }

    public static GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    public static TextView text(Context ctx, CharSequence s, float sp, int color, boolean bold) {
        TextView t = new TextView(ctx);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (bold) {
            t.setTypeface(Typeface.DEFAULT_BOLD);
        }
        return t;
    }

    public static View divider(Context ctx, int color) {
        View v = new View(ctx);
        v.setBackgroundColor(color);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(ctx, 1))));
        return v;
    }

    /** 一行「左标题 + 右值」。 */
    public static LinearLayout row(Context ctx, CharSequence left, CharSequence right,
                                   float leftSp, float rightSp, int leftColor, int rightColor) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(ctx, 10), 0, dp(ctx, 10));
        TextView k = text(ctx, left, leftSp, leftColor, false);
        k.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(k);
        TextView v = text(ctx, right, rightSp, rightColor, false);
        v.setGravity(android.view.Gravity.END);
        row.addView(v);
        return row;
    }

    /** 右上角小圆角标签。 */
    public static TextView chip(Context ctx, CharSequence s, int bg, int color, float sp) {
        TextView t = text(ctx, s, sp, color, true);
        t.setBackground(round(bg, dp(ctx, 6)));
        t.setPadding(dp(ctx, 8), dp(ctx, 2), dp(ctx, 8), dp(ctx, 2));
        return t;
    }

    /**
     * 统一风格的确认面板（圆角卡片 + 双按钮）——替代系统 AlertDialog（老式弹窗，风格断裂）。
     * 模块 App 与宿主内面板共用，保证「风格统一」。
     */
    public static void confirm(Context ctx, String title, String message,
                               String positive, String negative, Runnable onOk) {
        Palette p = palette(ctx);
        android.app.Dialog dialog = new android.app.Dialog(ctx);
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);

        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(round(p.card, dp(ctx, 18)));
        box.setPadding(dp(ctx, 20), dp(ctx, 18), dp(ctx, 20), dp(ctx, 14));

        TextView t = text(ctx, title, 17, p.title, true);
        box.addView(t);

        TextView m = text(ctx, message, 12, p.sub, false);
        m.setPadding(0, dp(ctx, 8), 0, dp(ctx, 16));
        box.addView(m);

        LinearLayout btns = new LinearLayout(ctx);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.setGravity(android.view.Gravity.END);

        TextView neg = text(ctx, negative, 13, p.sub, true);
        neg.setPadding(dp(ctx, 16), dp(ctx, 9), dp(ctx, 16), dp(ctx, 9));
        neg.setOnClickListener(v -> {
            dialog.dismiss();
        });
        btns.addView(neg);

        TextView pos = text(ctx, positive, 13, p.chipText, true);
        pos.setGravity(android.view.Gravity.CENTER);
        pos.setPadding(dp(ctx, 18), dp(ctx, 9), dp(ctx, 18), dp(ctx, 9));
        pos.setBackground(round(p.warn, dp(ctx, 10)));
        pos.setOnClickListener(v -> {
            dialog.dismiss();
            if (onOk != null) {
                onOk.run();
            }
        });
        btns.addView(pos);
        box.addView(btns);

        dialog.setContentView(box);
        android.view.Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(
                    android.graphics.Color.TRANSPARENT));
            int width = (int) (ctx.getResources().getDisplayMetrics().widthPixels * 0.86);
            w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    /**
     * 日志/长文查看弹框：可滚动正文 + 底部「复制 / 关闭」。
     * 替代「点击即复制」——先能看见内容，再决定复制。
     */
    public static void viewer(Context ctx, String title, String content,
                              String copyLabel, Runnable onCopy) {
        Palette p = palette(ctx);
        android.app.Dialog dialog = new android.app.Dialog(ctx);
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);

        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(round(p.card, dp(ctx, 18)));
        box.setPadding(dp(ctx, 20), dp(ctx, 18), dp(ctx, 20), dp(ctx, 14));

        box.addView(text(ctx, title, 17, p.title, true));

        ScrollView sv = new ScrollView(ctx);
        TextView body = text(ctx, "", 12, p.sub, false);
        // 按行染色：正常（命中/已挂载/成功）绿，异常（失败/未适配/错误）红
        android.text.SpannableStringBuilder ssb = new android.text.SpannableStringBuilder();
        String raw = content == null || content.isEmpty() ? "（空）" : content;
        for (String line : raw.split("\n", -1)) {
            int start = ssb.length();
            ssb.append(line).append('\n');
            if (line.isEmpty()) {
                continue;
            }
            int color = 0;
            if (line.contains("失败") || line.contains("异常") || line.contains("未适配")
                    || line.contains("错误") || line.contains("跳过") || line.contains("skip")) {
                color = 0xFFD32F2F;
            } else if (line.contains("命中") || line.contains("已挂载") || line.contains("已安装")
                    || line.contains("成功") || line.contains("生效")) {
                color = 0xFF1F8A4C;
            }
            if (color != 0) {
                ssb.setSpan(new android.text.style.ForegroundColorSpan(color),
                        start, start + line.length(),
                        android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        body.setText(ssb);
        body.setTextIsSelectable(true);
        body.setLineSpacing(dp(ctx, 2), 1f);
        sv.addView(body);
        int maxH = (int) (ctx.getResources().getDisplayMetrics().heightPixels * 0.5);
        LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, maxH);
        svLp.topMargin = dp(ctx, 10);
        svLp.bottomMargin = dp(ctx, 6);
        box.addView(sv, svLp);

        LinearLayout btns = new LinearLayout(ctx);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.setGravity(android.view.Gravity.END);

        TextView neg = text(ctx, "关闭", 13, p.sub, true);
        neg.setPadding(dp(ctx, 16), dp(ctx, 9), dp(ctx, 16), dp(ctx, 9));
        neg.setOnClickListener(v -> dialog.dismiss());
        btns.addView(neg);

        TextView pos = text(ctx, copyLabel, 13, p.chipText, true);
        pos.setGravity(android.view.Gravity.CENTER);
        pos.setPadding(dp(ctx, 18), dp(ctx, 9), dp(ctx, 18), dp(ctx, 9));
        pos.setBackground(round(p.accent, dp(ctx, 10)));
        pos.setOnClickListener(v -> {
            dialog.dismiss();
            if (onCopy != null) {
                onCopy.run();
            }
        });
        btns.addView(pos);
        box.addView(btns);

        dialog.setContentView(box);
        android.view.Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(
                    android.graphics.Color.TRANSPARENT));
            int width = (int) (ctx.getResources().getDisplayMetrics().widthPixels * 0.9);
            w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }

    public static String ellipsis(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max) + "…";
    }

    public static boolean isEmpty(CharSequence s) {
        return TextUtils.isEmpty(s);
    }
}

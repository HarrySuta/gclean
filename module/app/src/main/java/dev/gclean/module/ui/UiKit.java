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
import android.widget.TextView;

/**
 * 模块 App 侧的 UI 小工具：dp、圆角、深浅色调色板、文本工厂。
 *
 * <p>只服务「模块 App 主页 + 扫描诊断弹窗」这两个界面（宿主内面板有自己的 Palette）。
 *
 * @author HarrySuta (GitHub: ilhmtfmlt2)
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

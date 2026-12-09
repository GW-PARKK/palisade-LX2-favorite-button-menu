package com.ccnc.favmenu;

import android.content.Context;
import android.database.Cursor;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.widget.TextView;

import java.util.Calendar;

/** ccNC 홈에서 고른 테마에 맞춘 색. ccNC가 없거나 처음 보는 테마면 기본(네뷸라) 색을 쓴다. */
final class Skin {
    /** 테마 id, 창 바탕, 강조색 */
    private static final Object[][] THEMES = {
        {"nebula", 0xFF121B24, 0xFF4FB3E8}, {"starfield", 0xFF0E1A30, 0xFF6FA8FF}, {"christmas", 0xFF10203F, 0xFFF2C46A},
        {"hyundai", 0xFF12223C, 0xFF00AAD2}, {"midnight", 0xFF1A2A36, 0xFFE39A5B}, {"graphite", 0xFF1C1D1F, 0xFFD9D9D9},
        {"ocean", 0xFF08323D, 0xFF5FE0D0}, {"sunset", 0xFF34172E, 0xFFFF9C6B}, {"forest", 0xFF13291D, 0xFFB7D96A},
        {"ember", 0xFF2A130E, 0xFFFF6B35}, {"mono", 0xFF121212, 0xFFFFFFFF}, {"day", 0xFFF5F8FA, 0xFFE07A3C},
    };

    private final float density;
    final boolean light;
    final int bg, panel, tile, border, text, sub, accent, scrim;

    private Skin(float density, int base, int accent, boolean light) {
        this.density = density;
        this.accent = accent;
        this.light = light;
        bg = alpha(base, 0xFF);
        panel = alpha(base, 0xF5);
        tile = light ? 0x1216212A : 0x14FFFFFF;
        border = light ? 0x2616212A : 0x26FFFFFF;
        text = light ? 0xFF16212A : 0xFFFFFFFF;
        sub = light ? 0xFF5B6873 : 0xFFB4BEC6;
        scrim = light ? 0x66101820 : 0x99000000;
    }

    static Skin load(Context c) {
        String id = "nebula";
        int accent = 0;
        Cursor q = null;
        try {
            q = c.getContentResolver().query(Uri.parse("content://dev.ccnc.home.theme/theme"), null, null, null, null);
            if (q != null && q.moveToFirst()) { id = q.getString(0); accent = q.getInt(1); }
        } catch (Throwable ignored) {
        } finally { if (q != null) q.close(); }
        if ("auto".equals(id)) {   // ccNC와 같은 규칙: 07~19시는 낮 테마
            int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
            id = h >= 7 && h < 19 ? "day" : "nebula";
        }
        Object[] t = THEMES[0];
        for (Object[] x : THEMES) if (x[0].equals(id)) t = x;
        return new Skin(c.getResources().getDisplayMetrics().density, (Integer) t[1], accent != 0 ? accent : (Integer) t[2], "day".equals(t[0]));
    }

    static int alpha(int color, int a) { return (a << 24) | (color & 0xFFFFFF); }

    int px(float dp) { return Math.round(dp * density); }

    GradientDrawable box(int fill, float radius, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(radius * density);
        if (stroke != 0) g.setStroke(Math.max(1, px(1)), stroke);
        return g;
    }

    TextView text(Context c, String s, float size, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }
}

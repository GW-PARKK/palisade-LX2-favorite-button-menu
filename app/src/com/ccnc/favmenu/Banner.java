package com.ccnc.favmenu;

import android.content.Context;
import android.graphics.PixelFormat;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 화면 아래에 잠깐 뜨는 띠. 누를 수 없고, 아래 화면을 막지 않는다. */
final class Banner {
    private final Context c;
    private View shown;

    Banner(Context c) { this.c = c; }

    void show(View v) {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(-2, -2, WindowManager.LayoutParams.TYPE_SYSTEM_ALERT,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        p.y = Math.round(28 * c.getResources().getDisplayMetrics().density);
        p.setTitle("FavMenu");
        wm().addView(v, p);
        remove();
        shown = v;
    }

    /** 첫 줄은 제목, 나머지는 설명. 줄은 글에 적은 곳에서만 바뀌고 낱말 중간에서 꺾이지 않는다. */
    void show(String text) {
        Skin s = Skin.load(c);
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(s.px(32), s.px(16), s.px(32), s.px(16));
        box.setBackgroundDrawable(s.box(s.panel, 26, s.border));
        String[] lines = text.split("\n");
        for (int i = 0; i < lines.length; i++) {
            TextView t = i == 0 ? s.text(c, lines[i], 19, s.text, true) : s.text(c, lines[i], 15, s.sub, false);
            t.setSingleLine(true);
            t.setGravity(Gravity.CENTER);
            if (i > 0) t.setPadding(0, s.px(5), 0, 0);
            box.addView(t, new LinearLayout.LayoutParams(-1, -2));
        }
        show(box);
    }

    void remove() {
        if (shown == null) return;
        try { wm().removeView(shown); } catch (Throwable ignored) { }
        shown = null;
    }

    private WindowManager wm() { return (WindowManager) c.getSystemService(Context.WINDOW_SERVICE); }
}

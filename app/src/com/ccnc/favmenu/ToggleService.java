package com.ccnc.favmenu;

import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.IBinder;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * 즐겨찾기 버튼을 짧게 누르면 그 버튼에 켜 둔 다음 메뉴를 바로 열고, 화면 아래 띠에 어디로 갔는지 잠깐 보여 준다.
 * 짧게 누른 신호는 버튼에서 손을 뗄 때만 오므로 길게 누르기와 겹치지 않는다.
 */
public final class ToggleService extends Service {
    private static final long HIDE_MS = 1500, MESSAGE_MS = 3000;

    private final Handler h = new Handler();
    private View strip;
    private Star star = Star.WHEEL;
    /** 띠가 떠 있는 동안, 방금 연 메뉴. 화면이 아직 바뀌는 중에 또 눌러도 여기서 다음으로 넘어간다. */
    private String opened;

    private final Runnable hide = new Runnable() { @Override public void run() { finish(); } };

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        try { press(Star.of(i)); } catch (Throwable t) { Log.w(Launcher.TAG, "toggle", t); finish(); }
        return START_NOT_STICKY;
    }

    private void press(Star s) {
        h.removeCallbacks(hide);
        if (s != star) opened = null;   // 다른 버튼을 눌렀다: 그 버튼의 목록으로 새로 시작
        star = s;
        List<String> on = Store.on(this, s), usable = new ArrayList<String>();
        for (String k : on) if (Launcher.usable(this, Targets.find(k))) usable.add(k);
        if (usable.isEmpty()) {
            opened = null;
            message(on.isEmpty() ? s.label + "에 켜 둔 메뉴가 없습니다. " + s.mark + "를 길게 눌러 고르세요."
                    : "켜 둔 메뉴를 지금 쓸 수 없습니다. " + s.mark + "를 길게 눌러 다른 메뉴를 켜세요.");
            return;
        }
        String cur = opened != null ? opened : Store.failed(this, s);
        if (cur == null) cur = Launcher.current(this, on);
        Targets.T t = Targets.find(Cycle.next(on, usable, cur));
        if (Launcher.open(this, t)) {
            opened = t.key;
            show(strip(usable, t.key));
            h.postDelayed(hide, HIDE_MS);
            Store.setLast(this, s, t.key);
            SettingsActivity.close();
        } else {
            opened = null;
            Store.setFailed(this, s, t.key);
            message(t.label + (t.kind == Targets.Kind.PHONE ? "를 열 수 없습니다. 휴대폰 연결을 확인하세요." : ": 열 수 없습니다."));
        }
    }

    private View strip(List<String> keys, String selected) {
        Skin s = Skin.load(this);
        LinearLayout row = new LinearLayout(this);
        row.setPadding(s.px(14), s.px(12), s.px(14), s.px(12));
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundDrawable(s.box(s.panel, 26, s.border));
        TextView mark = s.text(this, star.mark, 20, s.accent, false);
        mark.setPadding(s.px(8), 0, s.px(12), 0);
        row.addView(mark);
        for (String k : keys) {
            Targets.T t = Targets.find(k);
            boolean on = k.equals(selected);
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            if (on) cell.setBackgroundDrawable(s.box(Skin.alpha(s.accent, 0x38), 18, s.accent));
            cell.addView(new Icon(this, t.icon, on ? s.accent : s.sub), new LinearLayout.LayoutParams(s.px(38), s.px(38)));
            TextView l = s.text(this, t.label, 14, on ? s.text : s.sub, on);
            l.setSingleLine(true);
            l.setGravity(Gravity.CENTER);
            l.setPadding(0, s.px(5), 0, 0);
            cell.addView(l);
            int w = Math.min(s.px(116), (getResources().getDisplayMetrics().widthPixels - s.px(110)) / keys.size());
            row.addView(cell, new LinearLayout.LayoutParams(w, s.px(88)));
        }
        return row;
    }

    private void message(String text) {
        Skin s = Skin.load(this);
        TextView t = s.text(this, text, 18, s.text, false);
        t.setPadding(s.px(28), s.px(20), s.px(28), s.px(20));
        t.setBackgroundDrawable(s.box(s.panel, 26, s.border));
        show(t);
        h.postDelayed(hide, MESSAGE_MS);
    }

    private void show(View v) {
        WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(-2, -2, WindowManager.LayoutParams.TYPE_SYSTEM_ALERT,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        p.y = Math.round(28 * getResources().getDisplayMetrics().density);
        p.setTitle("FavMenu");
        wm.addView(v, p);
        remove();
        strip = v;
    }

    private void remove() {
        if (strip == null) return;
        try { ((WindowManager) getSystemService(WINDOW_SERVICE)).removeView(strip); } catch (Throwable ignored) { }
        strip = null;
    }

    private void finish() { opened = null; remove(); stopSelf(); }

    @Override public void onDestroy() { h.removeCallbacksAndMessages(null); remove(); super.onDestroy(); }
}

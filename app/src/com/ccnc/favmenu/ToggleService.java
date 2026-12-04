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
 * 즐겨찾기 버튼을 짧게 누를 때마다 그 버튼에 켜 둔 다음 메뉴로 넘어간다. 화면 아래 띠에 지금 고른 메뉴를 보여 주고, 잠깐 더 누르지 않으면 연다.
 * 바로 열지 않는 이유: 두세 칸 건너뛸 때 중간 메뉴(라디오, 안드로이드 오토 등)가 잠깐씩 열려 소리와 화면이 바뀌기 때문.
 */
public final class ToggleService extends Service {
    private static final long OPEN_MS = 600, HIDE_MS = 900, MESSAGE_MS = 3000;

    private final Handler h = new Handler();
    private View strip;
    private Star star = Star.WHEEL;
    private String pending;

    private final Runnable open = new Runnable() { @Override public void run() {
        Targets.T t = Targets.find(pending);
        pending = null;
        if (t == null) { finish(); return; }
        if (Launcher.open(ToggleService.this, t)) {
            Store.setLast(ToggleService.this, star, t.key);
            SettingsActivity.close();
            h.postDelayed(hide, HIDE_MS);
        } else {
            Store.setFailed(ToggleService.this, star, t.key);
            message(t.label + (t.kind == Targets.Kind.PHONE ? "를 열 수 없습니다. 휴대폰 연결을 확인하세요." : ": 열 수 없습니다."));
        }
    } };

    private final Runnable hide = new Runnable() { @Override public void run() { finish(); } };

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        try { press(Star.of(i)); } catch (Throwable t) { Log.w(Launcher.TAG, "toggle", t); finish(); }
        return START_NOT_STICKY;
    }

    private void press(Star s) {
        h.removeCallbacks(open);
        h.removeCallbacks(hide);
        if (s != star) pending = null;   // 고르던 중에 다른 버튼을 눌렀다: 그 버튼의 목록으로 새로 시작
        star = s;
        List<String> on = Store.on(this, s), usable = new ArrayList<String>();
        for (String k : on) if (Launcher.usable(this, Targets.find(k))) usable.add(k);
        if (usable.isEmpty()) {
            pending = null;
            message(on.isEmpty() ? s.label + "에 켜 둔 메뉴가 없습니다. " + s.mark + "를 길게 눌러 고르세요."
                    : "켜 둔 메뉴를 지금 쓸 수 없습니다. " + s.mark + "를 길게 눌러 다른 메뉴를 켜세요.");
            return;
        }
        String cur = pending != null ? pending : Store.failed(this, s);
        if (cur == null) cur = Launcher.current(this, on);
        pending = Cycle.next(on, usable, cur);
        show(strip(usable, pending));
        h.postDelayed(open, OPEN_MS);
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

    private void finish() { remove(); stopSelf(); }

    @Override public void onDestroy() { h.removeCallbacksAndMessages(null); remove(); super.onDestroy(); }
}

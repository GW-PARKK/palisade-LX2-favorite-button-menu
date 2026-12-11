package com.ccnc.favmenu;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.IBinder;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.InputStreamReader;

/**
 * 순정 내비가 구간단속 계산을 하는 동안 화면 왼쪽 아래에 작은 안내창을 띄운다. 지금 속도(차 속도), 순정 내비의 구간 평균속도,
 * 제한속도, 남은 거리, 남은 구간을 몇 km/h 이하로 달려야 평균이 제한 안에 드는지를 보여 준다.
 * 시스템 창이라 카플레이·안드로이드 오토 화면 위에도 뜬다. 누를 수 없고 아래 화면을 막지 않는다.
 * 읽기만 하고 차에 아무것도 보내지 않는다.
 */
public final class ZoneService extends Service {
    private static final long TICK_MS = 1000;

    private final Handler ui = new Handler();
    private final Zone zone = new Zone();   // ui 스레드에서만 쓴다
    private Thread reader;
    private Process proc;
    private volatile boolean stopped;
    private Object vehicle;
    private long clockOffset;   // 기록 시각 - 기기 시각

    private View box;
    private TextView title, speed, avg, info;
    private Skin skin;

    private final Runnable tick = new Runnable() { @Override public void run() { tick(); } };

    /** 설정 창에서 안내창을 껐을 때. 떠 있던 창도 내린다. */
    static void stop(Context c) {
        try { c.stopService(new Intent(c, ZoneService.class)); } catch (Throwable t) { Log.w(Launcher.TAG, "zone stop", t); }
    }

    static void start(Context c) {
        try { c.startService(new Intent(c, ZoneService.class)); } catch (Throwable t) { Log.w(Launcher.TAG, "zone start", t); }
    }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        if (!Store.opt(this, Store.ZONE)) { stopSelf(); return START_NOT_STICKY; }   // 설정에서 안내창을 껐다
        if (reader == null && CarLog.allowed(this)) {
            reader = new Thread("zone") { @Override public void run() { read(); } };
            reader.start();
        }
        return START_STICKY;
    }

    /** 순정 내비 기록을 계속 읽는다. 처음에는 쌓여 있던 기록부터 읽으므로, 앱이 다시 켜져도 구간 안이면 바로 이어서 띄운다. */
    private void read() {
        while (!stopped) {
            try {
                proc = new ProcessBuilder("logcat", "-b", "system", "-b", "main", "-v", "time", "-s", "CoNA:I", "ExSL:I")
                        .redirectErrorStream(true).start();
                proc.getOutputStream().close();
                BufferedReader r = new BufferedReader(new InputStreamReader(proc.getInputStream(), "UTF-8"), 8192);
                for (String l; !stopped && (l = r.readLine()) != null; ) {
                    if (!l.contains("current calc sec") && !l.contains("SecEnd Alert Camera") && !l.contains("updateAlertMainCameraInfo")
                            && !l.contains(Zone.PAUSE)) continue;
                    final String line = l;
                    long at;
                    try { at = CarLog.time(l); } catch (Throwable t) { continue; }
                    final long when = at;
                    ui.post(new Runnable() { @Override public void run() { feed(line, when); } });
                }
            } catch (Throwable t) { Log.w(Launcher.TAG, "zone read", t); }
            if (proc != null) proc.destroy();
            if (!stopped) SystemClock.sleep(5000);   // logcat이 끝나면 잠시 뒤 다시 읽는다
        }
    }

    private void feed(String line, long at) {
        if (!zone.feed(line, at)) return;
        if (zone.in && logNow() - at < Zone.QUIET_MS) show(); else hide();   // 처음에 읽는 지난 기록으로는 띄우지 않는다
    }

    /** 지금 시각을 기록 시각 기준으로. 기록에는 연도가 없어 기록 시각으로 맞춰 계산한다. */
    private long logNow() {
        try { return CarLog.time(new java.text.SimpleDateFormat("MM-dd HH:mm:ss.SSS", java.util.Locale.US).format(new java.util.Date())); }
        catch (Throwable t) { return zone.lastAt; }
    }

    private void tick() {
        ui.removeCallbacks(tick);
        if (!zone.in || box == null) return;
        long now = logNow();
        if (now - zone.lastAt > Zone.QUIET_MS) { zone.clear(); hide(); return; }
        // 순정 내비가 구간 평균을 낼 때 쓰는 속도(내비 화면의 속도와 같음). 차 센서 속도는 몇 km/h 달라서
        // 평균과 기준이 어긋나므로, 내비 속도를 아직 못 받았을 때만 쓴다.
        int v = zone.cur;
        if (v < 0) v = vehicleSpeed();
        int lim = zone.limit;
        speed.setText(v < 0 ? "--" : String.valueOf(v));
        speed.setTextColor(lim > 0 && v > lim ? 0xFFFF5A4E : skin.text);
        title.setText(lim > 0 ? "구간단속 " + lim : "구간단속");
        avg.setText(zone.avg < 0 ? "--" : String.valueOf(zone.avg));
        avg.setTextColor(lim > 0 && zone.avg > lim ? 0xFFFF5A4E : lim > 0 && zone.avg >= lim - 3 ? 0xFFFFB03A : skin.text);
        int d = zone.dist(now);
        String left = d < 0 ? "남은 거리 --" : d >= 1000
                ? String.format(java.util.Locale.US, "남은 거리 %.1fkm", d / 1000.0) : "남은 거리 " + d + "m";
        int need = zone.needed(now);
        String hint = need < 0 ? "" : need == 0 ? "\n평균을 제한 안으로 맞출 수 없음" : need < lim ? "\n남은 구간 " + need + "km/h 이하" : "";
        info.setText(left + hint);
        ui.postDelayed(tick, TICK_MS);
    }

    /** 차 속도(km/h). 클러스터에 나오는 속도와 같은 값. 차가 아니면 -1. */
    private int vehicleSpeed() {
        try {
            if (vehicle == null) vehicle = Class.forName("com.hkmc.micom.VehicleInfoManager").getConstructor(Context.class).newInstance(getApplicationContext());
            int v = (Integer) vehicle.getClass().getMethod("getVehicleSpeed").invoke(vehicle);
            return v < 0 || v > 300 ? -1 : v;
        } catch (Throwable t) { return -1; }
    }

    private void show() {
        if (box == null) {
            skin = Skin.load(this);
            LinearLayout b = new LinearLayout(this);
            b.setOrientation(LinearLayout.VERTICAL);
            b.setPadding(skin.px(12), skin.px(6), skin.px(12), skin.px(7));
            b.setBackgroundDrawable(skin.box(skin.panel, 12, skin.border));
            title = skin.text(this, "구간단속", 10, skin.accent, true);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.BOTTOM);
            speed = skin.text(this, "--", 22, skin.text, true);
            TextView unit = skin.text(this, "  평균 ", 10, skin.sub, false);
            avg = skin.text(this, "--", 14, skin.text, true);
            row.addView(speed);
            row.addView(unit);
            row.addView(avg);
            info = skin.text(this, "", 10, skin.sub, false);
            b.addView(title);
            b.addView(row);
            b.addView(info);
            WindowManager.LayoutParams p = new WindowManager.LayoutParams(-2, -2, WindowManager.LayoutParams.TYPE_SYSTEM_ALERT,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
            p.gravity = Gravity.BOTTOM | Gravity.LEFT;
            p.x = skin.px(10);
            p.y = skin.px(10);
            p.setTitle("FavMenuZone");
            try { wm().addView(b, p); box = b; } catch (Throwable t) { Log.w(Launcher.TAG, "zone show", t); return; }
        }
        tick();
    }

    private void hide() {
        ui.removeCallbacks(tick);
        if (box == null) return;
        try { wm().removeView(box); } catch (Throwable ignored) { }
        box = null;
    }

    private WindowManager wm() { return (WindowManager) getSystemService(Context.WINDOW_SERVICE); }

    @Override public void onDestroy() {
        stopped = true;
        if (proc != null) proc.destroy();
        hide();
        ui.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}

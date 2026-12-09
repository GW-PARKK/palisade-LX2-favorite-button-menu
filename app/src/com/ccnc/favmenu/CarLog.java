package com.ccnc.favmenu;

import android.content.Context;
import android.content.pm.PackageManager;
import android.util.Log;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 차의 시스템 기록(logcat). 순정이 방송으로 알려 주지 않는 두 가지를 읽는다. 읽기만 하고 차에 아무것도 보내지 않는다.
 * 맵 버튼을 누른 시간: 맵 방송은 손을 뗄 때 한 번만 오고 짧게·길게를 구분하지 않는다.
 * 구간단속: 순정 내비가 구간 안에서 약 1초마다 남기는 구간 평균 계산(CoNA "current calc sec").
 */
final class CarLog {
    private CarLog() {}

    static boolean allowed(Context c) {
        return c.checkCallingOrSelfPermission("android.permission.READ_LOGS") == PackageManager.PERMISSION_GRANTED;
    }

    /** 방금 뗀 맵 버튼을 누르고 있던 시간(ms). 모르면 -1. */
    static long mapHeld() {
        String down = null, up = null;
        try {
            BufferedReader r = open("system", "ModeKeyDispatcher:V");
            try {
                for (String l; (l = r.readLine()) != null; ) {
                    if (!l.contains("from Android") || !l.contains("KEYCODE_SHORTCUT_MAP,")) continue;
                    if (l.contains("ACTION_DOWN") && l.contains("repeatCount=0,")) { down = l; up = null; }
                    else if (l.contains("ACTION_UP")) up = l;
                }
            } finally { r.close(); }
            return down == null || up == null ? -1 : held(time(down), time(up), time(new SimpleDateFormat(TIME, Locale.US).format(new Date())));
        } catch (Throwable t) { Log.w(Launcher.TAG, "map key", t); return -1; }
    }

    /** 다른 곳(핸들의 지도 버튼 등)에서 온 방송을 예전에 누른 맵 버튼으로 잘못 보지 않게 3초 안의 것만 쓴다. */
    static long held(long down, long up, long now) {
        return now - up > 3000 || now < up - 1000 || up < down || up - down > 15000 ? -1 : up - down;
    }

    /** 구간 평균을 계산한 가장 최근 줄, 구간 도중 빠졌으면 구간 카메라 멈춤 줄. 없으면 null. 구간 안에서는 약 1초마다 새 줄이 생긴다. */
    static String range() {
        String last = null;
        try {
            BufferedReader r = open("main", "CoNA:I");
            try { last = Zone.latest(r); } finally { r.close(); }
        } catch (Throwable t) { Log.w(Launcher.TAG, "range", t); }
        return last;
    }

    private static final String TIME = "MM-dd HH:mm:ss.SSS";

    static long time(String line) throws Exception {
        return new SimpleDateFormat(TIME, Locale.US).parse(line.substring(0, TIME.length())).getTime();
    }

    private static BufferedReader open(String buffer, String tag) throws Exception {
        Process p = new ProcessBuilder("logcat", "-d", "-b", buffer, "-v", "time", "-s", tag).redirectErrorStream(true).start();
        p.getOutputStream().close();
        return new BufferedReader(new InputStreamReader(p.getInputStream(), "UTF-8"), 8192);
    }
}

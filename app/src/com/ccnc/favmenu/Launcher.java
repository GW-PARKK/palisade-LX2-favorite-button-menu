package com.ccnc.favmenu;

import android.app.ActivityManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;

/** 메뉴를 열고, 지금 쓸 수 있는지와 무엇이 떠 있는지 알아낸다. */
final class Launcher {
    private Launcher() {}

    static final String TAG = "FavMenu";
    /** 지도 앱이 앞으로 나온 뒤 지도 화면으로 보내는 신호까지의 시간 (ccNC 내비게이션과 같다). */
    private static final long MAP_SHORTCUT_MS = 800;

    static boolean installed(Context c, Targets.T t) {
        if (t.kind == Targets.Kind.HOME) return true;
        try { c.getPackageManager().getPackageInfo(t.pkg, 0); return true; } catch (Exception e) { return false; }
    }

    /** 휴대폰 화면은 휴대폰이 연결돼 있어야 열린다. 차에 물어볼 수 없으면 되는 것으로 본다. */
    static boolean connected(Context c, Targets.T t) {
        if (t.kind != Targets.Kind.PHONE) return true;
        try {
            Object m = Car.modeManager(c);
            Object r = m.getClass().getMethod("getAvailableMediaModes").invoke(m);
            if (!(r instanceof int[])) return true;
            for (int x : (int[]) r) if (x == t.mode) return true;
            return false;
        } catch (Throwable e) { return true; }
    }

    static boolean usable(Context c, Targets.T t) { return installed(c, t) && connected(c, t); }

    static boolean open(Context c, Targets.T t) {
        try {
            switch (t.kind) {
                case HOME: home(c); break;
                case PHONE: if (!phone(c, t)) return false; break;
                default: app(c, t);
            }
            Log.i(TAG, "opened " + t.key);
            return true;
        } catch (Throwable e) {
            Log.w(TAG, "can't open " + t.key, e);
            return false;
        }
    }

    static void home(Context c) {
        c.startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    private static void app(Context c, Targets.T t) {
        Intent i = new Intent(Intent.ACTION_MAIN).setComponent(new ComponentName(t.pkg, t.cls))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        if (t.open != null) i.putExtra("open", t.open).putExtra("tab", 0);
        c.startActivity(i);
        if (t.kind != Targets.Kind.MAP) return;
        final Context app = c.getApplicationContext();
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() { @Override public void run() {
            app.sendBroadcast(new Intent("com.hkmc.intent.action.NAVI_SHORTCUT"));
        } }, MAP_SHORTCUT_MS);
    }

    /**
     * 순정은 안드로이드 오토 화면을 다른 앱이 직접 열지 못하게 막아 두었다(exported=false). 그래서 순정 홈처럼
     * 차의 모드 전환(launchMode)으로 열고, 안 되면 공개된 길(액티비티, 안드로이드 오토 서비스)을 차례로 써 본다.
     */
    private static boolean phone(Context c, Targets.T t) {
        try {
            Object m = Car.modeManager(c);
            m.getClass().getMethod("launchMode", int.class, boolean.class).invoke(m, t.mode, true);
            return true;
        } catch (InvocationTargetException e) {
            Log.w(TAG, t.key + ": launchMode refused: " + e.getCause());
        } catch (Throwable e) {
            Log.w(TAG, t.key + ": no launchMode: " + e);
        }
        try { app(c, t); return true; } catch (Throwable e) { Log.w(TAG, t.key + ": not startable: " + e); }
        if (t.mode != Targets.MODE_ANDROID_AUTO) return false;
        try {
            return c.startService(new Intent("com.hkmc.intent.action.GPM_SHORTCUT").setPackage(t.pkg)
                    .putExtra("com.hkmc.mode.EXTRA_SHORTCUT_REASON", 3)) != null;
        } catch (Throwable e) {
            Log.w(TAG, t.key + ": GPM_SHORTCUT: " + e);
            return false;
        }
    }

    /** 지금 화면에 떠 있는, 켜 둔 메뉴. 켜 둔 메뉴가 아니면 null. */
    static String current(Context c, List<String> on) {
        String last = Store.last(c);
        // 안드로이드 5부터는 다른 앱의 화면을 알려 주지 않는다(에뮬레이터). 차는 4.4라서 알 수 있다.
        if (Build.VERSION.SDK_INT >= 21) return last;
        String top = null;
        try {
            List<ActivityManager.RunningTaskInfo> r =
                    ((ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE)).getRunningTasks(1);
            if (!r.isEmpty()) top = r.get(0).topActivity.getPackageName();
        } catch (Throwable e) { return last; }
        if (c.getPackageName().equals(top)) return last;   // 설정 창이 떠 있다
        List<String> pkgs = new ArrayList<String>();
        for (String k : on) {
            Targets.T t = Targets.find(k);
            pkgs.add(t.kind == Targets.Kind.HOME ? homePackage(c) : t.pkg);
        }
        return Cycle.current(on, pkgs, top, last);
    }

    private static String homePackage(Context c) {
        ResolveInfo r = c.getPackageManager().resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0);
        return r == null ? null : r.activityInfo.packageName;
    }
}

package com.ccnc.favmenu;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.util.Log;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 맵 버튼과 시동. 순정 지도보다 먼저 받아서 길게 누른 것이면 방송을 멈추고(지도가 열리지 않음) 자동감속을 바꾼다.
 * 짧게 눌렀거나 누른 시간을 알 수 없으면 그대로 순정에 넘긴다.
 */
public final class MapReceiver extends BroadcastReceiver {
    /** 3 = 실제 버튼. 홈 화면의 지도 카드 등은 다른 값이다. */
    private static final String REASON = "com.hkmc.mode.EXTRA_SHORTCUT_REASON";
    /** 순정이 길게 누른 것으로 보는 시간과 같다. */
    private static final long HOLD_MS = 800;
    /** 누른 시간을 이 안에 알아내지 못하면 기다리지 않고 지도를 연다. */
    private static final long GIVE_UP_MS = 500;

    @Override public void onReceive(Context context, Intent i) {
        final Context c = context.getApplicationContext();
        if (Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())) {
            // 맵 버튼 기능을 끈 경우에는 순정 설정을 건드리지 않는다(이 앱이 꺼 둔 것이 남아 있을 때만 다시 켠다).
            if (Store.opt(c, Store.MAP) || Store.slowdown(c) != null) service(c, SlowdownService.BOOT);
            ZoneService.start(c);
            return;
        }
        if (i.getIntExtra(REASON, 0) != 3 || !isOrderedBroadcast() || !CarLog.allowed(c)) return;
        if (!Store.opt(c, Store.MAP)) {   // 맵 버튼 길게 기능을 껐다: 순정대로 둔다
            ZoneService.start(c);
            if (Store.slowdown(c) != null) service(c, null);
            return;
        }
        final PendingResult r = goAsync();
        final AtomicBoolean passed = new AtomicBoolean();
        new Handler().postDelayed(new Runnable() { @Override public void run() {
            if (passed.compareAndSet(false, true)) r.finish();
        } }, GIVE_UP_MS);
        new Thread("mapkey") { @Override public void run() {
            boolean held = false;
            try { held = CarLog.mapHeld() >= HOLD_MS; }
            finally {
                if (passed.compareAndSet(false, true)) {
                    if (held) r.abortBroadcast();
                    r.finish();
                }
            }
            ZoneService.start(c);   // 부팅 방송을 놓쳤거나 앱이 죽어 있었으면 다시 켠다
            try {
                if (held) { Car.wake(c); service(c, SlowdownService.KEY); }
                else if (Store.slowdown(c) != null) service(c, null);   // 앱이 죽어 있었으면 다시 켜는 일을 이어서 한다
            } catch (Throwable t) { Log.w(Launcher.TAG, "map key", t); }
        } }.start();
    }

    private static void service(Context c, String action) { c.startService(new Intent(c, SlowdownService.class).setAction(action)); }
}

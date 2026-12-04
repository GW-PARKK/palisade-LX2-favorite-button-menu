package com.ccnc.favmenu;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/**
 * 핸들 ★ · 내비 ☆ 버튼. 차는 이 버튼을 순서 있는 방송으로 알리고, 받는 순정 앱(버튼 설정)은 우선순위가 0이다.
 * 우선순위 1000으로 먼저 받아 처리하고 방송을 멈추므로 순정 파일을 고치지 않는다. 앱을 지우면 바로 순정 동작으로 돌아간다.
 */
public final class StarReceiver extends BroadcastReceiver {
    /** 1 = 짧게, 2 = 길게. */
    private static final String RUNNING_STATE = "com.hkmc.mode.EXTRA_RUNNING_STATE";

    @Override public void onReceive(Context c, Intent i) {
        Star s = Star.pressed(i);
        if (s == null || !isOrderedBroadcast()) return;
        // 후진 중에는 순정에 맡긴다: 화면을 바꾸지 않고 "후진 중에는 쓸 수 없습니다"를 띄운다.
        if (Car.reversing(c)) return;
        try {
            if (i.getIntExtra(RUNNING_STATE, 1) == 2) {
                c.startActivity(new Intent(c, SettingsActivity.class).putExtra(Star.EXTRA, s.key).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } else {
                c.startService(new Intent(c, ToggleService.class).putExtra(Star.EXTRA, s.key));
            }
            abortBroadcast();
            Car.wake(c);
        } catch (Throwable t) {
            Log.w(Launcher.TAG, "can't handle " + s + ": leaving it to the stock app", t);
        }
    }
}

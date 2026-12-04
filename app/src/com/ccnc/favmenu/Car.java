package com.ccnc.favmenu;

import android.content.Context;
import android.util.Log;

/** 차의 순정 서비스. 차가 아니거나(에뮬레이터) 부를 수 없으면 조용히 기본값을 준다. */
final class Car {
    private Car() {}

    private static Object make(Context c, String cls) throws Exception {
        return Class.forName(cls).getConstructor(Context.class).newInstance(c.getApplicationContext());
    }

    static Object modeManager(Context c) throws Exception { return make(c, "com.hkmc.mode.ModeManager"); }

    private static boolean ask(Context c, String cls, String method) {
        try {
            Object o = make(c, cls);
            return Boolean.TRUE.equals(o.getClass().getMethod(method).invoke(o));
        } catch (Throwable t) { return false; }
    }

    /** 후진 카메라가 떠 있다 (순정 버튼 설정과 같은 조건: 전방 카메라를 보는 중은 아님). */
    static boolean reversing(Context c) {
        return ask(c, "com.hkmc.device.EngineeringMode", "getReverseState") && !ask(c, "com.hkmc.pgs.PgsManager", "isFrontViewOn");
    }

    /** 화면이 꺼져 있으면 켠다. 순정도 버튼 설정 창을 열 때 이것을 부른다. */
    static void wake(Context c) { ask(c, "com.hkmc.device.EngineeringMode", "powerOnProcess"); }

    /** 순정 버튼 설정에 다른 기능이 지정돼 있다. 그러면 짧게 누른 것이 우리에게 오지 않는다(길게는 온다). */
    static boolean taken(Star s) {
        try {
            String v = (String) Class.forName("android.os.SystemProperties").getMethod("get", String.class, String.class).invoke(null, s.prop, "");
            return v.length() > 0 && !v.equals(s.action);
        } catch (Throwable t) { return false; }
    }

    /** 순정 버튼 설정을 '없음'으로 바꿔 짧게 누른 것도 우리가 받는다. */
    static boolean release(Context c, Star s) {
        try {
            Object m = modeManager(c);
            return Boolean.TRUE.equals(m.getClass().getMethod("setKey", int.class, String.class).invoke(m, s.id, s.action));
        } catch (Throwable t) { Log.w(Launcher.TAG, "setKey " + s, t); return false; }
    }
}

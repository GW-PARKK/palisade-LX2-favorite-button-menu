package com.ccnc.favmenu;

import android.content.Context;
import android.util.Log;

/**
 * 순정 차량 설정의 고속도로 자동감속 켜기/끄기. 순정 설정 화면이 부르는 함수를 그대로 부른다(com.hkmc.usm.USMManager).
 * 차마다 있는 메뉴가 달라서 순정과 같은 순서로 이 차에 있는 것을 고른다:
 * 안전구간 자동감속 → 같은 메뉴의 HCU 방식 → 주행속도 자동 조절(쓰기는 순정도 안전구간 함수를 부른다).
 */
final class Slowdown {
    static final int OFF = 1, ON = 2;
    private static final String ZONE = "Assistance_HighwayAutoSpeedZoneSlowdown", HCU = ZONE + "Hcu", SPEED = "Assistance_HighwayAutoSpeedChange";
    private static final String[][] ITEMS = {{ZONE, ZONE}, {HCU, HCU}, {SPEED, ZONE}};

    private final Context c;
    private Object usm;

    Slowdown(Context c) { this.c = c.getApplicationContext(); }

    private Object usm() throws Exception {
        if (usm == null) usm = Class.forName("com.hkmc.usm.USMManager").getConstructor(Context.class).newInstance(c);
        return usm;
    }

    private int read(String name) throws Exception { return ((Number) usm().getClass().getMethod("get" + name).invoke(usm())).intValue(); }

    /** 시동이 켜져 있는지. 순정 설정 화면도 시동이 꺼져 있으면 바꾸지 못하게 한다. 읽지 못하면 켜진 것으로 보고 실제 값으로 판단한다. */
    boolean ignition() {
        try {
            Class<?> v = Class.forName("com.hkmc.VehicleInfoManager");
            Object m = v.getMethod("getInstance", Context.class).invoke(null, c);
            Object bcm = v.getMethod("getService", String.class).invoke(m, v.getField("BCM_SERVICE").get(null));
            return (Boolean) bcm.getClass().getMethod("getIGNStatus").invoke(bcm);
        } catch (Throwable t) { Log.w(Launcher.TAG, "ignition: " + t); return true; }
    }

    /** 1 꺼짐, 2 켜짐. 그 밖의 값은 지금 바꿀 수 없거나 이 차에 없음. */
    int get() {
        try {
            for (String[] i : ITEMS) { int v = read(i[0]); if (v == OFF || v == ON) return v; }
        } catch (Throwable t) { Log.w(Launcher.TAG, "slowdown get", t); }
        return -1;
    }

    /** 바꾸고, 차에서 다시 읽은 값이 실제로 바뀌었는지 최대 3초 기다려 확인한다. */
    boolean set(int want) {
        try {
            for (String[] i : ITEMS) {
                int v = read(i[0]);
                if (v != OFF && v != ON) continue;
                if (v == want) return true;
                usm().getClass().getMethod("set" + i[1], int.class).invoke(usm(), want);
                for (int n = 0; n < 15; n++) { Thread.sleep(200); if (read(i[0]) == want) return true; }
                return false;
            }
        } catch (Throwable t) { Log.w(Launcher.TAG, "slowdown set", t); usm = null; }
        return false;
    }
}

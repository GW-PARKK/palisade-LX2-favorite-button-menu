package com.ccnc.favmenu;

import android.content.Context;
import android.content.SharedPreferences;
import android.provider.Settings;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * 버튼마다 켜 둔 메뉴(순서 포함)와, 마지막으로 연 메뉴.
 * 켜 둔 메뉴는 차의 설정 저장소에 둔다: NEMESIS는 업데이트할 때 앱을 지우고 다시 깔아서 앱 안에 두면 매번 사라진다.
 */
final class Store {
    private Store() {}

    private static SharedPreferences p(Context c) { return c.getSharedPreferences("favmenu", Context.MODE_PRIVATE); }

    static List<String> on(Context c, Star s) {
        List<String> out = new ArrayList<String>();
        String v = Settings.System.getString(c.getContentResolver(), "favmenu_" + s.key);
        for (String k : (v == null ? s.defaultOn : v).split(",")) {
            if (Targets.find(k) != null && !out.contains(k)) out.add(k);
        }
        return out;
    }

    // 차는 시동을 끄면 곧 전원이 끊기므로 apply()가 아니라 commit()으로 바로 쓴다.
    static void setOn(Context c, Star s, List<String> on) {
        Settings.System.putString(c.getContentResolver(), "favmenu_" + s.key, TextUtils.join(",", on));
        p(c).edit().remove("failed." + s.key).commit();
    }

    /** 이 앱이 자동감속을 꺼 둔 상태(wait 구간 기다림, in 구간 안)거나 부팅 뒤 켜려고 기다리는 중(boot). 할 일이 없으면 null. 앱을 다시 깔아도 남게 차의 저장소에 둔다. */
    static String slowdown(Context c) {
        String v = Settings.System.getString(c.getContentResolver(), "favmenu_slowdown_off");
        return v == null || v.length() == 0 ? null : v;
    }

    static void setSlowdown(Context c, String v) { Settings.System.putString(c.getContentResolver(), "favmenu_slowdown_off", v == null ? "" : v); }

    /** 설정 창의 기능 켜기·끄기. 처음에는 모두 켜짐. 다시 설치해도 남게 차의 저장소에 둔다. */
    static final String MAP = "map", RESTORE = "restore", ZONE = "zone";

    static boolean opt(Context c, String name) { return !"0".equals(Settings.System.getString(c.getContentResolver(), "favmenu_opt_" + name)); }

    static void setOpt(Context c, String name, boolean on) { Settings.System.putString(c.getContentResolver(), "favmenu_opt_" + name, on ? "1" : "0"); }

    static String last(Context c) { return p(c).getString("last", null); }

    static void setLast(Context c, Star s, String key) { p(c).edit().putString("last", key).remove("failed." + s.key).commit(); }

    /** 방금 열지 못한 메뉴. 다음에 누르면 그 다음 메뉴로 넘어가서, 안 열리는 메뉴에 막히지 않게 한다. */
    static String failed(Context c, Star s) { return p(c).getString("failed." + s.key, null); }

    static void setFailed(Context c, Star s, String key) { p(c).edit().putString("failed." + s.key, key).commit(); }
}

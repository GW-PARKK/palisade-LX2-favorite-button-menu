package com.ccnc.favmenu;

import android.content.Intent;

/** 즐겨찾기 버튼 두 개. 켜 둔 메뉴를 각각 따로 가진다. */
enum Star {
    WHEEL("wheel", "★", "핸들 버튼", "com.mobis.intent.action.SWRC_CUSTOM_SHORTCUT", "persist.sys.key.swrccustom", 5,
            "androidauto,map,media,radio"),
    HEAD("head", "☆", "내비 버튼", "com.mobis.intent.action.CUSTOM_SHORTCUT", "persist.sys.key.custom", 3,
            "climate,vehicle,weather");

    static final String EXTRA = "star";

    final String key, mark, label;
    /** 버튼을 누르면 차가 보내는 방송. 순정 버튼 설정이 '없음'일 때의 값이기도 하다. */
    final String action;
    /** 순정 버튼 설정에서 고른 기능이 들어 있는 속성과, ModeManager.setKey가 쓰는 버튼 번호. */
    final String prop;
    final int id;
    /** 처음 설치했을 때 켜져 있는 메뉴. 이 순서대로 바뀐다. */
    final String defaultOn;

    Star(String key, String mark, String label, String action, String prop, int id, String defaultOn) {
        this.key = key; this.mark = mark; this.label = label; this.action = action; this.prop = prop; this.id = id; this.defaultOn = defaultOn;
    }

    /** 차가 보낸 방송이 어느 버튼인지. 버튼 방송이 아니면 null. */
    static Star pressed(Intent i) {
        for (Star s : values()) if (s.action.equals(i.getAction())) return s;
        return null;
    }

    /** 앱 안에서 주고받는 버튼. 없으면(NEMESIS의 '실행'으로 연 경우) 핸들. */
    static Star of(Intent i) { return HEAD.key.equals(i == null ? null : i.getStringExtra(EXTRA)) ? HEAD : WHEEL; }
}

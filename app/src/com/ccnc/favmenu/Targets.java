package com.ccnc.favmenu;

/** 즐겨찾기 버튼으로 오갈 수 있는 메뉴 전체. 여기만 고치면 설정 창의 목록이 바뀝니다. */
final class Targets {
    private Targets() {}

    enum Kind {
        /** 액티비티를 바로 연다. */
        APP,
        /** 순정 내비게이션 지도. */
        MAP,
        /** 안드로이드 오토 / 애플 카플레이. 차의 모드 전환으로 열고, 휴대폰이 연결됐을 때만 쓸 수 있다. */
        PHONE,
        /** 홈 화면. */
        HOME
    }

    /** com.hkmc.mode.ModeConstants.ModeType */
    static final int MODE_CARPLAY = 0x73, MODE_ANDROID_AUTO = 0x74;

    static final class T {
        final String key, label, pkg, cls, icon;
        final Kind kind;
        /** PHONE: 모드 번호. */
        final int mode;
        /** 액티비티에 넘길 "open" 값 (ccNC 환경설정의 특정 화면). */
        final String open;

        T(String key, String label, Kind kind, String pkg, String cls, int mode, String open, String icon) {
            this.key = key; this.label = label; this.kind = kind; this.pkg = pkg; this.cls = cls;
            this.mode = mode; this.open = open; this.icon = icon;
        }
    }

    private static T app(String key, String label, String pkg, String cls, String icon) {
        return new T(key, label, Kind.APP, pkg, cls, 0, null, icon);
    }

    private static T ccnc(String key, String label, String icon) {
        return app(key, label, "dev.ccnc." + key, "dev.ccnc." + key + ".MainActivity", icon);
    }

    static final T[] LIST = {
        new T("androidauto", "안드로이드 오토", Kind.PHONE, "com.google.android.projection.sink",
                "com.google.android.projection.sink.ui.MainActivity", MODE_ANDROID_AUTO, null, Icon.ANDROID_AUTO),
        new T("carplay", "애플 카플레이", Kind.PHONE, "com.daudio.app.dipo",
                "com.daudio.app.dipo.ui.DipoActivity", MODE_CARPLAY, null, Icon.CARPLAY),
        new T("map", "지도", Kind.MAP, "com.mnsoft.navi", "com.mnsoft.navi.NaviApp", 0, null, Icon.MAP),
        ccnc("navi", "내비게이션", Icon.NAVI),
        ccnc("media", "미디어", Icon.MEDIA),
        ccnc("radio", "라디오", Icon.RADIO),
        ccnc("phone", "전화", Icon.PHONE),
        ccnc("voicememo", "음성 메모", Icon.MIC),
        ccnc("climate", "공조", Icon.CLIMATE),
        ccnc("weather", "날씨", Icon.WEATHER),
        new T("vehicle", "차량 설정", Kind.APP, "dev.ccnc.settings", "dev.ccnc.settings.MainActivity", 0, "com.android.vehiclesettings.VehicleSetting", Icon.CAR),
        ccnc("settings", "환경설정", Icon.SETTINGS),
        app("bluelink", "블루링크", "com.hkmc.telematics.apps.Vrm.main",
                "com.hkmc.telematics.apps.Vrm.main.BluelinkUvoMenu", Icon.BLUELINK),
        ccnc("profile", "프로필", Icon.PROFILE),
        new T("home", "홈 화면", Kind.HOME, null, null, 0, null, Icon.HOME),
    };

    static T find(String key) {
        for (T t : LIST) if (t.key.equals(key)) return t;
        return null;
    }
}

package com.ccnc.favmenu;

/** ☆ 메뉴에 들어가는 대상. 여기만 고치면 목록/순서/추가 가능. */
final class Targets {
    enum Kind { COMPONENT, MAP }
    static final class T {
        final String label, pkg, cls; final Kind kind;
        T(String l,String p,String c,Kind k){label=l;pkg=p;cls=c;kind=k;}
    }
    static final T[] LIST = {
        new T("안드로이드 오토","com.google.android.projection.sink","com.google.android.projection.sink.ui.MainActivity",Kind.COMPONENT),
        new T("맵",          "com.mnsoft.navi",                     "com.mnsoft.navi.NaviApp",                          Kind.MAP),
        new T("미디어",      "dev.ccnc.media",                      "dev.ccnc.media.MainActivity",                      Kind.COMPONENT),
        new T("라디오",      "dev.ccnc.radio",                      "dev.ccnc.radio.MainActivity",                      Kind.COMPONENT),
        new T("전화",        "dev.ccnc.phone",                      "dev.ccnc.phone.MainActivity",                      Kind.COMPONENT),
        new T("음성 메모",   "dev.ccnc.voicememo",                  "dev.ccnc.voicememo.MainActivity",                  Kind.COMPONENT),
        new T("공조",        "dev.ccnc.climate",                    "dev.ccnc.climate.MainActivity",                    Kind.COMPONENT),
        new T("환경설정",    "dev.ccnc.settings",                   "dev.ccnc.settings.MainActivity",                   Kind.COMPONENT),
    };
}

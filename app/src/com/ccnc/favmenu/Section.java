package com.ccnc.favmenu;

/**
 * 자동감속을 끈 뒤 언제 다시 켤지 정하는 규칙. 구간단속이 끝나면 켜고, 끝난 것을 알 수 없으면 정해진 시간 뒤에 켠다.
 * 어떤 경우에도 꺼진 채로 남지 않게 하는 것이 목적이다.
 */
final class Section {
    enum Why { ENDED, NOT_FOUND, LOST }

    static final long FIND_MS = 10 * 60 * 1000, LOST_MS = 5 * 60 * 1000;
    private static final int INSIDE = 1;

    private boolean in;
    private String last;
    private long since;
    private int out;

    /** in: 이미 구간 안이었다(앱이 다시 켜져 이어서 본다). line: 지금까지의 마지막 기록. 예전 구간의 것일 수 있어 쓰지 않는다. */
    Section(boolean in, String line, long now) { this.in = in; last = line; since = now; }

    boolean in() { return in; }

    /** 2초마다 최근 기록을 넣는다. 다시 켤 때가 되면 이유를, 아니면 null을 준다. */
    Why step(String line, int info, long now) {
        boolean fresh = line != null && !line.equals(last);
        if (fresh) {
            last = line;
            if (info == INSIDE) { in = true; out = 0; }
            else if (in && ++out >= 2) return Why.ENDED;   // 잠깐 튄 값에 켜지지 않게 두 번 확인
            if (in) since = now;
        }
        if (now - since >= (in ? LOST_MS : FIND_MS)) return in ? Why.LOST : Why.NOT_FOUND;
        return null;
    }
}

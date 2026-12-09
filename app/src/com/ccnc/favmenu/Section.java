package com.ccnc.favmenu;

/**
 * 자동감속을 끈 뒤 언제 다시 켤지 정하는 규칙. 구간단속이 끝나면 켜고, 구간에 들어가지 않으면 정해진 시간 뒤에 켠다.
 * 어떤 경우에도 꺼진 채로 남지 않게 하는 것이 목적이다.
 * 구간 안에서는 순정 내비가 약 1초마다 구간 평균을 계산한 기록을 남긴다. 그 기록이 끊기면 구간이 끝난 것으로 본다.
 * 구간 도중 다른 길로 빠지면 순정 내비가 구간 카메라를 멈추는데(약 1.5초 뒤), 그 줄을 보면 바로 끝난 것으로 본다.
 */
final class Section {
    enum Why { ENDED, NOT_FOUND }

    /** 끈 뒤 이 안에 구간에 들어가지 않으면 켠다. */
    static final long FIND_MS = 10 * 60 * 1000;
    /** 구간 계산 기록이 이만큼 새로 오지 않으면 구간이 끝난 것으로 본다. */
    static final long END_MS = 2 * 1000;

    private boolean in;
    private String last;
    private long since;

    /** in: 이미 구간 안이었다(앱이 다시 켜져 이어서 본다). line: 지금까지의 마지막 기록. 예전 구간의 것일 수 있어 쓰지 않는다. */
    Section(boolean in, String line, long now) { this.in = in; last = line; since = now; }

    boolean in() { return in; }

    /** 2초마다 가장 최근의 구간 계산 기록을 넣는다(없으면 null). 다시 켤 때가 되면 이유를, 아니면 null을 준다. */
    Why step(String line, long now) {
        if (line != null && !line.equals(last)) {
            last = line;
            if (line.contains(Zone.PAUSE)) { if (in) return Why.ENDED; }   // 구간 도중 다른 길로 빠졌다: 바로 켠다
            else { in = true; since = now; }
        }
        if (now - since >= (in ? END_MS : FIND_MS)) return in ? Why.ENDED : Why.NOT_FOUND;
        return null;
    }
}

package com.ccnc.favmenu;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 구간단속 상태. 순정 지도가 남기는 기록 두 가지를 읽어 모은다. 읽기만 하고 차에 아무것도 보내지 않는다.
 * 크루즈용 값(updateSCC_HU_Navi_P): 구간 안인지, 끝 카메라까지 남은 거리, 순정 내비가 잰 구간 평균속도.
 * 단속 정보(updateTBTTrapInfo): 지금 안내 중인 제한속도.
 */
final class Zone {
    private static final Pattern SCC = Pattern.compile(
            "updateSCC_HU_Navi_P\\(\\).* rangeCamInfo: (\\d+) rangeCamDist: (\\d+) rangeCamSpdLimit: \\d+ rangeCamAvgMovingSpd: (\\d+)");
    private static final Pattern TRAP = Pattern.compile("updateTBTTrapInfo\\(\\).* speedLimit: (\\d+)");
    private static final int INSIDE = 1;
    /** 구간 정보가 이만큼 오지 않으면 안내를 내린다. 막혀 서 있으면 지도가 값을 덜 보낸다. */
    static final long QUIET_MS = 90 * 1000;

    boolean in;
    /** 끝 카메라까지 남은 거리(m), 구간 평균속도(km/h), 제한속도(km/h). 모르면 -1. */
    int dist = -1, avg = -1, limit = -1;
    /** 구간에 들어선 때(기록 시각)와 그때 남은 거리. 들어선 것을 못 봤으면 -1. */
    long startAt = -1;
    int startDist = -1;
    long lastAt;
    private int out;

    /** 기록 한 줄을 넣는다. 화면을 바꿔야 하면 true. at: 그 줄의 시각(ms). */
    boolean feed(String line, long at) {
        Matcher m = SCC.matcher(line);
        if (m.find()) {
            int info = Integer.parseInt(m.group(1));
            lastAt = at;
            if (info == INSIDE) {
                if (!in) {
                    in = true;
                    startAt = -1; startDist = -1;
                    limit = -1;
                }
                out = 0;
                int d = Integer.parseInt(m.group(2)), a = Integer.parseInt(m.group(3));
                dist = d == 65535 ? -1 : d;
                avg = a == 255 ? -1 : a;
                if (startAt < 0 && entered && dist > 0) { startAt = at; startDist = dist; }
                entered = false;
                return true;
            }
            entered = true;   // 다음에 구간 안 값이 오면 그때가 들어선 때다
            if (in && ++out >= 2) { clear(); return true; }   // 잠깐 튄 값에 내리지 않게 두 번 확인
            return false;
        }
        m = TRAP.matcher(line);
        if (m.find()) {
            int v = Integer.parseInt(m.group(1));
            if (v > 0 && v < 200) { limit = v; return in; }
        }
        return false;
    }

    /** 처음 읽은 줄이 이미 구간 안이면 들어선 때를 모른다. */
    private boolean entered;

    void clear() { in = false; dist = avg = limit = -1; startAt = -1; startDist = -1; out = 0; }

    /**
     * 평균을 제한속도 안으로 맞추려면 남은 거리를 몇 km/h 이하로 달려야 하는지. 모르면 -1, 이미 못 맞추면 0.
     * 들어선 뒤 지난 시간과 남은 거리로 계산한다(순정 평균과 조금 다를 수 있다).
     */
    int needed(long now) {
        if (limit <= 0 || startAt < 0 || startDist <= 0 || dist < 0) return -1;
        double allowed = startDist / (limit / 3.6);          // 전체 구간을 제한속도로 달릴 때 걸리는 시간(초)
        double left = allowed - (now - startAt) / 1000.0;    // 남은 시간(초)
        if (dist == 0) return -1;
        if (left <= 0) return 0;
        return (int) Math.floor(dist / left * 3.6);
    }
}

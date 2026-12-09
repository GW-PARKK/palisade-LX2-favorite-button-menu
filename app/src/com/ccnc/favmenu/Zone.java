package com.ccnc.favmenu;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 구간단속 상태. 순정 내비가 남기는 기록 세 가지를 읽어 모은다. 읽기만 하고 차에 아무것도 보내지 않는다.
 * 구간 계산(CoNA "current calc sec"): 구간 안에서 약 1초마다 나온다. 지금 속도, 구간 평균속도, 구간에 들어선 뒤 센 횟수.
 * 끝 카메라 안내(CoNA "SecEnd Alert Camera"): 제한속도.
 * 카메라 안내(ExSL "updateAlertMainCameraInfo"): 다음 카메라까지 남은 거리. 구간 안에서는 끝 카메라까지의 거리다.
 * 구간 카메라 멈춤(CoNA "CCE_RG_SECCAM_PAUSE_EVENT"): 구간 도중 다른 길로 빠지면 약 1.5초 뒤에 나온다. 순정 화면의 구간 안내도
 * 이때 사라진다. 그 뒤에도 순정 내비는 경로에서 500m 벗어날 때까지(약 25초) 구간 계산 줄을 같은 횟수에 이어서 남기므로,
 * 멈춘 뒤 이어지는 계산 줄은 무시하고 횟수가 처음부터 다시 세어질 때(새 구간)부터 다시 본다.
 */
final class Zone {
    static final String PAUSE = "CCE_RG_SECCAM_PAUSE_EVENT";
    static final Pattern CALC = Pattern.compile(
            "current calc sec Cur Speed\\[(\\d+) km/h\\] Avg Speed\\[(\\d+) km/h\\].*UpdateCount\\[(\\d+)");
    private static final Pattern END = Pattern.compile("SecEnd Alert Camera:: Limit Speed\\[(\\d+) km/h\\]");
    private static final Pattern CAM = Pattern.compile(
            "updateAlertMainCameraInfo : type\\[0\\] cameraType\\[\\d+\\] speedLimit\\[(\\d+)\\] remainDist\\[(\\d+)\\]");
    /** 구간 계산이 이만큼 오지 않으면 구간을 벗어난 것으로 본다. 평소에는 약 1초마다 온다. */
    static final long QUIET_MS = 10 * 1000;
    /** 남은 거리가 이만큼 새로 오지 않으면 모르는 것으로 본다. 평소에는 약 0.7초마다 온다. */
    private static final long DIST_MS = 10 * 1000;
    /** 들어선 직후의 계산 횟수. 이보다 작을 때 본 남은 거리를 구간 전체 길이로 쓴다. */
    private static final int START_COUNT = 5;

    boolean in;
    /** 순정 내비가 잰 지금 속도, 구간 평균속도, 제한속도(km/h), 끝 카메라까지 남은 거리(m). 모르면 -1. */
    int cur = -1, avg = -1, limit = -1, dist = -1;
    /** 구간 전체 길이(m). 들어서는 것을 못 봤으면 -1. */
    int total = -1;
    long lastAt;
    private long distAt;
    private int count = -1;
    /** 구간 카메라가 멈춘 때의 계산 횟수. 이보다 큰 횟수로 이어지는 계산 줄은 빠져나간 구간의 것이다. 멈추지 않았으면 -1. */
    private int paused = -1;
    private long pausedAt;

    /** 기록 한 줄을 넣는다. 화면을 바꿔야 하면 true. at: 그 줄의 시각(ms). */
    boolean feed(String line, long at) {
        if (line.contains(PAUSE)) {   // 구간 도중 빠졌다: 바로 끝낸다
            if (!in && paused < 0) return false;
            if (in) paused = count;
            pausedAt = at;
            clear();
            return true;
        }
        Matcher m = CALC.matcher(line);
        if (m.find()) {
            int n = Integer.parseInt(m.group(3));
            if (paused >= 0) {
                if (n > paused && at - pausedAt < 2 * 60 * 1000) { paused = n; pausedAt = at; return false; }   // 빠져나간 구간의 계산이 이어지는 중
                paused = -1;   // 횟수가 다시 세어졌다: 새 구간
            }
            if (in && (at - lastAt > QUIET_MS || n < count)) clear();   // 오래 끊겼거나 횟수가 처음부터 다시 셌으면 새 구간
            if (!in) { in = true; total = -1; }
            lastAt = at;
            count = n;
            cur = Integer.parseInt(m.group(1));
            avg = Integer.parseInt(m.group(2));
            if (total < 0 && n <= START_COUNT && dist > 0 && at - distAt < DIST_MS) total = dist;
            return true;
        }
        m = END.matcher(line);
        if (m.find()) {
            int v = Integer.parseInt(m.group(1));
            if (in && v > 0 && v < 200) { limit = v; return true; }
            return false;
        }
        m = CAM.matcher(line);
        if (m.find()) {
            int v = Integer.parseInt(m.group(1)), d = Integer.parseInt(m.group(2));
            if (d <= 0 || d >= 65535) return false;
            dist = d;
            distAt = at;
            if (in && limit < 0 && v > 0 && v < 200) limit = v;
            if (in && total < 0 && count >= 0 && count <= START_COUNT) total = d;
            return in;
        }
        return false;
    }

    /**
     * 기록(CoNA)에서 가장 최근의 구간 상태 줄. 구간 안이면 마지막 계산 줄, 구간 도중 빠졌으면 멈춤 줄(그 뒤 이어지는 계산 줄은 건너뜀).
     * 없으면 null. 자동감속을 다시 켤 때(Section) 쓴다.
     */
    static String latest(BufferedReader r) throws IOException {
        String last = null;
        int n = -1, paused = -1;
        for (String l; (l = r.readLine()) != null; ) {
            if (l.contains(PAUSE)) { if (paused < 0 && n >= 0) { paused = n; last = l; } continue; }
            if (!l.contains("current calc sec")) continue;
            Matcher m = CALC.matcher(l);
            n = m.find() ? Integer.parseInt(m.group(3)) : -1;
            if (paused >= 0 && n > paused) { paused = n; continue; }   // 빠져나간 구간의 계산이 이어지는 중
            paused = -1;
            last = l;
        }
        return last;
    }

    /** 남은 거리. 오래된 값이면 -1. */
    int dist(long now) { return in && dist > 0 && now - distAt < DIST_MS ? dist : -1; }

    void clear() { in = false; cur = avg = limit = dist = -1; total = -1; count = -1; }

    /**
     * 평균을 제한속도 안으로 맞추려면 남은 거리를 몇 km/h 이하로 달려야 하는지. 모르면 -1, 이미 못 맞추면 0.
     * 순정 평균속도로 지금까지 걸린 시간을 거꾸로 구한다(구간 전체 길이를 알 때만).
     */
    int needed(long now) {
        int left = dist(now);
        if (limit <= 0 || avg <= 0 || total <= 0 || left <= 0 || left > total) return -1;
        double done = total - left;                        // 지금까지 달린 거리(m)
        double allowed = total / (limit / 3.6);            // 전체를 제한속도로 달릴 때 걸리는 시간(초)
        double spent = done / (avg / 3.6);                 // 지금까지 걸린 시간(초)
        double rest = allowed - spent;
        if (rest <= 0) return 0;
        return (int) Math.floor(left / rest * 3.6);
    }
}

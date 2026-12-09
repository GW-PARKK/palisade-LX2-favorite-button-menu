package com.ccnc.favmenu;

import android.app.Service;
import android.content.Intent;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.SystemClock;
import android.util.Log;

/**
 * 맵 버튼을 길게 누르면 고속도로 자동감속을 끄고, 구간단속이 끝나면 다시 켠다. 꺼져 있을 때 길게 누르면 바로 켠다.
 * 부팅할 때마다 켜짐으로 맞춘다(알림 없음). 시동이 걸려 차가 받을 때까지 기다린다.
 * 끄는 것은 버튼을 눌렀을 때만 하고, 저절로 하는 것은 다시 켜는 것뿐이다.
 * 끈 사실은 저장해 두어, 중간에 앱이 죽거나 시동을 꺼도 다시 켠다.
 */
public final class SlowdownService extends Service {
    static final String KEY = "key", BOOT = "boot";
    private static final long WATCH_MS = 2000, RETRY_MS = 5000, SLOW_MS = 60000, MESSAGE_MS = 4000;
    private static final String ON_TEXT = "고속도로 자동감속 켜짐";
    /** 알림 없이 켠다. */
    private static final String SILENT = "";
    private static final String WAIT = "wait", IN = "in";

    private final Handler ui = new Handler();
    private final Banner banner = new Banner(this);
    private final Runnable hide = new Runnable() { @Override public void run() { banner.remove(); } };
    private Handler work;
    private Slowdown car;
    private int started;

    // 아래는 작업 스레드에서만 쓴다.
    private Section section;
    private String restore;      // 다시 켜는 중이면 켜진 뒤 보여 줄 글
    private int tries;
    private boolean warned;
    private boolean pressed;     // 이번에 켜진 뒤 버튼으로 바꾼 적이 있다

    private final Runnable watch = new Runnable() { @Override public void run() { watch(); } };
    private final Runnable retry = new Runnable() { @Override public void run() { turnOn(); } };

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onCreate() {
        super.onCreate();
        car = new Slowdown(this);
        HandlerThread t = new HandlerThread("slowdown");
        t.start();
        work = new Handler(t.getLooper());
    }

    @Override public int onStartCommand(final Intent i, int flags, int id) {
        started = id;
        work.post(new Runnable() { @Override public void run() {
            try {
                String a = i == null ? null : i.getAction();
                if (KEY.equals(a)) key();
                else if (BOOT.equals(a)) boot();
                else resume();
            } catch (Throwable t) { Log.w(Launcher.TAG, "slowdown", t); }
            if (idle()) finishLater();
        } });
        return START_STICKY;
    }

    private boolean idle() { return section == null && restore == null; }

    /** 글이 사라진 뒤에도 할 일이 없으면 서비스를 끝낸다. 그 사이 버튼을 또 누르면 번호가 달라져 끝나지 않는다. */
    private void finishLater() {
        ui.postDelayed(new Runnable() { @Override public void run() {
            final int id = started;
            work.post(new Runnable() { @Override public void run() { if (idle()) stopSelf(id); } });
        } }, MESSAGE_MS + 500);
    }

    /** 이미 버튼으로 꺼 둔 뒤라면(부팅 방송이 늦게 온 경우) 그대로 둔다. */
    private void boot() {
        if (pressed) return;
        stopWatching();   // 지난 주행에서 꺼 둔 것을 이어서 보고 있었을 수 있다
        Store.setSlowdown(this, BOOT);
        turnOn(SILENT);
    }

    /** 맵 버튼을 길게 눌렀다. */
    private void key() {
        if (!car.ignition()) { say("고속도로 자동감속을 바꿀 수 없음\n시동을 켠 뒤 다시 눌러 주세요"); return; }
        int v = car.get();
        pressed = true;
        if (v == Slowdown.OFF) { stopWatching(); turnOn(ON_TEXT); }
        else if (v == Slowdown.ON) turnOff();
        else say("고속도로 자동감속을 바꿀 수 없음\n지금은 차에서 받지 않습니다");
    }

    private void turnOff() {
        stopWatching();
        work.removeCallbacks(retry);
        restore = null;
        Store.setSlowdown(this, WAIT);   // 끄기 전에 적어 둔다: 바로 뒤에 앱이 죽어도 다시 켜게
        if (!car.set(Slowdown.OFF)) {
            // 늦게 꺼질 수도 있으므로 적어 둔 것을 지우지 않고, 켜진 것을 확인할 때까지 켠다.
            turnOn("고속도로 자동감속을 끄지 못함\n켜진 상태 그대로입니다");
            return;
        }
        if (!Store.opt(this, Store.RESTORE)) {   // 구간 끝에서 다시 켜기를 껐다: 꺼 둔 채로 둔다
            Store.setSlowdown(this, null);
            say("고속도로 자동감속 꺼짐\n카메라·곡선·진출입로에서 직접 감속하세요\n다시 켜려면 맵 버튼을 길게 누르세요");
            return;
        }
        watchFrom(false);
        say("고속도로 자동감속 꺼짐\n카메라·곡선·진출입로에서 직접 감속하세요\n구간단속이 끝나면 다시 켜집니다");
    }

    private void resume() {
        String s = Store.slowdown(this);
        if (s == null || !idle()) return;
        if (BOOT.equals(s)) turnOn(SILENT);
        else if (Store.opt(this, Store.RESTORE)) watchFrom(IN.equals(s));
        else Store.setSlowdown(this, null);
    }

    private void watchFrom(boolean in) {
        section = new Section(in, CarLog.range(), SystemClock.elapsedRealtime());
        work.removeCallbacks(watch);
        work.postDelayed(watch, WATCH_MS);
    }

    private void stopWatching() { section = null; work.removeCallbacks(watch); }

    private void watch() {
        if (section == null) return;
        if (!Store.opt(this, Store.RESTORE)) {   // 기다리는 도중에 설정에서 껐다: 그만 본다(꺼 둔 채로)
            Log.i(Launcher.TAG, "slowdown restore turned off");
            stopWatching();
            Store.setSlowdown(this, null);
            finishLater();
            return;
        }
        boolean was = section.in();
        Section.Why why = section.step(CarLog.range(), SystemClock.elapsedRealtime());
        if (why == null) {
            if (section.in() && !was) Store.setSlowdown(this, IN);
            work.postDelayed(watch, WATCH_MS);
            return;
        }
        Log.i(Launcher.TAG, "slowdown on again: " + why);
        stopWatching();
        turnOn(ON_TEXT);
    }

    private void turnOn(String text) { restore = text; tries = 0; warned = false; turnOn(); }

    /** 시동이 켜져 있고 차에서 다시 읽은 값이 켜짐일 때까지 5초마다(5분 뒤부터는 1분마다) 해 본다. */
    private void turnOn() {
        work.removeCallbacks(retry);
        if (restore == null) return;
        boolean running = car.ignition();
        if (running && car.set(Slowdown.ON)) {
            Store.setSlowdown(this, null);
            if (!SILENT.equals(restore)) say(restore);
            restore = null;
            finishLater();
            return;
        }
        if (running) tries++;   // 시동을 기다리는 동안은 세지 않는다: 시동을 걸면 바로 켜지게
        if (!warned && !SILENT.equals(restore)) { warned = true; say("고속도로 자동감속이 아직 꺼져 있음\n켜질 때까지 다시 시도합니다"); }
        work.postDelayed(retry, tries > 60 ? SLOW_MS : RETRY_MS);
    }

    private void say(final String text) {
        ui.post(new Runnable() { @Override public void run() {
            ui.removeCallbacks(hide);
            try { banner.show(text); } catch (Throwable t) { Log.w(Launcher.TAG, "banner", t); }
            ui.postDelayed(hide, MESSAGE_MS);
        } });
    }

    @Override public void onDestroy() {
        ui.removeCallbacksAndMessages(null);
        banner.remove();
        work.removeCallbacksAndMessages(null);
        work.getLooper().quit();
        super.onDestroy();
    }
}

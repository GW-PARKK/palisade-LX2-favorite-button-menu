package com.ccnc.favmenu;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.util.List;

/**
 * 즐겨찾기 버튼을 길게 누르면 뜨는 창. 그 버튼을 짧게 눌렀을 때 오갈 메뉴를 켜고 끈다. 누르는 즉시 저장된다.
 * 핸들 ★와 내비 ☆는 목록이 따로이고 위쪽 탭으로 오간다. 타일의 번호가 바뀌는 순서다(켠 순서).
 * 같은 버튼을 다시 길게 누르거나 바깥을 누르면 닫히고, 다른 버튼을 길게 누르면 그 버튼의 탭으로 바뀐다.
 */
public final class SettingsActivity extends Activity {
    private static final int COLUMNS = 5;
    private static WeakReference<SettingsActivity> showing = new WeakReference<SettingsActivity>(null);

    private Skin s;
    private Star star;
    private LinearLayout grid;
    private TextView hint, notice;
    private final TextView[] tabs = new TextView[Star.values().length];

    /** 메뉴가 열렸다: 떠 있던 창을 닫는다. */
    static void close() {
        SettingsActivity a = showing.get();
        if (a != null) a.finish();
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        showing = new WeakReference<SettingsActivity>(this);
        overridePendingTransition(0, 0);
        star = Star.of(getIntent());
        build();
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        if (Star.of(i) == star) finish(); else pick(Star.of(i));
    }

    private void pick(Star x) { star = x; fill(); }

    /** 다른 화면으로 넘어갔는데 투명한 창이 뒤에 남지 않게 한다. */
    @Override protected void onStop() { super.onStop(); finish(); }

    @Override public void finish() { super.finish(); overridePendingTransition(0, 0); }

    private void build() {
        s = Skin.load(this);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(s.scrim);
        root.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { finish(); } });

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setClickable(true);
        box.setPadding(s.px(22), s.px(16), s.px(22), s.px(18));
        box.setBackgroundDrawable(s.box(s.panel, 26, s.border));

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setPadding(s.px(6), 0, 0, 0);
        words.addView(s.text(this, "즐겨찾기 버튼으로 오갈 메뉴", 22, s.text, true));
        words.addView(hint = s.text(this, "짧게 누를 때마다 켜 둔 메뉴가 번호 순서대로 바뀝니다.\n맵 버튼 길게: 고속도로 자동감속 끄기 · 켜기"
                + (CarLog.allowed(this) ? "" : " (NEMESIS에서 다시 설치 필요)"), 14, s.sub, false));
        head.addView(words, new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout bar = new LinearLayout(this);
        bar.setPadding(s.px(4), s.px(4), s.px(4), s.px(4));
        bar.setBackgroundDrawable(s.box(s.tile, 24, s.border));
        for (final Star b : Star.values()) {
            TextView t = tabs[b.ordinal()] = s.text(this, b.mark + "  " + b.label, 17, s.text, false);
            t.setGravity(Gravity.CENTER);
            t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { pick(b); } });
            bar.addView(t, new LinearLayout.LayoutParams(s.px(150), s.px(40)));
        }
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2);
        bp.setMargins(0, 0, s.px(16), 0);
        head.addView(bar, bp);
        View x = new Icon(this, Icon.CLOSE, s.text);
        x.setContentDescription("닫기");
        x.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { finish(); } });
        head.addView(x, new LinearLayout.LayoutParams(s.px(44), s.px(44)));
        box.addView(head);

        grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(0, s.px(10), 0, 0);
        box.addView(grid);

        notice = s.text(this, "", 15, s.accent, true);
        notice.setGravity(Gravity.CENTER);
        notice.setPadding(0, s.px(6), 0, s.px(6));
        notice.setBackgroundDrawable(s.box(Skin.alpha(s.accent, 0x2E), 18, s.accent));
        notice.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            if (Car.release(SettingsActivity.this, star)) notice.setVisibility(View.GONE);
            else notice.setText("바꾸지 못했습니다. 차의 설정 > 버튼에서 " + star.mark + " 버튼을 '없음'으로 바꿔 주세요.");
        } });
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, -2);
        np.setMargins(s.px(5), s.px(5), s.px(5), 0);
        box.addView(notice, np);
        fill();

        root.addView(box, new FrameLayout.LayoutParams(s.px(920), -2, Gravity.CENTER));
        setContentView(root);
    }

    private void fill() {
        for (Star b : Star.values()) {
            tabs[b.ordinal()].setTextColor(b == star ? ink() : s.sub);
            tabs[b.ordinal()].setBackgroundDrawable(b == star ? s.box(s.accent, 20, 0) : null);
        }
        notice.setText("지금 " + star.mark + "를 짧게 누르면 순정 버튼 설정에서 고른 기능이 열립니다.  여기를 눌러 이 목록으로 바꾸기");
        boolean taken = Car.taken(star);
        notice.setVisibility(taken ? View.VISIBLE : View.GONE);
        hint.setVisibility(taken ? View.GONE : View.VISIBLE);   // 세로로 720픽셀인 화면에 다 들어가게
        grid.removeAllViews();
        List<String> on = Store.on(this, star);
        LinearLayout row = null;
        for (int i = 0; i < Targets.LIST.length; i++) {
            if (i % COLUMNS == 0) grid.addView(row = new LinearLayout(this));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, s.px(106), 1f);
            p.setMargins(s.px(5), s.px(5), s.px(5), s.px(5));
            row.addView(tile(Targets.LIST[i], on), p);
        }
        for (int i = Targets.LIST.length; i % COLUMNS != 0; i++) row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
    }

    private View tile(final Targets.T t, List<String> list) {
        final int at = list.indexOf(t.key);
        final boolean on = at >= 0, have = Launcher.installed(this, t);
        FrameLayout f = new FrameLayout(this);
        f.setPadding(s.px(14), s.px(12), s.px(14), s.px(10));
        f.setBackgroundDrawable(on ? s.box(Skin.alpha(s.accent, 0x2E), 18, s.accent) : s.box(s.tile, 18, s.border));
        f.setContentDescription(t.label + (on ? ", 켜짐" : ", 꺼짐"));

        f.addView(new Icon(this, t.icon, on ? s.accent : s.sub), new FrameLayout.LayoutParams(s.px(36), s.px(36), Gravity.LEFT | Gravity.TOP));
        f.addView(new Pill(this, on, s), new FrameLayout.LayoutParams(s.px(46), s.px(26), Gravity.RIGHT | Gravity.TOP));

        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        TextView name = s.text(this, t.label, 17, on ? s.text : s.sub, on);
        name.setSingleLine(true);
        words.addView(name);
        String note = !have ? "설치되지 않음" : !Launcher.connected(this, t) ? "휴대폰 연결 시 사용" : null;
        if (note != null) words.addView(s.text(this, note, 12, s.sub, false));
        f.addView(words, new FrameLayout.LayoutParams(-2, -2, Gravity.LEFT | Gravity.BOTTOM));

        if (on) {
            TextView n = s.text(this, String.valueOf(at + 1), 14, ink(), true);
            n.setGravity(Gravity.CENTER);
            n.setBackgroundDrawable(s.box(s.accent, 12, 0));
            FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(s.px(24), s.px(24), Gravity.RIGHT | Gravity.TOP);
            p.setMargins(0, s.px(1), s.px(54), 0);
            f.addView(n, p);
        }
        // 없는 앱은 흐리게. 예전에 켜 둔 것을 끌 수는 있게 한다.
        if (!have) f.setAlpha(0.45f);
        if (have || on) f.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            Store.setOn(SettingsActivity.this, star, Cycle.flip(Store.on(SettingsActivity.this, star), t.key));
            fill();
        } });
        return f;
    }

    /** 강조색 위에 쓰는 글자색. */
    private int ink() {
        int c = s.accent;
        float lum = (0.299f * ((c >> 16) & 255) + 0.587f * ((c >> 8) & 255) + 0.114f * (c & 255)) / 255f;
        return lum < 0.55f ? 0xFFFFFFFF : 0xFF10181F;
    }

    /** 켜짐·꺼짐 스위치 그림. 누르는 것은 타일 전체가 받는다. */
    private static final class Pill extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final boolean on;
        private final Skin s;

        Pill(Context c, boolean on, Skin s) { super(c); this.on = on; this.s = s; }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), pad = s.px(3);
            p.setColor(on ? s.accent : s.light ? 0xFFB4BEC6 : 0xFF45525E);
            c.drawRoundRect(new RectF(0, 0, w, h), h / 2, h / 2, p);
            p.setColor(0xFFFFFFFF);
            c.drawCircle(on ? w - h / 2 : h / 2, h / 2, h / 2 - pad, p);
        }
    }
}

package com.ccnc.favmenu;

import android.app.Activity;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.Handler;
import android.view.DragEvent;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/**
 * 즐겨찾기 버튼을 길게 누르면 뜨는 전체화면 설정 창. 왼쪽에 항목 목록, 오른쪽에 고른 항목의 내용이 나온다.
 * 항목: 핸들 ★ · 내비 ☆ (짧게 눌렀을 때 오갈 메뉴와 순서, 끌어서 등록·순서 바꾸기, 바로 저장) · 자동감속·구간단속 · 정보.
 * 보고 있는 버튼을 다시 길게 누르면 닫히고, 다른 버튼을 길게 누르면 그 버튼 항목으로 바뀐다.
 */
public final class SettingsActivity extends Activity {
    private static WeakReference<SettingsActivity> showing = new WeakReference<SettingsActivity>(null);

    /** 왼쪽 목록의 항목. 앞의 두 개는 Star 순서와 같다. */
    private enum Page { WHEEL, HEAD, SLOWDOWN, INFO }

    private final Handler ui = new Handler();
    private Skin s;
    private Page page;
    private final LinearLayout[] items = new LinearLayout[Page.values().length];
    private final TextView[] itemSubs = new TextView[Page.values().length];
    private TextView title, subtitle;
    private LinearLayout body;
    private ScrollView scroll;

    /** 메뉴가 열렸다: 떠 있던 창을 닫는다. */
    static void close() {
        SettingsActivity a = showing.get();
        if (a != null) a.finish();
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        showing = new WeakReference<SettingsActivity>(this);
        overridePendingTransition(0, 0);
        build();
        show(of(Star.of(getIntent())));
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        Page p = of(Star.of(i));
        if (p == page) finish(); else show(p);
    }

    /** 다른 화면으로 넘어갔는데 창이 뒤에 남지 않게 한다. */
    @Override protected void onStop() { super.onStop(); finish(); }

    @Override public void finish() { super.finish(); overridePendingTransition(0, 0); }

    private static Page of(Star x) { return x == Star.HEAD ? Page.HEAD : Page.WHEEL; }

    private static Star star(Page p) { return p == Page.HEAD ? Star.HEAD : p == Page.WHEEL ? Star.WHEEL : null; }

    // ── 틀 ──────────────────────────────────────────────

    private void build() {
        s = Skin.load(this);
        LinearLayout root = new LinearLayout(this);
        root.setBackgroundColor(s.bg);
        root.addView(side(), new LinearLayout.LayoutParams(s.px(300), -1));

        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setPadding(s.px(28), s.px(18), s.px(22), s.px(12));

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.addView(title = s.text(this, "", 24, s.text, true));
        words.addView(subtitle = s.text(this, "", 14, s.sub, false));
        head.addView(words, new LinearLayout.LayoutParams(0, -2, 1f));
        View x = new Icon(this, Icon.CLOSE, s.text);
        x.setContentDescription("닫기");
        x.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { finish(); } });
        head.addView(x, new LinearLayout.LayoutParams(s.px(48), s.px(48)));
        right.addView(head);

        scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(0, s.px(10), 0, 0);
        scroll.addView(body);
        right.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        root.addView(right, new LinearLayout.LayoutParams(0, -1, 1f));
        setContentView(root);
    }

    /** 왼쪽 목록. */
    private View side() {
        LinearLayout side = new LinearLayout(this);
        side.setOrientation(LinearLayout.VERTICAL);
        side.setPadding(s.px(14), s.px(20), s.px(14), s.px(14));
        side.setBackgroundColor(s.tile);

        TextView name = s.text(this, "즐겨찾기 메뉴", 22, s.text, true);
        name.setPadding(s.px(12), 0, 0, 0);
        side.addView(name);
        TextView by = s.text(this, "설정", 14, s.sub, false);
        by.setPadding(s.px(12), 0, 0, s.px(14));
        side.addView(by);

        item(side, Page.WHEEL, null, Star.WHEEL.mark, Star.WHEEL.label);
        item(side, Page.HEAD, null, Star.HEAD.mark, Star.HEAD.label);
        item(side, Page.SLOWDOWN, Icon.GAUGE, null, "자동감속 · 구간단속");
        item(side, Page.INFO, Icon.INFO, null, "정보");
        return side;
    }

    private void item(LinearLayout side, final Page p, String icon, String mark, String label) {
        LinearLayout row = items[p.ordinal()] = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(s.px(12), 0, s.px(10), 0);
        row.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { show(p); } });
        View sign;
        if (icon != null) sign = new Icon(this, icon, s.text);
        else { TextView t = s.text(this, mark, 24, s.text, false); t.setGravity(Gravity.CENTER); sign = t; }
        row.addView(sign, new LinearLayout.LayoutParams(s.px(30), s.px(30)));
        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setPadding(s.px(14), 0, 0, 0);
        TextView t = s.text(this, label, 18, s.text, true);
        t.setSingleLine(true);
        words.addView(t);
        words.addView(itemSubs[p.ordinal()] = s.text(this, "", 13, s.sub, false));
        row.addView(words, new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, s.px(70));
        lp.setMargins(0, s.px(3), 0, s.px(3));
        side.addView(row, lp);
    }

    /** 항목을 고르고 오른쪽을 다시 채운다. */
    private void show(Page p) {
        page = p;
        for (Page q : Page.values()) {
            boolean on = q == p;
            LinearLayout row = items[q.ordinal()];
            row.setBackgroundDrawable(on ? s.box(s.accent, 18, 0) : null);
            int c = on ? ink() : s.text;
            View sign = row.getChildAt(0);
            if (sign instanceof TextView) ((TextView) sign).setTextColor(c);
            else if (sign instanceof Icon) { row.removeViewAt(0); row.addView(new Icon(this, q == Page.SLOWDOWN ? Icon.GAUGE : Icon.INFO, c), 0, new LinearLayout.LayoutParams(s.px(30), s.px(30))); }
            LinearLayout words = (LinearLayout) row.getChildAt(1);
            ((TextView) words.getChildAt(0)).setTextColor(c);
            itemSubs[q.ordinal()].setTextColor(on ? Skin.alpha(ink(), 0xB0) : s.sub);
        }
        sideNotes();
        body.removeAllViews();
        scroll.scrollTo(0, 0);
        switch (p) {
            case WHEEL: case HEAD: buttons(star(p)); break;
            case SLOWDOWN: slowdown(); break;
            default: info();
        }
    }

    /** 왼쪽 목록의 작은 글: 버튼마다 켜 둔 메뉴 수. */
    private void sideNotes() {
        for (Star b : Star.values()) {
            Page q = of(b);
            int n = Store.on(this, b).size();
            itemSubs[q.ordinal()].setText(Car.taken(b) ? "순정 기능이 지정됨" : "등록된 메뉴 " + n + "개");
        }
        int n = 0; for (String o : new String[] {Store.MAP, Store.RESTORE, Store.ZONE}) if (Store.opt(this, o)) n++;
        itemSubs[Page.SLOWDOWN.ordinal()].setText("기능 3개 중 " + n + "개 켜짐");
        itemSubs[Page.INFO.ordinal()].setText("버전 " + version());
    }

    // ── 버튼 항목: 위는 등록된 메뉴(순서대로), 아래는 등록할 수 있는 기능 ──────────
    // 아래 기능을 위로 끌어 놓으면 그 자리에 등록, 위에서 끌어 옮기면 순서 바꾸기, 아래로 끌어 놓으면 빼기.
    // 끌지 않고 눌러도 된다: 아래 기능을 누르면 맨 뒤에 등록, 위 메뉴의 ×를 누르면 빼기.

    private static final int GRID = 7;
    private static final int TILE_DP = 86, GAP_DP = 8;

    private Star editing;
    private List<String> order;          // 지금 등록된 메뉴(저장된 순서)
    private FrameLayout regBox, availBox;
    private LinearLayout regGrid;
    private String dragKey;              // 끌고 있는 기능
    private boolean dragFromReg;
    private int gapAt = -1;              // 등록 칸에 끼워 넣을 자리 미리 보기

    private void buttons(final Star star) {
        editing = star;
        order = new ArrayList<String>(Store.on(this, star));
        title.setText(star.mark + " " + star.label + "으로 오갈 메뉴");
        subtitle.setText("짧게 누를 때마다 위 순서대로 바뀝니다. 아래 기능을 끌어 올려 등록하고, 끌어서 순서를 바꿉니다.");

        if (Car.taken(star)) {
            final TextView notice = s.text(this, "지금 " + star.mark + "를 짧게 누르면 순정 버튼 설정에서 고른 기능이 열립니다.  여기를 눌러 이 목록으로 바꾸기", 15, s.accent, true);
            notice.setGravity(Gravity.CENTER);
            notice.setPadding(s.px(10), s.px(8), s.px(10), s.px(8));
            notice.setBackgroundDrawable(s.box(Skin.alpha(s.accent, 0x2E), 16, s.accent));
            notice.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                if (Car.release(SettingsActivity.this, star)) show(page);
                else notice.setText("바꾸지 못했습니다. 차의 설정 > 버튼에서 " + star.mark + " 버튼을 '없음'으로 바꿔 주세요.");
            } });
            LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, -2);
            np.setMargins(0, 0, 0, s.px(6));
            body.addView(notice, np);
        }

        body.addView(label("등록된 메뉴  ·  " + order.size() + "개"));
        regBox = new FrameLayout(this);
        regBox.setPadding(s.px(8), s.px(8), s.px(8), s.px(8));
        regGrid = new LinearLayout(this);
        regGrid.setOrientation(LinearLayout.VERTICAL);
        regBox.addView(regGrid, new FrameLayout.LayoutParams(-1, -2));
        regBox.setOnDragListener(regDrop);
        body.addView(regBox, new LinearLayout.LayoutParams(-1, -2));
        fillReg();

        body.addView(label("등록할 수 있는 기능  ·  눌러서 맨 뒤에 등록하거나 위로 끌어 놓으세요"));
        availBox = new FrameLayout(this);
        availBox.setPadding(s.px(8), s.px(8), s.px(8), s.px(8));
        availBox.setOnDragListener(availDrop);
        LinearLayout ag = new LinearLayout(this);
        ag.setOrientation(LinearLayout.VERTICAL);
        List<Targets.T> rest = new ArrayList<Targets.T>();
        for (Targets.T t : Targets.LIST) if (!order.contains(t.key)) rest.add(t);
        if (rest.isEmpty()) ag.addView(empty("모든 기능이 등록되어 있습니다. 위에서 끌어 내리면 뺍니다."), new LinearLayout.LayoutParams(-1, s.px(TILE_DP)));
        LinearLayout row = null;
        for (int i = 0; i < rest.size(); i++) {
            if (i % GRID == 0) ag.addView(row = new LinearLayout(this));
            row.addView(availTile(rest.get(i)), cell());
        }
        pad(row, rest.size());
        availBox.addView(ag, new FrameLayout.LayoutParams(-1, -2));
        availBox.setBackgroundDrawable(s.box(0, 18, 0));
        body.addView(availBox, new LinearLayout.LayoutParams(-1, -2));
    }

    /** 등록 칸을 다시 그린다. 끄는 중이면 끌고 있는 것은 빼고 gapAt 자리에 빈칸을 보여 준다. */
    private void fillReg() {
        regGrid.removeAllViews();
        List<String> show = new ArrayList<String>(order);
        if (dragKey != null && dragFromReg) show.remove(dragKey);
        int n = show.size() + (gapAt >= 0 ? 1 : 0);
        regBox.setBackgroundDrawable(s.box(Skin.alpha(s.accent, dragKey != null ? 0x22 : 0x10), 18, dragKey != null ? s.accent : s.border));
        if (n == 0) {
            regGrid.addView(empty("아래 기능을 여기로 끌어 놓거나 눌러서 등록하세요"), new LinearLayout.LayoutParams(-1, s.px(TILE_DP)));
            return;
        }
        LinearLayout row = null;
        int k = 0;
        for (int i = 0; i < n; i++) {
            if (i % GRID == 0) regGrid.addView(row = new LinearLayout(this));
            if (i == gapAt) { row.addView(gap(), cell()); continue; }
            String key = show.get(k++);
            Targets.T t = Targets.find(key);
            row.addView(regTile(t, i + 1), cell());   // 끄는 중에는 놓았을 때의 번호
        }
        pad(row, n);
    }

    private LinearLayout.LayoutParams cell() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, s.px(TILE_DP), 1f);
        p.setMargins(s.px(GAP_DP / 2), s.px(GAP_DP / 2), s.px(GAP_DP / 2), s.px(GAP_DP / 2));
        return p;
    }

    private void pad(LinearLayout row, int n) {
        if (row == null) return;
        for (int i = n; i % GRID != 0; i++) row.addView(new View(this), cell());
    }

    private TextView label(String text) {
        TextView t = s.text(this, text, 15, s.sub, true);
        t.setPadding(s.px(4), s.px(4), 0, s.px(2));
        return t;
    }

    private TextView empty(String text) {
        TextView t = s.text(this, text, 15, s.sub, false);
        t.setGravity(Gravity.CENTER);
        t.setBackgroundDrawable(s.box(0, 16, s.border));
        return t;
    }

    private View gap() {
        View v = new View(this);
        v.setBackgroundDrawable(s.box(Skin.alpha(s.accent, 0x40), 16, s.accent));
        return v;
    }

    /** 등록된 메뉴 타일: 번호, 아이콘, 이름, 빼기(×). */
    private View regTile(final Targets.T t, int number) {
        FrameLayout f = new FrameLayout(this);
        f.setBackgroundDrawable(s.box(Skin.alpha(s.accent, 0x2E), 16, s.accent));
        f.setContentDescription(number + "번 " + t.label);
        TextView n = s.text(this, String.valueOf(number), 13, ink(), true);
        n.setGravity(Gravity.CENTER);
        n.setBackgroundDrawable(s.box(s.accent, 11, 0));
        FrameLayout.LayoutParams np = new FrameLayout.LayoutParams(s.px(22), s.px(22), Gravity.LEFT | Gravity.TOP);
        np.setMargins(s.px(8), s.px(8), 0, 0);
        f.addView(n, np);
        face(f, t, s.accent, s.text, true);

        View x = new Icon(this, Icon.CLOSE, s.sub);
        x.setContentDescription(t.label + " 빼기");
        x.setPadding(s.px(6), s.px(6), s.px(6), s.px(6));
        x.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            order.remove(t.key); save();
        } });
        f.addView(x, new FrameLayout.LayoutParams(s.px(38), s.px(38), Gravity.RIGHT | Gravity.TOP));
        if (!Launcher.installed(this, t)) f.setAlpha(0.6f);
        draggable(f, t.key, true, null);
        return f;
    }

    /** 등록할 수 있는 기능 타일. 누르면 맨 뒤에 등록. 설치되지 않은 앱은 흐리게, 등록할 수 없게. */
    private View availTile(final Targets.T t) {
        boolean have = Launcher.installed(this, t);
        FrameLayout f = new FrameLayout(this);
        f.setBackgroundDrawable(s.box(s.tile, 16, s.border));
        f.setContentDescription(t.label + " 등록");
        face(f, t, s.sub, s.text, false);
        if (!have) { f.setAlpha(0.4f); return f; }
        TextView plus = s.text(this, "+", 20, s.sub, false);
        plus.setGravity(Gravity.CENTER);
        f.addView(plus, new FrameLayout.LayoutParams(s.px(30), s.px(30), Gravity.RIGHT | Gravity.TOP));
        draggable(f, t.key, false, new Runnable() { @Override public void run() { order.add(t.key); save(); } });
        return f;
    }

    /** 타일 가운데 아이콘과 아래 이름(설치 안 됨 · 휴대폰 연결 시 사용 안내 포함). */
    private void face(FrameLayout f, Targets.T t, int iconColor, int textColor, boolean bold) {
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(s.px(32), s.px(32), Gravity.CENTER_HORIZONTAL | Gravity.TOP);
        ip.setMargins(0, s.px(9), 0, 0);
        f.addView(new Icon(this, t.icon, iconColor), ip);
        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView name = s.text(this, t.label, 15, textColor, bold);
        name.setSingleLine(true);
        name.setGravity(Gravity.CENTER);
        words.addView(name);
        String note = !Launcher.installed(this, t) ? "설치되지 않음" : !Launcher.connected(this, t) ? "휴대폰 연결 시" : null;
        if (note != null) { TextView nt = s.text(this, note, 11, s.sub, false); nt.setGravity(Gravity.CENTER); words.addView(nt); }
        FrameLayout.LayoutParams wp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        wp.setMargins(s.px(4), 0, s.px(4), s.px(note != null ? 4 : 9));
        f.addView(words, wp);
    }

    /** 손가락을 조금 움직이면 끌기 시작, 움직이지 않고 떼면 tap. */
    private void draggable(final View v, final String key, final boolean fromReg, final Runnable tap) {
        final int slop = ViewConfiguration.get(this).getScaledTouchSlop();
        v.setOnTouchListener(new View.OnTouchListener() {
            float x0, y0; boolean dragging;
            @Override public boolean onTouch(View view, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        x0 = e.getRawX(); y0 = e.getRawY(); dragging = false;
                        view.getParent().requestDisallowInterceptTouchEvent(true);
                        view.setPressed(true);
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        if (!dragging && (Math.abs(e.getRawX() - x0) > slop || Math.abs(e.getRawY() - y0) > slop)) {
                            dragging = true;
                            view.setPressed(false);
                            dragKey = key; dragFromReg = fromReg; gapAt = -1;
                            view.startDrag(ClipData.newPlainText("favmenu", key), new View.DragShadowBuilder(view), key, 0);
                            view.setAlpha(0.3f);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        view.setPressed(false);
                        if (!dragging && tap != null) tap.run();
                        return true;
                    case MotionEvent.ACTION_CANCEL:
                        view.setPressed(false);
                        return true;
                }
                return false;
            }
        });
    }

    /** 등록 칸 위에서: 끼워 넣을 자리를 보여 주고, 놓으면 그 자리에 넣는다. */
    private final View.OnDragListener regDrop = new View.OnDragListener() {
        @Override public boolean onDrag(View v, DragEvent e) {
            switch (e.getAction()) {
                case DragEvent.ACTION_DRAG_STARTED: return true;
                case DragEvent.ACTION_DRAG_ENTERED: case DragEvent.ACTION_DRAG_LOCATION: {
                    int at = slotAt(e.getX(), e.getY());
                    if (at != gapAt) { gapAt = at; fillReg(); }
                    return true;
                }
                case DragEvent.ACTION_DRAG_EXITED:
                    gapAt = -1; fillReg();
                    return true;
                case DragEvent.ACTION_DROP: {
                    if (dragKey == null) return false;
                    int at = slotAt(e.getX(), e.getY());
                    order.remove(dragKey);
                    order.add(Math.min(at, order.size()), dragKey);
                    endDrag(true);
                    return true;
                }
                case DragEvent.ACTION_DRAG_ENDED:
                    endDrag(false);
                    return true;
            }
            return false;
        }
    };

    /** 아래 칸에 놓으면 등록에서 뺀다. */
    private final View.OnDragListener availDrop = new View.OnDragListener() {
        @Override public boolean onDrag(View v, DragEvent e) {
            switch (e.getAction()) {
                case DragEvent.ACTION_DRAG_STARTED: return dragFromReg;
                case DragEvent.ACTION_DRAG_ENTERED:
                    v.setBackgroundDrawable(s.box(Skin.alpha(0xFFE05050, 0x22), 18, 0xFFE05050));
                    return true;
                case DragEvent.ACTION_DRAG_EXITED:
                    v.setBackgroundDrawable(s.box(0, 18, 0));
                    return true;
                case DragEvent.ACTION_DROP:
                    if (dragKey == null) return false;
                    order.remove(dragKey);
                    endDrag(true);
                    return true;
                case DragEvent.ACTION_DRAG_ENDED:
                    v.setBackgroundDrawable(s.box(0, 18, 0));
                    return true;
            }
            return false;
        }
    };

    /** 등록 칸 안의 좌표 → 끼워 넣을 순서(0부터). 끌고 있는 것은 뺀 목록 기준. */
    private int slotAt(float x, float y) {
        int count = order.size() - (dragKey != null && dragFromReg && order.contains(dragKey) ? 1 : 0);
        float w = regBox.getWidth() - regBox.getPaddingLeft() - regBox.getPaddingRight();
        float cw = w / GRID, ch = s.px(TILE_DP + GAP_DP);
        int col = (int) Math.floor((x - regBox.getPaddingLeft()) / cw + 0.5f);
        int row = (int) Math.max(0, Math.floor((y - regBox.getPaddingTop()) / ch));
        col = Math.max(0, Math.min(GRID, col));
        int at = row * GRID + col;
        return Math.max(0, Math.min(count, at));
    }

    private void endDrag(boolean changed) {
        if (dragKey == null) return;
        dragKey = null; gapAt = -1;
        if (changed) { save(); return; }
        // 아무 데도 놓지 않음: 원래대로 다시 그린다(이벤트 처리 중에 화면을 바꾸지 않게 다음 차례에).
        ui.post(new Runnable() { @Override public void run() { if (dragKey == null) show(page); } });
    }

    /** 저장하고 다시 그린다. 차는 시동을 끄면 곧 전원이 끊기므로 바로 쓴다. */
    private void save() {
        Store.setOn(this, editing, new ArrayList<String>(order));
        ui.post(new Runnable() { @Override public void run() { show(page); } });
    }

    // ── 자동감속 · 구간단속 ─────────────────────────────

    private void slowdown() {
        title.setText("자동감속 · 구간단속");
        subtitle.setText("차에 아무것도 보내지 않고, 순정 설정의 켜기·끄기만 바꿉니다.");

        boolean map = Store.opt(this, Store.MAP);
        toggle(Store.MAP, "맵 버튼 길게 누르기", map
                ? "고속도로 자동감속을 끄고 켭니다. 화면 위에 바뀐 상태가 잠깐 뜹니다."
                : "꺼짐: 맵 버튼은 길게 눌러도 순정대로 동작하고, 이 앱은 자동감속을 바꾸지 않습니다.", true);
        toggle(Store.RESTORE, "구간단속이 끝나면 다시 켜기", Store.opt(this, Store.RESTORE)
                ? "맵 버튼으로 꺼 둔 채 구간단속에 들어서면, 구간이 끝나고 2초 뒤 자동감속을 다시 켭니다. "
                    + "구간 도중 다른 길로 빠져도 순정 내비가 구간 안내를 멈추는 즉시(약 2초 뒤) 다시 켭니다. "
                    + "10분 안에 구간단속에 들어서지 않으면 그냥 다시 켭니다."
                : "꺼짐: 맵 버튼으로 끄면 다시 길게 누를 때까지 꺼진 채로 둡니다. 다음 시동 때는 다시 켭니다.", map);
        toggle(Store.ZONE, "구간단속 안내창", "구간 안에서 지금 속도, 구간 평균, 끝까지 남은 거리, 남은 구간 권장 속도를 보여 줍니다. "
                + "권장 속도는 제한속도보다 높게 나오지 않습니다.", true);
    }

    // ── 정보 ────────────────────────────────────────────

    private void info() {
        title.setText("정보");
        subtitle.setText("즐겨찾기 메뉴 By PKW");
        card("버전", version());
        card("업데이트", "NEMESIS USB로 설치합니다. 다시 설치해도 버튼마다 켜 둔 메뉴와 순서는 그대로 남습니다.");
        card("버튼 사용법", "★ 핸들 버튼 · ☆ 내비 버튼: 짧게 누르면 켜 둔 메뉴로 차례로 바뀌고, 길게 누르면 이 창이 열립니다. "
                + "같은 버튼을 다시 길게 누르면 닫힙니다.");
        card("후진 중", "후진 카메라가 떠 있을 때는 순정 동작에 맡깁니다.");
    }

    // ── 도움 ────────────────────────────────────────────

    /** 제목과 내용이 있는 카드. 내용 글을 돌려준다. */
    private TextView card(String head, String text) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(s.px(20), s.px(14), s.px(20), s.px(14));
        c.setBackgroundDrawable(s.box(s.tile, 18, s.border));
        c.addView(s.text(this, head, 17, s.text, true));
        TextView t = s.text(this, text, 15, s.sub, false);
        t.setPadding(0, s.px(4), 0, 0);
        c.addView(t);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(s.px(5), s.px(5), s.px(5), s.px(5));
        body.addView(c, p);
        return t;
    }

    /** 켜기·끄기 스위치가 있는 카드. 카드 어디를 눌러도 바뀌고 바로 저장·적용된다. usable이 false면 흐리게(앞 기능이 꺼져 쓸 일이 없음). */
    private void toggle(final String name, String head, String text, boolean usable) {
        final boolean on = Store.opt(this, name);
        LinearLayout c = new LinearLayout(this);
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setPadding(s.px(20), s.px(14), s.px(20), s.px(14));
        c.setBackgroundDrawable(on ? s.box(Skin.alpha(s.accent, 0x1E), 18, s.accent) : s.box(s.tile, 18, s.border));
        c.setContentDescription(head + (on ? ", 켜짐" : ", 꺼짐"));
        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.addView(s.text(this, head, 17, s.text, true));
        TextView t = s.text(this, text, 15, s.sub, false);
        t.setPadding(0, s.px(4), 0, 0);
        words.addView(t);
        c.addView(words, new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(s.px(64), s.px(36));
        sp.setMargins(s.px(20), 0, 0, 0);
        c.addView(new Pill(this, on, s), sp);
        if (!usable) c.setAlpha(0.5f);
        c.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            Store.setOpt(SettingsActivity.this, name, !on);
            if (Store.ZONE.equals(name)) { if (on) ZoneService.stop(SettingsActivity.this); else ZoneService.start(SettingsActivity.this); }
            show(page);
        } });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(s.px(5), s.px(5), s.px(5), s.px(5));
        body.addView(c, p);
    }

    private String version() {
        try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; }
        catch (Throwable t) { return "?"; }
    }

    /** 강조색 위에 쓰는 글자색. */
    private int ink() {
        int c = s.accent;
        float lum = (0.299f * ((c >> 16) & 255) + 0.587f * ((c >> 8) & 255) + 0.114f * (c & 255)) / 255f;
        return lum < 0.55f ? 0xFFFFFFFF : 0xFF10181F;
    }

    /** 켜짐·꺼짐 스위치 그림. 누르는 것은 카드 전체가 받는다. */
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

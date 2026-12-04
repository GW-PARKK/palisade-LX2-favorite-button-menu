package com.ccnc.favmenu;

import java.util.ArrayList;
import java.util.List;

/** 어느 메뉴로 넘어갈지 정하는 규칙. 안드로이드 기능을 쓰지 않아 PC에서 시험할 수 있다. */
final class Cycle {
    private Cycle() {}

    /**
     * 켜 둔 메뉴 on(순서대로) 가운데 current 다음에 쓸 수 있는 메뉴. 지금 화면이 켜 둔 메뉴가 아니면 첫 메뉴.
     * 쓸 수 있는 메뉴가 하나뿐이고 이미 그 화면이면 그 메뉴를 그대로 돌려준다. 쓸 수 있는 메뉴가 없으면 null.
     */
    static String next(List<String> on, List<String> usable, String current) {
        int at = on.indexOf(current);
        for (int i = 1; i <= on.size(); i++) {
            String k = on.get((at + i) % on.size());
            if (usable.contains(k)) return k;
        }
        return null;
    }

    /**
     * 화면에 떠 있는 패키지가 켜 둔 메뉴 중 무엇인지. 한 앱을 같이 쓰는 메뉴(환경설정과 차량 설정)는
     * 마지막으로 연 것으로 본다. 켜 둔 메뉴가 아니면 null.
     */
    static String current(List<String> on, List<String> pkgs, String top, String last) {
        if (top == null) return null;
        String first = null;
        for (int i = 0; i < on.size(); i++) {
            if (!top.equals(pkgs.get(i))) continue;
            if (on.get(i).equals(last)) return last;
            if (first == null) first = on.get(i);
        }
        return first;
    }

    /** 켜면 맨 뒤에 붙고, 끄면 빠진다. 그래서 켠 순서가 곧 바뀌는 순서다. */
    static List<String> flip(List<String> on, String key) {
        List<String> out = new ArrayList<String>(on);
        if (!out.remove(key)) out.add(key);
        return out;
    }
}

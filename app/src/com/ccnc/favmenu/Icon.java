package com.ccnc.favmenu;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/**
 * 선으로 그린 아이콘(직접 그림). 24x24 칸에 그리는 짧은 명령:
 * M x y 이동, L x y 선, C x1 y1 x2 y2 x y 곡선, Z 닫기, O cx cy r 원, R l t r b 모서리 둥근 네모.
 */
final class Icon extends View {
    static final String
        ANDROID_AUTO = "M 12 3.5 L 20 19.5 L 18.5 20.5 L 12 16.5 L 5.5 20.5 L 4 19.5 Z M 12 10 L 12 13",
        CARPLAY = "R 3 5 21 19 M 10 9 L 15 12 L 10 15 Z",
        MAP = "M 3.5 6 L 9 4 L 15 6 L 20.5 4 L 20.5 18 L 15 20 L 9 18 L 3.5 20 Z M 9 4 L 9 18 M 15 6 L 15 20",
        NAVI = "M 12 21 C 8 16 5.5 13 5.5 9.5 C 5.5 5.8 8.4 3 12 3 C 15.6 3 18.5 5.8 18.5 9.5 C 18.5 13 16 16 12 21 Z O 12 9.5 2.5",
        MEDIA = "M 9 17.5 L 9 5.5 L 19 3.5 L 19 15.5 O 6.5 17.5 2.5 O 16.5 15.5 2.5",
        RADIO = "R 3 8.5 21 20 M 6 8.5 L 17 3.5 O 8.5 14.2 2.6 M 14 12.5 L 18 12.5 M 14 16 L 18 16",
        PHONE = "M 6 3.5 L 9 3.5 L 10.5 8 L 8.3 9.6 C 9.5 12.2 11.8 14.5 14.4 15.7 L 16 13.5 L 20.5 15 L 20.5 18 C 20.5 19.4 19.4 20.5 18 20.5 C 10 20.5 3.5 14 3.5 6 C 3.5 4.6 4.6 3.5 6 3.5 Z",
        MIC = "R 9 3 15 14 M 5.5 11.5 C 5.5 15.2 8.4 17.8 12 17.8 C 15.6 17.8 18.5 15.2 18.5 11.5 M 12 17.8 L 12 21 M 8.5 21 L 15.5 21",
        CLIMATE = "M 12 3 L 12 21 M 4.2 7.5 L 19.8 16.5 M 4.2 16.5 L 19.8 7.5 M 9.5 4.5 L 12 7 L 14.5 4.5 M 9.5 19.5 L 12 17 L 14.5 19.5",
        WEATHER = "M 7.5 19.5 C 4.9 19.5 3 17.7 3 15.4 C 3 13.2 4.7 11.5 6.9 11.3 C 7.6 8.8 9.7 7.2 12.2 7.2 C 15.2 7.2 17.5 9.3 17.8 12.1 C 19.7 12.4 21 13.9 21 15.8 C 21 17.9 19.4 19.5 17.2 19.5 Z M 8 4 L 8 2.5 M 4.6 5.6 L 3.5 4.5 M 3.4 9 L 2 9",
        CAR = "M 3.5 17 L 3.5 12.5 L 5.8 11 L 7.6 6.5 L 16.4 6.5 L 18.2 11 L 20.5 12.5 L 20.5 17 Z M 5.8 11 L 18.2 11 O 7.2 17 2 O 16.8 17 2",
        SETTINGS = "O 12 12 3.2 O 12 12 7 M 12 2.5 L 12 5 M 12 19 L 12 21.5 M 2.5 12 L 5 12 M 19 12 L 21.5 12 M 5.3 5.3 L 7 7 M 17 17 L 18.7 18.7 M 5.3 18.7 L 7 17 M 17 7 L 18.7 5.3",
        BLUELINK = "O 8.5 12 5 O 15.5 12 5",
        PROFILE = "O 12 8 4 M 4 20.5 C 4 16.6 7.5 14.5 12 14.5 C 16.5 14.5 20 16.6 20 20.5",
        GAUGE = "M 3.5 17 C 3.5 12.3 7.3 8.5 12 8.5 C 16.7 8.5 20.5 12.3 20.5 17 M 12 17 L 16 12 M 6 12.5 L 7.2 13.3 M 18 12.5 L 16.8 13.3 M 12 8.5 L 12 10",
        INFO = "O 12 12 8.5 M 12 11 L 12 16.5 M 12 7.6 L 12 8.2",
        HOME = "M 3.5 11.5 L 12 4 L 20.5 11.5 M 6 9.5 L 6 20 L 18 20 L 18 9.5 M 10 20 L 10 14 L 14 14 L 14 20",
        CLOSE = "M 7.5 7.5 L 16.5 16.5 M 16.5 7.5 L 7.5 16.5";

    private final Path path;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    Icon(Context c, String shape, int color) {
        super(c);
        path = parse(shape);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.6f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setColor(color);
    }

    private static Path parse(String s) {
        Path p = new Path();
        String[] w = s.split(" ");
        for (int i = 0; i < w.length; ) {
            char op = w[i++].charAt(0);
            int n = op == 'C' ? 6 : op == 'R' ? 4 : op == 'O' ? 3 : op == 'Z' ? 0 : 2;
            float[] a = new float[n];
            for (int j = 0; j < n; j++) a[j] = Float.parseFloat(w[i++]);
            switch (op) {
                case 'M': p.moveTo(a[0], a[1]); break;
                case 'L': p.lineTo(a[0], a[1]); break;
                case 'C': p.cubicTo(a[0], a[1], a[2], a[3], a[4], a[5]); break;
                case 'O': p.addCircle(a[0], a[1], a[2], Path.Direction.CW); break;
                case 'R': p.addRoundRect(new RectF(a[0], a[1], a[2], a[3]), 2.6f, 2.6f, Path.Direction.CW); break;
                default: p.close();
            }
        }
        return p;
    }

    @Override protected void onDraw(Canvas c) {
        float k = Math.min(getWidth(), getHeight()) / 24f;
        c.translate((getWidth() - 24 * k) / 2, (getHeight() - 24 * k) / 2);
        c.scale(k, k);
        c.drawPath(path, paint);
    }
}

package com.fiscaloracle.app;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/** One static string of lights shared by the printer and both export formats. */
final class NewYearLights {
    static final int BACKDROP = 0xff09271f;
    static final int GOLD = 0xffffd37a;
    private static final int[] BULBS = {GOLD, 0xffff6c65, 0xff7ee2a3};

    private NewYearLights() {}

    static void draw(Canvas canvas, float width, float height) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        float span = width / 3f;
        float top = height * .12f;
        float sag = height * .36f;
        float radius = Math.min(span / 18, height * .17f);
        Path wire = new Path();
        wire.moveTo(0, top);
        for (int i = 0; i < 3; i++) {
            wire.quadTo((i + .5f) * span, top + 2 * sag, (i + 1) * span, top);
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(0xffba9958);
        paint.setStrokeWidth(Math.max(1, height * .06f));
        canvas.drawPath(wire, paint);
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 15; i++) {
            float t = (i % 5 + .5f) / 5;
            float x = (i + .5f) * width / 15;
            float y = top + 4 * sag * t * (1 - t) + radius;
            paint.setColor(BULBS[i % BULBS.length]);
            paint.setAlpha(42);
            canvas.drawCircle(x, y, radius * 1.8f, paint);
            paint.setAlpha(255);
            canvas.drawCircle(x, y, radius, paint);
            paint.setColor(0xfffff7e4);
            canvas.drawCircle(x - radius * .25f, y - radius * .22f, radius * .35f, paint);
        }
    }
}

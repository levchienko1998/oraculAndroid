package com.fiscaloracle.app;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

/** The same monochrome silhouettes on the terminal, in the archive and on every exported card. */
@SuppressLint("ViewConstructor") // Archive rows are built in code and require a saved label, never XML.
final class FateStamp extends View {
    private final String label;

    FateStamp(Context context, String label) {
        super(context);
        this.label = label;
        setContentDescription(label);
    }

    @Override protected void onDraw(Canvas canvas) {
        draw(canvas, label, getWidth() / 2f, getHeight() / 2f, getWidth(), getHeight());
    }

    static void draw(Canvas canvas, String label, float cx, float cy, float maxWidth, float height) {
        FateStore store = FateStore.stampStyle(label);
        if (store == FateStore.CLASSIC || maxWidth <= 0) return;
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        paint.setColor(store.accent);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(height * .39f);
        float width = Math.min(maxWidth - 2, paint.measureText(label) + height * .9f);
        float textLimit = Math.max(1, width - height * .9f);
        if (paint.measureText(label) > textLimit) {
            paint.setTextSize(paint.getTextSize() * textLimit / paint.measureText(label));
        }
        canvas.drawText(label, cx, cy - (paint.ascent() + paint.descent()) / 2f, paint);

        RectF frame = new RectF(cx - width / 2, cy - height * .37f, cx + width / 2, cy + height * .37f);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1, height * .035f));
        if (store == FateStore.HOPE) {
            canvas.drawRoundRect(frame, height, height, paint);
        } else if (store == FateStore.BUREAU) {
            canvas.drawRect(frame, paint);
            frame.inset(height * .075f, height * .075f);
            canvas.drawRect(frame, paint);
        } else if (store == FateStore.NEW_YEAR) {
            canvas.drawRoundRect(frame, height * .15f, height * .15f, paint);
            paint.setStyle(Paint.Style.FILL);
            float r = height * .075f;
            for (float y : new float[]{frame.top, frame.bottom}) {
                canvas.save();
                canvas.rotate(45, cx, y);
                canvas.drawRect(cx - r, y - r, cx + r, y + r, paint);
                canvas.restore();
            }
        } else {
            paint.setPathEffect(new DashPathEffect(new float[]{height * .18f, height * .10f}, 0));
            canvas.drawRect(frame, paint);
        }
    }
}

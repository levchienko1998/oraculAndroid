package com.fiscaloracle.app;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.text.LineBreaker;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;

import java.util.Random;

/** Draws the actual export in pixels, independent of screen density and UI language. */
final class ShareCardRenderer {
    private static final int WIDTH = 1080;
    private static final int CENTER = WIDTH / 2;
    private static final int PAPER_LEFT = 64;
    private static final int PAPER_WIDTH = WIDTH - 2 * PAPER_LEFT;
    private static final int TEXT_WIDTH = PAPER_WIDTH - 120;
    private static final int RED = 0xffc53a2b;
    private static final int REPORT_INK = 0xff1c1a16;
    private static final int REPORT_TEAL = 0xff146353;
    private static final Typeface MONO = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD);

    private ShareCardRenderer() {}

    static Bitmap render(ShareCard card, ShareCard.Line line, boolean story) {
        Bitmap image = Bitmap.createBitmap(WIDTH, story ? 1920 : WIDTH, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(image);
        boolean festive = FateStore.stampStyle(card.storeStamp) == FateStore.NEW_YEAR;
        canvas.drawColor(festive ? NewYearLights.BACKDROP : 0xff161615);
        if (festive) NewYearLights.draw(canvas, WIDTH, story ? 100 : 54);
        canvas.translate(0, story ? 220 : 64);
        int height = story ? 1480 : PAPER_WIDTH;
        drawPaper(canvas, height, card.paperColor);
        if (card.storeStamp.isEmpty()) {
            drawSpark(canvas, height * .085f, story ? 50 : 36, card.accentColor);
        } else {
            FateStamp.draw(canvas, card.storeStamp, CENTER, height * .085f, TEXT_WIDTH, story ? 100 : 82);
        }
        drawLabel(canvas, card.brand, height * .16f, story ? 40 : 36, card.inkColor);

        Paint rule = new Paint(Paint.ANTI_ALIAS_FLAG);
        rule.setColor(card.inkColor);
        rule.setAlpha(135);
        rule.setStrokeWidth(3);
        rule.setPathEffect(new DashPathEffect(new float[]{15, 11}, 0));
        for (float fraction : new float[]{.22f, .73f}) {
            canvas.drawLine(CENTER - TEXT_WIDTH / 2f, height * fraction,
                    CENTER + TEXT_WIDTH / 2f, height * fraction, rule);
        }
        String title = line.canceled ? line.canceledLabel : line.label;
        drawLabel(canvas, title, height * .29f, story ? 38 : 32, line.canceled ? RED : card.accentColor);
        drawQuote(canvas, line, height, story ? 86 : 72, card.inkColor);
        if (!line.disclaimer.isEmpty()) {
            drawLabel(canvas, line.disclaimer, height * .66f, story ? 32 : 27, card.inkColor);
        }
        drawBarcode(canvas, height * .81f, story ? 102 : 68, card.number, card.inkColor);
        drawLabel(canvas, card.number, height * .91f, story ? 34 : 30, card.inkColor);
        return image;
    }

    static Bitmap renderReport(ShiftReport report, AppLanguage ui) {
        Bitmap image = Bitmap.createBitmap(WIDTH, 1350, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(image);
        canvas.drawColor(0xff161615);
        canvas.translate(0, 64);
        drawPaper(canvas, image.getHeight() - 128, 0xfffff8e8);

        Paint stamp = new Paint(Paint.ANTI_ALIAS_FLAG);
        stamp.setStyle(Paint.Style.STROKE);
        stamp.setStrokeWidth(5);
        stamp.setColor(REPORT_TEAL);
        canvas.drawRoundRect(CENTER - 80, 48, CENTER + 80, 126, 10, 10, stamp);
        drawLabel(canvas, "Z-01", 87, 44, REPORT_TEAL);
        drawLabel(canvas, ui.text("Недельный Z-отчёт"), 186, 53, REPORT_INK);
        drawLabel(canvas, report.range(ui), 252, 42, REPORT_INK);

        Paint rule = new Paint(Paint.ANTI_ALIAS_FLAG);
        rule.setColor(REPORT_INK);
        rule.setAlpha(150);
        rule.setStrokeWidth(3);
        rule.setPathEffect(new DashPathEffect(new float[]{15, 11}, 0));
        for (int y : new int[]{305, 652, 1032}) {
            canvas.drawLine(CENTER - TEXT_WIDTH / 2f, y, CENTER + TEXT_WIDTH / 2f, y, rule);
        }
        int base = report.isEmpty() ? 380 : 400;
        drawMetric(canvas, ui.text("Дней с чеком"), report.days, base);
        drawMetric(canvas, ui.text("Бонусные чеки"), report.bonuses, base + 86);
        drawMetric(canvas, ui.text("Аномалии"), report.anomalies, base + 172);
        if (report.isEmpty()) drawLabel(canvas, ui.text("На этой неделе чеков нет"), 605, 35, REPORT_TEAL);
        drawLabel(canvas, ui.text("Сбылось?"), 718, 48, REPORT_TEAL);
        if (report.hasMarks()) {
            drawMetric(canvas, ForecastOutcome.HIT.title(ui), report.hits, 815);
            drawMetric(canvas, ForecastOutcome.ALMOST.title(ui), report.almost, 895);
            drawMetric(canvas, ForecastOutcome.MISS.title(ui), report.misses, 975);
        } else {
            drawLabel(canvas, ui.text("Пока нет отметок"), 870, 41, REPORT_INK);
        }
        drawBarcode(canvas, 1112, 82, "Z", REPORT_INK);
        return image;
    }

    private static void drawMetric(Canvas canvas, String label, int value, float baseline) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTypeface(MONO);
        paint.setTextSize(41);
        paint.setColor(REPORT_INK);
        canvas.drawText(label, CENTER - TEXT_WIDTH / 2f, baseline, paint);
        paint.setTextSize(55);
        paint.setColor(REPORT_TEAL);
        paint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(Integer.toString(value), CENTER + TEXT_WIDTH / 2f, baseline, paint);
    }

    private static void drawPaper(Canvas canvas, int height, int color) {
        Path edge = new Path();
        edge.moveTo(PAPER_LEFT, 0);
        // 34 complete teeth, with the bottom edge mirrored about the paper's center.
        for (int x = PAPER_LEFT; x < PAPER_LEFT + PAPER_WIDTH; x += 28) {
            edge.lineTo(x + 14, 14);
            edge.lineTo(x + 28, 0);
        }
        edge.lineTo(PAPER_LEFT + PAPER_WIDTH, height);
        for (int x = PAPER_LEFT + PAPER_WIDTH; x > PAPER_LEFT; x -= 28) {
            edge.lineTo(x - 14, height - 14);
            edge.lineTo(x - 28, height);
        }
        edge.close();
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(0x60000000);
        canvas.save();
        canvas.translate(0, 12);
        canvas.drawPath(edge, paint);
        canvas.restore();
        paint.setColor(color);
        canvas.drawPath(edge, paint);

        Random speckles = new Random(19);
        float[] grain = new float[height * 12];
        for (int i = 0; i < grain.length; i += 2) {
            grain[i] = PAPER_LEFT + 1 + speckles.nextInt(PAPER_WIDTH - 2);
            grain[i + 1] = 15 + speckles.nextInt(height - 30);
        }
        paint.setColor(0x14000000);
        paint.setStrokeWidth(1.5f);
        canvas.drawPoints(grain, paint);
    }

    private static void drawSpark(Canvas canvas, float y, float radius, int color) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(color);
        Path spark = new Path();
        spark.moveTo(0, -radius);
        for (int i = 1; i < 16; i++) {
            double angle = i * Math.PI / 8;
            float distance = radius * (i % 2 != 0 ? .32f : i % 4 == 0 ? 1f : .7f);
            spark.lineTo((float) Math.sin(angle) * distance, (float) -Math.cos(angle) * distance);
        }
        spark.close();
        spark.offset(CENTER, y);
        canvas.drawPath(spark, paint);
    }

    private static void drawLabel(Canvas canvas, String label, float y, int size, int color) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTypeface(MONO);
        paint.setTextSize(size);
        paint.setColor(color);
        paint.setLetterSpacing(.06f);
        paint.setTextAlign(Paint.Align.CENTER);
        float width = paint.measureText(label);
        if (width > TEXT_WIDTH) paint.setTextSize(size * TEXT_WIDTH / width);
        canvas.drawText(label, CENTER, y - (paint.ascent() + paint.descent()) / 2, paint);
    }

    private static StaticLayout wrap(String text, int size, int color) {
        TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        paint.setTypeface(MONO);
        paint.setColor(color);
        paint.setTextSize(size);
        return StaticLayout.Builder.obtain(text, 0, text.length(), paint, TEXT_WIDTH)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setIncludePad(false)
                .setLineSpacing(0, 1.09f)
                // Inlined integer, identical to Layout.BREAK_STRATEGY_BALANCED on API 23+.
                .setBreakStrategy(LineBreaker.BREAK_STRATEGY_BALANCED)
                .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE)
                .build();
    }

    private static void drawQuote(Canvas canvas, ShareCard.Line line, int height, int maxSize, int ink) {
        boolean hasDisclaimer = !line.disclaimer.isEmpty();
        float available = height * (hasDisclaimer ? .26f : .32f);
        int low = 18;
        int high = maxSize;
        // Let Android break long words and respect grapheme boundaries. Never ellipsize a quote.
        while (low < high) {
            int mid = (low + high + 1) / 2;
            if (wrap(line.body, mid, ink).getHeight() <= available) low = mid;
            else high = mid - 1;
        }
        StaticLayout layout = wrap(line.body, low, ink);
        float scale = Math.min(1f, available / layout.getHeight());
        canvas.save();
        canvas.translate(CENTER, height * (hasDisclaimer ? .47f : .51f));
        canvas.scale(scale, scale);
        canvas.translate(-TEXT_WIDTH / 2f, -layout.getHeight() / 2f);
        layout.draw(canvas);
        if (line.canceled) {
            Paint strike = new Paint(Paint.ANTI_ALIAS_FLAG);
            strike.setStrokeWidth(Math.max(2f, low * .075f));
            strike.setColor(RED);
            for (int i = 0; i < layout.getLineCount(); i++) {
                float y = layout.getLineBaseline(i) - low * .30f;
                canvas.drawLine(layout.getLineLeft(i), y, layout.getLineRight(i), y, strike);
            }
        }
        canvas.restore();
    }

    private static void drawBarcode(Canvas canvas, float y, int height, String number, int ink) {
        // Decorative, not a machine-readable copy of the underlying receipt.
        Random widths = new Random(number.hashCode());
        Paint paint = new Paint();
        paint.setColor(ink);
        float x = CENTER - 288;
        while (x < CENTER + 288) {
            int width = 3 * (1 + widths.nextInt(4));
            canvas.drawRect(x, y - height / 2f, Math.min(x + width, CENTER + 288), y + height / 2f, paint);
            x += width + 3 * (1 + widths.nextInt(3));
        }
    }
}

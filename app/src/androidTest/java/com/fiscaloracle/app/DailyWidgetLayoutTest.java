package com.fiscaloracle.app;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.test.InstrumentationTestCase;
import android.test.UiThreadTest;
import android.util.DisplayMetrics;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

/** Render the actual RemoteViews at launcher sizes without placing a home-screen widget. */
@SuppressWarnings("deprecation")
public final class DailyWidgetLayoutTest extends InstrumentationTestCase {
    private static final String DAY = "2026-12-21";
    private static final String FORECAST = "Сьогодні маленька перемога прийде без фанфар, зате з цілком чинним чеком.";

    @UiThreadTest public void testResizeAndReusePrintedWidget() throws Exception {
        Context context = getInstrumentation().getTargetContext();
        SharedPreferences prefs = context.getSharedPreferences("daily-widget-layout-test", Context.MODE_PRIVATE);
        prefs.edit().clear().putString(AppLanguage.PREFERENCE, "uk").commit();
        try {
            new ReceiptArchiveStore(prefs).add("ЧЕК № 1234 / ДЕНЬ\nПЕРЕДБАЧЕННЯ:\n"
                    + FORECAST + "\n\nДякуємо.", DAY);
            View widget = DailyWidget.views(context, prefs, DAY).apply(context, new FrameLayout(context));
            TextView date = widget.findViewById(R.id.widget_date);
            TextView body = widget.findViewById(R.id.widget_prediction);
            assertEquals(View.VISIBLE, date.getVisibility());
            assertEquals("21.12", date.getText().toString());
            assertEquals(FORECAST, body.getText().toString());
            resize(widget, 220, 120);
            float small = body.getTextSize();
            resize(widget, 400, 120);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                assertTrue("Widening must enlarge the same forecast", body.getTextSize() > small);
                assertTrue(body.getLayout().getHeight() <= body.getHeight()
                        - body.getPaddingTop() - body.getPaddingBottom());
                for (int i = 0; i < body.getLineCount(); i++) assertEquals(0, body.getLayout().getEllipsisCount(i));
            }
            DailyWidget.views(context, prefs, "2026-12-22").reapply(context, widget);
            assertEquals(View.GONE, date.getVisibility());
            assertEquals("", date.getText().toString());
            assertFalse(body.getText().toString().contains(FORECAST));
        } finally {
            prefs.edit().clear().commit();
        }
    }

    public void testOlderLaunchersUseTheirOwnBounds() {
        DisplayMetrics metrics = new DisplayMetrics();
        metrics.setToDefaults();
        Bundle options = new Bundle();
        assertEquals(15, DailyWidget.legacySize(metrics, options, FORECAST));
        options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 120);
        options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 220);
        int small = DailyWidget.legacySize(metrics, options, FORECAST);
        options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 400);
        assertTrue(DailyWidget.legacySize(metrics, options, FORECAST) > small);
    }

    private static void resize(View widget, int widthDp, int heightDp) {
        float density = widget.getResources().getDisplayMetrics().density;
        int width = Math.round(widthDp * density);
        int height = Math.round(heightDp * density);
        widget.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        widget.layout(0, 0, width, height);
    }
}

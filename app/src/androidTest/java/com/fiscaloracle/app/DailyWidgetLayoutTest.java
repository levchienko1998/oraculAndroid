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
import android.widget.ImageView;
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

    @UiThreadTest public void testShortcutAndAppearanceSurviveRemoteViewReuse() throws Exception {
        Context context = getInstrumentation().getTargetContext();
        SharedPreferences prefs = context.getSharedPreferences("daily-widget-layout-test", Context.MODE_PRIVATE);
        prefs.edit().clear().putString(AppLanguage.PREFERENCE, "uk").commit();
        try {
            new ReceiptArchiveStore(prefs).add("ЧЕК № 1234 / ДЕНЬ\nПЕРЕДБАЧЕННЯ:\n"
                    + FORECAST + "\n\nДякуємо.", DAY);
            View widget = DailyWidget.views(context, prefs, DAY).apply(context, new FrameLayout(context));
            ImageView shell = widget.findViewById(R.id.widget_shell);
            ImageView shortcut = widget.findViewById(R.id.widget_shortcut);
            TextView body = widget.findViewById(R.id.widget_prediction);
            int classic = body.getCurrentTextColor();
            assertEquals(255, shell.getImageAlpha());
            assertNotNull(body.getBackground());

            Bundle bounds = new Bundle();
            bounds.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 40);
            bounds.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 40);
            prefs.edit().putString(WidgetAppearance.COLOR, "LAVENDER")
                    .putInt(WidgetAppearance.OPACITY, 0).apply();
            DailyWidget.views(context, prefs, DAY, bounds).reapply(context, widget);
            resize(widget, 40, 40);
            assertTrue(widget.hasOnClickListeners());
            assertEquals(View.VISIBLE, shortcut.getVisibility());
            assertEquals("Відкрити чек дня", shortcut.getContentDescription().toString());
            assertTrue(shortcut.getRight() <= widget.getWidth());
            assertEquals(View.GONE, widget.findViewById(R.id.widget_receipt).getVisibility());
            assertEquals("", body.getText().toString());
            assertEquals(0, shell.getImageAlpha());

            bounds.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 160);
            bounds.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 80);
            prefs.edit().putInt(WidgetAppearance.OPACITY, 50).apply();
            DailyWidget.views(context, prefs, DAY, bounds).reapply(context, widget);
            resize(widget, 160, 80);
            assertEquals(128, shell.getImageAlpha());
            assertEquals(View.GONE, shortcut.getVisibility());
            assertEquals(View.GONE, widget.findViewById(R.id.widget_header).getVisibility());
            assertEquals(View.VISIBLE, widget.findViewById(R.id.widget_receipt).getVisibility());
            assertEquals(FORECAST, body.getText().toString());
            assertNull(body.getBackground());
            assertTrue(classic != body.getCurrentTextColor());

            prefs.edit().remove(WidgetAppearance.COLOR).remove(WidgetAppearance.OPACITY).apply();
            DailyWidget.views(context, prefs, DAY).reapply(context, widget);
            assertEquals(255, shell.getImageAlpha());
            assertEquals(View.VISIBLE, widget.findViewById(R.id.widget_header).getVisibility());
            assertEquals(classic, body.getCurrentTextColor());
            assertNotNull(body.getBackground());
            assertEquals(FORECAST, body.getText().toString());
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

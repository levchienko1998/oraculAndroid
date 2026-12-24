package com.fiscaloracle.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

import java.util.Calendar;

/** Read-only projection of the daily receipt, independent of the latest archive entry. */
public final class DailyWidget extends AppWidgetProvider {
    private static final String MIDNIGHT = "com.fiscaloracle.app.WIDGET_MIDNIGHT";

    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        refresh(context);
    }

    @Override public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager,
                                                     int id, Bundle options) {
        manager.updateAppWidget(id, views(context, ReceiptArchiveStore.preferences(context),
                ReceiptArchiveStore.todayKey(), options));
    }

    @Override public void onReceive(Context context, Intent intent) {
        if (MIDNIGHT.equals(intent.getAction())) refresh(context);
        else super.onReceive(context, intent);
    }

    @Override public void onDisabled(Context context) {
        cancelMidnight(context);
    }

    static void refresh(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        if (manager == null) return; // Launchers without app widget support.
        ComponentName provider = new ComponentName(context, DailyWidget.class);
        int[] ids = manager.getAppWidgetIds(provider);
        if (ids.length == 0) return;
        SharedPreferences prefs = ReceiptArchiveStore.preferences(context);
        String today = ReceiptArchiveStore.todayKey();
        // A shortcut and a full receipt may be placed on the same home screen.
        for (int id : ids) {
            manager.updateAppWidget(id, views(context, prefs, today, manager.getAppWidgetOptions(id)));
        }

        // No polling: clear a printed forecast at the next local midnight without waking the phone.
        if (ReceiptArchiveStore.dailyReceipt(prefs, today).isEmpty()) {
            cancelMidnight(context);
        } else {
            context.getSystemService(AlarmManager.class).setAndAllowWhileIdle(AlarmManager.RTC,
                    DailyReminder.nextTime(Calendar.getInstance(), 0),
                    midnight(context, PendingIntent.FLAG_UPDATE_CURRENT));
        }
    }

    private static PendingIntent midnight(Context context, int flags) {
        return PendingIntent.getBroadcast(context, 0, new Intent(context, DailyWidget.class)
                .setAction(MIDNIGHT), PendingIntent.FLAG_IMMUTABLE | flags);
    }

    private static void cancelMidnight(Context context) {
        PendingIntent alarm = midnight(context, PendingIntent.FLAG_NO_CREATE);
        if (alarm != null) {
            context.getSystemService(AlarmManager.class).cancel(alarm);
            alarm.cancel();
        }
    }

    static RemoteViews views(Context context, SharedPreferences prefs, String today) {
        return views(context, prefs, today, null);
    }

    static RemoteViews views(Context context, SharedPreferences prefs, String today, Bundle options) {
        AppLanguage language = AppLanguage.selected(prefs);
        Context localized = WidgetAppearance.localized(context, language);
        int width = options == null ? 0 : options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH);
        int height = options == null ? 0 : options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT);
        boolean shortcut = (width > 0 && width < 110) || (height > 0 && height < 48);
        boolean header = fitsHeader(width, height);
        RemoteViews widget = new RemoteViews(context.getPackageName(), R.layout.daily_widget);
        widget.setOnClickPendingIntent(R.id.widget_root, DailyReminder.openDaily(context));
        widget.setViewVisibility(R.id.widget_receipt, shortcut ? View.GONE : View.VISIBLE);
        widget.setViewVisibility(R.id.widget_shortcut, shortcut ? View.VISIBLE : View.GONE);
        widget.setContentDescription(R.id.widget_shortcut, localized.getString(R.string.widget_open));
        widget.setViewVisibility(R.id.widget_header, header ? View.VISIBLE : View.GONE);
        WidgetAppearance.apply(widget, prefs, header);
        if (shortcut) {
            // Also clear old content if the launcher reuses a previously full-sized widget.
            widget.setTextViewText(R.id.widget_prediction, "");
            widget.setTextViewText(R.id.widget_date, "");
            return widget;
        }
        String prediction = ReceiptArchiveRecord.prediction(ReceiptArchiveStore.dailyReceipt(prefs, today));
        widget.setTextViewText(R.id.widget_title, localized.getString(R.string.widget_name));
        String message = prediction.isEmpty() ? localized.getString(R.string.widget_hint) : prediction;
        widget.setTextViewText(R.id.widget_prediction, message);
        if (options != null && Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            widget.setTextViewTextSize(R.id.widget_prediction, TypedValue.COMPLEX_UNIT_SP,
                    legacySize(context.getResources().getDisplayMetrics(), options, message));
        }
        widget.setViewVisibility(R.id.widget_date, prediction.isEmpty() ? View.GONE : View.VISIBLE);
        // Label a printed receipt with its date in case Android defers the midnight refresh.
        if (!prediction.isEmpty()) {
            String month = today.substring(5, 7), day = today.substring(8);
            widget.setTextViewText(R.id.widget_date, language == AppLanguage.ENGLISH
                    ? month + "/" + day : day + "." + month);
        } else widget.setTextViewText(R.id.widget_date, "");
        return widget;
    }

    private static boolean fitsHeader(int width, int height) {
        // Zero means the host hasn't supplied this dimension yet.
        return (width <= 0 || width >= 180) && (height <= 0 || height >= 100);
    }

    /** Android 6–7: fit the smaller launcher bounds, accounting for padding and the printer header. */
    static int legacySize(DisplayMetrics metrics, Bundle options, String message) {
        int widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH);
        int heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT);
        int width = Math.round((widthDp - 34) * metrics.density);
        int overhead = fitsHeader(widthDp, heightDp) ? 58 : 26;
        int height = Math.round((heightDp - overhead) * metrics.density);
        if (width <= 0 || height <= 0) return 15;
        TextPaint paint = new TextPaint();
        paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        for (int sp = 30; sp > 13; sp -= 2) {
            paint.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, metrics));
            StaticLayout layout = StaticLayout.Builder.obtain(message, 0, message.length(), paint, width)
                    .setIncludePad(false).build();
            if (layout.getLineCount() <= 10 && layout.getHeight() <= height) return sp;
        }
        return 13;
    }
}

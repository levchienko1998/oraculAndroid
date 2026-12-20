package com.fiscaloracle.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.widget.RemoteViews;

import java.util.Calendar;
import java.util.Locale;

/** Read-only projection of the daily receipt, independent of the latest archive entry. */
public final class DailyWidget extends AppWidgetProvider {
    private static final String MIDNIGHT = "com.fiscaloracle.app.WIDGET_MIDNIGHT";

    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        refresh(context);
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
        manager.updateAppWidget(ids, views(context, prefs, today));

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
        AppLanguage language = AppLanguage.selected(prefs);
        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.setLocale(new Locale(language.code));
        Context localized = context.createConfigurationContext(config);
        String prediction = ReceiptArchiveRecord.prediction(ReceiptArchiveStore.dailyReceipt(prefs, today));
        RemoteViews widget = new RemoteViews(context.getPackageName(), R.layout.daily_widget);
        widget.setTextViewText(R.id.widget_title, localized.getString(R.string.widget_name));
        widget.setTextViewText(R.id.widget_prediction, prediction.isEmpty()
                ? localized.getString(R.string.widget_hint) : prediction);
        // Label a printed receipt with its date in case Android defers the midnight refresh.
        if (!prediction.isEmpty()) {
            String month = today.substring(5, 7), day = today.substring(8);
            widget.setTextViewText(R.id.widget_date, language == AppLanguage.ENGLISH
                    ? month + "/" + day : day + "." + month);
        } else widget.setTextViewText(R.id.widget_date, "");
        widget.setOnClickPendingIntent(R.id.widget_root, DailyReminder.openDaily(context));
        return widget;
    }
}

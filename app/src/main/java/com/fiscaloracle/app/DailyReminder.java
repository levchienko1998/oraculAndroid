package com.fiscaloracle.app;

import android.Manifest;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import java.util.Calendar;

/** A single local, inexact alarm. Neither scheduling nor delivery generates a receipt. */
public final class DailyReminder extends BroadcastReceiver {
    static final String OPEN_DAILY = "com.fiscaloracle.app.OPEN_DAILY";
    private static final String REMIND = "com.fiscaloracle.app.REMIND";
    private static final String SCHEDULED_FOR = "scheduled_for";
    private static final String ENABLED = "reminder_enabled";
    private static final String MINUTE = "reminder_minute";
    private static final String LAST_SENT = "reminder_last_sent";
    private static final String CHANNEL = "daily_receipt";
    private static final int NOTIFICATION_ID = 701;
    private static final int DEFAULT_MINUTE = 9 * 60;

    static boolean enabled(SharedPreferences prefs) {
        return prefs.getBoolean(ENABLED, false);
    }

    static boolean blocked(Context context, SharedPreferences prefs) {
        return prefs.contains(ENABLED) && !allowed(context);
    }

    static int minute(SharedPreferences prefs) {
        int value = prefs.getInt(MINUTE, DEFAULT_MINUTE);
        return value >= 0 && value < 1440 ? value : DEFAULT_MINUTE;
    }

    static long nextTime(Calendar now, int minute) {
        // Use a calendar day, not 24 elapsed hours. A missing spring hour rolls forward.
        Calendar next = (Calendar) now.clone();
        if (now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE) >= minute) {
            next.add(Calendar.DATE, 1);
        }
        next.set(Calendar.HOUR_OF_DAY, minute / 60);
        next.set(Calendar.MINUTE, minute % 60);
        next.set(Calendar.SECOND, 0);
        next.set(Calendar.MILLISECOND, 0);
        return next.getTimeInMillis();
    }

    static boolean needsPermission(Context context) {
        return Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED;
    }

    private static boolean channelBlocked(NotificationManager manager) {
        if (Build.VERSION.SDK_INT < 26) return false;
        NotificationChannel channel = manager.getNotificationChannel(CHANNEL);
        return channel != null && channel.getImportance() == NotificationManager.IMPORTANCE_NONE;
    }

    static boolean allowed(Context context) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        return !needsPermission(context)
                && (Build.VERSION.SDK_INT < 24 || manager.areNotificationsEnabled())
                && !channelBlocked(manager);
    }

    static Intent notificationSettings(Context context) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            boolean channelOnly = manager.areNotificationsEnabled() && channelBlocked(manager);
            return new Intent(channelOnly ? Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS
                    : Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.getPackageName())
                    .putExtra(Settings.EXTRA_CHANNEL_ID, CHANNEL);
        }
        return new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.getPackageName(), null));
    }

    static void changeTime(Context context, SharedPreferences prefs, int minute) {
        prefs.edit().putInt(MINUTE, minute).apply();
        if (enabled(prefs)) setEnabled(context, prefs, true);
    }

    static void setEnabled(Context context, SharedPreferences prefs, boolean requested) {
        boolean active = requested && allowed(context);
        prefs.edit().putBoolean(ENABLED, active).apply();
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        NotificationManager notifications = context.getSystemService(NotificationManager.class);
        if (!active) {
            PendingIntent existing = alarm(context, 0);
            if (existing != null) {
                alarms.cancel(existing);
                existing.cancel();
            }
            notifications.cancel(NOTIFICATION_ID);
            return;
        }
        if (Build.VERSION.SDK_INT >= 26) {
            notifications.createNotificationChannel(new NotificationChannel(CHANNEL,
                    AppLanguage.selected(prefs).text("Ежедневное напоминание"),
                    NotificationManager.IMPORTANCE_DEFAULT));
        }
        long trigger = nextTime(Calendar.getInstance(), minute(prefs));
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, alarm(context, trigger));
    }

    static void reconcile(Context context, SharedPreferences prefs) {
        if (!enabled(prefs)) return;
        // Do not postpone a pending inexact alarm when returning to the app just after its time.
        if (!allowed(context) || alarm(context, 0) == null) {
            setEnabled(context, prefs, true);
        }
    }

    private static PendingIntent alarm(Context context, long trigger) {
        int flags = trigger == 0 ? PendingIntent.FLAG_NO_CREATE : PendingIntent.FLAG_UPDATE_CURRENT;
        return PendingIntent.getBroadcast(context, 0, new Intent(context, DailyReminder.class)
                .setAction(REMIND).putExtra(SCHEDULED_FOR, trigger), PendingIntent.FLAG_IMMUTABLE | flags);
    }

    static PendingIntent openDaily(Context context) {
        Intent intent = new Intent(context, MainActivity.class).setAction(OPEN_DAILY)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE);
    }

    @Override public void onReceive(Context context, Intent intent) {
        SharedPreferences prefs = ReceiptArchiveStore.preferences(context);
        String action = intent.getAction();
        if (REMIND.equals(action)) {
            if (!enabled(prefs)) return;
            setEnabled(context, prefs, true);
            long scheduledFor = intent.getLongExtra(SCHEDULED_FOR, 0);
            if (enabled(prefs) && scheduledFor > 0 && scheduledFor <= System.currentTimeMillis()) {
                deliver(context, prefs, ReceiptArchiveStore.dayKey(scheduledFor));
            }
            return;
        }
        // Boot, upgrade, clock or zone change: restore wall time. Do not replace a pending
        // 00:00 reminder when the system also broadcasts the change of date.
        if (enabled(prefs) && !Intent.ACTION_DATE_CHANGED.equals(action)) {
            setEnabled(context, prefs, true);
        }
        DailyWidget.refresh(context);
    }

    private static void deliver(Context context, SharedPreferences prefs, String scheduledDay) {
        // An inexact 23:59 alarm delivered after midnight still belongs to the previous date.
        if (scheduledDay.equals(prefs.getString(LAST_SENT, "")) || needsPermission(context)) return;
        AppLanguage language = AppLanguage.selected(prefs);
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(context, CHANNEL) : new Notification.Builder(context);
        Notification notification = builder.setSmallIcon(R.drawable.ic_daily_receipt)
                .setColor(0xff2ec4b6)
                .setContentTitle(language.text("Чек дня"))
                .setContentText(language.text("Касса открыта. Загляни за предсказанием дня."))
                .setContentIntent(openDaily(context))
                .setCategory(Notification.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .build();
        try {
            context.getSystemService(NotificationManager.class).notify(NOTIFICATION_ID, notification);
            prefs.edit().putString(LAST_SENT, scheduledDay).apply();
        } catch (SecurityException revoked) {
            setEnabled(context, prefs, false);
        }
    }
}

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
import android.text.format.DateUtils;

import java.util.Calendar;
import java.util.Locale;

/** A single local, inexact alarm. Neither scheduling nor delivery generates a receipt. */
public final class DailyReminder extends BroadcastReceiver {
    static final String OPEN_DAILY = "com.fiscaloracle.app.OPEN_DAILY";
    private static final String REMIND = "com.fiscaloracle.app.REMIND";
    private static final String SCHEDULED_FOR = "scheduled_for";
    private static final String ENABLED = "reminder_enabled";
    private static final String MINUTE = "reminder_minute";
    private static final String NEXT_TRIGGER = "reminder_next_trigger";
    private static final String LAST_SENT = "reminder_last_sent";
    private static final String CHANNEL = "daily_receipt";
    private static final int NOTIFICATION_ID = 701;
    private static final int TEST_ID = 702;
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

    static String status(SharedPreferences prefs) {
        long trigger = prefs.getLong(NEXT_TRIGGER, 0);
        if (!enabled(prefs) || trigger <= 0) return "";
        Calendar target = Calendar.getInstance();
        target.setTimeInMillis(trigger);
        String time = String.format(Locale.ROOT, "%1$td.%1$tm · %1$tH:%1$tM", target);
        switch (AppLanguage.selected(prefs)) {
            case UKRAINIAN: return "Наступне нагадування: " + time;
            case ENGLISH: return "Next reminder: " + time;
            default: return "Следующее напоминание: " + time;
        }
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
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        NotificationManager notifications = context.getSystemService(NotificationManager.class);
        if (!active) {
            prefs.edit().putBoolean(ENABLED, false).remove(NEXT_TRIGGER).apply();
            PendingIntent existing = alarm(context, 0);
            if (existing != null) {
                alarms.cancel(existing);
                existing.cancel();
            }
            notifications.cancel(NOTIFICATION_ID);
            notifications.cancel(TEST_ID);
            return;
        }
        ensureChannel(notifications, prefs);
        long trigger = nextTime(Calendar.getInstance(), minute(prefs));
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, alarm(context, trigger));
        prefs.edit().putBoolean(ENABLED, true).putLong(NEXT_TRIGGER, trigger).apply();
    }

    private static void ensureChannel(NotificationManager notifications, SharedPreferences prefs) {
        if (Build.VERSION.SDK_INT >= 26) {
            notifications.createNotificationChannel(new NotificationChannel(CHANNEL,
                    AppLanguage.selected(prefs).text("Ежедневное напоминание"),
                    NotificationManager.IMPORTANCE_DEFAULT));
        }
    }

    static void reconcile(Context context, SharedPreferences prefs) {
        if (!enabled(prefs)) return;
        long target = prefs.getLong(NEXT_TRIGGER, 0);
        if (!allowed(context)) {
            setEnabled(context, prefs, false);
        } else if (target > 0 && target <= System.currentTimeMillis()) {
            // A Doze-delayed or dropped alarm may still have a PendingIntent. Catch up once.
            dispatch(context, prefs, target);
        } else if (target == 0 || alarm(context, 0) == null) {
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
            dispatch(context, prefs, intent.getLongExtra(SCHEDULED_FOR, 0));
            return;
        }
        // Boot, upgrade, clock or zone change: restore wall time. Do not replace a pending
        // 00:00 reminder when the system also broadcasts the change of date.
        if (enabled(prefs) && !Intent.ACTION_DATE_CHANGED.equals(action)) {
            long target = prefs.getLong(NEXT_TRIGGER, 0);
            boolean clockChanged = Intent.ACTION_TIME_CHANGED.equals(action)
                    || Intent.ACTION_TIMEZONE_CHANGED.equals(action);
            if (!clockChanged && target > 0 && target <= System.currentTimeMillis()) {
                dispatch(context, prefs, target);
            } else {
                setEnabled(context, prefs, true);
            }
        }
        DailyWidget.refresh(context);
    }

    private static String slot(SharedPreferences prefs, long target) {
        // Use the planned local date even if Android delivered at 00:01 instead of 23:59.
        // Suppress duplicate broadcasts, not a second time explicitly chosen later that day.
        return ReceiptArchiveStore.dayKey(target) + ":" + minute(prefs);
    }

    enum Delivery { IGNORE, REARM, NOTIFY }

    static Delivery delivery(SharedPreferences prefs, long target, long now) {
        // Ignore broadcasts left in flight after disabling or changing the time. Older builds
        // stored the timestamp only in the alarm itself, not in preferences.
        if (!enabled(prefs) || target <= 0 || target > now
                || target != prefs.getLong(NEXT_TRIGGER, target)) return Delivery.IGNORE;
        // Rearm after a long shutdown, without posting an obsolete day's reminder.
        if (now - target >= DateUtils.DAY_IN_MILLIS
                || slot(prefs, target).equals(prefs.getString(LAST_SENT, ""))) return Delivery.REARM;
        return Delivery.NOTIFY;
    }

    private static void dispatch(Context context, SharedPreferences prefs, long target) {
        Delivery delivery = delivery(prefs, target, System.currentTimeMillis());
        if (delivery == Delivery.IGNORE) return;
        setEnabled(context, prefs, true);
        if (delivery == Delivery.NOTIFY && enabled(prefs) && post(context, prefs, NOTIFICATION_ID)) {
            prefs.edit().putString(LAST_SENT, slot(prefs, target)).apply();
        }
    }

    /** An explicit preview uses the same channel but neither replaces nor consumes a reminder. */
    static boolean sendTest(Context context, SharedPreferences prefs) {
        if (!enabled(prefs) || !allowed(context)) return false;
        ensureChannel(context.getSystemService(NotificationManager.class), prefs);
        return post(context, prefs, TEST_ID);
    }

    private static String testTitle(AppLanguage language) {
        switch (language) {
            case UKRAINIAN: return "Тестове сповіщення";
            case ENGLISH: return "Test notification";
            default: return "Проверочное уведомление";
        }
    }

    private static boolean post(Context context, SharedPreferences prefs, int id) {
        if (needsPermission(context)) return false;
        AppLanguage language = AppLanguage.selected(prefs);
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(context, CHANNEL) : new Notification.Builder(context);
        Notification notification = builder.setSmallIcon(R.drawable.ic_daily_receipt)
                .setColor(0xff2ec4b6)
                .setContentTitle(id == TEST_ID ? testTitle(language) : language.text("Чек дня"))
                .setContentText(language.text("Касса открыта. Загляни за предсказанием дня."))
                .setContentIntent(openDaily(context))
                .setCategory(Notification.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .build();
        try {
            context.getSystemService(NotificationManager.class).notify(id, notification);
            return true;
        } catch (SecurityException revoked) {
            setEnabled(context, prefs, false);
            return false;
        }
    }
}

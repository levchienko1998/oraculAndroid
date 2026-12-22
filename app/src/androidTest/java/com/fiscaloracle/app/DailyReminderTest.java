package com.fiscaloracle.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.test.AndroidTestCase;
import android.text.format.DateUtils;

import java.util.Calendar;

import static com.fiscaloracle.app.DailyReminder.Delivery.IGNORE;
import static com.fiscaloracle.app.DailyReminder.Delivery.NOTIFY;
import static com.fiscaloracle.app.DailyReminder.Delivery.REARM;

/** Exercise delivery decisions without changing the clock, scheduling alarms or asking for access. */
@SuppressWarnings("deprecation")
public final class DailyReminderTest extends AndroidTestCase {
    private SharedPreferences prefs;

    @Override protected void setUp() throws Exception {
        super.setUp();
        prefs = getContext().getSharedPreferences("daily-reminder-test", Context.MODE_PRIVATE);
        prefs.edit().clear().putBoolean("reminder_enabled", true).commit();
    }

    @Override protected void tearDown() throws Exception {
        try { prefs.edit().clear().commit(); } finally { super.tearDown(); }
    }

    private long at(int hour, int minute) {
        Calendar time = Calendar.getInstance();
        time.clear();
        time.set(2026, Calendar.DECEMBER, 22, hour, minute);
        return time.getTimeInMillis();
    }

    public void testChangingTimeAfterOneNotificationAllowsLaterReminderToday() {
        long first = at(9, 0);
        long second = at(9, 15);
        prefs.edit().putLong("reminder_next_trigger", first)
                .putString("reminder_last_sent", "2026-12-22:540").commit();
        assertEquals(REARM, DailyReminder.delivery(prefs, first, first));
        prefs.edit().putLong("reminder_next_trigger", second).putInt("reminder_minute", 555).commit();
        assertEquals(IGNORE, DailyReminder.delivery(prefs, first, second));
        assertEquals(IGNORE, DailyReminder.delivery(prefs, second, second - 1));
        assertEquals(NOTIFY, DailyReminder.delivery(prefs, second, second));
    }

    public void testDelayedAlarmAfterMidnightKeepsItsDateAndDoesNotNotifyTwice() {
        long planned = at(23, 59);
        long delayed = planned + 20 * DateUtils.MINUTE_IN_MILLIS;
        prefs.edit().putLong("reminder_next_trigger", planned).putInt("reminder_minute", 1439).commit();
        assertEquals(NOTIFY, DailyReminder.delivery(prefs, planned, delayed));
        assertEquals(REARM, DailyReminder.delivery(prefs, planned, planned + DateUtils.DAY_IN_MILLIS));
        prefs.edit().putString("reminder_last_sent", "2026-12-22:1439").commit();
        assertEquals(REARM, DailyReminder.delivery(prefs, planned, delayed));
    }

    public void testCancelledAndInvalidIntentsDoNotPostOrReschedule() {
        long target = at(9, 0);
        assertEquals(IGNORE, DailyReminder.delivery(prefs, 0, target));
        assertEquals(NOTIFY, DailyReminder.delivery(prefs, target, target)); // Pre-upgrade alarm.
        prefs.edit().putBoolean("reminder_enabled", false).putLong("reminder_next_trigger", target).commit();
        assertEquals(IGNORE, DailyReminder.delivery(prefs, target, target));
        assertFalse(DailyReminder.sendTest(getContext(), prefs));
        assertEquals("", DailyReminder.status(prefs));
    }

    public void testNextReminderShowsTheSavedTargetInTheSelectedLanguage() {
        assertEquals("", DailyReminder.status(prefs));
        prefs.edit().putLong("reminder_next_trigger", at(9, 5)).commit();
        String[][] labels = {{"uk", "Наступне нагадування"}, {"ru", "Следующее напоминание"},
                {"en", "Next reminder"}};
        for (String[] row : labels) {
            prefs.edit().putString(AppLanguage.PREFERENCE, row[0]).commit();
            assertEquals(row[1] + ": 22.12 · 09:05", DailyReminder.status(prefs));
        }
    }
}

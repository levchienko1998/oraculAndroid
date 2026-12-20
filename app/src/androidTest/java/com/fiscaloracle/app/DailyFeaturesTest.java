package com.fiscaloracle.app;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.test.ActivityInstrumentationTestCase2;
import android.test.UiThreadTest;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;

/** No permission requests, system clock changes, real alarms or launcher widgets. */
@SuppressWarnings("deprecation")
public class DailyFeaturesTest extends ActivityInstrumentationTestCase2<MainActivity> {
    private static final String DAILY = "ЧЕК № 1234 / ДЕНЬ\nПЕРЕДБАЧЕННЯ:\nМожна\nне поспішати.\n\nДякуємо.";
    private static final String BONUS = "RECEIPT No. 5678 / BONUS\nFORECAST:\nBonus only.\n";
    private MainActivity activity;
    private SharedPreferences prefs;
    private ReceiptArchiveStore store;

    public DailyFeaturesTest() { super(MainActivity.class); }

    @Override protected void setUp() throws Exception {
        super.setUp();
        activity = getActivity();
        prefs = activity.getSharedPreferences("daily-features-" + getName(), Context.MODE_PRIVATE);
        prefs.edit().clear().putString(AppLanguage.PREFERENCE, "en").commit();
        store = new ReceiptArchiveStore(prefs);
        Field preferences = field("prefs");
        Field archive = field("archiveStore");
        getInstrumentation().runOnMainSync(() -> {
            try {
                preferences.set(activity, prefs);
                archive.set(activity, store);
            } catch (IllegalAccessException error) { throw new AssertionError(error); }
        });
    }

    @Override protected void tearDown() throws Exception {
        SharedPreferences saved = prefs;
        try { super.tearDown(); }
        finally { if (saved != null) saved.edit().clear().commit(); }
    }

    @UiThreadTest public void testReminderIsOptInEvenWhenATimeIsSaved() throws Exception {
        assertFalse(DailyReminder.enabled(prefs));
        assertEquals(540, DailyReminder.minute(prefs));
        Set<String> labels = new HashSet<>();
        for (String code : new String[]{"uk", "ru", "en"}) {
            prefs.edit().putString(AppLanguage.PREFERENCE, code).commit();
            LinearLayout panel = settings();
            Switch toggle = find(panel, Switch.class);
            labels.add(toggle.getText().toString());
            assertFalse(toggle.isChecked());
            assertTrue(find(panel, Button.class).getText().toString().contains("09:00"));
        }
        assertEquals(3, labels.size());
        prefs.edit().putInt("reminder_minute", 22 * 60 + 5).commit();
        LinearLayout settings = settings();
        assertTrue(find(settings, Button.class).getText().toString().contains("22:05"));
        assertFalse(find(settings, Switch.class).isChecked());
        assertFalse(DailyReminder.enabled(prefs));
        for (int invalid : new int[]{-1, 1440}) {
            prefs.edit().putInt("reminder_minute", invalid).commit();
            assertEquals(540, DailyReminder.minute(prefs));
        }
    }

    public void testReminderUsesTheNextLocalTimeIncludingYearRollover() {
        Calendar before = local(2026, Calendar.DECEMBER, 31, 8, 59);
        Calendar atNine = local(2026, Calendar.DECEMBER, 31, 9, 0);
        assertEquals(atNine.getTimeInMillis(), DailyReminder.nextTime(before, 540));
        assertEquals(local(2027, Calendar.JANUARY, 1, 9, 0).getTimeInMillis(),
                DailyReminder.nextTime(atNine, 540));
        assertEquals(local(2027, Calendar.JANUARY, 1, 0, 0).getTimeInMillis(),
                DailyReminder.nextTime(local(2026, Calendar.DECEMBER, 31, 23, 59), 0));
    }

    public void testReminderUsesWallTimeAcrossShortAndLongDays() {
        // 09:00 on either side of the two New York clock changes is 23 or 25 hours apart.
        assertEquals(local(2026, Calendar.MARCH, 8, 9, 0).getTimeInMillis(),
                DailyReminder.nextTime(local(2026, Calendar.MARCH, 7, 9, 1), 540));
        assertEquals(local(2026, Calendar.NOVEMBER, 1, 9, 0).getTimeInMillis(),
                DailyReminder.nextTime(local(2026, Calendar.OCTOBER, 31, 9, 1), 540));
        Calendar gap = local(2026, Calendar.MARCH, 8, 1, 55);
        gap.setTimeInMillis(DailyReminder.nextTime(gap, 2 * 60 + 30));
        assertEquals(8, gap.get(Calendar.DATE));
        assertEquals(3, gap.get(Calendar.HOUR_OF_DAY));
        Calendar repeated = local(2026, Calendar.NOVEMBER, 1, 0, 30);
        repeated.setTimeInMillis(DailyReminder.nextTime(repeated, 90));
        assertEquals(1, repeated.get(Calendar.DATE));
        assertEquals(1, repeated.get(Calendar.HOUR_OF_DAY));
        assertEquals(30, repeated.get(Calendar.MINUTE));
        assertEquals(local(2026, Calendar.NOVEMBER, 2, 1, 30).getTimeInMillis(),
                DailyReminder.nextTime(repeated, 90));
    }

    @UiThreadTest public void testWidgetShowsOnlyTodaysForecastAndKeepsItsOriginalLanguage() throws Exception {
        String today = "2026-10-31";
        String prompt = text(widget(today), R.id.widget_prediction);
        assertFalse(prompt.isEmpty());
        store.add(DAILY, today);
        store.add(BONUS, null);
        Set<String> titles = new HashSet<>();
        for (String code : new String[]{"uk", "ru", "en"}) {
            prefs.edit().putString(AppLanguage.PREFERENCE, code).commit();
            View widget = widget(today);
            titles.add(text(widget, R.id.widget_title));
            assertEquals("Можна не поспішати.", text(widget, R.id.widget_prediction));
        }
        assertEquals(3, titles.size());
        assertEquals(prompt, text(widget("2026-11-01"), R.id.widget_prediction));
        assertEquals(2, store.read().size());
    }

    @UiThreadTest public void testOpenDailyRestoresSavedReceiptWithoutPrintingOrReusingYesterday() throws Exception {
        store.add(DAILY, (String) invoke("todayKey", new Class<?>[0]));
        store.add(BONUS, null);
        field("currentReceipt").set(activity, BONUS);
        openDaily();
        assertEquals(DAILY, field("currentReceipt").get(activity));
        prefs.edit().putString("last_day", "2000-01-01").commit();
        openDaily();
        assertEquals("", field("currentReceipt").get(activity));
        assertEquals(View.VISIBLE, ((Button) field("dailyButton").get(activity)).getVisibility());
    }

    private void openDaily() throws Exception {
        Map<String, ?> before = prefs.getAll();
        invoke("onNewIntent", new Class<?>[]{Intent.class},
                new Intent(activity, MainActivity.class).setAction(DailyReminder.OPEN_DAILY));
        assertEquals(before, prefs.getAll());
    }

    private Calendar local(int year, int month, int day, int hour, int minute) {
        Calendar date = new GregorianCalendar(TimeZone.getTimeZone("America/New_York"));
        date.clear();
        date.set(year, month, day, hour, minute);
        return date;
    }

    private View widget(String day) {
        return DailyWidget.views(activity, prefs, day).apply(activity, new FrameLayout(activity));
    }

    private String text(View root, int id) {
        return ((TextView) root.findViewById(id)).getText().toString();
    }

    private LinearLayout settings() throws Exception {
        LinearLayout panel = new LinearLayout(activity);
        invoke("addDailySettings", new Class<?>[]{LinearLayout.class}, panel);
        return panel;
    }

    private <T extends View> T find(View view, Class<T> type) {
        // Switch is also a Button; only match the requested control itself.
        if (type.equals(view.getClass())) return type.cast(view);
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                T result = find(group.getChildAt(i), type);
                if (result != null) return result;
            }
        }
        return null;
    }

    private Object invoke(String name, Class<?>[] types, Object... args) throws Exception {
        Method method = MainActivity.class.getDeclaredMethod(name, types);
        method.setAccessible(true);
        return method.invoke(activity, args);
    }

    private Field field(String name) throws Exception {
        Field field = MainActivity.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }
}

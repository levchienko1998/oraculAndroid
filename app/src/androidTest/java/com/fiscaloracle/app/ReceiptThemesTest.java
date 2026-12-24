package com.fiscaloracle.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.test.ActivityInstrumentationTestCase2;
import android.test.UiThreadTest;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Switch;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Calendar;
import java.util.Collections;
import java.util.GregorianCalendar;
import java.util.HashSet;
import java.util.Set;
import java.util.TimeZone;

/** Exercises real, localized content and an isolated archive, never the user's preferences. */
@SuppressWarnings("deprecation")
public class ReceiptThemesTest extends ActivityInstrumentationTestCase2<MainActivity> {
    private static final String[] THEMES = {"gaming", "office", "school", "student"};
    private MainActivity activity;
    private SharedPreferences prefs;
    private ReceiptArchiveStore store;

    public ReceiptThemesTest() { super(MainActivity.class); }

    @Override protected void setUp() throws Exception {
        super.setUp();
        activity = getActivity();
        prefs = activity.getSharedPreferences("receipt-themes-" + getName(), Context.MODE_PRIVATE);
        prefs.edit().clear().putString("print_speed", "instant").putBoolean("vibration_enabled", false).commit();
        store = new ReceiptArchiveStore(prefs);
        getInstrumentation().runOnMainSync(() -> {
            try {
                field(activity, "prefs").set(activity, prefs);
                field(activity, "archiveStore").set(activity, store);
            } catch (ReflectiveOperationException error) { throw new AssertionError(error); }
        });
    }

    @Override protected void tearDown() throws Exception {
        SharedPreferences saved = prefs;
        try { super.tearDown(); }
        finally { if (saved != null) saved.edit().clear().commit(); }
    }

    public void testDailyRotationUsesCivilDateNotElapsedHours() {
        Calendar date = new GregorianCalendar(TimeZone.getTimeZone("America/New_York"));
        date.clear();
        date.set(1969, Calendar.DECEMBER, 31, 23, 59);
        assertEquals("student", ReceiptTheme.forDay(date).key);
        date.add(Calendar.MINUTE, 1);
        for (String key : THEMES) {
            assertEquals(key, ReceiptTheme.forDay(date).key);
            date.add(Calendar.DATE, 1);
        }
        date.set(2026, Calendar.MARCH, 8, 0, 1);
        assertEquals("gaming", ReceiptTheme.forDay(date).key);
        date.set(2026, Calendar.MARCH, 8, 23, 59);
        assertEquals("gaming", ReceiptTheme.forDay(date).key);
        date.add(Calendar.MINUTE, 1);
        assertEquals("office", ReceiptTheme.forDay(date).key);
    }

    @UiThreadTest public void testLegacyAndUnknownThemeUseRegularForecast() throws Exception {
        language("en");
        assertFalse(prefs.contains(ReceiptTheme.PREFERENCE));
        assertFalse(supportSwitch("Support mode").isChecked());
        Class<?> theme = Class.forName("com.fiscaloracle.app.MainActivity$ContentTheme");
        for (String choice : new String[]{null, "auto", "future_version"}) {
            if (choice != null) select(choice, false);
            assertSame(ReceiptTheme.AUTO, ReceiptTheme.selected(prefs));
            String receipt = (String) call("generateRegularReceipt",
                    new Class<?>[]{boolean.class, theme}, true, null);
            assertFalse(receipt.contains("Theme: "));
            assertTrue(pool(get(activity, "content"), "predictions", false).contains(prediction(receipt)));
        }
    }

    @UiThreadTest public void testManualAndDailyThemesControlEveryItemAndForecast() throws Exception {
        language("en");
        String[] titles = {"Gaming", "Office", "School", "Student life"};
        for (int i = 0; i < THEMES.length; i++) {
            select(THEMES[i], false);
            for (boolean daily : new boolean[]{true, false}) {
                String receipt = generate(daily);
                assertTrue(receipt.contains("Theme: " + titles[i]));
                checkPools(receipt, theme(THEMES[i]), false);
            }
        }
        select("daily", false);
        String dayTheme = ReceiptTheme.forDay(Calendar.getInstance()).key;
        checkPools(generate(true), theme(dayTheme), false);
        checkPools(generate(false), theme(dayTheme), false);
    }

    @UiThreadTest public void testThemeDoesNotReplaceRareKindsOrTheirUnlocks() throws Exception {
        language("uk");
        select("school", false);
        Class<?> kind = Class.forName("com.fiscaloracle.app.MainActivity$RareReceiptType");
        Class<?> theme = Class.forName("com.fiscaloracle.app.MainActivity$ContentTheme");
        for (Object type : kind.getEnumConstants()) {
            String receipt = (String) call("generateRareReceipt",
                    new Class<?>[]{boolean.class, kind, theme}, false, type, null);
            assertEquals(type, call("detectRareReceiptType", new Class<?>[]{String.class}, receipt));
            assertTrue(receipt.contains("Тема: Школа"));
            checkPools(receipt, theme("school"), false);
        }
        assertEquals(5, call("discoveredAnomalyCount", new Class<?>[0]));
    }

    @UiThreadTest public void testSupportNeverLeaksNegativeContentAfterExhaustion() throws Exception {
        language("en");
        prefs.edit().putInt("shared_tone_negative", 100).apply();
        select("auto", true);
        String plain = generate(true);
        assertTrue(plain.contains("Little Kindnesses"));
        checkPools(plain, get(activity, "content"), true);
        for (String key : THEMES) {
            select(key, true);
            Object theme = theme(key);
            String previous = "";
            int options = pool(theme, "predictions", true).size();
            for (int i = 0; i < options + 2; i++) {
                String receipt = generate(false);
                String forecast = checkPools(receipt, theme, true);
                assertFalse("Immediate repeat: " + forecast, previous.equals(forecast));
                assertFalse(receipt.contains("Support mode"));
                previous = forecast;
            }
        }
        assertEquals(0, prefs.getInt("rare_receipt_count", 0));
    }

    @UiThreadTest public void testSupportPausesOffersAndRestoresTheirSavedSetting() throws Exception {
        language("en");
        for (boolean previous : new boolean[]{true, false}) {
            prefs.edit().putBoolean("show_offers", previous).apply();
            LinearLayout panel = new LinearLayout(activity);
            Switch offers = new Switch(activity);
            call("addReceiptThemeSettings", new Class<?>[]{LinearLayout.class, Switch.class}, panel, offers);
            Switch support = findSwitch(panel, "Support mode");
            assertNotNull(support);
            support.setChecked(true);
            assertFalse(offers.isEnabled());
            assertFalse(offers.isChecked());
            assertEquals(previous, prefs.getBoolean("show_offers", !previous));
            support.setChecked(false);
            assertTrue(offers.isEnabled());
            assertEquals(previous, offers.isChecked());
        }
    }

    @UiThreadTest public void testSwitchAndThemeOnlyAffectNewReceipts() throws Exception {
        language("uk");
        select("gaming", false);
        call("printDailyReceipt", new Class<?>[0]);
        String original = (String) get(activity, "currentReceipt");
        assertTrue(original.contains("Тема: Ігри"));
        store.setFavorite(original, true);
        String[] lines = original.split("\n");
        int first = 0;
        while (first < lines.length && !lines[first].startsWith("1 x ")) first++;
        assertTrue(store.cancel(original, first));

        prefs.edit().putString(ReceiptTheme.PREFERENCE, "office").apply();
        supportSwitch("Режим підтримки").setChecked(true);
        assertTrue(prefs.getBoolean(ReceiptTheme.SUPPORT, false));
        language("en");
        call("resetPersonalization", new Class<?>[0]);
        assertTrue(supportSwitch("Support mode").isChecked());
        assertEquals(ReceiptTheme.OFFICE, ReceiptTheme.selected(prefs));
        call("printExtraReceipt", new Class<?>[0]);
        String bonus = (String) get(activity, "currentReceipt");
        assertTrue(bonus.contains("Theme: Office"));
        checkPools(bonus, theme("office"), true);
        assertFalse((Boolean) get(get(activity, "receiptView"), "receiptExtrasEnabled"));
        call("printDailyReceipt", new Class<?>[0]);
        assertEquals(original, get(activity, "currentReceipt"));
        assertEquals(1, prefs.getInt("daily_receipt_count", 0));
        assertEquals(2, store.read().size());
        ReceiptArchiveRecord saved = new ReceiptArchiveStore(prefs).read().get(1);
        assertTrue(saved.matches("Тема: Ігри", true, false, false));
        assertEquals(Collections.singleton(first), saved.canceledLines);
        assertTrue(saved.shareText().contains("[СКАСОВАНО]"));
        assertEquals(AppLanguage.UKRAINIAN, AppLanguage.forReceipt(saved.receipt));
    }

    private Switch supportSwitch(String label) throws Exception {
        LinearLayout panel = new LinearLayout(activity);
        call("addReceiptThemeSettings", new Class<?>[]{LinearLayout.class, Switch.class},
                panel, new Switch(activity));
        Switch result = findSwitch(panel, label);
        assertNotNull(label, result);
        return result;
    }

    private Switch findSwitch(View view, String label) {
        if (view instanceof Switch && label.contentEquals(((Switch) view).getText())) return (Switch) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                Switch found = findSwitch(group.getChildAt(i), label);
                if (found != null) return found;
            }
        }
        return null;
    }

    private void language(String code) throws Exception {
        call("changeLanguage", new Class<?>[]{String.class}, code);
    }

    private void select(String key, boolean support) {
        prefs.edit().putString(ReceiptTheme.PREFERENCE, key).putBoolean(ReceiptTheme.SUPPORT, support).apply();
    }

    private String generate(boolean daily) throws Exception {
        return (String) call("generateReceipt", new Class<?>[]{boolean.class}, daily);
    }

    private String prediction(String receipt) throws Exception {
        return (String) call("extractPredictionText", new Class<?>[]{String.class}, receipt);
    }

    private Object theme(String key) throws Exception {
        for (Object theme : (Object[]) get(get(activity, "content"), "themes")) {
            if (key.equals(get(theme, "key"))) return theme;
        }
        throw new AssertionError("Missing theme " + key);
    }

    private Set<String> pool(Object source, String key, boolean positiveOnly) throws Exception {
        Object buckets = get(source, key);
        Set<String> candidates = new HashSet<>();
        for (String tone : new String[]{"positive", "neutral", "negative"}) {
            for (String value : (String[]) get(buckets, tone)) {
                // The thermal printer reserves 25 characters for each display name.
                candidates.add("items".equals(key) && value.length() > 25 ? value.substring(0, 24) + "." : value);
            }
            if (positiveOnly) break;
        }
        return candidates;
    }

    private String checkPools(String receipt, Object source, boolean support) throws Exception {
        Set<String> items = pool(source, "items", support);
        Set<String> printed = new HashSet<>();
        for (String line : receipt.split("\n")) {
            String item = ReceiptArchiveRecord.itemDisplayName(line);
            if (item.isEmpty()) continue;
            assertTrue("Wrong pool: " + item, items.contains(item));
            assertTrue("Duplicate item: " + item, printed.add(item));
        }
        assertFalse(printed.isEmpty());
        String text = prediction(receipt);
        assertTrue("Wrong forecast: " + text, pool(source, "predictions", support).contains(text));
        return text;
    }

    private Object call(String name, Class<?>[] types, Object... args) throws Exception {
        Method method = MainActivity.class.getDeclaredMethod(name, types);
        method.setAccessible(true);
        return method.invoke(activity, args);
    }

    private Field field(Object target, String name) throws NoSuchFieldException {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private Object get(Object target, String name) throws Exception {
        return field(target, name).get(target);
    }
}

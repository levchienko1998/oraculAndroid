package com.fiscaloracle.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.test.ActivityInstrumentationTestCase2;
import android.test.UiThreadTest;
import android.view.View;
import android.widget.Button;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;

/** Uses isolated preferences and silent output; never writes the production archive. */
@SuppressWarnings("deprecation")
public class PrinterFlowTest extends ActivityInstrumentationTestCase2<MainActivity> {
    private MainActivity activity;
    private SharedPreferences preferences;
    private ReceiptArchiveStore store;
    private static final String RECEIPT = "МАГАЗИН\nЧЕК N13 / ДЕНЬ\nДата: 13.11.2026\n"
            + "1 x Кофе 0.00\nИТОГО: достаточно\n";

    public PrinterFlowTest() { super(MainActivity.class); }

    @Override protected void setUp() throws Exception {
        super.setUp();
        activity = getActivity();
        preferences = activity.getSharedPreferences("printer-tests-" + getName(), Context.MODE_PRIVATE);
        preferences.edit().clear().putString(AppLanguage.PREFERENCE, "ru").commit();
        store = new ReceiptArchiveStore(preferences);
        getInstrumentation().runOnMainSync(() -> {
            set("prefs", preferences);
            set("archiveStore", store);
            set("foreground", true);
        });
    }

    @Override protected void tearDown() throws Exception {
        SharedPreferences savedPreferences = preferences;
        try { super.tearDown(); }
        finally { if (savedPreferences != null) savedPreferences.edit().clear().commit(); }
    }

    @UiThreadTest public void testSoundDefaultsOffForExistingPreferences() throws Exception {
        preferences.edit().putString("print_speed", "instant").commit();
        invoke("printReceipt", new Class<?>[]{String.class, String.class}, RECEIPT, "test");
        assertFalse(preferences.getBoolean("printer_sound_enabled", false));
        assertFalse((Boolean) get("isPrinting"));
        Object feedback = get("printerFeedback");
        Field pool = feedback.getClass().getDeclaredField("pool");
        pool.setAccessible(true);
        assertNull("Silent default should not initialize audio playback", pool.get(feedback));
    }

    @UiThreadTest public void testInstantAndReducedMotionKeepOneFeedSoundOnlyWhenEnabledInForeground() throws Exception {
        class SilentPrinter extends PrinterFeedback {
            int feeds;
            boolean playing;
            SilentPrinter(Context context) { super(context); }
            @Override void playFeed() { feeds++; playing = true; }
            @Override void play(boolean tear) { fail("Non-animated printing must not play individual ticks"); }
            @Override void stop() { playing = false; }
        }
        PrinterFeedback original = (PrinterFeedback) get("printerFeedback");
        SilentPrinter printer = new SilentPrinter(activity);
        set("printerFeedback", printer);
        try {
            preferences.edit().putBoolean("printer_sound_enabled", true).putBoolean("reduce_motion", true).commit();
            MainActivity.migratePrinterSettings(preferences);
            invoke("printReceipt", new Class<?>[]{String.class, String.class}, RECEIPT, "test");
            assertEquals(1, printer.feeds);
            assertTrue("Completing the paper must not cut off the sound", printer.playing);
            invoke("printReceipt", new Class<?>[]{String.class, String.class}, RECEIPT, "test");
            assertEquals(2, printer.feeds);
            assertTrue(printer.playing);
            set("foreground", false);
            invoke("printReceipt", new Class<?>[]{String.class, String.class}, RECEIPT, "test");
            assertEquals(2, printer.feeds);
            assertFalse(printer.playing);
            set("foreground", true);
            preferences.edit().putBoolean("printer_sound_enabled", false).commit();
            invoke("printReceipt", new Class<?>[]{String.class, String.class}, RECEIPT, "test");
            assertEquals(2, printer.feeds);
        } finally {
            set("printerFeedback", original);
        }
    }

    @UiThreadTest public void testOldMotionSettingMigratesOnceToInstant() throws Exception {
        preferences.edit().putString("print_speed", "slow").putBoolean("reduce_motion", false).commit();
        MainActivity.migratePrinterSettings(preferences);
        assertEquals("slow", preferences.getString("print_speed", ""));
        assertFalse(preferences.contains("reduce_motion"));
        preferences.edit().putBoolean("reduce_motion", true).commit();
        MainActivity.migratePrinterSettings(preferences);
        assertFalse(preferences.contains("reduce_motion"));
        assertEquals("instant", preferences.getString("print_speed", ""));
        assertFalse((Boolean) invoke("printerMotionEnabled", new Class<?>[0]));
        invoke("printReceipt", new Class<?>[]{String.class, String.class}, RECEIPT, "test");
        assertFalse((Boolean) get("isPrinting"));
        assertEquals(RECEIPT, get("displayedReceiptBuilder").toString());
        preferences.edit().putString("print_speed", "normal").commit();
        MainActivity.migratePrinterSettings(preferences);
        assertEquals("normal", preferences.getString("print_speed", ""));
    }

    @UiThreadTest public void testTearKeepsDailyFavoriteAndCanceledRows() throws Exception {
        String today = (String) invoke("todayKey", new Class<?>[0]);
        store.add(RECEIPT, today);
        store.setFavorite(RECEIPT, true);
        store.cancel(RECEIPT, 3);
        preferences.edit().putString("print_speed", "instant").commit();
        invoke("printReceipt", new Class<?>[]{String.class, String.class}, RECEIPT, "test");
        Button tear = (Button) get("tearButton");
        assertEquals(View.VISIBLE, tear.getVisibility());
        tear.performClick();
        assertEquals("", get("currentReceipt"));
        assertFalse((Boolean) get("isTearing"));
        assertEquals(RECEIPT, preferences.getString("last_receipt", ""));
        assertEquals(today, preferences.getString("last_day", ""));
        assertEquals(1, store.read().size());
        assertTrue(store.read().get(0).favorite);
        assertEquals(Collections.singleton(3), store.read().get(0).canceledLines);
        Button daily = (Button) get("dailyButton");
        assertTrue(daily.isEnabled());
        daily.performClick();
        assertEquals(RECEIPT, get("currentReceipt"));
    }

    @UiThreadTest public void testStalePrintTickCannotReviveClearedPaper() throws Exception {
        preferences.edit().putString("print_speed", "instant").commit();
        invoke("printReceipt", new Class<?>[]{String.class, String.class}, RECEIPT, "test");
        int stale = (Integer) get("printGeneration");
        invoke("clearArchiveAndCollection", new Class<?>[0]);
        invoke("appendLine", new Class<?>[]{String[].class, int.class, int.class},
                RECEIPT.split("\n", -1), 0, stale);
        assertEquals("", get("currentReceipt"));
        assertEquals("", get("displayedReceiptBuilder").toString());
        assertFalse((Boolean) get("isPrinting"));
        assertTrue((Integer) get("printGeneration") > stale);
    }

    @UiThreadTest public void testTearCompletionPreservesSoundUntilBackgrounded() throws Exception {
        preferences.edit().putString("print_speed", "instant").commit();
        set("currentReceipt", RECEIPT);
        set("isTearing", true);
        Object feedback = get("printerFeedback");
        Field stream = feedback.getClass().getDeclaredField("stream");
        stream.setAccessible(true);
        // A sentinel verifies cancellation policy without emitting audio in the test.
        stream.setInt(feedback, 1);
        invoke("finishTear", new Class<?>[]{int.class}, (Integer) get("printGeneration"));
        assertEquals("", get("currentReceipt"));
        assertFalse((Boolean) get("isTearing"));
        assertEquals("Paper cleanup must not truncate the one-shot sound", 1, stream.getInt(feedback));
        set("foreground", false);
        invoke("settlePrinter", new Class<?>[0]);
        assertEquals("Backgrounding must still stop audio", 0, stream.getInt(feedback));
    }

    @UiThreadTest public void testBackgroundSettlesFullReceiptAndInvalidatesPendingTick() throws Exception {
        set("currentReceipt", RECEIPT);
        set("isPrinting", true);
        int stale = (Integer) get("printGeneration");
        set("foreground", false);
        invoke("settlePrinter", new Class<?>[0]);
        assertFalse((Boolean) get("isPrinting"));
        assertEquals(RECEIPT, get("displayedReceiptBuilder").toString());
        invoke("appendLine", new Class<?>[]{String[].class, int.class, int.class},
                new String[]{"STALE"}, 0, stale);
        assertEquals(RECEIPT, get("displayedReceiptBuilder").toString());
    }

    private Object invoke(String name, Class<?>[] types, Object... args) throws Exception {
        Method method = MainActivity.class.getDeclaredMethod(name, types);
        method.setAccessible(true);
        return method.invoke(activity, args);
    }

    private Object get(String name) throws Exception {
        Field field = MainActivity.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(activity);
    }

    private void set(String name, Object value) {
        try {
            Field field = MainActivity.class.getDeclaredField(name);
            field.setAccessible(true);
            field.set(activity, value);
        } catch (ReflectiveOperationException error) { throw new AssertionError(error); }
    }
}

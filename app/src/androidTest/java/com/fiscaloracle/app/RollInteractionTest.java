package com.fiscaloracle.app;

import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.test.ActivityInstrumentationTestCase2;
import android.test.UiThreadTest;
import android.view.MotionEvent;
import android.view.View;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;

/** Exercise the actual paper dispatch path with an isolated, silent register. */
@SuppressWarnings("deprecation")
public class RollInteractionTest extends ActivityInstrumentationTestCase2<MainActivity> {
    private static final String DAILY = "ЧЕК № 1357 / ДЕНЬ\nПЕРЕДБАЧЕННЯ:\nЧас для кави.";
    private static final String BONUS = "ЧЕК № 2468 / БОНУС\n1 x Кава 0.00\nПЕРЕДБАЧЕННЯ:\nЧас для чаю.";
    private MainActivity activity;
    private SharedPreferences prefs;
    private ReceiptArchiveStore store;
    private String today;

    public RollInteractionTest() { super(MainActivity.class); }

    @Override protected void setUp() throws Exception {
        super.setUp();
        activity = getActivity();
        prefs = activity.getSharedPreferences("roll-test-" + getName(), Context.MODE_PRIVATE);
        prefs.edit().clear().putString("print_speed", "instant").putBoolean("printer_sound_enabled", false)
                .putBoolean("vibration_enabled", false).commit();
        store = new ReceiptArchiveStore(prefs);
        today = ReceiptArchiveStore.todayKey();
        store.add(DAILY, today);
        getInstrumentation().runOnMainSync(() -> {
            try {
                field(activity, "prefs").set(activity, prefs);
                field(activity, "archiveStore").set(activity, store);
                field(activity, "foreground").setBoolean(activity, true);
                restore(DAILY);
            } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
        });
        getInstrumentation().waitForIdleSync();
    }

    @Override protected void tearDown() throws Exception {
        SharedPreferences saved = prefs;
        try { super.tearDown(); }
        finally { if (saved != null) saved.edit().clear().commit(); }
    }

    @UiThreadTest public void testSwipeAnywhereOnPaperDetachesWithoutDeleting() throws Exception {
        swipe(110, 3, MotionEvent.ACTION_UP);
        assertEquals("", get("currentReceipt"));
        assertEquals(DAILY, ReceiptArchiveStore.dailyReceipt(prefs, today));
        assertEquals(DAILY, store.read().get(0).receipt);
    }

    @UiThreadTest public void testShortVerticalAndCancelledSwipesLeaveReceiptInPlace() throws Exception {
        swipe(24, 2, MotionEvent.ACTION_UP);
        assertEquals(DAILY, get("currentReceipt"));
        swipe(4, -94, MotionEvent.ACTION_UP);
        assertEquals(DAILY, get("currentReceipt"));
        swipe(110, 2, MotionEvent.ACTION_CANCEL);
        assertEquals(DAILY, get("currentReceipt"));
        assertEquals(0f, ((View) get("receiptView")).getTranslationX(), 0.01f);
    }

    @UiThreadTest public void testTitleOpensBadgeCollectionWithoutHistory() throws Exception {
        View title = (View) get("terminalTitle");
        assertTrue(((View) title.getParent()).performClick());
        Dialog gallery = (Dialog) get("anomalyGallery");
        assertNotNull(gallery);
        try {
            assertTrue(gallery.isShowing());
            assertNull(get("historyDialog"));
            assertEquals(DAILY, get("currentReceipt"));
        } finally { gallery.dismiss(); }
    }

    @UiThreadTest public void testRestoredBonusKeepsCancellationAndIndependentDailySlot() throws Exception {
        store.addBonus(BONUS, today);
        assertTrue(store.cancel(BONUS, 1));
        ReceiptArchiveStore reopened = new ReceiptArchiveStore(prefs);
        String latest = reopened.lastPrintedToday(today);
        assertEquals(BONUS, latest);
        restore(latest);
        assertEquals(BONUS, get("currentReceipt"));
        View paper = (View) get("receiptView");
        assertEquals(Collections.singleton(1), field(paper, "canceledLineIndexes").get(paper));
        assertEquals(DAILY, ReceiptArchiveStore.dailyReceipt(prefs, today));
        assertEquals("", reopened.lastPrintedToday("2000-01-01"));
        swipe(112, 0, MotionEvent.ACTION_UP);
        assertEquals(DAILY, reopened.lastPrintedToday(today));
        assertTrue(reopened.record(BONUS).canceledLines.contains(1));
    }

    private void swipe(int dx, int dy, int endAction) throws Exception {
        View scroll = (View) get("receiptScroll");
        assertTrue(scroll.getWidth() > 0 && scroll.getHeight() > 0);
        float density = activity.getResources().getDisplayMetrics().density;
        float x = scroll.getWidth() * .4f, y = scroll.getHeight() * .5f;
        long start = SystemClock.uptimeMillis();
        int[] actions = {MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE, endAction};
        for (int i = 0; i < actions.length; i++) {
            MotionEvent event = MotionEvent.obtain(start, start + i * 30L, actions[i],
                    x + dx * density * i / 2, y + dy * density * i / 2, 0);
            try { scroll.dispatchTouchEvent(event); }
            finally { event.recycle(); }
        }
    }

    private void restore(String value) throws ReflectiveOperationException {
        Method method = MainActivity.class.getDeclaredMethod("restoreRoll", String.class);
        method.setAccessible(true);
        method.invoke(activity, value);
    }

    private Object get(String name) throws ReflectiveOperationException {
        return field(activity, name).get(activity);
    }

    private Field field(Object target, String name) throws NoSuchFieldException {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }
}

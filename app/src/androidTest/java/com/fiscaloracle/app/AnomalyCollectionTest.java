package com.fiscaloracle.app;

import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.test.ActivityInstrumentationTestCase2;
import android.test.UiThreadTest;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Uses an isolated registry and archive, including when testing the destructive reset. */
@SuppressWarnings("deprecation")
public class AnomalyCollectionTest extends ActivityInstrumentationTestCase2<MainActivity> {
    private MainActivity activity;
    private SharedPreferences prefs;
    private ReceiptArchiveStore store;

    public AnomalyCollectionTest() { super(MainActivity.class); }

    @Override protected void setUp() throws Exception {
        super.setUp();
        activity = getActivity();
        prefs = activity.getSharedPreferences("anomaly-tests-" + getName(), Context.MODE_PRIVATE);
        prefs.edit().clear().putString(AppLanguage.PREFERENCE, "en").commit();
        store = new ReceiptArchiveStore(prefs);
        getInstrumentation().runOnMainSync(() -> {
            try {
                field("prefs").set(activity, prefs);
                field("archiveStore").set(activity, store);
            } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
        });
    }

    @Override protected void tearDown() throws Exception {
        SharedPreferences saved = prefs;
        try { super.tearDown(); }
        finally { if (saved != null) saved.edit().clear().commit(); }
    }

    @UiThreadTest public void testLockedGalleryHidesRewardsAndRejectsInvalidBadges() throws Exception {
        for (String invalid : new String[]{"UNKNOWN", "FUTURE_RECEIPT"}) {
            prefs.edit().putString("anomaly_badge", invalid).apply();
            call("reloadLanguage");
            assertEquals(View.GONE, badge().getVisibility());
        }
        View root = gallery();
        assertNotNull(find(root, "0 / 5"));
        for (int i = 1; i <= 5; i++) assertNotNull(find(root, "A-0" + i));
        assertNotNull(find(root, "???"));
        assertNull(find(root, "Receipt from the future"));
        assertNull(find(root, "Use badge"));
        assertNull(find(root, "Remove badge"));
        assertNull(find(root, "Open latest receipt"));
        dialog().dismiss();
    }

    @UiThreadTest public void testLegacyFindsCountOnceAndOpenLatestMatchingDocument() throws Exception {
        String latest = "КРАМНИЦЯ\nЧЕК № 1982 / МАЙБУТНЄ\nДата: 20.12.2026\n"
                + "1 x Кава 0.00\nЧЕК ІЗ МАЙБУТНЬОГО\nПЕРЕДБАЧЕННЯ:\nВідпочинь.";
        store.add("SHOP\nRECEIPT No. 2001 / FUTURE\nDate: 01.01.2030\nRECEIPT FROM THE FUTURE", null);
        store.add(latest, null);
        store.setFavorite(latest, true);
        store.cancel(latest, 3);
        store.add("SHOP\nRECEIPT No. 2002 / DAILY\nDate: 21.12.2026", "2026-12-21");
        call("migrateAnomalyCollection");
        call("migrateAnomalyCollection");
        assertEquals(2, prefs.getInt("anomaly_count_future_receipt", 0));
        assertEquals("20.12.2026", prefs.getString("anomaly_last_date_future_receipt", ""));
        Map<String, ?> before = prefs.getAll();
        boolean[] archiveClosed = {false};
        View archive = (View) call("createHistoryView", new Class<?>[]{List.class, Runnable.class},
                Collections.emptyList(), (Runnable) () -> archiveClosed[0] = true);
        assertNotNull(find(archive, "1 / 5"));
        View entry = find(archive, "Anomaly collection");
        while (!entry.isClickable()) entry = (View) entry.getParent();
        assertTrue(entry.performClick());
        Dialog gallery = dialog();
        View root = gallery.getWindow().getDecorView();
        assertNotNull(find(root, "Receipt from the future"));
        find(root, "Open latest receipt").performClick();
        assertFalse(gallery.isShowing());
        assertTrue(archiveClosed[0]);
        assertEquals(latest, field("currentReceipt").get(activity));
        assertEquals(before, prefs.getAll());
    }

    @UiThreadTest public void testExistingRegistryPreservesLifetimeStatsAndCreditsMissingTypes() throws Exception {
        prefs.edit().putBoolean("anomaly_collection_migrated", true)
                .putInt("anomaly_count_future_receipt", 7)
                .putString("anomaly_last_date_future_receipt", "14.11.2026")
                .putInt("rare_receipt_count", 8).commit();
        store.add("RECEIPT No. 1001 / FUTURE\nDate: 21.12.2031\nRECEIPT FROM THE FUTURE", null);
        store.add("ЧЕК № 1002 / АКТ\nДата: 23.11.2026\nСЛУЖБОВИЙ ДОКУМЕНТ", null);
        call("migrateAnomalyCollection");
        call("migrateAnomalyCollection");
        assertEquals(7, prefs.getInt("anomaly_count_future_receipt", 0));
        assertEquals("14.11.2026", prefs.getString("anomaly_last_date_future_receipt", ""));
        assertEquals(1, prefs.getInt("anomaly_count_service_document", 0));
        assertEquals(8, prefs.getInt("rare_receipt_count", 0));
        assertNotNull(find(gallery(), "2 / 5"));
        dialog().dismiss();
    }

    @UiThreadTest public void testHistoricalRewardSurvivesLanguageAndPersonalizationButNotArchiveReset() throws Exception {
        prefs.edit().putInt("anomaly_count_future_receipt", 7).apply();
        View root = gallery();
        assertNotNull(find(root, "1 / 5"));
        assertNull(find(root, "Open latest receipt"));
        find(root, "Use badge").performClick();
        assertEquals("FUTURE_RECEIPT", prefs.getString("anomaly_badge", ""));
        assertEquals(View.VISIBLE, badge().getVisibility());
        assertEquals("A-03", badge().getText().toString());
        dialog().dismiss();
        call("changeLanguage", new Class<?>[]{String.class}, "uk");
        call("resetPersonalization");
        assertEquals(View.VISIBLE, badge().getVisibility());
        assertEquals("A-03", badge().getText().toString());
        assertNotNull(find(gallery(), "Чек із майбутнього"));
        dialog().dismiss();
        call("clearArchiveAndCollection");
        assertEquals(View.GONE, badge().getVisibility());
        assertFalse(prefs.contains("anomaly_badge"));
        assertNotNull(find(gallery(), "0 / 5"));
        dialog().dismiss();
    }

    @UiThreadTest public void testCompleteCollectionCanSwitchAndRemoveOneBadgeAtATime() throws Exception {
        call("migrateAnomalyCollection");
        Class<?> type = Class.forName("com.fiscaloracle.app.MainActivity$RareReceiptType");
        Class<?> theme = Class.forName("com.fiscaloracle.app.MainActivity$ContentTheme");
        Object[] kinds = type.getEnumConstants();
        for (int i = 0; i <= kinds.length; i++) {
            String receipt = (String) call("generateRareReceipt", new Class<?>[]{boolean.class, type, theme},
                    false, kinds[i % kinds.length], null);
            store.add(receipt, null);
        }
        assertEquals(2, prefs.getInt("anomaly_count_payment_declined", 0));
        String archive = prefs.getString(ReceiptArchiveStore.HISTORY, "");
        View root = gallery();
        assertNotNull(find(root, "5 / 5"));
        assertNull(find(root, "???"));
        find(root, "Use badge").performClick();
        assertEquals("A-01", badge().getText().toString());
        find(root, "Use badge").performClick();
        assertEquals("A-02", badge().getText().toString());
        find(root, "Remove badge").performClick();
        assertNull(find(root, "Remove badge"));
        assertEquals(View.GONE, badge().getVisibility());
        assertNotNull(find(root, "5 / 5"));
        assertEquals(archive, prefs.getString(ReceiptArchiveStore.HISTORY, ""));
        dialog().dismiss();
    }

    private View gallery() throws Exception {
        call("showAnomalyCollection", new Class<?>[]{Runnable.class}, (Runnable) () -> {});
        return dialog().getWindow().getDecorView();
    }

    private Dialog dialog() throws Exception { return (Dialog) field("anomalyGallery").get(activity); }
    private TextView badge() throws Exception { return (TextView) field("terminalBadge").get(activity); }

    private Field field(String name) throws ReflectiveOperationException {
        Field field = MainActivity.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private void call(String name) throws Exception { call(name, new Class<?>[0]); }

    private Object call(String name, Class<?>[] types, Object... args) throws Exception {
        Method method = MainActivity.class.getDeclaredMethod(name, types);
        method.setAccessible(true);
        return method.invoke(activity, args);
    }

    private TextView find(View root, String text) {
        if (root instanceof TextView && text.contentEquals(((TextView) root).getText())) return (TextView) root;
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) root;
            for (int i = 0; i < group.getChildCount(); i++) {
                TextView result = find(group.getChildAt(i), text);
                if (result != null) return result;
            }
        }
        return null;
    }
}

package com.fiscaloracle.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.test.AndroidTestCase;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.Collections;
import java.util.List;

/** Real Android preference/JSON tests; no external testing dependencies. */
@SuppressWarnings("deprecation")
public class ReceiptArchiveStoreTest extends AndroidTestCase {
    private SharedPreferences preferences;
    private ReceiptArchiveStore store;
    private static final String RECEIPT = "МАГАЗИН\nЧЕК N1 / ДЕНЬ\nДата: 09.10.2026\n"
            + "1 x Кофе 0.00\n1 x Кофе 0.00\nИТОГО: сегодня всё получится\n";

    @Override protected void setUp() throws Exception {
        super.setUp();
        preferences = getContext().getSharedPreferences("archive-tests-" + getName(), Context.MODE_PRIVATE);
        preferences.edit().clear().commit();
        store = new ReceiptArchiveStore(preferences);
    }

    @Override protected void tearDown() throws Exception {
        preferences.edit().clear().commit();
        super.tearDown();
    }

    public void testLegacyArchiveRemainsReadableAndUnchanged() throws Exception {
        String oldJson = new JSONArray().put(RECEIPT).put("old receipt").toString();
        preferences.edit().putString("history", oldJson).commit();
        List<ReceiptArchiveRecord> records = store.read();
        assertEquals(2, records.size());
        assertEquals(RECEIPT, records.get(0).receipt);
        assertFalse(records.get(0).favorite);
        assertTrue(records.get(0).canceledLines.isEmpty());
        assertEquals(oldJson, preferences.getString("history", ""));
    }

    public void testMoreThan25ReceiptsRetainDailyAndFavorite() throws Exception {
        store.add(RECEIPT, "2026-10-09");
        store.setFavorite(RECEIPT, true);
        for (int i = 0; i < 100; i++) store.add("bonus " + i, null);
        ReceiptArchiveStore relaunched = new ReceiptArchiveStore(preferences);
        assertEquals(101, relaunched.read().size());
        assertEquals(RECEIPT, relaunched.read().get(100).receipt);
        assertTrue(relaunched.read().get(100).favorite);
        assertEquals(RECEIPT, preferences.getString("last_receipt", ""));
        assertEquals("2026-10-09", preferences.getString("last_day", ""));
    }

    public void testCancelPersistsExactLineAndSharedText() throws Exception {
        store.add(RECEIPT, null);
        assertTrue(store.cancel(RECEIPT, 4));
        assertFalse(store.cancel(RECEIPT, 4));
        ReceiptArchiveRecord reopened = new ReceiptArchiveStore(preferences).read().get(0);
        assertEquals(Collections.singleton(4), reopened.canceledLines);
        assertEquals(RECEIPT, reopened.receipt);
        assertTrue(reopened.shareText().contains("1 x Кофе 0.00\n[ОТМЕНЕНО] 1 x Кофе 0.00"));
        assertTrue(reopened.shareText().endsWith("\n"));
    }

    public void testInvalidCancellationNeverChangesHeaders() throws Exception {
        assertFalse(store.cancel(RECEIPT, -1));
        assertFalse(store.cancel(RECEIPT, 0));
        assertFalse(store.cancel(RECEIPT, 1000));
        assertTrue(store.record(RECEIPT).canceledLines.isEmpty());
    }

    public void testFavoritesCanBeRemovedWithoutRemovingReceiptOrCancellation() throws Exception {
        store.add(RECEIPT, null);
        store.cancel(RECEIPT, 3);
        store.setFavorite(RECEIPT, true);
        assertTrue(store.record(RECEIPT).favorite);
        store.setFavorite(RECEIPT, false);
        ReceiptArchiveRecord reopened = new ReceiptArchiveStore(preferences).read().get(0);
        assertFalse(reopened.favorite);
        assertEquals(Collections.singleton(3), reopened.canceledLines);
        assertEquals(1, store.read().size());
    }

    public void testSearchAndFiltersCombine() {
        ReceiptArchiveRecord favorite = new ReceiptArchiveRecord(RECEIPT, true, Collections.emptySet());
        assertTrue(favorite.matches("  кофе  ", true, true, true));
        assertTrue(favorite.matches("09.10.2026", false, false, false));
        assertFalse(favorite.matches("coffee", false, false, true));
        assertFalse(favorite.matches("", true, true, false));
        ReceiptArchiveRecord ordinary = new ReceiptArchiveRecord(RECEIPT, false, Collections.emptySet());
        assertFalse(ordinary.matches("", true, false, false));
    }

    public void testCorruptHistoryIsNotOverwritten() throws Exception {
        preferences.edit().putString("history", "broken original archive").commit();
        try {
            store.add(RECEIPT, "2026-10-09");
            fail("Corrupt history must be reported");
        } catch (JSONException expected) {
            assertEquals("broken original archive", preferences.getString("history", ""));
            assertFalse(preferences.contains("last_day"));
        }
    }

    public void testCorruptMetadataIsNotOverwritten() throws Exception {
        preferences.edit().putString(ReceiptArchiveStore.METADATA, "broken metadata").commit();
        try {
            store.setFavorite(RECEIPT, true);
            fail("Corrupt metadata must be reported");
        } catch (JSONException expected) {
            assertEquals("broken metadata", preferences.getString(ReceiptArchiveStore.METADATA, ""));
        }
    }

    public void testStableIdentityAndNoDuplicateOnReadd() throws Exception {
        store.add(RECEIPT, null);
        store.setFavorite(RECEIPT, true);
        store.add(RECEIPT, null);
        assertEquals(1, store.read().size());
        assertTrue(store.read().get(0).favorite);
        assertEquals(64, store.read().get(0).id.length());
        assertEquals(ReceiptArchiveRecord.idFor(RECEIPT), store.read().get(0).id);
    }
}

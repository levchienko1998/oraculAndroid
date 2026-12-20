package com.fiscaloracle.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.test.InstrumentationTestCase;
import android.test.InstrumentationTestRunner;
import android.util.Base64;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Only synthetic receipts in separate preference files. Never accesses the device's actual archive. */
@SuppressWarnings("deprecation")
public class ArchiveTransferTest extends InstrumentationTestCase {
    private static final String DAILY = "Кіоск надії\nТема: Офіс\nКасир: Промінь\nЧЕК № 1002 / ДЕНЬ\n"
            + "Дата: 29.02.2000 21:19\n------------------------------\n1 x Кава 0.00\n1 x Кава 0.00\n"
            + "------------------------------\nРАЗОМ: чудово\n\nПЕРЕДБАЧЕННЯ:\nСьогодні буде затишно.\n\n"
            + "+ H-01 · ВІРЮ В ТЕБЕ +\nРешту надії залиш собі.";
    private static final String FUTURE = "CHANCE & PARTNERS LLC\nFuture checkout\nCashier: Ray\n"
            + "RECEIPT No. 2211 / FUTURE\nDate: 01/02/2199 1:54 PM\n------------------------------\n"
            + "1 x Coffee 0.00\nRECEIPT FROM THE FUTURE\nFORECAST:\nCoffee awaits.\n\nThank you.";
    private static final String ANSWER = "ООО \"Случайность и Партнеры\"\nСпроси кассу\nКассир: Случай\n"
            + "ЧЕК N 9876 / ОТВЕТ\nДата: 02.03.2000 14:19\n------------------------------\n"
            + "ОТВЕТ:\nДА. Диван подал апелляцию.\n\nЭто шутка, а не совет.";
    private SharedPreferences source, target;
    private ReceiptArchiveStore from, to;

    @Override protected void setUp() throws Exception {
        super.setUp();
        Context context = getInstrumentation().getTargetContext();
        source = context.getSharedPreferences("transfer-source-" + getName(), Context.MODE_PRIVATE);
        target = context.getSharedPreferences("transfer-target-" + getName(), Context.MODE_PRIVATE);
        assertTrue(source.edit().clear().commit());
        assertTrue(target.edit().clear().commit());
        from = new ReceiptArchiveStore(source);
        to = new ReceiptArchiveStore(target);
    }

    @Override protected void tearDown() throws Exception {
        try {
            if (source != null) source.edit().clear().commit();
            if (target != null) target.edit().clear().commit();
        } finally {
            super.tearDown();
        }
    }

    private byte[] androidFixture() throws Exception {
        from.addAnswer(ANSWER, "yes05");
        from.addBonus(FUTURE, "2000-03-01");
        from.add(DAILY, "2000-02-29");
        from.setFavorite(DAILY, true);
        assertTrue(from.cancel(DAILY, 7));
        assertTrue(from.setForecastOutcome(DAILY, ForecastOutcome.ALMOST));
        assertTrue(source.edit().putBoolean("anomaly_collection_checked_v2", true)
                .putInt("anomaly_count_future_receipt", 3).putInt("rare_receipt_count", 3)
                .putString("anomaly_last_date_future_receipt", "03/01/2000 2:10 PM")
                .putString("anomaly_badge", "FUTURE_RECEIPT").putBoolean("reminder_enabled", true)
                .putInt("reminder_minute", 322).putString("unrelated", "private-sentinel").commit());
        Map<String, ?> before = source.getAll();
        byte[] data = ArchiveTransfer.export(source);
        assertEquals(before, source.getAll());
        return data;
    }

    private ArchiveTransfer.Preview inspect(byte[] data, int added, int duplicates, int conflicts) throws Exception {
        Map<String, ?> before = target.getAll();
        ArchiveTransfer.Preview preview = ArchiveTransfer.preview(target, new ByteArrayInputStream(data));
        assertEquals(before, target.getAll());
        assertEquals(added, preview.added);
        assertEquals(duplicates, preview.duplicates);
        assertEquals(conflicts, preview.conflicts);
        return preview;
    }

    public void testAndroidExportAndRoundTrip() throws Exception {
        byte[] data = androidFixture();
        String text = new String(data, StandardCharsets.UTF_8);
        assertFalse(text.contains("reminder"));
        assertFalse(text.contains("private-sentinel"));
        JSONObject document = new JSONObject(text);
        assertEquals("fiscal-oracle-archive", document.getString("format"));
        assertEquals(1, document.getInt("version"));
        assertEquals("future", document.getString("badge"));
        JSONArray rows = document.getJSONArray("receipts");
        JSONObject daily = rows.getJSONObject(0);
        assertEquals(ReceiptArchiveRecord.idFor(DAILY), daily.getString("id"));
        assertEquals(DAILY, daily.getString("text"));
        assertEquals("uk", daily.getString("language"));
        assertEquals("almost", daily.getString("outcome"));
        assertEquals("bonus", rows.getJSONObject(1).getString("role"));
        assertEquals("future", rows.getJSONObject(1).getString("kind"));
        assertEquals("2000-03-01", rows.getJSONObject(1).getString("day"));
        assertEquals("answer", rows.getJSONObject(2).getString("role"));

        ArchiveTransfer.merge(target, inspect(data, 3, 0, 0));
        List<ReceiptArchiveRecord> restored = new ReceiptArchiveStore(target).read();
        assertEquals(3, restored.size());
        ReceiptArchiveRecord saved = restored.get(0);
        assertEquals(DAILY, saved.receipt);
        assertTrue(saved.favorite);
        assertEquals(Collections.singleton(7), saved.canceledLines);
        assertEquals(from.record(DAILY).shareText(), saved.shareText());
        assertEquals(ForecastOutcome.ALMOST, saved.forecastOutcome);
        assertEquals("2000-02-29", saved.dailyDay);
        assertEquals(ReceiptIssue.Role.BONUS, restored.get(1).issue.role);
        assertEquals("2000-03-01", restored.get(1).issue.day);
        assertEquals(ANSWER, restored.get(2).receipt);
        assertEquals("FUTURE_RECEIPT", target.getString("anomaly_badge", ""));
        assertEquals(3, target.getInt("anomaly_count_future_receipt", 0));
        assertEquals("03/01/2000 2:10 PM", target.getString("anomaly_last_date_future_receipt", ""));
        assertFalse(target.contains("reminder_enabled"));
        assertFalse(target.contains(ReceiptArchiveStore.LAST_ANSWER_ID));
        ArchiveTransfer.merge(target, inspect(data, 0, 3, 0));
        assertEquals(3, to.read().size());
        assertEquals(3, target.getInt("anomaly_count_future_receipt", 0));
        emitFixture("ArchiveFixture", data);
    }

    public void testLocalMetadataCurrentDailyAndStrongerCollectionWin() throws Exception {
        byte[] data = androidFixture();
        to.add(DAILY, "2000-02-29");
        assertTrue(to.cancel(DAILY, 6));
        assertTrue(to.setForecastOutcome(DAILY, ForecastOutcome.MISS));
        to.addAnswer(ANSWER, "yes05");
        String today = ReceiptArchiveStore.todayKey();
        String local = DAILY.replace("затишно", "сонячно");
        to.add(local, today);
        target.edit().putBoolean("reminder_enabled", false).putInt("reminder_minute", 721)
                .putInt("anomaly_count_future_receipt", 5).putInt("anomaly_count_fate_refund", 1)
                .putString("anomaly_badge", "FATE_REFUND").commit();
        ArchiveTransfer.merge(target, inspect(data, 1, 1, 1));
        assertEquals(4, to.read().size());
        assertEquals(local, ReceiptArchiveStore.dailyReceipt(target, today));
        assertEquals("yes05", target.getString(ReceiptArchiveStore.LAST_ANSWER_ID, ""));
        assertFalse(target.getBoolean("reminder_enabled", true));
        assertEquals(721, target.getInt("reminder_minute", -1));
        assertEquals("FATE_REFUND", target.getString("anomaly_badge", ""));
        assertEquals(5, target.getInt("anomaly_count_future_receipt", 0));
        ReceiptArchiveRecord localCopy = to.record(DAILY);
        assertFalse(localCopy.favorite);
        assertEquals(Collections.singleton(6), localCopy.canceledLines);
        assertEquals(ForecastOutcome.MISS, localCopy.forecastOutcome);
    }

    public void testLegacyStringsKeepUnknownProvenanceAndRawText() throws Exception {
        String unknown = "Старый чек без заголовка\n\n";
        source.edit().putString(ReceiptArchiveStore.HISTORY,
                new JSONArray().put(FUTURE).put(unknown).put(DAILY).toString()).commit();
        byte[] data = ArchiveTransfer.export(source);
        JSONArray rows = json(data).getJSONArray("receipts");
        for (int i = 0; i < 2; i++) {
            assertEquals("unknown", rows.getJSONObject(i).getString("role"));
            assertTrue(rows.getJSONObject(i).isNull("day"));
        }
        ArchiveTransfer.merge(target, inspect(data, 3, 0, 0));
        List<ReceiptArchiveRecord> restored = to.read();
        assertEquals(FUTURE, restored.get(0).receipt);
        assertNull(restored.get(0).issue);
        assertEquals(unknown, restored.get(1).receipt);
        assertNull(restored.get(1).issue);
        assertEquals("2000-02-29", restored.get(2).dailyDay);
        assertEquals(1, target.getInt("anomaly_count_future_receipt", 0));
    }

    public void testStalePreviewNeverReplacesChangesMadeAfterInspection() throws Exception {
        ArchiveTransfer.Preview stale = inspect(androidFixture(), 3, 0, 0);
        to.add(DAILY, "2000-02-29");
        Map<String, ?> before = target.getAll();
        try {
            ArchiveTransfer.merge(target, stale);
            fail("A changed archive needs a fresh preview");
        } catch (IOException expected) {
            assertEquals(before, target.getAll());
        }
    }

    private static JSONObject json(byte[] data) throws Exception {
        return new JSONObject(new String(data, StandardCharsets.UTF_8));
    }

    private void reject(byte[] data) throws Exception {
        Map<String, ?> before = target.getAll();
        try {
            ArchiveTransfer.preview(target, new ByteArrayInputStream(data));
            fail("Invalid transfer must not reach confirmation");
        } catch (IOException expected) {
            assertEquals(before, target.getAll());
        }
    }

    public void testInvalidEnvelopeOrOneBadRecordRejectsWholeFile() throws Exception {
        byte[] data = androidFixture();
        to.add(DAILY, "2000-02-29");
        reject(Arrays.copyOf(data, data.length / 2));
        reject(json(data).put("version", 99).toString().getBytes(StandardCharsets.UTF_8));
        reject(json(data).put("format", "other").toString().getBytes(StandardCharsets.UTF_8));
        for (Object[] edit : new Object[][]{
                {"day", "2001-02-29"}, {"id", "not-an-id"}, {"text", "different text"},
                {"canceledLines", new JSONArray().put(3)}, {"outcome", "invalid"}, {"role", "bonus"}
        }) {
            JSONObject bad = json(data);
            bad.getJSONArray("receipts").getJSONObject(0).put((String) edit[0], edit[1]);
            reject(bad.toString().getBytes(StandardCharsets.UTF_8));
        }
    }

    public void testByteLimitRejectsOtherwiseValidPaddedArchive() throws Exception {
        byte[] data = androidFixture();
        byte[] tooLarge = Arrays.copyOf(data, ArchiveTransfer.MAX_BYTES + 1);
        Arrays.fill(tooLarge, data.length, tooLarge.length, (byte) ' ');
        reject(tooLarge);
    }

    private byte[] fixture(String name) throws IOException {
        ByteArrayOutputStream input = new ByteArrayOutputStream();
        try (InputStream file = getInstrumentation().getContext().getAssets().open(name)) {
            byte[] buffer = new byte[4096];
            int read;
            while ((read = file.read(buffer)) != -1) input.write(buffer, 0, read);
        }
        return input.toByteArray();
    }

    public void testAndroidArchiveReturnedByIOSKeepsAllRecordsWithoutDuplicates() throws Exception {
        byte[] nativeData = androidFixture();
        byte[] returned = fixture("android-via-ios.json");
        ArchiveTransfer.merge(target, inspect(returned, 3, 0, 0));
        List<ReceiptArchiveRecord> original = from.read(), restored = to.read();
        assertEquals(original.size(), restored.size());
        for (int i = 0; i < original.size(); i++) {
            ReceiptArchiveRecord before = original.get(i), after = restored.get(i);
            assertEquals(before.receipt, after.receipt);
            assertEquals(before.id, after.id);
            assertEquals(before.favorite, after.favorite);
            assertEquals(before.canceledLines, after.canceledLines);
            assertEquals(before.forecastOutcome, after.forecastOutcome);
            assertEquals(before.dailyDay, after.dailyDay);
            if (before.issue == null) {
                assertNull(after.issue);
            } else {
                assertNotNull(after.issue);
                assertEquals(before.issue.day, after.issue.day);
                assertEquals(before.issue.role, after.issue.role);
                assertEquals(before.issue.anomaly, after.issue.anomaly);
            }
        }
        for (String key : new String[]{"anomaly_count_future_receipt", "anomaly_last_date_future_receipt", "anomaly_badge"}) {
            assertEquals(key, source.getAll().get(key), target.getAll().get(key));
        }
        ArchiveTransfer.merge(target, inspect(returned, 0, 3, 0));
        inspect(nativeData, 0, 3, 0);
        assertEquals(3, to.read().size());
    }

    public void testIOSFixturePreservesOriginalPayloadAndIdentity() throws Exception {
        byte[] data = fixture("ios-archive.json");
        ArchiveTransfer.merge(target, inspect(data, 3, 0, 0));
        List<ReceiptArchiveRecord> saved = to.read();
        assertEquals(3, saved.size());
        assertEquals("2026-09-01", saved.get(0).dailyDay);
        assertTrue(saved.get(0).favorite);
        assertEquals(Collections.singleton(6), saved.get(0).canceledLines);
        assertEquals(ForecastOutcome.HIT, saved.get(0).forecastOutcome);
        assertEquals(ReceiptIssue.Role.BONUS, saved.get(1).issue.role);
        assertEquals("2026-09-02", saved.get(1).issue.day);
        assertTrue(ReceiptArchiveRecord.isAnswer(saved.get(2).receipt));
        assertEquals(2, target.getInt("anomaly_count_future_receipt", 0));
        assertEquals("FUTURE_RECEIPT", target.getString("anomaly_badge", ""));
        byte[] exported = ArchiveTransfer.export(target);
        JSONArray original = json(data).getJSONArray("receipts");
        JSONArray returned = json(exported).getJSONArray("receipts");
        for (int i = 0; i < 3; i++) {
            JSONObject old = original.getJSONObject(i), row = returned.getJSONObject(i);
            assertTrue(old.getString("id").equalsIgnoreCase(row.getString("id")));
            for (String key : new String[]{"text", "role", "day", "kind", "language"}) {
                assertEquals(key, old.getString(key), row.getString(key));
            }
            assertEquals(old.getJSONObject("ios").toString(), row.getJSONObject("ios").toString());
        }
        inspect(data, 0, 3, 0);
        emitFixture("IOSFixture", exported);
        // A later edit belongs to the envelope, not the opaque copy of the iOS document.
        to.setFavorite(saved.get(0).receipt, false);
        JSONObject edited = json(ArchiveTransfer.export(target)).getJSONArray("receipts").getJSONObject(0);
        assertFalse(edited.getBoolean("favorite"));
        assertTrue(edited.getString("id").equalsIgnoreCase(original.getJSONObject(0).getString("id")));
        ArchiveTransfer.merge(target, inspect(data, 0, 2, 1));
        assertFalse(to.record(saved.get(0).receipt).favorite);
    }

    // Opt-in interop probe for the two synthetic archives only, never production data.
    private void emitFixture(String tag, byte[] data) {
        if (!(getInstrumentation() instanceof InstrumentationTestRunner)) return;
        InstrumentationTestRunner runner = (InstrumentationTestRunner) getInstrumentation();
        if (runner.getArguments() == null || !"true".equals(runner.getArguments().getString("emitFixture"))) return;
        String encoded = Base64.encodeToString(data, Base64.NO_WRAP);
        int width = 2800, total = (encoded.length() + width - 1) / width;
        for (int i = 0; i < total; i++) {
            Log.i(tag, "chunk " + (i + 1) + "/" + total + ": "
                    + encoded.substring(i * width, Math.min(encoded.length(), (i + 1) * width)));
        }
    }
}

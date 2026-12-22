package com.fiscaloracle.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Keeps the original string-array format readable, with additive per-receipt metadata. */
final class ReceiptArchiveStore {
    static final String HISTORY = "history";
    static final String METADATA = "archive_metadata_v1";
    static final String LAST_DAY = "last_day";
    static final String LAST_RECEIPT = "last_receipt";
    static final String LAST_ANSWER_ID = "last_answer_id";
    static final String LAST_PRINT = "last_print_v1";
    static final String DAILY_DAY = "dailyDay";
    static final String BONUS_DAY = "bonusDay";
    static final String OUTCOME = "forecastOutcome";
    static final String TRANSFER = "transferV1";
    private final SharedPreferences preferences;

    static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences("fiscal_oracle", Context.MODE_PRIVATE);
    }

    static String todayKey() {
        return dayKey(System.currentTimeMillis());
    }

    static String dayKey(long instant) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(new Date(instant));
    }

    static String dailyReceipt(SharedPreferences prefs, String today) {
        return today.equals(prefs.getString(LAST_DAY, "")) ? prefs.getString(LAST_RECEIPT, "") : "";
    }

    String lastPrintedToday(String today) {
        String mark = preferences.getString(LAST_PRINT, "");
        if (mark.startsWith(today + "/")) {
            String id = mark.substring(today.length() + 1);
            try {
                JSONArray archive = new JSONArray(preferences.getString(HISTORY, "[]"));
                for (int i = 0; i < archive.length(); i++) {
                    String receipt = archive.getString(i);
                    if (id.equals(ReceiptArchiveRecord.idFor(receipt))) return receipt;
                }
            } catch (JSONException ignored) {
                // The independent daily slot remains readable even with a damaged archive.
            }
        }
        return dailyReceipt(preferences, today);
    }

    ReceiptArchiveStore(SharedPreferences preferences) {
        this.preferences = preferences;
    }

    List<ReceiptArchiveRecord> read() throws JSONException {
        JSONArray history = new JSONArray(preferences.getString(HISTORY, "[]"));
        JSONObject metadata = metadata();
        List<ReceiptArchiveRecord> result = new ArrayList<>();
        for (int i = 0; i < history.length(); i++) {
            result.add(record(history.getString(i), metadata));
        }
        return result;
    }

    ReceiptArchiveRecord record(String receipt) throws JSONException {
        return record(receipt, metadata());
    }

    void add(String receipt, String dailyKey) throws JSONException, IOException {
        insert(receipt, preferences.edit(), dailyKey);
    }

    void addBonus(String receipt, String day) throws JSONException, IOException {
        // Only the actual bonus-print action can establish this for an anomaly.
        // Never relabel an already known daily when the archive de-duplicates a receipt.
        JSONObject metadata = metadata();
        String id = ReceiptArchiveRecord.idFor(receipt);
        JSONObject state = metadata.has(id) ? metadata.getJSONObject(id) : new JSONObject();
        if (!state.has(DAILY_DAY) && !receipt.equals(preferences.getString(LAST_RECEIPT, ""))) {
            metadata.put(id, state.put(BONUS_DAY, day));
        }
        insert(receipt, preferences.edit().putString(METADATA, metadata.toString()), null);
    }

    void addAnswer(String receipt, String answerId) throws JSONException, IOException {
        // Persist the no-repeat marker and the receipt together without touching the daily slot.
        insert(receipt, preferences.edit().putString(LAST_ANSWER_ID, answerId), null);
    }

    private void insert(String receipt, SharedPreferences.Editor editor, String dailyKey) throws JSONException, IOException {
        // Do not replace a damaged archive with a new one: leave the original recoverable.
        JSONArray previous = new JSONArray(preferences.getString(HISTORY, "[]"));
        if (dailyKey != null) {
            JSONObject metadata = metadata();
            // The last daily slot was the only proof for a pre-upgrade anomaly. Keep
            // that date beside the exact document before rotating the slot.
            String last = preferences.getString(LAST_RECEIPT, "");
            if (!last.isEmpty() && contains(previous, last)) {
                String id = ReceiptArchiveRecord.idFor(last);
                JSONObject saved = metadata.optJSONObject(id);
                String date = ReceiptIssue.valid(preferences.getString(LAST_DAY, ""));
                if (date != null && !metadata.has(id)) {
                    metadata.put(id, new JSONObject().put(DAILY_DAY, date));
                } else if (date != null && saved != null && !saved.has(DAILY_DAY)) {
                    saved.put(DAILY_DAY, date);
                }
            }
            String id = ReceiptArchiveRecord.idFor(receipt);
            JSONObject state = metadata.has(id) ? metadata.getJSONObject(id) : new JSONObject();
            if (!dailyKey.equals(state.optString(DAILY_DAY))) state.remove(OUTCOME);
            state.remove(BONUS_DAY);
            metadata.put(id, state.put(DAILY_DAY, dailyKey));
            editor.putString(LAST_DAY, dailyKey).putString(LAST_RECEIPT, receipt)
                    .putString(METADATA, metadata.toString());
        }
        JSONArray updated = new JSONArray();
        updated.put(receipt);
        for (int i = 0; i < previous.length(); i++) {
            String old = previous.getString(i);
            if (!old.equals(receipt)) {
                updated.put(old);
            }
        }
        // Only local printing changes the roll. Imports and archive previews never take its place.
        if (dailyKey == null) editor.putString(LAST_PRINT, todayKey() + "/" + ReceiptArchiveRecord.idFor(receipt));
        else editor.remove(LAST_PRINT);
        persist(editor.putString(HISTORY, updated.toString()));
    }

    private static boolean contains(JSONArray history, String receipt) throws JSONException {
        for (int i = 0; i < history.length(); i++) if (receipt.equals(history.getString(i))) return true;
        return false;
    }

    boolean setForecastOutcome(String receipt, ForecastOutcome outcome) throws JSONException, IOException {
        // Re-check membership and the local date when the user commits a choice,
        // even if a picker was left open across midnight or a time zone change.
        if (!contains(new JSONArray(preferences.getString(HISTORY, "[]")), receipt)) return false;
        JSONObject metadata = metadata();
        ReceiptArchiveRecord current = record(receipt, metadata);
        if (!current.canMark(todayKey())) return false;
        JSONObject state = metadata.optJSONObject(current.id);
        if (state == null) state = new JSONObject();
        if (outcome == null) state.remove(OUTCOME);
        else state.put(OUTCOME, outcome.key);
        if (state.length() == 0) metadata.remove(current.id);
        else metadata.put(current.id, state);
        persist(preferences.edit().putString(METADATA, metadata.toString()));
        return true;
    }

    void setFavorite(String receipt, boolean favorite) throws JSONException, IOException {
        JSONObject metadata = metadata();
        String id = ReceiptArchiveRecord.idFor(receipt);
        JSONObject state = metadata.optJSONObject(id);
        if (state == null) state = new JSONObject();
        state.put("favorite", favorite);
        metadata.put(id, state);
        persist(preferences.edit().putString(METADATA, metadata.toString()));
    }

    boolean cancel(String receipt, int lineIndex) throws JSONException, IOException {
        JSONObject metadata = metadata();
        ReceiptArchiveRecord previous = record(receipt, metadata);
        Set<Integer> indexes = new HashSet<>(previous.canceledLines);
        if (!indexes.add(lineIndex)) return false;
        ReceiptArchiveRecord updated = new ReceiptArchiveRecord(receipt, previous.favorite, indexes);
        if (!updated.canceledLines.contains(lineIndex)) return false;
        JSONObject state = metadata.optJSONObject(previous.id);
        if (state == null) state = new JSONObject();
        JSONArray values = new JSONArray();
        List<Integer> sorted = new ArrayList<>(updated.canceledLines);
        Collections.sort(sorted);
        for (int index : sorted) values.put(index);
        state.put("canceledLines", values);
        metadata.put(previous.id, state);
        persist(preferences.edit().putString(METADATA, metadata.toString()));
        return true;
    }

    private JSONObject metadata() throws JSONException {
        return new JSONObject(preferences.getString(METADATA, "{}"));
    }

    private ReceiptArchiveRecord record(String receipt, JSONObject metadata) throws JSONException {
        return record(receipt, metadata, preferences.getString(LAST_RECEIPT, ""), preferences.getString(LAST_DAY, ""));
    }

    static ReceiptArchiveRecord record(String receipt, JSONObject metadata, String lastReceipt, String lastDay)
            throws JSONException {
        String id = ReceiptArchiveRecord.idFor(receipt);
        JSONObject state = metadata.optJSONObject(id);
        String recordedDay = null;
        if (state == null && metadata.has(id)) recordedDay = ""; // Malformed metadata is not legacy.
        else if (state != null && state.has(DAILY_DAY)) recordedDay = state.optString(DAILY_DAY, "");
        else if (receipt.equals(lastReceipt)) recordedDay = lastDay;
        Set<Integer> canceled = new HashSet<>();
        if (state != null) {
            JSONArray lines = state.optJSONArray("canceledLines");
            if (lines != null) {
                for (int i = 0; i < lines.length(); i++) canceled.add(lines.getInt(i));
            }
        }
        ForecastOutcome outcome = state == null ? null : ForecastOutcome.fromKey(state.optString(OUTCOME));
        String bonusDay = state != null && state.has(BONUS_DAY) ? state.optString(BONUS_DAY, "") : null;
        JSONObject transfer = state == null ? null : state.optJSONObject(TRANSFER);
        ReceiptIssue issue = transfer == null
                ? ReceiptIssue.resolve(receipt.split("\n", -1), recordedDay, bonusDay)
                : ReceiptIssue.imported(transfer.optString("role"), transfer.optString("day"),
                        !"regular".equals(transfer.optString("kind")));
        return new ReceiptArchiveRecord(receipt, state != null && state.optBoolean("favorite"), canceled,
                issue, outcome);
    }

    private void persist(SharedPreferences.Editor editor) throws IOException {
        if (!editor.commit()) throw new IOException("Archive could not be saved");
    }
}

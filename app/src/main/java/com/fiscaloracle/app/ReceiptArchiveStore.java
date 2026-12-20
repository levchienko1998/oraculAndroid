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
        // Do not replace a damaged archive with a new one: leave the original recoverable.
        JSONArray previous = new JSONArray(preferences.getString(HISTORY, "[]"));
        JSONArray updated = new JSONArray();
        updated.put(receipt);
        for (int i = 0; i < previous.length(); i++) {
            String old = previous.getString(i);
            if (!old.equals(receipt)) {
                updated.put(old);
            }
        }
        SharedPreferences.Editor editor = preferences.edit().putString(HISTORY, updated.toString());
        if (dailyKey != null) {
            editor.putString(LAST_DAY, dailyKey).putString(LAST_RECEIPT, receipt);
        }
        persist(editor);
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
        JSONObject state = metadata.optJSONObject(ReceiptArchiveRecord.idFor(receipt));
        Set<Integer> canceled = new HashSet<>();
        if (state != null) {
            JSONArray lines = state.optJSONArray("canceledLines");
            if (lines != null) {
                for (int i = 0; i < lines.length(); i++) canceled.add(lines.getInt(i));
            }
        }
        return new ReceiptArchiveRecord(receipt, state != null && state.optBoolean("favorite"), canceled);
    }

    private void persist(SharedPreferences.Editor editor) throws IOException {
        if (!editor.commit()) throw new IOException("Archive could not be saved");
    }
}

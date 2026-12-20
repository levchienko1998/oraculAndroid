package com.fiscaloracle.app;

import android.content.SharedPreferences;

import com.fiscaloracle.app.TransferReceipt.Kind;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import static com.fiscaloracle.app.ArchiveJson.invalid;
import static com.fiscaloracle.app.ArchiveJson.string;

/** Local-only archive interchange. Parsing and preview never write to preferences. */
final class ArchiveTransfer {
    static final int MAX_BYTES = 10 * 1024 * 1024;
    static final int MAX_RECEIPTS = 10_000;
    private static final int MAX_COUNT = 1_000_000_000;
    private static final String FORMAT = "fiscal-oracle-archive";
    private static final String BADGE = "anomaly_badge";
    private static final String TOTAL = "rare_receipt_count";
    private static final String MIGRATED = "anomaly_collection_checked_v2";

    private ArchiveTransfer() {}

    static final class UnsupportedVersion extends IOException {
        UnsupportedVersion() { super("Unsupported archive version"); }
    }

    static final class Preview {
        final int added;
        final int duplicates;
        final int conflicts;
        private final Map<String, Object> original;
        private final Map<String, Object> changes;

        private Preview(int added, int duplicates, int conflicts,
                        Map<String, Object> original, Map<String, Object> changes) {
            this.added = added;
            this.duplicates = duplicates;
            this.conflicts = conflicts;
            this.original = original;
            this.changes = changes;
        }
    }

    static byte[] export(SharedPreferences prefs) throws IOException {
        try {
            Local local = new Local(snapshot(prefs));
            if (local.byText.size() > MAX_RECEIPTS) throw invalid();
            JSONArray receipts = new JSONArray();
            for (TransferReceipt receipt : local.byText.values()) receipts.put(receipt.portable());
            JSONObject anomalies = new JSONObject();
            for (Kind kind : local.collection.keySet()) {
                Discovery discovery = local.collection.get(kind);
                anomalies.put(kind.key, new JSONObject().put("count", discovery.count)
                        .put("lastDate", discovery.lastDate));
            }
            JSONObject root = new JSONObject().put("format", FORMAT).put("version", 1)
                    .put("receipts", receipts).put("anomalies", anomalies);
            if (local.badge != null) root.put("badge", local.badge.key);
            byte[] data = root.toString().getBytes(StandardCharsets.UTF_8);
            if (data.length > MAX_BYTES) throw invalid();
            return data;
        } catch (JSONException | RuntimeException error) {
            throw new IOException("Could not read local archive", error);
        }
    }

    static Preview preview(SharedPreferences prefs, InputStream input) throws IOException {
        try {
            JSONObject root = ArchiveJson.read(input);
            if (!FORMAT.equals(string(root, "format"))) throw invalid();
            if (ArchiveJson.integer(root.opt("version"), Integer.MAX_VALUE) != 1) throw new UnsupportedVersion();
            JSONArray receipts = root.getJSONArray("receipts");
            if (receipts.length() > MAX_RECEIPTS) throw invalid();
            Local local = new Local(snapshot(prefs));
            int added = 0, duplicates = 0, conflicts = 0;
            for (int i = 0; i < receipts.length(); i++) {
                TransferReceipt receipt = new TransferReceipt(receipts.getJSONObject(i));
                TransferReceipt existing = local.byId.get(receipt.id.toLowerCase(Locale.ROOT));
                if (existing == null) existing = local.byText.get(receipt.text);
                if (existing != null) {
                    if (receipt.sameContent(existing)) duplicates++;
                    else conflicts++;
                    continue;
                }
                local.index(receipt);
                local.history.put(receipt.text);
                local.metadata.put(ReceiptArchiveRecord.idFor(receipt.text), receipt.metadata());
                added++;
            }
            local.mergeCollection(root);
            return new Preview(added, duplicates, conflicts, local.original, local.changes(added));
        } catch (JSONException | RuntimeException error) {
            throw new IOException("Could not inspect archive", error);
        }
    }

    // A preview is a plan for one exact archive snapshot, never a command to re-read an external URI.
    static synchronized void merge(SharedPreferences prefs, Preview preview) throws IOException {
        if (!snapshot(prefs).equals(preview.original)) throw new IOException("Archive changed during preview");
        if (preview.changes.isEmpty()) return;
        SharedPreferences.Editor editor = prefs.edit();
        for (String key : preview.changes.keySet()) put(editor, key, preview.changes.get(key));
        if (!editor.commit()) {
            // SharedPreferences updates the in-memory copy even if the disk write fails.
            SharedPreferences.Editor restore = prefs.edit();
            for (String key : preview.changes.keySet()) put(restore, key, preview.original.get(key));
            if (!restore.commit()) throw new IOException("Failed to persist the previous archive after a write error");
            throw new IOException("Failed to save archive");
        }
    }

    private static void put(SharedPreferences.Editor editor, String key, Object value) {
        if (value == null) editor.remove(key);
        else if (value instanceof Integer) editor.putInt(key, (Integer) value);
        else if (value instanceof Boolean) editor.putBoolean(key, (Boolean) value);
        else editor.putString(key, (String) value);
    }

    private static Map<String, Object> snapshot(SharedPreferences prefs) {
        Map<String, ?> all = prefs.getAll();
        Map<String, Object> selected = new HashMap<>();
        for (String key : new String[]{ReceiptArchiveStore.HISTORY, ReceiptArchiveStore.METADATA,
                ReceiptArchiveStore.LAST_RECEIPT, ReceiptArchiveStore.LAST_DAY, BADGE, TOTAL, MIGRATED}) {
            if (all.containsKey(key)) selected.put(key, all.get(key));
        }
        for (Kind kind : Kind.values()) {
            if (kind == Kind.REGULAR) continue;
            if (all.containsKey(kind.countKey())) selected.put(kind.countKey(), all.get(kind.countKey()));
            if (all.containsKey(kind.dateKey())) selected.put(kind.dateKey(), all.get(kind.dateKey()));
        }
        return selected;
    }

    private static final class Discovery {
        final int count;
        final String lastDate;

        Discovery(int count, String lastDate) throws IOException {
            if (count <= 0 || count > MAX_COUNT || lastDate.length() > 128) throw invalid();
            this.count = count;
            this.lastDate = lastDate;
        }
    }

    private static final class Local {
        final Map<String, Object> original;
        final JSONArray history;
        final JSONObject metadata;
        final Map<String, TransferReceipt> byId = new HashMap<>();
        final Map<String, TransferReceipt> byText = new LinkedHashMap<>();
        final EnumMap<Kind, Discovery> collection = new EnumMap<>(Kind.class);
        final EnumMap<Kind, Integer> archived = new EnumMap<>(Kind.class);
        Kind badge;

        Local(Map<String, Object> original) throws JSONException, IOException {
            this.original = original;
            history = original.containsKey(ReceiptArchiveStore.HISTORY)
                    ? new JSONArray(value(ReceiptArchiveStore.HISTORY)) : new JSONArray();
            metadata = original.containsKey(ReceiptArchiveStore.METADATA)
                    ? new JSONObject(value(ReceiptArchiveStore.METADATA)) : new JSONObject();
            for (int i = 0; i < history.length(); i++) {
                if (!(history.get(i) instanceof String)) throw invalid();
                String raw = history.getString(i);
                if (byText.containsKey(raw)) continue;
                ReceiptArchiveRecord record = ReceiptArchiveStore.record(raw, metadata,
                        value(ReceiptArchiveStore.LAST_RECEIPT), value(ReceiptArchiveStore.LAST_DAY));
                JSONObject state = metadata.has(record.id) ? metadata.getJSONObject(record.id) : null;
                index(TransferReceipt.local(record, state));
            }
            for (Kind kind : Kind.values()) {
                if (kind == Kind.REGULAR) continue;
                int count = Math.max(count(kind.countKey()), archivedCount(kind));
                if (count > 0) collection.put(kind, new Discovery(count, value(kind.dateKey())));
                if (count > 0 && kind.name().equals(value(BADGE))) badge = kind;
            }
        }

        private String value(String key) { return original.containsKey(key) ? (String) original.get(key) : ""; }
        private int count(String key) { return original.containsKey(key) ? (Integer) original.get(key) : 0; }
        private int archivedCount(Kind kind) { return archived.containsKey(kind) ? archived.get(kind) : 0; }

        void index(TransferReceipt receipt) throws IOException {
            if (byId.put(receipt.id.toLowerCase(Locale.ROOT), receipt) != null) throw invalid();
            byText.put(receipt.text, receipt);
            if (receipt.kind != Kind.REGULAR) archived.put(receipt.kind, archivedCount(receipt.kind) + 1);
        }

        void mergeCollection(JSONObject root) throws IOException, JSONException {
            JSONObject incoming = root.getJSONObject("anomalies");
            for (Iterator<String> keys = incoming.keys(); keys.hasNext();) {
                Kind kind = Kind.parse(keys.next());
                if (kind == Kind.REGULAR) throw invalid();
                JSONObject entry = incoming.getJSONObject(kind.key);
                Discovery file = new Discovery(ArchiveJson.integer(entry.opt("count"), MAX_COUNT),
                        string(entry, "lastDate"));
                Discovery current = collection.get(kind);
                if (current == null) collection.put(kind, file);
                else {
                    boolean preferFile = current.lastDate.isEmpty() || file.count > current.count;
                    collection.put(kind, new Discovery(Math.max(current.count, file.count),
                            preferFile && !file.lastDate.isEmpty() ? file.lastDate : current.lastDate));
                }
            }
            // Do not add counters together: two exports may describe the very same discoveries.
            for (Kind kind : archived.keySet()) {
                Discovery saved = collection.get(kind);
                if (saved == null || saved.count < archivedCount(kind)) {
                    collection.put(kind, new Discovery(archivedCount(kind), saved == null ? "" : saved.lastDate));
                }
            }
            if (root.has("badge")) {
                Kind imported = Kind.parse(string(root, "badge"));
                if (!incoming.has(imported.key)) throw invalid();
                if (badge == null) badge = imported;
            }
        }

        Map<String, Object> changes(int added) {
            Map<String, Object> changes = new HashMap<>();
            if (added > 0) {
                changes.put(ReceiptArchiveStore.HISTORY, history.toString());
                changes.put(ReceiptArchiveStore.METADATA, metadata.toString());
            }
            long total = 0;
            for (Kind kind : collection.keySet()) {
                Discovery discovery = collection.get(kind);
                total += discovery.count;
                if (count(kind.countKey()) != discovery.count) changes.put(kind.countKey(), discovery.count);
                if (!discovery.lastDate.equals(value(kind.dateKey()))) changes.put(kind.dateKey(), discovery.lastDate);
            }
            if (total > count(TOTAL)) changes.put(TOTAL, (int) Math.min(total, Integer.MAX_VALUE));
            if (badge != null && !badge.name().equals(value(BADGE))) changes.put(BADGE, badge.name());
            if (!collection.isEmpty() && !Boolean.TRUE.equals(original.get(MIGRATED))) changes.put(MIGRATED, true);
            return changes;
        }
    }
}

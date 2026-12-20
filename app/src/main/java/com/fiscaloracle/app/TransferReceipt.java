package com.fiscaloracle.app;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.BreakIterator;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

import static com.fiscaloracle.app.ArchiveJson.invalid;
import static com.fiscaloracle.app.ArchiveJson.optional;
import static com.fiscaloracle.app.ArchiveJson.string;

/** The immutable portable identity and paper are separate from editable archive flags. */
final class TransferReceipt {
    enum Kind {
        REGULAR("regular", "", ""),
        PAYMENT_DECLINED("paymentDeclined", "ОТКЛОНЕНО", "ОПЛАТА ОТКЛОНЕНА"),
        FATE_REFUND("fateRefund", "ВОЗВРАТ", "ВОЗВРАТ СУДЬБЫ"),
        FUTURE_RECEIPT("future", "БУДУЩЕЕ", "ЧЕК ИЗ БУДУЩЕГО"),
        SERVICE_DOCUMENT("serviceDocument", "АКТ", "СЛУЖЕБНЫЙ ДОКУМЕНТ"),
        NOT_FOR_YOU("classified", "НЕ ДЛЯ ВАС", "ДОКУМЕНТ НЕ ДЛЯ ВАС");

        final String key;
        private final String type;
        private final String title;

        Kind(String key, String type, String title) {
            this.key = key;
            this.type = type;
            this.title = title;
        }

        String countKey() { return "anomaly_count_" + name().toLowerCase(Locale.ROOT); }
        String dateKey() { return "anomaly_last_date_" + name().toLowerCase(Locale.ROOT); }

        static Kind parse(String key) throws IOException {
            for (Kind kind : values()) if (kind.key.equals(key)) return kind;
            throw invalid();
        }

        static Kind paper(ReceiptIssue.Header header, String text) {
            for (Kind kind : values()) {
                if (kind == REGULAR) continue;
                if (header != null ? header.is(kind.type) : AppLanguage.contains(text, kind.title)) return kind;
            }
            return REGULAR;
        }
    }

    private static final Pattern UUID = Pattern.compile(
            "(?i)[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
    final String id;
    final String text;
    final Kind kind;
    private final String language;
    private final String role;
    private final String day;
    private final boolean favorite;
    private final Set<Integer> canceled = new TreeSet<>();
    private final String outcome;
    private final JSONObject ios;

    TransferReceipt(JSONObject row) throws IOException, JSONException {
        id = string(row, "id");
        text = string(row, "text");
        language = optional(row, "language");
        role = string(row, "role");
        kind = Kind.parse(string(row, "kind"));
        day = optional(row, "day");
        outcome = optional(row, "outcome");
        if (text.trim().isEmpty() || text.getBytes(StandardCharsets.UTF_8).length > 65536
                || text.indexOf('\0') >= 0) throw invalid();
        String[] lines = text.split("\n", -1);
        if (lines.length > 256) throw invalid();
        if (language != null && !language.equals("uk") && !language.equals("ru") && !language.equals("en")) {
            throw invalid();
        }
        if (!role.equals("daily") && !role.equals("bonus") && !role.equals("answer")
                && !role.equals("unknown")) throw invalid();
        if (role.equals("answer") && kind != Kind.REGULAR) throw invalid();
        if (day != null && ReceiptIssue.valid(day) == null) throw invalid();
        if (outcome != null && (!role.equals("daily") || day == null || ForecastOutcome.fromKey(outcome) == null)) {
            throw invalid();
        }
        if (!(row.opt("favorite") instanceof Boolean)) throw invalid();
        favorite = row.getBoolean("favorite");
        JSONArray indexes = row.getJSONArray("canceledLines");
        if (indexes.length() > lines.length) throw invalid();
        for (int i = 0; i < indexes.length(); i++) {
            int index = ArchiveJson.integer(indexes.get(i), lines.length - 1);
            if (!lines[index].trim().startsWith("1 x ") || !canceled.add(index)) throw invalid();
        }
        if (UUID.matcher(id).matches()) {
            ios = row.getJSONObject("ios");
            validateIOS();
        } else {
            if (row.has("ios") || !ReceiptArchiveRecord.idFor(text).equalsIgnoreCase(id)) throw invalid();
            ios = null;
        }
    }

    private void validateIOS() throws IOException, JSONException {
        if (day == null || role.equals("unknown") || ios.has("androidOriginal") || ios.has("transferredDay")
                || !id.equalsIgnoreCase(string(ios, "id")) || !kind.key.equals(string(ios, "kind"))
                || !(ios.opt("createdAt") instanceof Number) || !(ios.opt("isDaily") instanceof Boolean)
                || ios.getBoolean("isDaily") != role.equals("daily")) throw invalid();
        double unixSeconds = ios.getDouble("createdAt") + 978307200d;
        if (unixSeconds < -62135596800d || unixSeconds >= 253402300800d) throw invalid();
        boolean answer = optional(ios, "registerAnswerID") != null;
        if (answer != role.equals("answer")) throw invalid();
        String code = optional(ios, "language");
        AppLanguage ui = AppLanguage.RUSSIAN; // Same fallback as pre-localization iOS receipts.
        if (code == null) {
            if (language != null) throw invalid();
        } else {
            if ("english".equals(code)) ui = AppLanguage.ENGLISH;
            else if ("ukrainian".equals(code)) ui = AppLanguage.UKRAINIAN;
            else if (!"russian".equals(code)) throw invalid();
            if (!ui.code.equals(language)) throw invalid();
        }

        // Compare both representations before admitting either. Never replace the original
        // iOS ID, timestamp, line IDs or imprint with fields derived from the visible paper.
        JSONObject store = ios.has("storeImprint") ? ios.getJSONObject("storeImprint") : null;
        if (store != null) string(store, "storeKey");
        String type = answer ? "ОТВЕТ" : kind != Kind.REGULAR ? kind.type
                : role.equals("daily") ? "ДЕНЬ" : "БОНУС";
        StringBuilder paper = new StringBuilder();
        paper.append(store == null ? ui.text("ООО \"Случайность и Партнеры\"") : string(store, "title"))
                .append('\n').append(string(ios, "shop"))
                .append('\n').append(ui.text("Кассир: ")).append(string(ios, "cashier"))
                .append('\n').append(ui.text("ЧЕК N ")).append(string(ios, "number")).append(" / ").append(ui.text(type))
                .append('\n').append(ui.text("Дата: ")).append(string(ios, "dateText"))
                .append("\n------------------------------\n");
        JSONArray items = ios.getJSONArray("items");
        JSONArray notices = ios.getJSONArray("notices");
        if (items.length() > 256 || notices.length() > 256) throw invalid();
        for (int line : canceled) if (line < 6 || line >= 6 + items.length()) throw invalid();
        Set<String> itemIds = new HashSet<>();
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.getJSONObject(i);
            String key = string(item, "id");
            if (!UUID.matcher(key).matches() || !itemIds.add(key.toLowerCase(Locale.ROOT))) throw invalid();
            string(item, "canonicalName");
            String name = string(item, "displayName");
            String price = string(item, "price");
            if (!answer) appendIOSItem(paper, name, price);
        }
        if (!answer) paper.append("------------------------------\n");
        for (int i = 0; i < notices.length(); i++) {
            if (!(notices.get(i) instanceof String)) throw invalid();
            if (!answer) paper.append(notices.getString(i)).append('\n');
        }
        String total = string(ios, "total");
        String payment = optional(ios, "payment");
        if (!answer) {
            paper.append(ui.text("ИТОГО: ")).append(total).append('\n');
            if (payment != null) {
                String label = ui == AppLanguage.ENGLISH ? "PAYMENT: " : "ОПЛАТА: ";
                paper.append(label).append(payment).append('\n');
            }
            paper.append('\n');
        }
        paper.append(ui.text(answer ? "ОТВЕТ:" : "ПРЕДСКАЗАНИЕ:")).append('\n')
                .append(string(ios, "prediction")).append("\n\n").append(string(ios, "footer"));
        if (store != null) {
            paper.append('\n').append(string(store, "stamp")).append('\n').append(string(store, "farewell"));
        }
        if (!text.contentEquals(paper)) throw invalid();
    }

    private static void appendIOSItem(StringBuilder paper, String name, String price) {
        // Swift's String.prefix and count work in characters, not UTF-16 code units.
        BreakIterator characters = BreakIterator.getCharacterInstance(Locale.ROOT);
        characters.setText(name);
        int length = 0;
        int end = characters.first();
        while (length < 25) {
            int next = characters.next();
            if (next == BreakIterator.DONE) break;
            end = next;
            length++;
        }
        paper.append("1 x ").append(name, 0, end);
        for (int i = length; i < 26; i++) paper.append(' ');
        paper.append(price).append('\n');
    }

    static TransferReceipt local(ReceiptArchiveRecord record, JSONObject state) throws IOException, JSONException {
        JSONObject row;
        if (state != null && state.has(ReceiptArchiveStore.TRANSFER)) {
            // Copy only the immutable envelope. The local flags are always authoritative.
            JSONObject stored = state.getJSONObject(ReceiptArchiveStore.TRANSFER);
            row = new JSONObject(stored, new String[]{"id", "language", "role", "kind", "day", "ios"});
        } else {
            String[] lines = record.receipt.split("\n", -1);
            ReceiptIssue.Header header = ReceiptIssue.header(lines);
            Kind kind = Kind.paper(header, record.receipt);
            ReceiptIssue issue = record.issue;
            String role = "unknown";
            String day = issue == null ? null : issue.day;
            if (issue != null && issue.role == ReceiptIssue.Role.DAILY) role = "daily";
            else if (issue != null && issue.role == ReceiptIssue.Role.BONUS) role = "bonus";
            else if (header != null && header.is("ОТВЕТ")) {
                role = "answer";
                day = ReceiptIssue.printedDay(lines, header);
            } else if (header != null && header.is("ДЕНЬ")) role = "daily";
            else if (header != null && header.is("БОНУС")) role = "bonus";
            row = new JSONObject().put("id", record.id).put("kind", kind.key).put("role", role).put("day", day);
            if (header != null) row.put("language", header.language.code);
        }
        return new TransferReceipt(row.put("text", record.receipt).put("favorite", record.favorite)
                .put("canceledLines", new JSONArray(record.canceledLines))
                .put("outcome", record.forecastOutcome == null ? null : record.forecastOutcome.key));
    }

    boolean sameContent(TransferReceipt other) {
        return text.equals(other.text) && kind == other.kind && role.equals(other.role)
                && Objects.equals(language, other.language) && Objects.equals(day, other.day)
                && favorite == other.favorite && canceled.equals(other.canceled)
                && Objects.equals(outcome, other.outcome);
    }

    private JSONObject identity() throws JSONException {
        return new JSONObject().put("id", id).put("language", language).put("role", role)
                .put("kind", kind.key).put("day", day).put("ios", ios);
    }

    JSONObject portable() throws JSONException {
        return identity().put("text", text).put("favorite", favorite)
                .put("canceledLines", new JSONArray(canceled)).put("outcome", outcome);
    }

    JSONObject metadata() throws JSONException {
        JSONObject state = new JSONObject().put(ReceiptArchiveStore.TRANSFER, identity())
                .put("favorite", favorite).put("canceledLines", new JSONArray(canceled))
                .put(ReceiptArchiveStore.OUTCOME, outcome);
        if (role.equals("daily")) state.put(ReceiptArchiveStore.DAILY_DAY, day);
        if (role.equals("bonus")) state.put(ReceiptArchiveStore.BONUS_DAY, day);
        return state;
    }
}

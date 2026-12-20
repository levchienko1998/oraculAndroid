package com.fiscaloracle.app;

import android.util.JsonReader;
import android.util.JsonToken;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Android's JSONObject(String) accepts non-JSON syntax and trailing input. Use a
 * bounded strict reader for picked files, including the nested iOS document. */
final class ArchiveJson {
    private final JsonReader reader;
    private int remainingValues = 500_000;

    private ArchiveJson(InputStream stream) {
        InputStream limited = new FilterInputStream(stream) {
            int remaining = ArchiveTransfer.MAX_BYTES;

            @Override public int read(byte[] bytes, int offset, int count) throws IOException {
                int read = super.read(bytes, offset, Math.min(count, remaining + 1));
                if (read > 0 && (remaining -= read) < 0) throw invalid();
                return read;
            }

            @Override public int read() throws IOException {
                int value = super.read();
                if (value >= 0 && --remaining < 0) throw invalid();
                return value;
            }
        };
        // A reporting decoder rejects malformed bytes instead of changing an archived document.
        reader = new JsonReader(new InputStreamReader(limited, StandardCharsets.UTF_8.newDecoder()));
        reader.setLenient(false);
    }

    static JSONObject read(InputStream stream) throws IOException, JSONException {
        ArchiveJson parser = new ArchiveJson(stream);
        Object root = parser.value(0);
        if (!(root instanceof JSONObject) || parser.reader.peek() != JsonToken.END_DOCUMENT) throw invalid();
        return (JSONObject) root;
    }

    private Object value(int depth) throws IOException, JSONException {
        if (depth > 12 || --remainingValues < 0) throw invalid();
        switch (reader.peek()) {
            case BEGIN_OBJECT:
                reader.beginObject();
                JSONObject object = new JSONObject();
                while (reader.hasNext()) {
                    String key = reader.nextName();
                    if (object.length() >= 64 || key.length() > 128 || object.has(key)) throw invalid();
                    object.put(key, value(depth + 1));
                }
                reader.endObject();
                return object;
            case BEGIN_ARRAY:
                reader.beginArray();
                JSONArray array = new JSONArray();
                while (reader.hasNext()) {
                    if (array.length() >= ArchiveTransfer.MAX_RECEIPTS) throw invalid();
                    array.put(value(depth + 1));
                }
                reader.endArray();
                return array;
            case STRING:
                String string = reader.nextString();
                if (string.length() > 65536 || !StandardCharsets.UTF_8.newEncoder().canEncode(string)) throw invalid();
                return string;
            case BOOLEAN: return reader.nextBoolean();
            case NUMBER:
                String number = reader.nextString();
                if (number.length() > 64) throw invalid();
                if (number.indexOf('.') < 0 && number.indexOf('e') < 0 && number.indexOf('E') < 0) {
                    return Long.parseLong(number);
                }
                double decimal = Double.parseDouble(number);
                if (Double.isNaN(decimal) || Double.isInfinite(decimal)) throw invalid();
                return decimal;
            case NULL:
                reader.nextNull();
                return JSONObject.NULL;
            default: throw invalid();
        }
    }

    static IOException invalid() { return new IOException("Invalid archive"); }

    static String string(JSONObject object, String name) throws IOException {
        Object value = object.opt(name);
        if (!(value instanceof String)) throw invalid();
        return (String) value;
    }

    static String optional(JSONObject object, String name) throws IOException {
        return object.has(name) ? string(object, name) : null;
    }

    static int integer(Object value, int max) throws IOException {
        if (!(value instanceof Integer || value instanceof Long)) throw invalid();
        long number = ((Number) value).longValue();
        if (number < 0 || number > max) throw invalid();
        return (int) number;
    }
}

package com.fiscaloracle.app;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.test.ActivityInstrumentationTestCase2;
import android.test.UiThreadTest;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Scanner;
import java.util.Set;
import java.util.regex.Pattern;

/** Real localized answer pools, isolated preferences, no external sharing or launcher changes. */
@SuppressWarnings("deprecation")
public class AskRegisterTest extends ActivityInstrumentationTestCase2<MainActivity> {
    private MainActivity activity;
    private SharedPreferences prefs;
    private ReceiptArchiveStore store;

    public AskRegisterTest() { super(MainActivity.class); }

    @Override protected void setUp() throws Exception {
        super.setUp();
        activity = getActivity();
        prefs = activity.getSharedPreferences("ask-register-" + getName(), Context.MODE_PRIVATE);
        prefs.edit().clear().putString("print_speed", "instant").putBoolean("vibration_enabled", false).commit();
        store = new ReceiptArchiveStore(prefs);
        getInstrumentation().runOnMainSync(() -> {
            try {
                field(activity, "prefs").set(activity, prefs);
                field(activity, "archiveStore").set(activity, store);
            } catch (ReflectiveOperationException error) { throw new AssertionError(error); }
        });
    }

    @Override protected void tearDown() throws Exception {
        SharedPreferences saved = prefs;
        try { super.tearDown(); }
        finally { if (saved != null) saved.edit().clear().commit(); }
    }

    public void testAnswerAssetsHaveMatchingIdsVerdictsAndGentleFlags() throws Exception {
        Map<String, String> reference = null;
        for (AppLanguage language : AppLanguage.values()) {
            JSONArray entries = assets(language);
            assertEquals(24, entries.length());
            Map<String, String> schema = new HashMap<>();
            Set<String> texts = new HashSet<>();
            for (int i = 0; i < entries.length(); i++) {
                JSONObject row = entries.getJSONObject(i);
                String id = row.getString("id").trim(), text = row.getString("text").trim();
                assertFalse(id.isEmpty() || text.isEmpty());
                assertTrue(texts.add(text));
                assertTrue(row.get("gentle") instanceof Boolean);
                String kind = row.getString("verdict") + ":" + row.getBoolean("gentle");
                assertNull("Duplicate ID " + id, schema.put(id, kind));
            }
            assertEquals(new HashSet<>(Arrays.asList("yes:true", "yes:false", "no:true",
                    "no:false", "later:true", "later:false")), new HashSet<>(schema.values()));
            if (reference == null) reference = schema;
            else assertEquals(reference, schema);
        }
    }

    public void testCancelDoesNothingAndConfirmationPrintsOneShareableAnswer() throws Exception {
        Button ask = (Button) get(activity, "askButton");
        getInstrumentation().runOnMainSync(ask::performClick);
        AlertDialog prompt = (AlertDialog) get(activity, "askDialog");
        assertNotNull(prompt);
        Button cancel = prompt.getButton(AlertDialog.BUTTON_NEGATIVE);
        getInstrumentation().runOnMainSync(cancel::performClick);
        getInstrumentation().waitForIdleSync();
        assertTrue(store.read().isEmpty());
        assertFalse(prefs.contains(ReceiptArchiveStore.LAST_ANSWER_ID));

        getInstrumentation().runOnMainSync(ask::performClick);
        prompt = (AlertDialog) get(activity, "askDialog");
        Button confirm = prompt.getButton(AlertDialog.BUTTON_POSITIVE);
        getInstrumentation().runOnMainSync(confirm::performClick);
        getInstrumentation().waitForIdleSync();
        assertEquals(1, store.read().size());
        ReceiptArchiveRecord record = store.read().get(0);
        assertTrue(ReceiptArchiveRecord.isAnswer(record.receipt));
        assertTrue(prefs.contains(ReceiptArchiveStore.LAST_ANSWER_ID));
        ShareCard card = new ShareCard(record, ReceiptArchiveRecord.prediction(record.receipt),
                0xfffff8e8, 0xff1c1a16, 0xffc53a2b);
        for (boolean story : new boolean[]{false, true}) {
            Bitmap image = ShareCardRenderer.render(card, card.lines.get(0), story);
            assertEquals(1080, image.getWidth());
            assertEquals(story ? 1920 : 1080, image.getHeight());
            image.recycle();
        }
    }

    public void testSupportNeverFallsBackToAnUnguardedOrRepeatedAnswer() throws Exception {
        JSONArray incomplete = new JSONArray().put(new JSONObject().put("id", "only")
                .put("verdict", "no").put("text", "Not gentle.").put("gentle", false));
        Random random = new Random(21);
        for (AppLanguage language : AppLanguage.values()) {
            RegisterAnswers deck = new RegisterAnswers(language, incomplete);
            String previous = "backup-no";
            for (int i = 0; i < 8; i++) {
                RegisterAnswers.Answer answer = deck.pick(random, true, previous);
                assertTrue(answer.gentle);
                assertTrue(answer.id.startsWith("backup-"));
                assertFalse(previous.equals(answer.id));
                previous = answer.id;
            }
        }
    }

    @UiThreadTest public void testLocalizedAnswersAndCardsHaveNoItemsOrRecommendations() throws Exception {
        checkDocument(AppLanguage.UKRAINIAN, "Запитай касу", "ВІДПОВІДЬ", "Це жарт, а не порада.");
        checkDocument(AppLanguage.ENGLISH, "Ask the register", "ANSWER", "Just a joke, not advice.");
        checkDocument(AppLanguage.RUSSIAN, "Спроси кассу", "ОТВЕТ", "Это шутка, а не совет.");
    }

    private void checkDocument(AppLanguage language, String action, String label, String disclaimer)
            throws Exception {
        language(language);
        Button ask = (Button) get(activity, "askButton");
        assertTrue(ask.isEnabled());
        assertTrue(ask.getText().toString().contains("?"));
        assertTrue(ask.getText().toString().contains(action));
        String unlimited = language.text("Без лимита");
        assertTrue(ask.getText().toString().endsWith("\n" + unlimited));
        assertTrue(ask.getContentDescription().toString().contains(unlimited));
        String receipt = print("printAnswer");
        String body = ReceiptArchiveRecord.prediction(receipt);
        assertEquals(language, AppLanguage.forReceipt(receipt));
        assertTrue(receipt, Pattern.compile("(?m)^" + Pattern.quote(language.text("ЧЕК N"))
                + " *[0-9]{4} / " + label + "$").matcher(receipt).find());
        assertTrue(receipt.contains(language.text("Дата:")));
        assertTrue(receipt.contains(label + ":"));
        assertTrue(receipt.contains(disclaimer));
        assertTrue(body, pool(language, false).contains(body));
        assertFalse(receipt.contains("\n1 x "));
        assertFalse((Boolean) get(get(activity, "receiptView"), "receiptExtrasEnabled"));
        assertFalse(((View) get(activity, "cancelButton")).getVisibility() == View.VISIBLE);
        ShareCard card = new ShareCard(store.read().get(0), body, 0, 0, 0);
        assertEquals(1, card.lines.size());
        assertEquals(label, card.lines.get(0).label);
        assertEquals(body, card.lines.get(0).body);
        assertEquals(body + "\n" + disclaimer, card.lines.get(0).shareText());
    }

    @UiThreadTest public void testAnswerBeforeAndAfterDailyAndBonusLeavesWidgetAndCountersAlone()
            throws Exception {
        language(AppLanguage.ENGLISH);
        String prompt = widget();
        print("printAnswer");
        assertFalse(prefs.contains(ReceiptArchiveStore.LAST_DAY));
        assertFalse(prefs.contains(ReceiptArchiveStore.LAST_RECEIPT));
        assertEquals(prompt, widget());
        assertCounts(0, 0, 0);
        String daily = print("printDailyReceipt");
        String forecast = ReceiptArchiveRecord.prediction(daily);
        assertFalse(forecast.isEmpty());
        assertEquals(forecast, widget());
        print("printExtraReceipt");
        int rare = prefs.getInt("rare_receipt_count", 0);
        Object discoveries = invoke("discoveredAnomalyCount", new Class<?>[0]);
        print("printAnswer");
        assertCounts(1, 1, rare);
        assertEquals(discoveries, invoke("discoveredAnomalyCount", new Class<?>[0]));
        assertEquals(forecast, widget());
        Button reopen = (Button) get(activity, "dailyButton");
        assertEquals(View.VISIBLE, reopen.getVisibility());
        assertTrue(reopen.isEnabled());
        reopen.performClick();
        assertEquals(daily, get(activity, "currentReceipt"));
        assertCounts(1, 1, rare);
    }

    @UiThreadTest public void testSupportUsesOnlyGentleAnswersRegardlessOfThemeWithoutImmediateRepeats()
            throws Exception {
        prefs.edit().putBoolean(ReceiptTheme.SUPPORT, true).apply();
        for (AppLanguage language : AppLanguage.values()) {
            language(language);
            Set<String> gentle = pool(language, true);
            String previous = "";
            for (ReceiptTheme theme : ReceiptTheme.values()) {
                prefs.edit().putString(ReceiptTheme.PREFERENCE, theme.key).apply();
                String body = ReceiptArchiveRecord.prediction(print("printAnswer"));
                assertTrue(body, gentle.contains(body));
                assertFalse("Immediate repeat: " + body, previous.equals(body));
                previous = body;
            }
        }
        assertCounts(0, 0, 0);
    }

    @UiThreadTest public void testFavoriteKeepsDocumentAndArchiveTypeAcrossLanguageChanges() throws Exception {
        language(AppLanguage.UKRAINIAN);
        String answer = print("printAnswer");
        String answerId = prefs.getString(ReceiptArchiveStore.LAST_ANSWER_ID, null);
        assertNotNull(answerId);
        invoke("resetPersonalization", new Class<?>[0]);
        assertEquals(answerId, prefs.getString(ReceiptArchiveStore.LAST_ANSWER_ID, null));
        store.setFavorite(answer, true);
        print("printExtraReceipt");
        language(AppLanguage.ENGLISH);
        ReceiptArchiveRecord saved = new ReceiptArchiveStore(prefs).read().get(1);
        assertTrue(saved.matches("відповідь", true, false, false));
        assertEquals(answer, saved.shareText());
        Object history = ((List<?>) invoke("readHistory", new Class<?>[0])).get(1);
        assertEquals("ВІДПОВІДЬ", get(history, "type"));
        assertEquals(ReceiptArchiveRecord.prediction(answer), get(history, "prediction"));
        assertFalse((Boolean) get(history, "rare"));
        invoke("openArchivedReceipt", new Class<?>[]{String.class, Runnable.class},
                saved.receipt, (Runnable) () -> {});
        assertEquals(answer, get(activity, "currentReceipt"));
        assertFalse((Boolean) get(get(activity, "receiptView"), "receiptExtrasEnabled"));
        ShareCard card = new ShareCard(saved, ReceiptArchiveRecord.prediction(saved.receipt), 0, 0, 0);
        assertEquals("ВІДПОВІДЬ", card.lines.get(0).label);
        assertTrue(card.lines.get(0).shareText().contains("Це жарт, а не порада."));
        Map<String, Object> expected = new HashMap<>(prefs.getAll());
        expected.put("share_count", prefs.getInt("share_count", 0) + 1);
        invoke("recordShareAttempt", new Class<?>[]{String.class}, answer);
        assertEquals(expected, prefs.getAll());
    }

    private JSONArray assets(AppLanguage language) throws Exception {
        try (Scanner input = new Scanner(activity.getAssets().open(language.contentPath("ask_register.json")),
                "UTF-8")) {
            return new JSONArray(input.useDelimiter("\\A").next());
        }
    }

    private Set<String> pool(AppLanguage language, boolean gentleOnly) throws Exception {
        List<String> verdicts = Arrays.asList("yes", "no", "later");
        String[] labels = language == AppLanguage.ENGLISH ? new String[]{"YES", "NO", "LATER"}
                : language == AppLanguage.UKRAINIAN ? new String[]{"ТАК", "НІ", "ПІЗНІШЕ"}
                : new String[]{"ДА", "НЕТ", "ПОЗЖЕ"};
        Set<String> bodies = new HashSet<>();
        JSONArray entries = assets(language);
        for (int i = 0; i < entries.length(); i++) {
            JSONObject row = entries.getJSONObject(i);
            if (gentleOnly && !row.getBoolean("gentle")) continue;
            bodies.add(labels[verdicts.indexOf(row.getString("verdict"))] + ". " + row.getString("text"));
        }
        return bodies;
    }

    private void assertCounts(int daily, int bonus, int rare) {
        assertEquals(daily, prefs.getInt("daily_receipt_count", 0));
        assertEquals(bonus, prefs.getInt("extra_receipt_count", 0));
        assertEquals(rare, prefs.getInt("rare_receipt_count", 0));
    }

    private String widget() {
        View view = DailyWidget.views(activity, prefs, ReceiptArchiveStore.todayKey())
                .apply(activity, new FrameLayout(activity));
        return ((TextView) view.findViewById(R.id.widget_prediction)).getText().toString();
    }

    private void language(AppLanguage language) throws Exception {
        invoke("changeLanguage", new Class<?>[]{String.class}, language.code);
    }

    private String print(String name) throws Exception {
        invoke(name, new Class<?>[0]);
        return (String) get(activity, "currentReceipt");
    }

    private Object invoke(String name, Class<?>[] types, Object... args) throws Exception {
        Method method = MainActivity.class.getDeclaredMethod(name, types);
        method.setAccessible(true);
        return method.invoke(activity, args);
    }

    private Field field(Object target, String name) throws NoSuchFieldException {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private Object get(Object target, String name) throws Exception {
        return field(target, name).get(target);
    }
}

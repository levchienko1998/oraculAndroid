package com.fiscaloracle.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.test.ActivityInstrumentationTestCase2;
import android.test.UiThreadTest;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;

/** Locale tests use an isolated archive and never modify the device language. */
@SuppressWarnings("deprecation")
public class LocalizationTest extends ActivityInstrumentationTestCase2<MainActivity> {
    private MainActivity activity;
    private SharedPreferences preferences;
    private ReceiptArchiveStore store;

    public LocalizationTest() { super(MainActivity.class); }

    @Override protected void setUp() throws Exception {
        super.setUp();
        activity = getActivity();
        preferences = activity.getSharedPreferences("localization-tests-" + getName(), Context.MODE_PRIVATE);
        preferences.edit().clear().putString("print_speed", "instant").commit();
        store = new ReceiptArchiveStore(preferences);
        getInstrumentation().runOnMainSync(() -> {
            set("prefs", preferences);
            set("archiveStore", store);
            set("foreground", true);
        });
    }

    @Override protected void tearDown() throws Exception {
        SharedPreferences saved = preferences;
        try { super.tearDown(); }
        finally { if (saved != null) saved.edit().clear().commit(); }
    }

    public void testSystemResolutionAndExplicitPreference() {
        assertEquals(AppLanguage.UKRAINIAN, AppLanguage.resolve("system", "fr-FR", "uk_UA", "en-GB"));
        assertEquals(AppLanguage.ENGLISH, AppLanguage.resolve("system", "en-AU", "uk-UA"));
        assertEquals(AppLanguage.RUSSIAN, AppLanguage.resolve("system", "ru-Cyrl-RU"));
        assertEquals(AppLanguage.ENGLISH, AppLanguage.resolve("system", "de-DE"));
        assertEquals(AppLanguage.ENGLISH, AppLanguage.resolve("system"));
        assertEquals(AppLanguage.UKRAINIAN, AppLanguage.resolve("uk", "en-US"));
        assertEquals(AppLanguage.RUSSIAN, AppLanguage.resolve("ru", "uk-UA"));
        assertFalse(preferences.contains(AppLanguage.PREFERENCE));
        assertNotNull(AppLanguage.selected(preferences));
    }

    public void testEveryFallbackPoolHasEnglishAndUkrainianTranslations() throws Exception {
        for (Field field : MainActivity.class.getDeclaredFields()) {
            if (field.getType() != String[].class) continue;
            field.setAccessible(true);
            for (String value : (String[]) field.get(null)) {
                assertLocalized(AppLanguage.ENGLISH.text(value), AppLanguage.ENGLISH);
                assertLocalized(AppLanguage.UKRAINIAN.text(value), AppLanguage.UKRAINIAN);
                if (field.getName().equals("SERVICE_ACTS") || field.getName().equals("CLASSIFIED_LINES")) {
                    for (AppLanguage language : new AppLanguage[]{AppLanguage.ENGLISH, AppLanguage.UKRAINIAN}) {
                        String item = language.text(value);
                        assertTrue("Truncated receipt item: " + item, item.length() <= 25);
                    }
                }
            }
        }
    }

    @UiThreadTest public void testManualChoicePersistsAndControlsUpdate() throws Exception {
        choose("uk");
        assertEquals("uk", preferences.getString(AppLanguage.PREFERENCE, ""));
        assertEquals(AppLanguage.UKRAINIAN, AppLanguage.selected(preferences));
        assertNotNull(findText(activity.getWindow().getDecorView(), "ФІСКАЛЬНИЙ ОРАКУЛ"));
        choose("en");
        assertNotNull(findText(activity.getWindow().getDecorView(), "FISCAL ORACLE"));
        SharedPreferences reopened = activity.getSharedPreferences("localization-tests-" + getName(), Context.MODE_PRIVATE);
        assertEquals(AppLanguage.ENGLISH, AppLanguage.selected(reopened));
        choose("system");
        assertEquals("system", preferences.getString(AppLanguage.PREFERENCE, ""));
        assertNotNull(findText(activity.getWindow().getDecorView(), AppLanguage.selected(preferences).text("ФИСКАЛЬНЫЙ ОРАКУЛ")));
    }

    @UiThreadTest public void testRegularReceiptsUseSelectedLanguageAndArchiveParser() throws Exception {
        for (AppLanguage language : AppLanguage.values()) {
            choose(language.code);
            String receipt = regular();
            assertEquals(language, AppLanguage.forReceipt(receipt));
            assertTrue(receipt.contains(language.text("ПРЕДСКАЗАНИЕ:")));
            assertTrue(receipt.contains(language.text("ИТОГО:")));
            assertTrue(receipt.contains(language.text("Кассир:")));
            assertLocalized(receipt, language);
            Object parsed = history(receipt);
            assertFalse((Boolean) field(parsed, "rare"));
            assertTrue(((String) field(parsed, "number")).startsWith(language.text("ЧЕК N")));
            assertFalse(((String) field(parsed, "date")).isEmpty());
            String prediction = (String) invoke("extractPredictionText", new Class<?>[]{String.class}, receipt);
            assertFalse(prediction.isEmpty());
            assertTrue(((String) field(parsed, "prediction")).startsWith(prediction.substring(0, Math.min(40, prediction.length()))));
        }
    }

    @UiThreadTest public void testEveryRareKindParsesAndRendersInEnglishAndUkrainian() throws Exception {
        Class<?> type = Class.forName("com.fiscaloracle.app.MainActivity$RareReceiptType");
        Class<?> theme = Class.forName("com.fiscaloracle.app.MainActivity$ContentTheme");
        for (AppLanguage language : new AppLanguage[]{AppLanguage.ENGLISH, AppLanguage.UKRAINIAN}) {
            choose(language.code);
            for (Object kind : type.getEnumConstants()) {
                String receipt = (String) invoke("generateRareReceipt", new Class<?>[]{boolean.class, type, theme}, false, kind, null);
                assertEquals(language, AppLanguage.forReceipt(receipt));
                assertLocalized(receipt, language);
                assertEquals(kind, invoke("detectRareReceiptType", new Class<?>[]{String.class}, receipt));
                assertTrue((Boolean) field(history(receipt), "rare"));
                Bitmap image = render(new ReceiptArchiveRecord(receipt, false, Collections.emptySet()));
                assertTrue(image.getWidth() > 0 && image.getHeight() > 0);
                image.recycle();
            }
        }
    }

    @UiThreadTest public void testLanguageSwitchPreservesDailyFavoriteCancellationAndExport() throws Exception {
        choose("uk");
        String original = regular();
        String today = (String) invoke("todayKey", new Class<?>[0]);
        store.add(original, today);
        store.setFavorite(original, true);
        int itemLine = firstItem(original);
        store.cancel(original, itemLine);
        set("currentReceipt", original);
        Bitmap before = render(store.record(original));
        try {
            choose("en");
            assertEquals(original, get("currentReceipt"));
            assertEquals(original, preferences.getString("last_receipt", ""));
            ReceiptArchiveRecord saved = new ReceiptArchiveStore(preferences).read().get(0);
            assertTrue(saved.favorite);
            assertEquals(Collections.singleton(itemLine), saved.canceledLines);
            assertTrue(saved.shareText().contains("[СКАСОВАНО]"));
            assertFalse(saved.shareText().contains("[CANCELED]"));
            Bitmap after = render(saved);
            try { assertTrue("Sharing uses the document language, not the UI language", before.sameAs(after)); }
            finally { after.recycle(); }
            invoke("restoreTodayReceipt", new Class<?>[0]);
            assertEquals(original, get("currentReceipt"));
            assertEquals(1, store.read().size());
        } finally { before.recycle(); }
    }

    @UiThreadTest public void testLegacyRussianReceiptRemainsRussianInEnglishInterface() throws Exception {
        String old = "ООО \"Случайность и Партнеры\"\nМагазин\nКассир: Вселенная\nЧЕК N1001 / ДЕНЬ\n"
                + "Дата: 01.01.2020\n1 x Кофе 0.00\nИТОГО: терпимо\n\nПРЕДСКАЗАНИЕ:\nСтарый текст.\n\nСпасибо.";
        store.add(old, null);
        store.cancel(old, 5);
        choose("en");
        assertEquals(AppLanguage.RUSSIAN, AppLanguage.forReceipt(old));
        assertEquals(old, store.read().get(0).receipt);
        assertTrue(store.record(old).shareText().contains("[ОТМЕНЕНО]"));
        assertEquals("Старый текст.", field(history(old), "prediction"));
        View archive = (View) invoke("createHistoryView", new Class<?>[]{List.class, Runnable.class},
                Collections.emptyList(), (Runnable) () -> {});
        assertNotNull(findText(archive, "Favorites"));
        assertNotNull(findText(archive, "Старый текст."));
    }

    @UiThreadTest public void testMixedArchiveSearchAndRareExportUseOriginalLanguage() throws Exception {
        choose("en");
        Class<?> type = Class.forName("com.fiscaloracle.app.MainActivity$RareReceiptType");
        Class<?> theme = Class.forName("com.fiscaloracle.app.MainActivity$ContentTheme");
        String english = (String) invoke("generateRareReceipt",
                new Class<?>[]{boolean.class, type, theme}, false, type.getEnumConstants()[0], null);
        store.add(english, null);
        store.setFavorite(english, true);
        store.cancel(english, firstItem(english));
        Object englishContent = get("content");
        Bitmap before = render(store.record(english));
        try {
            choose("uk");
            store.add(regular(), null);
            assertSame(englishContent, invoke("contentForReceipt", new Class<?>[]{String.class}, english));
            View archive = (View) invoke("createHistoryView", new Class<?>[]{List.class, Runnable.class},
                    Collections.emptyList(), (Runnable) () -> {});
            assertNotNull(findText(archive, "Знайдено: 2 · Усього: 2"));
            ((CheckBox) findText(archive, "Обране")).setChecked(true);
            ((CheckBox) findText(archive, "Рідкісні")).setChecked(true);
            EditText search = (EditText) findText(archive, "");
            search.setText("forecast:");
            assertNotNull(findText(archive, "Знайдено: 1 · Усього: 2"));
            findText(archive, "Відкрити").performClick();
            assertEquals(english, get("currentReceipt"));
            assertTrue(store.record(english).shareText().contains("[CANCELED]"));
            Bitmap after = render(store.record(english));
            try { assertTrue("A rare receipt's stamp must not change language", before.sameAs(after)); }
            finally { after.recycle(); }
            search.setText("передбачення:");
            assertNotNull(findText(archive, "Знайдено: 0 · Усього: 2"));
        } finally { before.recycle(); }
    }

    @UiThreadTest public void testLocalizedReceiptLabelsGetCorrectRenderRoles() throws Exception {
        for (String code : new String[]{"en", "uk"}) {
            choose(code);
            String receipt = regular();
            invoke("printReceipt", new Class<?>[]{String.class, String.class}, receipt, "test");
            Object paper = get("receiptView");
            Method layout = paper.getClass().getDeclaredMethod("ensureLayout", int.class);
            layout.setAccessible(true);
            layout.invoke(paper, 900);
            List<?> lines = (List<?>) field(paper, "lines");
            boolean forecast = false, total = false, prediction = false;
            AppLanguage language = AppLanguage.selected(preferences);
            for (Object line : lines) {
                String text = (String) field(line, "text");
                String kind = (String) field(line, "kind");
                if (text.startsWith(language.text("ПРЕДСКАЗАНИЕ:"))) forecast = "accent".equals(kind);
                if (text.startsWith(language.text("ИТОГО:"))) total = "bold".equals(kind);
                if ("prediction".equals(kind)) prediction = true;
            }
            assertTrue(forecast && total && prediction);
        }
    }

    private void assertLocalized(String receipt, AppLanguage language) {
        if (language == AppLanguage.ENGLISH) assertFalse(receipt.matches("(?s).*[А-Яа-яЁёІіЇїЄє].*"));
        if (language == AppLanguage.UKRAINIAN) assertFalse(receipt.matches("(?s).*[ЫыЭэЪъЁё].*"));
    }

    private String regular() throws Exception {
        Class<?> theme = Class.forName("com.fiscaloracle.app.MainActivity$ContentTheme");
        return (String) invoke("generateRegularReceipt", new Class<?>[]{boolean.class, theme}, true, null);
    }

    private Object history(String receipt) throws Exception {
        Class<?> history = Class.forName("com.fiscaloracle.app.MainActivity$HistoryReceipt");
        Method from = history.getDeclaredMethod("from", ReceiptArchiveRecord.class, int.class);
        from.setAccessible(true);
        return from.invoke(null, new ReceiptArchiveRecord(receipt, false, Collections.emptySet()), 0);
    }

    private int firstItem(String receipt) {
        String[] lines = receipt.split("\n");
        for (int i = 0; i < lines.length; i++) if (lines[i].startsWith("1 x ")) return i;
        throw new AssertionError("Receipt has no items");
    }

    private Bitmap render(ReceiptArchiveRecord record) throws Exception {
        return (Bitmap) invoke("renderReceiptShareImage", new Class<?>[]{ReceiptArchiveRecord.class}, record);
    }

    private void choose(String code) throws Exception { invoke("changeLanguage", new Class<?>[]{String.class}, code); }

    private Object invoke(String name, Class<?>[] types, Object... args) throws Exception {
        Method method = MainActivity.class.getDeclaredMethod(name, types);
        method.setAccessible(true);
        return method.invoke(activity, args);
    }

    private Object get(String name) throws Exception { return field(activity, name); }

    private Object field(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private void set(String name, Object value) {
        try {
            Field field = MainActivity.class.getDeclaredField(name);
            field.setAccessible(true);
            field.set(activity, value);
        } catch (ReflectiveOperationException error) { throw new AssertionError(error); }
    }

    private TextView findText(View root, String text) {
        if (root instanceof TextView && text.contentEquals(((TextView) root).getText())) return (TextView) root;
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) root;
            for (int i = 0; i < group.getChildCount(); i++) {
                TextView found = findText(group.getChildAt(i), text);
                if (found != null) return found;
            }
        }
        return null;
    }
}

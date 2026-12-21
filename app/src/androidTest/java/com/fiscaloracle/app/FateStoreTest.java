package com.fiscaloracle.app;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.test.ActivityInstrumentationTestCase2;
import android.test.UiThreadTest;
import android.view.View;
import android.widget.Button;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Scanner;
import java.util.Set;
import java.util.TimeZone;

/** Real receipt and export paths with a separate, disposable profile. */
@SuppressWarnings("deprecation")
public class FateStoreTest extends ActivityInstrumentationTestCase2<MainActivity> {
    private static final FateStore[] STORES = {
            FateStore.HOPE, FateStore.BUREAU, FateStore.NIGHT, FateStore.NEW_YEAR
    };
    private MainActivity activity;
    private SharedPreferences prefs;
    private ReceiptArchiveStore archive;

    public FateStoreTest() { super(MainActivity.class); }

    @Override protected void setUp() throws Exception {
        super.setUp();
        activity = getActivity();
        prefs = activity.getSharedPreferences("stores-" + getName(), Context.MODE_PRIVATE);
        prefs.edit().clear().putBoolean("reduce_motion", true).putBoolean("vibration_enabled", false).commit();
        archive = new ReceiptArchiveStore(prefs);
        getInstrumentation().runOnMainSync(() -> {
            try {
                field(activity, "prefs").set(activity, prefs);
                field(activity, "archiveStore").set(activity, archive);
            } catch (ReflectiveOperationException error) { throw new AssertionError(error); }
        });
    }

    @Override protected void tearDown() throws Exception {
        SharedPreferences saved = prefs;
        try { super.tearDown(); }
        finally { if (saved != null) saved.edit().clear().commit(); }
    }

    @UiThreadTest public void testClassicAndLegacyDocumentsAreNotRebrandedByTitleOrSettings() throws Exception {
        assertEquals(FateStore.CLASSIC, FateStore.selected(prefs));
        prefs.edit().putString(FateStore.PREFERENCE, "future-shop").apply();
        assertEquals(FateStore.CLASSIC, FateStore.selected(prefs));
        StringBuilder old = new StringBuilder();
        FateStore.CLASSIC.appendHeader(old, AppLanguage.ENGLISH, "Hope Kiosk", "Chance", 4321, "DAILY", "Today");
        String receipt = FateStore.CLASSIC.finish(old.append("FORECAST:\nTake a break.\n\nThanks."), AppLanguage.ENGLISH);
        assertEquals("CHANCE & PARTNERS LLC\nHope Kiosk\nCashier: Chance\nRECEIPT No. 4321 / DAILY\n"
                + "Date: Today\n------------------------------\nFORECAST:\nTake a break.\n\nThanks.", receipt);
        choose(FateStore.NIGHT);
        assertEquals(FateStore.CLASSIC, FateStore.saved(receipt.split("\n")));

        Class<?>[] args = {String.class, Runnable.class};
        Runnable close = () -> {};
        Object roll = get(activity, "receiptView");
        String night = FateStore.NIGHT.sample(AppLanguage.ENGLISH);
        call("openArchivedReceipt", args, night, close);
        assertEquals(night.hashCode(), get(roll, "visualSeed"));
        call("openArchivedReceipt", args, receipt, close);
        assertEquals(FateStore.CLASSIC, get(roll, "store"));
        assertEquals(receipt.hashCode(), get(roll, "visualSeed"));
    }

    public void testEveryStoreHasLocalizedTitlesStampsAndThreeNumberedCashiers() {
        for (AppLanguage language : AppLanguage.values()) {
            for (FateStore store : STORES) {
                Set<String> cashiers = new HashSet<>();
                for (int number = 1002; number < 1006; number++) {
                    StringBuilder body = new StringBuilder();
                    store.appendHeader(body, language, "Section", "Default", number, "A", "—");
                    String[] raw = store.finish(body.append("Body"), language).split("\n");
                    assertEquals(store, FateStore.saved(raw));
                    assertEquals(store.title(language), raw[0]);
                    assertEquals("Section", raw[1]);
                    assertFalse(raw[2].contains("Default"));
                    assertEquals(number < 1005, cashiers.add(raw[2]));
                    if (language == AppLanguage.ENGLISH) {
                        for (String line : raw) assertFalse(line, line.matches(".*[А-Яа-яЁё].*"));
                    }
                }
            }
        }
        assertTrue(FateStore.HOPE.sample(AppLanguage.UKRAINIAN).endsWith(
                "+ H-01 · ВІРЮ В ТЕБЕ +\nРешту надії залиш собі."));
        assertTrue(FateStore.BUREAU.sample(AppLanguage.ENGLISH).endsWith(
                "[ B-02 · APPROVED ]\nFate kept the second copy."));
        assertTrue(FateStore.NIGHT.sample(AppLanguage.RUSSIAN).endsWith(
                "* N-03 · 24/7 *\nЗаходи в любое время. Мы не спим."));
        assertTrue(FateStore.NEW_YEAR.sample(AppLanguage.UKRAINIAN).endsWith(
                "* Y-04 · З НОВИМ РОКОМ *\nРешта — жменя конфеті."));
    }

    public void testPickerDoesNotPrintAdvanceRandomOrSaveUntilConfirmed() throws Exception {
        NewYear.dismiss(prefs, Calendar.getInstance());
        Random random = (Random) get(activity, "random");
        random.setSeed(18L);
        Map<String, ?> before = prefs.getAll();
        Object receipt = get(activity, "currentReceipt");
        pickInDialog(false);
        assertEquals(before, prefs.getAll());
        assertEquals(receipt, get(activity, "currentReceipt"));
        pickInDialog(true);
        assertEquals(FateStore.BUREAU, FateStore.selected(prefs));
        assertEquals(before.size() + 1, prefs.getAll().size());
        assertEquals(receipt, get(activity, "currentReceipt"));
        assertEquals(new Random(18L).nextLong(), random.nextLong());
        assertTrue(archive.read().isEmpty());
    }

    private void pickInDialog(boolean confirm) {
        getInstrumentation().runOnMainSync(() -> {
            try {
                AlertDialog dialog = (AlertDialog) call("storePicker", new Class<?>[]{Button.class}, new Button(activity));
                dialog.show();
                View root = dialog.getWindow().getDecorView();
                root.findViewWithTag(FateStore.HOPE).performClick();
                root.findViewWithTag(FateStore.BUREAU).performClick();
                dialog.getButton(confirm ? AlertDialog.BUTTON_POSITIVE : AlertDialog.BUTTON_NEGATIVE).performClick();
            } catch (Exception error) { throw new AssertionError(error); }
        });
        getInstrumentation().waitForIdleSync();
    }

    public void testNewYearInvitationUsesLocalDatesAndOneDismissalAcrossYears() {
        Calendar day = new GregorianCalendar(TimeZone.getTimeZone("Pacific/Auckland"));
        day.clear();
        day.set(2026, Calendar.NOVEMBER, 30, 23, 59);
        assertFalse(NewYear.shouldInvite(prefs, day));
        NewYear.dismiss(prefs, day); // Choosing a shop outside the season must not dismiss December.
        day.add(Calendar.MINUTE, 1);
        assertTrue(NewYear.shouldInvite(prefs, day));
        NewYear.dismiss(prefs, day);
        assertFalse(NewYear.shouldInvite(prefs, day));
        day.set(2027, Calendar.JANUARY, 14, 23, 59);
        assertTrue(NewYear.inSeason(day));
        assertFalse(NewYear.shouldInvite(prefs, day));
        day.add(Calendar.MINUTE, 1);
        assertFalse(NewYear.inSeason(day));
        day.set(2027, Calendar.DECEMBER, 1);
        assertTrue(NewYear.shouldInvite(prefs, day));
        choose(FateStore.NEW_YEAR);
        assertFalse(NewYear.shouldInvite(prefs, day));
    }

    @UiThreadTest public void testWishButtonPrintsDistinctLocalizedItemsAndNoImmediateRepeat() throws Exception {
        choose(FateStore.NEW_YEAR);
        for (AppLanguage locale : AppLanguage.values()) {
            language(locale.code);
            Set<String> items = winterPool(locale, "items", 24);
            Set<String> wishes = winterPool(locale, "wishes", 16);
            Button button = (Button) get(activity, "wishButton");
            assertEquals(View.VISIBLE, button.getVisibility());
            assertEquals(locale.text("Чек желаний"), button.getText().toString());
            Set<String> seen = new HashSet<>();
            for (int i = 0; i < 2; i++) {
                // Replaying the same draws makes a missing repeat guard deterministic.
                ((Random) get(activity, "random")).setSeed(18L);
                assertTrue(button.isEnabled());
                assertTrue(button.performClick());
                String receipt = (String) get(activity, "currentReceipt");
                assertTrue(NewYear.isWish(receipt));
                assertEquals(locale, AppLanguage.forReceipt(receipt));
                assertEquals(locale.text("Чек желаний"), receipt.split("\n")[1]);
                assertFalse((boolean) get(get(activity, "receiptView"), "receiptExtrasEnabled"));
                Set<String> distinct = new HashSet<>();
                for (String line : receipt.split("\n")) {
                    String item = ReceiptArchiveRecord.itemDisplayName(line);
                    if (item.isEmpty()) continue;
                    assertTrue(item, items.contains(item));
                    assertTrue(item, distinct.add(item));
                }
                assertEquals(4, distinct.size());
                String wish = ReceiptArchiveRecord.prediction(receipt);
                assertTrue(wish, wishes.contains(wish));
                assertTrue(seen.add(wish));
            }
            // Complete the cycle without printing another 14 copies into the archive.
            for (int i = 2; i < wishes.size(); i++) {
                String next = (String) call("generateWishReceipt", new Class<?>[0]);
                assertTrue(seen.add(ReceiptArchiveRecord.prediction(next)));
            }
            assertEquals(wishes, seen);
        }
        int total = 2 * AppLanguage.values().length;
        assertEquals(total, archive.read().size());
        assertEquals(total, prefs.getInt("extra_receipt_count", 0));
        assertEquals(0, prefs.getInt("daily_receipt_count", 0));
        assertTrue(ReceiptArchiveStore.dailyReceipt(prefs, ReceiptArchiveStore.todayKey()).isEmpty());
    }

    @UiThreadTest public void testOnlyAutoNewYearReceiptsGetOneFestiveItem() throws Exception {
        language("uk");
        Set<String> winter = winterPool(AppLanguage.UKRAINIAN, "items", 24);
        for (FateStore store : FateStore.values()) {
            choose(store);
            assertWinterItems(winter, store == FateStore.NEW_YEAR ? 1 : 0);
        }
        choose(FateStore.NEW_YEAR);
        for (ReceiptTheme theme : ReceiptTheme.values()) {
            prefs.edit().putString(ReceiptTheme.PREFERENCE, theme.key)
                    .putBoolean(ReceiptTheme.SUPPORT, theme == ReceiptTheme.AUTO).apply();
            assertWinterItems(winter, 0);
        }
    }

    private void assertWinterItems(Set<String> winter, int expected) throws Exception {
        Class<?> themeType = Class.forName("com.fiscaloracle.app.MainActivity$ContentTheme");
        for (boolean daily : new boolean[]{true, false}) {
            String receipt = (String) call("generateRegularReceipt", new Class<?>[]{boolean.class, themeType}, daily, null);
            assertFalse(NewYear.isWish(receipt));
            int matches = 0;
            for (String line : receipt.split("\n")) {
                if (winter.contains(ReceiptArchiveRecord.itemDisplayName(line))) matches++;
            }
            assertEquals(receipt, expected, matches);
        }
    }

    @UiThreadTest public void testWishIsAShareableBonusAndDoesNotReplaceDaily() throws Exception {
        language("uk");
        prefs.edit().putBoolean(ReceiptTheme.SUPPORT, true).apply();
        call("printDailyReceipt", new Class<?>[0]);
        String daily = (String) get(activity, "currentReceipt");
        call("printWishReceipt", new Class<?>[0]);
        assertEquals(daily, get(activity, "currentReceipt")); // Only available at the New Year shop.
        call("chooseStore", new Class<?>[]{FateStore.class}, FateStore.NEW_YEAR);
        assertEquals(View.VISIBLE, ((View) get(activity, "garland")).getVisibility());
        assertEquals(FateStore.CLASSIC, get(get(activity, "receiptView"), "store"));
        call("printWishReceipt", new Class<?>[0]);
        String wish = (String) get(activity, "currentReceipt");
        assertTrue(NewYear.isWish(wish));
        assertEquals(View.VISIBLE, ((Button) get(activity, "dailyButton")).getVisibility());
        assertTrue(archive.cancel(wish, 6));
        archive.setFavorite(wish, true);
        call("chooseStore", new Class<?>[]{FateStore.class}, FateStore.CLASSIC);
        assertEquals(View.GONE, ((View) get(activity, "garland")).getVisibility());
        assertEquals(View.GONE, ((View) get(activity, "wishButton")).getVisibility());
        assertEquals(wish, get(activity, "currentReceipt"));
        language("en");
        assertTrue(((Button) get(activity, "dailyButton")).performClick());
        assertEquals(daily, get(activity, "currentReceipt"));
        assertEquals(1, prefs.getInt("daily_receipt_count", 0));
        assertEquals(1, prefs.getInt("extra_receipt_count", 0));
        assertEquals(0, prefs.getInt("rare_receipt_count", 0));
        ShiftReport report = new ShiftReport(archive.read(), Calendar.getInstance(), 0);
        assertEquals(1, report.days);
        assertEquals(1, report.bonuses);
        assertEquals(0, report.anomalies);

        ReceiptArchiveRecord saved = new ReceiptArchiveStore(prefs).read().get(0);
        assertEquals(wish, saved.receipt);
        call("openArchivedReceipt", new Class<?>[]{String.class, Runnable.class}, saved.receipt, (Runnable) () -> {});
        assertEquals(FateStore.NEW_YEAR, get(get(activity, "receiptView"), "store"));
        assertEquals(FateStore.CLASSIC, FateStore.selected(prefs));
        assertEquals(ReceiptIssue.Role.BONUS, saved.issue.role);
        assertTrue(saved.favorite);
        assertTrue(saved.shareText().contains("[СКАСОВАНО]"));
        ShareCard card = new ShareCard(saved, ReceiptArchiveRecord.prediction(wish), 0, 0, 0);
        assertEquals("Новорічна крамниця", card.brand);
        assertEquals("ЧЕК БАЖАНЬ", card.lines.get(0).label);
        assertEquals("Wish receipt", card.lines.get(0).menuTitle(AppLanguage.ENGLISH));
        assertEquals("* Y-04 · З НОВИМ РОКОМ *", card.storeStamp);
        assertEquals(FateStore.NEW_YEAR.paper, card.paperColor);
        assertTrue(card.lines.get(1).canceled);
        byte[] export = ArchiveTransfer.export(prefs);
        ArchiveTransfer.Preview preview = ArchiveTransfer.preview(prefs, new ByteArrayInputStream(export));
        assertEquals(2, preview.duplicates);
        assertEquals(0, preview.conflicts);
    }

    private Set<String> winterPool(AppLanguage locale, String key, int count) throws Exception {
        try (Scanner input = new Scanner(activity.getAssets().open(locale.contentPath("new_year.json")), "UTF-8")) {
            JSONArray values = new JSONObject(input.useDelimiter("\\A").next()).getJSONArray(key);
            Set<String> pool = new HashSet<>();
            assertEquals(count, values.length());
            for (int i = 0; i < count; i++) {
                String text = values.getString(i);
                assertFalse(text.trim().isEmpty() || text.contains("\n"));
                if ("items".equals(key)) assertTrue(text, text.length() <= 25);
                assertTrue(text, pool.add(text));
            }
            return pool;
        }
    }

    @UiThreadTest public void testNonSeasonalShopsPreserveRandomDrawsItemsAndForecast() throws Exception {
        language("en");
        Random random = (Random) get(activity, "random");
        String body = null;
        long next = 0;
        for (FateStore store : FateStore.values()) {
            if (store == FateStore.NEW_YEAR) continue; // Auto mode adds a festive item.
            prefs.edit().clear().putString(AppLanguage.PREFERENCE, "en").apply();
            choose(store);
            random.setSeed(155L);
            String receipt = (String) call("generateReceipt", new Class<?>[]{boolean.class}, true);
            String[] raw = receipt.split("\n");
            assertEquals(store, FateStore.saved(raw));
            String content = receipt.substring(receipt.indexOf("----------------"));
            if (store == FateStore.CLASSIC) {
                body = content;
                next = random.nextLong();
            } else {
                assertTrue(content.startsWith(body + "\n\n"));
                assertEquals(next, random.nextLong());
            }
        }
    }

    @UiThreadTest public void testThemesSupportAndAnswerRetainOwnContent() throws Exception {
        language("uk");
        prefs.edit().putBoolean(ReceiptTheme.SUPPORT, true).apply();
        for (FateStore store : STORES) {
            choose(store);
            for (ReceiptTheme theme : ReceiptTheme.values()) {
                prefs.edit().putString(ReceiptTheme.PREFERENCE, theme.key).apply();
                String receipt = (String) call("generateReceipt", new Class<?>[]{boolean.class}, false);
                String[] raw = receipt.split("\n");
                assertEquals(store, FateStore.saved(raw));
                if (theme != ReceiptTheme.AUTO) assertTrue(raw[1].startsWith("Тема: "));
                assertTrue(receipt.contains("Можна йти у своєму темпі."));
                assertFalse(ReceiptArchiveRecord.prediction(receipt).isEmpty());
            }
            call("printAnswer", new Class<?>[0]);
            String answer = (String) get(activity, "currentReceipt");
            assertEquals(store, FateStore.saved(answer.split("\n")));
            assertEquals("Запитай касу", answer.split("\n")[1]);
            assertTrue(ReceiptArchiveRecord.isAnswer(answer));
            assertTrue(answer.contains("Це жарт, а не порада."));
            assertFalse(ReceiptArchiveRecord.prediction(answer).contains("порада"));
        }
        assertEquals(0, prefs.getInt("rare_receipt_count", 0));
        assertEquals(0, prefs.getInt("daily_receipt_count", 0));
        assertEquals(STORES.length, archive.read().size());
    }

    @UiThreadTest public void testAllAnomalyKindsRemainIdentifiableInEveryStore() throws Exception {
        language("en");
        Class<?> kind = Class.forName("com.fiscaloracle.app.MainActivity$RareReceiptType");
        Class<?> theme = Class.forName("com.fiscaloracle.app.MainActivity$ContentTheme");
        for (FateStore store : STORES) {
            choose(store);
            for (Object type : kind.getEnumConstants()) {
                String receipt = (String) call("generateRareReceipt", new Class<?>[]{boolean.class, kind, theme},
                        false, type, null);
                assertEquals(store, FateStore.saved(receipt.split("\n")));
                assertEquals(type, call("detectRareReceiptType", new Class<?>[]{String.class}, receipt));
                assertSame(get(type, "style"), call("visualStyleFor", new Class<?>[]{String.class}, receipt));
                assertFalse(ReceiptArchiveRecord.prediction(receipt).isEmpty());
            }
        }
        assertEquals(5, call("discoveredAnomalyCount", new Class<?>[0]));
        assertEquals(5 * STORES.length, prefs.getInt("rare_receipt_count", 0));
    }

    @UiThreadTest public void testReopenedDailyRetainsInkStampCancellationAndExportPixels() throws Exception {
        language("uk");
        choose(FateStore.HOPE);
        prefs.edit().putBoolean(ReceiptTheme.SUPPORT, true).apply();
        call("printDailyReceipt", new Class<?>[0]);
        String daily = (String) get(activity, "currentReceipt");
        assertTrue(archive.cancel(daily, 6));
        archive.setFavorite(daily, true);
        ReceiptArchiveRecord original = archive.record(daily);
        String forecast = ReceiptArchiveRecord.prediction(daily);
        Bitmap full = render(original);
        try {
            choose(FateStore.NIGHT);
            language("en");
            call("printExtraReceipt", new Class<?>[0]);
            call("printDailyReceipt", new Class<?>[0]);
            assertEquals(daily, get(activity, "currentReceipt"));
            assertEquals(FateStore.HOPE, get(get(activity, "receiptView"), "store"));
            assertEquals(FateStore.NIGHT, FateStore.selected(prefs));
            assertEquals(forecast, ReceiptArchiveRecord.prediction(
                    ReceiptArchiveStore.dailyReceipt(prefs, ReceiptArchiveStore.todayKey())));
            assertEquals(1, prefs.getInt("daily_receipt_count", 0));
            ReceiptArchiveRecord reopened = new ReceiptArchiveStore(prefs).read().get(1);
            assertTrue(reopened.favorite);
            assertTrue(reopened.shareText().contains("[СКАСОВАНО]"));
            Bitmap after = render(reopened);
            try { assertTrue(full.sameAs(after)); }
            finally { after.recycle(); }
            ShareCard first = new ShareCard(original, forecast, 1, 2, 3);
            ShareCard second = new ShareCard(reopened, forecast, 4, 5, 6);
            assertEquals("Кіоск надії", second.brand);
            assertEquals("+ H-01 · ВІРЮ В ТЕБЕ +", second.storeStamp);
            assertEquals(FateStore.HOPE.paper, second.paperColor);
            assertTrue(second.lines.get(1).canceled);
            for (boolean story : new boolean[]{false, true}) {
                Bitmap left = ShareCardRenderer.render(first, first.lines.get(1), story);
                Bitmap right = ShareCardRenderer.render(second, second.lines.get(1), story);
                try { assertTrue(left.sameAs(right)); }
                finally { left.recycle(); right.recycle(); }
            }
        } finally { full.recycle(); }
    }

    private Bitmap render(ReceiptArchiveRecord record) throws Exception {
        return (Bitmap) call("renderReceiptShareImage", new Class<?>[]{ReceiptArchiveRecord.class}, record);
    }

    private void choose(FateStore store) {
        prefs.edit().putString(FateStore.PREFERENCE, store.key).apply();
    }

    private void language(String code) throws Exception {
        call("changeLanguage", new Class<?>[]{String.class}, code);
    }

    private Object call(String name, Class<?>[] types, Object... args) throws Exception {
        Method method = MainActivity.class.getDeclaredMethod(name, types);
        method.setAccessible(true);
        return method.invoke(activity, args);
    }

    private Field field(Object target, String name) throws NoSuchFieldException {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private Object get(Object target, String name) throws Exception { return field(target, name).get(target); }
}

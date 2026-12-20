package com.fiscaloracle.app;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.test.ActivityInstrumentationTestCase2;
import android.test.UiThreadTest;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ListView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Uses an isolated archive and fixed calendar dates, never the phone's clock settings. */
@SuppressWarnings("deprecation")
public class ForecastOutcomeTest extends ActivityInstrumentationTestCase2<MainActivity> {
    private static final String DAILY = "КРАМНИЦЯ\nЧЕК № 1234 / ДЕНЬ\nДата: 29.02.2000 21:19\n"
            + "1 x Кава 0.00\n1 x Кава 0.00\nПЕРЕДБАЧЕННЯ:\nСьогодні буде затишно.\n\nДякуємо.";
    private static final String FUTURE = "SHOP\nRECEIPT No. 2002 / FUTURE\nDate: 01/02/2199 1:54 PM\n"
            + "RECEIPT FROM THE FUTURE\nFORECAST:\nCoffee awaits.";
    private MainActivity activity;
    private SharedPreferences prefs;
    private ReceiptArchiveStore archive;

    public ForecastOutcomeTest() { super(MainActivity.class); }

    @Override protected void setUp() throws Exception {
        super.setUp();
        activity = getActivity();
        prefs = activity.getSharedPreferences("outcomes-" + getName(), Context.MODE_PRIVATE);
        prefs.edit().clear().putString(AppLanguage.PREFERENCE, "uk").commit();
        archive = new ReceiptArchiveStore(prefs);
        getInstrumentation().runOnMainSync(() -> {
            try {
                field("prefs").set(activity, prefs);
                field("archiveStore").set(activity, archive);
            } catch (ReflectiveOperationException error) { throw new AssertionError(error); }
        });
    }

    @Override protected void tearDown() throws Exception {
        SharedPreferences saved = prefs;
        try { super.tearDown(); }
        finally { if (saved != null) saved.edit().clear().commit(); }
    }

    public void testLegacyDatesNeedAnExplicitDailyHeaderAndRealLocalDate() throws Exception {
        JSONArray history = new JSONArray().put(DAILY)
                .put("ЧЕК N1 / ДЕНЬ\nДата: 31.12.1999\nПРЕДСКАЗАНИЕ:\nУдачи.")
                .put("RECEIPT No. 1111 / DAILY\nDate: 11/23/2002 9:04 AM\nFORECAST:\nRest.")
                .put(DAILY.replace("29.02.2000", "29.02.2001"))
                .put(DAILY.replace("21:19", "26:45"))
                .put(DAILY.replace("Дата:", ""))
                .put(DAILY.replace(" / ДЕНЬ", ""))
                .put(DAILY.replace("ПЕРЕДБАЧЕННЯ:", ""))
                .put(DAILY.replace(" / ДЕНЬ", " / БОНУС"))
                .put(DAILY.replace(" / ДЕНЬ", " / ВІДПОВІДЬ"))
                .put(FUTURE.replace("2199", "1999"));
        prefs.edit().putString(ReceiptArchiveStore.HISTORY, history.toString()).commit();
        Map<String, ?> before = prefs.getAll();
        List<ReceiptArchiveRecord> records = archive.read();
        assertEquals("2000-02-29", records.get(0).dailyDay);
        assertFalse(records.get(0).canMark("2000-02-28"));
        assertFalse(records.get(0).canMark("2000-02-29"));
        assertTrue(records.get(0).canMark("2000-03-01"));
        assertEquals("1999-12-31", records.get(1).dailyDay);
        assertEquals("2002-11-23", records.get(2).dailyDay);
        for (int i = 3; i < records.size(); i++) {
            assertFalse(records.get(i).canMark("2026-01-01"));
            assertFalse(archive.setForecastOutcome(records.get(i).receipt, ForecastOutcome.HIT));
        }
        assertEquals(before, prefs.getAll());
    }

    public void testOnlyTheExactLegacyDailyAnomalySurvivesSlotRotationAsDaily() throws Exception {
        String unknown = FUTURE.replace("2002", "2003");
        prefs.edit().putString(ReceiptArchiveStore.HISTORY, new JSONArray().put(unknown).put(FUTURE).toString())
                .putString(ReceiptArchiveStore.LAST_RECEIPT, FUTURE)
                .putString(ReceiptArchiveStore.LAST_DAY, "2001-03-02").commit();
        archive.setFavorite(FUTURE, true);
        assertTrue(archive.record(FUTURE).canMark("2001-03-03"));
        assertFalse(archive.record(unknown).canMark("2200-03-03"));
        archive.add(DAILY, ReceiptArchiveStore.todayKey());
        ReceiptArchiveStore relaunched = new ReceiptArchiveStore(prefs);
        assertEquals("2001-03-02", relaunched.record(FUTURE).dailyDay);
        assertTrue(relaunched.record(FUTURE).favorite);
        assertTrue(relaunched.setForecastOutcome(FUTURE, ForecastOutcome.ALMOST));
        assertFalse(relaunched.setForecastOutcome(unknown, ForecastOutcome.HIT));
        assertFalse(relaunched.setForecastOutcome(DAILY, ForecastOutcome.MISS));
        assertEquals(DAILY, ReceiptArchiveStore.dailyReceipt(prefs, ReceiptArchiveStore.todayKey()));
    }

    public void testAllRareKindsUseActualDailyDayNeverPrintedDateOrBonus() throws Exception {
        for (String type : new String[]{"DECLINED", "REFUND", "FUTURE", "REPORT", "NOT FOR YOU"}) {
            String daily = FUTURE.replace("/ FUTURE", "/ " + type);
            String bonus = daily.replace("2002", "2004").replace("2199", "2001");
            archive.add(daily, "2000-06-01");
            archive.add(bonus, null);
            assertTrue(archive.setForecastOutcome(daily, ForecastOutcome.HIT));
            assertFalse(archive.setForecastOutcome(bonus, ForecastOutcome.MISS));
        }
        String today = FUTURE.replace("2002", "2111").replace("2199", "2000");
        archive.add(today, ReceiptArchiveStore.todayKey());
        assertFalse(archive.setForecastOutcome(today, ForecastOutcome.ALMOST));
        String future = DAILY.replace("1234", "4444");
        archive.add(future, "2200-03-01");
        assertFalse(archive.setForecastOutcome(future, ForecastOutcome.HIT));
    }

    public void testMetadataEditsAreIndependentAndUnknownValuesDoNotBecomeMisses() throws Exception {
        String another = DAILY.replace("затишно", "світло");
        archive.add(DAILY, "2000-02-29");
        archive.add(another, "2000-03-01");
        archive.setFavorite(DAILY, true);
        assertTrue(archive.cancel(DAILY, 4));
        for (ForecastOutcome outcome : ForecastOutcome.values()) {
            assertTrue(archive.setForecastOutcome(DAILY, outcome));
            ReceiptArchiveRecord saved = new ReceiptArchiveStore(prefs).record(DAILY);
            assertTrue(saved.favorite);
            assertEquals(Collections.singleton(4), saved.canceledLines);
            assertEquals(outcome, saved.forecastOutcome);
            assertNull(archive.record(another).forecastOutcome);
            assertEquals(outcome.key, state().getString("forecastOutcome"));
        }
        archive.setFavorite(DAILY, false);
        assertTrue(archive.cancel(DAILY, 3));
        assertEquals(ForecastOutcome.MISS, archive.record(DAILY).forecastOutcome);
        assertTrue(archive.setForecastOutcome(DAILY, null));
        assertFalse(state().has("forecastOutcome"));
        assertEquals(2, archive.record(DAILY).canceledLines.size());
        JSONObject metadata = new JSONObject(prefs.getString(ReceiptArchiveStore.METADATA, "{}"));
        JSONObject row = metadata.getJSONObject(ReceiptArchiveRecord.idFor(DAILY));
        row.put("forecastOutcome", "new-version");
        prefs.edit().putString(ReceiptArchiveStore.METADATA, metadata.toString()).commit();
        assertNull(archive.record(DAILY).forecastOutcome);
        row.put("dailyDay", "2000-02-31");
        prefs.edit().putString(ReceiptArchiveStore.METADATA, metadata.toString()).commit();
        assertFalse(archive.setForecastOutcome(DAILY, ForecastOutcome.MISS));
        assertEquals("new-version", state().getString("forecastOutcome"));
    }

    @UiThreadTest public void testLocalizedArchiveOffersEditRemovalAndCancelOnlyForPastDaily() throws Exception {
        archive.add(DAILY, "2000-02-29");
        archive.add(DAILY.replace("1234", "2222"), ReceiptArchiveStore.todayKey());
        archive.add(FUTURE, null);
        View root = history();
        AlertDialog dialog = open(root, "Збулося?");
        assertEquals(3, dialog.getListView().getCount());
        assertEquals("Повз касу", dialog.getListView().getItemAtPosition(2));
        dialog.cancel();
        assertNull(archive.record(DAILY).forecastOutcome);
        select(open(root, "Збулося?"), 1);
        assertEquals(ForecastOutcome.ALMOST, archive.record(DAILY).forecastOutcome);
        assertNotNull(find(root, "Майже  ▾"));
        assertNull(find(root, "Збулося?  ▾"));
        prefs.edit().putString(AppLanguage.PREFERENCE, "en").apply();
        dialog = open(history(), "Almost");
        assertEquals("Remove mark", dialog.getListView().getItemAtPosition(3));
        select(dialog, 0);
        assertEquals(ForecastOutcome.HIT, archive.record(DAILY).forecastOutcome);
        prefs.edit().putString(AppLanguage.PREFERENCE, "ru").apply();
        dialog = open(history(), "Сбылось");
        assertEquals("Убрать отметку", dialog.getListView().getItemAtPosition(3));
        select(dialog, 3);
        assertNull(archive.record(DAILY).forecastOutcome);
        assertNotNull(find(history(), "Сбылось?  ▾"));
    }

    @UiThreadTest public void testMarkNeverChangesDailySlotWidgetSharingOrOtherPreferences() throws Exception {
        archive.add(DAILY, "2000-02-29");
        archive.add(FUTURE, ReceiptArchiveStore.todayKey());
        prefs.edit().putInt("daily_receipt_count", 2).putBoolean("reminder_enabled", false).commit();
        Map<String, ?> original = prefs.getAll();
        ReceiptArchiveRecord before = archive.record(DAILY);
        String widget = widgetText();
        Bitmap full = render(before);
        try {
            assertTrue(archive.setForecastOutcome(DAILY, ForecastOutcome.MISS));
            ReceiptArchiveRecord after = archive.record(DAILY);
            for (String key : original.keySet()) {
                if (!key.equals(ReceiptArchiveStore.METADATA)) assertEquals(original.get(key), prefs.getAll().get(key));
            }
            assertEquals(widget, widgetText());
            assertEquals(before.shareText(), after.shareText());
            Bitmap marked = render(after);
            try { assertTrue(full.sameAs(marked)); }
            finally { marked.recycle(); }
            ShareCard left = card(before), right = card(after);
            assertEquals(left.lines.get(0).shareText(), right.lines.get(0).shareText());
            for (boolean story : new boolean[]{false, true}) {
                Bitmap first = ShareCardRenderer.render(left, left.lines.get(0), story);
                Bitmap second = ShareCardRenderer.render(right, right.lines.get(0), story);
                try { assertTrue(first.sameAs(second)); }
                finally { first.recycle(); second.recycle(); }
            }
        } finally { full.recycle(); }
    }

    @UiThreadTest public void testResetKeepsMarksClearRemovesThemAndRejectsStaleSelection() throws Exception {
        archive.add(DAILY, "2000-02-29");
        assertTrue(archive.setForecastOutcome(DAILY, ForecastOutcome.HIT));
        call("resetPersonalization", new Class<?>[0]);
        assertEquals(ForecastOutcome.HIT, archive.record(DAILY).forecastOutcome);
        call("clearArchiveAndCollection", new Class<?>[0]);
        assertFalse(archive.setForecastOutcome(DAILY, ForecastOutcome.MISS));
        assertFalse(prefs.contains(ReceiptArchiveStore.METADATA));
        assertTrue(archive.read().isEmpty());
    }

    private JSONObject state() throws Exception {
        return new JSONObject(prefs.getString(ReceiptArchiveStore.METADATA, "{}"))
                .getJSONObject(ReceiptArchiveRecord.idFor(DAILY));
    }

    private String widgetText() {
        View root = DailyWidget.views(activity, prefs, ReceiptArchiveStore.todayKey())
                .apply(activity, new FrameLayout(activity));
        return ((TextView) root.findViewById(R.id.widget_prediction)).getText().toString();
    }

    private ShareCard card(ReceiptArchiveRecord record) {
        return new ShareCard(record, ReceiptArchiveRecord.prediction(record.receipt),
                0xfffff8e8, 0xff1c1a16, 0xffc53a2b);
    }

    private Bitmap render(ReceiptArchiveRecord record) throws Exception {
        return (Bitmap) call("renderReceiptShareImage", new Class<?>[]{ReceiptArchiveRecord.class}, record);
    }

    private View history() throws Exception {
        return (View) call("createHistoryView", new Class<?>[]{List.class, Runnable.class},
                Collections.emptyList(), (Runnable) () -> {});
    }

    private AlertDialog open(View root, String label) throws Exception {
        View button = find(root, label + "  ▾");
        assertNotNull(label, button);
        button.performClick();
        return (AlertDialog) field("outcomeDialog").get(activity);
    }

    private void select(AlertDialog dialog, int index) {
        ListView options = dialog.getListView();
        options.performItemClick(options.getAdapter().getView(index, null, options), index, index);
    }

    private TextView find(View view, String label) {
        if (view instanceof TextView && label.contentEquals(((TextView) view).getText())) return (TextView) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                TextView found = find(group.getChildAt(i), label);
                if (found != null) return found;
            }
        }
        return null;
    }

    private Field field(String name) throws NoSuchFieldException {
        Field field = MainActivity.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private Object call(String name, Class<?>[] types, Object... args) throws Exception {
        Method method = MainActivity.class.getDeclaredMethod(name, types);
        method.setAccessible(true);
        return method.invoke(activity, args);
    }
}

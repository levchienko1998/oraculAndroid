package com.fiscaloracle.app;

import android.app.AlertDialog;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.net.Uri;
import android.os.SystemClock;
import android.test.ActivityInstrumentationTestCase2;
import android.test.UiThreadTest;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** UI/rendering regressions use a separate preferences file, never the user's archive. */
@SuppressWarnings("deprecation")
public class ReceiptArchiveUiTest extends ActivityInstrumentationTestCase2<MainActivity> {
    private MainActivity activity;
    private SharedPreferences preferences;
    private ReceiptArchiveStore store;
    private static final String RECEIPT = "МАГАЗИН\nЧЕК N1 / ДЕНЬ\nДата: 27.10.2026\n"
            + "1 x Кофе 0.00\n1 x Кофе 0.00\nИТОГО: сегодня всё получится\n";

    public ReceiptArchiveUiTest() {
        super(MainActivity.class);
    }

    @Override protected void setUp() throws Exception {
        super.setUp();
        activity = getActivity();
        preferences = activity.getSharedPreferences("archive-ui-tests-" + getName(), Context.MODE_PRIVATE);
        preferences.edit().clear().putString(AppLanguage.PREFERENCE, "ru").commit();
        store = new ReceiptArchiveStore(preferences);
        getInstrumentation().runOnMainSync(() -> {
            setField("prefs", preferences);
            setField("archiveStore", store);
        });
    }

    @Override protected void tearDown() throws Exception {
        SharedPreferences testPreferences = preferences;
        try {
            super.tearDown();
        } finally {
            // ActivityTestCase clears test-instance fields during super.tearDown().
            if (testPreferences != null) testPreferences.edit().clear().commit();
        }
    }

    @UiThreadTest
    public void testDailyRestoresAfterBonusesAndNewDayRemainsAvailable() throws Exception {
        String today = (String) invoke("todayKey", new Class<?>[0]);
        store.add(RECEIPT, today);
        for (int i = 0; i < 30; i++) store.add("bonus " + i, null);
        setField("currentReceipt", "bonus 29");
        invoke("restoreTodayReceipt", new Class<?>[0]);
        assertEquals(RECEIPT, getField("currentReceipt"));
        invoke("updateButtons", new Class<?>[0]);
        Button daily = (Button) getField("dailyButton");
        assertEquals(View.GONE, daily.getVisibility());
        preferences.edit().putString("last_day", "2000-01-01").commit();
        invoke("updateButtons", new Class<?>[0]);
        assertEquals(View.VISIBLE, daily.getVisibility());
        assertTrue(daily.isEnabled());
    }

    @UiThreadTest
    public void testArchiveSearchAndFavoriteRareFiltersUpdateTogether() throws Exception {
        String rare = RECEIPT + "ОПЛАТА ОТКЛОНЕНА\n";
        store.add(RECEIPT, null);
        store.add(rare, null);
        store.setFavorite(rare, true);
        View root = (View) invoke("createHistoryView", new Class<?>[]{List.class, Runnable.class},
                Collections.emptyList(), (Runnable) () -> {});
        EditText search = findType(root, EditText.class);
        CheckBox favorites = (CheckBox) findText(root, "Избранное");
        CheckBox rareOnly = (CheckBox) findText(root, "Редкие");
        assertNotNull(findText(root, "Найдено: 2 · Всего: 2"));
        favorites.setChecked(true);
        rareOnly.setChecked(true);
        search.setText("кофе");
        assertNotNull(findText(root, "Найдено: 1 · Всего: 2"));
        findText(root, "★ В избранном").performClick();
        assertNotNull(findText(root, "Найдено: 0 · Всего: 2"));
        assertFalse(store.record(rare).favorite);
        favorites.setChecked(false);
        assertNotNull(findText(root, "Найдено: 1 · Всего: 2"));
        search.setText("not found");
        assertNotNull(findText(root, "Найдено: 0 · Всего: 2"));
    }

    @UiThreadTest
    public void testCanceledLineSurvivesReopenAndChangesPngRendering() throws Exception {
        store.add(RECEIPT, null);
        Bitmap original = render(store.record(RECEIPT));
        store.cancel(RECEIPT, 4);
        ReceiptArchiveRecord reopened = new ReceiptArchiveStore(preferences).read().get(0);
        Bitmap canceled = render(reopened);
        try {
            assertEquals(original.getWidth(), canceled.getWidth());
            assertEquals(original.getHeight(), canceled.getHeight());
            assertFalse("PNG rendering must include the canceled line", original.sameAs(canceled));
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            assertTrue(canceled.compress(Bitmap.CompressFormat.PNG, 100, output));
            byte[] png = output.toByteArray();
            Bitmap decoded = BitmapFactory.decodeByteArray(png, 0, png.length);
            try {
                assertTrue(canceled.sameAs(decoded));
            } finally {
                decoded.recycle();
            }
            setField("currentReceipt", RECEIPT);
            Object receiptView = getField("receiptView");
            Method setReceipt = receiptView.getClass().getDeclaredMethod("setReceipt", String.class);
            setReceipt.setAccessible(true);
            setReceipt.invoke(receiptView, RECEIPT);
            Field lines = receiptView.getClass().getDeclaredField("canceledLineIndexes");
            lines.setAccessible(true);
            assertEquals(Collections.singleton(4), lines.get(receiptView));
            assertTrue(reopened.shareText().contains("[ОТМЕНЕНО] 1 x Кофе 0.00"));
        } finally {
            original.recycle();
            canceled.recycle();
        }
    }

    @UiThreadTest
    public void testArchiveShareKeepsFullForecastAndCanceledDuplicateWithoutEditingReceipt() throws Exception {
        String first = "Візьми паузу, зазирни у вікно й відклади справи на декілька хвилин.";
        String last = "Найважливіше дочекається тебе після невеликої прогулянки в парку.";
        String archived = "КРАМНИЦЯ\nЧЕК № 1234 / ДЕНЬ\n1 x Кава 0.00\n1 x Кава 0.00\n"
                + "ПЕРЕДБАЧЕННЯ:\n" + first + "\n" + last + "\n\nQR: 123\n";
        preferences.edit().putString(AppLanguage.PREFERENCE, "en").commit();
        store.add(archived, null);
        store.cancel(archived, 3);
        setField("currentReceipt", RECEIPT);
        View archive = (View) invoke("createHistoryView", new Class<?>[]{List.class, Runnable.class},
                Collections.emptyList(), (Runnable) () -> {});
        Map<String, ?> before = preferences.getAll();
        findText(archive, "Share").performClick();
        SharePreviewDialog dialog = (SharePreviewDialog) getField("sharePreview");
        View root = dialog.getWindow().getDecorView();
        ImageView preview = findType(root, ImageView.class);
        assertTrue(findText(root, "Receipt").isSelected());
        assertEquals(store.record(archived).shareText(), preview.getContentDescription());
        findText(root, "Square").performClick();
        assertEquals(first + " " + last, preview.getContentDescription());
        assertEquals(1080, ((BitmapDrawable) preview.getDrawable()).getBitmap().getHeight());
        findText(root, "Forecast  ▾").performClick();
        Field field = SharePreviewDialog.class.getDeclaredField("picker");
        field.setAccessible(true);
        ListView options = ((AlertDialog) field.get(dialog)).getListView();
        assertEquals("1. Кава", options.getItemAtPosition(1));
        assertEquals("2. [CANCELED] Кава", options.getItemAtPosition(2));
        options.performItemClick(options.getAdapter().getView(2, null, options), 2, 2);
        findText(root, "Story").performClick();
        assertEquals("[СКАСОВАНО] Кава", preview.getContentDescription());
        assertEquals(1920, ((BitmapDrawable) preview.getDrawable()).getBitmap().getHeight());
        findText(root, "Close").performClick();
        assertFalse(dialog.isShowing());
        assertEquals(RECEIPT, getField("currentReceipt"));
        assertEquals(before, preferences.getAll());
    }

    @UiThreadTest
    public void testTallImportedPaperDoesNotAllocateAnUnboundedShareImage() throws Exception {
        StringBuilder paper = new StringBuilder(RECEIPT);
        for (int i = 0; i < 210; i++) paper.append("\n1 x Кава 0.00");
        ReceiptArchiveRecord record = new ReceiptArchiveRecord(paper.toString(), false,
                java.util.Collections.emptySet());
        Bitmap preview = render(record);
        try {
            assertTrue(preview.getWidth() > 0);
            assertTrue(preview.getHeight() <= 8192);
            assertEquals(paper.toString(), record.shareText());
        } finally {
            preview.recycle();
        }
    }

    @UiThreadTest
    public void testPreviewPngMatchesProviderAndFallbackSharesSelectedTextOnly() throws Exception {
        store.add(RECEIPT, null);
        setField("currentReceipt", RECEIPT);
        invoke("shareReceipt", new Class<?>[0]);
        SharePreviewDialog dialog = (SharePreviewDialog) getField("sharePreview");
        View root = dialog.getWindow().getDecorView();
        ImageView preview = findType(root, ImageView.class);
        Bitmap full = ((BitmapDrawable) preview.getDrawable()).getBitmap();
        assertEquals(RECEIPT, preview.getContentDescription());
        Uri original = (Uri) invoke("createShareImage", new Class<?>[]{Bitmap.class}, full);
        findText(root, "Квадрат").performClick();
        Bitmap image = ((BitmapDrawable) preview.getDrawable()).getBitmap();
        String text = preview.getContentDescription().toString();
        assertEquals("Кофе", text);
        Uri card = (Uri) invoke("createShareImage", new Class<?>[]{Bitmap.class}, image);
        assertFalse(original.equals(card));
        assertEquals("content", card.getScheme());
        assertEquals("image/png", activity.getContentResolver().getType(card));
        checkExport(original, full);
        checkExport(card, image);
        Intent intent = MainActivity.shareIntent(AppLanguage.RUSSIAN, text, card);
        assertEquals("image/png", intent.getType());
        assertTrue(intent.getClipData().getDescription().hasMimeType("image/png"));
        assertEquals(card, intent.getClipData().getItemAt(0).getUri());
        assertEquals(card, intent.getParcelableExtra(Intent.EXTRA_STREAM));
        assertTrue((intent.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0);
        assertEquals("Кофе", intent.getStringExtra(Intent.EXTRA_TEXT));
        Intent fallback = MainActivity.shareIntent(AppLanguage.RUSSIAN, text, null);
        assertEquals("text/plain", fallback.getType());
        assertFalse(fallback.hasExtra(Intent.EXTRA_STREAM));
        assertNull(fallback.getClipData());
        assertEquals("Кофе", fallback.getStringExtra(Intent.EXTRA_TEXT));
        dialog.cancel();
        assertEquals(0, preferences.getInt("share_count", 0));
    }

    private void checkExport(Uri uri, Bitmap expected) throws Exception {
        try (InputStream input = activity.getContentResolver().openInputStream(uri)) {
            Bitmap decoded = BitmapFactory.decodeStream(input);
            assertNotNull(decoded);
            try { assertTrue(expected.sameAs(decoded)); }
            finally { decoded.recycle(); }
        }
    }

    public void testExplicitShareOpensOneChooserAndRecordsOneAttempt() throws Throwable {
        Instrumentation.ActivityMonitor chooser = getInstrumentation().addMonitor(
                new IntentFilter(Intent.ACTION_CHOOSER), null, true);
        try {
            runTestOnUiThread(() -> {
                try {
                    setField("currentReceipt", RECEIPT);
                    invoke("shareReceipt", new Class<?>[0]);
                    SharePreviewDialog dialog = (SharePreviewDialog) getField("sharePreview");
                    View root = dialog.getWindow().getDecorView();
                    findText(root, "Сторис").performClick();
                    assertEquals(0, preferences.getInt("share_count", 0));
                    TextView share = findText(root, "Поделиться");
                    share.performClick();
                    share.performClick();
                    assertFalse(share.isEnabled());
                } catch (Exception error) { throw new AssertionError(error); }
            });
            long deadline = SystemClock.uptimeMillis() + 5000;
            while (chooser.getHits() == 0 && SystemClock.uptimeMillis() < deadline) SystemClock.sleep(20);
            getInstrumentation().waitForIdleSync();
            assertEquals(1, chooser.getHits());
            assertEquals(1, preferences.getInt("share_count", 0));
        } finally {
            getInstrumentation().removeMonitor(chooser);
        }
    }

    @UiThreadTest
    public void testShiftPreviewIgnoresFiltersAndNeverNavigatesIntoFuture() throws Exception {
        store.add(RECEIPT, ReceiptArchiveStore.todayKey());
        Map<String, ?> before = preferences.getAll();
        View archive = (View) invoke("createHistoryView", new Class<?>[]{List.class, Runnable.class},
                Collections.emptyList(), (Runnable) () -> {});
        findType(archive, EditText.class).setText("not found");
        assertNotNull(findText(archive, "Найдено: 0 · Всего: 1"));
        findText(archive, "Закрытие смены").performClick();
        AlertDialog report = (AlertDialog) getField("shiftReportDialog");
        try {
            View root = report.getWindow().getDecorView();
            View next = findText(root, "›");
            assertFalse(next.isEnabled());
            ShiftReport current = new ShiftReport(store.read(), Calendar.getInstance(), 0);
            assertEquals(1, current.days);
            ArrayList<View> matches = new ArrayList<>();
            root.findViewsWithText(matches, current.shareText(AppLanguage.RUSSIAN),
                    View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION);
            assertEquals(1, matches.size());
            ImageView preview = (ImageView) matches.get(0);
            Bitmap expected = ShareCardRenderer.renderReport(current, AppLanguage.RUSSIAN);
            try { assertTrue(expected.sameAs(((BitmapDrawable) preview.getDrawable()).getBitmap())); }
            finally { expected.recycle(); }
            findText(root, "‹").performClick();
            assertTrue(next.isEnabled());
            assertTrue(preview.getContentDescription().toString().contains("На этой неделе чеков нет"));
            next.performClick();
            assertFalse(next.isEnabled());
            assertEquals(current.shareText(AppLanguage.RUSSIAN), preview.getContentDescription());
        } finally { report.cancel(); }
        assertEquals(before, preferences.getAll());
    }

    public void testEmptyArchiveReportSharesOnlyOnTapAndNeverUpdatesCounters() throws Throwable {
        preferences.edit().putInt("share_count", 12).putString(AppLanguage.PREFERENCE, "uk").commit();
        Map<String, ?> before = preferences.getAll();
        Instrumentation.ActivityMonitor chooser = getInstrumentation().addMonitor(
                new IntentFilter(Intent.ACTION_CHOOSER), null, true);
        try {
            runTestOnUiThread(() -> {
                try {
                    View archive = (View) invoke("createHistoryView", new Class<?>[]{List.class, Runnable.class},
                            Collections.emptyList(), (Runnable) () -> {});
                    findText(archive, "Закриття зміни").performClick();
                    AlertDialog report = (AlertDialog) getField("shiftReportDialog");
                    assertTrue(report.isShowing());
                    assertEquals(0, chooser.getHits());
                    Button share = report.getButton(AlertDialog.BUTTON_POSITIVE);
                    share.performClick();
                    share.performClick();
                    assertFalse(share.isEnabled());
                } catch (Exception error) { throw new AssertionError(error); }
            });
            long deadline = SystemClock.uptimeMillis() + 5000;
            while (chooser.getHits() == 0 && SystemClock.uptimeMillis() < deadline) SystemClock.sleep(20);
            getInstrumentation().waitForIdleSync();
            assertEquals(1, chooser.getHits());
            assertEquals(before, preferences.getAll());
        } finally { getInstrumentation().removeMonitor(chooser); }
    }

    private Bitmap render(ReceiptArchiveRecord record) throws Exception {
        return (Bitmap) invoke("renderReceiptShareImage", new Class<?>[]{ReceiptArchiveRecord.class}, record);
    }

    private Object invoke(String name, Class<?>[] parameterTypes, Object... arguments) throws Exception {
        Method method = MainActivity.class.getDeclaredMethod(name, parameterTypes);
        method.setAccessible(true);
        return method.invoke(activity, arguments);
    }

    private Object getField(String name) throws Exception {
        Field field = MainActivity.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(activity);
    }

    private void setField(String name, Object value) {
        try {
            Field field = MainActivity.class.getDeclaredField(name);
            field.setAccessible(true);
            field.set(activity, value);
        } catch (ReflectiveOperationException error) {
            throw new AssertionError(error);
        }
    }

    private TextView findText(View root, String text) {
        if (root instanceof TextView && text.contentEquals(((TextView) root).getText())) return (TextView) root;
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) root;
            for (int i = 0; i < group.getChildCount(); i++) {
                TextView result = findText(group.getChildAt(i), text);
                if (result != null) return result;
            }
        }
        return null;
    }

    private <T extends View> T findType(View root, Class<T> type) {
        if (type.isInstance(root)) return type.cast(root);
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) root;
            for (int i = 0; i < group.getChildCount(); i++) {
                T result = findType(group.getChildAt(i), type);
                if (result != null) return result;
            }
        }
        return null;
    }
}

package com.fiscaloracle.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.test.ActivityInstrumentationTestCase2;
import android.test.UiThreadTest;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;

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
            assertTrue(reopened.shareText().contains("[СТОРНО] 1 x Кофе 0.00"));
        } finally {
            original.recycle();
            canceled.recycle();
        }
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

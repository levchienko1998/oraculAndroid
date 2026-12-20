package com.fiscaloracle.app;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.test.ActivityInstrumentationTestCase2;
import android.test.UiThreadTest;
import android.view.View;
import android.widget.ListView;
import android.widget.TextView;

import java.io.ByteArrayInputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Exercises the confirmation boundaries without opening a real document provider. */
@SuppressWarnings("deprecation")
public class ArchiveTransferUiTest extends ActivityInstrumentationTestCase2<MainActivity> {
    private MainActivity activity;
    private SharedPreferences prefs;
    private ReceiptArchiveStore store;

    public ArchiveTransferUiTest() { super(MainActivity.class); }

    @Override protected void setUp() throws Exception {
        super.setUp();
        activity = getActivity();
        prefs = activity.getSharedPreferences("transfer-ui-" + getName(), Context.MODE_PRIVATE);
        prefs.edit().clear().putString(AppLanguage.PREFERENCE, "uk").commit();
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

    public void testLocalPickerIntentsDoNotRequestPersistentAccess() {
        Intent save = ArchiveTransferDialog.documentIntent(true);
        Intent open = ArchiveTransferDialog.documentIntent(false);
        assertEquals(Intent.ACTION_CREATE_DOCUMENT, save.getAction());
        assertEquals(Intent.ACTION_OPEN_DOCUMENT, open.getAction());
        assertEquals("application/json", save.getType());
        assertTrue(save.getStringExtra(Intent.EXTRA_TITLE).endsWith(".json"));
        assertTrue(Arrays.asList(open.getStringArrayExtra(Intent.EXTRA_MIME_TYPES)).contains("application/json"));
        for (Intent intent : new Intent[]{open, save}) {
            assertTrue(intent.hasCategory(Intent.CATEGORY_OPENABLE));
            assertTrue(intent.getBooleanExtra(Intent.EXTRA_LOCAL_ONLY, false));
            assertEquals(0, intent.getFlags() & Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        }
    }

    @UiThreadTest public void testArchiveEntryShowsLocalizedPrivacyWarningEvenInEmptyArchive() throws Exception {
        Method create = MainActivity.class.getDeclaredMethod("createHistoryView", List.class, Runnable.class);
        create.setAccessible(true);
        for (String[] copy : new String[][]{
                {"uk", "Архів із собою", "не зашифровано", "Дозволи й нагадування"},
                {"en", "Archive transfer", "not encrypted", "Permissions and reminders"},
                {"ru", "Архив с собой", "не зашифрован", "Разрешения и напоминания"}}) {
            prefs.edit().putString(AppLanguage.PREFERENCE, copy[0]).commit();
            Map<String, ?> before = prefs.getAll();
            View root = (View) create.invoke(activity, Collections.emptyList(), (Runnable) () -> {});
            ArrayList<View> actions = new ArrayList<>();
            root.findViewsWithText(actions, copy[1], View.FIND_VIEWS_WITH_TEXT);
            assertEquals(1, actions.size());
            actions.get(0).performClick();
            Object ui = field(activity, "archiveTransfer").get(activity);
            ListView menu = dialog(ui).getListView();
            assertEquals(2, menu.getCount());
            menu.performItemClick(menu.getAdapter().getView(0, null, menu), 0, 0);
            AlertDialog warning = dialog(ui);
            String message = message(warning);
            assertTrue(message, message.contains(copy[2]) && message.contains(copy[3]));
            warning.cancel();
            assertEquals(before, prefs.getAll());
        }
    }

    public void testPreviewDoesNotMergeUntilConfirmedAndKeepsLocalFavorite() throws Throwable {
        // Simulate two phones with the same two legacy documents and one incoming receipt.
        store.add("Old receipt", null);
        store.add("Favorite", null);
        store.add("Incoming", null);
        byte[] bytes = ArchiveTransfer.export(prefs);
        prefs.edit().remove(ReceiptArchiveStore.HISTORY).commit();
        store.add("Old receipt", null);
        store.add("Favorite", null);
        store.setFavorite("Favorite", true);
        Map<String, ?> before = prefs.getAll();
        ArchiveTransfer.Preview preview = ArchiveTransfer.preview(prefs, new ByteArrayInputStream(bytes));
        CountDownLatch merged = new CountDownLatch(1);
        ArchiveTransferDialog ui = new ArchiveTransferDialog(activity, prefs, merged::countDown);
        Method confirm = ArchiveTransferDialog.class.getDeclaredMethod("confirmMerge", ArchiveTransfer.Preview.class);
        confirm.setAccessible(true);
        runTestOnUiThread(() -> {
            try {
                confirm.invoke(ui, preview);
                AlertDialog first = dialog(ui);
                String message = message(first);
                assertTrue(message, message.contains("Нових чеків: 1"));
                assertTrue(message, message.contains("Дублікатів: 1"));
                assertTrue(message, message.contains("Конфліктів: 1"));
                first.cancel();
                assertEquals(before, prefs.getAll());
                confirm.invoke(ui, preview);
                dialog(ui).getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            } catch (ReflectiveOperationException error) { throw new AssertionError(error); }
        });
        try {
            assertTrue(merged.await(5, TimeUnit.SECONDS));
            assertEquals(3, store.read().size());
            assertTrue(store.record("Favorite").favorite);
        } finally { runTestOnUiThread(ui::dismiss); }
    }

    private String message(AlertDialog dialog) {
        return ((TextView) dialog.findViewById(android.R.id.message)).getText().toString();
    }

    private AlertDialog dialog(Object ui) throws ReflectiveOperationException {
        return (AlertDialog) field(ui, "dialog").get(ui);
    }

    private Field field(Object owner, String name) throws NoSuchFieldException {
        Field value = owner.getClass().getDeclaredField(name);
        value.setAccessible(true);
        return value;
    }
}

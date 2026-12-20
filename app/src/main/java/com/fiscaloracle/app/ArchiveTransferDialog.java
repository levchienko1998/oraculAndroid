package com.fiscaloracle.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ContentResolver;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.widget.Toast;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/** User-selected local documents only. No storage permission, persistent URI grant or temp copy. */
final class ArchiveTransferDialog {
    private static final int EXPORT = 702;
    private static final int IMPORT = 703;
    private static final String JSON = "application/json";
    private static final String SAVE_ERROR = "Не удалось сохранить файл. Проверьте место и доступ к папке.";
    private static final String READ_ERROR = "Не удалось проверить файл. Выберите неповреждённый архив Оракула в формате JSON.";
    private static final String MERGE_ERROR = "Не удалось объединить архивы. Заново откройте файл и проверьте изменения.";

    private final Activity activity;
    private final SharedPreferences prefs;
    private final Runnable afterMerge;
    private AlertDialog dialog;

    ArchiveTransferDialog(Activity activity, SharedPreferences prefs, Runnable afterMerge) {
        this.activity = activity;
        this.prefs = prefs;
        this.afterMerge = afterMerge;
    }

    private String t(String key) {
        return AppLanguage.selected(prefs).text(key);
    }

    void show() {
        if (dialog != null && dialog.isShowing()) return;
        present(new AlertDialog.Builder(activity)
                .setTitle(t("Архив с собой"))
                .setItems(new String[]{t("Сохранить в файл"), t("Открыть файл")}, (whichDialog, which) -> {
                    if (which == 0) warnBeforeExport();
                    else pickDocument(IMPORT);
                })
                .setNegativeButton(t("ОТМЕНА"), null));
    }

    private void warnBeforeExport() {
        present(new AlertDialog.Builder(activity)
                .setTitle(t("Сохранить в файл"))
                .setMessage(t("Файл JSON не зашифрован. Все, у кого есть доступ к файлу, смогут прочитать весь архив.")
                        + "\n\n" + t("В нём будут тексты чеков, языки и даты, избранное, отменённые позиции, отметки, находки и значок.")
                        + "\n\n" + t("Разрешения и напоминания не переносятся. Выберите надёжное место для файла."))
                .setNegativeButton(t("ОТМЕНА"), null)
                .setPositiveButton(t("Продолжить"), (d, which) -> pickDocument(EXPORT)));
    }

    static Intent documentIntent(boolean save) {
        Intent intent = new Intent(save ? Intent.ACTION_CREATE_DOCUMENT : Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .putExtra(Intent.EXTRA_LOCAL_ONLY, true)
                .setType(save ? JSON : "*/*");
        if (save) {
            intent.putExtra(Intent.EXTRA_TITLE, "FiscalOracle-" + ReceiptArchiveStore.todayKey() + ".json");
        } else {
            // Providers can label a transferred JSON file as plain text or binary.
            intent.putExtra(Intent.EXTRA_MIME_TYPES,
                    new String[]{JSON, "text/json", "text/plain", "application/octet-stream"});
        }
        return intent;
    }

    private void pickDocument(int requestCode) {
        try {
            activity.startActivityForResult(documentIntent(requestCode == EXPORT), requestCode);
        } catch (ActivityNotFoundException | SecurityException error) {
            error("Не удалось открыть системный выбор файла.");
        }
    }

    static boolean handles(int requestCode) {
        return requestCode == EXPORT || requestCode == IMPORT;
    }

    void onDocument(int requestCode, Uri uri) {
        if (!handles(requestCode)) return;
        if (uri == null || !ContentResolver.SCHEME_CONTENT.equals(uri.getScheme())) {
            error(requestCode == EXPORT ? SAVE_ERROR : READ_ERROR);
            return;
        }
        ContentResolver resolver = activity.getContentResolver();
        if (requestCode == EXPORT) {
            runJob("Сохраняем архив…", SAVE_ERROR, () -> {
                byte[] bytes = ArchiveTransfer.export(prefs);
                try (OutputStream output = resolver.openOutputStream(uri, "wt")) {
                    if (output == null) throw new IOException();
                    output.write(bytes);
                }
                return () -> Toast.makeText(activity, t("Архив сохранён в файл"), Toast.LENGTH_SHORT).show();
            });
        } else {
            runJob("Проверяем архив…", READ_ERROR, () -> {
                try (InputStream input = resolver.openInputStream(uri)) {
                    if (input == null) throw new IOException();
                    ArchiveTransfer.Preview preview = ArchiveTransfer.preview(prefs, input);
                    return () -> confirmMerge(preview);
                }
            });
        }
    }

    private void confirmMerge(ArchiveTransfer.Preview preview) {
        present(new AlertDialog.Builder(activity)
                .setTitle(t("Объединить архивы?"))
                .setMessage(t("Новых чеков: ") + preview.added
                        + "\n" + t("Дубликатов: ") + preview.duplicates
                        + "\n" + t("Конфликтов: ") + preview.conflicts
                        + "\n\n" + t("Добавим новые чеки и находки. Дубликаты пропустим.")
                        + "\n\n" + t("При конфликте сохраним данные на этом телефоне. Чек дня не изменится."))
                .setNegativeButton(t("ОТМЕНА"), null)
                .setPositiveButton(t("Объединить"), (d, which) -> {
                    if (dialog != d) return;
                    // The preview contains the validated snapshot; never reopen the file on approval.
                    runJob("Объединяем архивы…", MERGE_ERROR, () -> {
                        ArchiveTransfer.merge(prefs, preview);
                        return () -> {
                            afterMerge.run();
                            Toast.makeText(activity, t("Добавлено чеков: ") + preview.added,
                                    Toast.LENGTH_SHORT).show();
                        };
                    });
                }));
    }

    private interface Job {
        Runnable run() throws IOException;
    }

    private void runJob(String status, String failure, Job job) {
        AlertDialog progress = present(new AlertDialog.Builder(activity)
                .setMessage(t(status)).setCancelable(false));
        new Thread(() -> {
            Runnable result;
            try {
                result = job.run();
            } catch (ArchiveTransfer.UnsupportedVersion unsupported) {
                result = () -> error("Эта версия архива не поддерживается. Проверьте обновления приложения.");
            } catch (IOException | SecurityException | IllegalArgumentException | IllegalStateException e) {
                result = () -> error(failure);
            }
            Runnable complete = result;
            activity.runOnUiThread(() -> {
                if (dialog != progress || activity.isDestroyed() || activity.isFinishing()) return;
                progress.dismiss();
                complete.run();
            });
        }, "archive-file").start();
    }

    private void error(String message) {
        present(new AlertDialog.Builder(activity)
                .setTitle(t("Архив с собой"))
                .setMessage(t(message))
                .setPositiveButton(t("Закрыть"), null));
    }

    private AlertDialog present(AlertDialog.Builder builder) {
        dialog = builder.create();
        dialog.setOnDismissListener(closed -> {
            if (dialog == closed) dialog = null;
        });
        dialog.show();
        return dialog;
    }

    void dismiss() {
        if (dialog != null) dialog.dismiss();
        dialog = null;
    }
}

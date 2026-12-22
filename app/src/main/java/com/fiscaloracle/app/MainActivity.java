package com.fiscaloracle.app;

import android.Manifest;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.app.TimePickerDialog;
import android.content.res.ColorStateList;
import android.content.ClipData;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.RoundedCorner;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

public class MainActivity extends Activity {
    private static final int NOTIFICATION_PERMISSION = 701;
    private static final String KEY_HISTORY = "history";
    private static final String KEY_RECENT_ITEMS = "recent_items";
    private static final String KEY_RETURNED_ITEMS = "returned_items";
    private static final String KEY_LIKED_ITEMS = "liked_items";
    private static final String KEY_RECENT_THEMES = "recent_themes";
    private static final String KEY_RECENT_PREDICTIONS = "recent_predictions";
    private static final String KEY_RECENT_WISHES = "recent_wishes";
    private static final String KEY_RECENT_RARE_TYPES = "recent_rare_types";
    private static final String KEY_RECENT_RARE_PREDICTIONS_PREFIX = "recent_rare_predictions_";
    private static final String KEY_DAILY_RECEIPT_COUNT = "daily_receipt_count";
    private static final String KEY_EXTRA_RECEIPT_COUNT = "extra_receipt_count";
    private static final String KEY_RARE_RECEIPT_COUNT = "rare_receipt_count";
    private static final String KEY_SHARE_COUNT = "share_count";
    private static final String KEY_RARE_SHARE_COUNT = "rare_share_count";
    private static final String KEY_GENERATED_TONE_PREFIX = "generated_tone_";
    private static final String KEY_SHARED_TONE_PREFIX = "shared_tone_";
    private static final String KEY_THEME_SCORE_PREFIX = "theme_score_";
    private static final String KEY_ANOMALY_COUNT_PREFIX = "anomaly_count_";
    private static final String KEY_ANOMALY_LAST_DATE_PREFIX = "anomaly_last_date_";
    private static final String KEY_ANOMALY_COLLECTION_MIGRATED = "anomaly_collection_checked_v2";
    private static final String KEY_ANOMALY_BADGE = "anomaly_badge";
    private static final String KEY_VIBRATION_ENABLED = "vibration_enabled";
    private static final String KEY_PRINT_SPEED = "print_speed";
    private static final String KEY_SHOW_OFFERS = "show_offers";
    private static final String KEY_REDUCE_MOTION = "reduce_motion";
    private static final String KEY_PRINTER_SOUND = "printer_sound_enabled";
    private static final String PRINT_SPEED_SLOW = "slow";
    private static final String PRINT_SPEED_NORMAL = "normal";
    private static final String PRINT_SPEED_INSTANT = "instant";
    private static final int RECENT_PREDICTION_LIMIT = 30;
    private static final int RECENT_RARE_PREDICTION_LIMIT = 10;
    private static final int RECENT_RARE_TYPE_LIMIT = 2;
    private static final int RECENT_ITEM_LIMIT = 45;
    private static final int RETURNED_ITEM_LIMIT = 30;
    private static final int LIKED_ITEM_LIMIT = 30;
    private static final int RECENT_THEME_LIMIT = 2;
    private static final int GENERAL_RECEIPT_WEIGHT = 125;
    private static final int BASE_THEME_WEIGHT = 10;
    private static final int THEME_SCORE_STEP_WEIGHT = 3;
    private static final int DISCOUNT_PROBE_CHANCE_PERCENT = 45;
    private static final int THEME_SCORE_MIN = -4;
    private static final int THEME_SCORE_MAX = 8;

    private static final int COLOR_BG = Color.rgb(22, 22, 21);
    private static final int COLOR_PANEL = Color.rgb(42, 41, 38);
    private static final int COLOR_PAPER = Color.rgb(255, 248, 232);
    private static final int COLOR_INK = Color.rgb(28, 26, 22);
    private static final int COLOR_MUTED = Color.rgb(196, 190, 178);
    private static final int COLOR_RED = Color.rgb(233, 79, 55);
    private static final int COLOR_TEAL = Color.rgb(46, 196, 182);

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();

    private SharedPreferences prefs;
    private ReceiptArchiveStore archiveStore;
    private AlertDialog historyDialog;
    private Dialog settingsDialog;
    private ArchiveTransferDialog archiveTransfer;
    private SharePreviewDialog sharePreview;
    private Dialog anomalyGallery;
    private AlertDialog outcomeDialog;
    private AlertDialog shiftReportDialog;
    private Runnable refreshArchiveDay;
    private TextView terminalBadge;
    private final EnumMap<AppLanguage, ReceiptContent> contentByLanguage = new EnumMap<>(AppLanguage.class);
    private ReceiptContent content;
    private AppLanguage activeLanguage;
    private ReceiptCanvasView receiptView;
    private TextView statusText;
    private TextView printerLabel;
    private LinearLayout terminalRoot;
    private TextView terminalTitle;
    private FrameLayout printer;
    private View garland;
    private FateStore displayedStore;
    private Button wishButton;
    private AlertDialog invitation;
    private Button visibleThemeButton;
    private Runnable refreshDailySettings;
    private ScrollView receiptScroll;
    private Button dailyButton;
    private Button askButton;
    private AlertDialog askDialog;
    private ImageButton extraButton;
    private ImageButton shareButton;
    private ImageButton cancelButton;
    private ImageButton historyButton;
    private ImageButton settingsButton;
    private LinearLayout receiptActions;
    private Button tearButton;
    private PrinterFeedback printerFeedback;
    private int printGeneration;
    private boolean foreground;
    private boolean isTearing;

    private String currentReceipt = "";
    private final StringBuilder displayedReceiptBuilder = new StringBuilder();
    private boolean isPrinting = false;
    private final Runnable refreshDay = new Runnable() {
        @Override public void run() {
            if (dailyButton != null) updateButtons();
            if (refreshArchiveDay != null) refreshArchiveDay.run();
            handler.postDelayed(this, 30_000L);
        }
    };

    private enum RareReceiptType {
        PAYMENT_DECLINED("A-01", "Оплата отклонена", ReceiptVisualStyle.DECLINED, 0xffff8c73),
        FATE_REFUND("A-02", "Возврат судьбы", ReceiptVisualStyle.REFUND, COLOR_TEAL),
        FUTURE_RECEIPT("A-03", "Чек из будущего", ReceiptVisualStyle.FUTURE, 0xff85ccff),
        SERVICE_DOCUMENT("A-04", "Служебный документ", ReceiptVisualStyle.SERVICE, 0xffebc236),
        NOT_FOR_YOU("A-05", "Документ не для вас", ReceiptVisualStyle.CLASSIFIED, 0xffd1b3ff);

        final String code;
        final String title;
        final ReceiptVisualStyle style;
        final int badgeColor;

        int icon() {
            switch (this) {
                case PAYMENT_DECLINED: return R.drawable.badge_declined;
                case FATE_REFUND: return R.drawable.badge_refund;
                case FUTURE_RECEIPT: return R.drawable.badge_future;
                case SERVICE_DOCUMENT: return R.drawable.badge_service;
                case NOT_FOR_YOU: return R.drawable.badge_secret;
                default: throw new AssertionError(this);
            }
        }

        RareReceiptType(String code, String title, ReceiptVisualStyle style, int badgeColor) {
            this.code = code;
            this.title = title;
            this.style = style;
            this.badgeColor = badgeColor;
        }
    }

    private enum ReceiptVisualStyle {
        REGULAR(
                COLOR_PAPER,
                COLOR_INK,
                COLOR_RED,
                Color.rgb(95, 88, 75),
                Color.rgb(89, 82, 70),
                Color.rgb(150, 139, 119),
                ""
        ),
        DECLINED(
                Color.rgb(255, 241, 236),
                Color.rgb(48, 28, 25),
                Color.rgb(198, 44, 44),
                Color.rgb(112, 77, 70),
                Color.rgb(154, 82, 72),
                Color.rgb(198, 44, 44),
                "ОТКАЗ"
        ),
        REFUND(
                Color.rgb(239, 250, 241),
                Color.rgb(25, 52, 42),
                Color.rgb(30, 125, 87),
                Color.rgb(76, 104, 91),
                Color.rgb(107, 146, 126),
                Color.rgb(30, 125, 87),
                "ВОЗВРАТ"
        ),
        FUTURE(
                Color.rgb(238, 247, 252),
                Color.rgb(23, 45, 61),
                Color.rgb(32, 111, 157),
                Color.rgb(76, 104, 122),
                Color.rgb(104, 145, 168),
                Color.rgb(32, 111, 157),
                "ИЗ БУДУЩЕГО"
        ),
        SERVICE(
                Color.rgb(246, 245, 240),
                Color.rgb(37, 38, 39),
                Color.rgb(82, 84, 86),
                Color.rgb(102, 104, 105),
                Color.rgb(144, 145, 142),
                Color.rgb(82, 84, 86),
                "СЛУЖЕБНО"
        ),
        CLASSIFIED(
                Color.rgb(242, 239, 230),
                Color.rgb(20, 20, 18),
                Color.rgb(196, 48, 41),
                Color.rgb(74, 72, 66),
                Color.rgb(37, 37, 34),
                Color.rgb(20, 20, 18),
                "СЕКРЕТНО"
        );

        final int paperColor;
        final int inkColor;
        final int accentColor;
        final int mutedColor;
        final int separatorColor;
        final int borderColor;
        final String stampText;

        ReceiptVisualStyle(int paperColor, int inkColor, int accentColor, int mutedColor,
                           int separatorColor, int borderColor, String stampText) {
            this.paperColor = paperColor;
            this.inkColor = inkColor;
            this.accentColor = accentColor;
            this.mutedColor = mutedColor;
            this.separatorColor = separatorColor;
            this.borderColor = borderColor;
            this.stampText = stampText;
        }

        int paperFor(FateStore store) { return store == FateStore.CLASSIC ? paperColor : store.paper; }
        int inkFor(FateStore store) { return store == FateStore.CLASSIC ? inkColor : store.ink; }
        int accentFor(FateStore store) {
            // Keep each anomaly's own stamp and accent on top of the chosen paper.
            return this == REGULAR && store != FateStore.CLASSIC ? store.accent : accentColor;
        }
    }

    private enum Tone {
        POSITIVE("positive"),
        NEUTRAL("neutral"),
        NEGATIVE("negative");

        final String key;

        Tone(String key) {
            this.key = key;
        }
    }

    private static final RareReceiptType[] RARE_RECEIPT_TYPES = RareReceiptType.values();
    private static final ToneWeights ITEM_TONE_WEIGHTS = new ToneWeights(25, 55, 20);
    private static final ToneWeights PREDICTION_TONE_WEIGHTS = new ToneWeights(35, 50, 15);

    private static final String[] DECLINE_REASONS = {
            "диван уже авторизован",
            "внутренний лимит драматизма исчерпан",
            "операция требует меньше героизма",
            "баланс тревоги временно отрицательный",
            "система не нашла подтверждения панике",
            "пользователь слишком давно не ел",
            "срок действия сомнений истек",
            "операция выглядит важнее, чем является"
    };

    private static final String[] FUTURE_WARNINGS = {
            "Завтрашняя версия тебя просит не спорить с очевидным.",
            "Через несколько дней эта проблема станет короче на один глубокий вдох.",
            "Будущее сообщает: часть тревоги была куплена без необходимости.",
            "Один случайный поворот окажется не ошибкой, а короткой дорогой.",
            "Позднее ты поймешь, что сегодня сделал больше, чем заметил.",
            "Будущее просит сохранить чек и не делать выводы на пустой батарее.",
            "Один ответ придет позже, но зато без лишнего шума.",
            "Скоро выяснится, что план Б был не запасным, а нормальным."
    };

    private static final String[] SERVICE_ACTS = {
            "зафиксирован факт движения вперед",
            "пользователь продолжает функционировать",
            "самокритика превышала рекомендованную дозировку",
            "день признан странным, но пригодным",
            "внутренняя комиссия разрешила паузу",
            "прогресс обнаружен в малой упаковке",
            "план принят с пометкой 'как получится'",
            "тревога отправлена на дополнительную проверку"
    };

    private static final String[] CLASSIFIED_LINES = {
            "[ЗАСЕКРЕЧЕНО]",
            "[СКРЫТО ДО ВЕЧЕРА]",
            "[НЕДОСТАТОЧНО ДОСТУПА]",
            "[РАЗДЕЛ ЗАМЯТ]",
            "[ЧЕК ЧАСТИЧНО ПОВРЕЖДЕН]",
            "[ДАННЫЕ УШЛИ НА ОБЕД]",
            "[СТРОКА ПЕРЕЖИВАЕТ]",
            "[ИНФОРМАЦИЯ НЕ ГОТОВА]"
    };

    private static final String[] CLASSIFIED_PREDICTIONS = {
            "Не вся информация тебе нужна. Часть дня справится без отчета.",
            "Главное скрыто не потому, что опасно, а потому что еще не созрело.",
            "Если знак закрыт черной полосой, возможно, он просто отдыхает.",
            "Сегодня достаточно знать следующий шаг. Остальное пусть нервничает без тебя.",
            "Часть правды будет выдана позже, когда перестанет выглядеть драматично.",
            "Не расшифровывай всё подряд. Некоторые странности работают лучше молча."
    };

    private static final String[] DEFAULT_PAYMENT_DECLINED_PREDICTIONS = {
            "Операция отклонена, потому что лишняя тревога не прошла проверку.",
            "Касса отказалась списывать с тебя еще один повод переживать.",
            "Сегодня можно не оплачивать чужую срочность."
    };

    private static final String[] DEFAULT_FATE_REFUND_PREDICTIONS = {
            "Сегодня можно вернуть одну лишнюю претензию к себе. Упаковка не требуется.",
            "Тревога возвращена поставщику, потому что не подошла по размеру.",
            "Старый страх принят обратно без объяснительной."
    };

    private static final String[] DEFAULT_SERVICE_DOCUMENT_PREDICTIONS = {
            "Не всё важное выглядит как событие. Некоторые победы проходят по внутренним документам.",
            "Комиссия признала день странным, но пригодным для дальнейшего использования.",
            "Внутренний отдел качества одобрил маленький прогресс."
    };

    private static final String[] DEFAULT_SHOPS = {
            "Аптека тревожных мыслей",
            "Ларек надежды",
            "Супермаркет странных решений",
            "АЗС жизненной энергии",
            "Кофейня прокрастинации",
            "Строймаркет самооценки",
            "Ночной киоск случайностей",
            "Канцелярия неизбежного",
            "Отдел мелких побед",
            "Буфет почти нормального дня"
    };

    private static final String[] DEFAULT_CASHIERS = {
            "Вселенная",
            "Смена N 404",
            "Случайный отдел",
            "Терминал B",
            "Оператор настроения",
            "Дежурная вероятность"
    };

    private static final String[] DEFAULT_ITEMS = {
            "Неловкий разговор",
            "Маленькая победа",
            "Сомнительное решение",
            "Кофе как жизненная опора",
            "Пять минут уверенности",
            "Пакет для планов",
            "Тревога без сахара",
            "Скидка на драму",
            "Запасной аргумент",
            "Невидимый дедлайн",
            "Случайная удача",
            "Пауза между мыслями",
            "Бонус за терпение",
            "Недосказанность",
            "Шанс все переиграть",
            "Возврат к себе",
            "Лишняя вкладка в голове",
            "Мотивация, 1 шт",
            "Теплый знак",
            "Почти план"
    };

    private static final String[] DEFAULT_MOODS = {
            "терпимо",
            "сомнительно",
            "почти нормально",
            "можно жить",
            "без сдачи",
            "на удивление ровно",
            "чуть лучше, чем казалось",
            "требует кофе"
    };

    private static final String[] DEFAULT_PREDICTIONS = {
            "Сегодня не спорь с техникой. Она в настроении.",
            "Если день начался странно, возможно, он просто прогревается.",
            "Не принимай важные решения на голодный процессор.",
            "Сдача будет выдана вниманием. Мелкими.",
            "Вероятность маленькой победы повышена после второго кофе.",
            "Один человек сегодня скажет глупость. Это может быть кто угодно. Даже не ты.",
            "Не ищи знак. Ты уже держишь чек.",
            "Удача рядом, но она пока выбирает пакет.",
            "Сегодня можно отложить тревогу. Гарантия действует до вечера.",
            "Ваше будущее оплачено бонусами. Частично.",
            "Если план развалится, назови это тестовой версией.",
            "Важная мысль придет не вовремя, но зато эффектно.",
            "Сегодня лучше не доверять вещам, которые сами открываются в браузере.",
            "Твоя продуктивность ушла на обед. Она обещала вернуться.",
            "Кто-то оценит твою выдержку. Возможно, это будешь ты.",
            "Не торопи события. Они и так без расписания.",
            "Один маленький шаг сегодня будет выглядеть подозрительно взрослым.",
            "Все будет не идеально, зато с характером.",
            "День выдаст сдачу странным способом.",
            "Не выбрасывай случайную идею. Она еще может притвориться планом.",
            "Сегодня тебе положена скидка на самокритику.",
            "Если что-то не получается, сделай вид, что это интерактив.",
            "Хорошая новость придет в обычной упаковке.",
            "Сегодня можно быть человеком, а не проектом.",
            "Твое терпение почти накопило кэшбэк."
    };

    private static final String[] DEFAULT_RARE_NOTES = {
            "РЕДКИЙ ЧЕК: касса моргнула первой.",
            "Дубликат тревоги аннулирован вручную.",
            "Возврат судьбы одобрен без очереди.",
            "Этот чек не должен был напечататься, но ему стало интересно.",
            "Предчек из будущего просит не паниковать заранее."
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = ReceiptArchiveStore.preferences(this);
        activeLanguage = language();
        printerFeedback = new PrinterFeedback(this);
        archiveStore = new ReceiptArchiveStore(prefs);
        content = contentForLanguage(activeLanguage);
        migrateAnomalyCollection();
        buildUi();
        enterImmersiveMode();
        if (DailyReminder.OPEN_DAILY.equals(getIntent().getAction())) restoreTodayReceipt();
        else restoreRoll(archiveStore.lastPrintedToday(todayKey()));
        updateButtons();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (!DailyReminder.OPEN_DAILY.equals(intent.getAction())) return;
        if (settingsDialog != null) settingsDialog.dismiss();
        if (askDialog != null) askDialog.dismiss();
        if (invitation != null) invitation.dismiss();
        settlePrinter();
        receiptView.resetReceiptInteractions();
        restoreTodayReceipt();
        receiptScroll.scrollTo(0, 0);
        updateButtons();
    }

    @Override
    protected void onPause() {
        foreground = false;
        settlePrinter();
        handler.removeCallbacks(refreshDay);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (settingsDialog != null) settingsDialog.dismiss();
        if (archiveTransfer != null) archiveTransfer.dismiss();
        if (historyDialog != null) historyDialog.dismiss();
        if (askDialog != null) askDialog.dismiss();
        if (invitation != null) invitation.dismiss();
        if (outcomeDialog != null) outcomeDialog.dismiss();
        if (shiftReportDialog != null) shiftReportDialog.dismiss();
        if (sharePreview != null) sharePreview.dismiss();
        if (anomalyGallery != null) anomalyGallery.dismiss();
        cancelPrinterEffects();
        printerFeedback.release();
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override
    protected void onResume() {
        super.onResume();
        foreground = true;
        if (activeLanguage != language()) reloadLanguage();
        DailyReminder.reconcile(this, prefs);
        if (refreshDailySettings != null) refreshDailySettings.run();
        DailyWidget.refresh(this);
        if (prefs.getBoolean(KEY_PRINTER_SOUND, false)) printerFeedback.warmUp();
        enterImmersiveMode();
        handler.removeCallbacks(refreshDay);
        handler.post(refreshDay);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            enterImmersiveMode();
        } else if (printerFeedback != null) settlePrinter();
    }

    private AppLanguage language() { return AppLanguage.selected(prefs); }

    private String t(String russian) { return language().text(russian); }

    private void changeLanguage(String preference) {
        if (!AppLanguage.SYSTEM.equals(preference)
                && !"ru".equals(preference) && !"en".equals(preference) && !"uk".equals(preference)) return;
        prefs.edit().putString(AppLanguage.PREFERENCE, preference).apply();
        reloadLanguage();
        DailyWidget.refresh(this);
    }

    private void reloadLanguage() {
        settlePrinter();
        activeLanguage = language();
        content = contentForLanguage(activeLanguage);
        // Rebuild translated controls, never the original saved receipt text or metadata.
        buildUi();
        receiptView.setReceipt(currentReceipt.isEmpty() ? blankReceipt() : currentReceipt);
        statusText.setVisibility(View.GONE);
        refreshReceiptExtras(false);
        updateButtons();
    }

    private ReceiptContent contentForReceipt(String receipt) {
        return contentForLanguage(AppLanguage.forReceipt(receipt));
    }

    private ReceiptContent contentForLanguage(AppLanguage language) {
        ReceiptContent cached = contentByLanguage.get(language);
        if (cached == null) {
            cached = ReceiptContent.load(this, language);
            contentByLanguage.put(language, cached);
        }
        return cached;
    }

    @SuppressWarnings("deprecation")
    private void enterImmersiveMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams attributes = getWindow().getAttributes();
            attributes.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(attributes);
        }
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        );
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        terminalRoot = root;
        displayedStore = null;
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(10), dp(4), dp(10), dp(10));

        FrameLayout topControls = new FrameLayout(this);
        LinearLayout.LayoutParams topControlsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(44)
        );
        root.addView(topControls, topControlsParams);

        historyButton = makeIconButton(
                android.R.drawable.ic_menu_recent_history,
                t("Архив чеков"),
                Color.rgb(49, 48, 44),
                Color.rgb(242, 199, 66)
        );
        historyButton.setBackground(terminalKey(
                Color.rgb(49, 48, 44),
                Color.rgb(31, 30, 28),
                Color.rgb(124, 117, 103)
        ));
        historyButton.setPadding(dp(11), dp(11), dp(11), dp(11));
        FrameLayout.LayoutParams historyParams = new FrameLayout.LayoutParams(
                dp(42),
                dp(42),
                Gravity.START | Gravity.CENTER_VERTICAL
        );
        topControls.addView(historyButton, historyParams);

        settingsButton = makeIconButton(
                android.R.drawable.ic_menu_preferences,
                t("Настройки"),
                Color.rgb(49, 48, 44),
                Color.rgb(231, 228, 218)
        );
        settingsButton.setBackground(terminalKey(
                Color.rgb(49, 48, 44),
                Color.rgb(31, 30, 28),
                Color.rgb(124, 117, 103)
        ));
        settingsButton.setPadding(dp(11), dp(11), dp(11), dp(11));
        FrameLayout.LayoutParams settingsParams = new FrameLayout.LayoutParams(
                dp(42),
                dp(42),
                Gravity.END | Gravity.CENTER_VERTICAL
        );
        topControls.addView(settingsButton, settingsParams);

        wishButton = makeButton("", FateStore.NEW_YEAR.ink, NewYearLights.GOLD);
        wishButton.setTextSize(14);
        wishButton.setOnClickListener(view -> {
            if (FateStore.selected(prefs) == FateStore.NEW_YEAR) printWishReceipt();
            else showShopInvitation();
        });
        FrameLayout.LayoutParams wishParams = new FrameLayout.LayoutParams(-2, dp(42), Gravity.CENTER);
        wishParams.setMargins(dp(50), 0, dp(50), 0);
        topControls.addView(wishButton, wishParams);

        LinearLayout brand = new LinearLayout(this);
        brand.setGravity(Gravity.CENTER);
        brand.setMinimumHeight(dp(44));
        brand.setContentDescription(t("Открыть коллекцию и выбрать значок"));
        brand.setFocusable(true);
        brand.setOnClickListener(v -> {
            if (!isPrinting && !isTearing) showAnomalyCollection(() -> {});
        });
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleParams.bottomMargin = dp(2);
        root.addView(brand, titleParams);

        TextView title = new TextView(this);
        terminalTitle = title;
        title.setText(t("ФИСКАЛЬНЫЙ ОРАКУЛ"));
        title.setTextSize(21);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        title.setCompoundDrawablesWithIntrinsicBounds(0, 0, android.R.drawable.arrow_down_float, 0);
        title.setCompoundDrawablePadding(dp(5));
        brand.addView(title, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        terminalBadge = archiveText("", 12, Typeface.BOLD, COLOR_INK);
        terminalBadge.setPadding(dp(8), dp(3), dp(8), dp(3));
        terminalBadge.setRotation(-5f);
        LinearLayout.LayoutParams badgeParams = new LinearLayout.LayoutParams(-2, -2);
        badgeParams.setMarginStart(dp(9));
        brand.addView(terminalBadge, badgeParams);
        refreshTerminalBadge();

        statusText = new TextView(this);
        statusText.setTextColor(COLOR_MUTED);
        statusText.setTextSize(12);
        statusText.setGravity(Gravity.CENTER);
        statusText.setVisibility(View.GONE);
        LinearLayout.LayoutParams statusParams = matchWrap();
        statusParams.setMargins(0, 0, 0, dp(8));
        root.addView(statusText, statusParams);

        printer = new FrameLayout(this);
        printer.setContentDescription(t("Магазины судьбы"));
        printer.setOnClickListener(v -> {
            if (!isPrinting && !isTearing) storePicker(null).show();
        });
        LinearLayout.LayoutParams printerParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(50)
        );
        printerParams.setMargins(0, 0, 0, dp(10));
        root.addView(printer, printerParams);

        garland = new View(this) {
            @Override protected void onDraw(Canvas canvas) {
                NewYearLights.draw(canvas, getWidth(), getHeight());
            }
        };
        printer.addView(garland, new FrameLayout.LayoutParams(-1, dp(15)));

        printerLabel = new TextView(this);
        printerLabel.setTextColor(Color.WHITE);
        printerLabel.setGravity(Gravity.CENTER);
        printerLabel.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        printerLabel.setTextSize(12);
        printer.addView(printerLabel, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        View printerSlot = new View(this);
        printerSlot.setBackground(rounded(Color.rgb(9, 9, 8), 3));
        FrameLayout.LayoutParams slotParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(6),
                Gravity.BOTTOM
        );
        slotParams.setMargins(dp(20), 0, dp(20), dp(7));
        printer.addView(printerSlot, slotParams);

        receiptScroll = new ReceiptScroll();
        receiptScroll.setFillViewport(true);
        receiptScroll.setClipToOutline(false);
        receiptScroll.setClipToPadding(false);
        LinearLayout.LayoutParams receiptParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
        );
        receiptParams.setMargins(0, 0, 0, dp(12));
        root.addView(receiptScroll, receiptParams);

        receiptView = new ReceiptCanvasView();
        receiptScroll.addView(receiptView, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        tearButton = makeButton(t("ОТОРВАТЬ ЧЕК  →"), COLOR_PANEL, COLOR_MUTED);
        tearButton.setTextSize(11);
        tearButton.setContentDescription(t("Оторвать чек. Проведите вправо или нажмите. Чек останется в архиве."));
        tearButton.setOnClickListener(view -> tearReceipt());
        configureTearGesture();
        root.addView(tearButton, new LinearLayout.LayoutParams(-1, dp(44)));

        LinearLayout printActions = new LinearLayout(this);
        printActions.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(printActions, matchWrap());
        dailyButton = makeButton(t("Пробить чек дня"), COLOR_RED, Color.WHITE);
        dailyButton.setPadding(dp(6), dp(6), dp(6), dp(6));
        LinearLayout.LayoutParams dailyParams = new LinearLayout.LayoutParams(0, -1, 1f);
        dailyParams.setMarginEnd(dp(6));
        printActions.addView(dailyButton, dailyParams);

        askButton = makeButton("?  " + t("Спроси кассу"), COLOR_PANEL, COLOR_TEAL);
        askButton.setPadding(dp(6), dp(6), dp(6), dp(6));
        askButton.setBackground(terminalKey(COLOR_PANEL, Color.rgb(31, 30, 28), COLOR_TEAL));
        askButton.setContentDescription(t("Спроси кассу"));
        printActions.addView(askButton, new LinearLayout.LayoutParams(0, -1, 1f));

        receiptActions = new LinearLayout(this);
        receiptActions.setOrientation(LinearLayout.HORIZONTAL);
        receiptActions.setGravity(Gravity.CENTER_VERTICAL);
        receiptActions.setPadding(dp(4), dp(4), dp(4), dp(4));
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(60)
        );
        root.addView(receiptActions, rowParams);

        cancelButton = makeIconButton(
                android.R.drawable.ic_menu_close_clear_cancel,
                t("ОХРАНА, ОТМЕНА!"),
                Color.rgb(199, 61, 50),
                Color.WHITE
        );
        cancelButton.setBackground(terminalKey(
                Color.rgb(199, 61, 50),
                Color.rgb(151, 42, 36),
                Color.rgb(238, 104, 91)
        ));
        cancelButton.setPadding(dp(14), dp(14), dp(14), dp(14));
        receiptActions.addView(cancelButton, terminalButtonParams(0, dp(3)));

        shareButton = makeIconButton(
                android.R.drawable.ic_menu_share,
                t("Поделиться чеком"),
                Color.rgb(235, 194, 54),
                COLOR_INK
        );
        shareButton.setBackground(terminalKey(
                Color.rgb(235, 194, 54),
                Color.rgb(186, 145, 34),
                Color.rgb(255, 220, 92)
        ));
        shareButton.setPadding(dp(14), dp(14), dp(14), dp(14));
        receiptActions.addView(shareButton, terminalButtonParams(dp(3), dp(3)));

        extraButton = makeIconButton(
                android.R.drawable.ic_menu_add,
                t("Пробить еще чек"),
                Color.rgb(62, 159, 87),
                Color.WHITE
        );
        extraButton.setBackground(terminalKey(
                Color.rgb(62, 159, 87),
                Color.rgb(43, 121, 65),
                Color.rgb(106, 196, 128)
        ));
        extraButton.setPadding(dp(14), dp(14), dp(14), dp(14));
        receiptActions.addView(extraButton, terminalButtonParams(dp(3), 0));

        dailyButton.setOnClickListener(view -> printDailyReceipt());
        askButton.setOnClickListener(view -> showAskDialog());
        extraButton.setOnClickListener(view -> printExtraReceipt());
        shareButton.setOnClickListener(view -> shareReceipt());
        cancelButton.setOnClickListener(view -> showCancelDialog());
        historyButton.setOnClickListener(view -> showHistory());
        settingsButton.setOnClickListener(view -> showSettingsDialog());

        setContentView(root);
        applyAdaptiveTopInsets(root, topControls);
        root.post(root::requestApplyInsets);
    }

    @SuppressWarnings("deprecation")
    private void applyAdaptiveTopInsets(LinearLayout root, FrameLayout topControls) {
        root.setOnApplyWindowInsetsListener((target, insets) -> {
            int baseHorizontal = dp(10);
            int baseTop = dp(4);
            int baseBottom = dp(10);
            int buttonSize = dp(42);
            int bandHeight = dp(44);
            int cutoutBottom = 0;
            int leftInset = 0;
            int rightInset = 0;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                    && insets.getDisplayCutout() != null) {
                android.view.DisplayCutout cutout = insets.getDisplayCutout();
                cutoutBottom = cutout.getSafeInsetTop();
                leftInset = cutout.getSafeInsetLeft();
                rightInset = cutout.getSafeInsetRight();
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    leftInset = Math.max(leftInset, cutout.getWaterfallInsets().left);
                    rightInset = Math.max(rightInset, cutout.getWaterfallInsets().right);
                }
            }

            int leftControlPadding = Math.max(0, leftInset - baseHorizontal);
            int rightControlPadding = Math.max(0, rightInset - baseHorizontal);
            int topPadding = baseTop;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                int screenWidth = getResources().getDisplayMetrics().widthPixels;
                RoundedCorner topLeft = insets.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT);
                RoundedCorner topRight = insets.getRoundedCorner(RoundedCorner.POSITION_TOP_RIGHT);
                int leftButtonEdge = baseHorizontal + leftControlPadding;
                int rightButtonEdge = screenWidth - baseHorizontal - rightControlPadding;
                int cornerBoundary = Math.max(
                        roundedCornerTopBoundary(topLeft, leftButtonEdge),
                        roundedCornerTopBoundary(topRight, rightButtonEdge)
                );
                int buttonOffsetInBand = Math.max(0, (bandHeight - buttonSize) / 2);
                topPadding = Math.max(baseTop,
                        cornerBoundary + dp(2) - buttonOffsetInBand);
            } else if (cutoutBottom > 0) {
                topPadding = Math.max(baseTop, dp(8));
            }

            // The optional center key needs to clear a notch as well as the two corner controls.
            if (wishButton.getVisibility() == View.VISIBLE && cutoutBottom > 0) {
                topPadding = Math.max(topPadding, cutoutBottom + dp(2));
            }
            bandHeight = Math.max(bandHeight, cutoutBottom + dp(6) - topPadding);
            root.setPadding(baseHorizontal, topPadding, baseHorizontal, baseBottom);
            topControls.setPadding(leftControlPadding, 0, rightControlPadding, 0);

            ViewGroup.LayoutParams params = topControls.getLayoutParams();
            if (params.height != bandHeight) {
                params.height = bandHeight;
                topControls.setLayoutParams(params);
            }
            return insets;
        });
    }

    @android.annotation.TargetApi(Build.VERSION_CODES.S)
    private int roundedCornerTopBoundary(RoundedCorner corner, int horizontalEdge) {
        if (corner == null || corner.getRadius() <= 0) {
            return 0;
        }
        float deltaX = horizontalEdge - corner.getCenter().x;
        float radius = corner.getRadius();
        if (Math.abs(deltaX) >= radius) {
            return 0;
        }
        return Math.max(0, Math.round(
                corner.getCenter().y - (float) Math.sqrt(radius * radius - deltaX * deltaX)
        ));
    }

    private void restoreTodayReceipt() {
        restoreRoll(ReceiptArchiveStore.dailyReceipt(prefs, todayKey()));
    }

    private void restoreRoll(String receipt) {
        currentReceipt = receipt;
        receiptView.setReceipt(currentReceipt.isEmpty() ? blankReceipt() : currentReceipt);
        statusText.setVisibility(View.GONE);
        refreshReceiptExtras(false);
    }

    private void printDailyReceipt() {
        if (isPrinting || isTearing) {
            return;
        }

        String today = todayKey();
        if (!ReceiptArchiveStore.dailyReceipt(prefs, today).isEmpty()) {
            settlePrinter();
            restoreTodayReceipt();
            updateButtons();
            return;
        }

        String receipt = generateReceipt(true);
        if (!saveToArchive(receipt, today)) return;
        DailyWidget.refresh(this);
        printReceipt(receipt, t("печатаю чек дня"));
    }

    private void showShopInvitation() {
        if (isPrinting || isTearing || invitation != null || !NewYear.shouldInvite(prefs, Calendar.getInstance())) return;
        invitation = new AlertDialog.Builder(this)
                .setTitle(FateStore.NEW_YEAR.title(language()))
                .setMessage(t("Праздничная касса, новые товары и отдельный чек желаний. Сменить магазин можно в настройках."))
                .setPositiveButton(t("Выбрать"), (dialog, which) -> chooseStore(FateStore.NEW_YEAR))
                .setNegativeButton(t("Не сейчас"), (dialog, which) -> dismissInvitation())
                .setOnCancelListener(dialog -> dismissInvitation())
                .setOnDismissListener(dialog -> invitation = null)
                .show();
    }

    private void dismissInvitation() {
        NewYear.dismiss(prefs, Calendar.getInstance());
        updateButtons();
    }

    private void chooseStore(FateStore store) {
        prefs.edit().putString(FateStore.PREFERENCE, store.key).apply();
        dismissInvitation();
        if (currentReceipt.isEmpty()) receiptView.setReceipt(blankReceipt());
    }

    private void showAskDialog() {
        if (isPrinting || isTearing || askDialog != null) return;
        askDialog = new AlertDialog.Builder(this)
                .setTitle(t("Спроси кассу"))
                .setMessage(t("Загадай вопрос, на который можно ответить «да» или «нет». Вводить его не нужно.")
                        + "\n\n" + t("Спрашивай сколько угодно. Один раз в день печатается только чек дня.")
                        + "\n\n" + t("Это шутка, а не совет."))
                .setNegativeButton(t("ОТМЕНА"), null)
                .setPositiveButton(t("Пробить ответ"), (dialog, which) -> {
                    if (askDialog != dialog) return;
                    askDialog = null;
                    printAnswer();
                })
                .setOnDismissListener(dialog -> {
                    if (askDialog == dialog) askDialog = null;
                })
                .show();
    }

    private void printAnswer() {
        if (isPrinting || isTearing) return;
        RegisterAnswers.Answer answer = content.answers.pick(random, supportMode(),
                prefs.getString(ReceiptArchiveStore.LAST_ANSWER_ID, ""));
        StringBuilder receipt = new StringBuilder();
        FateStore store = FateStore.selected(prefs);
        store.appendHeader(receipt, language(), t("Спроси кассу"), t("Случай"),
                1000 + random.nextInt(9000), t("ОТВЕТ"), formatDate(new Date()));
        receipt.append(t("ОТВЕТ:\n")).append(answer.text)
                .append("\n\n").append(t("Это шутка, а не совет."));
        String document = store.finish(receipt, language());
        try {
            archiveStore.addAnswer(document, answer.id);
        } catch (JSONException | IOException error) {
            showArchiveError();
            return;
        }
        printReceipt(document, t("печатаю ответ"));
    }

    private void printExtraReceipt() {
        if (isPrinting || isTearing) {
            return;
        }

        String receipt = generateReceipt(false);
        if (!saveToArchive(receipt, null)) return;
        printReceipt(receipt, t("касса выдала еще один чек"));
    }

    private void printWishReceipt() {
        if (isPrinting || isTearing || FateStore.selected(prefs) != FateStore.NEW_YEAR) return;
        String receipt = generateWishReceipt();
        if (!saveToArchive(receipt, null)) return;
        recordReceiptGenerated(false, null, null);
        printReceipt(receipt, t("Чек желаний"));
    }

    private String generateWishReceipt() {
        NewYear seasonal = content.newYear;
        List<String> items = new ArrayList<>();
        List<String> recent = readRecent(KEY_RECENT_ITEMS);
        List<String> returned = readRecent(KEY_RETURNED_ITEMS);
        List<String> liked = readRecent(KEY_LIKED_ITEMS);
        for (int i = 0; i < NewYear.ITEM_COUNT; i++) {
            items.add(pickItemByDynamicWeight(seasonal.items, items, recent, returned, liked));
        }
        rememberRecentItems(items);
        String wish = pickAvoidingRecent(seasonal.wishes, KEY_RECENT_WISHES,
                Math.min(RECENT_PREDICTION_LIMIT, seasonal.wishes.length - 1));
        StringBuilder receipt = new StringBuilder();
        FateStore.NEW_YEAR.appendHeader(receipt, language(), t("Чек желаний"), "",
                1000 + random.nextInt(9000), t("БОНУС"), formatDate(new Date()));
        appendItems(receipt, items, NewYear.ITEM_COUNT, "0.00");
        receipt.append("------------------------------\n")
                .append(t("ИТОГО: одно заветное желание\n"))
                .append(t("ОПЛАТА: искра надежды\n\n"))
                .append(t("ПРЕДСКАЗАНИЕ:\n")).append(wish).append("\n\n")
                .append(t("Загадай желание и сохрани чек."));
        return FateStore.NEW_YEAR.finish(receipt, language());
    }

    private void printReceipt(String receipt, String status) {
        cancelPrinterEffects();
        int generation = printGeneration;
        currentReceipt = receipt;
        isPrinting = true;
        statusText.setText(status);
        statusText.setVisibility(View.VISIBLE);
        updateButtons();
        performTerminalHaptic(receiptScroll);
        displayedReceiptBuilder.setLength(0);
        receiptView.resetReceiptInteractions();
        receiptView.setReceipt("");
        receiptScroll.scrollTo(0, 0);

        boolean reduceMotion = !printerMotionEnabled();
        if (reduceMotion) {
            receiptScroll.setAlpha(1f);
            receiptScroll.setTranslationY(0f);
        } else {
            receiptScroll.setAlpha(0f);
            receiptScroll.setTranslationY(-dp(18));
            receiptScroll.animate().alpha(1f).translationY(0f).setDuration(180)
                    .setInterpolator(new DecelerateInterpolator()).start();
        }

        if (reduceMotion || !foreground) {
            displayedReceiptBuilder.append(receipt);
            receiptView.setReceipt(receipt);
            finishReceiptPrint();
            if (foreground && prefs.getBoolean(KEY_PRINTER_SOUND, false)) printerFeedback.playFeed();
            return;
        }

        String[] lines = receipt.split("\n", -1);
        appendLine(lines, 0, generation);
    }

    private void appendLine(String[] lines, int index, int generation) {
        if (generation != printGeneration || !isPrinting || !foreground) return;
        if (!printerMotionEnabled()) { settlePrinter(); return; }
        if (index >= lines.length) {
            finishReceiptPrint();
            return;
        }

        if (index > 0) {
            displayedReceiptBuilder.append("\n");
        }
        displayedReceiptBuilder.append(lines[index]);
        receiptView.setReceipt(displayedReceiptBuilder.toString());
        if (!lines[index].isEmpty()) playPrinterSound(false);
        if (index % 6 == 0) performTerminalHaptic(receiptScroll);
        receiptScroll.post(() -> {
            if (generation == printGeneration && foreground && isPrinting) {
                receiptScroll.fullScroll(View.FOCUS_DOWN);
            }
        });
        handler.postDelayed(() -> appendLine(lines, index + 1, generation), printLineDelay(index));
    }

    private long printLineDelay(int index) {
        String speed = prefs.getString(KEY_PRINT_SPEED, PRINT_SPEED_NORMAL);
        if (PRINT_SPEED_SLOW.equals(speed)) {
            return index < 8 ? 90L : 55L;
        }
        return index < 8 ? 55L : 34L;
    }

    private void finishReceiptPrint() {
        printerFeedback.stop();
        isPrinting = false;
        statusText.setVisibility(View.GONE);
        refreshReceiptExtras(foreground && printerMotionEnabled());
        updateButtons();
    }

    private boolean systemMotionEnabled() {
        return Build.VERSION.SDK_INT >= 26 ? ValueAnimator.areAnimatorsEnabled()
                : Settings.Global.getFloat(getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f;
    }

    private boolean printerMotionEnabled() {
        return systemMotionEnabled() && !prefs.getBoolean(KEY_REDUCE_MOTION, false)
                && !PRINT_SPEED_INSTANT.equals(prefs.getString(KEY_PRINT_SPEED, PRINT_SPEED_NORMAL));
    }

    private void playPrinterSound(boolean tear) {
        if (foreground && prefs.getBoolean(KEY_PRINTER_SOUND, false)) printerFeedback.play(tear);
    }

    private void cancelPrinterEffects() {
        cancelPrinterEffects(true);
    }

    private void cancelPrinterEffects(boolean stopAudio) {
        printGeneration++;
        if (stopAudio) printerFeedback.stop();
        if (receiptScroll != null) {
            receiptScroll.animate().cancel();
            receiptScroll.setAlpha(1f);
            receiptScroll.setTranslationY(0f);
        }
        if (receiptView != null) {
            receiptView.animate().cancel();
            receiptView.setAlpha(1f);
            receiptView.setTranslationX(0f);
            receiptView.setRotation(0f);
        }
        isTearing = false;
    }

    private void settlePrinter() {
        boolean wasPrinting = isPrinting;
        cancelPrinterEffects();
        if (wasPrinting) {
            displayedReceiptBuilder.setLength(0);
            displayedReceiptBuilder.append(currentReceipt);
            receiptView.setReceipt(currentReceipt);
            finishReceiptPrint();
        } else if (dailyButton != null) updateButtons();
    }

    private void tearReceipt() {
        if (currentReceipt.isEmpty() || isPrinting || isTearing || !foreground) return;
        cancelPrinterEffects();
        int generation = printGeneration;
        isTearing = true;
        updateButtons();
        performTerminalHaptic(tearButton);
        playPrinterSound(true);
        if (printerMotionEnabled()) {
            receiptView.animate().translationX(receiptScroll.getWidth()).rotation(5f).alpha(0f)
                    .setDuration(220).withEndAction(() -> finishTear(generation)).start();
        } else finishTear(generation);
    }

    private void finishTear(int generation) {
        if (generation != printGeneration || !isTearing) return;
        // The one-shot tear sound is independent of motion and may still be playing.
        cancelPrinterEffects(false);
        prefs.edit().remove(ReceiptArchiveStore.LAST_PRINT).apply();
        currentReceipt = "";
        displayedReceiptBuilder.setLength(0);
        receiptView.resetReceiptInteractions();
        receiptView.setReceipt(blankReceipt());
        receiptScroll.scrollTo(0, 0);
        statusText.setText(t("ЧЕК СОХРАНЕН В АРХИВЕ"));
        statusText.setVisibility(View.VISIBLE);
        updateButtons();
        if (foreground) tearButton.announceForAccessibility(t("Чек оторван и сохранен в архиве"));
    }

    @SuppressWarnings("ClickableViewAccessibility")
    private void configureTearGesture() {
        final float[] start = new float[2];
        tearButton.setOnTouchListener((view, event) -> {
            if (!view.isEnabled()) return false;
            float dx = event.getX() - start[0];
            float dy = event.getY() - start[1];
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    start[0] = event.getX(); start[1] = event.getY();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (printerMotionEnabled() && dx > 0 && Math.abs(dx) > Math.abs(dy)) {
                        receiptView.setTranslationX(Math.min(dx, dp(120)));
                        receiptView.setRotation(Math.min(dx / dp(40), 3f));
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    if (dx >= dp(90) && Math.abs(dx) > Math.abs(dy)) tearReceipt();
                    else {
                        receiptView.setTranslationX(0f); receiptView.setRotation(0f);
                        if (Math.hypot(dx, dy) < ViewConfiguration.get(this).getScaledTouchSlop()) view.performClick();
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    receiptView.setTranslationX(0f); receiptView.setRotation(0f);
                    return true;
                default: return false;
            }
        });
    }

    // Track the pointer in the fixed viewport: the paper underneath moves with the finger.
    // Once scrolling wins we never tear, and a horizontal swipe cancels any offer tap.
    private final class ReceiptScroll extends ScrollView {
        private final int slop = ViewConfiguration.get(getContext()).getScaledTouchSlop();
        private float startX, startY;
        private boolean tracking, tearing;

        ReceiptScroll() { super(MainActivity.this); }

        @Override public boolean dispatchTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                tearing = false;
                tracking = foreground && !isPrinting && !isTearing && !currentReceipt.isEmpty();
                startX = event.getX();
                startY = event.getY();
            }
            if (!tracking) return super.dispatchTouchEvent(event);
            float dx = event.getX() - startX;
            float dy = Math.abs(event.getY() - startY);
            if (event.getPointerCount() > 1 || action == MotionEvent.ACTION_CANCEL ||
                    !foreground || isPrinting || isTearing || currentReceipt.isEmpty()) {
                tracking = false;
                if (tearing) {
                    if (!isTearing) resetPaper();
                    return true;
                }
                return super.dispatchTouchEvent(event);
            }
            if (!tearing && action == MotionEvent.ACTION_MOVE && Math.hypot(dx, dy) > slop) {
                if (dx <= dy * 1.5f) {
                    tracking = false;
                    return super.dispatchTouchEvent(event);
                }
                tearing = true;
                MotionEvent cancel = MotionEvent.obtain(event);
                cancel.setAction(MotionEvent.ACTION_CANCEL);
                super.dispatchTouchEvent(cancel);
                cancel.recycle();
            }
            if (!tearing) return super.dispatchTouchEvent(event);
            if (action == MotionEvent.ACTION_UP) {
                tracking = false;
                if (dx >= Math.min(dp(90), getWidth() * .30f) && dx > dy * 1.5f) tearReceipt();
                else resetPaper();
            } else if (printerMotionEnabled()) {
                float travel = Math.max(0, Math.min(dx, dp(120)));
                receiptView.setTranslationX(travel);
                receiptView.setRotation(travel / dp(40));
            }
            return true;
        }

        private void resetPaper() {
            receiptView.setTranslationX(0);
            receiptView.setRotation(0);
        }
    }

    private boolean supportMode() {
        return prefs.getBoolean(ReceiptTheme.SUPPORT, false);
    }

    private ContentTheme selectedTheme() {
        ReceiptTheme choice = ReceiptTheme.selected(prefs).resolved();
        if (choice == ReceiptTheme.AUTO) return null;
        for (ContentTheme theme : content.themes) {
            if (!choice.key.equals(theme.key)) continue;
            // If an asset is incomplete, prefer a complete base receipt over a false theme label.
            if (supportMode()) {
                return theme.items.positive.length > 0 && theme.predictions.positive.length > 0 ? theme : null;
            }
            return theme.items.totalCount() > 0 && theme.predictions.totalCount() > 0 ? theme : null;
        }
        return null;
    }

    private String themeShop(ContentTheme theme) {
        return t("Тема: ") + ReceiptTheme.fromKey(theme.key).label(language());
    }

    private String generateReceipt(boolean daily) {
        boolean support = supportMode();
        ContentTheme probeTheme = !support && ReceiptTheme.selected(prefs) == ReceiptTheme.AUTO
                ? pickProbeTheme() : null;
        RareReceiptType rareType = support ? null : pickRareReceiptType(daily);
        if (rareType != null) {
            return generateRareReceipt(daily, rareType, probeTheme);
        }
        return generateRegularReceipt(daily, probeTheme);
    }

    private String generateRegularReceipt(boolean daily, ContentTheme probeTheme) {
        ContentTheme theme = selectedTheme();
        boolean support = supportMode();
        String shop = theme != null ? themeShop(theme)
                : support ? t("Касса добрых мелочей") : pick(content.shops);
        String cashier = support ? t("Друг на смене") : pick(content.cashiers);
        int checkNo = 1000 + random.nextInt(9000);
        String date = formatDate(new Date());

        FateStore store = FateStore.selected(prefs);
        boolean festiveItem = store == FateStore.NEW_YEAR && !support && ReceiptTheme.selected(prefs) == ReceiptTheme.AUTO;
        int itemCount = 4 + random.nextInt(2);
        List<String> items = shuffledItems(probeTheme, theme, itemCount, festiveItem);

        StringBuilder receipt = new StringBuilder();
        store.appendHeader(receipt, language(), shop, cashier, checkNo, daily ? t("ДЕНЬ") : t("БОНУС"), date);
        appendItems(receipt, items, itemCount, "0.00");

        receipt.append("------------------------------\n");
        receipt.append(t("ИТОГО: ")).append(support ? t("один шаг за раз") : pick(content.moods)).append("\n");
        receipt.append(support ? t("ОПЛАТА: не требуется\n\n") : t("ОПЛАТА: принято без понимания\n\n"));

        PickedText prediction = pickPrediction(theme);
        receipt.append(t("ПРЕДСКАЗАНИЕ:\n"));
        receipt.append(prediction.text).append("\n\n");
        receipt.append(support ? t("Можно идти в своём темпе.") : t("Спасибо, что выбрали случайность."));
        recordReceiptGenerated(daily, prediction.tone, null);
        return store.finish(receipt, language());
    }

    private ContentTheme pickProbeTheme() {
        if (content.themes.length == 0) {
            return null;
        }

        List<String> recent = readRecent(KEY_RECENT_THEMES);
        List<ContentTheme> candidates = new ArrayList<>();
        List<Integer> weights = new ArrayList<>();
        int totalWeight = GENERAL_RECEIPT_WEIGHT;
        for (ContentTheme theme : content.themes) {
            int weight = themeWeight(theme, recent);
            if (weight > 0) {
                candidates.add(theme);
                weights.add(weight);
                totalWeight += weight;
            }
        }

        if (candidates.isEmpty() || random.nextInt(totalWeight) < GENERAL_RECEIPT_WEIGHT) {
            return null;
        }

        int ticket = random.nextInt(totalWeight - GENERAL_RECEIPT_WEIGHT);
        for (int i = 0; i < candidates.size(); i++) {
            ticket -= weights.get(i);
            if (ticket < 0) {
                ContentTheme selected = candidates.get(i);
                int limit = Math.min(RECENT_THEME_LIMIT, Math.max(0, content.themes.length - 1));
                rememberRecent(KEY_RECENT_THEMES, selected.key, limit);
                return selected;
            }
        }
        return null;
    }

    private int themeWeight(ContentTheme theme, List<String> recentThemes) {
        int score = prefs.getInt(themeScoreKey(theme.key), 0);
        int weight = BASE_THEME_WEIGHT + score * THEME_SCORE_STEP_WEIGHT + timeThemeBonus(theme.key);
        if (recentThemes.contains(theme.key)) {
            weight = Math.max(3, weight / 4);
        }
        return Math.max(1, weight);
    }

    private int timeThemeBonus(String themeKey) {
        Calendar calendar = Calendar.getInstance();
        int hour = calendar.get(Calendar.HOUR_OF_DAY);
        int day = calendar.get(Calendar.DAY_OF_WEEK);
        boolean weekday = day != Calendar.SATURDAY && day != Calendar.SUNDAY;

        if ("office".equals(themeKey) && weekday && hour >= 9 && hour <= 18) {
            return 5;
        }
        if ("school".equals(themeKey) && weekday && hour >= 7 && hour <= 15) {
            return 4;
        }
        if ("student".equals(themeKey) && ((weekday && hour >= 10 && hour <= 22) || hour >= 23 || hour <= 2)) {
            return 4;
        }
        if ("gaming".equals(themeKey) && (hour >= 19 || hour <= 2 || !weekday)) {
            return 5;
        }
        return 0;
    }

    private RareReceiptType pickRareReceiptType(boolean daily) {
        if (random.nextInt(profileRareChance(daily)) != 0) {
            return null;
        }
        return pickRareTypeAvoidingRecent();
    }

    private int profileRareChance(boolean daily) {
        int chance = daily ? 8 : 7;
        int extraCount = prefs.getInt(KEY_EXTRA_RECEIPT_COUNT, 0);
        int shareCount = prefs.getInt(KEY_SHARE_COUNT, 0);
        if (extraCount >= 5) {
            chance--;
        }
        if (shareCount >= 3) {
            chance--;
        }
        return Math.max(5, chance);
    }

    private RareReceiptType pickRareTypeAvoidingRecent() {
        List<String> recent = readRecent(KEY_RECENT_RARE_TYPES);
        List<RareReceiptType> candidates = new ArrayList<>();
        for (RareReceiptType type : RARE_RECEIPT_TYPES) {
            if (!recent.contains(type.name())) {
                candidates.add(type);
            }
        }

        RareReceiptType selected;
        if (candidates.isEmpty()) {
            selected = RARE_RECEIPT_TYPES[random.nextInt(RARE_RECEIPT_TYPES.length)];
        } else {
            selected = candidates.get(random.nextInt(candidates.size()));
        }

        int limit = Math.min(RECENT_RARE_TYPE_LIMIT, Math.max(0, RARE_RECEIPT_TYPES.length - 1));
        rememberRecent(KEY_RECENT_RARE_TYPES, selected.name(), limit);
        return selected;
    }

    private String generateRareReceipt(boolean daily, RareReceiptType type, ContentTheme probeTheme) {
        ContentTheme theme = selectedTheme();
        String cashier = pick(content.cashiers);
        int checkNo = 1000 + random.nextInt(9000);
        FateStore store = FateStore.selected(prefs);
        StringBuilder receipt = new StringBuilder();

        switch (type) {
            case PAYMENT_DECLINED:
                int declinedItemCount = 3 + random.nextInt(2);
                List<String> declinedItems = shuffledItems(probeTheme, theme, declinedItemCount);
                store.appendHeader(receipt, language(), theme == null ? t("Терминал отказанных операций") : themeShop(theme), cashier, checkNo,
                        t("ОТКЛОНЕНО"), formatDate(new Date()));
                appendItems(receipt, declinedItems, declinedItemCount, "0.00");
                receipt.append("------------------------------\n");
                receipt.append(t("ОПЛАТА ОТКЛОНЕНА\n"));
                receipt.append(t("ПРИЧИНА: ")).append(pick(DECLINE_REASONS)).append("\n");
                receipt.append(t("ИТОГО: действие не требуется\n\n"));
                receipt.append(t("ПРЕДСКАЗАНИЕ:\n"));
                receipt.append(pickRarePrediction(type, theme)).append("\n\n");
                receipt.append(t("Спасибо, что не оплатили лишнее."));
                break;

            case FATE_REFUND:
                int refundItemCount = 3 + random.nextInt(2);
                List<String> refundItems = shuffledItems(probeTheme, theme, refundItemCount);
                store.appendHeader(receipt, language(), theme == null ? t("Отдел возврата судьбы") : themeShop(theme), cashier, checkNo,
                        t("ВОЗВРАТ"), formatDate(new Date()));
                appendItems(receipt, refundItems, refundItemCount, "-0.00");
                receipt.append("------------------------------\n");
                receipt.append(t("ВОЗВРАТ СУДЬБЫ\n"));
                receipt.append(t("ИТОГО: тревога возвращена поставщику\n"));
                receipt.append(t("ОПЛАТА: аннулировано без объяснений\n\n"));
                receipt.append(t("ПРЕДСКАЗАНИЕ:\n"));
                receipt.append(pickRarePrediction(type, theme)).append("\n\n");
                receipt.append(t("Спасибо, что сохранили чек."));
                break;

            case FUTURE_RECEIPT:
                List<String> futureItems = shuffledItems(probeTheme, theme, 4);
                store.appendHeader(receipt, language(), theme == null ? t("Касса из будущего") : themeShop(theme), cashier, checkNo,
                        t("БУДУЩЕЕ"), futureDate());
                appendItems(receipt, futureItems, 4, "0.00");
                receipt.append("------------------------------\n");
                receipt.append(t("ЧЕК ИЗ БУДУЩЕГО\n"));
                receipt.append(t("ПОМЕТКА: документ прибыл раньше владельца\n"));
                receipt.append(t("ИТОГО: будет понятнее позже\n\n"));
                receipt.append(t("ПРЕДСКАЗАНИЕ:\n"));
                receipt.append(pickRarePrediction(type, theme)).append("\n\n");
                receipt.append(t("Спасибо, что дождались заранее."));
                break;

            case SERVICE_DOCUMENT:
                store.appendHeader(receipt, language(), theme == null ? t("Служебный отдел Вселенной") : themeShop(theme), cashier, checkNo,
                        t("АКТ"), formatDate(new Date()));
                appendSpecialItems(receipt, theme, SERVICE_ACTS, 2);
                receipt.append("------------------------------\n");
                receipt.append(t("СЛУЖЕБНЫЙ ДОКУМЕНТ\n"));
                receipt.append(t("ОСНОВАНИЕ: ")).append(pick(content.rareNotes)).append("\n");
                receipt.append(t("ИТОГО: акт принят к сведению\n\n"));
                receipt.append(t("ПРЕДСКАЗАНИЕ:\n"));
                receipt.append(pickRarePrediction(type, theme)).append("\n\n");
                receipt.append(t("Подпись: Дежурная вероятность."));
                break;

            case NOT_FOR_YOU:
                store.appendHeader(receipt, language(), theme == null ? t("Архив закрытых чеков") : themeShop(theme), cashier, checkNo,
                        t("НЕ ДЛЯ ВАС"), formatDate(new Date()));
                appendSpecialItems(receipt, theme, CLASSIFIED_LINES, 4);
                receipt.append("------------------------------\n");
                receipt.append(t("ДОКУМЕНТ НЕ ДЛЯ ВАС\n"));
                receipt.append(t("ДОСТУП: частичный\n"));
                receipt.append(t("ИТОГО: достаточно знать главное\n\n"));
                receipt.append(t("ПРЕДСКАЗАНИЕ:\n"));
                receipt.append(pickRarePrediction(type, theme)).append("\n\n");
                receipt.append(t("Спасибо, что не вскрыли лишнее."));
                break;
        }

        recordReceiptGenerated(daily, null, type);
        return store.finish(receipt, language());
    }

    private void appendItems(StringBuilder receipt, List<String> items, int count, String price) {
        int safeCount = Math.min(count, items.size());
        for (int i = 0; i < safeCount; i++) {
            String name = shorten(items.get(i), 25);
            receipt.append(String.format(Locale.ROOT, "1 x %-25s %4s\n", name, price));
        }
    }

    private void appendSpecialItems(StringBuilder receipt, ContentTheme theme, String[] standard, int count) {
        if (theme != null) {
            appendItems(receipt, shuffledItems(null, theme, count), count, "0.00");
            return;
        }
        for (int i = 0; i < count; i++) {
            receipt.append(String.format(Locale.ROOT, "1 x %-25s %4s\n", shorten(pick(standard), 25), "0.00"));
        }
    }

    private List<String> shuffledItems(ContentTheme probeTheme, ContentTheme theme, int displayCount) {
        return shuffledItems(probeTheme, theme, displayCount, false);
    }

    private List<String> shuffledItems(ContentTheme probeTheme, ContentTheme theme, int displayCount,
                                       boolean festiveItem) {
        List<String> items = new ArrayList<>();
        List<String> recentItems = readRecent(KEY_RECENT_ITEMS);
        List<String> returnedItems = readRecent(KEY_RETURNED_ITEMS);
        List<String> likedItems = readRecent(KEY_LIKED_ITEMS);
        if (festiveItem) {
            items.add(pickItemByDynamicWeight(content.newYear.items, items, recentItems, returnedItems, likedItems));
        }
        boolean support = supportMode();
        String probeItem = theme == null && !support
                ? pickThemeProbeItem(probeTheme, recentItems, returnedItems) : null;
        ToneBuckets itemPool = theme == null ? content.items : theme.items;
        if (support) {
            itemPool = itemPool.onlyPositive(t("Минута для себя"), t("Тёплый разговор"),
                    t("Лишняя минутка отдыха"), t("Доброе слово"));
        }
        int targetCount = theme != null || support ? Math.min(displayCount, itemPool.totalCount())
                : Math.min(8, Math.max(displayCount, itemPool.totalCount()));
        int attempts = 0;
        while (items.size() < targetCount && attempts < targetCount * 12) {
            String item = pickItem(itemPool, recentItems, returnedItems, likedItems, items);
            if (item != null && !items.contains(item)) {
                items.add(item);
            }
            attempts++;
        }
        if (items.size() < targetCount) {
            List<String> fallback = itemPool.all();
            Collections.shuffle(fallback, random);
            for (String item : fallback) {
                if (!items.contains(item)) {
                    items.add(item);
                    if (items.size() == targetCount) {
                        break;
                    }
                }
            }
        }

        if (probeItem != null && !containsEquivalentItem(items, probeItem)) {
            int visibleSlots = Math.max(1, Math.min(displayCount, items.size() + 1));
            items.add(random.nextInt(visibleSlots), probeItem);
            if (items.size() > targetCount) {
                items.remove(items.size() - 1);
            }
        }

        rememberRecentItems(visibleItems(items, displayCount));
        return items;
    }

    private String pickThemeProbeItem(ContentTheme theme, List<String> recentItems, List<String> returnedItems) {
        if (theme == null || theme.items.totalCount() == 0) {
            return null;
        }

        boolean discount = theme.items.positive.length > 0
                && random.nextInt(100) < DISCOUNT_PROBE_CHANCE_PERCENT;
        String item;
        if (discount) {
            item = pickItemByDynamicWeight(theme.items.positive, new ArrayList<>(), recentItems, returnedItems);
            return item == null ? null : discountItemName(item);
        }

        Tone preferredTone = random.nextInt(100) < 65 ? Tone.POSITIVE : Tone.NEUTRAL;
        item = pickItemByDynamicWeight(bucketForTone(theme.items, preferredTone), new ArrayList<>(),
                recentItems, returnedItems);
        if (item == null && preferredTone != Tone.POSITIVE) {
            item = pickItemByDynamicWeight(theme.items.positive, new ArrayList<>(), recentItems, returnedItems);
        }
        if (item == null && preferredTone != Tone.NEUTRAL) {
            item = pickItemByDynamicWeight(theme.items.neutral, new ArrayList<>(), recentItems, returnedItems);
        }
        return item;
    }

    private String discountItemName(String item) {
        return t("Скидка: ") + item;
    }

    private boolean containsEquivalentItem(List<String> items, String candidate) {
        String canonicalCandidate = content.matchItemName(candidate);
        for (String item : items) {
            if (item.equals(candidate) || content.matchItemName(item).equals(canonicalCandidate)) {
                return true;
            }
        }
        return false;
    }

    private List<String> visibleItems(List<String> items, int displayCount) {
        int limit = Math.min(displayCount, items.size());
        return new ArrayList<>(items.subList(0, limit));
    }

    private String pickItem(ToneBuckets itemPool, List<String> recentItems, List<String> returnedItems,
                            List<String> likedItems, List<String> selectedItems) {
        List<Tone> tones = new ArrayList<>();
        Tone preferredTone = pickTone(itemPool, ITEM_TONE_WEIGHTS);
        tones.add(preferredTone);

        List<Tone> fallbackTones = new ArrayList<>();
        Collections.addAll(fallbackTones, Tone.values());
        fallbackTones.remove(preferredTone);
        Collections.shuffle(fallbackTones, random);
        tones.addAll(fallbackTones);

        for (Tone tone : tones) {
            String item = pickItemByDynamicWeight(bucketForTone(itemPool, tone), selectedItems,
                    recentItems, returnedItems, likedItems);
            if (item != null) {
                return item;
            }
        }
        return pickItemByDynamicWeight(itemPool.all(), selectedItems, recentItems, returnedItems, likedItems);
    }

    private String pickItemByDynamicWeight(String[] values, List<String> selectedItems,
                                           List<String> recentItems, List<String> returnedItems) {
        return pickItemByDynamicWeight(values, selectedItems, recentItems, returnedItems, new ArrayList<>());
    }

    private String pickItemByDynamicWeight(String[] values, List<String> selectedItems,
                                           List<String> recentItems, List<String> returnedItems,
                                           List<String> likedItems) {
        List<String> candidates = new ArrayList<>();
        Collections.addAll(candidates, values);
        return pickItemByDynamicWeight(candidates, selectedItems, recentItems, returnedItems, likedItems);
    }

    private String pickItemByDynamicWeight(List<String> values, List<String> selectedItems,
                                           List<String> recentItems, List<String> returnedItems) {
        return pickItemByDynamicWeight(values, selectedItems, recentItems, returnedItems, new ArrayList<>());
    }

    private String pickItemByDynamicWeight(List<String> values, List<String> selectedItems,
                                           List<String> recentItems, List<String> returnedItems,
                                           List<String> likedItems) {
        List<String> candidates = new ArrayList<>();
        List<Integer> weights = new ArrayList<>();
        int totalWeight = 0;

        for (String value : values) {
            if (selectedItems.contains(value)) {
                continue;
            }
            int weight = itemRecencyWeight(value, recentItems, returnedItems, likedItems);
            candidates.add(value);
            weights.add(weight);
            totalWeight += weight;
        }

        if (candidates.isEmpty() || totalWeight <= 0) {
            return null;
        }

        int ticket = random.nextInt(totalWeight);
        for (int i = 0; i < candidates.size(); i++) {
            ticket -= weights.get(i);
            if (ticket < 0) {
                return candidates.get(i);
            }
        }
        return candidates.get(candidates.size() - 1);
    }

    private int itemRecencyWeight(String item, List<String> recentItems, List<String> returnedItems,
                                  List<String> likedItems) {
        int index = recentItems.indexOf(item);
        int weight = index < 0 ? 100 : Math.min(100, 20 + index * 5);
        int returnIndex = matchingMemoryIndex(item, returnedItems);
        if (returnIndex >= 0) {
            weight = Math.min(weight, Math.min(100, 8 + returnIndex * 6));
        }
        int likeIndex = matchingMemoryIndex(item, likedItems);
        if (likeIndex >= 0) {
            weight = Math.min(130, weight + Math.max(8, 24 - likeIndex * 3));
        }
        return weight;
    }

    private int matchingMemoryIndex(String item, List<String> memory) {
        for (int i = 0; i < memory.size(); i++) {
            if (ToneBuckets.matchesValue(item, memory.get(i))) {
                return i;
            }
        }
        return -1;
    }

    private void rememberRecentItems(List<String> items) {
        if (items.isEmpty()) {
            return;
        }

        int limit = Math.min(RECENT_ITEM_LIMIT, Math.max(0, content.totalItemCount() - 1));
        if (limit <= 0) {
            return;
        }

        JSONArray values = new JSONArray();
        for (String item : items) {
            if (values.length() >= limit) {
                break;
            }
            values.put(item);
        }

        for (String oldItem : readRecent(KEY_RECENT_ITEMS)) {
            if (!items.contains(oldItem)) {
                values.put(oldItem);
            }
            if (values.length() >= limit) {
                break;
            }
        }

        prefs.edit().putString(KEY_RECENT_ITEMS, values.toString()).apply();
    }

    private PickedText pickPrediction(ContentTheme theme) {
        ToneBuckets predictions = theme == null ? content.predictions : theme.predictions;
        if (supportMode()) {
            predictions = predictions.onlyPositive(t("Небольшой шаг сегодня тоже считается."),
                    t("Пауза — тоже часть пути."));
        }
        return pickWeightedAvoidingRecent(predictions, profilePredictionWeights(),
                KEY_RECENT_PREDICTIONS, RECENT_PREDICTION_LIMIT);
    }

    private ToneWeights profilePredictionWeights() {
        int positive = PREDICTION_TONE_WEIGHTS.positive;
        int neutral = PREDICTION_TONE_WEIGHTS.neutral;
        int negative = PREDICTION_TONE_WEIGHTS.negative;

        Tone favoriteSharedTone = favoriteSharedTone();
        if (favoriteSharedTone == Tone.POSITIVE) {
            positive += 12;
        } else if (favoriteSharedTone == Tone.NEUTRAL) {
            neutral += 12;
        } else if (favoriteSharedTone == Tone.NEGATIVE) {
            negative += 8;
        }

        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour >= 6 && hour <= 10) {
            positive += 8;
        } else if (hour >= 22 || hour <= 4) {
            neutral += 8;
        }

        if (prefs.getInt(KEY_EXTRA_RECEIPT_COUNT, 0) >= 5) {
            neutral += 6;
        }

        negative = Math.min(negative, 25);
        return new ToneWeights(positive, neutral, negative);
    }

    private Tone favoriteSharedTone() {
        int positive = prefs.getInt(toneKey(KEY_SHARED_TONE_PREFIX, Tone.POSITIVE), 0);
        int neutral = prefs.getInt(toneKey(KEY_SHARED_TONE_PREFIX, Tone.NEUTRAL), 0);
        int negative = prefs.getInt(toneKey(KEY_SHARED_TONE_PREFIX, Tone.NEGATIVE), 0);
        int max = Math.max(positive, Math.max(neutral, negative));

        if (max < 2) {
            return null;
        }
        if (positive == max && positive > neutral && positive > negative) {
            return Tone.POSITIVE;
        }
        if (neutral == max && neutral > positive && neutral > negative) {
            return Tone.NEUTRAL;
        }
        if (negative == max && negative > positive && negative > neutral) {
            return Tone.NEGATIVE;
        }
        return null;
    }

    private PickedText pickWeightedAvoidingRecent(ToneBuckets buckets, ToneWeights weights,
                                                  String recentKey, int memoryLimit) {
        List<String> recent = readRecent(recentKey);
        // Small themed pools may be fully represented in history. Keep the history
        // intact for other modes, but leave at least one eligible forecast here.
        if (buckets.totalCount() <= recent.size()) {
            int window = Math.max(0, new HashSet<>(buckets.all()).size() - 1);
            recent = recent.subList(0, window);
        }
        Tone selectedTone = pickTone(buckets, weights);
        String selected = pickAvoidingRecent(bucketForTone(buckets, selectedTone), recent);

        if (selected == null) {
            List<Tone> fallbackTones = new ArrayList<>();
            Collections.addAll(fallbackTones, Tone.values());
            Collections.shuffle(fallbackTones, random);
            for (Tone tone : fallbackTones) {
                selected = pickAvoidingRecent(bucketForTone(buckets, tone), recent);
                if (selected != null) {
                    selectedTone = tone;
                    break;
                }
            }
        }

        if (selected == null) {
            PickedText fallback = pickWeightedText(buckets, weights);
            selected = fallback.text;
            selectedTone = fallback.tone;
        }

        rememberRecent(recentKey, selected, memoryLimit);
        return new PickedText(selected, selectedTone);
    }

    private String pickRarePrediction(RareReceiptType type, ContentTheme theme) {
        if (theme != null) return pickPrediction(theme).text;
        String[] values = rarePredictionsFor(type);
        int limit = Math.min(RECENT_RARE_PREDICTION_LIMIT, Math.max(0, values.length - 1));
        return pickAvoidingRecent(values, recentRarePredictionKey(type), limit);
    }

    private String[] rarePredictionsFor(RareReceiptType type) {
        switch (type) {
            case PAYMENT_DECLINED:
                return content.paymentDeclinedPredictions;
            case FATE_REFUND:
                return content.fateRefundPredictions;
            case FUTURE_RECEIPT:
                return content.futurePredictions;
            case SERVICE_DOCUMENT:
                return content.serviceDocumentPredictions;
            case NOT_FOR_YOU:
                return content.classifiedPredictions;
            default:
                return DEFAULT_PREDICTIONS;
        }
    }

    private String pickAvoidingRecent(String[] values, String recentKey, int memoryLimit) {
        List<String> recent = readRecent(recentKey);
        String selected = pickAvoidingRecent(values, recent);
        if (selected == null) {
            selected = pick(values);
        }
        rememberRecent(recentKey, selected, memoryLimit);
        return selected;
    }

    private String pickAvoidingRecent(String[] values, List<String> recent) {
        List<String> candidates = new ArrayList<>();
        for (String value : values) {
            if (!recent.contains(value)) {
                candidates.add(value);
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }
        return candidates.get(random.nextInt(candidates.size()));
    }

    private List<String> readRecent(String key) {
        List<String> values = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(prefs.getString(key, "[]"));
            for (int i = 0; i < array.length(); i++) {
                String value = array.optString(i, "").trim();
                if (!value.isEmpty()) {
                    values.add(value);
                }
            }
        } catch (JSONException ignored) {
            // Broken preference data should not break the cash register.
        }
        return values;
    }

    private void rememberRecent(String key, String value, int limit) {
        if (value == null || value.trim().isEmpty() || limit <= 0) {
            return;
        }

        JSONArray values = new JSONArray();
        values.put(value);
        for (String oldValue : readRecent(key)) {
            if (!oldValue.equals(value)) {
                values.put(oldValue);
            }
            if (values.length() >= limit) {
                break;
            }
        }
        prefs.edit().putString(key, values.toString()).apply();
    }

    private String formatDate(Date date) {
        return new SimpleDateFormat(language() == AppLanguage.ENGLISH ? "MM/dd/yyyy h:mm a" : "dd.MM.yyyy HH:mm",
                new Locale(language().code)).format(date);
    }

    private String futureDate() {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, 1 + random.nextInt(7));
        calendar.add(Calendar.MINUTE, 10 + random.nextInt(240));
        return formatDate(calendar.getTime());
    }

    private boolean saveToArchive(String receipt, String dailyKey) {
        try {
            if (dailyKey == null) archiveStore.addBonus(receipt, todayKey());
            else archiveStore.add(receipt, dailyKey);
            return true;
        } catch (JSONException | IOException error) {
            showArchiveError();
            return false;
        }
    }

    private void showArchiveError() {
        Toast.makeText(this, t("Не удалось прочитать или сохранить архив. Данные не сброшены."),
                Toast.LENGTH_LONG).show();
    }

    private void recordReceiptGenerated(boolean daily, Tone tone, RareReceiptType rareType) {
        SharedPreferences.Editor editor = prefs.edit();
        increment(editor, daily ? KEY_DAILY_RECEIPT_COUNT : KEY_EXTRA_RECEIPT_COUNT);
        if (tone != null) {
            increment(editor, toneKey(KEY_GENERATED_TONE_PREFIX, tone));
        }
        if (rareType != null) {
            increment(editor, KEY_RARE_RECEIPT_COUNT);
            increment(editor, anomalyCountKey(rareType));
            editor.putString(anomalyLastDateKey(rareType), formatDate(new Date()));
        }
        editor.apply();
    }

    private void migrateAnomalyCollection() {
        if (prefs.getBoolean(KEY_ANOMALY_COLLECTION_MIGRATED, false)) {
            return;
        }

        int[] counts = new int[RARE_RECEIPT_TYPES.length];
        String[] lastDates = new String[RARE_RECEIPT_TYPES.length];
        Set<String> seen = new HashSet<>();
        try {
            JSONArray history = new JSONArray(prefs.getString(KEY_HISTORY, "[]"));
            for (int i = 0; i < history.length(); i++) {
                String receipt = history.optString(i, "");
                RareReceiptType type = detectRareReceiptType(receipt);
                if (type == null || !seen.add(receipt)) {
                    continue;
                }
                int index = type.ordinal();
                counts[index]++;
                if (lastDates[index] == null) {
                    lastDates[index] = extractReceiptDate(receipt);
                }
            }
        } catch (JSONException ignored) {
            // Leave progress intact and allow another check if the archive is restored.
            return;
        }

        // Historical finds can outlive the old 25-document archive. Never add the
        // same receipt twice or replace a real discovery date with a printed date.
        SharedPreferences.Editor editor = prefs.edit();
        editor.putInt(KEY_RARE_RECEIPT_COUNT, Math.max(seen.size(), prefs.getInt(KEY_RARE_RECEIPT_COUNT, 0)));
        for (RareReceiptType type : RARE_RECEIPT_TYPES) {
            int index = type.ordinal();
            if (counts[index] > 0) {
                int stored = prefs.getInt(anomalyCountKey(type), 0);
                editor.putInt(anomalyCountKey(type), Math.max(stored, counts[index]));
                if (prefs.getString(anomalyLastDateKey(type), "").isEmpty()
                        && lastDates[index] != null && !lastDates[index].isEmpty()) {
                    editor.putString(anomalyLastDateKey(type), lastDates[index]);
                }
            }
        }
        editor.putBoolean(KEY_ANOMALY_COLLECTION_MIGRATED, true).apply();
    }

    private String extractReceiptDate(String receipt) {
        String[] lines = receipt.split("\n");
        for (int lineIndex = 0; lineIndex < lines.length; lineIndex++) {
            String line = lines[lineIndex];
            String trimmed = line.trim();
            if (AppLanguage.startsWith(trimmed, "Дата:")) {
                return AppLanguage.afterLabel(trimmed, "Дата:");
            }
        }
        return "";
    }

    private void recordShareAttempt(String receipt) {
        SharedPreferences.Editor editor = prefs.edit();
        increment(editor, KEY_SHARE_COUNT);
        if (ReceiptArchiveRecord.isAnswer(receipt) || NewYear.isWish(receipt)) {
            // These special documents aren't feedback on the themes or tone of ordinary receipts.
            editor.apply();
            return;
        }

        Tone tone = contentForReceipt(receipt).toneOfPrediction(extractPredictionText(receipt));
        if (tone != null) {
            increment(editor, toneKey(KEY_SHARED_TONE_PREFIX, tone));
        }
        if (isRareReceipt(receipt)) {
            increment(editor, KEY_RARE_SHARE_COUNT);
        }
        ContentTheme theme = inferReceiptTheme(receipt);
        if (theme != null) {
            adjustThemeScore(editor, theme, 2);
        }

        editor.apply();
    }

    private ContentTheme inferReceiptTheme(String receipt) {
        int bestScore = 0;
        ContentTheme bestTheme = null;
        boolean tie = false;

        List<ReceiptItem> items = extractReceiptItems(receipt);
        String prediction = extractPredictionText(receipt);
        for (ContentTheme theme : contentForReceipt(receipt).themes) {
            int score = 0;
            for (ReceiptItem item : items) {
                if (theme.matchesItem(item.canonicalName) || theme.matchesItem(item.displayName)) {
                    score++;
                }
            }
            if (theme.matchesPrediction(prediction)) {
                score += 2;
            }

            if (score > bestScore) {
                bestScore = score;
                bestTheme = theme;
                tie = false;
            } else if (score == bestScore && score > 0) {
                tie = true;
            }
        }

        return tie ? null : bestTheme;
    }

    private List<ReceiptItem> extractReceiptItems(String receipt) {
        List<ReceiptItem> items = new ArrayList<>();
        ReceiptContent documentContent = contentForReceipt(receipt);
        String[] lines = receipt.split("\n");
        for (int lineIndex = 0; lineIndex < lines.length; lineIndex++) {
            String displayName = ReceiptArchiveRecord.itemDisplayName(lines[lineIndex]);
            if (displayName.isEmpty()) {
                continue;
            }

            String canonicalName = documentContent.matchItemName(displayName);
            items.add(new ReceiptItem(displayName, canonicalName, lineIndex));
        }
        return items;
    }

    private void adjustThemeScore(ContentTheme theme, int delta) {
        if (theme == null) {
            return;
        }
        SharedPreferences.Editor editor = prefs.edit();
        adjustThemeScore(editor, theme, delta);
        editor.apply();
    }

    private void adjustThemeScore(SharedPreferences.Editor editor, ContentTheme theme, int delta) {
        String key = themeScoreKey(theme.key);
        int next = Math.max(THEME_SCORE_MIN, Math.min(THEME_SCORE_MAX, prefs.getInt(key, 0) + delta));
        editor.putInt(key, next);
    }

    private void increment(SharedPreferences.Editor editor, String key) {
        editor.putInt(key, prefs.getInt(key, 0) + 1);
    }

    private String extractPredictionText(String receipt) {
        return ReceiptArchiveRecord.prediction(receipt);
    }

    private boolean isRareReceipt(String receipt) {
        return detectRareReceiptType(receipt) != null;
    }

    private RareReceiptType detectRareReceiptType(String receipt) {
        if (ReceiptArchiveRecord.isAnswer(receipt)) return null;
        if (AppLanguage.contains(receipt, "ОПЛАТА ОТКЛОНЕНА") || AppLanguage.contains(receipt, "/ ОТКЛОНЕНО")) {
            return RareReceiptType.PAYMENT_DECLINED;
        }
        if (AppLanguage.contains(receipt, "ВОЗВРАТ СУДЬБЫ") || AppLanguage.contains(receipt, "/ ВОЗВРАТ")) {
            return RareReceiptType.FATE_REFUND;
        }
        if (AppLanguage.contains(receipt, "ЧЕК ИЗ БУДУЩЕГО") || AppLanguage.contains(receipt, "/ БУДУЩЕЕ")) {
            return RareReceiptType.FUTURE_RECEIPT;
        }
        if (AppLanguage.contains(receipt, "СЛУЖЕБНЫЙ ДОКУМЕНТ") || AppLanguage.contains(receipt, "/ АКТ")) {
            return RareReceiptType.SERVICE_DOCUMENT;
        }
        if (AppLanguage.contains(receipt, "ДОКУМЕНТ НЕ ДЛЯ ВАС") || AppLanguage.contains(receipt, "/ НЕ ДЛЯ ВАС")) {
            return RareReceiptType.NOT_FOR_YOU;
        }
        return null;
    }

    private ReceiptVisualStyle visualStyleFor(String receipt) {
        RareReceiptType type = detectRareReceiptType(receipt);
        return type == null ? ReceiptVisualStyle.REGULAR : type.style;
    }

    private String anomalyCountKey(RareReceiptType type) {
        return KEY_ANOMALY_COUNT_PREFIX + type.name().toLowerCase(Locale.ROOT);
    }

    private String anomalyLastDateKey(RareReceiptType type) {
        return KEY_ANOMALY_LAST_DATE_PREFIX + type.name().toLowerCase(Locale.ROOT);
    }

    private boolean discovered(RareReceiptType type) {
        return prefs.getInt(anomalyCountKey(type), 0) > 0;
    }

    private RareReceiptType selectedAnomalyBadge() {
        String saved = prefs.getString(KEY_ANOMALY_BADGE, "");
        for (RareReceiptType type : RARE_RECEIPT_TYPES) {
            if (type.name().equals(saved) && discovered(type)) return type;
        }
        return null;
    }

    private void refreshTerminalBadge() {
        RareReceiptType badge = selectedAnomalyBadge();
        terminalBadge.setVisibility(badge == null ? View.GONE : View.VISIBLE);
        terminalBadge.setText(badge == null ? "" : badge.code);
        terminalBadge.setContentDescription(badge == null ? null : badge.code + " · " + t(badge.title));
        if (badge == null) return;
        terminalBadge.setCompoundDrawablesWithIntrinsicBounds(badge.icon(), 0, 0, 0);
        terminalBadge.setCompoundDrawablePadding(dp(4));
        terminalBadge.setBackground(rounded(badge.badgeColor, 5, COLOR_INK, 1));
    }

    private void showHistory() {
        if (historyDialog != null && historyDialog.isShowing()) return;
        settlePrinter();
        try {
            List<HistoryReceipt> history = readHistory();
            View archiveView = createHistoryView(history, () -> {
                if (historyDialog != null) historyDialog.dismiss();
            });
            historyDialog = new AlertDialog.Builder(this)
                    .setTitle(t("Архив чеков"))
                    .setView(archiveView)
                    .setNegativeButton(t("Закрыть"), null)
                    .create();
            historyDialog.setOnDismissListener(dialog -> {
                if (historyDialog == dialog) historyDialog = null;
            });
            historyDialog.setOnShowListener(dialog -> enterImmersiveMode());
            historyDialog.show();
        } catch (JSONException e) {
            Toast.makeText(this, t("Архив поврежден"), Toast.LENGTH_SHORT).show();
        }
    }

    private ArchiveTransferDialog archiveTransfer() {
        if (archiveTransfer == null) {
            archiveTransfer = new ArchiveTransferDialog(this, prefs, () -> {
                // Rebuild the full archive, including its collection summary, not the printed paper.
                refreshTerminalBadge();
                if (historyDialog != null) historyDialog.dismiss();
                showHistory();
            });
        }
        return archiveTransfer;
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        // Android may recreate the activity while its system document picker is open.
        if (ArchiveTransferDialog.handles(requestCode) && resultCode == RESULT_OK) {
            archiveTransfer().onDocument(requestCode, data == null ? null : data.getData());
        }
    }

    private void refreshReceiptExtras(boolean scrollToExtras) {
        if (currentReceipt.isEmpty() || ReceiptArchiveRecord.isAnswer(currentReceipt) || NewYear.isWish(currentReceipt)
                || supportMode() || !prefs.getBoolean(KEY_SHOW_OFFERS, true)) {
            receiptView.setReceiptExtras(Collections.emptyList(), false);
            return;
        }

        receiptView.setReceiptExtras(buildUpsellOffers(), true);
        if (scrollToExtras) {
            int generation = printGeneration;
            receiptScroll.post(() -> {
                if (generation == printGeneration && foreground && !currentReceipt.isEmpty()
                        && printerMotionEnabled()) receiptScroll.fullScroll(View.FOCUS_DOWN);
            });
        }
    }

    private void updatePrinterLabel() {
        ContentTheme theme = selectedTheme();
        String title = supportMode() ? t("Режим поддержки")
                : FateStore.selected(prefs) == FateStore.NEW_YEAR ? FateStore.NEW_YEAR.title(language())
                : t("ТЕРМИНАЛ ПРЕДСКАЗАНИЙ");
        if (theme != null) {
            String name = ReceiptTheme.fromKey(theme.key).label(language());
            title = supportMode() ? name + " · " + title : name;
        }
        printerLabel.setText(title.toUpperCase(Locale.ROOT) + "  ▾");
        printer.setContentDescription(t("Магазины судьбы") + ": " + title);
    }

    private void updateThemeButton(Button button) {
        button.setText(t("Тема чека") + ": " + ReceiptTheme.selected(prefs).label(language()) + "  ▾");
    }

    private String storeButtonTitle() {
        return t("Магазины судьбы") + ": " + FateStore.selected(prefs).title(language()) + "  ▾";
    }

    private AlertDialog storePicker(Button button) {
        ScrollView scroll = new ScrollView(this);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(14), dp(6), dp(14), dp(6));
        scroll.addView(panel, matchWrap());
        TextView hint = makeReceiptDialogText(t("Только для новых чеков. Пример не сохраняется."),
                12, COLOR_MUTED, false, Gravity.START);
        panel.addView(hint, matchWrap());

        RadioGroup choices = new RadioGroup(this);
        panel.addView(choices, matchWrap());
        FateStore selected = FateStore.selected(prefs);
        for (FateStore store : FateStore.values()) {
            RadioButton choice = new RadioButton(this);
            choice.setId(View.generateViewId());
            choice.setTag(store);
            choice.setMinHeight(dp(48));
            choice.setText(store.title(language()));
            choice.setTextColor(Color.WHITE);
            choice.setTextSize(15);
            choices.addView(choice, new RadioGroup.LayoutParams(-1, -2));
            if (store == selected) choices.check(choice.getId());
        }

        ReceiptCanvasView sample = new ReceiptCanvasView();
        panel.addView(sample, matchWrap());
        sample.showSample(selected.sample(language()));
        choices.setOnCheckedChangeListener((group, checkedId) -> {
            FateStore store = (FateStore) group.findViewById(checkedId).getTag();
            sample.showSample(store.sample(language()));
        });
        return new AlertDialog.Builder(this)
                .setTitle(t("Магазины судьбы"))
                .setView(scroll)
                .setNegativeButton(t("ОТМЕНА"), null)
                .setPositiveButton(t("Выбрать"), (dialog, which) -> {
                    View choice = choices.findViewById(choices.getCheckedRadioButtonId());
                    FateStore store = (FateStore) choice.getTag();
                    chooseStore(store);
                    if (button != null) button.setText(storeButtonTitle());
                })
                .create();
    }

    private void addReceiptThemeSettings(LinearLayout panel, Switch offersSwitch) {
        Button themeButton = makeButton("", COLOR_PANEL, Color.rgb(235, 194, 54));
        themeButton.setTextSize(14);
        // Share the existing local-day refresh without retaining a dismissed settings window.
        themeButton.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View view) { visibleThemeButton = themeButton; }
            @Override public void onViewDetachedFromWindow(View view) {
                if (visibleThemeButton == view) visibleThemeButton = null;
            }
        });
        LinearLayout.LayoutParams params = matchWrap();
        params.topMargin = dp(10);
        panel.addView(themeButton, params);

        Switch support = makeSettingsSwitch(t("Режим поддержки"), supportMode());
        panel.addView(support, matchWrap());
        panel.addView(makeReceiptDialogText(
                t("Только для новых чеков. В режиме поддержки — добрые товары и предсказания без редких чеков и рекомендаций."),
                11, COLOR_MUTED, false, Gravity.START), matchWrap());

        Runnable refresh = () -> {
            updateThemeButton(themeButton);
            boolean available = !supportMode();
            offersSwitch.setEnabled(available);
            offersSwitch.setAlpha(available ? 1f : .5f);
            offersSwitch.setChecked(available && prefs.getBoolean(KEY_SHOW_OFFERS, true));
            updatePrinterLabel();
        };
        refresh.run();
        themeButton.setOnClickListener(view -> {
            ReceiptTheme[] options = ReceiptTheme.values();
            String[] labels = new String[options.length];
            for (int i = 0; i < options.length; i++) labels[i] = options[i].label(language());
            new AlertDialog.Builder(this).setTitle(t("Тема чека"))
                    .setSingleChoiceItems(labels, ReceiptTheme.selected(prefs).ordinal(), (picker, which) -> {
                        prefs.edit().putString(ReceiptTheme.PREFERENCE, options[which].key).apply();
                        picker.dismiss();
                        refresh.run();
                    }).setNegativeButton(t("ОТМЕНА"), null).show();
        });
        support.setOnCheckedChangeListener((button, checked) -> {
            prefs.edit().putBoolean(ReceiptTheme.SUPPORT, checked).apply();
            refresh.run();
            refreshReceiptExtras(false);
        });
    }

    private void addDailySettings(LinearLayout panel) {
        Switch reminder = makeSettingsSwitch(t("Ежедневное напоминание"), DailyReminder.enabled(prefs));
        LinearLayout.LayoutParams params = matchWrap();
        params.topMargin = dp(10);
        panel.addView(reminder, params);
        Button time = makeButton("", COLOR_PANEL, Color.rgb(235, 194, 54));
        time.setTextSize(14);
        panel.addView(time, matchWrap());
        Button permissions = makeButton(t("Уведомления отключены · Настройки Android"), COLOR_PANEL, COLOR_TEAL);
        permissions.setTextSize(13);
        permissions.setOnClickListener(view -> startActivity(DailyReminder.notificationSettings(this)));
        panel.addView(permissions, matchWrap());
        TextView status = makeReceiptDialogText("", 12, COLOR_TEAL, false, Gravity.START);
        panel.addView(status, matchWrap());
        Button test = makeButton(t("Проверить уведомления"), COLOR_PANEL, COLOR_TEAL);
        test.setTextSize(14);
        test.setOnClickListener(v -> {
            boolean sent = DailyReminder.sendTest(this, prefs);
            Toast.makeText(this, sent ? t("Тест отправлен. Проверьте уведомления.")
                    : t("Не удалось отправить. Проверьте настройки Android."), Toast.LENGTH_SHORT).show();
        });
        panel.addView(test, matchWrap());
        panel.addView(makeReceiptDialogText(
                t("Местное время. В режиме энергосбережения Android может задержать уведомление."),
                11, COLOR_MUTED, false, Gravity.START), matchWrap());
        LinearLayout.LayoutParams widgetParams = matchWrap();
        widgetParams.topMargin = dp(10);
        panel.addView(makeReceiptDialogText(t("ВИДЖЕТ"), 11, COLOR_TEAL, true, Gravity.START), widgetParams);
        panel.addView(makeReceiptDialogText(
                t("Добавь виджет на главный экран. После печати он покажет предсказание из чека дня."),
                11, COLOR_MUTED, false, Gravity.START), matchWrap());

        Runnable refresh = () -> {
            reminder.setChecked(DailyReminder.enabled(prefs));
            int minute = DailyReminder.minute(prefs);
            time.setText(String.format(Locale.ROOT, "%s · %02d:%02d  ▾",
                    t("Время"), minute / 60, minute % 60));
            permissions.setVisibility(DailyReminder.blocked(this, prefs) ? View.VISIBLE : View.GONE);
            boolean on = DailyReminder.enabled(prefs);
            status.setVisibility(on ? View.VISIBLE : View.GONE);
            status.setText(on ? DailyReminder.status(prefs) : "");
            test.setVisibility(on && !DailyReminder.blocked(this, prefs) ? View.VISIBLE : View.GONE);
        };
        refresh.run();
        reminder.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View view) { refreshDailySettings = refresh; }
            @Override public void onViewDetachedFromWindow(View view) {
                if (refreshDailySettings == refresh) refreshDailySettings = null;
            }
        });
        time.setOnClickListener(view -> {
            int minute = DailyReminder.minute(prefs);
            TimePickerDialog picker = new TimePickerDialog(this, (clock, hour, minuteOfHour) -> {
                DailyReminder.changeTime(this, prefs, hour * 60 + minuteOfHour);
                refresh.run();
            }, minute / 60, minute % 60, true);
            picker.setButton(Dialog.BUTTON_POSITIVE, t("ГОТОВО"), picker);
            picker.setButton(Dialog.BUTTON_NEGATIVE, t("ОТМЕНА"), picker);
            picker.show();
        });
        reminder.setOnCheckedChangeListener((button, checked) -> {
            if (checked == DailyReminder.enabled(prefs)) return;
            if (checked && Build.VERSION.SDK_INT >= 33 && DailyReminder.needsPermission(this)) {
                button.setChecked(false);
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, NOTIFICATION_PERMISSION);
                return;
            }
            DailyReminder.setEnabled(this, prefs, checked);
            refresh.run();
        });
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != NOTIFICATION_PERMISSION) return;
        DailyReminder.setEnabled(this, prefs, grantResults.length > 0
                && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED);
        if (refreshDailySettings != null) refreshDailySettings.run();
    }

    private void showSettingsDialog() {
        settlePrinter();
        Dialog dialog = new Dialog(this);
        settingsDialog = dialog;
        dialog.setOnDismissListener(d -> {
            if (settingsDialog == dialog) settingsDialog = null;
        });
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(false);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(18), dp(17), dp(18), dp(16));
        panel.setBackground(rounded(
                Color.rgb(31, 30, 28),
                6,
                Color.rgb(105, 100, 90),
                1
        ));
        scrollView.addView(panel, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        TextView serviceLabel = makeReceiptDialogText(
                t("СЛУЖЕБНЫЙ РЕЖИМ / КАССА 01"),
                11,
                Color.rgb(235, 194, 54),
                true,
                Gravity.CENTER
        );
        panel.addView(serviceLabel, matchWrap());

        TextView title = makeReceiptDialogText(
                t("НАСТРОЙКИ ТЕРМИНАЛА"),
                19,
                Color.WHITE,
                true,
                Gravity.CENTER
        );
        LinearLayout.LayoutParams titleParams = matchWrap();
        titleParams.setMargins(0, dp(4), 0, dp(9));
        panel.addView(title, titleParams);

        View topDivider = new View(this);
        topDivider.setBackgroundColor(Color.rgb(92, 88, 80));
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(1)
        );
        dividerParams.setMargins(0, 0, 0, dp(5));
        panel.addView(topDivider, dividerParams);

        Button languageButton = makeButton(t("ЯЗЫК") + ": "
                + (AppLanguage.SYSTEM.equals(prefs.getString(AppLanguage.PREFERENCE, AppLanguage.SYSTEM))
                    ? t("Системный") + " · " + language().title : language().title),
                COLOR_PANEL, Color.WHITE);
        languageButton.setOnClickListener(view -> {
            String[] choices = {AppLanguage.SYSTEM, "uk", "en", "ru"};
            String[] labels = {t("Системный"), "Українська", "English", "Русский"};
            String current = prefs.getString(AppLanguage.PREFERENCE, AppLanguage.SYSTEM);
            int selected = 0;
            for (int i = 0; i < choices.length; i++) if (choices[i].equals(current)) selected = i;
            new AlertDialog.Builder(this).setTitle(t("ЯЗЫК"))
                    .setSingleChoiceItems(labels, selected, (picker, which) -> {
                        picker.dismiss();
                        dialog.dismiss();
                        changeLanguage(choices[which]);
                        showSettingsDialog();
                    }).setNegativeButton(t("ОТМЕНА"), null).show();
        });
        panel.addView(languageButton, matchWrap());
        TextView languageHint = makeReceiptDialogText(
                t("Язык новых чеков и интерфейса. Сохраненные чеки не изменятся."),
                11, COLOR_MUTED, false, Gravity.START);
        panel.addView(languageHint, matchWrap());

        Button storeButton = makeButton(storeButtonTitle(), COLOR_PANEL, COLOR_TEAL);
        storeButton.setTextSize(14);
        storeButton.setPadding(dp(10), dp(8), dp(10), dp(8));
        storeButton.setOnClickListener(view -> storePicker(storeButton).show());
        LinearLayout.LayoutParams storeParams = matchWrap();
        storeParams.topMargin = dp(10);
        panel.addView(storeButton, storeParams);

        Switch offersSwitch = makeSettingsSwitch(
                t("ДОПТОВАРЫ В ЧЕКЕ"),
                prefs.getBoolean(KEY_SHOW_OFFERS, true)
        );
        addReceiptThemeSettings(panel, offersSwitch);
        addDailySettings(panel);

        Switch vibrationSwitch = makeSettingsSwitch(
                t("ВИБРАЦИЯ КЛАВИШ"),
                prefs.getBoolean(KEY_VIBRATION_ENABLED, true)
        );
        vibrationSwitch.setOnCheckedChangeListener((button, checked) ->
                prefs.edit().putBoolean(KEY_VIBRATION_ENABLED, checked).apply());
        panel.addView(vibrationSwitch, matchWrap());

        Switch soundSwitch = makeSettingsSwitch(t("ЗВУК ПРИНТЕРА"), prefs.getBoolean(KEY_PRINTER_SOUND, false));
        soundSwitch.setOnCheckedChangeListener((button, checked) -> {
            settlePrinter();
            prefs.edit().putBoolean(KEY_PRINTER_SOUND, checked).apply();
            if (checked && foreground) printerFeedback.playFeed();
        });
        panel.addView(soundSwitch, matchWrap());
        panel.addView(makeReceiptDialogText(t("При включении прозвучит образец. Проверь громкость медиа и отключи беззвучный режим."),
                12, COLOR_MUTED, false, Gravity.START), matchWrap());

        offersSwitch.setOnCheckedChangeListener((button, checked) -> {
            // Displaying the effective state in support mode must not change the saved preference.
            if (supportMode() || prefs.getBoolean(KEY_SHOW_OFFERS, true) == checked) return;
            prefs.edit().putBoolean(KEY_SHOW_OFFERS, checked).apply();
            refreshReceiptExtras(false);
        });
        panel.addView(offersSwitch, matchWrap());

        Switch motionSwitch = makeSettingsSwitch(
                t("УМЕНЬШИТЬ АНИМАЦИЮ"),
                prefs.getBoolean(KEY_REDUCE_MOTION, false)
        );
        panel.addView(motionSwitch, matchWrap());

        TextView speedLabel = makeReceiptDialogText(
                t("СКОРОСТЬ ПЕЧАТИ"),
                11,
                COLOR_MUTED,
                true,
                Gravity.START
        );
        LinearLayout.LayoutParams speedLabelParams = matchWrap();
        speedLabelParams.setMargins(0, dp(8), 0, dp(7));
        panel.addView(speedLabel, speedLabelParams);

        LinearLayout speedRow = new LinearLayout(this);
        speedRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] speedLabels = {t("МЕДЛЕННО"), t("ОБЫЧНО"), t("СРАЗУ")};
        String[] speedValues = {PRINT_SPEED_SLOW, PRINT_SPEED_NORMAL, PRINT_SPEED_INSTANT};
        Button[] speedButtons = new Button[speedValues.length];
        String selectedSpeed = prefs.getString(KEY_PRINT_SPEED, PRINT_SPEED_NORMAL);
        for (int i = 0; i < speedValues.length; i++) {
            String speedValue = speedValues[i];
            Button speedButton = makeButton(speedLabels[i], COLOR_PANEL, Color.WHITE);
            speedButton.setTextSize(10);
            speedButton.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            speedButton.setPadding(dp(3), 0, dp(3), 0);
            styleSpeedButton(speedButton, speedValue.equals(selectedSpeed));
            speedButtons[i] = speedButton;
            speedRow.addView(speedButton, rowButtonParams(i == 0 ? 0 : dp(3),
                    i == speedValues.length - 1 ? 0 : dp(3)));
        }
        panel.addView(speedRow, matchWrap());
        TextView motionHint = makeReceiptDialogText("", 12, COLOR_MUTED, false, Gravity.START);
        panel.addView(motionHint, matchWrap());
        Runnable refreshMotion = () -> {
            boolean reduced = motionSwitch.isChecked();
            boolean system = systemMotionEnabled();
            for (Button speed : speedButtons) {
                speed.setEnabled(system && !reduced);
                speed.setAlpha(speed.isEnabled() ? 1f : .55f);
            }
            motionHint.setText(!system ? t("Android отключил анимации. Проверь настройки анимации и энергосбережения.")
                    : reduced ? t("Движение уменьшено: чек появляется сразу. Выключи этот режим для печати по строкам.")
                    : printerMotionEnabled() ? t("Чек печатается по строкам.") : t("Чек появится сразу, без анимации."));
        };
        motionSwitch.setOnCheckedChangeListener((button, checked) -> {
            prefs.edit().putBoolean(KEY_REDUCE_MOTION, checked).apply();
            refreshMotion.run();
        });
        for (int i = 0; i < speedButtons.length; i++) {
            final int index = i;
            speedButtons[i].setOnClickListener(v -> {
                prefs.edit().putString(KEY_PRINT_SPEED, speedValues[index]).apply();
                for (int j = 0; j < speedButtons.length; j++) styleSpeedButton(speedButtons[j], j == index);
                refreshMotion.run();
            });
        }
        refreshMotion.run();

        TextView operationsLabel = makeReceiptDialogText(
                t("СЕРВИСНЫЕ ОПЕРАЦИИ"),
                11,
                COLOR_MUTED,
                true,
                Gravity.START
        );
        LinearLayout.LayoutParams operationsParams = matchWrap();
        operationsParams.setMargins(0, dp(16), 0, dp(7));
        panel.addView(operationsLabel, operationsParams);

        Button resetProfileButton = makeButton(
                t("СБРОСИТЬ ПРЕДПОЧТЕНИЯ"),
                Color.rgb(235, 194, 54),
                COLOR_INK
        );
        resetProfileButton.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        resetProfileButton.setTextSize(12);
        resetProfileButton.setBackground(terminalKey(
                Color.rgb(235, 194, 54),
                Color.rgb(186, 145, 34),
                Color.rgb(255, 220, 92)
        ));
        resetProfileButton.setOnClickListener(view -> showSettingsConfirmation(
                t("СБРОС ПРЕДПОЧТЕНИЙ"),
                t("Забыть выбранные и отмененные товары, любимые темы и недавние фразы? Архив останется на месте."),
                t("СБРОСИТЬ"),
                this::resetPersonalization
        ));
        panel.addView(resetProfileButton, fullButtonParams());

        Button clearArchiveButton = makeButton(
                t("ОЧИСТИТЬ АРХИВ И КОЛЛЕКЦИЮ"),
                Color.rgb(199, 61, 50),
                Color.WHITE
        );
        clearArchiveButton.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        clearArchiveButton.setTextSize(12);
        clearArchiveButton.setBackground(terminalKey(
                Color.rgb(199, 61, 50),
                Color.rgb(151, 42, 36),
                Color.rgb(238, 104, 91)
        ));
        clearArchiveButton.setOnClickListener(view -> showSettingsConfirmation(
                t("ОЧИСТКА КАССЫ"),
                t("Удалить все чеки, избранное, отметки о предсказаниях, коллекцию аномалий и значки? Это действие нельзя отменить."),
                t("ОЧИСТИТЬ"),
                () -> {
                    clearArchiveAndCollection();
                    dialog.dismiss();
                }
        ));
        LinearLayout.LayoutParams clearParams = fullButtonParams();
        clearParams.setMargins(0, dp(7), 0, 0);
        panel.addView(clearArchiveButton, clearParams);

        TextView localData = makeReceiptDialogText(
                t("ДАННЫЕ ХРАНЯТСЯ ТОЛЬКО НА ЭТОМ УСТРОЙСТВЕ"),
                10,
                Color.rgb(156, 151, 141),
                false,
                Gravity.CENTER
        );
        LinearLayout.LayoutParams localDataParams = matchWrap();
        localDataParams.setMargins(0, dp(14), 0, dp(9));
        panel.addView(localData, localDataParams);

        Button closeButton = makeButton(t("ГОТОВО"), Color.rgb(62, 159, 87), Color.WHITE);
        closeButton.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        closeButton.setBackground(terminalKey(
                Color.rgb(62, 159, 87),
                Color.rgb(43, 121, 65),
                Color.rgb(106, 196, 128)
        ));
        closeButton.setOnClickListener(view -> dialog.dismiss());
        panel.addView(closeButton, fullButtonParams());

        dialog.setContentView(scrollView);
        dialog.setOnShowListener(dialogInterface -> {
            Window window = dialog.getWindow();
            if (window != null) {
                window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                WindowManager.LayoutParams attributes = window.getAttributes();
                attributes.dimAmount = 0.82f;
                window.setAttributes(attributes);
                window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                int availableWidth = getResources().getDisplayMetrics().widthPixels - dp(24);
                window.setLayout(Math.min(availableWidth, dp(520)),
                        WindowManager.LayoutParams.WRAP_CONTENT);
            }
            enterImmersiveMode();
        });
        dialog.show();
    }

    private Switch makeSettingsSwitch(String text, boolean checked) {
        Switch switchView = new Switch(this);
        switchView.setText(text);
        switchView.setTextColor(Color.WHITE);
        switchView.setTextSize(13);
        switchView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        switchView.setGravity(Gravity.CENTER_VERTICAL);
        switchView.setMinHeight(dp(46));
        switchView.setPadding(dp(2), 0, dp(2), 0);
        switchView.setChecked(checked);
        switchView.setThumbTintList(new ColorStateList(
                new int[][]{
                        new int[]{android.R.attr.state_checked},
                        new int[0]
                },
                new int[]{Color.rgb(235, 194, 54), Color.rgb(145, 141, 132)}
        ));
        switchView.setTrackTintList(new ColorStateList(
                new int[][]{
                        new int[]{android.R.attr.state_checked},
                        new int[0]
                },
                new int[]{Color.rgb(103, 91, 47), Color.rgb(71, 69, 65)}
        ));
        return switchView;
    }

    private void styleSpeedButton(Button button, boolean selected) {
        if (selected) {
            button.setTextColor(COLOR_INK);
            button.setBackground(terminalKey(
                    Color.rgb(235, 194, 54),
                    Color.rgb(186, 145, 34),
                    Color.rgb(255, 220, 92)
            ));
        } else {
            button.setTextColor(Color.WHITE);
            button.setBackground(terminalKey(
                    Color.rgb(55, 53, 49),
                    Color.rgb(37, 36, 33),
                    Color.rgb(105, 100, 90)
            ));
        }
    }

    private void showSettingsConfirmation(String title, String message, String actionLabel,
                                          Runnable confirmedAction) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout paper = new LinearLayout(this);
        paper.setOrientation(LinearLayout.VERTICAL);
        paper.setPadding(dp(20), dp(18), dp(20), dp(16));
        paper.setBackground(rounded(COLOR_PAPER, 3, Color.rgb(108, 98, 82), 1));

        TextView serviceLabel = makeReceiptDialogText(
                t("ТРЕБУЕТСЯ ПОДТВЕРЖДЕНИЕ"),
                10,
                Color.rgb(95, 88, 75),
                true,
                Gravity.CENTER
        );
        paper.addView(serviceLabel, matchWrap());

        TextView titleView = makeReceiptDialogText(
                title,
                17,
                COLOR_RED,
                true,
                Gravity.CENTER
        );
        LinearLayout.LayoutParams titleParams = matchWrap();
        titleParams.setMargins(0, dp(5), 0, dp(10));
        paper.addView(titleView, titleParams);

        TextView messageView = makeReceiptDialogText(
                message,
                12,
                COLOR_INK,
                false,
                Gravity.START
        );
        LinearLayout.LayoutParams messageParams = matchWrap();
        messageParams.setMargins(0, 0, 0, dp(14));
        paper.addView(messageView, messageParams);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button cancel = makeButton(t("ОТМЕНА"), Color.rgb(68, 66, 61), Color.WHITE);
        cancel.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        cancel.setTextSize(12);
        cancel.setBackground(terminalKey(
                Color.rgb(68, 66, 61),
                Color.rgb(45, 44, 41),
                Color.rgb(115, 109, 98)
        ));
        cancel.setOnClickListener(view -> dialog.dismiss());
        actions.addView(cancel, rowButtonParams(0, dp(4)));

        Button confirm = makeButton(actionLabel, Color.rgb(199, 61, 50), Color.WHITE);
        confirm.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        confirm.setTextSize(12);
        confirm.setBackground(terminalKey(
                Color.rgb(199, 61, 50),
                Color.rgb(151, 42, 36),
                Color.rgb(238, 104, 91)
        ));
        confirm.setOnClickListener(view -> {
            dialog.dismiss();
            confirmedAction.run();
        });
        actions.addView(confirm, rowButtonParams(dp(4), 0));
        paper.addView(actions, matchWrap());

        dialog.setContentView(paper);
        dialog.setOnShowListener(dialogInterface -> {
            Window window = dialog.getWindow();
            if (window != null) {
                window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                WindowManager.LayoutParams attributes = window.getAttributes();
                attributes.dimAmount = 0.86f;
                window.setAttributes(attributes);
                window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                int availableWidth = getResources().getDisplayMetrics().widthPixels - dp(36);
                window.setLayout(Math.min(availableWidth, dp(460)),
                        WindowManager.LayoutParams.WRAP_CONTENT);
            }
            enterImmersiveMode();
        });
        dialog.show();
    }

    private void resetPersonalization() {
        SharedPreferences.Editor editor = prefs.edit()
                .remove(KEY_RECENT_ITEMS)
                .remove(KEY_RETURNED_ITEMS)
                .remove(KEY_LIKED_ITEMS)
                .remove(KEY_RECENT_THEMES)
                .remove(KEY_RECENT_PREDICTIONS)
                .remove(KEY_RECENT_WISHES)
                .remove(KEY_RECENT_RARE_TYPES)
                .remove(KEY_SHARE_COUNT)
                .remove(KEY_RARE_SHARE_COUNT);
        for (Tone tone : Tone.values()) {
            editor.remove(toneKey(KEY_GENERATED_TONE_PREFIX, tone));
            editor.remove(toneKey(KEY_SHARED_TONE_PREFIX, tone));
        }
        for (RareReceiptType type : RARE_RECEIPT_TYPES) {
            editor.remove(recentRarePredictionKey(type));
        }
        for (ContentTheme theme : content.themes) {
            editor.remove(themeScoreKey(theme.key));
        }
        editor.apply();
        refreshReceiptExtras(false);
        Toast.makeText(this, t("Предпочтения кассы сброшены"), Toast.LENGTH_SHORT).show();
    }

    private void clearArchiveAndCollection() {
        cancelPrinterEffects();
        isPrinting = false;
        SharedPreferences.Editor editor = prefs.edit()
                .remove(KEY_HISTORY)
                .remove(ReceiptArchiveStore.METADATA)
                .remove(ReceiptArchiveStore.LAST_DAY)
                .remove(ReceiptArchiveStore.LAST_RECEIPT)
                .remove(ReceiptArchiveStore.LAST_PRINT)
                .remove(ReceiptArchiveStore.LAST_ANSWER_ID)
                .remove(KEY_RARE_RECEIPT_COUNT)
                .remove(KEY_RECENT_RARE_TYPES)
                .remove(KEY_ANOMALY_BADGE)
                .putBoolean(KEY_ANOMALY_COLLECTION_MIGRATED, true);
        for (RareReceiptType type : RARE_RECEIPT_TYPES) {
            editor.remove(anomalyCountKey(type));
            editor.remove(anomalyLastDateKey(type));
            editor.remove(recentRarePredictionKey(type));
        }
        editor.apply();

        DailyWidget.refresh(this);
        refreshTerminalBadge();
        currentReceipt = "";
        displayedReceiptBuilder.setLength(0);
        receiptView.resetReceiptInteractions();
        receiptView.setReceipt(blankReceipt());
        receiptView.setReceiptExtras(Collections.emptyList(), false);
        receiptScroll.scrollTo(0, 0);
        statusText.setVisibility(View.GONE);
        updateButtons();
        Toast.makeText(this, t("Архив и коллекция очищены"), Toast.LENGTH_SHORT).show();
    }

    private void performTerminalHaptic(View view) {
        if (foreground && prefs.getBoolean(KEY_VIBRATION_ENABLED, true)) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        }
    }

    private void showCancelDialog() {
        if (currentReceipt.isEmpty()) {
            Toast.makeText(this, t("Сначала пробей чек"), Toast.LENGTH_SHORT).show();
            return;
        }

        List<ReceiptItem> items = extractReceiptItems(currentReceipt);
        try {
            Set<Integer> canceled = archiveStore.record(currentReceipt).canceledLines;
            List<ReceiptItem> available = new ArrayList<>();
            for (ReceiptItem item : items) {
                if (!canceled.contains(item.lineIndex)) available.add(item);
            }
            items = available;
        } catch (JSONException error) {
            showArchiveError();
            return;
        }
        if (items.isEmpty()) {
            Toast.makeText(this, t("Охране нечего отменять"), Toast.LENGTH_SHORT).show();
            return;
        }

        Dialog dialog = new Dialog(this);
        LinearLayout paper = new LinearLayout(this);
        paper.setOrientation(LinearLayout.VERTICAL);
        paper.setPadding(dp(18), dp(20), dp(18), dp(16));
        paper.setBackground(rounded(COLOR_PAPER, 18));

        TextView serviceLabel = makeReceiptDialogText(
                t("СЛУЖЕБНАЯ ОПЕРАЦИЯ"),
                12,
                COLOR_INK,
                true,
                Gravity.CENTER
        );
        paper.addView(serviceLabel, matchWrap());

        TextView title = makeReceiptDialogText(
                t("ОХРАНА, ОТМЕНА!"),
                19,
                COLOR_RED,
                true,
                Gravity.CENTER
        );
        LinearLayout.LayoutParams titleParams = matchWrap();
        titleParams.setMargins(0, dp(5), 0, dp(8));
        paper.addView(title, titleParams);

        TextView note = makeReceiptDialogText(
                t("Выбери товар, чтобы вычеркнуть его из чека. Вернуть его не получится."),
                14,
                Color.rgb(95, 88, 75),
                false,
                Gravity.CENTER
        );
        LinearLayout.LayoutParams noteParams = matchWrap();
        noteParams.setMargins(0, 0, 0, dp(12));
        paper.addView(note, noteParams);

        ScrollView scroll = new ScrollView(this);
        LinearLayout choices = new LinearLayout(this);
        choices.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(choices, matchWrap());
        paper.addView(scroll, new LinearLayout.LayoutParams(-1, -2, 1f));
        for (ReceiptItem item : items) {
            LinearLayout itemView = new LinearLayout(this);
            itemView.setGravity(Gravity.CENTER_VERTICAL);
            itemView.setMinimumHeight(dp(54));
            itemView.setPadding(dp(12), dp(10), dp(12), dp(10));
            itemView.setBackground(rounded(Color.WHITE, 10, Color.rgb(218, 211, 197), 1));
            itemView.setContentDescription(t("Отменить товар") + ": " + item.displayName);
            itemView.setFocusable(true);
            itemView.addView(makeReceiptDialogText(item.displayName, 14, COLOR_INK, true, Gravity.START),
                    new LinearLayout.LayoutParams(0, -2, 1));
            TextView cross = makeReceiptDialogText("×", 20, Color.rgb(161, 36, 38), true, Gravity.CENTER);
            cross.setBackground(rounded(Color.rgb(255, 230, 221), 16));
            itemView.addView(cross, dp(32), dp(32));
            itemView.setOnClickListener(view -> {
                dialog.dismiss();
                cancelReceiptItem(item);
            });
            LinearLayout.LayoutParams itemParams = matchWrap();
            itemParams.setMargins(0, 0, 0, dp(7));
            choices.addView(itemView, itemParams);
        }

        TextView dismissButton = makeReceiptDialogText(
                t("КАССИР ПЕРЕДУМАЛ"),
                13,
                COLOR_RED,
                true,
                Gravity.CENTER
        );
        dismissButton.setPadding(dp(12), dp(11), dp(12), dp(11));
        dismissButton.setBackground(rounded(COLOR_PAPER, 10, COLOR_RED, 1));
        dismissButton.setOnClickListener(view -> dialog.dismiss());
        LinearLayout.LayoutParams dismissParams = matchWrap();
        dismissParams.setMargins(0, dp(5), 0, 0);
        paper.addView(dismissButton, dismissParams);

        dialog.setContentView(paper);
        dialog.setOnShowListener(dialogInterface -> {
            Window window = dialog.getWindow();
            if (window != null) {
                window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                WindowManager.LayoutParams attributes = window.getAttributes();
                attributes.dimAmount = 0.78f;
                window.setAttributes(attributes);
                window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
                int width = getResources().getDisplayMetrics().widthPixels - dp(36);
                window.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
            }
            enterImmersiveMode();
        });
        dialog.show();
    }

    private TextView makeReceiptDialogText(String text, int textSize, int color,
                                           boolean bold, int gravity) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(textSize);
        view.setTextColor(color);
        view.setTypeface(Typeface.MONOSPACE, bold ? Typeface.BOLD : Typeface.NORMAL);
        view.setGravity(gravity);
        return view;
    }

    private void cancelReceiptItem(ReceiptItem item) {
        try {
            if (!archiveStore.cancel(currentReceipt, item.lineIndex)) return;
        } catch (JSONException | IOException error) {
            showArchiveError();
            return;
        }
        String rememberedItem = item.canonicalName.isEmpty() ? item.displayName : item.canonicalName;
        rememberRecent(KEY_RETURNED_ITEMS, rememberedItem, RETURNED_ITEM_LIMIT);
        rememberRecent(KEY_RECENT_ITEMS, rememberedItem, RECENT_ITEM_LIMIT);

        ContentTheme theme = contentForReceipt(currentReceipt).themeOfItem(rememberedItem);
        if (theme == null) {
            theme = inferReceiptTheme(currentReceipt);
        }
        if (theme != null) {
            adjustThemeScore(theme, -3);
        }

        receiptView.setReceipt(currentReceipt);
        performTerminalHaptic(receiptScroll);
        receiptScroll.post(() -> receiptScroll.fullScroll(View.FOCUS_DOWN));
        Toast.makeText(this, t("ОХРАНА, ОТМЕНА: ") + item.displayName, Toast.LENGTH_SHORT).show();
    }

    private List<UpsellOffer> buildUpsellOffers() {
        List<UpsellOffer> offers = new ArrayList<>();
        List<String> recentItems = readRecent(KEY_RECENT_ITEMS);
        List<String> returnedItems = readRecent(KEY_RETURNED_ITEMS);
        List<String> alreadyInReceipt = receiptCanonicalItems(currentReceipt);
        List<String> selectedItems = new ArrayList<>();
        List<String> selectedThemes = new ArrayList<>();

        for (int i = 0; i < 8 && offers.size() < 2; i++) {
            ContentTheme theme = pickOfferTheme(selectedThemes);
            UpsellOffer offer = pickUpsellOffer(theme, recentItems, returnedItems, selectedItems, alreadyInReceipt);
            if (offer != null) {
                offers.add(offer);
                selectedItems.add(offer.canonicalName);
                selectedThemes.add(offer.theme.key);
            }
        }

        return offers;
    }

    private ContentTheme pickOfferTheme(List<String> excludedThemeKeys) {
        if (content.themes.length == 0) {
            return null;
        }

        List<String> recentThemes = readRecent(KEY_RECENT_THEMES);
        List<ContentTheme> candidates = new ArrayList<>();
        List<Integer> weights = new ArrayList<>();
        int totalWeight = 0;

        for (ContentTheme theme : content.themes) {
            if (excludedThemeKeys.contains(theme.key)) {
                continue;
            }
            int weight = themeWeight(theme, recentThemes);
            candidates.add(theme);
            weights.add(weight);
            totalWeight += weight;
        }

        if (candidates.isEmpty() || totalWeight <= 0) {
            return null;
        }

        int ticket = random.nextInt(totalWeight);
        for (int i = 0; i < candidates.size(); i++) {
            ticket -= weights.get(i);
            if (ticket < 0) {
                return candidates.get(i);
            }
        }
        return candidates.get(candidates.size() - 1);
    }

    private UpsellOffer pickUpsellOffer(ContentTheme theme, List<String> recentItems,
                                        List<String> returnedItems, List<String> selectedItems,
                                        List<String> alreadyInReceipt) {
        if (theme == null || theme.items.totalCount() == 0) {
            return null;
        }

        String item = pickUpsellItem(theme, recentItems, returnedItems, selectedItems, alreadyInReceipt);
        if (item == null) {
            return null;
        }

        int discountPercent = random.nextInt(100) < 78
                ? 15 + random.nextInt(9) * 5
                : 0;
        return new UpsellOffer(item, item, theme, discountPercent);
    }

    private String pickUpsellItem(ContentTheme theme, List<String> recentItems,
                                  List<String> returnedItems, List<String> selectedItems,
                                  List<String> alreadyInReceipt) {
        List<String> blocked = new ArrayList<>(selectedItems);
        blocked.addAll(alreadyInReceipt);

        String item = pickItemByDynamicWeight(theme.items.positive, blocked, recentItems, returnedItems);
        if (item == null) {
            item = pickItemByDynamicWeight(theme.items.neutral, blocked, recentItems, returnedItems);
        }
        return item;
    }

    private void acceptUpsellOffer(UpsellOffer offer) {
        rememberRecent(KEY_LIKED_ITEMS, offer.canonicalName, LIKED_ITEM_LIMIT);
        rememberRecent(KEY_RECENT_ITEMS, offer.canonicalName, RECENT_ITEM_LIMIT);
        adjustThemeScore(offer.theme, 3);

        receiptView.markOfferAccepted(offer.canonicalName);
        performTerminalHaptic(receiptScroll);
        Toast.makeText(this, t("Касса добавила: ") + offer.displayName, Toast.LENGTH_SHORT).show();
    }

    private List<String> receiptCanonicalItems(String receipt) {
        List<String> items = new ArrayList<>();
        for (ReceiptItem item : extractReceiptItems(receipt)) {
            if (!item.canonicalName.isEmpty()) {
                items.add(item.canonicalName);
            }
        }
        return items;
    }

    private List<HistoryReceipt> readHistory() throws JSONException {
        List<HistoryReceipt> receipts = new ArrayList<>();
        for (ReceiptArchiveRecord record : archiveStore.read()) {
            receipts.add(HistoryReceipt.from(record, receipts.size()));
        }
        return receipts;
    }

    private View createHistoryView(List<HistoryReceipt> history, Runnable closeDialog) {
        LinearLayout root = new LinearLayout(this);
        root.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                Math.round(getResources().getDisplayMetrics().heightPixels * 0.70f)));
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(8), dp(16), dp(4));

        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setTextColor(COLOR_PAPER);
        search.setHintTextColor(COLOR_MUTED);
        search.setTextSize(14);
        search.setHint(t("Поиск: текст, магазин, дата"));
        search.setContentDescription(t("Поиск по архиву чеков"));
        root.addView(search, matchWrap());

        LinearLayout filters = new LinearLayout(this);
        filters.setOrientation(LinearLayout.HORIZONTAL);
        CheckBox favoritesOnly = new CheckBox(this);
        favoritesOnly.setText(t("Избранное"));
        favoritesOnly.setTextColor(COLOR_PAPER);
        CheckBox rareOnly = new CheckBox(this);
        rareOnly.setText(t("Редкие"));
        rareOnly.setTextColor(COLOR_PAPER);
        filters.addView(favoritesOnly, new LinearLayout.LayoutParams(0, -2, 1));
        filters.addView(rareOnly, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(filters, matchWrap());

        TextView count = archiveText("", 12, Typeface.NORMAL, COLOR_MUTED);
        count.setPadding(dp(4), dp(4), dp(4), dp(8));
        root.addView(count, matchWrap());

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(false);
        root.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(4), dp(2), dp(4), dp(2));
        scrollView.addView(container, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        Button report = makeButton(t("Закрытие смены"), COLOR_PANEL, COLOR_TEAL);
        report.setOnClickListener(view -> showShiftReport());
        LinearLayout.LayoutParams reportLayout = matchWrap();
        reportLayout.bottomMargin = dp(10);
        container.addView(report, reportLayout);
        Button transfer = makeButton(t("Архив с собой"), COLOR_PANEL, COLOR_TEAL);
        transfer.setOnClickListener(view -> archiveTransfer().show());
        LinearLayout.LayoutParams transferLayout = matchWrap();
        transferLayout.bottomMargin = dp(10);
        container.addView(transfer, transferLayout);
        container.addView(anomalySummary(() -> showAnomalyCollection(closeDialog)));
        LinearLayout results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        container.addView(results, matchWrap());
        int[] visibleLimit = {30};
        String[] displayedDay = {todayKey()};
        Runnable[] render = new Runnable[1];
        render[0] = () -> {
            results.removeAllViews();
            displayedDay[0] = todayKey();
            try {
                List<HistoryReceipt> all = readHistory();
                int matches = 0;
                for (HistoryReceipt receipt : all) {
                    if (!receipt.state.matches(search.getText().toString(), favoritesOnly.isChecked(),
                            rareOnly.isChecked(), receipt.rare)) continue;
                    matches++;
                    if (matches <= visibleLimit[0]) {
                        results.addView(createHistoryCard(receipt, closeDialog, render[0], displayedDay[0]));
                    }
                }
                count.setText(t("Найдено: ") + matches + t(" · Всего: ") + all.size());
                if (matches == 0) {
                    TextView empty = archiveText(all.isEmpty()
                                    ? t("Архив пока пуст. Пробейте первый чек.")
                                    : t("Чеки не найдены. Измените поиск или фильтры."),
                            14, Typeface.NORMAL, COLOR_MUTED);
                    empty.setPadding(dp(8), dp(20), dp(8), dp(20));
                    results.addView(empty, matchWrap());
                } else if (matches > visibleLimit[0]) {
                    Button more = makeButton(t("Показать ещё"), COLOR_PANEL, Color.WHITE);
                    more.setOnClickListener(view -> { visibleLimit[0] += 30; render[0].run(); });
                    results.addView(more, matchWrap());
                }
            } catch (JSONException error) {
                showArchiveError();
            }
        };
        Runnable filterChanged = () -> {
            visibleLimit[0] = 30;
            render[0].run();
            scrollView.scrollTo(0, 0);
        };
        favoritesOnly.setOnCheckedChangeListener((button, checked) -> filterChanged.run());
        rareOnly.setOnCheckedChangeListener((button, checked) -> filterChanged.run());
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterChanged.run();
            }
            @Override public void afterTextChanged(Editable editable) {}
        });
        Runnable refresh = () -> {
            if (!todayKey().equals(displayedDay[0])) render[0].run();
        };
        root.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View view) { refreshArchiveDay = refresh; }
            @Override public void onViewDetachedFromWindow(View view) {
                if (refreshArchiveDay == refresh) refreshArchiveDay = null;
            }
        });
        render[0].run();
        return root;
    }

    private void showShiftReport() {
        if (shiftReportDialog != null && shiftReportDialog.isShowing()) return;
        List<ReceiptArchiveRecord> archive;
        try {
            // Always use the complete archive, independent of filters and visible pages.
            archive = archiveStore.read();
        } catch (JSONException error) {
            showArchiveError();
            return;
        }
        AppLanguage ui = language();
        LinearLayout navigation = new LinearLayout(this);
        navigation.setGravity(Gravity.CENTER_VERTICAL);
        navigation.setPadding(dp(12), dp(12), dp(12), dp(12));
        Button previous = makeButton("‹", COLOR_PANEL, COLOR_TEAL);
        Button next = makeButton("›", COLOR_PANEL, COLOR_TEAL);
        previous.setContentDescription(t("Предыдущая неделя"));
        next.setContentDescription(t("Следующая неделя"));
        for (Button arrow : new Button[]{previous, next}) {
            arrow.setTextSize(24);
            arrow.setPadding(0, 0, 0, 0);
        }
        TextView title = archiveText(t("Закрытие смены"), 16, Typeface.BOLD, COLOR_PAPER);
        title.setGravity(Gravity.CENTER);
        navigation.addView(previous, new LinearLayout.LayoutParams(dp(48), -2));
        navigation.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        navigation.addView(next, new LinearLayout.LayoutParams(dp(48), -2));

        ScrollView scroll = new ScrollView(this);
        ImageView preview = new ImageView(this);
        preview.setAdjustViewBounds(true);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        scroll.addView(preview, new ScrollView.LayoutParams(-1, -2));
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setCustomTitle(navigation)
                .setView(scroll)
                .setNegativeButton(t("Закрыть"), null)
                .setPositiveButton(t("Поделиться"), null)
                .create();
        shiftReportDialog = dialog;
        dialog.setOnDismissListener(closed -> {
            if (shiftReportDialog == closed) shiftReportDialog = null;
        });
        dialog.show();
        Button share = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        int[] weeksBack = {0};
        Runnable refresh = () -> {
            ShiftReport report = new ShiftReport(archive, Calendar.getInstance(), weeksBack[0]);
            Bitmap card = ShareCardRenderer.renderReport(report, ui);
            String text = report.shareText(ui);
            preview.setImageBitmap(card);
            preview.setContentDescription(text);
            scroll.scrollTo(0, 0);
            next.setEnabled(weeksBack[0] > 0);
            next.setAlpha(next.isEnabled() ? 1f : .4f);
            share.setOnClickListener(view -> {
                if (!view.isEnabled()) return;
                view.setEnabled(false);
                previous.setEnabled(false);
                next.setEnabled(false);
                exportShare(dialog, null, ui, card, text);
            });
        };
        previous.setOnClickListener(view -> { weeksBack[0]++; refresh.run(); });
        next.setOnClickListener(view -> {
            if (weeksBack[0] > 0) { weeksBack[0]--; refresh.run(); }
        });
        refresh.run();
    }

    private int discoveredAnomalyCount() {
        int total = 0;
        for (RareReceiptType type : RARE_RECEIPT_TYPES) {
            if (discovered(type)) total++;
        }
        return total;
    }

    private View anomalySummary(Runnable openGallery) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        if (openGallery != null) {
            panel.setBackground(terminalKey(COLOR_PANEL, COLOR_INK, Color.rgb(95, 88, 75)));
            panel.setPadding(dp(14), dp(13), dp(14), dp(14));
            panel.setOnClickListener(view -> openGallery.run());
            LinearLayout.LayoutParams params = matchWrap();
            params.bottomMargin = dp(12);
            panel.setLayoutParams(params);
        }
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        panel.addView(header, matchWrap());
        header.addView(archiveText(t("Коллекция аномалий"), 15, Typeface.BOLD, COLOR_PAPER),
                new LinearLayout.LayoutParams(0, -2, 1));
        header.addView(archiveText(discoveredAnomalyCount() + " / " + RARE_RECEIPT_TYPES.length,
                15, Typeface.BOLD, COLOR_TEAL));
        if (openGallery != null) {
            header.addView(archiveText(" ›", 20, Typeface.BOLD, COLOR_PAPER));
        }
        LinearLayout progress = new LinearLayout(this);
        LinearLayout.LayoutParams params = matchWrap();
        params.topMargin = dp(9);
        panel.addView(progress, params);
        for (RareReceiptType type : RARE_RECEIPT_TYPES) {
            View segment = new View(this);
            segment.setBackground(rounded(discovered(type) ? type.badgeColor : Color.rgb(82, 80, 73), 2));
            LinearLayout.LayoutParams segmentParams = new LinearLayout.LayoutParams(0, dp(6), 1);
            segmentParams.setMargins(dp(2), 0, dp(2), 0);
            progress.addView(segment, segmentParams);
        }
        return panel;
    }

    private void showAnomalyCollection(Runnable closeArchive) {
        if (anomalyGallery != null && anomalyGallery.isShowing()) return;

        // A discovery can outlive its archived document. Use insertion order, not the
        // printed date: a receipt from the future can have an intentionally later date.
        EnumMap<RareReceiptType, String> latest = new EnumMap<>(RareReceiptType.class);
        int found = discoveredAnomalyCount();
        if (found > 0) {
            try {
                for (ReceiptArchiveRecord record : archiveStore.read()) {
                    RareReceiptType type = detectRareReceiptType(record.receipt);
                    if (type != null && discovered(type) && !latest.containsKey(type)) {
                        latest.put(type, record.receipt);
                        if (latest.size() == found) break;
                    }
                }
            } catch (JSONException error) {
                showArchiveError();
            }
        }

        Dialog gallery = new Dialog(this);
        anomalyGallery = gallery;
        gallery.requestWindowFeature(Window.FEATURE_NO_TITLE);
        gallery.setOnDismissListener(dialog -> {
            if (anomalyGallery == dialog) anomalyGallery = null;
        });
        gallery.getWindow().setBackgroundDrawable(rounded(COLOR_BG, 12));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(16), dp(16), dp(12));
        root.addView(anomalySummary(null), matchWrap());
        ScrollView scroll = new ScrollView(this);
        LinearLayout cards = new LinearLayout(this);
        cards.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(cards, -1, -2);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        String hint = found == RARE_RECEIPT_TYPES.length
                ? t("Коллекция собрана! Выберите значок для своего терминала.")
                : t("Каждый новый тип редкого чека открывает значок. Выберите один для своего терминала.");
        TextView info = archiveText(hint, 13, Typeface.NORMAL, COLOR_MUTED);
        info.setPadding(0, dp(12), 0, dp(12));
        cards.addView(info, matchWrap());

        List<Runnable> badgeUpdates = new ArrayList<>();
        for (RareReceiptType type : RARE_RECEIPT_TYPES) {
            String receipt = latest.get(type);
            Runnable open = receipt == null ? null : () -> {
                gallery.dismiss();
                openArchivedReceipt(receipt, closeArchive);
            };
            LinearLayout.LayoutParams params = matchWrap();
            params.bottomMargin = dp(10);
            cards.addView(anomalyCard(type, badgeUpdates, open), params);
        }
        Button done = makeButton(t("ГОТОВО"), Color.rgb(235, 194, 54), COLOR_INK);
        done.setOnClickListener(view -> gallery.dismiss());
        root.addView(done, matchWrap());
        gallery.setContentView(root);
        gallery.setOnShowListener(dialog -> {
            int width = getResources().getDisplayMetrics().widthPixels - dp(24);
            int height = Math.round(getResources().getDisplayMetrics().heightPixels * .86f);
            gallery.getWindow().setLayout(Math.min(width, dp(520)), Math.min(height, dp(840)));
            enterImmersiveMode();
        });
        gallery.show();
    }

    private View anomalyCard(RareReceiptType type, List<Runnable> badgeUpdates, Runnable openLatest) {
        int count = prefs.getInt(anomalyCountKey(type), 0);
        boolean unlocked = count > 0;
        ReceiptVisualStyle style = type.style;
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(12), dp(12), dp(12), dp(12));
        card.setBackground(unlocked ? rounded(style.paperColor, 7, style.borderColor, 1)
                : rounded(COLOR_PANEL, 7, Color.rgb(74, 72, 66), 1));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView code = archiveText(type.code, 13, Typeface.BOLD, unlocked ? COLOR_INK : COLOR_MUTED);
        code.setPadding(dp(8), dp(6), dp(8), dp(6));
        code.setBackground(rounded(unlocked ? type.badgeColor : Color.TRANSPARENT,
                5, unlocked ? COLOR_INK : COLOR_MUTED, 1));
        if (unlocked) {
            code.setCompoundDrawablesWithIntrinsicBounds(0, type.icon(), 0, 0);
            code.setCompoundDrawablePadding(dp(4));
            code.setRotation(-5f);
        }
        header.addView(code);
        LinearLayout details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);
        details.setPadding(dp(12), 0, 0, 0);
        header.addView(details, new LinearLayout.LayoutParams(0, -2, 1));
        details.addView(archiveText(unlocked ? t(type.title) : "???", 15, Typeface.BOLD,
                unlocked ? style.inkColor : COLOR_MUTED), matchWrap());
        card.addView(header, matchWrap());

        if (!unlocked) {
            details.addView(archiveText(t("Пока не найдено"), 12, Typeface.NORMAL, COLOR_MUTED), matchWrap());
            return card;
        }
        String date = prefs.getString(anomalyLastDateKey(type), "");
        String meta = t("Найдено: ") + count + (date.isEmpty() ? "" : "\n" + t("Последняя находка: ") + date);
        details.addView(archiveText(meta, 12, Typeface.NORMAL, style.mutedColor), matchWrap());
        TextView worn = archiveText("✓ " + t("На терминале"), 12, Typeface.BOLD, style.inkColor);
        details.addView(worn, matchWrap());

        LinearLayout actions = new LinearLayout(this);
        LinearLayout.LayoutParams actionParams = matchWrap();
        actionParams.topMargin = dp(12);
        card.addView(actions, actionParams);
        Button use = makeButton("", COLOR_PANEL, COLOR_INK);
        use.setTextSize(13);
        use.setPadding(dp(6), dp(6), dp(6), dp(6));
        Runnable update = () -> {
            boolean active = selectedAnomalyBadge() == type;
            worn.setVisibility(active ? View.VISIBLE : View.GONE);
            use.setSelected(active);
            use.setText(active ? t("Снять значок") : t("Выбрать значок"));
            use.setContentDescription(use.getText() + " · " + t(type.title));
            use.setBackground(rounded(active ? type.badgeColor : Color.rgb(235, 194, 54), 7));
        };
        badgeUpdates.add(update);
        update.run();
        use.setOnClickListener(view -> {
            if (!discovered(type)) return;
            SharedPreferences.Editor editor = prefs.edit();
            if (selectedAnomalyBadge() == type) editor.remove(KEY_ANOMALY_BADGE);
            else editor.putString(KEY_ANOMALY_BADGE, type.name());
            editor.apply();
            refreshTerminalBadge();
            for (Runnable refresh : badgeUpdates) refresh.run();
        });
        actions.addView(use, new LinearLayout.LayoutParams(0, -1, 1));
        if (openLatest != null) {
            Button open = makeButton(t("Открыть последний чек"), COLOR_PANEL, COLOR_PAPER);
            open.setTextSize(13);
            open.setPadding(dp(6), dp(6), dp(6), dp(6));
            open.setOnClickListener(view -> openLatest.run());
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1, 1);
            params.setMarginStart(dp(8));
            actions.addView(open, params);
        }
        return card;
    }

    private void showOutcomePicker(ReceiptArchiveRecord receipt, Runnable onChange) {
        if (outcomeDialog != null && outcomeDialog.isShowing()) return;
        ForecastOutcome[] options = ForecastOutcome.values();
        String[] labels = new String[options.length + (receipt.forecastOutcome == null ? 0 : 1)];
        for (int i = 0; i < options.length; i++) labels[i] = options[i].title(language());
        if (receipt.forecastOutcome != null) labels[options.length] = t("Убрать отметку");
        outcomeDialog = new AlertDialog.Builder(this)
                .setTitle(t("Сбылось?"))
                .setItems(labels, (dialog, which) -> {
                    try {
                        archiveStore.setForecastOutcome(receipt.receipt, which < options.length ? options[which] : null);
                        onChange.run();
                    } catch (JSONException | IOException error) {
                        showArchiveError();
                    }
                })
                .setNegativeButton(t("ОТМЕНА"), null)
                .setOnDismissListener(dialog -> {
                    if (outcomeDialog == dialog) outcomeDialog = null;
                })
                .show();
    }

    private View createHistoryCard(HistoryReceipt receipt, Runnable closeDialog, Runnable onChange, String today) {
        ReceiptVisualStyle visualStyle = visualStyleFor(receipt.rawReceipt);
        String[] raw = receipt.rawReceipt.split("\n");
        FateStore store = FateStore.saved(raw);
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        if (store == FateStore.CLASSIC) {
            card.setBackground(rounded(COLOR_PAPER, 6, Color.rgb(226, 217, 196), 1));
        } else {
            card.setBackground(rounded(store.paper, 6, store.accent, 1));
            TextView name = archiveText(raw[0], 14, Typeface.BOLD, store.ink);
            name.setGravity(Gravity.CENTER);
            card.addView(name, matchWrap());
            card.addView(new FateStamp(this, raw[raw.length - 2]), new LinearLayout.LayoutParams(-1, dp(36)));
        }

        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        cardParams.setMargins(0, 0, 0, dp(10));
        card.setLayoutParams(cardParams);

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(topRow, matchWrap());

        TextView title = archiveText(receipt.number, 15, Typeface.BOLD, COLOR_INK);
        topRow.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView badge = archiveText(
                receipt.type,
                11,
                Typeface.BOLD,
                receipt.rare ? visualStyle.accentColor : COLOR_INK
        );
        badge.setGravity(Gravity.CENTER);
        badge.setPadding(dp(8), dp(3), dp(8), dp(3));
        badge.setBackground(rounded(
                receipt.rare ? visualStyle.paperColor : Color.rgb(235, 227, 205),
                5,
                receipt.rare ? visualStyle.borderColor : Color.rgb(214, 204, 181),
                1
        ));
        topRow.addView(badge, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        if (!receipt.date.isEmpty()) {
            TextView date = archiveText(receipt.date, 12, Typeface.NORMAL, Color.rgb(95, 88, 75));
            LinearLayout.LayoutParams dateParams = matchWrap();
            dateParams.setMargins(0, dp(3), 0, 0);
            card.addView(date, dateParams);
        }

        TextView shop = archiveText(receipt.shop, 13, Typeface.BOLD, COLOR_INK);
        LinearLayout.LayoutParams shopParams = matchWrap();
        shopParams.setMargins(0, dp(8), 0, 0);
        card.addView(shop, shopParams);

        TextView prediction = archiveText(receipt.prediction, 14, Typeface.NORMAL, COLOR_INK);
        prediction.setLineSpacing(0f, 1.08f);
        LinearLayout.LayoutParams predictionParams = matchWrap();
        predictionParams.setMargins(0, dp(7), 0, dp(10));
        card.addView(prediction, predictionParams);

        if (receipt.state.canMark(today)) {
            ForecastOutcome outcome = receipt.state.forecastOutcome;
            String question = t("Сбылось?");
            String label = outcome == null ? question : outcome.title(language());
            Button mark = makeButton(label + "  ▾", outcome == null ? 0xffefe8d9 : 0xffd2efe7, COLOR_INK);
            mark.setContentDescription(outcome == null ? question : question + " " + label);
            mark.setTextSize(14);
            mark.setPadding(dp(8), dp(6), dp(8), dp(6));
            mark.setOnClickListener(view -> showOutcomePicker(receipt.state, onChange));
            card.addView(mark, matchWrap());
        }

        if (!receipt.state.canceledLines.isEmpty()) {
            TextView canceled = archiveText(t("Отменено: ") + receipt.state.canceledLines.size()
                    + t(" поз. · изменения сохранены"), 12, Typeface.BOLD, COLOR_RED);
            card.addView(canceled, matchWrap());
        }

        Button favorite = makeButton(receipt.state.favorite ? t("★ В избранном") : t("☆ В избранное"),
                COLOR_PANEL, Color.WHITE);
        favorite.setContentDescription(receipt.state.favorite
                ? t("Убрать чек из избранного") : t("Добавить чек в избранное"));
        favorite.setOnClickListener(view -> {
            try {
                archiveStore.setFavorite(receipt.rawReceipt, !receipt.state.favorite);
                onChange.run();
            } catch (JSONException | IOException error) {
                showArchiveError();
            }
        });
        LinearLayout.LayoutParams favoriteParams = matchWrap();
        favoriteParams.setMargins(0, dp(6), 0, dp(6));
        card.addView(favorite, favoriteParams);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        card.addView(actions, matchWrap());

        Button openButton = makeButton(t("Открыть"), COLOR_RED, Color.WHITE);
        Button shareOldButton = makeButton(t("Поделиться"), COLOR_PANEL, Color.WHITE);
        actions.addView(openButton, rowButtonParams(0, dp(4)));
        actions.addView(shareOldButton, rowButtonParams(dp(4), 0));

        openButton.setOnClickListener(view -> openArchivedReceipt(receipt.rawReceipt, closeDialog));
        shareOldButton.setOnClickListener(view -> shareReceipt(receipt.rawReceipt));

        return card;
    }

    private void openArchivedReceipt(String receipt, Runnable closeDialog) {
        closeDialog.run();
        settlePrinter();
        currentReceipt = receipt;
        receiptView.resetReceiptInteractions();
        receiptView.setReceipt(currentReceipt);
        receiptScroll.scrollTo(0, 0);
        statusText.setVisibility(View.GONE);
        refreshReceiptExtras(false);
        updateButtons();
    }

    private TextView archiveText(String text, int sizeSp, int style, int color) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(color);
        view.setTextSize(sizeSp);
        view.setTypeface(Typeface.create(Typeface.MONOSPACE, style));
        return view;
    }

    private void shareReceipt() {
        if (currentReceipt.isEmpty()) {
            Toast.makeText(this, t("Сначала пробей чек"), Toast.LENGTH_SHORT).show();
            return;
        }

        shareReceipt(currentReceipt);
    }

    private void shareReceipt(String receipt) {
        if (sharePreview != null && sharePreview.isShowing()) return;
        if (receipt.isEmpty()) {
            Toast.makeText(this, t("Сначала пробей чек"), Toast.LENGTH_SHORT).show();
            return;
        }

        ReceiptArchiveRecord state;
        try {
            state = archiveStore.record(receipt);
        } catch (JSONException error) {
            showArchiveError();
            return;
        }
        settlePrinter();
        ReceiptVisualStyle style = visualStyleFor(receipt);
        ShareCard card = new ShareCard(state, extractPredictionText(receipt), style.paperColor,
                style.inkColor, style == ReceiptVisualStyle.REGULAR ? 0xffc53a2b : style.accentColor);
        sharePreview = new SharePreviewDialog(this, language(), card, state.shareText(),
                () -> renderReceiptShareImage(state),
                (dialog, image, text) -> exportShare(dialog, receipt, card.language, image, text));
        sharePreview.setOnDismissListener(dialog -> {
            if (sharePreview == dialog) sharePreview = null;
        });
        sharePreview.show();
    }

    private void exportShare(Dialog dialog, String receipt, AppLanguage documentLanguage,
                             Bitmap image, String text) {
        // Encode the visible bitmap off the UI thread, only after an explicit Share tap.
        new Thread(() -> {
            Uri uri;
            try {
                uri = createShareImage(image);
            } catch (IOException error) {
                uri = null;
            }
            Intent intent = shareIntent(documentLanguage, text, uri);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed() || !dialog.isShowing()) return;
                dialog.dismiss();
                if (receipt != null) recordShareAttempt(receipt);
                startActivity(Intent.createChooser(intent, t(receipt == null ? "Поделиться" : "Поделиться чеком")));
            });
        }, "receipt-export").start();
    }

    static Intent shareIntent(AppLanguage documentLanguage, String text, Uri imageUri) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType(imageUri == null ? "text/plain" : "image/png");
        intent.putExtra(Intent.EXTRA_SUBJECT, documentLanguage.text("Фискальный Оракул"));
        intent.putExtra(Intent.EXTRA_TEXT, text);
        if (imageUri != null) {
            intent.putExtra(Intent.EXTRA_STREAM, imageUri);
            intent.setClipData(new ClipData(documentLanguage.text("Чек судьбы"),
                    new String[]{"image/png"}, new ClipData.Item(imageUri)));
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        }
        return intent;
    }

    private Uri createShareImage(Bitmap bitmap) throws IOException {
        File folder = new File(getCacheDir(), "shared_receipts");
        if (!folder.exists() && !folder.mkdirs()) {
            throw new IOException("Could not create receipt cache folder");
        }
        cleanupOldShareImages(folder);

        File file = File.createTempFile("receipt-", ".png", folder);
        try (FileOutputStream output = new FileOutputStream(file)) {
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                throw new IOException("Could not encode receipt image");
            }
        } catch (IOException error) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
            throw error;
        }
        return ReceiptImageProvider.uriForFile(this, file);
    }

    private void cleanupOldShareImages(File folder) {
        File[] files = folder.listFiles();
        if (files == null) {
            return;
        }

        long keepAfter = System.currentTimeMillis() - 24L * 60L * 60L * 1000L;
        for (File file : files) {
            if (file.isFile() && file.getName().endsWith(".png") && file.lastModified() < keepAfter) {
                //noinspection ResultOfMethodCallIgnored
                file.delete();
            }
        }
    }

    private Bitmap renderReceiptShareImage(ReceiptArchiveRecord state) {
        String receipt = state.receipt;
        ReceiptVisualStyle visualStyle = visualStyleFor(receipt);
        FateStore store = FateStore.saved(receipt.split("\n"));
        final int imageWidth = 1080;
        final int outerMargin = 64;
        final int paperWidth = imageWidth - outerMargin * 2;
        final int paperPadding = 58;
        final int topTear = 30;
        final int bottomTear = 30;
        final int contentWidth = paperWidth - paperPadding * 2;

        Paint bodyPaint = textPaint(30, Typeface.NORMAL, visualStyle.inkFor(store));
        Paint boldPaint = textPaint(31, Typeface.BOLD, visualStyle.inkFor(store));
        Paint titlePaint = textPaint(34, Typeface.BOLD, visualStyle.inkFor(store));
        Paint accentPaint = textPaint(30, Typeface.BOLD, visualStyle.accentFor(store));
        Paint mutedPaint = textPaint(24, Typeface.NORMAL, visualStyle.mutedColor);

        List<ReceiptRenderLine> lines = layoutReceiptLines(
                receipt,
                bodyPaint,
                boldPaint,
                titlePaint,
                accentPaint,
                contentWidth,
                state.canceledLines,
                store
        );

        int contentHeight = 0;
        for (ReceiptRenderLine line : lines) {
            contentHeight += line.height;
        }

        int paperHeight = topTear + paperPadding + contentHeight + paperPadding + bottomTear;
        int imageHeight = paperHeight + outerMargin * 2;
        // A transferred paper may be much taller than one printed by this terminal.
        float imageScale = Math.min(1f, 8192f / imageHeight);
        Bitmap bitmap = Bitmap.createBitmap((int) Math.ceil(imageWidth * imageScale),
                (int) Math.ceil(imageHeight * imageScale), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.scale(imageScale, imageScale);

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(store == FateStore.NEW_YEAR ? NewYearLights.BACKDROP : COLOR_BG);
        canvas.drawRect(0, 0, imageWidth, imageHeight, paint);
        drawBackgroundGrain(canvas, imageWidth, imageHeight, receipt.hashCode());
        if (store == FateStore.NEW_YEAR) NewYearLights.draw(canvas, imageWidth, outerMargin * .85f);

        int paperLeft = outerMargin;
        int paperTop = outerMargin;
        Path paperPath = receiptPaperPath(paperLeft, paperTop, paperWidth, paperHeight, receipt.hashCode());

        paint.setColor(Color.argb(70, 0, 0, 0));
        canvas.save();
        canvas.translate(0, 10);
        canvas.drawPath(paperPath, paint);
        canvas.restore();

        paint.setColor(visualStyle.paperFor(store));
        canvas.drawPath(paperPath, paint);
        drawPaperGrain(canvas, paperLeft, paperTop, paperWidth, paperHeight, receipt.hashCode());
        drawReceiptStyleDecorations(canvas, visualStyle, paperPath, paperLeft, paperTop,
                paperWidth, paperHeight, 2.5f, 19f, AppLanguage.forReceipt(receipt));

        int y = paperTop + topTear + paperPadding;
        int textLeft = paperLeft + paperPadding;
        int textRight = textLeft + contentWidth;
        for (int i = 0; i < lines.size(); i++) {
            ReceiptRenderLine line = lines.get(i);
            int lineOffset = receiptLineOffset(visualStyle, line, i, 2.5f);
            drawReceiptLine(canvas, line, textLeft + lineOffset, textRight + lineOffset, y,
                    bodyPaint, boldPaint, titlePaint, accentPaint, mutedPaint,
                    receipt.hashCode(), visualStyle);
            drawReceiptLineOverlay(canvas, visualStyle, line, textLeft, textRight, y,
                    2.5f, receipt.hashCode());
            y += line.height;
        }

        return bitmap;
    }

    private List<ReceiptRenderLine> layoutReceiptLines(String receipt, Paint bodyPaint,
                                                       Paint boldPaint, Paint titlePaint,
                                                       Paint accentPaint, int width, Set<Integer> canceledLines,
                                                       FateStore store) {
        List<ReceiptRenderLine> output = new ArrayList<>();
        String[] rawLines = receipt.split("\n", -1);
        boolean inPrediction = false;

        for (int i = 0; i < rawLines.length; i++) {
            String raw = rawLines[i];
            if (raw.trim().isEmpty()) {
                output.add(new ReceiptRenderLine("", "blank", lineHeight(bodyPaint, 0.85f)));
                inPrediction = false;
                continue;
            }

            if (raw.startsWith("----------------")) {
                output.add(new ReceiptRenderLine("", "separator", lineHeight(bodyPaint, 1f)));
                continue;
            }

            if (raw.startsWith("QR:")) {
                continue;
            }

            if (store != FateStore.CLASSIC && i >= rawLines.length - 2 && FateStore.stampStyle(raw) == store) {
                output.add(new ReceiptRenderLine(raw, "stamp", lineHeight(accentPaint, 2.75f)));
                continue;
            }

            String kind = "body";
            Paint paint = bodyPaint;
            if (i == 0 || i == 1) {
                kind = "title";
                paint = titlePaint;
            } else if (ReceiptArchiveRecord.isPredictionHeader(raw)) {
                kind = "accent";
                paint = accentPaint;
                inPrediction = true;
            } else if (AppLanguage.startsWith(raw, "ЧЕК N") || AppLanguage.startsWith(raw, "ИТОГО:")) {
                kind = "bold";
                paint = boldPaint;
                inPrediction = false;
            } else if (isRareHeaderLine(raw)) {
                kind = "accent";
                paint = accentPaint;
            } else if (raw.startsWith("***")) {
                kind = "accent";
                paint = accentPaint;
            } else if (inPrediction) {
                kind = "prediction";
                paint = boldPaint;
            }

            int height;
            if ("title".equals(kind)) {
                height = lineHeight(titlePaint, 1.28f);
            } else if ("prediction".equals(kind)) {
                height = lineHeight(boldPaint, 1.35f);
            } else {
                height = lineHeight(paint, 1.27f);
            }
            for (String wrapped : wrapText(raw, paint, width)) {
                output.add(new ReceiptRenderLine(wrapped, kind, height, canceledLines.contains(i)));
            }
        }

        return output;
    }

    private boolean isRareHeaderLine(String line) {
        return AppLanguage.startsWith(line, "ОПЛАТА ОТКЛОНЕНА")
                || AppLanguage.startsWith(line, "ВОЗВРАТ СУДЬБЫ")
                || AppLanguage.startsWith(line, "ЧЕК ИЗ БУДУЩЕГО")
                || AppLanguage.startsWith(line, "СЛУЖЕБНЫЙ ДОКУМЕНТ")
                || AppLanguage.startsWith(line, "ДОКУМЕНТ НЕ ДЛЯ ВАС")
                || AppLanguage.startsWith(line, "ПРИЧИНА:")
                || AppLanguage.startsWith(line, "ПОМЕТКА:")
                || AppLanguage.startsWith(line, "ОСНОВАНИЕ:")
                || AppLanguage.startsWith(line, "ДОСТУП:");
    }

    private int lineHeight(Paint paint, float multiplier) {
        return Math.max(1, Math.round(paint.getTextSize() * multiplier));
    }

    private List<String> wrapText(String text, Paint paint, int width) {
        List<String> lines = new ArrayList<>();
        if (paint.measureText(text) <= width) {
            lines.add(text);
            return lines;
        }

        StringBuilder current = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = current.length() == 0 ? word : current + " " + word;
            if (paint.measureText(candidate) <= width) {
                current = new StringBuilder(candidate);
            } else {
                if (current.length() > 0) {
                    lines.add(current.toString());
                }
                current = new StringBuilder(word);
            }
        }

        if (current.length() > 0) {
            lines.add(current.toString());
        }
        return lines;
    }

    private void drawReceiptStyleDecorations(Canvas canvas, ReceiptVisualStyle visualStyle,
                                             Path paperPath, int left, int top, int width, int height,
                                             float unit, float labelTextSize, AppLanguage documentLanguage) {
        if (visualStyle == ReceiptVisualStyle.REGULAR) {
            return;
        }

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(2f, unit * 1.2f));
        paint.setColor(visualStyle.borderColor);
        canvas.drawPath(paperPath, paint);

        if (visualStyle == ReceiptVisualStyle.SERVICE) {
            paint.setStrokeWidth(Math.max(1f, unit * 0.55f));
            paint.setColor(withAlpha(visualStyle.separatorColor, 35));
            float step = 34f * unit;
            for (float y = top + 42f * unit; y < top + height - 18f * unit; y += step) {
                canvas.drawLine(left + 10f * unit, y, left + width - 10f * unit, y, paint);
            }
        } else if (visualStyle == ReceiptVisualStyle.FUTURE) {
            paint.setStrokeWidth(Math.max(1f, unit * 0.8f));
            paint.setPathEffect(new DashPathEffect(new float[]{3f * unit, 4f * unit}, 0f));
            paint.setColor(withAlpha(visualStyle.accentColor, 115));
            float guideX = left + width - 11f * unit;
            canvas.drawLine(guideX, top + 30f * unit, guideX,
                    top + height - 18f * unit, paint);
            paint.setPathEffect(null);
        } else if (visualStyle == ReceiptVisualStyle.REFUND) {
            paint.setStrokeWidth(Math.max(1f, unit * 0.8f));
            paint.setColor(withAlpha(visualStyle.accentColor, 85));
            canvas.drawLine(left + 8f * unit, top + 32f * unit,
                    left + 8f * unit, top + height - 18f * unit, paint);
            canvas.drawLine(left + width - 8f * unit, top + 32f * unit,
                    left + width - 8f * unit, top + height - 18f * unit, paint);
        } else if (visualStyle == ReceiptVisualStyle.DECLINED) {
            paint.setStrokeWidth(Math.max(2f, unit * 1.5f));
            paint.setColor(withAlpha(visualStyle.accentColor, 150));
            for (int i = 0; i < 4; i++) {
                float x = left + (10f + i * 8f) * unit;
                canvas.drawLine(x, top + 10f * unit, x + 6f * unit, top + 18f * unit, paint);
            }
        } else if (visualStyle == ReceiptVisualStyle.CLASSIFIED) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(visualStyle.inkColor);
            for (int i = 0; i < 3; i++) {
                float x = left + (10f + i * 15f) * unit;
                canvas.drawRect(x, top + 11f * unit, x + 11f * unit,
                        top + 16f * unit, paint);
            }
        }

        Paint labelPaint = textPaint(labelTextSize, Typeface.BOLD, visualStyle.accentColor);
        float horizontalPadding = 6f * unit;
        String stampText = documentLanguage.text(visualStyle.stampText);
        float stampWidth = labelPaint.measureText(stampText) + horizontalPadding * 2f;
        float stampRight = left + width - 9f * unit;
        RectF stamp = new RectF(
                stampRight - stampWidth,
                top + 8f * unit,
                stampRight,
                top + 23f * unit
        );
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1.5f, unit));
        paint.setColor(visualStyle.accentColor);
        canvas.drawRect(stamp, paint);
        float baseline = stamp.centerY() - (labelPaint.ascent() + labelPaint.descent()) / 2f;
        drawCenteredText(canvas, stampText, stamp.centerX(), baseline, labelPaint);
    }

    private int receiptLineOffset(ReceiptVisualStyle visualStyle, ReceiptRenderLine line,
                                  int index, float unit) {
        if (visualStyle != ReceiptVisualStyle.FUTURE
                || "title".equals(line.kind)
                || "separator".equals(line.kind)
                || "blank".equals(line.kind)) {
            return 0;
        }
        return Math.round((index % 2 == 0 ? 1.4f : -1.4f) * unit);
    }

    private void drawReceiptLineOverlay(Canvas canvas, ReceiptVisualStyle visualStyle,
                                        ReceiptRenderLine line, int left, int right, int y,
                                        float unit, int seed) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (visualStyle == ReceiptVisualStyle.CLASSIFIED && line.text.startsWith("1 x ")) {
            Random overlayRandom = new Random(seed * 31L + line.text.hashCode());
            float width = right - left;
            float barLeft = left + width * (0.52f + overlayRandom.nextFloat() * 0.12f);
            float barRight = Math.min(right, barLeft + width * (0.22f + overlayRandom.nextFloat() * 0.12f));
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(visualStyle.inkColor);
            canvas.drawRect(barLeft, y + line.height * 0.28f, barRight,
                    y + line.height * 0.76f, paint);
        } else if (visualStyle == ReceiptVisualStyle.DECLINED
                && AppLanguage.startsWith(line.text, "ИТОГО:")) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(2f, unit * 1.2f));
            paint.setColor(visualStyle.accentColor);
            float strikeY = y + line.height * 0.55f;
            canvas.drawLine(left, strikeY, right, strikeY, paint);
        } else if (visualStyle == ReceiptVisualStyle.SERVICE
                && "accent".equals(line.kind)) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1f, unit * 0.8f));
            paint.setColor(visualStyle.accentColor);
            float size = 4f * unit;
            canvas.drawRect(left - 7f * unit, y + line.height * 0.35f,
                    left - 7f * unit + size, y + line.height * 0.35f + size, paint);
        }
    }

    private int withAlpha(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    private int blendColors(int first, int second, float secondRatio) {
        float ratio = Math.max(0f, Math.min(1f, secondRatio));
        float firstRatio = 1f - ratio;
        return Color.rgb(
                Math.round(Color.red(first) * firstRatio + Color.red(second) * ratio),
                Math.round(Color.green(first) * firstRatio + Color.green(second) * ratio),
                Math.round(Color.blue(first) * firstRatio + Color.blue(second) * ratio)
        );
    }

    private void drawReceiptLine(Canvas canvas, ReceiptRenderLine line, int left, int right, int y,
                                 Paint bodyPaint, Paint boldPaint, Paint titlePaint, Paint accentPaint,
                                 Paint mutedPaint, int seed, ReceiptVisualStyle visualStyle) {
        if ("blank".equals(line.kind)) {
            return;
        }

        if ("separator".equals(line.kind)) {
            Paint separatorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            separatorPaint.setColor(visualStyle.separatorColor);
            separatorPaint.setStrokeWidth(3f);
            separatorPaint.setPathEffect(new DashPathEffect(new float[]{12f, 10f}, 0f));
            canvas.drawLine(left, y + line.height / 2f, right, y + line.height / 2f, separatorPaint);
            return;
        }

        if ("stamp".equals(line.kind)) {
            FateStamp.draw(canvas, line.text, (left + right) / 2f, y + line.height / 2f,
                    right - left, line.height);
            return;
        }

        Paint paint = bodyPaint;
        if ("bold".equals(line.kind) || "prediction".equals(line.kind)) {
            paint = boldPaint;
        } else if ("title".equals(line.kind)) {
            paint = titlePaint;
        } else if ("accent".equals(line.kind)) {
            paint = accentPaint;
        }

        float baseline = y + (line.height - paint.descent() - paint.ascent()) / 2f;
        if ("title".equals(line.kind)) {
            drawCenteredText(canvas, line.text, (left + right) / 2f, baseline, paint);
        } else {
            canvas.drawText(line.text, left, baseline, paint);
        }
        if (line.canceled) {
            Paint strike = new Paint(Paint.ANTI_ALIAS_FLAG);
            strike.setColor(visualStyle.accentColor);
            strike.setStrokeWidth(Math.max(1.5f, paint.getTextSize() / 12f));
            float strikeY = baseline + paint.ascent() * 0.34f;
            canvas.drawLine(left, strikeY, Math.min(right, left + paint.measureText(line.text)),
                    strikeY, strike);
        }
    }

    private Paint textPaint(float textSize, int style, int color) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        paint.setColor(color);
        paint.setTextSize(textSize);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, style));
        return paint;
    }

    private void drawCenteredText(Canvas canvas, String text, float centerX, float baseline, Paint paint) {
        canvas.drawText(text, centerX - paint.measureText(text) / 2f, baseline, paint);
    }

    private Path receiptPaperPath(int left, int top, int width, int height, int seed) {
        Random pathRandom = new Random(seed);
        int right = left + width;
        int bottom = top + height;
        Path path = new Path();
        path.moveTo(left, top + 12 + pathRandom.nextInt(12));
        for (int x = left + 28; x < right; x += 28) {
            path.lineTo(x, top + 8 + pathRandom.nextInt(18));
        }
        path.lineTo(right, top + 14);
        path.lineTo(right, bottom - 14);
        for (int x = right - 28; x > left; x -= 28) {
            path.lineTo(x, bottom - 8 - pathRandom.nextInt(18));
        }
        path.lineTo(left, bottom - 14);
        path.close();
        return path;
    }

    private void drawBackgroundGrain(Canvas canvas, int width, int height, int seed) {
        Random grain = new Random(seed * 31L);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        for (int i = 0; i < 700; i++) {
            int alpha = 10 + grain.nextInt(22);
            paint.setColor(Color.argb(alpha, 255, 248, 232));
            canvas.drawCircle(grain.nextInt(width), grain.nextInt(height), 1 + grain.nextInt(3), paint);
        }
    }

    private void drawPaperGrain(Canvas canvas, int left, int top, int width, int height, int seed) {
        Random grain = new Random(seed * 17L);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        for (int i = 0; i < 950; i++) {
            int alpha = 8 + grain.nextInt(20);
            paint.setColor(Color.argb(alpha, 46, 38, 28));
            canvas.drawPoint(left + grain.nextInt(width), top + grain.nextInt(height), paint);
        }

        paint.setColor(Color.argb(26, 255, 255, 255));
        paint.setStrokeWidth(2f);
        for (int y = top + 36; y < top + height; y += 72) {
            canvas.drawLine(left + 18, y, left + width - 18, y, paint);
        }
    }

    private String blankReceipt() {
        String heading = FateStore.selected(prefs) == FateStore.NEW_YEAR
                ? FateStore.NEW_YEAR.title(language()) + "\n" : t("ООО \"Случайность и Партнеры\"\n");
        if (isDailyDone()) {
            return heading
                    + t("ЧЕК СОХРАНЕН В АРХИВЕ\n\n")
                    + t("Открой чек дня или пробей дополнительный.\n")
                    + t("Отрыв бумаги не удаляет сохраненный чек.");
        }
        return heading
                + t("КАССА ОТКРЫТА\n\n")
                + t("ЧЕК ДНЯ: не пробит\n")
                + t("ИТОГО: ожидает странностей\n\n")
                + t("ПРЕДСКАЗАНИЕ:\n")
                + t("нажми кнопку, и бумага сама все расскажет");
    }

    private void updateShopControls(boolean enabled) {
        FateStore store = FateStore.selected(prefs);
        boolean festive = store == FateStore.NEW_YEAR;
        if (displayedStore != store) {
            displayedStore = store;
            int backdrop = festive ? NewYearLights.BACKDROP : COLOR_BG;
            int rim = festive ? NewYearLights.GOLD : Color.rgb(64, 58, 52);
            terminalRoot.setBackgroundColor(backdrop);
            terminalTitle.setTextColor(festive ? NewYearLights.GOLD : Color.WHITE);
            printer.setBackground(rounded(festive ? store.ink : COLOR_PANEL, 8, rim, 1));
            garland.setVisibility(festive ? View.VISIBLE : View.GONE);
            // The paper paints its own backdrop. A rim would only show below short receipts.
            receiptScroll.setBackground(festive ? rounded(backdrop, 6) : rounded(backdrop, 6, rim, 1));
            receiptActions.setBackground(rounded(festive ? store.ink : Color.rgb(30, 29, 27),
                    8, festive ? rim : Color.rgb(83, 79, 71), 1));
            dailyButton.setBackground(rounded(festive ? store.accent : COLOR_RED, 7));
            askButton.setBackground(terminalKey(festive ? store.ink : COLOR_PANEL,
                    festive ? backdrop : Color.rgb(31, 30, 28), festive ? rim : COLOR_TEAL));
            askButton.setTextColor(festive ? store.paper : COLOR_TEAL);
            wishButton.setText(festive ? t("Чек желаний") : FateStore.NEW_YEAR.title(language()));
            wishButton.setBackground(terminalKey(festive ? store.accent : FateStore.NEW_YEAR.ink,
                    NewYearLights.BACKDROP, NewYearLights.GOLD));
            wishButton.setTextColor(festive ? store.paper : NewYearLights.GOLD);
            wishButton.setPadding(dp(14), 0, dp(14), 0);
        }
        boolean show = festive || NewYear.shouldInvite(prefs, Calendar.getInstance());
        if (show != (wishButton.getVisibility() == View.VISIBLE)) {
            wishButton.setVisibility(show ? View.VISIBLE : View.GONE);
            terminalRoot.requestApplyInsets();
        }
        wishButton.setEnabled(enabled);
        wishButton.setAlpha(enabled ? 1f : .55f);
    }

    private void updateButtons() {
        updatePrinterLabel();
        if (visibleThemeButton != null) updateThemeButton(visibleThemeButton);
        boolean enabled = !isPrinting && !isTearing;
        updateShopControls(enabled);
        String daily = ReceiptArchiveStore.dailyReceipt(prefs, todayKey());
        boolean dailyDone = !daily.isEmpty();
        boolean hasReceipt = !currentReceipt.isEmpty();
        boolean answer = ReceiptArchiveRecord.isAnswer(currentReceipt);

        dailyButton.setVisibility(!dailyDone || !daily.equals(currentReceipt) ? View.VISIBLE : View.GONE);
        receiptActions.setVisibility(View.VISIBLE);
        dailyButton.setEnabled(enabled);
        dailyButton.setText(dailyDone ? t("Открыть чек дня") : t("Пробить чек дня"));
        askButton.setEnabled(enabled);
        askButton.setAlpha(enabled ? 1f : .55f);
        extraButton.setEnabled(enabled);
        tearButton.setVisibility(hasReceipt ? View.VISIBLE : View.GONE);
        tearButton.setEnabled(enabled && hasReceipt);
        historyButton.setEnabled(enabled);
        settingsButton.setEnabled(enabled);
        shareButton.setEnabled(enabled && hasReceipt);
        cancelButton.setVisibility(answer ? View.GONE : View.VISIBLE);
        cancelButton.setEnabled(enabled && hasReceipt && !answer);
        dailyButton.setAlpha(dailyButton.isEnabled() ? 1f : 0.55f);
        extraButton.setAlpha(extraButton.isEnabled() ? 1f : 0.55f);
        shareButton.setAlpha(shareButton.isEnabled() ? 1f : 0.55f);
        cancelButton.setAlpha(cancelButton.isEnabled() ? 1f : 0.55f);
        historyButton.setAlpha(historyButton.isEnabled() ? 1f : 0.55f);
        settingsButton.setAlpha(settingsButton.isEnabled() ? 1f : 0.55f);
    }

    private boolean isDailyDone() {
        return !ReceiptArchiveStore.dailyReceipt(prefs, todayKey()).isEmpty();
    }

    private String todayKey() {
        return ReceiptArchiveStore.todayKey();
    }

    private String pick(String[] values) {
        if (values.length == 0) {
            return t("Почти план");
        }
        return t(values[random.nextInt(values.length)]);
    }

    private String pickWeighted(ToneBuckets buckets, ToneWeights weights) {
        return pickWeightedText(buckets, weights).text;
    }

    private PickedText pickWeightedText(ToneBuckets buckets, ToneWeights weights) {
        Tone tone = pickTone(buckets, weights);
        return new PickedText(pick(bucketForTone(buckets, tone)), tone);
    }

    private Tone pickTone(ToneBuckets buckets, ToneWeights weights) {
        int positive = buckets.positive.length > 0 ? Math.max(0, weights.positive) : 0;
        int neutral = buckets.neutral.length > 0 ? Math.max(0, weights.neutral) : 0;
        int negative = buckets.negative.length > 0 ? Math.max(0, weights.negative) : 0;
        int total = positive + neutral + negative;

        if (total <= 0) {
            if (buckets.neutral.length > 0) {
                return Tone.NEUTRAL;
            }
            if (buckets.positive.length > 0) {
                return Tone.POSITIVE;
            }
            return Tone.NEGATIVE;
        }

        int ticket = random.nextInt(total);
        if (ticket < positive) {
            return Tone.POSITIVE;
        }
        ticket -= positive;
        if (ticket < neutral) {
            return Tone.NEUTRAL;
        }
        return Tone.NEGATIVE;
    }

    private String[] bucketForTone(ToneBuckets buckets, Tone tone) {
        if (tone == Tone.POSITIVE) {
            return buckets.positive;
        }
        if (tone == Tone.NEGATIVE) {
            return buckets.negative;
        }
        return buckets.neutral;
    }

    private String toneKey(String prefix, Tone tone) {
        return prefix + tone.key;
    }

    private String themeScoreKey(String themeKey) {
        return KEY_THEME_SCORE_PREFIX + themeKey;
    }

    private String recentRarePredictionKey(RareReceiptType type) {
        return KEY_RECENT_RARE_PREDICTIONS_PREFIX + type.name().toLowerCase(Locale.ROOT);
    }

    private String shorten(String value, int max) {
        if (value.length() <= max) {
            return value;
        }
        return value.substring(0, Math.max(0, max - 1)) + ".";
    }

    private Button makeButton(String text, int background, int textColor) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextSize(15);
        button.setTextColor(textColor);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setMinHeight(dp(48));
        button.setPadding(dp(12), 0, dp(12), 0);
        button.setBackground(rounded(background, 7));
        button.setStateListAnimator(null);
        return button;
    }

    private ImageButton makeIconButton(int icon, String description, int background, int iconColor) {
        ImageButton button = new ImageButton(this);
        button.setImageResource(icon);
        button.setImageTintList(ColorStateList.valueOf(iconColor));
        button.setContentDescription(description);
        button.setScaleType(android.widget.ImageView.ScaleType.CENTER_INSIDE);
        button.setPadding(dp(12), dp(12), dp(12), dp(12));
        button.setBackground(rounded(background, 7));
        button.setStateListAnimator(null);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            button.setTooltipText(description);
        }
        return button;
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        return drawable;
    }

    private GradientDrawable rounded(int color, int radiusDp, int strokeColor, int strokeDp) {
        GradientDrawable drawable = rounded(color, radiusDp);
        drawable.setStroke(dp(strokeDp), strokeColor);
        return drawable;
    }

    private StateListDrawable terminalKey(int normalColor, int pressedColor, int strokeColor) {
        StateListDrawable drawable = new StateListDrawable();
        drawable.addState(
                new int[]{android.R.attr.state_pressed},
                rounded(pressedColor, 4, Color.rgb(34, 33, 30), 2)
        );
        drawable.addState(
                new int[0],
                rounded(normalColor, 4, strokeColor, 1)
        );
        return drawable;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
    }

    private LinearLayout.LayoutParams fullButtonParams() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(50)
        );
    }

    private LinearLayout.LayoutParams terminalButtonParams(int leftMargin, int rightMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.MATCH_PARENT,
                1f
        );
        params.setMargins(leftMargin, 0, rightMargin, 0);
        return params;
    }

    private LinearLayout.LayoutParams rowButtonParams(int leftMargin, int rightMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0,
                dp(48),
                1f
        );
        params.setMargins(leftMargin, 0, rightMargin, 0);
        return params;
    }

    private int dp(int value) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(value * density);
    }

    private float sp(float value) {
        return value * getResources().getDisplayMetrics().scaledDensity;
    }

    private static class ReceiptContent {
        final RegisterAnswers answers;
        final NewYear newYear;
        final String[] shops;
        final String[] cashiers;
        final ToneBuckets items;
        final String[] moods;
        final ToneBuckets predictions;
        final ContentTheme[] themes;
        final String[] rareNotes;
        final String[] paymentDeclinedPredictions;
        final String[] fateRefundPredictions;
        final String[] futurePredictions;
        final String[] serviceDocumentPredictions;
        final String[] classifiedPredictions;

        private ReceiptContent(RegisterAnswers answers, NewYear newYear, String[] shops, String[] cashiers,
                               ToneBuckets items, String[] moods,
                               ToneBuckets predictions, ContentTheme[] themes, String[] rareNotes,
                               String[] paymentDeclinedPredictions,
                               String[] fateRefundPredictions,
                               String[] futurePredictions,
                               String[] serviceDocumentPredictions,
                               String[] classifiedPredictions) {
            this.answers = answers;
            this.newYear = newYear;
            this.shops = shops;
            this.cashiers = cashiers;
            this.items = items;
            this.moods = moods;
            this.predictions = predictions;
            this.themes = themes;
            this.rareNotes = rareNotes;
            this.paymentDeclinedPredictions = paymentDeclinedPredictions;
            this.fateRefundPredictions = fateRefundPredictions;
            this.futurePredictions = futurePredictions;
            this.serviceDocumentPredictions = serviceDocumentPredictions;
            this.classifiedPredictions = classifiedPredictions;
        }

        static ReceiptContent load(Activity activity, AppLanguage language) {
            return new ReceiptContent(
                    readAnswers(activity, language),
                    readNewYear(activity, language),
                    readStringArray(activity, language, "shops.json", DEFAULT_SHOPS),
                    readStringArray(activity, language, "cashiers.json", DEFAULT_CASHIERS),
                    readToneBuckets(activity, language, "items_by_tone.json", DEFAULT_ITEMS),
                    readStringArray(activity, language, "moods.json", DEFAULT_MOODS),
                    readToneBuckets(activity, language, "predictions_by_tone.json", DEFAULT_PREDICTIONS),
                    readThemes(activity, language, "themes.json"),
                    readStringArray(activity, language, "rare_notes.json", DEFAULT_RARE_NOTES),
                    readStringArray(activity, language, "rare_payment_declined_predictions.json",
                            DEFAULT_PAYMENT_DECLINED_PREDICTIONS),
                    readStringArray(activity, language, "rare_fate_refund_predictions.json",
                            DEFAULT_FATE_REFUND_PREDICTIONS),
                    readStringArray(activity, language, "rare_future_predictions.json", FUTURE_WARNINGS),
                    readStringArray(activity, language, "rare_service_document_predictions.json",
                            DEFAULT_SERVICE_DOCUMENT_PREDICTIONS),
                    readStringArray(activity, language, "rare_classified_predictions.json", CLASSIFIED_PREDICTIONS)
            );
        }

        int totalItemCount() {
            int total = items.totalCount();
            for (ContentTheme theme : themes) {
                total += theme.items.totalCount();
            }
            return total;
        }

        Tone toneOfPrediction(String value) {
            Tone tone = predictions.toneOf(value);
            if (tone != null) {
                return tone;
            }
            for (ContentTheme theme : themes) {
                tone = theme.predictions.toneOf(value);
                if (tone != null) {
                    return tone;
                }
            }
            return null;
        }

        String matchItemName(String value) {
            String target = cleanDisplayItemName(value);
            String matched = items.matchingValue(target);
            if (!matched.isEmpty()) {
                return matched;
            }
            for (ContentTheme theme : themes) {
                matched = theme.items.matchingValue(target);
                if (!matched.isEmpty()) {
                    return matched;
                }
            }
            return target;
        }

        ContentTheme themeOfItem(String value) {
            for (ContentTheme theme : themes) {
                if (theme.matchesItem(value)) {
                    return theme;
                }
            }
            return null;
        }

        private String cleanDisplayItemName(String value) {
            String target = value.trim();
            if (AppLanguage.startsWith(target, "Скидка: ")) {
                return AppLanguage.afterLabel(target, "Скидка: ");
            }
            return target;
        }

        private static NewYear readNewYear(Activity activity, AppLanguage language) {
            try (InputStream input = activity.getAssets().open(language.contentPath("new_year.json"))) {
                JSONObject source = new JSONObject(readAll(input));
                return new NewYear(language, readStringArray(source.optJSONArray("items")),
                        readStringArray(source.optJSONArray("wishes")));
            } catch (IOException | JSONException error) {
                return new NewYear(language, new String[0], new String[0]);
            }
        }

        private static RegisterAnswers readAnswers(Activity activity, AppLanguage language) {
            try (InputStream input = activity.getAssets().open(language.contentPath("ask_register.json"))) {
                return new RegisterAnswers(language, new JSONArray(readAll(input)));
            } catch (IOException | JSONException error) {
                return new RegisterAnswers(language, new JSONArray());
            }
        }

        private static ToneBuckets readToneBuckets(Activity activity, AppLanguage language, String fileName, String[] fallback) {
            try (InputStream input = activity.getAssets().open(language.contentPath(fileName))) {
                ToneBuckets buckets = readToneBuckets(new JSONObject(readAll(input)));
                if (buckets.totalCount() == 0) {
                    return ToneBuckets.neutral(language.texts(fallback));
                }
                return buckets;
            } catch (IOException | JSONException e) {
                return ToneBuckets.neutral(language.texts(fallback));
            }
        }

        private static ContentTheme[] readThemes(Activity activity, AppLanguage language, String fileName) {
            try (InputStream input = activity.getAssets().open(language.contentPath(fileName))) {
                JSONObject object = new JSONObject(readAll(input));
                JSONArray array = object.optJSONArray("themes");
                if (array == null) {
                    return new ContentTheme[0];
                }

                List<ContentTheme> themes = new ArrayList<>();
                for (int i = 0; i < array.length(); i++) {
                    JSONObject themeObject = array.optJSONObject(i);
                    if (themeObject == null) {
                        continue;
                    }

                    String key = themeObject.optString("key", "").trim();
                    if (key.isEmpty()) {
                        continue;
                    }

                    ToneBuckets items = readToneBuckets(themeObject.optJSONObject("items"));
                    ToneBuckets predictions = readToneBuckets(themeObject.optJSONObject("predictions"));
                    if (items.totalCount() == 0 && predictions.totalCount() == 0) {
                        continue;
                    }

                    themes.add(new ContentTheme(key, items, predictions));
                }
                return themes.toArray(new ContentTheme[0]);
            } catch (IOException | JSONException e) {
                return new ContentTheme[0];
            }
        }

        private static ToneBuckets readToneBuckets(JSONObject object) {
            if (object == null) {
                return ToneBuckets.empty();
            }
            return new ToneBuckets(
                    readStringArray(object.optJSONArray("positive")),
                    readStringArray(object.optJSONArray("neutral")),
                    readStringArray(object.optJSONArray("negative"))
            );
        }

        private static String[] readStringArray(Activity activity, AppLanguage language, String fileName, String[] fallback) {
            try (InputStream input = activity.getAssets().open(language.contentPath(fileName))) {
                String[] values = readStringArray(new JSONArray(readAll(input)));
                return values.length == 0 ? language.texts(fallback) : values;
            } catch (IOException | JSONException e) {
                return language.texts(fallback);
            }
        }

        private static String[] readStringArray(JSONArray array) {
            if (array == null) {
                return new String[0];
            }

            List<String> values = new ArrayList<>();
            for (int i = 0; i < array.length(); i++) {
                String value = array.optString(i, "").trim();
                if (!value.isEmpty()) {
                    values.add(value);
                }
            }
            return values.toArray(new String[0]);
        }

        private static String readAll(InputStream input) throws IOException {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            return output.toString("UTF-8");
        }
    }

    private static class ToneBuckets {
        final String[] positive;
        final String[] neutral;
        final String[] negative;

        ToneBuckets(String[] positive, String[] neutral, String[] negative) {
            this.positive = positive;
            this.neutral = neutral;
            this.negative = negative;
        }

        static ToneBuckets empty() {
            return new ToneBuckets(new String[0], new String[0], new String[0]);
        }

        static ToneBuckets neutral(String[] values) {
            return new ToneBuckets(new String[0], values, new String[0]);
        }

        // Exclude entire buckets, not just their weights: fallback paths can try every tone.
        ToneBuckets onlyPositive(String... fallback) {
            return new ToneBuckets(positive.length == 0 ? fallback : positive, new String[0], new String[0]);
        }

        int totalCount() {
            return positive.length + neutral.length + negative.length;
        }

        List<String> all() {
            List<String> values = new ArrayList<>();
            Collections.addAll(values, positive);
            Collections.addAll(values, neutral);
            Collections.addAll(values, negative);
            return values;
        }

        Tone toneOf(String value) {
            String target = value.trim();
            if (!matchingValue(positive, target).isEmpty()) {
                return Tone.POSITIVE;
            }
            if (!matchingValue(neutral, target).isEmpty()) {
                return Tone.NEUTRAL;
            }
            if (!matchingValue(negative, target).isEmpty()) {
                return Tone.NEGATIVE;
            }
            return null;
        }

        String matchingValue(String target) {
            String matched = matchingValue(positive, target);
            if (!matched.isEmpty()) {
                return matched;
            }
            matched = matchingValue(neutral, target);
            if (!matched.isEmpty()) {
                return matched;
            }
            return matchingValue(negative, target);
        }

        private String matchingValue(String[] values, String target) {
            for (String value : values) {
                if (matchesValue(value, target)) {
                    return value;
                }
            }
            return "";
        }

        static boolean matchesValue(String value, String target) {
            String cleanTarget = target.trim();
            if (value.equals(cleanTarget)) {
                return true;
            }
            if (!cleanTarget.endsWith(".")) {
                return false;
            }

            String prefix = cleanTarget.substring(0, cleanTarget.length() - 1);
            return prefix.length() >= 8 && value.startsWith(prefix);
        }
    }

    private static class ContentTheme {
        final String key;
        final ToneBuckets items;
        final ToneBuckets predictions;

        ContentTheme(String key, ToneBuckets items, ToneBuckets predictions) {
            this.key = key;
            this.items = items;
            this.predictions = predictions;
        }

        boolean matchesItem(String value) {
            return !items.matchingValue(value).isEmpty();
        }

        boolean matchesPrediction(String value) {
            return !predictions.matchingValue(value).isEmpty();
        }
    }

    private static class ToneWeights {
        final int positive;
        final int neutral;
        final int negative;

        ToneWeights(int positive, int neutral, int negative) {
            this.positive = positive;
            this.neutral = neutral;
            this.negative = negative;
        }
    }

    private static class PickedText {
        final String text;
        final Tone tone;

        PickedText(String text, Tone tone) {
            this.text = text;
            this.tone = tone;
        }
    }

    private static class ReceiptItem {
        final String displayName;
        final String canonicalName;
        final int lineIndex;

        ReceiptItem(String displayName, String canonicalName, int lineIndex) {
            this.displayName = displayName;
            this.canonicalName = canonicalName;
            this.lineIndex = lineIndex;
        }
    }

    private static class UpsellOffer {
        final String displayName;
        final String canonicalName;
        final ContentTheme theme;
        final int discountPercent;

        UpsellOffer(String displayName, String canonicalName, ContentTheme theme,
                    int discountPercent) {
            this.displayName = displayName;
            this.canonicalName = canonicalName;
            this.theme = theme;
            this.discountPercent = discountPercent;
        }
    }

    private static class HistoryReceipt {
        final ReceiptArchiveRecord state;
        final String rawReceipt;
        final String number;
        final String date;
        final String shop;
        final String type;
        final String prediction;
        final boolean rare;

        private HistoryReceipt(ReceiptArchiveRecord state, String number, String date, String shop,
                               String type, String prediction, boolean rare) {
            this.state = state;
            this.rawReceipt = state.receipt;
            this.number = number;
            this.date = date;
            this.shop = shop;
            this.type = type;
            this.prediction = prediction;
            this.rare = rare;
        }

        static HistoryReceipt from(ReceiptArchiveRecord state, int index) {
            String receipt = state.receipt;
            AppLanguage documentLanguage = AppLanguage.forReceipt(receipt);
            String[] lines = receipt.split("\n");
            String number = documentLanguage.text("ЧЕК ") + (index + 1);
            String date = "";
            String shop = lines.length > 1 && !lines[1].trim().isEmpty()
                    ? lines[1].trim()
                    : documentLanguage.text("Архивный чек");
            String prediction = ReceiptArchiveRecord.prediction(receipt);
            boolean rare = false;

            for (String line : lines) {
                String trimmed = line.trim();
                if (AppLanguage.startsWith(trimmed, "ЧЕК N")) {
                    number = trimmed;
                } else if (AppLanguage.startsWith(trimmed, "Дата:")) {
                    date = AppLanguage.afterLabel(trimmed, "Дата:");
                } else if (trimmed.startsWith("***")
                        || AppLanguage.startsWith(trimmed, "ОПЛАТА ОТКЛОНЕНА")
                        || AppLanguage.startsWith(trimmed, "ВОЗВРАТ СУДЬБЫ")
                        || AppLanguage.startsWith(trimmed, "ЧЕК ИЗ БУДУЩЕГО")
                        || AppLanguage.startsWith(trimmed, "СЛУЖЕБНЫЙ ДОКУМЕНТ")
                        || AppLanguage.startsWith(trimmed, "ДОКУМЕНТ НЕ ДЛЯ ВАС")) {
                    rare = true;
                }
            }

            String type;
            if (ReceiptArchiveRecord.isAnswer(number)) {
                type = documentLanguage.text("ОТВЕТ");
                rare = false;
            } else if (NewYear.isWish(receipt)) {
                type = lines[1]; // The printed number still identifies this as a bonus.
                shop = lines[2]; // Feature the cashier instead of repeating the section name.
                rare = false;
            } else if (AppLanguage.contains(number, "/ ОТКЛОНЕНО")) {
                type = documentLanguage.text("ОТКЛОНЕНО");
                rare = true;
            } else if (AppLanguage.contains(number, "/ ВОЗВРАТ")) {
                type = documentLanguage.text("ВОЗВРАТ");
                rare = true;
            } else if (AppLanguage.contains(number, "/ БУДУЩЕЕ")) {
                type = documentLanguage.text("БУДУЩЕЕ");
                rare = true;
            } else if (AppLanguage.contains(number, "/ АКТ")) {
                type = documentLanguage.text("АКТ");
                rare = true;
            } else if (AppLanguage.contains(number, "/ НЕ ДЛЯ ВАС")) {
                type = documentLanguage.text("СКРЫТО");
                rare = true;
            } else if (rare) {
                type = documentLanguage.text("РЕДКИЙ");
            } else if (AppLanguage.contains(number, "/ ДЕНЬ")) {
                type = documentLanguage.text("ДЕНЬ");
            } else if (AppLanguage.contains(number, "/ БОНУС")) {
                type = documentLanguage.text("БОНУС");
            } else {
                type = documentLanguage.text("ЧЕК");
            }

            String preview = prediction.length() == 0
                    ? documentLanguage.text("Предсказание спряталось в складках чека.")
                    : shortenPreview(prediction, 118);
            return new HistoryReceipt(state, number, date, shop, type, preview, rare);
        }

        private static String shortenPreview(String value, int max) {
            if (value.length() <= max) {
                return value;
            }
            return value.substring(0, Math.max(0, max - 1)).trim() + ".";
        }
    }

    private class ReceiptCanvasView extends View {
        private String receipt = "";
        private ReceiptVisualStyle visualStyle = ReceiptVisualStyle.REGULAR;
        private FateStore store = FateStore.CLASSIC;
        private List<ReceiptRenderLine> lines = Collections.emptyList();
        private List<UpsellOffer> offers = Collections.emptyList();
        private final List<String> acceptedOfferNames = new ArrayList<>();
        private Set<Integer> canceledLineIndexes = Collections.emptySet();
        private final List<RectF> offerHitRects = new ArrayList<>();
        private int lastContentWidth = -1;
        private int contentHeight = 0;
        private int visualSeed = 5713;
        private boolean receiptExtrasEnabled = false;
        private final int touchSlop;
        private float touchDownX;
        private float touchDownY;
        private int touchedTarget = Integer.MIN_VALUE;

        private final Paint bodyPaint = textPaint(sp(13.5f), Typeface.NORMAL, COLOR_INK);
        private final Paint boldPaint = textPaint(sp(14), Typeface.BOLD, COLOR_INK);
        private final Paint titlePaint = textPaint(sp(15), Typeface.BOLD, COLOR_INK);
        private final Paint accentPaint = textPaint(sp(14), Typeface.BOLD, COLOR_RED);
        private final Paint mutedPaint = textPaint(sp(11), Typeface.NORMAL, Color.rgb(95, 88, 75));
        private final Paint marketTitlePaint = textPaint(sp(12), Typeface.BOLD, COLOR_INK);
        private final Paint marketBodyPaint = textPaint(sp(12), Typeface.BOLD, COLOR_INK);
        private final Paint marketMetaPaint = textPaint(
                sp(10), Typeface.NORMAL, Color.rgb(95, 88, 75));
        private final Paint marketAccentPaint = textPaint(sp(11), Typeface.BOLD, COLOR_RED);
        private final Paint marketWhitePaint = textPaint(sp(10), Typeface.BOLD, Color.WHITE);
        private final Paint drawingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        ReceiptCanvasView() {
            super(MainActivity.this);
            setWillNotDraw(false);
            setClickable(true);
            touchSlop = ViewConfiguration.get(MainActivity.this).getScaledTouchSlop();
        }

        void setReceipt(String value) {
            try {
                canceledLineIndexes = archiveStore.record(currentReceipt).canceledLines;
            } catch (JSONException error) {
                canceledLineIndexes = Collections.emptySet();
            }
            String text = value == null ? "" : value;
            // While the paper is moving, the identifying footer is not visible yet.
            display(text, isPrinting ? currentReceipt : text);
        }

        void showSample(String sample) {
            setClickable(false);
            setContentDescription(sample);
            display(sample, sample);
        }

        private void display(String text, String document) {
            receipt = text;
            store = FateStore.saved(document.split("\n"));
            if (this == receiptView && currentReceipt.isEmpty() && FateStore.selected(prefs) == FateStore.NEW_YEAR) {
                store = FateStore.NEW_YEAR;
            }
            visualStyle = visualStyleFor(receipt);
            applyVisualStyle();
            // Match export: a reopened classic receipt must not inherit the previous shop's paper grain.
            visualSeed = document.isEmpty() ? 5713 : document.hashCode();
            lastContentWidth = -1;
            requestLayout();
            invalidate();
        }

        private void applyVisualStyle() {
            bodyPaint.setColor(visualStyle.inkFor(store));
            boldPaint.setColor(visualStyle.inkFor(store));
            titlePaint.setColor(visualStyle.inkFor(store));
            accentPaint.setColor(visualStyle.accentFor(store));
            mutedPaint.setColor(visualStyle.mutedColor);
            marketTitlePaint.setColor(visualStyle.inkFor(store));
            marketBodyPaint.setColor(visualStyle.inkFor(store));
            marketMetaPaint.setColor(visualStyle.mutedColor);
            marketAccentPaint.setColor(visualStyle.accentFor(store));
        }

        void resetReceiptInteractions() {
            offers = Collections.emptyList();
            acceptedOfferNames.clear();
            canceledLineIndexes = Collections.emptySet();
            receiptExtrasEnabled = false;
            offerHitRects.clear();
            requestLayout();
            invalidate();
        }

        void setReceiptExtras(List<UpsellOffer> values, boolean enabled) {
            offers = values == null ? Collections.emptyList() : new ArrayList<>(values);
            receiptExtrasEnabled = enabled;
            requestLayout();
            invalidate();
        }

        void markOfferAccepted(String canonicalName) {
            if (!acceptedOfferNames.contains(canonicalName)) {
                acceptedOfferNames.add(canonicalName);
                invalidate();
            }
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int width = MeasureSpec.getSize(widthMeasureSpec);
            if (width <= 0) {
                width = dp(320);
            }

            ensureLayout(contentWidthFor(width));
            setMeasuredDimension(width, totalHeightFor(width));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            int width = getWidth();
            int height = getHeight();
            int outerMargin = screenOuterMargin();
            int paperLeft = outerMargin;
            int paperTop = outerMargin;
            int paperWidth = Math.max(dp(220), width - outerMargin * 2);
            int paperHeight = height - outerMargin * 2 - dp(8);
            int contentWidth = contentWidthFor(width);
            ensureLayout(contentWidth);

            drawingPaint.setStyle(Paint.Style.FILL);
            drawingPaint.setPathEffect(null);
            drawingPaint.setColor(store == FateStore.NEW_YEAR ? NewYearLights.BACKDROP : COLOR_BG);
            canvas.drawRect(0, 0, width, height, drawingPaint);
            drawBackgroundGrain(canvas, width, height, visualSeed);

            Path paperPath = receiptPaperPath(paperLeft, paperTop, paperWidth, paperHeight, visualSeed);
            drawingPaint.setColor(Color.argb(70, 0, 0, 0));
            canvas.save();
            canvas.translate(0, dp(4));
            canvas.drawPath(paperPath, drawingPaint);
            canvas.restore();

            drawingPaint.setColor(visualStyle.paperFor(store));
            canvas.drawPath(paperPath, drawingPaint);
            drawPaperGrain(canvas, paperLeft, paperTop, paperWidth, paperHeight, visualSeed);
            drawReceiptStyleDecorations(canvas, visualStyle, paperPath, paperLeft, paperTop,
                    paperWidth, paperHeight, getResources().getDisplayMetrics().density, sp(8), AppLanguage.forReceipt(receipt));

            int y = paperTop + screenTopTear() + screenPaperPadding();
            int textLeft = paperLeft + screenPaperPadding();
            int textRight = textLeft + contentWidth;
            offerHitRects.clear();
            for (int i = 0; i < lines.size(); i++) {
                ReceiptRenderLine line = lines.get(i);
                int lineOffset = receiptLineOffset(
                        visualStyle,
                        line,
                        i,
                        getResources().getDisplayMetrics().density
                );
                drawReceiptLine(canvas, line, textLeft + lineOffset, textRight + lineOffset, y,
                        bodyPaint, boldPaint, titlePaint, accentPaint, mutedPaint,
                        visualSeed, visualStyle);
                drawReceiptLineOverlay(canvas, visualStyle, line, textLeft, textRight, y,
                        getResources().getDisplayMetrics().density, visualSeed);
                y += line.height;
            }

            if (receiptExtrasEnabled) {
                drawReceiptExtras(canvas, textLeft, textRight, y);
            }
        }

        private void ensureLayout(int contentWidth) {
            if (contentWidth == lastContentWidth) {
                return;
            }

            lines = layoutReceiptLines(receipt, bodyPaint, boldPaint, titlePaint, accentPaint,
                    contentWidth, canceledLineIndexes, store);
            contentHeight = 0;
            for (ReceiptRenderLine line : lines) {
                contentHeight += line.height;
            }
            lastContentWidth = contentWidth;
        }

        private int totalHeightFor(int width) {
            return screenOuterMargin() * 2
                    + screenTopTear()
                    + screenPaperPadding()
                    + contentHeight
                    + receiptExtrasHeight()
                    + screenPaperPadding()
                    + screenBottomTear()
                    + dp(8);
        }

        private int receiptExtrasHeight() {
            if (!receiptExtrasEnabled) {
                return 0;
            }
            int visibleOfferCount = Math.min(2, offers.size());
            return dp(76 + visibleOfferCount * 76);
        }

        private void drawReceiptExtras(Canvas canvas, int left, int right, int startY) {
            int y = startY + dp(8);

            drawingPaint.setStyle(Paint.Style.STROKE);
            drawingPaint.setStrokeWidth(dp(1));
            drawingPaint.setColor(visualStyle.separatorColor);
            drawingPaint.setPathEffect(new DashPathEffect(new float[]{dp(6), dp(5)}, 0f));
            canvas.drawLine(left, y, right, y, drawingPaint);
            drawingPaint.setPathEffect(null);
            y += dp(20);

            drawTextInRow(canvas, t("С ЭТИМ ЧЕКОМ ТАКЖЕ БЕРУТ"), left, y, dp(20), marketTitlePaint);
            y += dp(20);
            String subtitle = offers.isEmpty()
                    ? t("касса сегодня почти не настаивает")
                    : t("рекомендации кассы · осталось подозрительно мало");
            drawTextInRow(canvas, ellipsizeText(subtitle, marketMetaPaint, right - left),
                    left, y, dp(24), marketMetaPaint);
            y += dp(24);

            int visibleOfferCount = Math.min(2, offers.size());
            for (int i = 0; i < visibleOfferCount; i++) {
                UpsellOffer offer = offers.get(i);
                RectF row = new RectF(left, y, right, y + dp(70));
                drawMarketplaceOffer(canvas, offer, row);
                offerHitRects.add(new RectF(row));
                y += dp(76);
            }
        }

        private void drawMarketplaceOffer(Canvas canvas, UpsellOffer offer, RectF row) {
            int offerLeft = Math.round(row.left);
            int offerRight = Math.round(row.right);
            int offerTop = Math.round(row.top);
            drawingPaint.setStyle(Paint.Style.FILL);
            drawingPaint.setColor(blendColors(visualStyle.paperFor(store), Color.WHITE, 0.35f));
            canvas.drawRect(row, drawingPaint);
            drawingPaint.setStyle(Paint.Style.STROKE);
            drawingPaint.setStrokeWidth(dp(1));
            drawingPaint.setColor(visualStyle.separatorColor);
            canvas.drawRect(row, drawingPaint);

            boolean accepted = acceptedOfferNames.contains(offer.canonicalName);
            String topLabel = offer.discountPercent > 0
                    ? "-" + offer.discountPercent + "%"
                    : t("ВАМ");
            Paint badgePaint = offer.discountPercent > 0 ? marketWhitePaint : marketAccentPaint;
            int badgeWidth = Math.max(offer.discountPercent > 0 ? dp(42) : dp(34),
                    (int) Math.ceil(badgePaint.measureText(topLabel)) + dp(10));
            RectF badge = new RectF(
                    offerLeft + dp(6),
                    offerTop + dp(6),
                    offerLeft + dp(6) + badgeWidth,
                    offerTop + dp(23)
            );
            if (offer.discountPercent > 0) {
                drawingPaint.setStyle(Paint.Style.FILL);
                drawingPaint.setColor(visualStyle.accentColor);
                canvas.drawRect(badge, drawingPaint);
            } else {
                drawingPaint.setStyle(Paint.Style.STROKE);
                drawingPaint.setStrokeWidth(dp(1));
                drawingPaint.setColor(visualStyle.accentColor);
                canvas.drawRect(badge, drawingPaint);
            }
            drawCenteredText(canvas, topLabel, badge.centerX(),
                    badge.centerY() - (badgePaint.ascent() + badgePaint.descent()) / 2f,
                    badgePaint);

            String action = accepted ? t("В ЧЕКЕ") : t("+ ВЗЯТЬ");
            float actionX = offerRight - dp(6) - marketAccentPaint.measureText(action);
            drawTextInRow(canvas, action, Math.round(actionX), offerTop + dp(4), dp(21),
                    marketAccentPaint);

            String meta = accepted ? t("0.00 · добавлено") : t("0.00 · мало");
            int metaLeft = Math.round(badge.right) + dp(7);
            int metaWidth = Math.round(actionX) - metaLeft - dp(6);
            drawTextInRow(canvas,
                    ellipsizeText(meta, marketMetaPaint, metaWidth),
                    metaLeft,
                    offerTop + dp(4),
                    dp(21),
                    marketMetaPaint);

            int nameLeft = offerLeft + dp(7);
            int nameWidth = offerRight - nameLeft - dp(7);
            List<String> nameLines = wrapText(offer.displayName, marketBodyPaint, nameWidth);
            String firstLine = nameLines.isEmpty() ? offer.displayName : nameLines.get(0);
            drawTextInRow(canvas, firstLine, nameLeft, offerTop + dp(27), dp(18), marketBodyPaint);
            if (nameLines.size() > 1) {
                StringBuilder remainder = new StringBuilder();
                for (int i = 1; i < nameLines.size(); i++) {
                    if (remainder.length() > 0) {
                        remainder.append(' ');
                    }
                    remainder.append(nameLines.get(i));
                }
                drawTextInRow(canvas,
                        ellipsizeText(remainder.toString(), marketBodyPaint, nameWidth),
                        nameLeft,
                        offerTop + dp(45),
                        dp(18),
                        marketBodyPaint);
            }
        }

        private void drawTextInRow(Canvas canvas, String text, int left, int top,
                                   int height, Paint paint) {
            float baseline = top + (height - paint.descent() - paint.ascent()) / 2f;
            canvas.drawText(text, left, baseline, paint);
        }

        private String ellipsizeText(String value, Paint paint, float maxWidth) {
            if (maxWidth < paint.measureText(".")) return "";
            if (paint.measureText(value) <= maxWidth) {
                return value;
            }
            String suffix = ".";
            int end = value.length();
            while (end > 0 && paint.measureText(value.substring(0, end) + suffix) > maxWidth) {
                end--;
            }
            return value.substring(0, end).trim() + suffix;
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (!receiptExtrasEnabled || isPrinting) {
                return super.onTouchEvent(event);
            }

            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                touchedTarget = interactiveTargetAt(event.getX(), event.getY());
                if (touchedTarget == Integer.MIN_VALUE) {
                    return false;
                }
                touchDownX = event.getX();
                touchDownY = event.getY();
                return true;
            }

            if (event.getActionMasked() == MotionEvent.ACTION_MOVE) {
                if (Math.abs(event.getX() - touchDownX) > touchSlop
                        || Math.abs(event.getY() - touchDownY) > touchSlop) {
                    touchedTarget = Integer.MIN_VALUE;
                }
                return true;
            }

            if (event.getActionMasked() == MotionEvent.ACTION_UP) {
                int target = interactiveTargetAt(event.getX(), event.getY());
                if (target == touchedTarget && target != Integer.MIN_VALUE) {
                    performClick();
                    if (target < offers.size()) {
                        acceptUpsellOffer(offers.get(target));
                    }
                }
                touchedTarget = Integer.MIN_VALUE;
                return true;
            }

            if (event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                touchedTarget = Integer.MIN_VALUE;
                return true;
            }
            return super.onTouchEvent(event);
        }

        @Override
        public boolean performClick() {
            super.performClick();
            return true;
        }

        private int interactiveTargetAt(float x, float y) {
            for (int i = 0; i < offerHitRects.size() && i < offers.size(); i++) {
                UpsellOffer offer = offers.get(i);
                if (!acceptedOfferNames.contains(offer.canonicalName)
                        && offerHitRects.get(i).contains(x, y)) {
                    return i;
                }
            }
            return Integer.MIN_VALUE;
        }

        private int contentWidthFor(int width) {
            int paperWidth = Math.max(dp(220), width - screenOuterMargin() * 2);
            return Math.max(dp(160), paperWidth - screenPaperPadding() * 2);
        }

        private int screenOuterMargin() {
            return dp(6);
        }

        private int screenPaperPadding() {
            return dp(16);
        }

        private int screenTopTear() {
            return dp(12);
        }

        private int screenBottomTear() {
            return dp(12);
        }
    }

    private static class ReceiptRenderLine {
        final String text;
        final String kind;
        final int height;
        final boolean canceled;

        ReceiptRenderLine(String text, String kind, int height) {
            this(text, kind, height, false);
        }

        ReceiptRenderLine(String text, String kind, int height, boolean canceled) {
            this.text = text;
            this.kind = kind;
            this.height = height;
            this.canceled = canceled;
        }
    }
}

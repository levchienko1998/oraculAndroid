package com.fiscaloracle.app;

import android.content.SharedPreferences;

import java.util.Calendar;

/** The stamp keeps each document's original look even when the selected shop changes. */
enum FateStore {
    CLASSIC("classic", "Классический", "", "", "", 0, 0, 0),
    HOPE("hope", "Киоск надежды", "+ H-01 · ", "+ H-01 · ВЕРЮ В ТЕБЯ +",
            "Сдачу надеждой оставь себе.", 0xffecf8e9, 0xff163827, 0xff216441,
            "Лучик", "Тепло", "Весна"),
    BUREAU("bureau", "Бюро странных решений", "[ B-02 · ", "[ B-02 · СОГЛАСОВАНО ]",
            "Второй экземпляр забрала судьба.", 0xfffff0d0, 0xff402b14, 0xff934810,
            "Инспектор Пауза", "Мистер План Б", "Архивариус"),
    NIGHT("night", "Круглосуточный отдел случайностей", "* N-03 · ", "* N-03 · 24/7 *",
            "Заходи в любое время. Мы не спим.", 0xffeef0ff, 0xff1d2445, 0xff414590,
            "Полночь", "Неон", "Ночная смена"),
    NEW_YEAR("newYear", "Новогодняя лавка", "* Y-04 · ", "* Y-04 · С НОВЫМ ГОДОМ *",
            "Сдача — горсть конфетти.", 0xfffff7e4, 0xff123b32, 0xffa72735,
            "Мандаринка", "Снежок", "Пан Гирлянда");

    static final String PREFERENCE = "fate_store";
    final String key;
    private final String name;
    private final String marker;
    private final String stamp;
    private final String farewell;
    final int paper;
    final int ink;
    final int accent;
    private final String[] cashiers;

    FateStore(String key, String name, String marker, String stamp, String farewell,
              int paper, int ink, int accent, String... cashiers) {
        this.key = key;
        this.name = name;
        this.marker = marker;
        this.stamp = stamp;
        this.farewell = farewell;
        this.paper = paper;
        this.ink = ink;
        this.accent = accent;
        this.cashiers = cashiers;
    }

    static FateStore selected(SharedPreferences prefs) {
        return selected(prefs, Calendar.getInstance());
    }

    static boolean usesSeasonalStore(SharedPreferences prefs, Calendar day) {
        return !prefs.contains(PREFERENCE) && !NewYear.dismissed(prefs, day);
    }

    static FateStore seasonal(Calendar day) {
        return NewYear.inSeason(day) ? NEW_YEAR : CLASSIC;
    }

    static FateStore selected(SharedPreferences prefs, Calendar day) {
        if (usesSeasonalStore(prefs, day)) return seasonal(day);
        String key = prefs.getString(PREFERENCE, CLASSIC.key);
        for (FateStore store : values()) if (store.key.equals(key)) return store;
        return CLASSIC;
    }

    // Only the printed footer identifies a saved shop, never a setting, a shop-like
    // phrase in an old receipt, or the current translation of a title or stamp.
    static FateStore saved(String[] lines) {
        if (lines.length < 7 || !AppLanguage.startsWith(lines[3], "ЧЕК N")) return CLASSIC;
        return stampStyle(lines[lines.length - 2]);
    }

    static FateStore stampStyle(String line) {
        for (FateStore store : values()) {
            if (store != CLASSIC && line.startsWith(store.marker)) return store;
        }
        return CLASSIC;
    }

    String title(AppLanguage language) { return language.text(name); }

    void appendHeader(StringBuilder receipt, AppLanguage language, String section, String cashier,
                      int number, String type, String date) {
        String company = this == CLASSIC ? language.text("ООО \"Случайность и Партнеры\"") : title(language);
        // Use an existing number, not another random draw, even when the cashier changes.
        if (this != CLASSIC) cashier = language.text(cashiers[number % cashiers.length]);
        receipt.append(company).append('\n').append(section).append('\n');
        receipt.append(language.text("Кассир: ")).append(cashier).append('\n');
        receipt.append(language.text("ЧЕК N ")).append(number).append(" / ").append(type).append('\n');
        receipt.append(language.text("Дата: ")).append(date).append('\n');
        receipt.append("------------------------------\n");
    }

    String finish(StringBuilder receipt, AppLanguage language) {
        if (this != CLASSIC) {
            receipt.append("\n\n").append(language.text(stamp)).append('\n').append(language.text(farewell));
        }
        return receipt.toString();
    }

    String sample(AppLanguage language) {
        StringBuilder receipt = new StringBuilder();
        appendHeader(receipt, language, language.text("ТЕРМИНАЛ ПРЕДСКАЗАНИЙ"),
                language.text("Случай"), 1002, language.text("ОБРАЗЕЦ"), "—");
        receipt.append(language.text("ПРЕДСКАЗАНИЕ:\n"))
                .append(language.text("Небольшой шаг сегодня тоже считается."));
        if (this == CLASSIC) receipt.append("\n\n").append(language.text("Спасибо, что выбрали случайность."));
        return finish(receipt, language);
    }
}

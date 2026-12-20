package com.fiscaloracle.app;

import android.content.SharedPreferences;

import java.util.Calendar;

/** Titles are localized at display time. Only the stable key is stored on the device. */
enum ReceiptTheme {
    AUTO("auto", "Авто"),
    DAILY("daily", "Тема дня"),
    GAMING("gaming", "Игры"),
    OFFICE("office", "Офис"),
    SCHOOL("school", "Школа"),
    STUDENT("student", "Студенчество");

    static final String PREFERENCE = "receipt_theme";
    static final String SUPPORT = "support_mode";
    private static final ReceiptTheme[] ROTATION = {GAMING, OFFICE, SCHOOL, STUDENT};
    final String key;
    private final String title;

    ReceiptTheme(String key, String title) {
        this.key = key;
        this.title = title;
    }

    static ReceiptTheme selected(SharedPreferences prefs) {
        return fromKey(prefs.getString(PREFERENCE, AUTO.key));
    }

    static ReceiptTheme fromKey(String key) {
        for (ReceiptTheme value : values()) if (value.key.equals(key)) return value;
        return AUTO;
    }

    // Shift the instant by the offset *at that instant* before taking the epoch day.
    // This follows the local date even on 23/25-hour days, without java.time (API 23).
    static ReceiptTheme forDay(Calendar now) {
        long instant = now.getTimeInMillis();
        long localMillis = instant + now.getTimeZone().getOffset(instant);
        long days = (long) Math.floor(localMillis / 86_400_000.0);
        int index = (int) (days % ROTATION.length);
        return ROTATION[index < 0 ? index + ROTATION.length : index];
    }

    ReceiptTheme resolved() {
        return this == DAILY ? forDay(Calendar.getInstance()) : this;
    }

    String label(AppLanguage language) {
        return language.text(title) + (this == DAILY ? " · " + resolved().label(language) : "");
    }
}

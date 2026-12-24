package com.fiscaloracle.app;

import android.content.SharedPreferences;

import java.util.Calendar;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/** Dates govern the default shop and seasonal stock; any shop can still be pinned. */
final class NewYear {
    static final String LEGACY_DISMISSAL = "new_year_invitation";
    static final int ITEM_COUNT = 4;
    final String[] items;
    final String[] wishes;

    NewYear(AppLanguage language, String[] items, String[] wishes) {
        this.items = unique(items, ITEM_COUNT, language, "Мандариновый снег", "Карманная ёлка",
                "Тёплая гирлянда", "Звезда в подарок");
        this.wishes = unique(wishes, 2, language, "В новом году найдётся время для себя.",
                "Впереди тёплый вечер с любимой музыкой.");
    }

    private static String[] unique(String[] values, int minimum, AppLanguage language, String... fallback) {
        Set<String> distinct = new LinkedHashSet<>();
        Collections.addAll(distinct, values);
        return distinct.size() >= minimum ? distinct.toArray(new String[0]) : language.texts(fallback);
    }

    static boolean inSeason(Calendar day) {
        int month = day.get(Calendar.MONTH);
        return month == Calendar.DECEMBER || (month == Calendar.JANUARY && day.get(Calendar.DAY_OF_MONTH) <= 14);
    }

    private static int seasonYear(Calendar day) {
        return day.get(Calendar.YEAR) - (day.get(Calendar.MONTH) == Calendar.JANUARY ? 1 : 0);
    }

    static boolean dismissed(SharedPreferences prefs, Calendar day) {
        return inSeason(day) && prefs.getInt(LEGACY_DISMISSAL, -1) == seasonYear(day);
    }

    // All 9,000 receipt numbers split evenly into quarters without a new random draw.
    static int itemCount(FateStore store, Calendar day, int number) {
        if (store == FateStore.NEW_YEAR) return inSeason(day) && number % 2 == 0 ? 2 : 1;
        return inSeason(day) && number % 4 != 0 ? 1 : 0;
    }

    static boolean isWish(String receipt) {
        String[] lines = receipt.split("\n");
        return FateStore.saved(lines) == FateStore.NEW_YEAR && AppLanguage.contains(lines[3], "/ БОНУС")
                && lines[1].equals(AppLanguage.forReceipt(receipt).text("Чек желаний"));
    }
}

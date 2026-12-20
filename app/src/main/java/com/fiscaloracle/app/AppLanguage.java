package com.fiscaloracle.app;

import android.content.SharedPreferences;
import android.os.Build;
import android.os.LocaleList;

import java.util.Locale;

/** UI preference is separate from the immutable language of an archived document. */
enum AppLanguage {
    RUSSIAN("ru", "Русский"), ENGLISH("en", "English"), UKRAINIAN("uk", "Українська");

    static final String PREFERENCE = "app_language";
    static final String SYSTEM = "system";
    final String code;
    final String title;

    AppLanguage(String code, String title) { this.code = code; this.title = title; }

    static AppLanguage resolve(String choice, String... preferredTags) {
        for (AppLanguage language : values()) if (language.code.equals(choice)) return language;
        for (String tag : preferredTags) {
            String base = tag.replace('_', '-').split("-", 2)[0].toLowerCase(Locale.ROOT);
            for (AppLanguage language : values()) if (language.code.equals(base)) return language;
        }
        return ENGLISH;
    }

    static AppLanguage selected(SharedPreferences preferences) {
        String[] tags;
        if (Build.VERSION.SDK_INT >= 24) {
            LocaleList locales = LocaleList.getDefault();
            tags = new String[locales.size()];
            for (int i = 0; i < tags.length; i++) tags[i] = locales.get(i).toLanguageTag();
        } else tags = new String[]{Locale.getDefault().toLanguageTag()};
        return resolve(preferences.getString(PREFERENCE, SYSTEM), tags);
    }

    String contentPath(String file) { return "content/" + (this == RUSSIAN ? "" : code + "/") + file; }

    String text(String russian) { return LocalizedText.translate(this, russian); }

    String[] texts(String[] russian) {
        String[] result = new String[russian.length];
        for (int i = 0; i < result.length; i++) result[i] = text(russian[i]);
        return result;
    }

    static boolean startsWith(String value, String russianLabel) {
        for (AppLanguage language : values()) if (value.startsWith(language.text(russianLabel))) return true;
        return false;
    }

    static boolean contains(String value, String russianLabel) {
        for (AppLanguage language : values()) if (value.contains(language.text(russianLabel))) return true;
        return false;
    }

    static String afterLabel(String value, String russianLabel) {
        for (AppLanguage language : values()) {
            String label = language.text(russianLabel);
            if (value.startsWith(label)) return value.substring(label.length()).trim();
        }
        return value;
    }

    static AppLanguage forReceipt(String receipt) {
        // Legacy receipts never had a language field. Structural header labels identify new ones.
        for (String line : receipt.split("\n")) {
            if (line.startsWith("RECEIPT No.")) return ENGLISH;
            if (line.startsWith("ЧЕК №")) return UKRAINIAN;
        }
        return RUSSIAN;
    }
}

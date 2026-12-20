package com.fiscaloracle.app;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Archive provenance. Older anomalies can have a known day but an unknown daily/bonus role. */
final class ReceiptIssue {
    enum Role { DAILY, BONUS, UNKNOWN }
    final String day;
    final Role role;
    final boolean anomaly;

    private static final Pattern ISO = Pattern.compile("[0-9]{4}-[0-9]{2}-[0-9]{2}");
    private static final Pattern NUMBER = Pattern.compile(" *[0-9]+ / (.+)");
    private static final Pattern LOCAL = Pattern.compile(
            "([0-9]{2})\\.([0-9]{2})\\.([0-9]{4})(?: (?:[01][0-9]|2[0-3]):[0-5][0-9])?");
    private static final Pattern ENGLISH = Pattern.compile(
            "([0-9]{2})/([0-9]{2})/([0-9]{4})(?: (?:[1-9]|1[0-2]):[0-5][0-9] [AP]M)?");
    static final class Header {
        final AppLanguage language;
        final String type;
        final int line;

        Header(AppLanguage language, String type, int line) {
            this.language = language;
            this.type = type;
            this.line = line;
        }

        boolean is(String key) { return type.equals(language.text(key)); }
    }

    private ReceiptIssue(String day, Role role, boolean anomaly) {
        this.day = day;
        this.role = role;
        this.anomaly = anomaly;
    }

    static String valid(String day) {
        if (day == null || !ISO.matcher(day).matches()) return null;
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        format.setLenient(false);
        return format.parse(day, new ParsePosition(0)) == null ? null : day;
    }

    static Header header(String[] lines) {
        for (int i = 0; i < Math.min(4, lines.length); i++) {
            String header = lines[i].trim();
            for (AppLanguage language : AppLanguage.values()) {
                String prefix = language.text("ЧЕК N");
                if (!header.startsWith(prefix)) continue;
                Matcher number = NUMBER.matcher(header.substring(prefix.length()));
                return number.matches() ? new Header(language, number.group(1), i) : null;
            }
        }
        return null;
    }

    static ReceiptIssue resolve(String[] lines, String dailyDay, String bonusDay) {
        Header header = header(lines);
        if (header == null) return null;
        boolean daily = header.is("ДЕНЬ");
        boolean bonus = header.is("БОНУС");
        boolean anomaly = header.is("ОТКЛОНЕНО") || header.is("ВОЗВРАТ") || header.is("БУДУЩЕЕ")
                || header.is("АКТ") || header.is("НЕ ДЛЯ ВАС");
        if (!daily && !bonus && !anomaly) return null;
        String day;
        Role role;
        if (dailyDay != null) {
            if (bonus) return null;
            day = valid(dailyDay);
            role = Role.DAILY;
        } else if (bonusDay != null) {
            if (daily) return null;
            day = valid(bonusDay);
            role = Role.BONUS;
        } else {
            day = printedDay(lines, header);
            role = daily ? Role.DAILY : bonus ? Role.BONUS : Role.UNKNOWN;
        }
        return day == null ? null : new ReceiptIssue(day, role, anomaly);
    }

    static String printedDay(String[] lines, Header header) {
        // The printed date of a future receipt is fictional.
        if (header.is("БУДУЩЕЕ") || header.line + 1 >= lines.length) return null;
        return legacyDate(lines[header.line + 1], header.language);
    }

    static ReceiptIssue imported(String role, String day, boolean anomaly) {
        // Missing provenance in a portable archive is explicit. Do not infer it again from paper.
        if ("answer".equals(role) || valid(day) == null) return null;
        Role known = "daily".equals(role) ? Role.DAILY : "bonus".equals(role) ? Role.BONUS : Role.UNKNOWN;
        return new ReceiptIssue(day, known, anomaly);
    }

    private static String legacyDate(String line, AppLanguage language) {
        String label = language.text("Дата:");
        if (!line.startsWith(label)) return null;
        boolean english = language == AppLanguage.ENGLISH;
        Matcher date = (english ? ENGLISH : LOCAL).matcher(line.substring(label.length()).trim());
        if (!date.matches()) return null;
        return valid(date.group(3) + "-" + date.group(english ? 1 : 2) + "-" + date.group(english ? 2 : 1));
    }
}

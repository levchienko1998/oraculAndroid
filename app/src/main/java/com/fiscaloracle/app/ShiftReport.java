package com.fiscaloracle.app;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Immutable, aggregate-only projection. No receipt text, IDs or profile data reach the renderer. */
final class ShiftReport {
    final String monday;
    final String sunday;
    final int days;
    final int bonuses;
    final int anomalies;
    final int hits;
    final int almost;
    final int misses;

    ShiftReport(List<ReceiptArchiveRecord> archive, Calendar now, int weeksBack) {
        SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
        iso.setTimeZone(now.getTimeZone());
        String today = iso.format(now.getTime());
        // Calendar arithmetic keeps Monday–Sunday intact through DST and across New Year.
        Calendar cursor = (Calendar) now.clone();
        cursor.set(Calendar.HOUR_OF_DAY, 12);
        cursor.add(Calendar.DATE, -((cursor.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7));
        cursor.add(Calendar.WEEK_OF_YEAR, -Math.max(0, weeksBack));
        monday = iso.format(cursor.getTime());
        cursor.add(Calendar.DATE, 6);
        sunday = iso.format(cursor.getTime());

        Set<String> dailyDays = new HashSet<>();
        int bonusCount = 0, anomalyCount = 0, hitCount = 0, almostCount = 0, missCount = 0;
        for (ReceiptArchiveRecord record : archive) {
            ReceiptIssue issue = record.issue;
            if (issue == null || issue.day.compareTo(monday) < 0 || issue.day.compareTo(sunday) > 0
                    || issue.day.compareTo(today) > 0) continue;
            if (issue.anomaly) anomalyCount++;
            if (issue.role == ReceiptIssue.Role.BONUS) bonusCount++;
            if (issue.role != ReceiptIssue.Role.DAILY) continue;
            dailyDays.add(issue.day);
            if (record.forecastOutcome == null || !record.canMark(today)) continue;
            switch (record.forecastOutcome) {
                case HIT: hitCount++; break;
                case ALMOST: almostCount++; break;
                case MISS: missCount++; break;
            }
        }
        days = dailyDays.size();
        bonuses = bonusCount;
        anomalies = anomalyCount;
        hits = hitCount;
        almost = almostCount;
        misses = missCount;
    }

    boolean isEmpty() { return days + bonuses + anomalies == 0; }
    boolean hasMarks() { return hits + almost + misses > 0; }

    private static String displayDate(String iso, AppLanguage ui) {
        String year = iso.substring(0, 4), month = iso.substring(5, 7), day = iso.substring(8);
        return ui == AppLanguage.ENGLISH ? month + "/" + day + "/" + year : day + "." + month + "." + year;
    }

    String range(AppLanguage ui) { return displayDate(monday, ui) + " – " + displayDate(sunday, ui); }

    String shareText(AppLanguage ui) {
        String text = ui.text("Недельный Z-отчёт") + "\n" + range(ui)
                + "\n\n" + ui.text("Дней с чеком") + ": " + days
                + "\n" + ui.text("Бонусные чеки") + ": " + bonuses
                + "\n" + ui.text("Аномалии") + ": " + anomalies;
        if (isEmpty()) text += "\n" + ui.text("На этой неделе чеков нет");
        text += "\n\n" + ui.text("Сбылось?") + "\n";
        if (!hasMarks()) return text + ui.text("Пока нет отметок");
        return text + ForecastOutcome.HIT.title(ui) + ": " + hits
                + "\n" + ForecastOutcome.ALMOST.title(ui) + ": " + almost
                + "\n" + ForecastOutcome.MISS.title(ui) + ": " + misses;
    }
}

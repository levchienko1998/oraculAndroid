package com.fiscaloracle.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.test.AndroidTestCase;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

@SuppressWarnings("deprecation")
public class ShiftReportTest extends AndroidTestCase {
    private static final String DAILY = "SHOP\nRECEIPT No. 8765 / DAILY\nDate: 12/28/2020 8:10 AM\n"
            + "FORECAST:\nPrivate forecast.";
    private static final String FUTURE = "КОМПАНИЯ\nЧЕК N 1234 / БУДУЩЕЕ\nДата: 11.12.2199 16:40\n"
            + "ПРЕДСКАЗАНИЕ:\nСекрет.";
    private SharedPreferences prefs;
    private ReceiptArchiveStore archive;

    @Override protected void setUp() throws Exception {
        super.setUp();
        prefs = getContext().getSharedPreferences("shift-report-" + getName(), Context.MODE_PRIVATE);
        prefs.edit().clear().commit();
        archive = new ReceiptArchiveStore(prefs);
    }

    @Override protected void tearDown() throws Exception {
        prefs.edit().clear().commit();
        super.tearDown();
    }

    private Calendar local(int year, int month, int day) {
        Calendar date = Calendar.getInstance(TimeZone.getTimeZone("America/New_York"), Locale.US);
        date.clear();
        date.set(year, month - 1, day, 23, 58);
        return date;
    }

    private ShiftReport report(Calendar date, int weeksBack) throws Exception {
        return new ShiftReport(new ReceiptArchiveStore(prefs).read(), date, weeksBack);
    }

    public void testCalendarWeeksUseLocalMondayAcrossNewYearAndBothDstChanges() throws Exception {
        Calendar sunday = local(2021, 1, 3);
        long instant = sunday.getTimeInMillis();
        ShiftReport current = report(sunday, 0);
        assertEquals("28.12.2020 – 03.01.2021", current.range(AppLanguage.UKRAINIAN));
        assertEquals("12/28/2020 – 01/03/2021", current.range(AppLanguage.ENGLISH));
        assertEquals(instant, sunday.getTimeInMillis());
        assertEquals(current.monday, report(sunday, -1).monday);
        assertEquals(current.monday, report(local(2021, 1, 4), 1).monday);
        assertEquals("2021-01-04", report(local(2021, 1, 4), 0).monday);
        assertEquals("02.03.2026 – 08.03.2026", report(local(2026, 3, 9), 1).range(AppLanguage.RUSSIAN));
        assertEquals("26.10.2026 – 01.11.2026", report(local(2026, 11, 1), 0).range(AppLanguage.RUSSIAN));
    }

    public void testDistinctDailyDaysBonusAnomalyOverlapAndOnlyActualMarks() throws Exception {
        String extra = DAILY.replace("8765", "8766");
        String rareBonus = FUTURE.replace("1234", "2345");
        archive.add(DAILY, "2020-12-28");
        archive.add(extra, "2020-12-28");
        archive.add(FUTURE, "2020-12-29");
        archive.add(DAILY.replace("8765", "8767"), "2020-12-30"); // unmarked
        archive.add(DAILY.replace("8765", "8768"), "2021-01-03"); // Sunday
        assertTrue(archive.setForecastOutcome(DAILY, ForecastOutcome.HIT));
        assertTrue(archive.setForecastOutcome(extra, ForecastOutcome.ALMOST));
        assertTrue(archive.setForecastOutcome(FUTURE, ForecastOutcome.MISS));
        archive.addBonus(rareBonus, "2021-01-02");
        archive.setFavorite(rareBonus, true);
        archive.addBonus(DAILY.replace("DAILY", "BONUS"), "2021-01-03");
        archive.addBonus(FUTURE.replace("1234", "9999"), "2020-12-27");
        archive.addAnswer(DAILY.replace("DAILY", "ANSWER"), "yes01");
        Map<String, ?> saved = prefs.getAll();
        ShiftReport week = report(local(2021, 1, 3), 0);
        assertEquals(4, week.days);
        assertEquals(2, week.bonuses);
        assertEquals(2, week.anomalies);
        assertEquals(1, week.hits);
        assertEquals(1, week.almost);
        assertEquals(1, week.misses);
        assertEquals(1, report(local(2021, 1, 3), 1).bonuses);
        assertEquals(0, report(local(2020, 12, 31), 0).bonuses);
        assertEquals(saved, prefs.getAll());
    }

    public void testLegacyAnomaliesDoNotInventRoleOrTrustFictionalOrInvalidDates() throws Exception {
        String badMetadata = DAILY.replace("8765", "8123").replace("DAILY", "BONUS");
        JSONArray history = new JSONArray().put(DAILY)
                .put("ЧЕК № 101 / БОНУС\nДата: 03.01.2021 12:00")
                .put("ЧЕК N42 / АКТ\nДата: 31.12.2020")
                .put("RECEIPT No. 1010 / DECLINED\nDate: 12/29/2020 1:15 PM")
                .put(FUTURE.replace("11.12.2199", "31.12.2020"))
                .put("ЧЕК № 102 / БОНУС\nДата: 32.12.2020")
                .put("ЧЕК № 103 / ДЕНЬ\nДата: 30.12.2020 55:01")
                .put("ЧЕК № 104 / ???\nДата: 31.12.2020")
                .put("ЧЕК № 105 / ВІДПОВІДЬ\nДата: 31.12.2020")
                .put(badMetadata);
        JSONObject data = new JSONObject().put(ReceiptArchiveRecord.idFor(badMetadata),
                new JSONObject().put("bonusDay", "2020-02-30"));
        prefs.edit().putString(ReceiptArchiveStore.HISTORY, history.toString())
                .putString(ReceiptArchiveStore.METADATA, data.toString()).commit();
        ShiftReport week = report(local(2021, 1, 3), 0);
        assertEquals(1, week.days);
        assertEquals(1, week.bonuses);
        assertEquals(2, week.anomalies);
        assertFalse(week.hasMarks());
        assertTrue(week.shareText(AppLanguage.UKRAINIAN).contains("Ще немає відміток"));
    }

    public void testEmptyWeekIsFriendlyAndLocalized() throws Exception {
        ShiftReport empty = report(local(2021, 1, 1), 0);
        assertTrue(empty.isEmpty());
        assertFalse(empty.hasMarks());
        assertTrue(empty.shareText(AppLanguage.ENGLISH).contains("No receipts this week"));
        assertTrue(empty.shareText(AppLanguage.UKRAINIAN).contains("Цього тижня чеків немає"));
        assertTrue(empty.shareText(AppLanguage.RUSSIAN).contains("На этой неделе чеков нет"));
        assertFalse(empty.shareText(AppLanguage.ENGLISH).contains("Way off"));
    }

    public void testSummaryTextAndPixelsAreIndependentOfPrivateFields() throws Exception {
        archive.add(DAILY, "2020-12-28");
        ShiftReport first = report(local(2021, 1, 3), 0);
        String other = DAILY.replace("8765", "9999").replace("Private forecast.", "Different.").replace("SHOP", "X");
        ShiftReport second = new ShiftReport(Collections.singletonList(
                new ReceiptArchiveRecord(other, true, Collections.emptySet())), local(2021, 1, 3), 0);
        AppLanguage ui = AppLanguage.ENGLISH;
        assertEquals("Weekly Z-report\n12/28/2020 – 01/03/2021\n\nDays with a receipt: 1\n"
                + "Bonus receipts: 0\nAnomalies: 0\n\nDid it come true?\nNo marks yet", first.shareText(ui));
        assertEquals(first.shareText(ui), second.shareText(ui));
        Bitmap left = ShareCardRenderer.renderReport(first, ui);
        Bitmap right = ShareCardRenderer.renderReport(second, ui);
        try {
            assertEquals(1080, left.getWidth());
            assertEquals(1350, left.getHeight());
            assertTrue(left.sameAs(right));
        } finally {
            left.recycle();
            right.recycle();
        }
    }
}

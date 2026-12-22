package com.fiscaloracle.app;

import android.graphics.Bitmap;
import android.test.AndroidTestCase;

import java.util.Collections;

/** Exercises the exact pixels used by preview and PNG export without starting the activity. */
@SuppressWarnings("deprecation")
public class ShareCardTest extends AndroidTestCase {
    private static final String HEADER = "RECEIPT No.1001 / DAY";
    private static final int RED = 0xffc53a2b;

    private static ShareCard card(String receipt, String forecast, int canceledIndex) {
        ReceiptArchiveRecord record = new ReceiptArchiveRecord(receipt, false,
                canceledIndex < 0 ? Collections.emptySet() : Collections.singleton(canceledIndex));
        return new ShareCard(record, forecast, 0xfffff3cf, 0xff1c1a16, RED);
    }

    public void testSquareAndStoryDimensions() {
        String longWord = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
        ShareCard card = card(HEADER + "\nFORECAST:\n" + longWord, longWord, -1);
        for (boolean story : new boolean[]{false, true}) {
            Bitmap image = ShareCardRenderer.render(card, card.lines.get(0), story);
            try {
                assertEquals(1080, image.getWidth());
                assertEquals(story ? 1920 : 1080, image.getHeight());
            } finally { image.recycle(); }
        }
    }

    public void testLabelsAndContentUseDocumentLanguageEvenWhenPickerLanguageDiffers() {
        checkLanguage(AppLanguage.RUSSIAN, "ЧЕК N1001 / ДЕНЬ", "ФИСКАЛЬНЫЙ ОРАКУЛ",
                "ПРЕДСКАЗАНИЕ", "Пора отдохнуть.", "ПОЗИЦИЯ", "Горячий кофе", "ОТМЕНЕНО");
        checkLanguage(AppLanguage.ENGLISH, HEADER, "FISCAL ORACLE",
                "FORECAST", "Take a break.", "ITEM", "Hot coffee", "CANCELED");
        checkLanguage(AppLanguage.UKRAINIAN, "ЧЕК №1001 / ДЕНЬ", "ФІСКАЛЬНИЙ ОРАКУЛ",
                "ПЕРЕДБАЧЕННЯ", "Час відпочити.", "ПОЗИЦІЯ", "Гаряча кава", "СКАСОВАНО");
    }

    private void checkLanguage(AppLanguage language, String header, String brand, String forecastLabel,
                               String forecast, String itemLabel, String item, String canceledLabel) {
        String row = "1 x " + item + " 0.00";
        ShareCard card = card(header + "\n" + row + "\n" + row + "\n\n" + forecastLabel + ":\n" + forecast,
                forecast, 2);
        assertEquals(language, card.language);
        assertEquals(brand, card.brand);
        assertEquals(header, card.number);
        assertEquals(3, card.lines.size());
        ShareCard.Line prediction = card.lines.get(0);
        ShareCard.Line active = card.lines.get(1);
        ShareCard.Line canceled = card.lines.get(2);
        AppLanguage ui = language == AppLanguage.ENGLISH ? AppLanguage.UKRAINIAN : AppLanguage.ENGLISH;
        assertEquals(ui.text("Предсказание"), prediction.menuTitle(ui));
        assertEquals("2. " + ui.text("[ОТМЕНЕНО]") + " " + item, canceled.menuTitle(ui));
        assertEquals(-1, prediction.index);
        assertEquals(forecastLabel, prediction.label);
        assertEquals(forecast, prediction.body);
        assertEquals(forecast, prediction.shareText());
        assertEquals(itemLabel, active.label);
        assertEquals(item, active.body);
        assertEquals(item, active.shareText());
        assertEquals(canceledLabel, canceled.canceledLabel);
        assertEquals("[" + canceledLabel + "] " + item, canceled.shareText());
    }

    public void testDuplicateItemsWithoutForecastStrikeOnlyCanceledOriginalLine() {
        String row = "1 x Hot coffee 0.00";
        ShareCard card = card(HEADER + "\n\n" + row + "\n------------\n" + row, "", 4);
        assertEquals(2, card.lines.size());
        ShareCard.Line first = card.lines.get(0);
        ShareCard.Line second = card.lines.get(1);
        assertEquals(2, first.index);
        assertEquals(4, second.index);
        assertEquals(first.body, second.body);
        assertFalse(first.canceled);
        assertTrue(second.canceled);
        assertFalse(hasBodyStrike(card, first));
        assertTrue(hasBodyStrike(card, second));
    }

    private boolean hasBodyStrike(ShareCard card, ShareCard.Line line) {
        Bitmap image = ShareCardRenderer.render(card, line, false);
        try {
            // Look for a continuous stroke across the quote, excluding the red label and spark.
            int[] row = new int[image.getWidth()];
            for (int y = image.getHeight() * 2 / 5; y < image.getHeight() * 3 / 5; y++) {
                image.getPixels(row, 0, row.length, 0, y, row.length, 1);
                int run = 0;
                for (int pixel : row) {
                    run = pixel == RED ? run + 1 : 0;
                    if (run >= 100) return true;
                }
            }
            return false;
        } finally { image.recycle(); }
    }

    public void testOnlySelectedContentAffectsCardTextAndPixels() {
        String receipt = HEADER + "\n1 x Coffee 0.00\n1 x Private item 1.00\nFORECAST:\nRest.";
        ShareCard original = card(receipt, "Rest.", -1);
        ShareCard changedItems = card(receipt.replace("Coffee", "Tea")
                .replace("Private item", "Secret").replace("1.00", "8.00"), "Rest.", 2);
        ShareCard changedForecast = card(receipt.replace("Rest.", "Secret forecast.")
                .replace("Private item", "Secret").replace("0.00", "7.00"), "Secret forecast.", 2);
        assertEquals("Rest.", changedItems.lines.get(0).shareText());
        assertEquals("Coffee", changedForecast.lines.get(1).shareText());
        comparePixels(original, changedItems, 0, false, true);
        comparePixels(original, changedForecast, 1, true, true);
        // Positive controls: the renderer must still respond to changes in the selected content.
        comparePixels(original, changedForecast, 0, false, false);
        comparePixels(original, changedItems, 1, true, false);
    }

    private void comparePixels(ShareCard left, ShareCard right, int selection, boolean story, boolean same) {
        Bitmap first = ShareCardRenderer.render(left, left.lines.get(selection), story);
        Bitmap second = ShareCardRenderer.render(right, right.lines.get(selection), story);
        try { assertEquals(same, first.sameAs(second)); }
        finally {
            first.recycle();
            second.recycle();
        }
    }
}

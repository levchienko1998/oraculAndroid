package com.fiscaloracle.app;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** A card uses the original document's language, even when the picker uses another. */
final class ShareCard {
    final AppLanguage language;
    final String brand;
    final String number;
    final int paperColor;
    final int inkColor;
    final int accentColor;
    final List<Line> lines;

    ShareCard(ReceiptArchiveRecord record, String forecast, int paperColor, int inkColor, int accentColor) {
        this.paperColor = paperColor;
        this.inkColor = inkColor;
        this.accentColor = accentColor;
        language = AppLanguage.forReceipt(record.receipt);
        brand = language.text("ФИСКАЛЬНЫЙ ОРАКУЛ");
        List<Line> choices = new ArrayList<>();
        if (!forecast.isEmpty()) choices.add(new Line(language, forecast, -1, 0, false));
        String header = null;
        int itemNumber = 0;
        String[] raw = record.receipt.split("\n");
        for (int i = 0; i < raw.length; i++) {
            String row = raw[i].trim();
            if (header == null && AppLanguage.startsWith(row, "ЧЕК N")) header = row;
            String name = ReceiptArchiveRecord.itemDisplayName(row);
            if (!name.isEmpty()) {
                choices.add(new Line(language, name, i, ++itemNumber, record.canceledLines.contains(i)));
            }
        }
        number = header != null ? header : language.text("ЧЕК");
        lines = Collections.unmodifiableList(choices);
    }

    static final class Line {
        final String body;
        final String label;
        final String canceledLabel;
        final boolean canceled;
        final int index; // Original line index, not the item's display name or its position in the picker.
        private final int itemNumber;

        private Line(AppLanguage language, String body, int index, int itemNumber, boolean canceled) {
            this.index = index;
            this.body = body;
            this.itemNumber = itemNumber;
            this.canceled = canceled;
            label = language.text(index == -1 ? "Предсказание" : "Позиция").toUpperCase(Locale.ROOT);
            canceledLabel = language.text("[СТОРНО]").replace("[", "").replace("]", "");
        }

        String menuTitle(AppLanguage ui) {
            if (index == -1) return ui.text("Предсказание");
            return itemNumber + ". " + (canceled ? ui.text("[СТОРНО]") + " " : "") + body;
        }

        String shareText() {
            return canceled ? "[" + canceledLabel + "] " + body : body;
        }
    }
}

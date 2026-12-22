package com.fiscaloracle.app;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** A card uses the original document's language, even when the picker uses another. */
final class ShareCard {
    final AppLanguage language;
    final String brand;
    final String storeStamp;
    final String number;
    final int paperColor;
    final int inkColor;
    final int accentColor;
    final List<Line> lines;

    ShareCard(ReceiptArchiveRecord record, String forecast, int paperColor, int inkColor, int accentColor) {
        String[] raw = record.receipt.split("\n");
        FateStore store = FateStore.saved(raw);
        boolean classic = store == FateStore.CLASSIC;
        this.paperColor = classic ? paperColor : store.paper;
        this.inkColor = classic ? inkColor : store.ink;
        this.accentColor = classic ? accentColor : store.accent;
        language = AppLanguage.forReceipt(record.receipt);
        brand = classic ? language.text("ФИСКАЛЬНЫЙ ОРАКУЛ") : raw[0];
        storeStamp = classic ? "" : raw[raw.length - 2];
        List<Line> choices = new ArrayList<>();
        if (!forecast.isEmpty()) {
            String label = ReceiptArchiveRecord.isAnswer(record.receipt) ? "Ответ"
                    : NewYear.isWish(record.receipt) ? "Чек желаний" : "Предсказание";
            choices.add(new Line(language, forecast, -1, 0, false, label));
        }
        String header = null;
        int itemNumber = 0;
        for (int i = 0; i < raw.length; i++) {
            String row = raw[i].trim();
            if (header == null && AppLanguage.startsWith(row, "ЧЕК N")) header = row;
            String name = ReceiptArchiveRecord.itemDisplayName(row);
            if (!name.isEmpty()) {
                choices.add(new Line(language, name, i, ++itemNumber, record.canceledLines.contains(i), "Позиция"));
            }
        }
        number = header != null ? header : language.text("ЧЕК");
        lines = Collections.unmodifiableList(choices);
    }

    static final class Line {
        final String body;
        final String label;
        final String disclaimer;
        final String canceledLabel;
        final boolean canceled;
        final int index; // Original line index, not the item's display name or its position in the picker.
        private final int itemNumber;
        private final String labelKey;

        private Line(AppLanguage language, String body, int index, int itemNumber, boolean canceled, String labelKey) {
            this.index = index;
            this.body = body;
            this.itemNumber = itemNumber;
            this.canceled = canceled;
            this.labelKey = labelKey;
            disclaimer = "Ответ".equals(labelKey) ? language.text("Это шутка, а не совет.") : "";
            label = language.text(labelKey).toUpperCase(Locale.ROOT);
            canceledLabel = language.text("[ОТМЕНЕНО]").replace("[", "").replace("]", "");
        }

        String menuTitle(AppLanguage ui) {
            if (index == -1) return ui.text(labelKey);
            return itemNumber + ". " + (canceled ? ui.text("[ОТМЕНЕНО]") + " " : "") + body;
        }

        String shareText() {
            if (!disclaimer.isEmpty()) return body + "\n" + disclaimer;
            return canceled ? "[" + canceledLabel + "] " + body : body;
        }
    }
}

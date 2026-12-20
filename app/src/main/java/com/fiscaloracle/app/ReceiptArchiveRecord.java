package com.fiscaloracle.app;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Stable archive metadata never changes the original generated document. */
final class ReceiptArchiveRecord {
    final String receipt;
    final String id;
    final boolean favorite;
    final Set<Integer> canceledLines;

    ReceiptArchiveRecord(String receipt, boolean favorite, Set<Integer> canceledLines) {
        this.receipt = receipt;
        this.id = idFor(receipt);
        this.favorite = favorite;
        Set<Integer> validLines = new HashSet<>();
        String[] lines = receipt.split("\n", -1);
        for (int index : canceledLines) {
            if (index >= 0 && index < lines.length && lines[index].trim().startsWith("1 x ")) {
                validLines.add(index);
            }
        }
        this.canceledLines = Collections.unmodifiableSet(validLines);
    }

    /** A printable item has a quantity, display name, and trailing price. */
    static String itemDisplayName(String rawLine) {
        String trimmed = rawLine.trim();
        if (!trimmed.startsWith("1 x ")) return "";
        String itemWithPrice = trimmed.substring(4).trim();
        int splitAt = itemWithPrice.lastIndexOf(' ');
        return splitAt > 0 ? itemWithPrice.substring(0, splitAt).trim() : "";
    }

    static String prediction(String receipt) {
        StringBuilder prediction = new StringBuilder();
        boolean collecting = false;
        for (String line : receipt.split("\n")) {
            String trimmed = line.trim();
            if (collecting) {
                if (trimmed.isEmpty() || AppLanguage.startsWith(trimmed, "Спасибо")
                        || trimmed.startsWith("QR:")) break;
                if (prediction.length() > 0) prediction.append(' ');
                prediction.append(trimmed);
            }
            if (AppLanguage.startsWith(trimmed, "ПРЕДСКАЗАНИЕ:")) collecting = true;
        }
        return prediction.toString();
    }

    String shareText() {
        String[] lines = receipt.split("\n", -1);
        String canceledLabel = AppLanguage.forReceipt(receipt).text("[СТОРНО]");
        for (int index : canceledLines) {
            lines[index] = canceledLabel + " " + lines[index];
        }
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) text.append('\n');
            text.append(lines[i]);
        }
        return text.toString();
    }

    boolean matches(String query, boolean favoritesOnly, boolean rareOnly, boolean rare) {
        return (!favoritesOnly || favorite)
                && (!rareOnly || rare)
                && receipt.toLowerCase(Locale.ROOT).contains(query.trim().toLowerCase(Locale.ROOT));
    }

    static String idFor(String receipt) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(receipt.getBytes(StandardCharsets.UTF_8));
            StringBuilder id = new StringBuilder(64);
            for (byte value : digest) {
                id.append(String.format(Locale.ROOT, "%02x", value & 0xff));
            }
            return id.toString();
        } catch (NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
    }
}

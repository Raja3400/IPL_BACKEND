package com.ipl.prediction.dataimport;

import java.text.Normalizer;
import java.util.Locale;

public final class PlayerNameNormalizer {

    private PlayerNameNormalizer() {
    }

    public static String cleanDisplayName(String value) {
        if (value == null) {
            return "";
        }

        String cleaned = Normalizer.normalize(value, Normalizer.Form.NFKC)
                .replace('*', ' ')
                .replaceAll("(?i)\\(\\s*t\\s*\\)", " ")
                .replaceAll("(?i)\\bT\\b$", " ")
                .replaceAll("\\s+", " ")
                .trim();

        return cleaned;
    }

    public static String normalize(String value) {
        String cleaned = cleanDisplayName(value);
        if (cleaned.isEmpty()) {
            return "";
        }

        return cleaned
                .replaceAll("(?<=\\p{IsAlphabetic})\\p{Punct}(?=\\p{IsAlphabetic})", "")
                .replaceAll("[^\\p{IsAlphabetic}\\p{IsDigit}]+", " ")
                .trim()
                .replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT);
    }
}

package com.ipl.prediction.dataimport;

import java.text.Normalizer;
import java.util.Locale;

public final class PlayerNameNormalizer {

    private PlayerNameNormalizer() {
    }

    public static String normalize(String value) {
        if (value == null) {
            return "";
        }

        String normalized = Normalizer.normalize(value, Normalizer.Form.NFKC)
                .replaceAll("(?<=\\p{IsAlphabetic})\\p{Punct}(?=\\p{IsAlphabetic})", "")
                .replaceAll("[^\\p{IsAlphabetic}\\p{IsDigit}]+", " ")
                .trim()
                .replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT);

        return normalized;
    }
}

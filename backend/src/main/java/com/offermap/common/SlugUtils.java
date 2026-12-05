package com.offermap.common;

import java.text.Normalizer;
import java.util.Locale;
import java.util.UUID;

public final class SlugUtils {
    private SlugUtils() {
    }

    public static String toUniqueSlug(String input) {
        String normalized = Normalizer.normalize(input == null ? "item" : input, Normalizer.Form.NFD)
                .replaceAll("[^\\p{ASCII}]", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        if (normalized.isEmpty()) {
            normalized = "item";
        }
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        return normalized + "-" + suffix;
    }
}

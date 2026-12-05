package com.offermap.common;

import com.offermap.exception.BadRequestException;
import org.springframework.util.StringUtils;

public final class UrlValidation {

    private UrlValidation() {
    }

    public static String sanitizeMediaUrl(String url, String fieldName) {
        if (!StringUtils.hasText(url)) {
            return null;
        }
        String trimmed = url.trim();
        String lower = trimmed.toLowerCase();
        if (lower.startsWith("https://") || lower.startsWith("http://") || lower.startsWith("/uploads/")) {
            return trimmed;
        }
        throw new BadRequestException("Invalid " + fieldName + ": only http(s) URLs or /uploads/ paths are allowed");
    }

    public static String sanitizeExternalUrl(String url, String fieldName) {
        if (!StringUtils.hasText(url)) {
            return null;
        }
        String trimmed = url.trim();
        String lower = trimmed.toLowerCase();
        if (lower.startsWith("https://") || lower.startsWith("http://")) {
            return trimmed;
        }
        throw new BadRequestException("Invalid " + fieldName + ": URL must begin with http:// or https://");
    }
}

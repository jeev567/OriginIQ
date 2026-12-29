package com.originiq.util;

import com.originiq.exception.ApiException;
import java.net.URI;
import java.util.Locale;

public final class UrlSanitizer {
    private UrlSanitizer() {}

    public static String origin(String value) {
        try {
            URI uri = URI.create(value);
            String scheme = uri.getScheme().toLowerCase(Locale.ROOT);
            if ((!scheme.equals("https") && !scheme.equals("http")) || uri.getHost() == null
                    || uri.getUserInfo() != null || uri.getRawQuery() != null || uri.getRawFragment() != null
                    || (uri.getRawPath() != null && !uri.getRawPath().isEmpty() && !uri.getRawPath().equals("/"))
                    || uri.getPort() > 65535 || uri.getPort() == 0) {
                throw new IllegalArgumentException();
            }
            int port = uri.getPort();
            String host = uri.getHost().toLowerCase(Locale.ROOT);
            return scheme + "://" + host + (port == -1 || port == (scheme.equals("https") ? 443 : 80) ? "" : ":" + port);
        } catch (RuntimeException ex) {
            throw ApiException.badRequest("Expected an HTTP(S) origin without a path or query.");
        }
    }

    public static String page(String value) {
        if (value == null || !value.startsWith("/") || value.startsWith("//")
                || value.indexOf('?') >= 0 || value.indexOf('#') >= 0 || value.indexOf('\\') >= 0
                || value.chars().anyMatch(Character::isISOControl)) {
            throw ApiException.badRequest("Page must be a relative path without query or fragment.");
        }
        return value;
    }

    public static String campaignLabel(String value) {
        if (value == null || value.isBlank()) return null;
        if (!value.matches("[A-Za-z0-9 _.-]+")) {
            throw ApiException.badRequest("UTM values must contain only letters, digits, spaces, dots, hyphens or underscores.");
        }
        return value.strip().toLowerCase(Locale.ROOT);
    }
}

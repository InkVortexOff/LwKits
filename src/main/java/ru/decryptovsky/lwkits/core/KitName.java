package ru.decryptovsky.lwkits.core;

import java.util.Locale;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public final class KitName {

    private static final String DEFAULT_PATTERN = "^[\\p{L}\\p{N}_-]{1,32}$";

    private KitName() {
    }

    public static String normalize(String name) {
        return name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean valid(String name, String pattern) {
        String normalized = name == null ? "" : name.trim();

        if (normalized.isEmpty()) {
            return false;
        }

        return compiler(pattern).matcher(normalized).matches();
    }

    public static String key(String name) {
        return normalize(name);
    }

    private static Pattern compiler(String pattern) {
        try {
            return Pattern.compile(pattern == null || pattern.isBlank() ? DEFAULT_PATTERN : pattern);
        } catch (PatternSyntaxException exception) {
            return Pattern.compile(DEFAULT_PATTERN);
        }
    }
}

package ru.decryptovsky.lwkits.core;

import java.util.Locale;

public final class KitPermission {

    private KitPermission() {
    }

    public static String defaultPermission(String kitName, String prefix) {
        String base = prefix == null || prefix.isBlank() ? "lwkits.kit." : prefix;
        return base + KitName.normalize(kitName);
    }

    public static boolean valid(String permission, String prefix) {
        if (permission == null) {
            return false;
        }

        String value = permission.trim().toLowerCase(Locale.ROOT);

        if (value.isEmpty() || value.contains(" ")) {
            return false;
        }

        String required = (prefix == null || prefix.isBlank() ? "lwkits.kit." : prefix)
                .trim()
                .toLowerCase(Locale.ROOT);

        return value.startsWith(required) && value.length() > required.length();
    }

    public static String resolve(String customPermission, String kitName, String prefix) {
        if (customPermission != null && !customPermission.isBlank()) {
            return customPermission.trim();
        }

        return defaultPermission(kitName, prefix);
    }
}

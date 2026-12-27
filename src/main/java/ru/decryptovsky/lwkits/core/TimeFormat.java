package ru.decryptovsky.lwkits.core;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class TimeFormat {

    private TimeFormat() {
    }

    public static long parseSeconds(String input) {
        if (input == null) {
            return -1L;
        }

        String value = input.trim().toLowerCase(Locale.ROOT);

        if (value.isEmpty()) {
            return -1L;
        }

        if (value.equals("off") || value.equals("none") || value.equals("0")) {
            return 0L;
        }

        if (value.matches("\\d+")) {
            return parseNumber(value);
        }

        long total = 0L;
        int index = 0;
        boolean matched = false;

        while (index < value.length()) {
            while (index < value.length() && Character.isWhitespace(value.charAt(index))) {
                index++;
            }

            int numberStart = index;

            while (index < value.length() && Character.isDigit(value.charAt(index))) {
                index++;
            }

            if (numberStart == index || index >= value.length()) {
                return -1L;
            }

            long amount = parseNumber(value.substring(numberStart, index));

            if (amount < 0) {
                return -1L;
            }

            char unit = value.charAt(index++);
            long multiplier = switch (unit) {
                case 's' -> 1L;
                case 'm' -> 60L;
                case 'h' -> 3_600L;
                case 'd' -> 86_400L;
                case 'w' -> 604_800L;
                default -> -1L;
            };

            if (multiplier < 0) {
                return -1L;
            }

            try {
                total = Math.addExact(total, Math.multiplyExact(amount, multiplier));
            } catch (ArithmeticException exception) {
                return -1L;
            }

            matched = true;
        }

        return matched ? total : -1L;
    }

    public static String formatSeconds(long seconds) {
        if (seconds <= 0) {
            return "0с";
        }

        long days = seconds / 86_400L;
        long hours = seconds % 86_400L / 3_600L;
        long minutes = seconds % 3_600L / 60L;
        long secs = seconds % 60L;
        StringBuilder builder = new StringBuilder();

        if (days > 0) {
            builder.append(days).append("д ");
        }

        if (hours > 0) {
            builder.append(hours).append("ч ");
        }

        if (minutes > 0 && days == 0) {
            builder.append(minutes).append("м ");
        }

        if (secs > 0 && days == 0 && hours == 0) {
            builder.append(secs).append("с");
        }

        String result = builder.toString().trim();
        return result.isEmpty() ? "0с" : result;
    }

    public static String formatDate(long millis) {
        if (millis <= 0) {
            return "—";
        }

        return DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
                .withZone(ZoneId.systemDefault())
                .format(Instant.ofEpochMilli(millis));
    }

    public static String formatMillis(long millis) {
        if (millis <= 0) {
            return "0с";
        }

        return formatSeconds((millis + 999L) / 1000L);
    }

    private static long parseNumber(String value) {
        if (value.length() > 12) {
            return -1L;
        }

        try {
            return Long.parseLong(value);
        } catch (NumberFormatException exception) {
            return -1L;
        }
    }
}

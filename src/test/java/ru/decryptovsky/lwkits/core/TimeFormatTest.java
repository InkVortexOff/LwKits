package ru.decryptovsky.lwkits.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TimeFormatTest {

    @Test
    void parsesPlainSeconds() {
        assertEquals(60L, TimeFormat.parseSeconds("60"));
        assertEquals(0L, TimeFormat.parseSeconds("0"));
    }

    @Test
    void parsesSingleUnits() {
        assertEquals(45L, TimeFormat.parseSeconds("45s"));
        assertEquals(600L, TimeFormat.parseSeconds("10m"));
        assertEquals(7_200L, TimeFormat.parseSeconds("2h"));
        assertEquals(86_400L, TimeFormat.parseSeconds("1d"));
        assertEquals(604_800L, TimeFormat.parseSeconds("1w"));
    }

    @Test
    void parsesCombinations() {
        assertEquals(5_400L, TimeFormat.parseSeconds("1h30m"));
        assertEquals(90_001L, TimeFormat.parseSeconds("1d 1h 1s"));
        assertEquals(3_720L, TimeFormat.parseSeconds("1h 2m"));
    }

    @Test
    void parsesOffAndCaseInsensitive() {
        assertEquals(0L, TimeFormat.parseSeconds("off"));
        assertEquals(0L, TimeFormat.parseSeconds("OFF"));
        assertEquals(600L, TimeFormat.parseSeconds("10M"));
    }

    @Test
    void rejectsInvalidValues() {
        assertEquals(-1L, TimeFormat.parseSeconds(null));
        assertEquals(-1L, TimeFormat.parseSeconds(""));
        assertEquals(-1L, TimeFormat.parseSeconds("abc"));
        assertEquals(-1L, TimeFormat.parseSeconds("10x"));
        assertEquals(-1L, TimeFormat.parseSeconds("10m5"));
        assertEquals(-1L, TimeFormat.parseSeconds("-5m"));
        assertEquals(-1L, TimeFormat.parseSeconds("1h 30"));
        assertEquals(-1L, TimeFormat.parseSeconds("999999999999999d"));
    }

    @Test
    void formatsReadableTime() {
        assertEquals("45с", TimeFormat.formatSeconds(45));
        assertEquals("5м", TimeFormat.formatSeconds(300));
        assertEquals("1ч 5м", TimeFormat.formatSeconds(3_900).trim());
        assertEquals("1д 1ч", TimeFormat.formatSeconds(90_000).trim());
        assertEquals("0с", TimeFormat.formatSeconds(0));
    }

    @Test
    void formatsMillisRoundingUp() {
        assertEquals("1с", TimeFormat.formatMillis(1));
        assertEquals("2с", TimeFormat.formatMillis(1_001));
    }

    @Test
    void formatsDateFallback() {
        assertEquals("—", TimeFormat.formatDate(0));
    }
}

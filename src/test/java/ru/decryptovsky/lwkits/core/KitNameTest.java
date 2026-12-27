package ru.decryptovsky.lwkits.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KitNameTest {

    private static final String PATTERN = "^[\\p{L}\\p{N}_-]{1,32}$";

    @Test
    void validNamesAccepted() {
        assertTrue(KitName.valid("VIP", PATTERN));
        assertTrue(KitName.valid("vip_kit-1", PATTERN));
        assertTrue(KitName.valid("Кит", PATTERN));
        assertTrue(KitName.valid("A".repeat(32), PATTERN));
    }

    @Test
    void invalidNamesRejected() {
        assertFalse(KitName.valid(null, PATTERN));
        assertFalse(KitName.valid("", PATTERN));
        assertFalse(KitName.valid("   ", PATTERN));
        assertFalse(KitName.valid("A".repeat(33), PATTERN));
        assertFalse(KitName.valid("with space", PATTERN));
        assertFalse(KitName.valid("dot.name", PATTERN));
        assertFalse(KitName.valid("bad/slash", PATTERN));
    }

    @Test
    void normalizeLowercasesAndTrims() {
        assertEquals("vip", KitName.normalize(" VIP "));
        assertEquals("кит", KitName.normalize("Кит"));
        assertEquals("", KitName.normalize(null));
    }

    @Test
    void brokenPatternFallsBackToDefault() {
        assertTrue(KitName.valid("VIP", "[unclosed"));
        assertFalse(KitName.valid("bad name", "[unclosed"));
    }

    @Test
    void nullPatternUsesDefault() {
        assertTrue(KitName.valid("vip", null));
        assertFalse(KitName.valid("bad name", null));
    }
}

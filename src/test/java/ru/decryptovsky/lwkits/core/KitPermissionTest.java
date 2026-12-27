package ru.decryptovsky.lwkits.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KitPermissionTest {

    private static final String PREFIX = "lwkits.kit.";

    @Test
    void acceptsPermissionWithPrefix() {
        assertTrue(KitPermission.valid("lwkits.kit.vip", PREFIX));
        assertTrue(KitPermission.valid("LWKITS.KIT.VIPRANK", PREFIX));
        assertTrue(KitPermission.valid("  lwkits.kit.viprank  ", PREFIX));
    }

    @Test
    void rejectsPermissionWithoutPrefix() {
        assertFalse(KitPermission.valid("kit.vip", PREFIX));
        assertFalse(KitPermission.valid("lwkits.vip", PREFIX));
        assertFalse(KitPermission.valid("vip", PREFIX));
    }

    @Test
    void rejectsBarePrefixAndBlank() {
        assertFalse(KitPermission.valid("lwkits.kit.", PREFIX));
        assertFalse(KitPermission.valid("", PREFIX));
        assertFalse(KitPermission.valid("   ", PREFIX));
        assertFalse(KitPermission.valid(null, PREFIX));
    }

    @Test
    void rejectsSpacesInside() {
        assertFalse(KitPermission.valid("lwkits.kit.vip rank", PREFIX));
    }

    @Test
    void blankPrefixFallsBackToDefault() {
        assertTrue(KitPermission.valid("lwkits.kit.vip", ""));
        assertTrue(KitPermission.valid("lwkits.kit.vip", null));
    }

    @Test
    void defaultPermissionUsesNormalizedName() {
        assertEquals("lwkits.kit.vip", KitPermission.defaultPermission("VIP", PREFIX));
        assertEquals("lwkits.kit.кит", KitPermission.defaultPermission("Кит", PREFIX));
        assertEquals("lwkits.kit.vip", KitPermission.defaultPermission(" VIP ", null));
    }

    @Test
    void resolvePrefersCustomPermission() {
        assertEquals("lwkits.kit.viprank", KitPermission.resolve("lwkits.kit.viprank", "VIP", PREFIX));
        assertEquals("lwkits.kit.vip", KitPermission.resolve(null, "VIP", PREFIX));
        assertEquals("lwkits.kit.vip", KitPermission.resolve("   ", "VIP", PREFIX));
    }
}

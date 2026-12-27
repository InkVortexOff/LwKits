package ru.decryptovsky.lwkits.core;

import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArmorSlotsTest {

    @Test
    void mapsVanillaArmor() {
        assertEquals(ArmorSlots.HELMET, ArmorSlots.targetSlot(Material.DIAMOND_HELMET));
        assertEquals(ArmorSlots.CHESTPLATE, ArmorSlots.targetSlot(Material.NETHERITE_CHESTPLATE));
        assertEquals(ArmorSlots.LEGGINGS, ArmorSlots.targetSlot(Material.IRON_LEGGINGS));
        assertEquals(ArmorSlots.BOOTS, ArmorSlots.targetSlot(Material.GOLDEN_BOOTS));
        assertEquals(ArmorSlots.HELMET, ArmorSlots.targetSlot(Material.TURTLE_HELMET));
    }

    @Test
    void elytraGoesToChestSlot() {
        assertEquals(ArmorSlots.CHESTPLATE, ArmorSlots.targetSlot(Material.ELYTRA));
    }

    @Test
    void nonArmorIsIgnored() {
        assertEquals(-1, ArmorSlots.targetSlot(Material.DIAMOND_SWORD));
        assertEquals(-1, ArmorSlots.targetSlot(Material.COOKED_BEEF));
        assertEquals(-1, ArmorSlots.targetSlot(Material.AIR));
        assertEquals(-1, ArmorSlots.targetSlot(null));
    }

    @Test
    void isArmorFlag() {
        assertTrue(ArmorSlots.isArmor(Material.LEATHER_BOOTS));
        assertFalse(ArmorSlots.isArmor(Material.SHIELD));
    }
}

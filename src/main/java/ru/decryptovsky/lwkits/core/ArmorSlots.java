package ru.decryptovsky.lwkits.core;

import org.bukkit.Material;

public final class ArmorSlots {

    public static final int BOOTS = 36;
    public static final int LEGGINGS = 37;
    public static final int CHESTPLATE = 38;
    public static final int HELMET = 39;

    private ArmorSlots() {
    }

    public static int targetSlot(Material material) {
        if (material == null || material == Material.AIR) {
            return -1;
        }

        String name = material.name();

        if (name.endsWith("_HELMET") || name.equals("TURTLE_HELMET")) {
            return HELMET;
        }

        if (name.endsWith("_CHESTPLATE") || name.equals("ELYTRA")) {
            return CHESTPLATE;
        }

        if (name.endsWith("_LEGGINGS")) {
            return LEGGINGS;
        }

        if (name.endsWith("_BOOTS")) {
            return BOOTS;
        }

        return -1;
    }

    public static boolean isArmor(Material material) {
        return targetSlot(material) >= 0;
    }
}

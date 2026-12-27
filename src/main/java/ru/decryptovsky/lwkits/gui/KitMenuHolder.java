package ru.decryptovsky.lwkits.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class KitMenuHolder implements InventoryHolder {

    private final String kitName;
    private Inventory inventory;

    public KitMenuHolder(String kitName) {
        this.kitName = kitName;
    }

    public String kitName() {
        return kitName;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void inventory(Inventory inventory) {
        this.inventory = inventory;
    }
}

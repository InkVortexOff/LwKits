package ru.decryptovsky.lwkits.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.Map;

public final class KitListHolder implements InventoryHolder {

    private final Map<Integer, String> kitsBySlot;
    private Inventory inventory;

    public KitListHolder(Map<Integer, String> kitsBySlot) {
        this.kitsBySlot = kitsBySlot;
    }

    public String kitAt(int slot) {
        return kitsBySlot.get(slot);
    }

    public void setKit(int slot, String kitName) {
        kitsBySlot.put(slot, kitName);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void inventory(Inventory inventory) {
        this.inventory = inventory;
    }
}

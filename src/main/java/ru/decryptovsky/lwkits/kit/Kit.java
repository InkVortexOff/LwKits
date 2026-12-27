package ru.decryptovsky.lwkits.kit;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class Kit {

    public static final int LAYOUT_SIZE = 41;

    private final String name;
    private final List<ItemStack> items = new ArrayList<>(LAYOUT_SIZE);
    private String permission;
    private long cooldownSeconds;

    public Kit(String name, String permission) {
        this(name, permission, 0L);
    }

    public Kit(String name, String permission, long cooldownSeconds) {
        this.name = name;
        this.permission = permission;
        this.cooldownSeconds = Math.max(0L, cooldownSeconds);

        for (int index = 0; index < LAYOUT_SIZE; index++) {
            items.add(null);
        }
    }

    public String name() {
        return name;
    }

    public String permission() {
        return permission;
    }

    public void permission(String permission) {
        this.permission = permission;
    }

    public long cooldownSeconds() {
        return cooldownSeconds;
    }

    public void cooldownSeconds(long cooldownSeconds) {
        this.cooldownSeconds = Math.max(0L, cooldownSeconds);
    }

    public ItemStack item(int slot) {
        if (slot < 0 || slot >= LAYOUT_SIZE) {
            return null;
        }

        ItemStack stack = items.get(slot);
        return stack == null || stack.getType() == Material.AIR ? null : stack;
    }

    public void item(int slot, ItemStack stack) {
        if (slot < 0 || slot >= LAYOUT_SIZE) {
            return;
        }

        items.set(slot, stack == null || stack.getType() == Material.AIR ? null : stack.clone());
    }

    public List<ItemStack> items() {
        return Collections.unmodifiableList(items);
    }

    public void items(List<ItemStack> source) {
        for (int index = 0; index < LAYOUT_SIZE; index++) {
            ItemStack stack = source != null && index < source.size() ? source.get(index) : null;
            item(index, stack);
        }
    }

    public List<Integer> filledSlots() {
        List<Integer> slots = new ArrayList<>();

        for (int index = 0; index < LAYOUT_SIZE; index++) {
            if (item(index) != null) {
                slots.add(index);
            }
        }

        return slots;
    }

    public int filledCount() {
        return filledSlots().size();
    }
}

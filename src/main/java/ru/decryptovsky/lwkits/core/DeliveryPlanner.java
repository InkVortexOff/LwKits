package ru.decryptovsky.lwkits.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class DeliveryPlanner {

    public static final int LAYOUT_SIZE = 41;
    public static final int STORAGE_SIZE = 36;

    public record Plan(List<Integer> exactSlots, List<Integer> overflowSlots) {
    }

    private DeliveryPlanner() {
    }

    public static Plan plan(List<Integer> filledSlots, boolean[] occupied) {
        List<Integer> exact = new ArrayList<>();
        List<Integer> overflow = new ArrayList<>();

        for (int slot : filledSlots) {
            if (slot < 0 || slot >= LAYOUT_SIZE) {
                continue;
            }

            boolean busy = occupied != null && slot < occupied.length && occupied[slot];

            if (busy) {
                overflow.add(slot);
            } else {
                exact.add(slot);
            }
        }

        return new Plan(List.copyOf(exact), List.copyOf(overflow));
    }

    public static int freeStorageSlots(boolean[] occupied, Set<Integer> reserved) {
        int free = 0;

        for (int slot = 0; slot < STORAGE_SIZE; slot++) {
            boolean busy = occupied != null && slot < occupied.length && occupied[slot];

            if (!busy && (reserved == null || !reserved.contains(slot))) {
                free++;
            }
        }

        return free;
    }
}

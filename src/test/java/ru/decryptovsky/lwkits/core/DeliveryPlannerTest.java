package ru.decryptovsky.lwkits.core;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DeliveryPlannerTest {

    @Test
    void emptyTargetGetsExactSlots() {
        boolean[] occupied = new boolean[41];
        DeliveryPlanner.Plan plan = DeliveryPlanner.plan(List.of(0, 4, 8), occupied);

        assertEquals(List.of(0, 4, 8), plan.exactSlots());
        assertEquals(List.of(), plan.overflowSlots());
    }

    @Test
    void busySlotsGoToOverflow() {
        boolean[] occupied = new boolean[41];
        occupied[4] = true;
        DeliveryPlanner.Plan plan = DeliveryPlanner.plan(List.of(0, 4, 8), occupied);

        assertEquals(List.of(0, 8), plan.exactSlots());
        assertEquals(List.of(4), plan.overflowSlots());
    }

    @Test
    void armorAndOffhandTreatedAsSlots() {
        boolean[] occupied = new boolean[41];
        occupied[36] = true;
        occupied[40] = true;
        DeliveryPlanner.Plan plan = DeliveryPlanner.plan(List.of(36, 38, 40), occupied);

        assertEquals(List.of(38), plan.exactSlots());
        assertEquals(List.of(36, 40), plan.overflowSlots());
    }

    @Test
    void outOfRangeSlotsIgnored() {
        boolean[] occupied = new boolean[41];
        DeliveryPlanner.Plan plan = DeliveryPlanner.plan(List.of(-1, 0, 41, 99), occupied);

        assertEquals(List.of(0), plan.exactSlots());
        assertEquals(List.of(), plan.overflowSlots());
    }

    @Test
    void nullOccupiedMeansEmptyTarget() {
        DeliveryPlanner.Plan plan = DeliveryPlanner.plan(List.of(0, 1), null);

        assertEquals(List.of(0, 1), plan.exactSlots());
        assertEquals(List.of(), plan.overflowSlots());
    }

    @Test
    void freeStorageCountsOnlyEmptySlots() {
        boolean[] occupied = new boolean[41];

        for (int slot = 0; slot < 10; slot++) {
            occupied[slot] = true;
        }

        assertEquals(26, DeliveryPlanner.freeStorageSlots(occupied, Set.of()));
    }

    @Test
    void reservedSlotsReduceFreeStorage() {
        boolean[] occupied = new boolean[41];
        assertEquals(34, DeliveryPlanner.freeStorageSlots(occupied, Set.of(0, 5)));
    }

    @Test
    void freeStorageIgnoresArmorSlots() {
        boolean[] occupied = new boolean[41];
        occupied[36] = true;
        occupied[40] = true;

        assertEquals(36, DeliveryPlanner.freeStorageSlots(occupied, null));
    }
}

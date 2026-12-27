package ru.decryptovsky.lwkits.listener;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import ru.decryptovsky.lwkits.LwKits;
import ru.decryptovsky.lwkits.gui.KitEditHolder;
import ru.decryptovsky.lwkits.gui.KitListHolder;
import ru.decryptovsky.lwkits.gui.KitMenuHolder;
import ru.decryptovsky.lwkits.kit.Kit;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class KitGuiListener implements Listener {

    private final LwKits plugin;
    private final Map<UUID, Long> notices = new HashMap<>();

    public KitGuiListener(LwKits plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        InventoryHolder holder = top.getHolder();

        if (holder instanceof KitMenuHolder menu) {
            event.setCancelled(true);

            if (event.getWhoClicked() instanceof Player player) {
                notifyReadOnly(player, menu.kitName());
            }

            return;
        }

        if (holder instanceof KitListHolder list) {
            handleListClick(event, list, top, event.getWhoClicked() instanceof Player player ? player : null);
            return;
        }

        if (holder instanceof KitEditHolder) {
            handleEditClick(event, top);
        }
    }

    private void handleListClick(InventoryClickEvent event, KitListHolder holder, Inventory top, Player player) {
        event.setCancelled(true);

        if (player == null || event.getRawSlot() < 0 || event.getRawSlot() >= top.getSize()) {
            return;
        }

        String kitName = holder.kitAt(event.getRawSlot());

        if (kitName == null) {
            return;
        }

        Kit kit = plugin.kits().get(kitName);

        if (kit == null) {
            return;
        }

        if (event.getClick() == ClickType.RIGHT || event.getClick() == ClickType.SHIFT_RIGHT) {
            plugin.kits().tryClaim(player, kit);
            player.closeInventory();
        } else {
            plugin.kits().openGui(player, kit);
        }
    }

    private void handleEditClick(InventoryClickEvent event, Inventory top) {
        if (event.getRawSlot() >= top.getSize()) {
            event.setCancelled(true);
            return;
        }

        if (event.getRawSlot() >= Kit.LAYOUT_SIZE) {
            event.setCancelled(true);
            return;
        }

        ClickType click = event.getClick();

        if (click == ClickType.SHIFT_LEFT
                || click == ClickType.SHIFT_RIGHT
                || click == ClickType.NUMBER_KEY
                || click == ClickType.SWAP_OFFHAND
                || click == ClickType.DOUBLE_CLICK) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent event) {
        Inventory top = event.getView().getTopInventory();
        InventoryHolder holder = top.getHolder();

        if (holder instanceof KitMenuHolder menu) {
            event.setCancelled(true);

            if (event.getWhoClicked() instanceof Player player) {
                notifyReadOnly(player, menu.kitName());
            }

            return;
        }

        if (holder instanceof KitListHolder) {
            event.setCancelled(true);
            return;
        }

        if (holder instanceof KitEditHolder) {
            for (int slot : event.getRawSlots()) {
                if (slot >= top.getSize() || slot >= Kit.LAYOUT_SIZE) {
                    event.setCancelled(true);
                    return;
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof KitEditHolder holder)) {
            return;
        }

        Kit kit = plugin.kits().get(holder.kitName());

        if (kit == null) {
            return;
        }

        plugin.kits().saveEditor(kit, event.getInventory());

        if (event.getPlayer() instanceof Player player) {
            restoreCursor(player);
            plugin.messages().send(player, "edit-saved", "kit", kit.name());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        InventoryHolder holder = player.getOpenInventory().getTopInventory().getHolder();

        if (holder instanceof KitEditHolder edit) {
            Kit kit = plugin.kits().get(edit.kitName());

            if (kit != null) {
                plugin.kits().saveEditor(kit, player.getOpenInventory().getTopInventory());
                restoreCursor(player);
            }
        }
    }

    private void restoreCursor(Player player) {
        org.bukkit.inventory.ItemStack cursor = player.getItemOnCursor();

        if (cursor == null || cursor.getType().isAir()) {
            return;
        }

        player.setItemOnCursor(null);
        java.util.Map<Integer, org.bukkit.inventory.ItemStack> leftover =
                player.getInventory().addItem(cursor);

        for (org.bukkit.inventory.ItemStack stack : leftover.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), stack);
        }
    }

    private void notifyReadOnly(Player player, String kitName) {
        long now = System.currentTimeMillis();
        Long last = notices.get(player.getUniqueId());

        if (last != null && now - last < 1200L) {
            return;
        }

        notices.put(player.getUniqueId(), now);
        plugin.messages().send(player, "gui-readonly", "kit", kitName);
    }
}

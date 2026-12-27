package ru.decryptovsky.lwkits.kit;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import ru.decryptovsky.lwkits.LwKits;
import ru.decryptovsky.lwkits.config.Messages;
import ru.decryptovsky.lwkits.config.Settings;
import ru.decryptovsky.lwkits.core.ArmorSlots;
import ru.decryptovsky.lwkits.core.DeliveryPlanner;
import ru.decryptovsky.lwkits.core.KitName;
import ru.decryptovsky.lwkits.core.KitPermission;
import ru.decryptovsky.lwkits.core.TimeFormat;
import ru.decryptovsky.lwkits.gui.KitEditHolder;
import ru.decryptovsky.lwkits.gui.KitListHolder;
import ru.decryptovsky.lwkits.gui.KitMenuHolder;
import ru.decryptovsky.lwkits.hook.CombatHook;
import ru.decryptovsky.lwkits.storage.ClaimLogEntry;
import ru.decryptovsky.lwkits.storage.KitRepository;
import ru.decryptovsky.lwkits.storage.RepositoryFactory;
import ru.decryptovsky.lwkits.util.Text;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class KitService {

    public enum DeliveryStatus {
        OK,
        NO_SPACE
    }

    public enum ClaimResult {
        OK,
        DENIED,
        COOLDOWN,
        COMBAT,
        NO_SPACE
    }

    public record DeliveryResult(DeliveryStatus status, int placed, int dropped) {
    }

    private final LwKits plugin;
    private final CombatHook combatHook = new CombatHook();
    private final Map<String, Kit> kits = new LinkedHashMap<>();
    private KitRepository repository;

    public KitService(LwKits plugin) {
        this.plugin = plugin;
    }

    public void load() {
        if (repository != null) {
            repository.close();
        }

        repository = RepositoryFactory.create(plugin);
        kits.clear();
        kits.putAll(repository.loadKits());
        combatHook.load();
    }

    public void shutdown() {
        if (repository != null) {
            repository.close();
        }
    }

    public String storageType() {
        return repository == null ? "none" : repository.type();
    }

    public int size() {
        return kits.size();
    }

    public List<Kit> all() {
        return new ArrayList<>(kits.values());
    }

    public Kit get(String name) {
        return kits.get(KitName.key(name));
    }

    public boolean exists(String name) {
        return kits.containsKey(KitName.key(name));
    }

    public String permissionOf(Kit kit) {
        return KitPermission.resolve(kit.permission(), kit.name(), plugin.settings().permissionPrefix);
    }

    public boolean canUse(Player player, Kit kit) {
        if (player.hasPermission("lwkits.admin")) {
            return true;
        }

        if (!player.hasPermission("lwkits.use")) {
            return false;
        }

        return player.hasPermission(permissionOf(kit));
    }

    public boolean create(String name) {
        String key = KitName.key(name);

        if (kits.containsKey(key)) {
            return false;
        }

        Kit kit = new Kit(name, null);
        kits.put(key, kit);
        repository.saveKit(kit);
        return true;
    }

    public boolean delete(String name) {
        Kit kit = kits.remove(KitName.key(name));

        if (kit == null) {
            return false;
        }

        repository.deleteKit(kit.name());
        return true;
    }

    public void setPermission(Kit kit, String permission) {
        kit.permission(permission);
        repository.saveKit(kit);
    }

    public void setCooldown(Kit kit, long seconds) {
        kit.cooldownSeconds(seconds);
        repository.saveKit(kit);
    }

    public int setInventory(Player player, Kit kit) {
        PlayerInventory inventory = player.getInventory();
        List<ItemStack> layout = new ArrayList<>(Kit.LAYOUT_SIZE);

        for (int slot = 0; slot < Kit.LAYOUT_SIZE; slot++) {
            ItemStack stack = inventory.getItem(slot);
            layout.add(stack == null || stack.getType().isAir() ? null : stack.clone());
        }

        kit.items(layout);
        repository.saveKit(kit);
        return kit.filledCount();
    }

    public void saveEditor(Kit kit, Inventory inventory) {
        List<ItemStack> layout = new ArrayList<>(Kit.LAYOUT_SIZE);

        for (int slot = 0; slot < Kit.LAYOUT_SIZE; slot++) {
            ItemStack stack = inventory.getItem(slot);
            layout.add(stack == null || stack.getType().isAir() ? null : stack.clone());
        }

        kit.items(layout);
        repository.saveKit(kit);
    }

    public long cooldownRemaining(Player player, Kit kit) {
        if (kit.cooldownSeconds() <= 0) {
            return 0L;
        }

        long last = repository.lastClaim(player.getUniqueId(), kit.name());

        if (last <= 0) {
            return 0L;
        }

        return Math.max(0L, last + kit.cooldownSeconds() * 1000L - System.currentTimeMillis());
    }

    public boolean combatHookAvailable() {
        return combatHook.available();
    }

    public boolean bypassCooldown(Player player) {
        return player.hasPermission("lwkits.admin") || player.hasPermission("lwkits.bypass.cooldown");
    }

    public void recordClaim(Player player, Kit kit) {
        repository.recordClaim(player.getUniqueId(), player.getName(), kit.name(), System.currentTimeMillis());
    }

    public ClaimResult tryClaim(Player player, Kit kit) {
        if (!canUse(player, kit)) {
            plugin.messages().send(player, "kit-denied", "kit", kit.name());
            return ClaimResult.DENIED;
        }

        if (plugin.settings().restrictInCombat && combatHook.inCombat(player)) {
            plugin.messages().send(player, "kit-combat", "kit", kit.name());
            return ClaimResult.COMBAT;
        }

        if (!bypassCooldown(player)) {
            long remaining = cooldownRemaining(player, kit);

            if (remaining > 0L) {
                plugin.messages().send(player, "kit-cooldown",
                        "kit", kit.name(), "time", TimeFormat.formatMillis(remaining));
                return ClaimResult.COOLDOWN;
            }
        }

        DeliveryResult result = deliver(player, kit);

        if (result.status() == DeliveryStatus.NO_SPACE) {
            plugin.messages().send(player, "inventory-full", "kit", kit.name());
            return ClaimResult.NO_SPACE;
        }

        recordClaim(player, kit);
        plugin.messages().send(player, "kit-received", "kit", kit.name());

        if (result.dropped() > 0) {
            plugin.messages().send(player, "kit-dropped", "kit", kit.name());
        }

        return ClaimResult.OK;
    }

    public DeliveryResult deliver(Player player, Kit kit) {
        PlayerInventory inventory = player.getInventory();
        Set<Integer> placedDirectly = new LinkedHashSet<>();
        Settings settings = plugin.settings();

        if (settings.autoEquipArmor) {
            for (int slot : kit.filledSlots()) {
                ItemStack stack = kit.item(slot);

                if (stack == null) {
                    continue;
                }

                int armorSlot = ArmorSlots.targetSlot(stack.getType());

                if (armorSlot < 0) {
                    continue;
                }

                ItemStack current = inventory.getItem(armorSlot);

                if (current == null || current.getType().isAir()) {
                    inventory.setItem(armorSlot, stack.clone());
                    placedDirectly.add(slot);
                }
            }
        }

        boolean[] occupied = new boolean[Kit.LAYOUT_SIZE];

        for (int slot = 0; slot < Kit.LAYOUT_SIZE; slot++) {
            ItemStack stack = inventory.getItem(slot);
            occupied[slot] = stack != null && !stack.getType().isAir();
        }

        List<Integer> remainingSlots = new ArrayList<>();

        for (int slot : kit.filledSlots()) {
            if (!placedDirectly.contains(slot)) {
                remainingSlots.add(slot);
            }
        }

        DeliveryPlanner.Plan plan = DeliveryPlanner.plan(remainingSlots, occupied);

        if (!settings.dropOverflow()) {
            int free = DeliveryPlanner.freeStorageSlots(occupied, Set.copyOf(plan.exactSlots()));

            if (plan.overflowSlots().size() > free) {
                return new DeliveryResult(DeliveryStatus.NO_SPACE, 0, 0);
            }
        }

        for (int slot : plan.exactSlots()) {
            ItemStack stack = kit.item(slot);

            if (stack != null) {
                inventory.setItem(slot, stack.clone());
            }
        }

        List<ItemStack> overflow = new ArrayList<>();

        for (int slot : plan.overflowSlots()) {
            ItemStack stack = kit.item(slot);

            if (stack != null) {
                overflow.add(stack.clone());
            }
        }

        int dropped = 0;

        if (!overflow.isEmpty()) {
            Map<Integer, ItemStack> failed = inventory.addItem(overflow.toArray(ItemStack[]::new));

            for (ItemStack left : failed.values()) {
                if (settings.dropOverflow()) {
                    player.getWorld().dropItemNaturally(player.getLocation(), left);
                    dropped++;
                }
            }
        }

        int placed = placedDirectly.size() + plan.exactSlots().size() + overflow.size() - dropped;

        if (settings.openGuiAfterGive && placed > 0) {
            openGui(player, kit);
        }

        return new DeliveryResult(DeliveryStatus.OK, placed, dropped);
    }

    public void openGui(Player player, Kit kit) {
        Settings settings = plugin.settings();
        int rows = Math.max(5, Math.min(6, settings.guiRows));
        int size = rows * 9;
        KitMenuHolder holder = new KitMenuHolder(kit.name());
        Inventory inventory = Bukkit.createInventory(holder, size, Text.parse(Messages.fill(
                plugin.messages().raw("gui-title"), "kit", kit.name())));
        holder.inventory(inventory);

        for (int slot = 0; slot < Kit.LAYOUT_SIZE && slot < size; slot++) {
            ItemStack stack = kit.item(slot);

            if (stack != null) {
                inventory.setItem(slot, stack.clone());
            }
        }

        Material filler = settings.guiFiller;

        if (filler != null && !filler.isAir()) {
            ItemStack fillerStack = new ItemStack(filler);

            for (int slot = Kit.LAYOUT_SIZE; slot < size; slot++) {
                inventory.setItem(slot, fillerStack);
            }
        }

        player.openInventory(inventory);
        plugin.debug("Открыт просмотр кита " + kit.name() + " для " + player.getName());
    }

    public void openList(Player player) {
        List<Kit> kits = new ArrayList<>();

        for (Kit kit : all()) {
            if (player.hasPermission("lwkits.admin") || canUse(player, kit)) {
                kits.add(kit);
            }
        }

        KitListHolder holder = new KitListHolder(new LinkedHashMap<>());
        Inventory inventory = Bukkit.createInventory(holder, 54, Text.parse(
                plugin.messages().raw("gui-list-title")));
        holder.inventory(inventory);

        int slot = 0;

        for (Kit kit : kits) {
            if (slot >= 45) {
                break;
            }

            ItemStack icon = kit.item(0);

            if (icon == null) {
                for (int index = 0; index < Kit.LAYOUT_SIZE; index++) {
                    ItemStack candidate = kit.item(index);

                    if (candidate != null) {
                        icon = candidate;
                        break;
                    }
                }
            }

            icon = icon == null ? new ItemStack(Material.BARRIER) : icon.clone();
            ItemMeta meta = icon.getItemMeta();

            if (meta != null) {
                meta.displayName(Text.parse("<gradient:#38BDF8:#818CF8><bold>" + kit.name() + "</bold></gradient>"));
                List<Component> lore = new ArrayList<>();

                for (String line : plugin.getConfig().getStringList("messages.gui-list-lore")) {
                    lore.add(Text.parse(Messages.fill(line,
                            "kit", kit.name(),
                            "permission", permissionOf(kit),
                            "cooldown", kit.cooldownSeconds() <= 0 ? "—" : TimeFormat.formatSeconds(kit.cooldownSeconds()),
                            "count", Integer.toString(kit.filledCount()),
                            "remaining", TimeFormat.formatMillis(cooldownRemaining(player, kit)))));
                }

                meta.lore(lore);
                icon.setItemMeta(meta);
            }

            inventory.setItem(slot, icon);
            holder.setKit(slot, kit.name());
            slot++;
        }

        Material filler = plugin.settings().guiFiller;

        if (filler != null && !filler.isAir()) {
            ItemStack fillerStack = new ItemStack(filler);

            for (int index = 45; index < 54; index++) {
                inventory.setItem(index, fillerStack);
            }
        }

        player.openInventory(inventory);
    }

    public void openEditor(Player player, Kit kit) {
        KitEditHolder holder = new KitEditHolder(kit.name());
        Inventory inventory = Bukkit.createInventory(holder, 54, Text.parse(Messages.fill(
                plugin.messages().raw("gui-edit-title"), "kit", kit.name())));
        holder.inventory(inventory);

        for (int slot = 0; slot < Kit.LAYOUT_SIZE; slot++) {
            ItemStack stack = kit.item(slot);

            if (stack != null) {
                inventory.setItem(slot, stack.clone());
            }
        }

        Material filler = plugin.settings().guiFiller;

        if (filler != null && !filler.isAir()) {
            ItemStack fillerStack = new ItemStack(filler);

            for (int slot = Kit.LAYOUT_SIZE; slot < 54; slot++) {
                inventory.setItem(slot, fillerStack);
            }
        }

        player.openInventory(inventory);
    }

    public ClaimLogEntry lastClaimForKit(Kit kit) {
        return repository.lastClaimForKit(kit.name());
    }

    public List<ClaimLogEntry> logs(String playerName, int limit) {
        return repository.logsByName(playerName, limit);
    }

    public long lastClaim(Player player, Kit kit) {
        return repository.lastClaim(player.getUniqueId(), kit.name());
    }

    public String displayPermission(Kit kit) {
        return permissionOf(kit).toLowerCase(Locale.ROOT);
    }
}

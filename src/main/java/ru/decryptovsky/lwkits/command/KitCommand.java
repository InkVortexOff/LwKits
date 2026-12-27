package ru.decryptovsky.lwkits.command;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import ru.decryptovsky.lwkits.LwKits;
import ru.decryptovsky.lwkits.config.Messages;
import ru.decryptovsky.lwkits.core.KitName;
import ru.decryptovsky.lwkits.core.KitPermission;
import ru.decryptovsky.lwkits.core.TimeFormat;
import ru.decryptovsky.lwkits.kit.Kit;
import ru.decryptovsky.lwkits.kit.KitService;
import ru.decryptovsky.lwkits.storage.ClaimLogEntry;
import ru.decryptovsky.lwkits.util.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class KitCommand implements TabExecutor {

    private static final List<String> SUBCOMMANDS = List.of(
            "help", "create", "setinv", "setperm", "setcooldown", "give", "gui", "info",
            "list", "logs", "edit", "delete", "reload");

    private final LwKits plugin;

    public KitCommand(LwKits plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            help(sender);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

        switch (sub) {
            case "help", "?" -> help(sender);
            case "create" -> create(sender, args);
            case "setinv" -> setInv(sender, args);
            case "setperm" -> setPerm(sender, args);
            case "setcooldown" -> setCooldown(sender, args);
            case "give" -> give(sender, args);
            case "gui" -> gui(sender, args);
            case "info" -> info(sender, args);
            case "list" -> list(sender);
            case "logs" -> logs(sender, args);
            case "edit" -> edit(sender, args);
            case "delete" -> delete(sender, args);
            case "reload" -> reload(sender);
            default -> claim(sender, args[0]);
        }

        return true;
    }

    private void help(CommandSender sender) {
        plugin.messages().send(sender, "help-header");
        sender.sendMessage(Text.parse(plugin.messages().raw("help-player")));

        for (String line : plugin.getConfig().getStringList("messages.help-lines-player")) {
            sender.sendMessage(Text.parse(line));
        }

        if (sender.hasPermission("lwkits.admin")) {
            sender.sendMessage(Text.parse(plugin.messages().raw("help-admin")));

            for (String line : plugin.getConfig().getStringList("messages.help-lines-admin")) {
                sender.sendMessage(Text.parse(line));
            }
        }

        sender.sendMessage(Text.parse(Messages.fill(
                plugin.messages().raw("help-footer"), "version", plugin.getPluginMeta().getVersion())));
    }

    private void create(CommandSender sender, String[] args) {
        if (!admin(sender)) {
            return;
        }

        if (args.length != 2) {
            plugin.messages().send(sender, "usage-admin");
            return;
        }

        String name = args[1];

        if (!KitName.valid(name, plugin.settings().kitNamePattern)) {
            plugin.messages().send(sender, "invalid-name");
            return;
        }

        if (!plugin.kits().create(name)) {
            plugin.messages().send(sender, "kit-exists", "kit", name);
            return;
        }

        plugin.messages().send(sender, "kit-created", "kit", name);
    }

    private void setInv(CommandSender sender, String[] args) {
        if (!admin(sender)) {
            return;
        }

        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "players-only");
            return;
        }

        if (args.length != 2) {
            plugin.messages().send(sender, "usage-admin");
            return;
        }

        Kit kit = plugin.kits().get(args[1]);

        if (kit == null) {
            plugin.messages().send(sender, "kit-missing", "kit", args[1]);
            return;
        }

        int count = plugin.kits().setInventory(player, kit);
        plugin.messages().send(sender, "setinv-done", "kit", kit.name(), "count", Integer.toString(count));
    }

    private void setPerm(CommandSender sender, String[] args) {
        if (!admin(sender)) {
            return;
        }

        if (args.length != 3) {
            plugin.messages().send(sender, "usage-admin");
            return;
        }

        Kit kit = plugin.kits().get(args[1]);

        if (kit == null) {
            plugin.messages().send(sender, "kit-missing", "kit", args[1]);
            return;
        }

        String prefix = plugin.settings().permissionPrefix;

        if (!KitPermission.valid(args[2], prefix)) {
            plugin.messages().send(sender, "setperm-invalid",
                    "prefix", prefix, "permission", args[2]);
            return;
        }

        plugin.kits().setPermission(kit, args[2].trim().toLowerCase(Locale.ROOT));
        plugin.messages().send(sender, "setperm-done",
                "kit", kit.name(), "permission", args[2].trim().toLowerCase(Locale.ROOT));
    }

    private void setCooldown(CommandSender sender, String[] args) {
        if (!admin(sender)) {
            return;
        }

        if (args.length != 3) {
            plugin.messages().send(sender, "usage-admin");
            return;
        }

        Kit kit = plugin.kits().get(args[1]);

        if (kit == null) {
            plugin.messages().send(sender, "kit-missing", "kit", args[1]);
            return;
        }

        long seconds = TimeFormat.parseSeconds(args[2]);

        if (seconds < 0) {
            plugin.messages().send(sender, "setcooldown-invalid");
            return;
        }

        plugin.kits().setCooldown(kit, seconds);

        if (seconds == 0) {
            plugin.messages().send(sender, "setcooldown-off", "kit", kit.name());
            return;
        }

        plugin.messages().send(sender, "setcooldown-done",
                "kit", kit.name(), "time", TimeFormat.formatSeconds(seconds));
    }

    private void give(CommandSender sender, String[] args) {
        if (!admin(sender)) {
            return;
        }

        if (args.length != 3) {
            plugin.messages().send(sender, "usage-admin");
            return;
        }

        Player target = Bukkit.getPlayerExact(args[1]);

        if (target == null) {
            plugin.messages().send(sender, "player-missing", "player", args[1]);
            return;
        }

        Kit kit = plugin.kits().get(args[2]);

        if (kit == null) {
            plugin.messages().send(sender, "kit-missing", "kit", args[2]);
            return;
        }

        KitService.DeliveryResult result = plugin.kits().deliver(target, kit);

        if (result.status() == KitService.DeliveryStatus.NO_SPACE) {
            plugin.messages().send(sender, "inventory-full", "kit", kit.name());
            plugin.messages().send(target, "inventory-full", "kit", kit.name());
            return;
        }

        plugin.kits().recordClaim(target, kit);
        plugin.messages().send(sender, "kit-given", "kit", kit.name(), "player", target.getName());
        plugin.messages().send(target, "kit-received", "kit", kit.name());

        if (result.dropped() > 0) {
            plugin.messages().send(sender, "kit-dropped", "kit", kit.name());
            plugin.messages().send(target, "kit-dropped", "kit", kit.name());
        }
    }

    private void gui(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "players-only");
            return;
        }

        if (!player.hasPermission("lwkits.admin") && !player.hasPermission("lwkits.gui")) {
            plugin.messages().send(sender, "no-permission");
            return;
        }

        if (args.length == 1) {
            plugin.kits().openList(player);
            return;
        }

        if (args.length != 2) {
            plugin.messages().send(sender, "usage");
            return;
        }

        Kit kit = plugin.kits().get(args[1]);

        if (kit == null) {
            plugin.messages().send(sender, "kit-missing", "kit", args[1]);
            return;
        }

        plugin.kits().openGui(player, kit);
    }

    private void info(CommandSender sender, String[] args) {
        if (args.length != 2) {
            plugin.messages().send(sender, "usage");
            return;
        }

        Kit kit = plugin.kits().get(args[1]);

        if (kit == null) {
            plugin.messages().send(sender, "kit-missing", "kit", args[1]);
            return;
        }

        if (!sender.hasPermission("lwkits.admin")
                && (!(sender instanceof Player player) || !plugin.kits().canUse(player, kit))) {
            plugin.messages().send(sender, "kit-denied", "kit", kit.name());
            return;
        }

        plugin.messages().send(sender, "info-header", "kit", kit.name());
        plugin.messages().send(sender, "info-permission", "permission", plugin.kits().permissionOf(kit));
        plugin.messages().send(sender, "info-cooldown", "cooldown", kit.cooldownSeconds() <= 0
                ? plugin.messages().raw("info-cooldown-none")
                : TimeFormat.formatSeconds(kit.cooldownSeconds()));
        plugin.messages().send(sender, "info-count", "count", Integer.toString(kit.filledCount()));

        ClaimLogEntry last = plugin.kits().lastClaimForKit(kit);

        if (last == null) {
            plugin.messages().send(sender, "info-last-none");
        } else {
            plugin.messages().send(sender, "info-last",
                    "player", last.playerName(), "time", TimeFormat.formatDate(last.timestamp()));
        }

        if (sender instanceof Player player) {
            long remaining = plugin.kits().cooldownRemaining(player, kit);

            if (remaining > 0) {
                plugin.messages().send(sender, "info-self-cooldown",
                        "time", TimeFormat.formatMillis(remaining));
            }
        }
    }

    private void list(CommandSender sender) {
        if (!admin(sender)) {
            return;
        }

        List<Kit> kits = plugin.kits().all();
        plugin.messages().send(sender, "kit-list-header", "count", Integer.toString(kits.size()));

        if (kits.isEmpty()) {
            plugin.messages().send(sender, "kit-list-empty");
            return;
        }

        for (Kit kit : kits) {
            plugin.messages().send(sender, "kit-list-entry",
                    "kit", kit.name(),
                    "permission", plugin.kits().displayPermission(kit),
                    "count", Integer.toString(kit.filledCount()));
        }
    }

    private void logs(CommandSender sender, String[] args) {
        if (!admin(sender)) {
            return;
        }

        if (args.length < 2 || args.length > 3) {
            plugin.messages().send(sender, "usage-admin");
            return;
        }

        int limit = plugin.settings().logsDefaultLimit;

        if (args.length == 3) {
            try {
                limit = Math.max(1, Math.min(100, Integer.parseInt(args[2])));
            } catch (NumberFormatException exception) {
                plugin.messages().send(sender, "logs-invalid-limit");
                return;
            }
        }

        List<ClaimLogEntry> entries = plugin.kits().logs(args[1], limit);

        if (entries.isEmpty()) {
            plugin.messages().send(sender, "logs-empty", "player", args[1]);
            return;
        }

        plugin.messages().send(sender, "logs-header",
                "player", args[1], "count", Integer.toString(entries.size()));

        for (ClaimLogEntry entry : entries) {
            plugin.messages().send(sender, "logs-entry",
                    "kit", entry.kit(),
                    "time", TimeFormat.formatDate(entry.timestamp()));
        }
    }

    private void edit(CommandSender sender, String[] args) {
        if (!admin(sender)) {
            return;
        }

        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "players-only");
            return;
        }

        if (args.length != 2) {
            plugin.messages().send(sender, "usage-admin");
            return;
        }

        Kit kit = plugin.kits().get(args[1]);

        if (kit == null) {
            plugin.messages().send(sender, "kit-missing", "kit", args[1]);
            return;
        }

        plugin.kits().openEditor(player, kit);
    }

    private void delete(CommandSender sender, String[] args) {
        if (!admin(sender)) {
            return;
        }

        if (args.length != 2) {
            plugin.messages().send(sender, "usage-admin");
            return;
        }

        if (!plugin.kits().delete(args[1])) {
            plugin.messages().send(sender, "kit-missing", "kit", args[1]);
            return;
        }

        plugin.messages().send(sender, "kit-deleted", "kit", args[1]);
    }

    private void reload(CommandSender sender) {
        if (!admin(sender)) {
            return;
        }

        plugin.reloadPlugin();
        plugin.messages().send(sender, "reload", "count", Integer.toString(plugin.kits().size()));
    }

    private void claim(CommandSender sender, String kitName) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "players-only");
            return;
        }

        Kit kit = plugin.kits().get(kitName);

        if (kit == null) {
            plugin.messages().send(sender, "kit-missing", "kit", kitName);
            return;
        }

        plugin.kits().tryClaim(player, kit);
    }

    private boolean admin(CommandSender sender) {
        if (sender.hasPermission("lwkits.admin")) {
            return true;
        }

        plugin.messages().send(sender, "no-permission");
        return false;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            List<String> options = new ArrayList<>(SUBCOMMANDS);

            for (Kit kit : plugin.kits().all()) {
                options.add(kit.name());
            }

            return options.stream()
                    .filter(option -> option.toLowerCase(Locale.ROOT).startsWith(prefix))
                    .toList();
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);

        if (args.length == 2) {
            return switch (sub) {
                case "setinv", "gui", "delete", "edit", "info", "setcooldown", "setperm" -> kitNames(prefix);
                case "give" -> playerNames(prefix);
                case "logs" -> playerNames(prefix);
                default -> List.of();
            };
        }

        if (args.length == 3) {
            return switch (sub) {
                case "give" -> kitNames(prefix);
                case "setperm" -> permissionSuggestions(prefix);
                case "setcooldown" -> List.of("60s", "5m", "2h", "1d", "off");
                default -> List.of();
            };
        }

        return List.of();
    }

    private List<String> kitNames(String prefix) {
        List<String> names = new ArrayList<>();

        for (Kit kit : plugin.kits().all()) {
            if (kit.name().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                names.add(kit.name());
            }
        }

        return names;
    }

    private List<String> permissionSuggestions(String prefix) {
        String base = plugin.settings().permissionPrefix;
        List<String> suggestions = new ArrayList<>();

        for (Kit kit : plugin.kits().all()) {
            String node = base + KitName.normalize(kit.name());

            if (node.toLowerCase(Locale.ROOT).startsWith(prefix)) {
                suggestions.add(node);
            }
        }

        return suggestions;
    }

    private List<String> playerNames(String prefix) {
        List<String> names = new ArrayList<>();

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getName().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                names.add(player.getName());
            }
        }

        return names;
    }
}

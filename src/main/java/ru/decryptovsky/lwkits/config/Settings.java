package ru.decryptovsky.lwkits.config;

import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import ru.decryptovsky.lwkits.LwKits;

import java.util.Locale;

public final class Settings {

    private final LwKits plugin;

    public boolean debug = false;
    public String kitNamePattern = "^[\\p{L}\\p{N}_-]{1,32}$";
    public String permissionPrefix = "lwkits.kit.";
    public String deliveryOverflow = "drop";
    public boolean openGuiAfterGive = false;
    public int guiRows = 6;
    public Material guiFiller = Material.GRAY_STAINED_GLASS_PANE;
    public boolean autoEquipArmor = true;
    public boolean restrictInCombat = true;

    public String storageType = "yaml";
    public String tablePrefix = "lwkits_";
    public String mysqlHost = "127.0.0.1";
    public int mysqlPort = 3306;
    public String mysqlDatabase = "minecraft";
    public String mysqlUser = "root";
    public String mysqlPassword = "";
    public boolean mysqlUseSsl = false;
    public boolean fallbackToYaml = true;
    public int logsDefaultLimit = 10;

    public Settings(LwKits plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        FileConfiguration config = plugin.getConfig();

        debug = config.getBoolean("settings.debug", false);

        String pattern = config.getString("settings.kit-name-pattern", "^[\\p{L}\\p{N}_-]{1,32}$");
        kitNamePattern = pattern == null || pattern.isBlank() ? "^[\\p{L}\\p{N}_-]{1,32}$" : pattern;

        String prefix = config.getString("settings.permission-prefix", "lwkits.kit.");
        permissionPrefix = prefix == null || prefix.isBlank() ? "lwkits.kit." : prefix.trim();

        String overflow = config.getString("settings.delivery.overflow", "drop");
        deliveryOverflow = overflow != null && overflow.equalsIgnoreCase("error") ? "error" : "drop";
        openGuiAfterGive = config.getBoolean("settings.delivery.open-gui-after-give", false);

        guiRows = Math.max(5, Math.min(6, config.getInt("settings.gui.rows", 6)));

        Material filler = Material.matchMaterial(config.getString("settings.gui.filler", "GRAY_STAINED_GLASS_PANE"));
        guiFiller = filler == null ? Material.GRAY_STAINED_GLASS_PANE : filler;
        autoEquipArmor = config.getBoolean("settings.delivery.auto-equip-armor", true);
        restrictInCombat = config.getBoolean("settings.restrictions.combat", true);

        storageType = config.getString("storage.type", "yaml");
        tablePrefix = config.getString("storage.table-prefix", "lwkits_");
        mysqlHost = config.getString("storage.mysql.host", "127.0.0.1");
        mysqlPort = config.getInt("storage.mysql.port", 3306);
        mysqlDatabase = config.getString("storage.mysql.database", "minecraft");
        mysqlUser = config.getString("storage.mysql.user", "root");
        mysqlPassword = config.getString("storage.mysql.password", "");
        mysqlUseSsl = config.getBoolean("storage.mysql.use-ssl", false);
        fallbackToYaml = config.getBoolean("storage.fallback-to-yaml", true);
        logsDefaultLimit = Math.max(1, Math.min(100, config.getInt("settings.logs.default-limit", 10)));
    }

    public boolean dropOverflow() {
        return !"error".equalsIgnoreCase(deliveryOverflow);
    }

    public String normalizedOverflow() {
        return deliveryOverflow.toLowerCase(Locale.ROOT);
    }
}

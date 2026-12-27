package ru.decryptovsky.lwkits.storage;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import ru.decryptovsky.lwkits.core.KitName;
import ru.decryptovsky.lwkits.kit.Kit;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class YamlKitRepository implements KitRepository {

    private static final int MAX_LOG_ENTRIES = 5000;

    private final JavaPlugin plugin;
    private final File kitsFile;
    private final File claimsFile;
    private final YamlConfiguration kitsConfig;
    private final YamlConfiguration claimsConfig;

    public YamlKitRepository(JavaPlugin plugin) {
        this.plugin = plugin;
        this.kitsFile = new File(plugin.getDataFolder(), "kits.yml");
        this.claimsFile = new File(plugin.getDataFolder(), "claims.yml");
        this.kitsConfig = kitsFile.exists() ? YamlConfiguration.loadConfiguration(kitsFile) : new YamlConfiguration();
        this.claimsConfig = claimsFile.exists() ? YamlConfiguration.loadConfiguration(claimsFile) : new YamlConfiguration();
    }

    @Override
    public Map<String, Kit> loadKits() {
        Map<String, Kit> kits = new LinkedHashMap<>();
        ConfigurationSection section = kitsConfig.getConfigurationSection("kits");

        if (section == null) {
            return kits;
        }

        for (String key : section.getKeys(false)) {
            ConfigurationSection kitSection = section.getConfigurationSection(key);

            if (kitSection == null) {
                continue;
            }

            Kit kit = new Kit(kitSection.getString("name", key),
                    kitSection.getString("permission"),
                    kitSection.getLong("cooldown", 0L));
            KitCodec.decodeYaml(kit, kitSection.getList("items"));
            kits.put(KitName.key(kit.name()), kit);
        }

        return kits;
    }

    @Override
    public void saveKit(Kit kit) {
        String base = "kits." + kit.name();
        kitsConfig.set(base + ".name", kit.name());
        kitsConfig.set(base + ".permission", kit.permission());
        kitsConfig.set(base + ".cooldown", kit.cooldownSeconds());
        kitsConfig.set(base + ".items", KitCodec.encodeYaml(kit));
        save(kitsConfig, kitsFile, "kits.yml");
    }

    @Override
    public void deleteKit(String name) {
        kitsConfig.set("kits." + name, null);
        save(kitsConfig, kitsFile, "kits.yml");
    }

    @Override
    public long lastClaim(UUID player, String kit) {
        return claimsConfig.getLong("claims." + player + "." + KitName.key(kit), 0L);
    }

    @Override
    public void recordClaim(UUID player, String playerName, String kit, long timestamp) {
        claimsConfig.set("claims." + player + "." + KitName.key(kit), timestamp);
        List<Map<?, ?>> logs = new ArrayList<>(claimsConfig.getMapList("logs"));
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("player", player.toString());
        entry.put("name", playerName);
        entry.put("kit", kit);
        entry.put("at", timestamp);
        logs.add(entry);

        if (logs.size() > MAX_LOG_ENTRIES) {
            logs = new ArrayList<>(logs.subList(logs.size() - MAX_LOG_ENTRIES, logs.size()));
        }

        claimsConfig.set("logs", logs);
        save(claimsConfig, claimsFile, "claims.yml");
    }

    @Override
    public List<ClaimLogEntry> logsByName(String playerName, int limit) {
        String search = playerName == null ? "" : playerName.toLowerCase(Locale.ROOT);
        List<ClaimLogEntry> result = new ArrayList<>();

        for (Map<?, ?> raw : claimsConfig.getMapList("logs")) {
            String name = String.valueOf(raw.get("name"));

            if (!name.toLowerCase(Locale.ROOT).equals(search)) {
                continue;
            }

            result.add(entry(raw));
        }

        result.sort(Comparator.comparingLong(ClaimLogEntry::timestamp).reversed());

        if (result.size() > limit) {
            result = new ArrayList<>(result.subList(0, limit));
        }

        return result;
    }

    @Override
    public ClaimLogEntry lastClaimForKit(String kit) {
        String key = KitName.key(kit);
        ClaimLogEntry latest = null;

        for (Map<?, ?> raw : claimsConfig.getMapList("logs")) {
            if (!KitName.key(String.valueOf(raw.get("kit"))).equals(key)) {
                continue;
            }

            ClaimLogEntry entry = entry(raw);

            if (latest == null || entry.timestamp() > latest.timestamp()) {
                latest = entry;
            }
        }

        return latest;
    }

    @Override
    public String type() {
        return "yaml";
    }

    @Override
    public void close() {
        save(kitsConfig, kitsFile, "kits.yml");
        save(claimsConfig, claimsFile, "claims.yml");
    }

    public LinkedHashSet<String> knownPlayers() {
        LinkedHashSet<String> names = new LinkedHashSet<>();

        for (Map<?, ?> raw : claimsConfig.getMapList("logs")) {
            Object name = raw.get("name");

            if (name != null) {
                names.add(String.valueOf(name));
            }
        }

        return names;
    }

    private ClaimLogEntry entry(Map<?, ?> raw) {
        UUID player;

        try {
            player = UUID.fromString(String.valueOf(raw.get("player")));
        } catch (Exception exception) {
            player = new UUID(0L, 0L);
        }

        long timestamp;

        try {
            timestamp = Long.parseLong(String.valueOf(raw.get("at")));
        } catch (NumberFormatException exception) {
            timestamp = 0L;
        }

        return new ClaimLogEntry(player, String.valueOf(raw.get("name")),
                String.valueOf(raw.get("kit")), timestamp);
    }

    private void save(YamlConfiguration config, File file, String fileName) {
        try {
            if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs()) {
                plugin.getLogger().warning("Не удалось создать папку плагина");
            }

            config.save(file);
        } catch (IOException exception) {
            plugin.getLogger().severe("Не удалось сохранить " + fileName + ": " + exception.getMessage());
        }
    }
}

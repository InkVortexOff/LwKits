package ru.decryptovsky.lwkits.kit;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class KitStorage {

    private final JavaPlugin plugin;
    private final File file;
    private YamlConfiguration config;
    private Map<String, Kit> kits = new LinkedHashMap<>();

    public KitStorage(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "kits.yml");
    }

    public void load() {
        if (!file.exists()) {
            config = new YamlConfiguration();
            kits = new LinkedHashMap<>();
            return;
        }

        config = YamlConfiguration.loadConfiguration(file);
        Map<String, Kit> loaded = new LinkedHashMap<>();
        ConfigurationSection section = config.getConfigurationSection("kits");

        if (section != null) {
            for (String key : section.getKeys(false)) {
                ConfigurationSection kitSection = section.getConfigurationSection(key);

                if (kitSection == null) {
                    continue;
                }

                String permission = kitSection.getString("permission");
                Kit kit = new Kit(kitSection.getString("name", key), permission);
                List<?> rawItems = kitSection.getList("items");

                if (rawItems != null) {
                    for (int index = 0; index < Kit.LAYOUT_SIZE && index < rawItems.size(); index++) {
                        Object raw = rawItems.get(index);

                        if (!(raw instanceof String encoded) || encoded.isBlank()) {
                            continue;
                        }

                        try {
                            ItemStack stack = ItemStack.deserializeBytes(Base64.getDecoder().decode(encoded));
                            kit.item(index, stack);
                        } catch (Exception exception) {
                            plugin.getLogger().warning("Не удалось прочитать предмет кита " + key
                                    + " в слоте " + index + ": " + exception.getMessage());
                        }
                    }
                }

                loaded.put(key.toLowerCase(java.util.Locale.ROOT), kit);
            }
        }

        kits = loaded;
    }

    public void save() {
        if (config == null) {
            config = new YamlConfiguration();
        }

        config.set("kits", null);

        for (Kit kit : kits.values()) {
            String base = "kits." + kit.name();
            config.set(base + ".name", kit.name());

            if (kit.permission() != null && !kit.permission().isBlank()) {
                config.set(base + ".permission", kit.permission());
            }

            List<Object> encoded = new ArrayList<>(Kit.LAYOUT_SIZE);

            for (int index = 0; index < Kit.LAYOUT_SIZE; index++) {
                ItemStack stack = kit.item(index);

                if (stack == null) {
                    encoded.add(null);
                } else {
                    encoded.add(Base64.getEncoder().encodeToString(stack.serializeAsBytes()));
                }
            }

            config.set(base + ".items", encoded);
        }

        try {
            if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs()) {
                plugin.getLogger().warning("Не удалось создать папку плагина");
            }

            config.save(file);
        } catch (IOException exception) {
            plugin.getLogger().severe("Не удалось сохранить kits.yml: " + exception.getMessage());
        }
    }

    public Map<String, Kit> kits() {
        return kits;
    }

    public void kits(Map<String, Kit> kits) {
        this.kits = kits;
    }
}

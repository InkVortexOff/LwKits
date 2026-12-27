package ru.decryptovsky.lwkits;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import ru.decryptovsky.lwkits.command.KitCommand;
import ru.decryptovsky.lwkits.config.Messages;
import ru.decryptovsky.lwkits.config.Settings;
import ru.decryptovsky.lwkits.kit.KitService;
import ru.decryptovsky.lwkits.listener.KitGuiListener;
import ru.decryptovsky.lwkits.util.Text;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

public final class LwKits extends JavaPlugin {

    private static final String GRADIENT_FROM = "#38BDF8";
    private static final String GRADIENT_TO = "#818CF8";

    private static final List<String> BANNER = List.of(
            "█     █   █ █   █ █████ █████  ████",
            "█     █   █ █  █    █     █   █    ",
            "█     █ █ █ ███     █     █    ███ ",
            "█     ██ ██ █  █    █     █       █",
            "█████ █   █ █   █ █████   █   ████ "
    );

    private static final String SHUTDOWN_MESSAGE =
            "<gray>⎰ <gradient:#38BDF8:#818CF8><bold>LwKits</bold></gradient> <gray>⎱</gray> <red>● Плагин успешно деактивирован!</red>";

    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    private Settings settings;
    private Messages messages;
    private KitService kits;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        migrateConfig();

        settings = new Settings(this);
        settings.reload();
        messages = new Messages(this);

        kits = new KitService(this);

        try {
            kits.load();
        } catch (Exception exception) {
            getLogger().severe("Не удалось загрузить хранилище китов: " + exception.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        register("kit", new KitCommand(this));
        getServer().getPluginManager().registerEvents(new KitGuiListener(this), this);

        printStartup();
    }

    @Override
    public void onDisable() {
        if (kits != null) {
            kits.shutdown();
        }

        getServer().getConsoleSender().sendMessage(miniMessage.deserialize(SHUTDOWN_MESSAGE));
    }

    public void reloadPlugin() {
        reloadConfig();
        settings.reload();

        try {
            kits.load();
        } catch (Exception exception) {
            getLogger().severe("Не удалось перезагрузить хранилище китов: " + exception.getMessage());
        }
    }

    public void debug(String message) {
        if (!settings.debug) {
            return;
        }

        getServer().getConsoleSender().sendMessage("[LwKits][Debug] " + message);
    }

    private void register(String name, CommandExecutor executor) {
        PluginCommand command = getCommand(name);

        if (command == null) {
            getLogger().severe("Команда /" + name + " не зарегистрирована в plugin.yml");
            return;
        }

        command.setExecutor(executor);

        if (executor instanceof TabExecutor tabExecutor) {
            command.setTabCompleter(tabExecutor);
        }
    }

    private void migrateConfig() {
        try (InputStream stream = getResource("config.yml")) {
            if (stream == null) {
                return;
            }

            YamlConfiguration defaults = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(stream, StandardCharsets.UTF_8));

            boolean changed = false;

            for (String key : defaults.getKeys(true)) {
                if (defaults.isConfigurationSection(key) || getConfig().isSet(key)) {
                    continue;
                }

                getConfig().set(key, defaults.get(key));
                changed = true;
            }

            if (changed) {
                saveConfig();
            }
        } catch (IOException exception) {
            getLogger().warning("Не удалось дополнить config.yml новыми ключами: " + exception.getMessage());
        }
    }

    private void printStartup() {
        for (String line : BANNER) {
            getServer().getConsoleSender().sendMessage(
                    Text.parse(Text.gradient(GRADIENT_FROM, GRADIENT_TO, line)));
        }

        getServer().getConsoleSender().sendMessage(miniMessage.deserialize(""));
        getServer().getConsoleSender().sendMessage(miniMessage.deserialize(
                info("<green>● Плагин был успешно активирован!</green>")));
        getServer().getConsoleSender().sendMessage(miniMessage.deserialize(
                info("<aqua>● Разработчик: decryptovsky</aqua>")));
        getServer().getConsoleSender().sendMessage(miniMessage.deserialize(
                info("<yellow>● Версия плагина: " + getPluginMeta().getVersion() + "</yellow>")));
        getServer().getConsoleSender().sendMessage(miniMessage.deserialize(
                info("<light_purple>● Загружено китов: <white>" + kits.size() + "</white></light_purple>")));
        getServer().getConsoleSender().sendMessage(miniMessage.deserialize(
                info("<light_purple>● Права китов: <white>" + settings.permissionPrefix
                        + "*</white>, выдача при нехватке места: <white>" + settings.normalizedOverflow()
                        + "</white></light_purple>")));
        getServer().getConsoleSender().sendMessage(miniMessage.deserialize(
                info("<light_purple>● GUI: <white>" + settings.guiRows + " строк</white>"
                        + "</light_purple>")));
        getServer().getConsoleSender().sendMessage(miniMessage.deserialize(
                info("<light_purple>● Хранилище: <white>" + kits.storageType()
                        + "</white>, боевой режим: "
                        + (kits.combatHookAvailable() ? "<green>учёт LwAntiRelog" : "<gray>без LwAntiRelog")
                        + "</light_purple>")));

        getLogger().info("Запуск плагина...");
        getLogger().info("Киты активны");
    }

    private String info(String text) {
        return "<gray>⎰ <gradient:" + GRADIENT_FROM + ":" + GRADIENT_TO
                + "><bold>LwKits</bold></gradient> <gray>⎱</gray> " + text;
    }

    public Settings settings() {
        return settings;
    }

    public Messages messages() {
        return messages;
    }

    public KitService kits() {
        return kits;
    }
}

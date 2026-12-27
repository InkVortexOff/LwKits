package ru.decryptovsky.lwkits.config;

import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import ru.decryptovsky.lwkits.LwKits;
import ru.decryptovsky.lwkits.util.Text;

public final class Messages {

    private final LwKits plugin;

    public Messages(LwKits plugin) {
        this.plugin = plugin;
    }

    private FileConfiguration config() {
        return plugin.getConfig();
    }

    public String raw(String path) {
        String value = config().getString("messages." + path);
        return value == null ? "<red>Отсутствует сообщение: " + path : value;
    }

    public Component prefix() {
        return Text.parse(raw("prefix"));
    }

    public Component prefixed(String path, String... placeholders) {
        return prefix().append(Text.parse(fill(raw(path), placeholders)));
    }

    public void send(CommandSender sender, String path, String... placeholders) {
        sender.sendMessage(prefixed(path, placeholders));
    }

    public static String fill(String text, String... placeholders) {
        if (text == null) {
            return "";
        }

        for (int index = 0; index + 1 < placeholders.length; index += 2) {
            String value = placeholders[index + 1];
            text = text.replace("%" + placeholders[index] + "%", value == null ? "" : value);
        }

        return text;
    }
}

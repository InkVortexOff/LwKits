package ru.decryptovsky.lwkits.storage;

import ru.decryptovsky.lwkits.LwKits;
import ru.decryptovsky.lwkits.config.Settings;

public final class RepositoryFactory {

    private RepositoryFactory() {
    }

    public static KitRepository create(LwKits plugin) {
        Settings settings = plugin.settings();

        if ("mysql".equalsIgnoreCase(settings.storageType)) {
            MysqlKitRepository repository = new MysqlKitRepository(plugin,
                    settings.tablePrefix,
                    settings.mysqlHost,
                    settings.mysqlPort,
                    settings.mysqlDatabase,
                    settings.mysqlUser,
                    settings.mysqlPassword,
                    settings.mysqlUseSsl);

            try {
                repository.init();
                plugin.getLogger().info("Хранилище китов: MySQL (" + settings.mysqlHost
                        + ":" + settings.mysqlPort + "/" + settings.mysqlDatabase + ")");
                return repository;
            } catch (Exception exception) {
                plugin.getLogger().severe("MySQL недоступен: " + exception.getMessage());

                if (!settings.fallbackToYaml) {
                    throw new IllegalStateException("MySQL недоступен, fallback отключён", exception);
                }

                plugin.getLogger().warning("Переключаюсь на YAML-хранилище");
            }
        }

        plugin.getLogger().info("Хранилище китов: YAML");
        return new YamlKitRepository(plugin);
    }
}

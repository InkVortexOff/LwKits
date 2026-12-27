package ru.decryptovsky.lwkits.storage;

import org.bukkit.plugin.java.JavaPlugin;
import ru.decryptovsky.lwkits.core.KitName;
import ru.decryptovsky.lwkits.kit.Kit;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class MysqlKitRepository implements KitRepository {

    private final JavaPlugin plugin;
    private final String tablePrefix;
    private final String url;
    private final String user;
    private final String password;
    private final String serverName;

    public MysqlKitRepository(JavaPlugin plugin, String tablePrefix, String host, int port,
                              String database, String user, String password, boolean useSsl) {
        this.plugin = plugin;
        this.tablePrefix = sanitizePrefix(tablePrefix);
        this.user = user;
        this.password = password;
        this.serverName = plugin.getServer().getName();

        String params = "?useUnicode=true&characterEncoding=UTF-8&useSSL=" + useSsl
                + "&allowPublicKeyRetrieval=true&serverTimezone=UTC&autoReconnect=true";
        this.url = "jdbc:mysql://" + host + ":" + port + "/" + database + params;
    }

    public void init() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException exception) {
            throw new SQLException("Драйвер MySQL не найден", exception);
        }

        try (Connection connection = open(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + tablePrefix + "kits ("
                    + "name VARCHAR(64) NOT NULL PRIMARY KEY,"
                    + "permission VARCHAR(128) NULL,"
                    + "cooldown BIGINT NOT NULL DEFAULT 0,"
                    + "items LONGTEXT NOT NULL"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

            statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + tablePrefix + "claims ("
                    + "player_uuid CHAR(36) NOT NULL,"
                    + "kit VARCHAR(64) NOT NULL,"
                    + "last_claim BIGINT NOT NULL,"
                    + "claims INT NOT NULL DEFAULT 1,"
                    + "PRIMARY KEY (player_uuid, kit)"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");

            statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + tablePrefix + "logs ("
                    + "id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,"
                    + "player_uuid CHAR(36) NOT NULL,"
                    + "player_name VARCHAR(32) NOT NULL,"
                    + "kit VARCHAR(64) NOT NULL,"
                    + "claimed_at BIGINT NOT NULL,"
                    + "server_name VARCHAR(64) NOT NULL,"
                    + "INDEX idx_logs_name (player_name),"
                    + "INDEX idx_logs_kit (kit)"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        }
    }

    @Override
    public Map<String, Kit> loadKits() {
        Map<String, Kit> kits = new LinkedHashMap<>();

        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT name, permission, cooldown, items FROM " + tablePrefix + "kits");
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                Kit kit = new Kit(result.getString("name"), result.getString("permission"),
                        result.getLong("cooldown"));
                KitCodec.decodeText(kit, result.getString("items"));
                kits.put(KitName.key(kit.name()), kit);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не удалось загрузить киты из MySQL", exception);
        }

        return kits;
    }

    @Override
    public void saveKit(Kit kit) {
        String sql = "INSERT INTO " + tablePrefix + "kits (name, permission, cooldown, items)"
                + " VALUES (?, ?, ?, ?) ON DUPLICATE KEY UPDATE permission = VALUES(permission),"
                + " cooldown = VALUES(cooldown), items = VALUES(items)";

        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, kit.name());
            statement.setString(2, kit.permission());
            statement.setLong(3, kit.cooldownSeconds());
            statement.setString(4, KitCodec.encodeText(kit));
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("Не удалось сохранить кит " + kit.name(), exception);
        }
    }

    @Override
    public void deleteKit(String name) {
        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(
                     "DELETE FROM " + tablePrefix + "kits WHERE name = ?")) {
            statement.setString(1, name);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new IllegalStateException("Не удалось удалить кит " + name, exception);
        }
    }

    @Override
    public long lastClaim(UUID player, String kit) {
        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT last_claim FROM " + tablePrefix + "claims WHERE player_uuid = ? AND kit = ?")) {
            statement.setString(1, player.toString());
            statement.setString(2, kit);

            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getLong(1) : 0L;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не удалось прочитать кулдаун", exception);
        }
    }

    @Override
    public void recordClaim(UUID player, String playerName, String kit, long timestamp) {
        String claimSql = "INSERT INTO " + tablePrefix + "claims (player_uuid, kit, last_claim, claims)"
                + " VALUES (?, ?, ?, 1) ON DUPLICATE KEY UPDATE last_claim = VALUES(last_claim),"
                + " claims = claims + 1";
        String logSql = "INSERT INTO " + tablePrefix + "logs"
                + " (player_uuid, player_name, kit, claimed_at, server_name) VALUES (?, ?, ?, ?, ?)";

        try (Connection connection = open()) {
            boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);

            try (PreparedStatement claim = connection.prepareStatement(claimSql);
                 PreparedStatement log = connection.prepareStatement(logSql)) {
                claim.setString(1, player.toString());
                claim.setString(2, kit);
                claim.setLong(3, timestamp);
                claim.executeUpdate();

                log.setString(1, player.toString());
                log.setString(2, playerName);
                log.setString(3, kit);
                log.setLong(4, timestamp);
                log.setString(5, serverName);
                log.executeUpdate();

                connection.commit();
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не удалось записать выдачу кита", exception);
        }
    }

    @Override
    public List<ClaimLogEntry> logsByName(String playerName, int limit) {
        List<ClaimLogEntry> logs = new ArrayList<>();
        String sql = "SELECT player_uuid, player_name, kit, claimed_at FROM " + tablePrefix + "logs"
                + " WHERE player_name = ? ORDER BY claimed_at DESC LIMIT ?";

        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, playerName);
            statement.setInt(2, Math.max(1, limit));

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    logs.add(new ClaimLogEntry(UUID.fromString(result.getString("player_uuid")),
                            result.getString("player_name"),
                            result.getString("kit"),
                            result.getLong("claimed_at")));
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не удалось прочитать лог выдач", exception);
        }

        return logs;
    }

    @Override
    public ClaimLogEntry lastClaimForKit(String kit) {
        String sql = "SELECT player_uuid, player_name, kit, claimed_at FROM " + tablePrefix + "logs"
                + " WHERE kit = ? ORDER BY claimed_at DESC LIMIT 1";

        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, kit);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return new ClaimLogEntry(UUID.fromString(result.getString("player_uuid")),
                            result.getString("player_name"),
                            result.getString("kit"),
                            result.getLong("claimed_at"));
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не удалось прочитать последнюю выдачу", exception);
        }

        return null;
    }

    @Override
    public String type() {
        return "mysql";
    }

    @Override
    public void close() {
    }

    public boolean ping() {
        try (Connection connection = open()) {
            return connection.isValid(3);
        } catch (SQLException exception) {
            return false;
        }
    }

    private Connection open() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    private static String sanitizePrefix(String prefix) {
        if (prefix == null || prefix.isBlank()) {
            return "lwkits_";
        }

        String cleaned = prefix.replaceAll("[^A-Za-z0-9_]", "");

        if (cleaned.isEmpty()) {
            return "lwkits_";
        }

        if (!cleaned.endsWith("_")) {
            cleaned = cleaned + "_";
        }

        return cleaned;
    }
}

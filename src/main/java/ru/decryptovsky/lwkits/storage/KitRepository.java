package ru.decryptovsky.lwkits.storage;

import ru.decryptovsky.lwkits.kit.Kit;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface KitRepository extends AutoCloseable {

    Map<String, Kit> loadKits();

    void saveKit(Kit kit);

    void deleteKit(String name);

    long lastClaim(UUID player, String kit);

    void recordClaim(UUID player, String playerName, String kit, long timestamp);

    List<ClaimLogEntry> logsByName(String playerName, int limit);

    ClaimLogEntry lastClaimForKit(String kit);

    String type();

    @Override
    void close();
}

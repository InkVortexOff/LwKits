package ru.decryptovsky.lwkits.storage;

import java.util.UUID;

public record ClaimLogEntry(UUID player, String playerName, String kit, long timestamp) {
}

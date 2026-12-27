package ru.decryptovsky.lwkits.hook;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import ru.decryptovsky.lwantirelog.api.CombatStatus;

public final class CombatHook {

    private Bridge bridge;

    public void load() {
        bridge = null;

        if (Bukkit.getPluginManager().getPlugin("LwAntiRelog") == null) {
            return;
        }

        try {
            bridge = new Bridge();
        } catch (Throwable throwable) {
            bridge = null;
        }
    }

    public boolean available() {
        return bridge != null && bridge.status != null;
    }

    public boolean inCombat(Player player) {
        return bridge != null && bridge.inCombat(player);
    }

    private static final class Bridge {

        private final CombatStatus status;

        private Bridge() {
            RegisteredServiceProvider<CombatStatus> registration =
                    Bukkit.getServicesManager().getRegistration(CombatStatus.class);
            this.status = registration == null ? null : registration.getProvider();
        }

        private boolean inCombat(Player player) {
            return status != null && status.isTagged(player);
        }
    }
}

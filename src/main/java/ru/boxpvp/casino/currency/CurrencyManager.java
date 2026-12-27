package ru.boxpvp.casino.currency;

import org.black_ixx.playerpoints.PlayerPoints;
import org.black_ixx.playerpoints.PlayerPointsAPI;
import org.bukkit.Bukkit;

import java.util.UUID;

public class CurrencyManager {

    private PlayerPointsAPI ppAPI;

    public boolean setup() {
        if (Bukkit.getPluginManager().isPluginEnabled("PlayerPoints")) {
            this.ppAPI = PlayerPoints.getInstance().getAPI();
            return true;
        }
        return false;
    }

    public int getBalance(UUID uuid) {
        return ppAPI.look(uuid);
    }

    public boolean has(UUID uuid, int amount) {
        return amount > 0 && ppAPI.look(uuid) >= amount;
    }

    public boolean take(UUID uuid, int amount) {
        if (!has(uuid, amount)) return false;
        return ppAPI.take(uuid, amount);
    }

    public void give(UUID uuid, int amount) {
        if (amount > 0) {
            ppAPI.give(uuid, amount);
        }
    }
}

package ru.boxpvp.casino.listeners;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import ru.boxpvp.casino.BoxCasinoPlugin;
import ru.boxpvp.casino.gui.CasinoMenuHolder;

public class CasinoListener implements Listener {

    private final BoxCasinoPlugin plugin;

    public CasinoListener(BoxCasinoPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (event.getInventory().getHolder() instanceof CasinoMenuHolder holder) {
            holder.handleClick(event);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof CasinoMenuHolder holder) {
            holder.handleClose(event);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.getCoinflipManager().refundLobby(event.getPlayer().getUniqueId());
    }
}

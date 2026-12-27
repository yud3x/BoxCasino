package ru.boxpvp.casino.games;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import ru.boxpvp.casino.BoxCasinoPlugin;
import ru.boxpvp.casino.gui.CasinoMenuHolder;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class CoinflipManager {

    private final BoxCasinoPlugin plugin;
    private final Map<UUID, Integer> lobbies = new LinkedHashMap<>();

    public CoinflipManager(BoxCasinoPlugin plugin) {
        this.plugin = plugin;
    }

    public int getLobbyCount() {
        return lobbies.size();
    }

    public void createLobby(Player player, int bet) {
        if (lobbies.containsKey(player.getUniqueId())) {
            player.sendMessage(plugin.parse("<red>У вас уже есть активная комната Coinflip!"));
            return;
        }
        if (bet < 10) {
            player.sendMessage(plugin.parse("<red>Минимальная ставка — 10 Points."));
            return;
        }
        if (!plugin.getCurrency().take(player.getUniqueId(), bet)) {
            player.sendMessage(plugin.parse("<red>Недостаточно Points!"));
            return;
        }
        lobbies.put(player.getUniqueId(), bet);
        Bukkit.broadcast(plugin.parse("<gradient:#38BDF8:#3B82F6>[Coinflip]</gradient> <white>" + player.getName()
                + " <gray>создал игру на <gold>" + bet + " Points! <yellow>/casino"));
    }

    public void refundLobby(UUID uuid) {
        Integer bet = lobbies.remove(uuid);
        if (bet != null) {
            plugin.getCurrency().give(uuid, bet);
        }
    }

    public void refundAllLobbies() {
        new ArrayList<>(lobbies.keySet()).forEach(this::refundLobby);
    }

    public void openLobbyGUI(Player viewer, int defaultBet) {
        new CoinflipLobbyGUI(viewer, defaultBet).open();
    }

    private void startMatch(Player creator, Player challenger, int bet) {
        boolean creatorWins = ThreadLocalRandom.current().nextBoolean();
        Player winner = creatorWins ? creator : challenger;
        Player loser = creatorWins ? challenger : creator;
        int prize = (int) Math.floor(bet * 2 * 0.95); // 5% комиссия сервера

        // Анимация в чате и звуках (2 секунды)
        for (int i = 0; i < 4; i++) {
            int tick = i * 10;
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                creator.playSound(creator.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1.2f);
                challenger.playSound(challenger.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1.2f);
            }, tick);
        }

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            plugin.getCurrency().give(winner.getUniqueId(), prize);
            winner.playSound(winner.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
            loser.playSound(loser.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 0.8f);

            Bukkit.broadcast(plugin.parse("<gradient:#38BDF8:#3B82F6>[Coinflip]</gradient> <green><bold>"
                    + winner.getName() + "</bold> <gray>обыграл <red>" + loser.getName()
                    + " <gray>и забрал <gold>" + prize + " Points!"));
        }, 40L);
    }

    private class CoinflipLobbyGUI extends CasinoMenuHolder {
        private final Player viewer;
        private final int defaultBet;
        private final Map<Integer, UUID> slotToOwner = new HashMap<>();

        CoinflipLobbyGUI(Player viewer, int defaultBet) {
            this.viewer = viewer;
            this.defaultBet = defaultBet;
            this.inventory = Bukkit.createInventory(this, 36,
                    plugin.parse("<gradient:#38BDF8:#3B82F6><bold>🪙 PvP Coinflip Лобби</bold></gradient>"));
            render();
        }

        void open() {
            viewer.openInventory(inventory);
        }

        void render() {
            inventory.clear();
            slotToOwner.clear();

            int slot = 0;
            for (Map.Entry<UUID, Integer> entry : lobbies.entrySet()) {
                if (slot >= 27) break;
                Player owner = Bukkit.getPlayer(entry.getKey());
                if (owner == null) continue;

                ItemStack head = new ItemStack(Material.PLAYER_HEAD);
                SkullMeta meta = (SkullMeta) head.getItemMeta();
                meta.setOwningPlayer(owner);
                meta.displayName(plugin.parse("<aqua><bold>" + owner.getName()));
                meta.lore(List.of(
                        plugin.parse("<gray>Ставка: <gold>" + entry.getValue() + " Points"),
                        plugin.parse(owner.equals(viewer) ? "<red>▶ Нажми, чтобы отменить" : "<green>▶ Нажми, чтобы принять бой")
                ));
                head.setItemMeta(meta);
                inventory.setItem(slot, head);
                slotToOwner.put(slot, entry.getKey());
                slot++;
            }

            ItemStack createBtn = new ItemStack(Material.EMERALD);
            var meta = createBtn.getItemMeta();
            meta.displayName(plugin.parse("<green><bold>+ Создать игру на " + defaultBet + " Points"));
            createBtn.setItemMeta(meta);
            inventory.setItem(31, createBtn);
        }

        @Override
        public void handleClick(InventoryClickEvent event) {
            event.setCancelled(true);
            int slot = event.getRawSlot();

            if (slot == 31) {
                createLobby(viewer, defaultBet);
                render();
                return;
            }

            UUID ownerId = slotToOwner.get(slot);
            if (ownerId == null) return;

            if (ownerId.equals(viewer.getUniqueId())) {
                refundLobby(ownerId);
                viewer.sendMessage(plugin.parse("<yellow>Комната Coinflip отменена, ставка возвращена."));
                render();
                return;
            }

            Integer bet = lobbies.get(ownerId);
            Player owner = Bukkit.getPlayer(ownerId);
            if (bet == null || owner == null) {
                render();
                return;
            }

            if (!plugin.getCurrency().take(viewer.getUniqueId(), bet)) {
                viewer.sendMessage(plugin.parse("<red>Недостаточно Points для принятия игры!"));
                return;
            }

            lobbies.remove(ownerId);
            viewer.closeInventory();
            startMatch(owner, viewer, bet);
        }
    }
}

package ru.boxpvp.casino.games;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import ru.boxpvp.casino.BoxCasinoPlugin;
import ru.boxpvp.casino.gui.CasinoMenuHolder;

import java.util.*;

public class MinesGame extends CasinoMenuHolder {

    private final BoxCasinoPlugin plugin;
    private final Player player;
    private final int bet;
    private final int minesCount;
    private final Set<Integer> mineSlots = new HashSet<>();
    private final Set<Integer> openedSlots = new HashSet<>();
    private boolean finished = false;

    // Слоты поля 5x5 (колонки 1..5, ряды 0..4)
    private static final List<Integer> GRID_SLOTS = List.of(
            1, 2, 3, 4, 5,
            10, 11, 12, 13, 14,
            19, 20, 21, 22, 23,
            28, 29, 30, 31, 32,
            37, 38, 39, 40, 41
    );

    public MinesGame(BoxCasinoPlugin plugin, Player player, int bet, int minesCount) {
        this.plugin = plugin;
        this.player = player;
        this.bet = bet;
        this.minesCount = minesCount;
        this.inventory = Bukkit.createInventory(this, 45,
                plugin.parse("<gradient:#EF4444:#F97316><bold>💣 BoxMines | Ставка: " + bet + "</bold></gradient>"));
        generateMines();
        render();
    }

    private void generateMines() {
        List<Integer> shuffled = new ArrayList<>(GRID_SLOTS);
        Collections.shuffle(shuffled);
        for (int i = 0; i < minesCount; i++) {
            mineSlots.add(shuffled.get(i));
        }
    }

    public void open() {
        player.openInventory(inventory);
    }

    private double getCurrentMultiplier() {
        if (openedSlots.isEmpty()) return 1.0;
        double survivalProb = 1.0;
        int total = GRID_SLOTS.size();
        for (int i = 0; i < openedSlots.size(); i++) {
            survivalProb *= (double) (total - minesCount - i) / (total - i);
        }
        return Math.round((0.95 / survivalProb) * 100.0) / 100.0;
    }

    private void render() {
        ItemStack bg = makeItem(Material.BLACK_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < 45; i++) inventory.setItem(i, bg);

        for (int slot : GRID_SLOTS) {
            if (openedSlots.contains(slot)) {
                inventory.setItem(slot, makeItem(Material.DIAMOND, "<aqua><bold>💎 Безопасно!", List.of()));
            } else if (finished && mineSlots.contains(slot)) {
                inventory.setItem(slot, makeItem(Material.TNT, "<red><bold>💣 МИНА!", List.of()));
            } else {
                inventory.setItem(slot, makeItem(Material.GRAY_STAINED_GLASS_PANE,
                        "<yellow>Нажми, чтобы открыть", List.of("<gray>Шанс мины: <red>" + minesCount + "/25")));
            }
        }

        double mult = getCurrentMultiplier();
        int payout = (int) Math.floor(bet * mult);

        if (!finished) {
            inventory.setItem(16, makeItem(Material.EMERALD_BLOCK,
                    "<green><bold>💰 ЗАБРАТЬ: " + payout + " Points</bold></green>",
                    List.of("<gray>Текущий множитель: <gold>x" + mult,
                            openedSlots.isEmpty() ? "<gray>Откройте хотя бы 1 ячейку" : "<green>▶ Нажмите для кэшаута")));
        }
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (finished) return;

        int slot = event.getRawSlot();
        if (slot == 16 && !openedSlots.isEmpty()) {
            cashOut();
            return;
        }

        if (!GRID_SLOTS.contains(slot) || openedSlots.contains(slot)) return;

        if (mineSlots.contains(slot)) {
            finished = true;
            player.playSound(player.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 1f, 0.9f);
            player.sendMessage(plugin.parse("<red><bold>💥 БУМ!</bold> Вы подорвались на мине и потеряли <gold>" + bet + " Points."));
            render();
        } else {
            openedSlots.add(slot);
            float pitch = Math.min(2.0f, 0.8f + (openedSlots.size() * 0.1f));
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1f, pitch);
            if (openedSlots.size() == GRID_SLOTS.size() - minesCount) {
                cashOut();
            } else {
                render();
            }
        }
    }

    private void cashOut() {
        finished = true;
        double mult = getCurrentMultiplier();
        int win = (int) Math.floor(bet * mult);
        plugin.getCurrency().give(player.getUniqueId(), win);
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1.1f);
        player.sendMessage(plugin.parse("<green><bold>✔ ПОБЕДА!</bold> Вы забрали <gold>" + win + " Points <gray>(x" + mult + ")"));

        if (mult >= 5.0) {
            Bukkit.broadcast(plugin.parse("<gradient:#FFD700:#FF8C00>[BoxCasino]</gradient> <white>" + player.getName()
                    + " <gray>сорвал куш в BoxMines: <gold><bold>" + win + " Points</bold> <yellow>(x" + mult + ")!"));
        }
        render();
    }

    @Override
    public void handleClose(InventoryCloseEvent event) {
        if (!finished) {
            if (openedSlots.isEmpty()) {
                plugin.getCurrency().give(player.getUniqueId(), bet);
                player.sendMessage(plugin.parse("<yellow>Игра закрыта до первого хода. Ставка возвращена."));
            } else {
                cashOut();
            }
        }
    }

    private ItemStack makeItem(Material mat, String name, List<String> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(plugin.parse(name));
        meta.lore(lore.stream().map(plugin::parse).toList());
        item.setItemMeta(meta);
        return item;
    }
}

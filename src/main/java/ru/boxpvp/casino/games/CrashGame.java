package ru.boxpvp.casino.games;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;
import ru.boxpvp.casino.BoxCasinoPlugin;
import ru.boxpvp.casino.gui.CasinoMenuHolder;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class CrashGame extends CasinoMenuHolder {

    private final BoxCasinoPlugin plugin;
    private final Player player;
    private final int bet;
    private final double crashPoint;
    private double currentMultiplier = 1.00;
    private boolean finished = false;
    private BukkitTask task;

    public CrashGame(BoxCasinoPlugin plugin, Player player, int bet) {
        this.plugin = plugin;
        this.player = player;
        this.bet = bet;
        this.crashPoint = generateCrashPoint();
        this.inventory = Bukkit.createInventory(this, 27,
                plugin.parse("<gradient:#A855F7:#EC4899><bold>🚀 TNT Crash | Ставка: " + bet + "</bold></gradient>"));
    }

    private double generateCrashPoint() {
        double r = ThreadLocalRandom.current().nextDouble();
        if (r < 0.04) return 1.00; // 4% шанс мгновенного краша
        double raw = 0.95 / (1.0 - r);
        return Math.min(50.0, Math.round(raw * 100.0) / 100.0);
    }

    public void open() {
        player.openInventory(inventory);
        startLoop();
    }

    private void startLoop() {
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (finished || !player.isOnline()) {
                task.cancel();
                return;
            }

            if (currentMultiplier >= crashPoint) {
                explode();
                return;
            }

            render();
            float pitch = (float) Math.min(2.0, 0.7 + (currentMultiplier - 1.0) * 0.25);
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.8f, pitch);

            // Плавное ускорение роста множителя
            double step = currentMultiplier < 2.0 ? 0.06 : (currentMultiplier < 5.0 ? 0.12 : 0.25);
            currentMultiplier = Math.round((currentMultiplier + step) * 100.0) / 100.0;
        }, 5L, 4L);
    }

    private void render() {
        Material pane = currentMultiplier < 2.0 ? Material.LIME_STAINED_GLASS_PANE
                : (currentMultiplier < 5.0 ? Material.YELLOW_STAINED_GLASS_PANE : Material.RED_STAINED_GLASS_PANE);
        ItemStack bg = makeItem(pane, " ", List.of());
        for (int i = 0; i < 27; i++) inventory.setItem(i, bg);

        int payout = (int) Math.floor(bet * currentMultiplier);
        inventory.setItem(13, makeItem(Material.EMERALD_BLOCK,
                "<green><bold>🚀 МНОЖИТЕЛЬ: x" + String.format("%.2f", currentMultiplier) + "</bold></green>",
                List.of(
                        "<gray>Потенциальный выигрыш: <gold>" + payout + " Points",
                        "",
                        "<yellow><bold>▶ НАЖМИ, ЧТОБЫ ЗАБРАТЬ!"
                )));
    }

    private void explode() {
        finished = true;
        if (task != null) task.cancel();
        player.playSound(player.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 1f, 0.8f);
        player.sendMessage(plugin.parse("<red><bold>💥 КРАШ на x" + String.format("%.2f", crashPoint)
                + "!</bold> Вы потеряли <gold>" + bet + " Points."));

        ItemStack tnt = makeItem(Material.TNT, "<red><bold>💥 ВЗРЫВ НА x" + String.format("%.2f", crashPoint), List.of());
        for (int i = 0; i < 27; i++) inventory.setItem(i, tnt);
    }

    private void cashOut() {
        finished = true;
        if (task != null) task.cancel();
        int win = (int) Math.floor(bet * currentMultiplier);
        plugin.getCurrency().give(player.getUniqueId(), win);
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1.2f);
        player.sendMessage(plugin.parse("<green><bold>✔ УСПЕШНЫЙ КЭШАУТ!</bold> Забрано <gold>" + win
                + " Points <gray>(x" + String.format("%.2f", currentMultiplier) + ")"));

        if (currentMultiplier >= 5.0) {
            Bukkit.broadcast(plugin.parse("<gradient:#A855F7:#EC4899>[BoxCasino]</gradient> <white>" + player.getName()
                    + " <gray>успел выпрыгнуть в TNT Crash на <yellow><bold>x" + String.format("%.2f", currentMultiplier)
                    + "</bold> <gray>и выиграл <gold>" + win + " Points!"));
        }
        player.closeInventory();
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        if (!finished && event.getRawSlot() == 13) {
            cashOut();
        }
    }

    @Override
    public void handleClose(InventoryCloseEvent event) {
        if (!finished) {
            cashOut(); // Защита от случайного закрытия окна во время полёта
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

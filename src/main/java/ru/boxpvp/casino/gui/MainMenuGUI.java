package ru.boxpvp.casino.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import ru.boxpvp.casino.BoxCasinoPlugin;
import ru.boxpvp.casino.games.CrashGame;
import ru.boxpvp.casino.games.MinesGame;

import java.util.List;

public class MainMenuGUI extends CasinoMenuHolder {

    private final BoxCasinoPlugin plugin;
    private final Player player;
    private int currentBet = 50; // Базовая ставка в points

    public MainMenuGUI(BoxCasinoPlugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, 45,
                plugin.parse("<gradient:#FFD700:#FF5500><bold>⚡ BOX CASINO ⚡</bold></gradient>"));
        render();
    }

    public void open() {
        player.openInventory(inventory);
    }

    private void render() {
        ItemStack bg = createItem(Material.BLACK_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < inventory.getSize(); i++) {
            inventory.setItem(i, bg);
        }

        int balance = plugin.getCurrency().getBalance(player.getUniqueId());

        // Баланс и текущая ставка
        inventory.setItem(4, createItem(Material.NETHER_STAR,
                "<gradient:#FDE047:#F59E0B><bold>Ваш баланс: " + balance + " Points</bold></gradient>",
                List.of(
                        "<gray>Текущая ставка: <gold>" + currentBet + " Points",
                        "",
                        "<dark_gray>Настройте ставку кнопками ниже"
                )));

        // Режим 1: BoxMines
        inventory.setItem(19, createItem(Material.TNT,
                "<gradient:#EF4444:#F97316><bold>💣 BoxMines (Минное поле)</bold></gradient>",
                List.of(
                        "<gray>Поле 5×5, внутри 5 мин TNT.",
                        "<gray>Открывай алмазы и забирай кэш!",
                        "",
                        "<yellow>Ставка: <gold>" + currentBet + " Points",
                        "<green>▶ Нажмите, чтобы начать"
                )));

        // Режим 2: TNT Crash
        inventory.setItem(22, createItem(Material.FIREWORK_ROCKET,
                "<gradient:#A855F7:#EC4899><bold>🚀 TNT Crash (Краш)</bold></gradient>",
                List.of(
                        "<gray>Множитель растёт до x50.0!",
                        "<gray>Успей нажать кэшаут до взрыва.",
                        "",
                        "<yellow>Ставка: <gold>" + currentBet + " Points",
                        "<green>▶ Нажмите, чтобы взлететь"
                )));

        // Режим 3: PvP Coinflip
        inventory.setItem(25, createItem(Material.SUNFLOWER,
                "<gradient:#38BDF8:#3B82F6><bold>🪙 PvP Coinflip (1v1)</bold></gradient>",
                List.of(
                        "<gray>Сразись с другим игроком на Points.",
                        "<gray>Комиссия сервера: <white>5%",
                        "",
                        "<aqua>Активных комнат: <white>" + plugin.getCoinflipManager().getLobbyCount(),
                        "<green>▶ Нажмите, чтобы открыть лобби"
                )));

        // Кнопки управления ставкой
        inventory.setItem(38, createItem(Material.RED_CONCRETE, "<red>-50 Points", List.of("<gray>Уменьшить ставку")));
        inventory.setItem(39, createItem(Material.ORANGE_CONCRETE, "<gold>÷2 (Половина)", List.of("<gray>Уменьшить вдвое")));
        inventory.setItem(41, createItem(Material.LIME_CONCRETE, "<green>×2 (Удвоить)", List.of("<gray>Увеличить вдвое")));
        inventory.setItem(42, createItem(Material.EMERALD_BLOCK, "<green>+50 Points", List.of("<gray>Увеличить ставку")));
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= inventory.getSize()) return;

        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.2f);

        switch (slot) {
            case 38 -> { currentBet = Math.max(10, currentBet - 50); render(); }
            case 39 -> { currentBet = Math.max(10, currentBet / 2); render(); }
            case 41 -> { currentBet = Math.min(100000, currentBet * 2); render(); }
            case 42 -> { currentBet = Math.min(100000, currentBet + 50); render(); }
            case 19 -> startMines();
            case 22 -> startCrash();
            case 25 -> plugin.getCoinflipManager().openLobbyGUI(player, currentBet);
        }
    }

    private void startMines() {
        if (!plugin.getCurrency().take(player.getUniqueId(), currentBet)) {
            player.sendMessage(plugin.parse("<red>Недостаточно Points для ставки " + currentBet + "!"));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            return;
        }
        new MinesGame(plugin, player, currentBet, 5).open();
    }

    private void startCrash() {
        if (!plugin.getCurrency().take(player.getUniqueId(), currentBet)) {
            player.sendMessage(plugin.parse("<red>Недостаточно Points для ставки " + currentBet + "!"));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            return;
        }
        new CrashGame(plugin, player, currentBet).open();
    }

    private ItemStack createItem(Material mat, String name, List<String> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(plugin.parse(name));
        meta.lore(lore.stream().map(plugin::parse).toList());
        item.setItemMeta(meta);
        return item;
    }
}

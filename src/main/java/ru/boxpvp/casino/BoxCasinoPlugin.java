package ru.boxpvp.casino;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.plugin.java.JavaPlugin;
import ru.boxpvp.casino.commands.CasinoCommand;
import ru.boxpvp.casino.currency.CurrencyManager;
import ru.boxpvp.casino.games.CoinflipManager;
import ru.boxpvp.casino.listeners.CasinoListener;

public class BoxCasinoPlugin extends JavaPlugin {

    private static BoxCasinoPlugin instance;
    private CurrencyManager currencyManager;
    private CoinflipManager coinflipManager;
    private final MiniMessage mm = MiniMessage.miniMessage();

    @Override
    public void onEnable() {
        instance = this;
        this.currencyManager = new CurrencyManager();

        if (!currencyManager.setup()) {
            getLogger().severe("PlayerPoints не найден! Плагин отключён.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        this.coinflipManager = new CoinflipManager(this);

        getCommand("casino").setExecutor(new CasinoCommand(this));
        getServer().getPluginManager().registerEvents(new CasinoListener(this), this);

        getLogger().info("BoxCasino успешно запущен на Purpur 1.21.4!");
    }

    @Override
    public void onDisable() {
        if (coinflipManager != null) {
            coinflipManager.refundAllLobbies();
        }
    }

    public static BoxCasinoPlugin getInstance() {
        return instance;
    }

    public CurrencyManager getCurrency() {
        return currencyManager;
    }

    public CoinflipManager getCoinflipManager() {
        return coinflipManager;
    }

    public Component parse(String text) {
        return mm.deserialize("<!italic>" + text);
    }
}

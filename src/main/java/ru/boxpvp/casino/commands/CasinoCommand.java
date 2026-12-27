package ru.boxpvp.casino.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import ru.boxpvp.casino.BoxCasinoPlugin;
import ru.boxpvp.casino.gui.MainMenuGUI;

public class CasinoCommand implements CommandExecutor {

    private final BoxCasinoPlugin plugin;

    public CasinoCommand(BoxCasinoPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Команда доступна только игрокам.");
            return true;
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("cf")) {
            try {
                int bet = Integer.parseInt(args[1]);
                plugin.getCoinflipManager().createLobby(player, bet);
            } catch (NumberFormatException e) {
                player.sendMessage(plugin.parse("<red>Укажите корректное число Points!"));
            }
            return true;
        }

        new MainMenuGUI(plugin, player).open();
        return true;
    }
}

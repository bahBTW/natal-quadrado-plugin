package br.dev.bahbtw.timesN;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class RandomizeTeamsCommand implements CommandExecutor {

    private final TimesN plugin;
    private final TeamManager teamManager;

    public RandomizeTeamsCommand(TimesN plugin, TeamManager teamManager) {
        this.plugin = plugin;
        this.teamManager = teamManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!sender.hasPermission("timesn.randomize")) {
            sender.sendMessage("§cVocê não tem permissão para usar este comando!");
            return true;
        }

        teamManager.randomizeAll();
        sender.sendMessage("§aTodos os jogadores online foram aleatorizados entre os times!");

        return true;
    }
}
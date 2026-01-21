package br.dev.bahbtw.timesN;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TeamSetCommand implements CommandExecutor {

    private final TimesN plugin;
    private final TeamManager teamManager;

    public TeamSetCommand(TimesN plugin, TeamManager teamManager) {
        this.plugin = plugin;
        this.teamManager = teamManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!sender.hasPermission("timesn.teamset")) {
            sender.sendMessage("§cVocê não tem permissão para usar este comando!");
            return true;
        }

        if (args.length != 2) {
            sender.sendMessage("§eUso correto: /teamset <jogador> <time>");
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            sender.sendMessage("§cJogador não encontrado ou offline.");
            return true;
        }

        String teamKey = args[1];
        if (!teamManager.getTeamInfo(teamKey).isPresent()) {
            sender.sendMessage("§cTime inválido. Nomes válidos: " + String.join(", ",
                    teamManager.getAllTeams().stream().map(t -> t.getKey()).toList()));
            return true;
        }

        teamManager.assignPlayer(target, teamKey);
        sender.sendMessage("§aJogador §f" + target.getName() + "§a atribuído ao time §f" + teamKey);
        target.sendMessage("§aVocê foi atribuído ao time §f" + teamKey);

        return true;
    }
}

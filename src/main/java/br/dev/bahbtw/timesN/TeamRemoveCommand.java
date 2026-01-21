package br.dev.bahbtw.timesN;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Team;

import java.util.ArrayList;
import java.util.List;

public class TeamRemoveCommand implements CommandExecutor, TabCompleter {

    private final TimesN plugin;
    private final TeamManager teamManager;

    public TeamRemoveCommand(TimesN plugin, TeamManager teamManager) {
        this.plugin = plugin;
        this.teamManager = teamManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!sender.hasPermission("timesn.admin")) {
            sender.sendMessage(ChatColor.RED + "Você não tem permissão para usar este comando!");
            return true;
        }

        if (args.length < 1) {
            showUsage(sender);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "player":
                if (args.length < 2) {
                    sender.sendMessage(ChatColor.RED + "Use: /teamremove player <jogador>");
                    return true;
                }
                return removePlayer(sender, args[1]);

            case "clearall":
                if (args.length < 2 || !args[1].equalsIgnoreCase("confirm")) {
                    sender.sendMessage(ChatColor.RED + "⚠ " + ChatColor.YELLOW + "ATENÇÃO: ");
                    sender.sendMessage(ChatColor.RED + "Este comando removerá TODOS os jogadores de TODOS os times!");
                    sender.sendMessage(ChatColor.YELLOW + "Use: " + ChatColor.WHITE + "/teamremove clearall confirm" +
                            ChatColor.YELLOW + " para confirmar.");
                    return true;
                }
                return clearAllTeams(sender);

            case "team":
                if (args.length < 2) {
                    sender.sendMessage(ChatColor.RED + "Use: /teamremove team <time>");
                    sender.sendMessage(ChatColor.GRAY + "Times: noéis, elfos, grinchs, renas");
                    return true;
                }
                return clearTeam(sender, args[1]);

            default:
                // Se não for subcomando, assume que é nome de jogador
                return removePlayer(sender, args[0]);
        }
    }

    private boolean removePlayer(CommandSender sender, String playerName) {
        Player target = Bukkit.getPlayerExact(playerName);

        if (target == null) {
            // Jogador offline
            return removeOfflinePlayer(sender, playerName);
        }

        return removeOnlinePlayer(sender, target);
    }

    private boolean removeOnlinePlayer(CommandSender sender, Player target) {
        TeamManager.TeamInfo currentTeam = teamManager.getPlayerTeam(target);

        if (currentTeam == null) {
            sender.sendMessage(ChatColor.YELLOW + target.getName() + " não está em nenhum time.");
            return true;
        }

        // Remove do scoreboard também
        for (Team team : teamManager.getPlugin().getServer().getScoreboardManager().getMainScoreboard().getTeams()) {
            if (team.hasEntry(target.getName())) {
                team.removeEntry(target.getName());
            }
        }

        teamManager.removePlayerFromTeams(target);

        sender.sendMessage(ChatColor.GREEN + "✅ " + target.getName() +
                " removido do time " +
                currentTeam.getColor() + currentTeam.getKey() + ChatColor.GREEN + "!");

        target.sendMessage(ChatColor.YELLOW + "Você foi removido do time " +
                currentTeam.getColor() + currentTeam.getKey() + ChatColor.YELLOW + "!");

        return true;
    }

    private boolean removeOfflinePlayer(CommandSender sender, String playerName) {
        if (!plugin.getConfig().isConfigurationSection("players")) {
            sender.sendMessage(ChatColor.YELLOW + playerName + " não está em nenhum time.");
            return true;
        }

        String teamKey = plugin.getConfig().getString("players." + playerName);
        if (teamKey == null) {
            sender.sendMessage(ChatColor.YELLOW + playerName + " não está em nenhum time.");
            return true;
        }

        plugin.getConfig().set("players." + playerName, null);
        plugin.saveConfig();

        TeamManager.TeamInfo teamInfo = teamManager.getTeamInfo(teamKey).orElse(null);

        if (teamInfo != null) {
            sender.sendMessage(ChatColor.GREEN + "✅ " + playerName +
                    " removido do time " +
                    teamInfo.getColor() + teamInfo.getKey() + ChatColor.GREEN + " (offline)!");
        } else {
            sender.sendMessage(ChatColor.GREEN + "✅ " + playerName +
                    " removido do time " + teamKey + " (offline)!");
        }

        return true;
    }

    private boolean clearTeam(CommandSender sender, String teamKey) {
        TeamManager.TeamInfo teamInfo = teamManager.getTeamInfo(teamKey).orElse(null);

        if (teamInfo == null) {
            sender.sendMessage(ChatColor.RED + "Time inválido! Use: noéis, elfos, grinchs, renas");
            return true;
        }

        int removedCount = 0;

        // Remove jogadores online
        for (Player player : Bukkit.getOnlinePlayers()) {
            TeamManager.TeamInfo playerTeam = teamManager.getPlayerTeam(player);
            if (playerTeam != null && playerTeam.getKey().equalsIgnoreCase(teamKey)) {
                teamManager.removePlayerFromTeams(player);
                removedCount++;
                player.sendMessage(ChatColor.YELLOW + "Você foi removido do time " +
                        teamInfo.getColor() + teamInfo.getKey() + ChatColor.YELLOW + "!");
            }
        }

        // Remove jogadores offline do config
        if (plugin.getConfig().isConfigurationSection("players")) {
            for (String playerName : plugin.getConfig().getConfigurationSection("players").getKeys(false)) {
                String playerTeam = plugin.getConfig().getString("players." + playerName);
                if (playerTeam != null && playerTeam.equalsIgnoreCase(teamKey)) {
                    plugin.getConfig().set("players." + playerName, null);
                    removedCount++;
                }
            }
            plugin.saveConfig();
        }

        sender.sendMessage(ChatColor.GREEN + "✅ Time " +
                teamInfo.getColor() + teamInfo.getKey() +
                ChatColor.GREEN + " limpo! " + removedCount + " jogador(es) removido(s).");

        return true;
    }

    private boolean clearAllTeams(CommandSender sender) {
        int removedCount = 0;

        // Remove todos os jogadores online
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (teamManager.getPlayerTeam(player) != null) {
                teamManager.removePlayerFromTeams(player);
                removedCount++;
                player.sendMessage(ChatColor.YELLOW + "Você foi removido do seu time!");
            }
        }

        // Limpa todo o config
        plugin.getConfig().set("players", null);
        plugin.saveConfig();

        sender.sendMessage(ChatColor.GREEN + "✅ Todos os times foram limpos! " +
                removedCount + " jogador(es) removido(s).");

        return true;
    }

    private void showUsage(CommandSender sender) {
        sender.sendMessage(ChatColor.AQUA + "=== TeamRemove Comandos ===");
        sender.sendMessage(ChatColor.GREEN + "/teamremove <jogador> " +
                ChatColor.GRAY + "- Remove jogador do time");
        sender.sendMessage(ChatColor.GREEN + "/teamremove player <jogador> " +
                ChatColor.GRAY + "- Remove jogador do time");
        sender.sendMessage(ChatColor.GREEN + "/teamremove team <time> " +
                ChatColor.GRAY + "- Remove TODOS do time específico");
        sender.sendMessage(ChatColor.GREEN + "/teamremove clearall confirm " +
                ChatColor.GRAY + "- Remove TODOS de TODOS os times");
        sender.sendMessage(ChatColor.GRAY + "Times: noéis, elfos, grinchs, renas");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            // Subcomandos
            String[] subCommands = {"player", "team", "clearall"};
            String partial = args[0].toLowerCase();

            for (String subCmd : subCommands) {
                if (subCmd.startsWith(partial)) {
                    completions.add(subCmd);
                }
            }

            // Também sugere nomes de jogadores
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (teamManager.getPlayerTeam(player) != null &&
                        player.getName().toLowerCase().startsWith(partial)) {
                    completions.add(player.getName());
                }
            }

        } else if (args.length == 2) {
            String subCommand = args[0].toLowerCase();

            if (subCommand.equals("player")) {
                // Sugere jogadores com time
                String partial = args[1].toLowerCase();
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (teamManager.getPlayerTeam(player) != null &&
                            player.getName().toLowerCase().startsWith(partial)) {
                        completions.add(player.getName());
                    }
                }

            } else if (subCommand.equals("team")) {
                // Sugere times
                String partial = args[1].toLowerCase();
                String[] teams = {"noéis", "elfos", "grinchs", "renas"};
                for (String team : teams) {
                    if (team.toLowerCase().startsWith(partial)) {
                        completions.add(team);
                    }
                }
            }
        }

        return completions;
    }
}
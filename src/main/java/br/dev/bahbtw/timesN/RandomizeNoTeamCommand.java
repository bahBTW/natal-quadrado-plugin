package br.dev.bahbtw.timesN;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.*;

public class RandomizeNoTeamCommand implements CommandExecutor {

    private final TimesN plugin;
    private final TeamManager teamManager;
    private final Random random = new Random();

    public RandomizeNoTeamCommand(TimesN plugin, TeamManager teamManager) {
        this.plugin = plugin;
        this.teamManager = teamManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("timesn.randomize")) {
            sender.sendMessage(ChatColor.RED + "Você não tem permissão para usar este comando!");
            return true;
        }

        // Pega jogadores online sem time
        List<Player> playersWithoutTeam = new ArrayList<>();
        Map<String, Player> playerMap = new HashMap<>();

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (teamManager.getPlayerTeam(player) == null) {
                playersWithoutTeam.add(player);
                playerMap.put(player.getName(), player);
            }
        }

        if (playersWithoutTeam.isEmpty()) {
            sender.sendMessage(ChatColor.YELLOW + "Todos os jogadores online já têm times!");
            return true;
        }

        // Pega times disponíveis
        List<TeamManager.TeamInfo> teamList = new ArrayList<>(teamManager.getAllTeams());
        if (teamList.isEmpty()) {
            sender.sendMessage(ChatColor.RED + "Nenhum time configurado!");
            return true;
        }

        sender.sendMessage(ChatColor.GREEN + "🎲 Aleatorizando " + playersWithoutTeam.size() +
                " jogador(es) sem time...");

        // Embaralha os jogadores e times
        Collections.shuffle(playersWithoutTeam);
        Collections.shuffle(teamList);

        // Conta jogadores existentes
        Map<String, Integer> teamCounts = getCurrentTeamCounts(teamList);

        // Distribui aleatoriamente
        Map<String, Integer> newAssignments = new HashMap<>();
        Map<String, List<String>> teamPlayers = new HashMap<>();

        for (TeamManager.TeamInfo team : teamList) {
            newAssignments.put(team.getKey(), 0);
            teamPlayers.put(team.getKey(), new ArrayList<>());
        }

        for (Player player : playersWithoutTeam) {
            // Encontra times com menos jogadores (para balancear)
            List<TeamManager.TeamInfo> availableTeams = new ArrayList<>(teamList);

            // Ordena por total de jogadores (existentes + novos)
            availableTeams.sort(Comparator.comparingInt(
                    team -> teamCounts.getOrDefault(team.getKey(), 0) +
                            newAssignments.getOrDefault(team.getKey(), 0)
            ));

            // Pega um dos 2 times com menos jogadores (para aleatoriedade)
            int maxIndex = Math.min(2, availableTeams.size());
            TeamManager.TeamInfo chosenTeam = availableTeams.get(random.nextInt(maxIndex));

            // Atribui
            teamManager.assignPlayer(player, chosenTeam.getKey());
            newAssignments.put(chosenTeam.getKey(), newAssignments.get(chosenTeam.getKey()) + 1);
            teamPlayers.get(chosenTeam.getKey()).add(player.getName());

            // Notifica
            player.sendMessage(ChatColor.GREEN + "🎲 Você foi aleatorizado para o time " +
                    chosenTeam.getColor() + chosenTeam.getKey() + ChatColor.GREEN + "!");
        }

        // Salva
        teamManager.saveAllPlayerAssignments();

        // Mostra resultados
        showResults(sender, playersWithoutTeam.size(), teamList, teamCounts, newAssignments, teamPlayers);

        return true;
    }

    private Map<String, Integer> getCurrentTeamCounts(List<TeamManager.TeamInfo> teamList) {
        Map<String, Integer> counts = new HashMap<>();

        for (TeamManager.TeamInfo team : teamList) {
            counts.put(team.getKey(), 0);
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            TeamManager.TeamInfo team = teamManager.getPlayerTeam(player);
            if (team != null) {
                counts.put(team.getKey(), counts.getOrDefault(team.getKey(), 0) + 1);
            }
        }

        return counts;
    }

    private void showResults(CommandSender sender, int totalRandomized,
                             List<TeamManager.TeamInfo> teamList,
                             Map<String, Integer> teamCounts,
                             Map<String, Integer> newAssignments,
                             Map<String, List<String>> teamPlayers) {

        sender.sendMessage("");
        sender.sendMessage(ChatColor.AQUA + "=== RESULTADO DA ALEATORIZAÇÃO ===");
        sender.sendMessage(ChatColor.GREEN + "✅ " + totalRandomized + " jogador(es) aleatorizados!");
        sender.sendMessage("");

        // Mostra estatísticas por time
        sender.sendMessage(ChatColor.GOLD + "📊 Distribuição por time:");

        for (TeamManager.TeamInfo team : teamList) {
            String teamKey = team.getKey();
            int existing = teamCounts.getOrDefault(teamKey, 0);
            int newPlayers = newAssignments.getOrDefault(teamKey, 0);
            int total = existing + newPlayers;

            // CORREÇÃO: Converter int para String
            String line = ChatColor.GRAY + "  " + team.getColor() + teamKey + ChatColor.GRAY + ": ";
            line += ChatColor.YELLOW.toString() + total + " total ";
            line += ChatColor.GRAY + "(" + ChatColor.GREEN.toString() + existing + " antigos" + ChatColor.GRAY;

            if (newPlayers > 0) {
                line += ", " + ChatColor.AQUA.toString() + "+" + newPlayers + " novos" + ChatColor.GRAY;
            }
            line += ")";

            sender.sendMessage(line);

            // Mostra jogadores novos neste time (se houver)
            if (newPlayers > 0 && newPlayers <= 8) {
                List<String> players = teamPlayers.get(teamKey);
                if (players != null && !players.isEmpty()) {
                    String playersStr = String.join(", ", players);
                    sender.sendMessage(ChatColor.GRAY + "    ↳ " + ChatColor.WHITE + playersStr);
                }
            }
        }

        sender.sendMessage("");
        sender.sendMessage(ChatColor.GRAY + "🎲 Distribuição aleatória concluída com sucesso!");
    }
}
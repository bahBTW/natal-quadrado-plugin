package br.dev.bahbtw.timesN.pontos;

import br.dev.bahbtw.timesN.TimesN;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class PointsCommands implements CommandExecutor, TabCompleter {

    private final TimesN plugin;
    private static final int PLAYERS_PER_PAGE = 10;

    public PointsCommands(TimesN plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        PointsManager pm = plugin.getPointsManager();
        String commandName = cmd.getName().toLowerCase();

        switch (commandName) {
            case "points":
                return handlePoints(sender, args, pm);
            case "addpoints":
                return handleAddPoints(sender, args, pm);
            case "removepoints":
                return handleRemovePoints(sender, args, pm);
            case "setpoints":
                return handleSetPoints(sender, args, pm);
            case "topplayers":
                return handleTopPlayers(sender, args, pm);
            case "teampoints":
                return handleTeamPoints(sender, args, pm);
            case "resetpoints":
                return handleResetPoints(sender, args, pm);
            default:
                return false;
        }
    }

    private boolean handlePoints(CommandSender sender, String[] args, PointsManager pm) {
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(ChatColor.RED + "Use: /points <jogador>");
                return true;
            }
            Player p = (Player) sender;
            int pontos = pm.getPoints(p);
            int ranking = pm.getPlayerRank(p);
            String rankStr = ranking > 0 ? "#" + ranking : "N/A";
            sender.sendMessage(ChatColor.GREEN + "Você tem " + pontos + " pontos.");
            sender.sendMessage(ChatColor.GREEN + "Seu ranking: " + rankStr);
            return true;
        } else if (args.length == 1) {
            OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
            if (!target.hasPlayedBefore() && !target.isOnline()) {
                sender.sendMessage(ChatColor.RED + "Jogador não encontrado.");
                return true;
            }
            int pontos = pm.getPoints(target);
            int ranking = pm.getPlayerRank(target);
            String rankStr = ranking > 0 ? "#" + ranking : "N/A";
            sender.sendMessage(ChatColor.GREEN + target.getName() + " tem " + pontos + " pontos.");
            sender.sendMessage(ChatColor.GREEN + "Ranking: " + rankStr);
            return true;
        }
        sender.sendMessage(ChatColor.RED + "Use: /points [jogador]");
        return true;
    }

    private boolean handleAddPoints(CommandSender sender, String[] args, PointsManager pm) {
        if (!sender.hasPermission("timesn.admin")) {
            sender.sendMessage(ChatColor.RED + "Você não tem permissão!");
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Use: /addpoints <jogador> <quantidade>");
            return false;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        if (!target.hasPlayedBefore() && !target.isOnline()) {
            sender.sendMessage(ChatColor.RED + "Jogador não encontrado.");
            return true;
        }

        int amount;
        try {
            amount = Integer.parseInt(args[1]);
        } catch (Exception e) {
            sender.sendMessage(ChatColor.RED + "Quantidade inválida.");
            return true;
        }

        int pontosAntes = pm.getPoints(target);
        pm.addPoints(target, amount);
        int pontosDepois = pm.getPoints(target);

        String message;
        if (amount >= 0) {
            message = ChatColor.GREEN.toString() + amount + " pontos adicionados para " + target.getName();
        } else {
            message = ChatColor.GREEN.toString() + Math.abs(amount) + " pontos removidos de " + target.getName();
        }
        message += ChatColor.GRAY + " (" + pontosAntes + " → " + pontosDepois + ")";

        sender.sendMessage(message);

        if (target.isOnline() && target.getPlayer() != null) {
            Player targetPlayer = target.getPlayer();
            if (amount >= 0) {
                targetPlayer.sendMessage(ChatColor.GREEN + "Você recebeu " + amount + " pontos!");
            } else {
                targetPlayer.sendMessage(ChatColor.RED + "Você perdeu " + Math.abs(amount) + " pontos!");
            }
            targetPlayer.sendMessage(ChatColor.GRAY + "Seus pontos: " + pontosDepois);
        }

        return true;
    }

    private boolean handleRemovePoints(CommandSender sender, String[] args, PointsManager pm) {
        if (!sender.hasPermission("timesn.admin")) {
            sender.sendMessage(ChatColor.RED + "Você não tem permissão!");
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Use: /removepoints <jogador> <quantidade>");
            return false;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        if (!target.hasPlayedBefore() && !target.isOnline()) {
            sender.sendMessage(ChatColor.RED + "Jogador não encontrado.");
            return true;
        }

        int amount;
        try {
            amount = Integer.parseInt(args[1]);
        } catch (Exception e) {
            sender.sendMessage(ChatColor.RED + "Quantidade inválida.");
            return true;
        }

        int pontosAntes = pm.getPoints(target);
        pm.removePoints(target, amount);
        int pontosDepois = pm.getPoints(target);

        String message;
        if (amount >= 0) {
            message = ChatColor.GREEN.toString() + amount + " pontos removidos de " + target.getName();
        } else {
            message = ChatColor.GREEN.toString() + Math.abs(amount) + " pontos adicionados para " + target.getName();
        }
        message += ChatColor.GRAY + " (" + pontosAntes + " → " + pontosDepois + ")";

        sender.sendMessage(message);

        if (target.isOnline() && target.getPlayer() != null) {
            Player targetPlayer = target.getPlayer();
            if (amount >= 0) {
                targetPlayer.sendMessage(ChatColor.RED + "Você perdeu " + amount + " pontos!");
            } else {
                targetPlayer.sendMessage(ChatColor.GREEN + "Você recebeu " + Math.abs(amount) + " pontos!");
            }
            targetPlayer.sendMessage(ChatColor.GRAY + "Seus pontos: " + pontosDepois);
        }

        return true;
    }

    private boolean handleSetPoints(CommandSender sender, String[] args, PointsManager pm) {
        if (!sender.hasPermission("timesn.admin")) {
            sender.sendMessage(ChatColor.RED + "Você não tem permissão!");
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "Use: /setpoints <jogador> <quantidade>");
            return false;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        if (!target.hasPlayedBefore() && !target.isOnline()) {
            sender.sendMessage(ChatColor.RED + "Jogador não encontrado.");
            return true;
        }

        int amount;
        try {
            amount = Integer.parseInt(args[1]);
        } catch (Exception e) {
            sender.sendMessage(ChatColor.RED + "Quantidade inválida.");
            return true;
        }

        int pontosAntes = pm.getPoints(target);
        pm.setPoints(target, amount);

        sender.sendMessage(ChatColor.GREEN.toString() + "Pontos de " + target.getName() +
                " definidos para " + amount + ChatColor.GRAY + " (" + pontosAntes + " → " + amount + ")");

        if (target.isOnline() && target.getPlayer() != null) {
            Player targetPlayer = target.getPlayer();
            if (amount > pontosAntes) {
                int diferenca = amount - pontosAntes;
                targetPlayer.sendMessage(ChatColor.GREEN + "Seus pontos foram aumentados para " + amount +
                        " (+" + diferenca + ")");
            } else if (amount < pontosAntes) {
                int diferenca = pontosAntes - amount;
                targetPlayer.sendMessage(ChatColor.RED + "Seus pontos foram reduzidos para " + amount +
                        " (-" + diferenca + ")");
            } else {
                targetPlayer.sendMessage(ChatColor.YELLOW + "Seus pontos foram mantidos em " + amount);
            }
        }

        return true;
    }

    private boolean handleTeamPoints(CommandSender sender, String[] args, PointsManager pm) {
        if (args.length == 0) {
            sender.sendMessage(ChatColor.RED + "Use: /teampoints <time>");
            sender.sendMessage(ChatColor.GRAY + "Times disponíveis: renas, pinguins, duendes, ursos");
            return true;
        }

        String teamKey = args[0].toLowerCase();
        int pontosTime = pm.getTeamPoints(teamKey);

        sender.sendMessage(ChatColor.AQUA + "=== Pontos do Time ===");
        sender.sendMessage(ChatColor.GREEN + "Time: " + ChatColor.YELLOW + teamKey);
        sender.sendMessage(ChatColor.GREEN + "Pontos totais: " + ChatColor.YELLOW + pontosTime);

        sender.sendMessage(ChatColor.GREEN + "Top jogadores do time:");

        List<Map.Entry<UUID, Integer>> allPlayers = pm.getTopPlayers(Integer.MAX_VALUE);
        int count = 0;
        for (Map.Entry<UUID, Integer> entry : allPlayers) {
            if (count >= 5) break;

            OfflinePlayer op = Bukkit.getOfflinePlayer(entry.getKey());
            if (op.getName() != null) {
                if (plugin.getTeamManager().getPlayerTeam(op) != null) {
                    String playerTeam = plugin.getTeamManager().getPlayerTeam(op).getKey();
                    if (playerTeam.equalsIgnoreCase(teamKey)) {
                        count++;
                        sender.sendMessage(ChatColor.GRAY + "  " + count + ". " +
                                ChatColor.WHITE + op.getName() +
                                ChatColor.GRAY + " - " +
                                ChatColor.YELLOW + entry.getValue() + " pts");
                    }
                }
            }
        }

        if (count == 0) {
            sender.sendMessage(ChatColor.GRAY + "  Nenhum jogador com pontos neste time.");
        }

        return true;
    }

    private boolean handleResetPoints(CommandSender sender, String[] args, PointsManager pm) {
        if (!sender.hasPermission("timesn.admin")) {
            sender.sendMessage(ChatColor.RED + "Você não tem permissão!");
            return true;
        }

        if (args.length == 0 || !args[0].equalsIgnoreCase("confirm")) {
            sender.sendMessage(ChatColor.RED + "⚠ " + ChatColor.YELLOW + "ATENÇÃO: ");
            sender.sendMessage(ChatColor.RED + "Este comando resetará TODOS os pontos de TODOS os jogadores!");
            sender.sendMessage(ChatColor.YELLOW + "Use: " + ChatColor.WHITE + "/resetpoints confirm" +
                    ChatColor.YELLOW + " para confirmar.");
            return true;
        }

        for (UUID uuid : pm.getAllPoints().keySet()) {
            OfflinePlayer player = Bukkit.getOfflinePlayer(uuid);
            pm.setPoints(player, 0);
        }

        sender.sendMessage(ChatColor.GREEN + "Todos os pontos foram resetados para zero!");
        return true;
    }

    private boolean handleTopPlayers(CommandSender sender, String[] args, PointsManager pm) {
        int page = 1;

        if (args.length >= 1) {
            try {
                page = Integer.parseInt(args[0]);
                if (page < 1) page = 1;
            } catch (NumberFormatException e) {
                sender.sendMessage(ChatColor.RED + "Use: /topplayers <número da página>");
                return true;
            }
        }

        List<Map.Entry<UUID, Integer>> allPlayers = pm.getTopPlayers(Integer.MAX_VALUE);
        int totalPlayers = allPlayers.size();
        int totalPages = (int) Math.ceil((double) totalPlayers / PLAYERS_PER_PAGE);

        if (page > totalPages && totalPages > 0) {
            page = totalPages;
        }

        int startIndex = (page - 1) * PLAYERS_PER_PAGE;
        int endIndex = Math.min(startIndex + PLAYERS_PER_PAGE, totalPlayers);

        if (allPlayers.isEmpty()) {
            sender.sendMessage(ChatColor.AQUA + "=== Top Players ===");
            sender.sendMessage(ChatColor.GRAY + "Nenhum jogador com pontos registrados.");
            return true;
        }

        sender.sendMessage(ChatColor.AQUA + "=== Top Players " +
                ChatColor.GRAY + "(Página " + page + "/" + totalPages + ")" +
                ChatColor.AQUA + " ===");

        int position = startIndex + 1;
        for (int i = startIndex; i < endIndex; i++) {
            Map.Entry<UUID, Integer> entry = allPlayers.get(i);
            OfflinePlayer op = Bukkit.getOfflinePlayer(entry.getKey());
            String name = op.getName() != null ? op.getName() : "Desconhecido";

            ChatColor positionColor = getPositionColor(position);

            String medal = getMedalEmoji(position);

            sender.sendMessage(positionColor.toString() + position + ". " + medal + " " +
                    ChatColor.WHITE + name +
                    ChatColor.GRAY + " - " +
                    ChatColor.YELLOW + entry.getValue() + " pontos");
            position++;
        }

        if (totalPages > 1) {
            sender.sendMessage(ChatColor.GRAY + "Página " + ChatColor.YELLOW + page +
                    ChatColor.GRAY + "/" + ChatColor.YELLOW + totalPages);

            if (page < totalPages) {
                sender.sendMessage(ChatColor.GRAY + "Use " + ChatColor.WHITE + "/topplayers " + (page + 1) +
                        ChatColor.GRAY + " para próxima página.");
            }
            if (page > 1) {
                sender.sendMessage(ChatColor.GRAY + "Use " + ChatColor.WHITE + "/topplayers " + (page - 1) +
                        ChatColor.GRAY + " para página anterior.");
            }
        }

        if (sender instanceof Player) {
            Player player = (Player) sender;
            int playerRank = pm.getPlayerRank(player);
            if (playerRank > 0) {
                int playerPage = (int) Math.ceil((double) playerRank / PLAYERS_PER_PAGE);
                sender.sendMessage(ChatColor.GRAY + "Sua posição: " +
                        ChatColor.YELLOW + "#" + playerRank +
                        ChatColor.GRAY + " (Página " + playerPage + ") " +
                        ChatColor.GRAY + "com " +
                        ChatColor.YELLOW + pm.getPoints(player) +
                        ChatColor.GRAY + " pontos");
            }
        }

        return true;
    }

    private ChatColor getPositionColor(int position) {
        switch (position) {
            case 1: return ChatColor.GOLD;
            case 2: return ChatColor.GRAY;
            case 3: return ChatColor.YELLOW;
            default: return ChatColor.GREEN;
        }
    }

    private String getMedalEmoji(int position) {
        switch (position) {
            case 1: return "🥇";
            case 2: return "🥈";
            case 3: return "🥉";
            default: return "";
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] args) {
        List<String> completions = new ArrayList<>();
        String commandName = cmd.getName().toLowerCase();

        if (commandName.equals("topplayers")) {
            if (args.length == 1) {
                String[] suggestions = {"1", "2", "3", "4", "5"};
                for (String suggestion : suggestions) {
                    if (suggestion.startsWith(args[0])) {
                        completions.add(suggestion);
                    }
                }
            }
        } else if (commandName.equals("teampoints")) {
            if (args.length == 1) {
                String[] teams = {"renas", "pinguins", "duendes", "ursos"};
                for (String team : teams) {
                    if (team.toLowerCase().startsWith(args[0].toLowerCase())) {
                        completions.add(team);
                    }
                }
            }
        } else if (args.length == 1) {
            String partialName = args[0].toLowerCase();
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase().startsWith(partialName)) {
                    completions.add(p.getName());
                }
            }
        }

        return completions;
    }
}
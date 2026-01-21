package br.dev.bahbtw.timesN;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.OfflinePlayer;

public class TeamSyncCommand implements CommandExecutor {

    private final TimesN plugin;
    private final TeamManager teamManager;
    private final TeamLuckPermsListener luckPermsListener;

    public TeamSyncCommand(TimesN plugin, TeamManager teamManager, TeamLuckPermsListener luckPermsListener) {
        this.plugin = plugin;
        this.teamManager = teamManager;
        this.luckPermsListener = luckPermsListener;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!sender.hasPermission("timesn.admin")) {
            sender.sendMessage(ChatColor.RED + "Você não tem permissão!");
            return true;
        }

        if (args.length == 0) {
            sendUsage(sender);
            return true;
        }

        if (!luckPermsListener.isLuckPermsAvailable()) {
            sender.sendMessage(ChatColor.RED + "✗ LuckPerms não está disponível!");
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "player":
            case "jogador":
                if (args.length < 2) {
                    sender.sendMessage(ChatColor.RED + "Uso: /teamsync player <nome>");
                    return true;
                }
                return syncPlayer(sender, args[1]);

            case "all":
            case "todos":
                return syncAllPlayers(sender);

            case "check":
            case "verificar":
                if (args.length < 2) {
                    return checkAllPlayers(sender);
                }
                return checkPlayer(sender, args[1]);

            case "force":
            case "forçar":
                if (args.length < 2) {
                    sender.sendMessage(ChatColor.RED + "Uso: /teamsync force <nome>");
                    return true;
                }
                return forceSyncPlayer(sender, args[1]);

            case "help":
            case "ajuda":
                sendUsage(sender);
                return true;

            default:
                return syncPlayer(sender, args[0]);
        }
    }

    private void sendUsage(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "⚡ TimesN - Comandos de Sincronização");
        sender.sendMessage(ChatColor.YELLOW + "/teamsync player <nome> " + ChatColor.GRAY + "- Sincroniza um jogador");
        sender.sendMessage(ChatColor.YELLOW + "/teamsync all " + ChatColor.GRAY + "- Sincroniza todos online");
        sender.sendMessage(ChatColor.YELLOW + "/teamsync check [nome] " + ChatColor.GRAY + "- Verifica status");
        sender.sendMessage(ChatColor.YELLOW + "/teamsync force <nome> " + ChatColor.GRAY + "- Força sincronização");
        sender.sendMessage(ChatColor.YELLOW + "/teamsync help " + ChatColor.GRAY + "- Mostra esta ajuda");
    }

    private boolean syncPlayer(CommandSender sender, String playerName) {
        Player target = Bukkit.getPlayer(playerName);
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "✗ Jogador não encontrado ou offline: " + playerName);
            return true;
        }

        TeamManager.TeamInfo team = teamManager.getPlayerTeam(target);
        if (team == null) {
            sender.sendMessage(ChatColor.YELLOW + "⚠ " + target.getName() + " não está em nenhum time.");
            return true;
        }

        luckPermsListener.syncPlayerToGroup(target, team);

        String groupName = luckPermsListener.getGroupNameForTeam(team.getInternalName());
        sender.sendMessage(ChatColor.GREEN + "✓ " + target.getName() + ChatColor.GREEN + " sincronizado!");
        sender.sendMessage(ChatColor.GRAY + "  Time: " + team.getColor() + team.getKey());
        sender.sendMessage(ChatColor.GRAY + "  Grupo LuckPerms: " + (groupName != null ? groupName : "N/A"));

        return true;
    }

    private boolean forceSyncPlayer(CommandSender sender, String playerName) {
        // Primeiro tenta pegar o jogador online
        Player target = Bukkit.getPlayer(playerName);

        if (target != null) {
            return syncPlayer(sender, playerName);
        } else {
            sender.sendMessage(ChatColor.YELLOW + "🔍 Buscando jogador offline: " + playerName);

            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                try {
                    OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(playerName);

                    Bukkit.getScheduler().runTask(plugin, () -> {
                        TeamManager.TeamInfo team = teamManager.getPlayerTeam(offlinePlayer);
                        if (team == null) {
                            sender.sendMessage(ChatColor.YELLOW + "⚠ " + playerName + " não está em nenhum time.");
                            return;
                        }

                        String groupName = luckPermsListener.getGroupNameForTeam(team.getInternalName());
                        if (groupName == null) {
                            sender.sendMessage(ChatColor.RED + "✗ Grupo não encontrado para o time: " + team.getInternalName());
                            return;
                        }

                        // Sincroniza o jogador offline
                        luckPermsListener.syncPlayerToGroup(offlinePlayer.getUniqueId(), groupName);

                        sender.sendMessage(ChatColor.GREEN + "✓ " + playerName + ChatColor.GREEN + " sincronizado (offline)!");
                        sender.sendMessage(ChatColor.GRAY + "  Time: " + team.getColor() + team.getKey());
                        sender.sendMessage(ChatColor.GRAY + "  Grupo: " + groupName);
                    });
                } catch (Exception e) {
                    sender.sendMessage(ChatColor.RED + "✗ Erro ao sincronizar jogador offline: " + e.getMessage());
                }
            });

            return true;
        }
    }

    private boolean syncAllPlayers(CommandSender sender) {
        int totalPlayers = Bukkit.getOnlinePlayers().size();
        int synced = 0;
        int noTeam = 0;

        sender.sendMessage(ChatColor.YELLOW + "🔄 Sincronizando " + totalPlayers + " jogadores...");

        for (Player player : Bukkit.getOnlinePlayers()) {
            TeamManager.TeamInfo team = teamManager.getPlayerTeam(player);
            if (team != null) {
                luckPermsListener.syncPlayerToGroup(player, team);
                synced++;
            } else {
                noTeam++;
            }
        }

        sender.sendMessage(ChatColor.GREEN + "✅ Sincronização concluída!");
        sender.sendMessage(ChatColor.GRAY + "  • Sincronizados: " + ChatColor.GREEN + synced);
        sender.sendMessage(ChatColor.GRAY + "  • Sem time: " + ChatColor.YELLOW + noTeam);
        sender.sendMessage(ChatColor.GRAY + "  • Total online: " + ChatColor.AQUA + totalPlayers);

        return true;
    }

    private boolean checkPlayer(CommandSender sender, String playerName) {
        Player target = Bukkit.getPlayer(playerName);
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "✗ Jogador não encontrado ou offline: " + playerName);
            return true;
        }

        TeamManager.TeamInfo team = teamManager.getPlayerTeam(target);
        if (team == null) {
            sender.sendMessage(ChatColor.YELLOW + "⚠ " + target.getName() + " não está em nenhum time.");
            return true;
        }

        boolean inCorrectGroup = luckPermsListener.isPlayerInCorrectGroup(target);
        String groupName = luckPermsListener.getGroupNameForTeam(team.getInternalName());

        sender.sendMessage(ChatColor.GOLD + "📊 Status de " + target.getName());
        sender.sendMessage(ChatColor.GRAY + "  Time: " + team.getColor() + team.getKey());
        sender.sendMessage(ChatColor.GRAY + "  Grupo esperado: " + (groupName != null ? groupName : "N/A"));
        sender.sendMessage(ChatColor.GRAY + "  Sincronizado: " +
                (inCorrectGroup ? ChatColor.GREEN + "✓ SIM" : ChatColor.RED + "✗ NÃO"));

        if (!inCorrectGroup) {
            sender.sendMessage(ChatColor.YELLOW + "  Use /teamsync player " + target.getName() + " para corrigir.");
        }

        return true;
    }

    private boolean checkAllPlayers(CommandSender sender) {
        int correct = 0;
        int incorrect = 0;
        int noTeam = 0;

        sender.sendMessage(ChatColor.YELLOW + "🔍 Verificando status de todos os jogadores...");

        for (Player player : Bukkit.getOnlinePlayers()) {
            TeamManager.TeamInfo team = teamManager.getPlayerTeam(player);
            if (team == null) {
                noTeam++;
                continue;
            }

            if (luckPermsListener.isPlayerInCorrectGroup(player)) {
                correct++;
            } else {
                incorrect++;
                sender.sendMessage(ChatColor.GRAY + "  • " + player.getName() +
                        ChatColor.RED + " fora do grupo correto");
            }
        }

        int total = correct + incorrect + noTeam;

        sender.sendMessage(ChatColor.GOLD + "📊 Relatório de Verificação");
        sender.sendMessage(ChatColor.GRAY + "  • Sincronizados: " + ChatColor.GREEN + correct);
        sender.sendMessage(ChatColor.GRAY + "  • Desincronizados: " + ChatColor.RED + incorrect);
        sender.sendMessage(ChatColor.GRAY + "  • Sem time: " + ChatColor.YELLOW + noTeam);
        sender.sendMessage(ChatColor.GRAY + "  • Total online: " + ChatColor.AQUA + total);

        if (incorrect > 0) {
            sender.sendMessage(ChatColor.YELLOW + "⚠ Use /teamsync all para sincronizar todos.");
        }

        return true;
    }
}
package br.dev.bahbtw.timesN;

import br.dev.bahbtw.timesN.pontos.PointsManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;

public class FimDoDiaCommand implements CommandExecutor {

    private final TimesN plugin;
    private final PointsManager pointsManager;

    public FimDoDiaCommand(TimesN plugin, PointsManager pointsManager) {
        this.plugin = plugin;
        this.pointsManager = pointsManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!sender.hasPermission("timesn.admin")) {
            sender.sendMessage(ChatColor.RED + "Você não tem permissão!");
            return true;
        }

        // Confirmação
        if (args.length == 0 || !args[0].equalsIgnoreCase("confirm")) {
            sender.sendMessage(ChatColor.RED + "⚠ " + ChatColor.YELLOW + "ATENÇÃO: ");
            sender.sendMessage(ChatColor.RED + "Este comando removerá 100 pontos de TODOS os jogadores!");
            sender.sendMessage(ChatColor.YELLOW + "Use: " + ChatColor.WHITE + "/fimdodia confirm" +
                    ChatColor.YELLOW + " para confirmar.");
            sender.sendMessage(ChatColor.GRAY + "Jogadores com menos de 100 pontos ficarão com pontos negativos.");
            return true;
        }

        // Remove 100 pontos de todos
        int totalJogadores = 0;
        int pontosRemovidosTotal = 0;
        int jogadoresOnlineNotificados = 0;

        Map<UUID, Integer> todosPontos = pointsManager.getAllPoints();

        for (Map.Entry<UUID, Integer> entry : todosPontos.entrySet()) {
            UUID uuid = entry.getKey();
            OfflinePlayer player = Bukkit.getOfflinePlayer(uuid);

            if (player != null) {
                int pontosAntes = pointsManager.getPoints(player);
                pointsManager.removePoints(player, 100);
                int pontosDepois = pointsManager.getPoints(player);

                totalJogadores++;
                pontosRemovidosTotal += 100;

                // Notifica jogadores online
                if (player.isOnline() && player.getPlayer() != null) {
                    Player onlinePlayer = player.getPlayer();
                    onlinePlayer.sendMessage(ChatColor.RED + "⚠ Fim do dia! 100 pontos foram removidos.");
                    onlinePlayer.sendMessage(ChatColor.GRAY + "Seus pontos: " +
                            ChatColor.YELLOW + pontosAntes +
                            ChatColor.GRAY + " → " +
                            ChatColor.YELLOW + pontosDepois);
                    jogadoresOnlineNotificados++;
                }
            }
        }

        // Salva os pontos
        pointsManager.savePoints();

        // Mensagem final
        sender.sendMessage(ChatColor.GREEN + "✅ Fim do dia executado com sucesso!");
        sender.sendMessage(ChatColor.GREEN + "• Jogadores afetados: " + ChatColor.YELLOW + totalJogadores);
        sender.sendMessage(ChatColor.GREEN + "• Pontos removidos no total: " + ChatColor.YELLOW + pontosRemovidosTotal);
        sender.sendMessage(ChatColor.GREEN + "• Jogadores notificados: " + ChatColor.YELLOW + jogadoresOnlineNotificados);

        // Broadcast para todos online
        Bukkit.broadcastMessage("");
        Bukkit.broadcastMessage(ChatColor.GOLD + "⚠ " + ChatColor.YELLOW + "FIM DO DIA!");
        Bukkit.broadcastMessage(ChatColor.GRAY + "100 pontos foram removidos de todos os jogadores.");
        Bukkit.broadcastMessage(ChatColor.GRAY + "Use " + ChatColor.WHITE + "/points" +
                ChatColor.GRAY + " para ver seus pontos atualizados.");
        Bukkit.broadcastMessage("");

        return true;
    }
}
package br.dev.bahbtw.timesN;

import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.entity.Player;

public class PlayerJoinListener implements Listener {

    private final TimesN plugin;
    private final TeamManager teamManager;

    public PlayerJoinListener(TimesN plugin, TeamManager teamManager) {
        this.plugin = plugin;
        this.teamManager = teamManager;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();

        // No Folia, use scheduler regional para operações no jogador
        Bukkit.getGlobalRegionScheduler().runDelayed(plugin, task -> {
            // Carrega time salvo
            String teamKey = plugin.getConfig().getString("players." + p.getName());
            if (teamKey != null) {
                teamManager.assignPlayerWithoutSave(p, teamKey);
            }

            // Aplica visualmente
            teamManager.applyTeam(p);
        }, 5L); // 5 ticks (0.25 segundos) de delay
    }
}
package br.dev.bahbtw.timesN.pontos;

import br.dev.bahbtw.timesN.TimesN;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class PointsListener implements Listener {

    private final TimesN plugin;

    public PointsListener(TimesN plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (plugin.getPointsManager().getPoints(event.getPlayer()) == 0) {
        }

        plugin.getTeamManager().applyTeam(event.getPlayer());
    }
}
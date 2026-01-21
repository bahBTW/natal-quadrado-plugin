package br.dev.bahbtw.timesN;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

public class PvPListener implements Listener {

    private final TeamManager teamManager;

    public PvPListener(TeamManager teamManager) {
        this.teamManager = teamManager;
    }

    @EventHandler
    public void onPvP(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player)) return;
        if (!(e.getDamager() instanceof Player)) return;

        Player victim = (Player) e.getEntity();
        Player damager = (Player) e.getDamager();

        if (teamManager.sameTeam(victim, damager)) {
            e.setCancelled(true);
            damager.sendMessage("§cVocê não pode atacar membros do seu time!");
        }
    }
}

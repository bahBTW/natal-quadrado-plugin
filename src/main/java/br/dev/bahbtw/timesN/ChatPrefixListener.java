package br.dev.bahbtw.timesN;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

public class ChatPrefixListener implements Listener {

    private final TeamManager teamManager;

    public ChatPrefixListener(TeamManager teamManager) {
        this.teamManager = teamManager;
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent e) {
        Player p = e.getPlayer();
        TeamManager.TeamInfo team = teamManager.getPlayerTeam(p);

        if (team != null) {
            // COM prefixo no chat
            e.setFormat(team.getColor() + team.getPrefix() + p.getName() + ChatColor.RESET + ": %2$s");
        }
    }
}
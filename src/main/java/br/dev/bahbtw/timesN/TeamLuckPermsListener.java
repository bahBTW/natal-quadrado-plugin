package br.dev.bahbtw.timesN;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.node.NodeType;
import net.luckperms.api.node.types.InheritanceNode;
import org.bukkit.OfflinePlayer;

import java.util.Map;
import java.util.UUID;

public class TeamLuckPermsListener implements Listener {

    private final TimesN plugin;
    private final TeamManager teamManager;
    private LuckPerms luckPermsApi;
    private boolean luckPermsAvailable = false;

    // Mapeamento direto dos nomes internos dos times para os grupos do LuckPerms
    private static final Map<String, String> TEAM_TO_GROUP = Map.of(
            "tn_renas", "renas",
            "tn_duendes", "duendes",
            "tn_ursos", "ursos",
            "tn_pinguins", "pinguins"
    );

    public TeamLuckPermsListener(TimesN plugin, TeamManager teamManager) {
        this.plugin = plugin;
        this.teamManager = teamManager;

        // Verifica se LuckPerms está disponível
        if (Bukkit.getPluginManager().getPlugin("LuckPerms") != null) {
            try {
                this.luckPermsApi = LuckPermsProvider.get();
                this.luckPermsAvailable = true;
                plugin.getLogger().info("LuckPerms integrado com sucesso!");
            } catch (Exception e) {
                plugin.getLogger().warning("Não foi possível integrar com LuckPerms: " + e.getMessage());
                this.luckPermsAvailable = false;
            }
        } else {
            plugin.getLogger().info("LuckPerms não encontrado. A integração será desativada.");
            this.luckPermsAvailable = false;
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (!luckPermsAvailable) return;

        Player player = event.getPlayer();
        TeamManager.TeamInfo team = teamManager.getPlayerTeam(player);

        if (team != null) {
            // Usa scheduler para garantir que o LuckPerms já carregou o usuário
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                syncPlayerToGroup(player, team);
            }, 20L); // 1 segundo
        }
    }

    /**
     * Método público para sincronizar um jogador com o grupo correto
     */
    public void syncPlayerToGroup(Player player, TeamManager.TeamInfo team) {
        if (!luckPermsAvailable) return;

        String groupName = getGroupNameForTeam(team.getInternalName());
        if (groupName == null) {
            plugin.getLogger().warning("Time " + team.getInternalName() + " não mapeado para grupo LuckPerms!");
            return;
        }

        syncPlayerToGroup(player.getUniqueId(), groupName);
    }

    /**
     * Método para obter o nome do grupo LuckPerms baseado no time
     */
    public String getGroupNameForTeam(String teamInternalName) {
        return TEAM_TO_GROUP.get(teamInternalName);
    }

    /**
     * Método para sincronizar um jogador com um grupo específico
     */
    public void syncPlayerToGroup(UUID playerUUID, String groupName) {
        if (!luckPermsAvailable) return;

        luckPermsApi.getUserManager().modifyUser(playerUUID, user -> {
            // Remove o jogador de todos os grupos de times (para evitar conflitos)
            user.data().clear(node -> {
                if (node.getType() == NodeType.INHERITANCE) {
                    InheritanceNode inheritanceNode = (InheritanceNode) node;
                    return TEAM_TO_GROUP.values().contains(inheritanceNode.getGroupName());
                }
                return false;
            });

            // Adiciona ao grupo correto
            user.data().add(InheritanceNode.builder(groupName).build());

            plugin.getLogger().info("Jogador " + playerUUID + " sincronizado com grupo " + groupName);
        });
    }

    /**
     * Método para verificar se um jogador está no grupo correto
     */
    public boolean isPlayerInCorrectGroup(Player player) {
        if (!luckPermsAvailable) return true;

        TeamManager.TeamInfo team = teamManager.getPlayerTeam(player);
        if (team == null) return false;

        String expectedGroup = getGroupNameForTeam(team.getInternalName());
        if (expectedGroup == null) return false;

        return luckPermsApi.getUserManager().getUser(player.getUniqueId())
                .getNodes().stream()
                .filter(node -> node.getType() == NodeType.INHERITANCE)
                .map(node -> (InheritanceNode) node)
                .anyMatch(node -> node.getGroupName().equals(expectedGroup));
    }

    /**
     * Método para atualizar o grupo de um jogador quando seu time muda
     */
    public void onPlayerTeamChange(Player player, TeamManager.TeamInfo newTeam) {
        if (!luckPermsAvailable) return;
        syncPlayerToGroup(player, newTeam);
    }

    public boolean isLuckPermsAvailable() {
        return luckPermsAvailable;
    }
}
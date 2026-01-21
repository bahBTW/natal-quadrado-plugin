package br.dev.bahbtw.timesN;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.*;

public class TeamManager {

    private final TimesN plugin;
    private final Scoreboard board;
    private final Map<String, TeamInfo> teams = new LinkedHashMap<>();

    public TeamManager(TimesN plugin, Scoreboard board) {
        this.plugin = plugin;
        this.board = board;
        setupTeams();
        loadAllPlayerAssignments();
        applyTeamsToAllOnlinePlayers();
    }

    private void setupTeams() {
        teams.clear();

        // Limpa times antigos do nosso plugin
        for (Team team : board.getTeams()) {
            if (team.getName().startsWith("tn_")) {
                try {
                    team.unregister();
                } catch (IllegalStateException ignored) {}
            }
        }

        // Cria os 4 times - AGORA COM PREFIXO tn_ (importante para LuckPerms)
        createTeam("renas", ChatColor.RED, "[RENAS] ");
        createTeam("pinguins", ChatColor.BLUE, "[PINGUINS] ");
        createTeam("duendes", ChatColor.GREEN, "[DUENDES] ");
        createTeam("ursos", ChatColor.YELLOW, "[URSOS] ");

        plugin.getLogger().info("Times configurados: renas, pinguins, duendes, ursos");
    }

    private void createTeam(String key, ChatColor color, String prefix) {
        String internalName = "tn_" + key.toLowerCase(Locale.ROOT);

        // Remove time existente
        Team existingTeam = board.getTeam(internalName);
        if (existingTeam != null) {
            try {
                existingTeam.unregister();
            } catch (IllegalStateException ignored) {}
        }

        // Cria novo time - ESTE É O GRUPO QUE O LUCKPERMS RECONHECE
        Team team = board.registerNewTeam(internalName);
        team.setAllowFriendlyFire(false);
        team.setCanSeeFriendlyInvisibles(true);
        team.setPrefix(color + prefix);
        team.setColor(color);

        teams.put(key.toLowerCase(Locale.ROOT), new TeamInfo(key, internalName, color, prefix));
        plugin.getLogger().info("Time criado: " + key + " (Scoreboard: " + internalName + ")");
    }

    public void loadAllPlayerAssignments() {
        if (!plugin.getConfig().isConfigurationSection("players")) {
            plugin.getLogger().info("Nenhuma atribuição de time salva encontrada.");
            return;
        }

        int loaded = 0;
        for (String playerName : plugin.getConfig().getConfigurationSection("players").getKeys(false)) {
            String teamKey = plugin.getConfig().getString("players." + playerName);
            if (teamKey != null) {
                Player onlinePlayer = Bukkit.getPlayerExact(playerName);
                if (onlinePlayer != null) {
                    assignPlayerWithoutSave(onlinePlayer, teamKey);
                    loaded++;
                }
            }
        }
        plugin.getLogger().info("Carregadas " + loaded + " atribuições de times.");
    }

    public void saveAllPlayerAssignments() {
        Map<String, String> allAssignments = new HashMap<>();

        // Mantém jogadores offline
        if (plugin.getConfig().isConfigurationSection("players")) {
            for (String playerName : plugin.getConfig().getConfigurationSection("players").getKeys(false)) {
                if (Bukkit.getPlayerExact(playerName) == null) {
                    String teamKey = plugin.getConfig().getString("players." + playerName);
                    if (teamKey != null) {
                        allAssignments.put(playerName, teamKey);
                    }
                }
            }
        }

        // Adiciona jogadores online
        for (Player player : Bukkit.getOnlinePlayers()) {
            TeamInfo team = getPlayerTeam(player);
            if (team != null) {
                allAssignments.put(player.getName(), team.getKey());
            }
        }

        // Salva
        plugin.getConfig().set("players", null);
        for (Map.Entry<String, String> entry : allAssignments.entrySet()) {
            plugin.getConfig().set("players." + entry.getKey(), entry.getValue());
        }
        plugin.saveConfig();

        plugin.getLogger().info("Salvas " + allAssignments.size() + " atribuições de times.");
    }

    public void randomizeAll() {
        List<Player> players = new ArrayList<>(Bukkit.getOnlinePlayers());
        if (players.isEmpty()) {
            plugin.getLogger().warning("Nenhum jogador online para aleatorizar.");
            return;
        }

        List<TeamInfo> teamList = new ArrayList<>(teams.values());
        if (teamList.isEmpty()) {
            plugin.getLogger().warning("Nenhum time configurado.");
            return;
        }

        // Embaralha os jogadores
        Collections.shuffle(players);

        // Distribuição round-robin entre os 4 times
        Map<String, Integer> distribution = new HashMap<>();
        for (TeamInfo team : teamList) {
            distribution.put(team.getKey(), 0);
        }

        int teamIndex = 0;
        for (Player player : players) {
            TeamInfo chosenTeam = teamList.get(teamIndex);

            // Atribui ao time
            assignPlayer(player, chosenTeam.getKey());

            // Atualiza contagem
            distribution.put(chosenTeam.getKey(), distribution.get(chosenTeam.getKey()) + 1);

            // Próximo time (0,1,2,3,0,1,2,3...)
            teamIndex = (teamIndex + 1) % teamList.size();
        }

        // Salva permanentemente
        saveAllPlayerAssignments();

        // Aplica times visualmente
        for (Player player : players) {
            applyTeam(player);
        }

        // Log da distribuição
        plugin.getLogger().info("Distribuição após aleatorização:");
        for (Map.Entry<String, Integer> entry : distribution.entrySet()) {
            plugin.getLogger().info("  " + entry.getKey() + ": " + entry.getValue() + " jogadores");
        }

        // Notifica todos os jogadores
        for (Player player : players) {
            TeamInfo team = getPlayerTeam(player);
            if (team != null) {
                player.sendMessage("§aVocê foi colocado no time " + team.getColor() + team.getKey() + "§a!");
            }
        }
    }

    public void applyTeam(Player player) {
        if (player == null) return;

        TeamInfo team = getPlayerTeam(player);
        if (team == null) {
            // Reseta se não tem time
            player.setPlayerListName(player.getName());
            player.setDisplayName(player.getName());

            // Remove de todos os times do scoreboard
            for (Team t : board.getTeams()) {
                if (t.hasEntry(player.getName())) {
                    t.removeEntry(player.getName());
                }
            }
            return;
        }

        Team scoreboardTeam = board.getTeam(team.getInternalName());
        if (scoreboardTeam == null) {
            // Recria o time se necessário
            createTeam(team.getKey(), team.getColor(), team.getPrefix());
            scoreboardTeam = board.getTeam(team.getInternalName());
        }

        if (scoreboardTeam != null) {
            // Remove de times antigos
            for (Team otherTeam : board.getTeams()) {
                if (otherTeam.hasEntry(player.getName()) && !otherTeam.getName().equals(scoreboardTeam.getName())) {
                    otherTeam.removeEntry(player.getName());
                }
            }

            // Adiciona ao time atual - IMPORTANTE: Isso automaticamente cria o grupo tn_ no LuckPerms
            if (!scoreboardTeam.hasEntry(player.getName())) {
                scoreboardTeam.addEntry(player.getName());
            }

            // Aplica prefixo no scoreboard
            scoreboardTeam.setPrefix(team.getColor() + team.getPrefix());

            // Aplica no TAB
            player.setPlayerListName(team.getColor() + team.getPrefix() + player.getName());

            // Mantém displayName limpo
            player.setDisplayName(player.getName());

            // Garante que o jogador está usando o scoreboard correto
            if (board != player.getScoreboard()) {
                player.setScoreboard(board);
            }
        }
    }

    public void assignPlayer(Player player, String teamKey) {
        assignPlayer(player, teamKey, true);
    }

    public void assignPlayerWithoutSave(Player player, String teamKey) {
        assignPlayer(player, teamKey, false);
    }

    private void assignPlayer(Player player, String teamKey, boolean save) {
        if (player == null || teamKey == null) return;

        TeamInfo teamInfo = getTeamInfo(teamKey).orElse(null);
        if (teamInfo == null) return;

        // Remove de todos os times
        for (Team team : board.getTeams()) {
            if (team.hasEntry(player.getName())) {
                team.removeEntry(player.getName());
            }
        }

        // Adiciona ao novo time - AQUI O LUCKPERMS CAPTURA A ENTRADA DO TIME
        Team team = board.getTeam(teamInfo.getInternalName());
        if (team == null) {
            createTeam(teamInfo.getKey(), teamInfo.getColor(), teamInfo.getPrefix());
            team = board.getTeam(teamInfo.getInternalName());
        }

        if (team != null) {
            team.addEntry(player.getName());
        }

        // Aplica visualmente
        applyTeam(player);

        // Salva se necessário
        if (save) {
            plugin.getConfig().set("players." + player.getName(), teamInfo.getKey());
            plugin.saveConfig();
        }
    }

    public TeamInfo getPlayerTeam(OfflinePlayer player) {
        if (player == null) return null;

        // Se está online, verifica no scoreboard
        if (player.isOnline() && player.getPlayer() != null) {
            return getPlayerTeam(player.getPlayer());
        }

        // Se está offline, verifica no config
        if (!plugin.getConfig().isConfigurationSection("players")) return null;
        String teamKey = plugin.getConfig().getString("players." + player.getName());
        if (teamKey == null) return null;
        return getTeamInfo(teamKey).orElse(null);
    }

    public TeamInfo getPlayerTeam(Player player) {
        if (player == null) return null;

        // Verifica primeiro no scoreboard
        Team team = board.getEntryTeam(player.getName());
        if (team != null) {
            // Extrai o nome do time do nome interno (tn_renas -> renas)
            String teamName = team.getName().replace("tn_", "");
            return getTeamInfo(teamName).orElse(null);
        }

        // Fallback: verifica no config
        if (!plugin.getConfig().isConfigurationSection("players")) return null;
        String teamKey = plugin.getConfig().getString("players." + player.getName());
        if (teamKey == null) return null;
        return getTeamInfo(teamKey).orElse(null);
    }

    public void removePlayerFromTeams(Player player) {
        if (player == null) return;

        // Remove do scoreboard
        for (Team team : board.getTeams()) {
            if (team.hasEntry(player.getName())) {
                team.removeEntry(player.getName());
            }
        }

        // Remove do config
        plugin.getConfig().set("players." + player.getName(), null);
        plugin.saveConfig();

        // Reseta visualmente
        player.setPlayerListName(player.getName());
        player.setDisplayName(player.getName());
    }

    public boolean sameTeam(Player a, Player b) {
        if (a == null || b == null) return false;

        TeamInfo ta = getPlayerTeam(a);
        TeamInfo tb = getPlayerTeam(b);
        if (ta == null || tb == null) return false;
        return ta.getInternalName().equals(tb.getInternalName());
    }

    public Optional<TeamInfo> getTeamInfo(String key) {
        if (key == null) return Optional.empty();
        return Optional.ofNullable(teams.get(key.toLowerCase(Locale.ROOT)));
    }

    public Collection<TeamInfo> getAllTeams() {
        return teams.values();
    }

    public void applyTeamsToAllOnlinePlayers() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            applyTeam(player);
        }
        plugin.getLogger().info("Times aplicados a " + Bukkit.getOnlinePlayers().size() + " jogadores online.");
    }

    public TimesN getPlugin() {
        return plugin;
    }

    public Scoreboard getScoreboard() {
        return board;
    }

    public static class TeamInfo {
        private final String key;
        private final String internalName;
        private final ChatColor color;
        private final String prefix;

        public TeamInfo(String key, String internalName, ChatColor color, String prefix) {
            this.key = key;
            this.internalName = internalName;
            this.color = color;
            this.prefix = prefix;
        }

        public String getKey() {
            return key;
        }

        public String getInternalName() {
            return internalName;
        }

        public ChatColor getColor() {
            return color;
        }

        public String getPrefix() {
            return prefix;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (obj == null || getClass() != obj.getClass()) return false;
            TeamInfo teamInfo = (TeamInfo) obj;
            return Objects.equals(internalName, teamInfo.internalName);
        }

        @Override
        public int hashCode() {
            return Objects.hash(internalName);
        }

        @Override
        public String toString() {
            return key + " (" + color + prefix + ChatColor.RESET + ")";
        }
    }
}
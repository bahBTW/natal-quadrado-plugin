package br.dev.bahbtw.timesN.pontos;

import br.dev.bahbtw.timesN.TimesN;
import br.dev.bahbtw.timesN.TeamManager;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

public class PointsManager {

    private final TimesN plugin;
    private final TeamManager teamManager;
    private final Map<UUID, Integer> points = new HashMap<>();
    private File pointsFile;
    private FileConfiguration pointsConfig;

    public PointsManager(TimesN plugin, TeamManager teamManager) {
        this.plugin = plugin;
        this.teamManager = teamManager;
        setupPointsFile();
        loadPoints();
    }

    private void setupPointsFile() {
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }

        pointsFile = new File(plugin.getDataFolder(), "points.yml");
        if (!pointsFile.exists()) {
            try {
                pointsFile.createNewFile();
                plugin.getLogger().info("Arquivo points.yml criado!");
            } catch (IOException e) {
                plugin.getLogger().severe("Erro ao criar points.yml: " + e.getMessage());
            }
        }

        pointsConfig = YamlConfiguration.loadConfiguration(pointsFile);
    }

    public void loadPoints() {
        points.clear();

        if (!pointsConfig.isConfigurationSection("pontos")) {
            return;
        }

        for (String key : pointsConfig.getConfigurationSection("pontos").getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                int value = pointsConfig.getInt("pontos." + key);
                points.put(uuid, value);
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("UUID inválido no points.yml: " + key);
            }
        }

        plugin.getLogger().info("Carregados " + points.size() + " registros de pontos.");
    }

    public void savePoints() {
        try {
            pointsConfig.set("pontos", null);
            for (Map.Entry<UUID, Integer> entry : points.entrySet()) {
                pointsConfig.set("pontos." + entry.getKey().toString(), entry.getValue());
            }
            pointsConfig.save(pointsFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Erro ao salvar points.yml: " + e.getMessage());
        }
    }

    public int getPoints(OfflinePlayer player) {
        if (player == null) return 0;
        return points.getOrDefault(player.getUniqueId(), 0);
    }

    public void addPoints(OfflinePlayer player, int amount) {
        if (player == null) return;
        int current = getPoints(player);
        points.put(player.getUniqueId(), current + amount);
        savePoints();
    }

    public void removePoints(OfflinePlayer player, int amount) {
        if (player == null) return;
        int current = getPoints(player);
        points.put(player.getUniqueId(), current - amount);
        savePoints();
    }

    public void setPoints(OfflinePlayer player, int amount) {
        if (player == null) return;
        points.put(player.getUniqueId(), amount);
        savePoints();
    }

    public List<Map.Entry<UUID, Integer>> getTopPlayers(int top) {
        return points.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                .limit(Math.max(1, top))
                .collect(Collectors.toList());
    }

    public int getTeamPoints(String teamKey) {
        if (teamKey == null || teamKey.isEmpty()) return 0;

        TeamManager.TeamInfo teamInfo = teamManager.getAllTeams().stream()
                .filter(t -> t.getKey().equalsIgnoreCase(teamKey))
                .findFirst()
                .orElse(null);

        if (teamInfo == null) return 0;

        int total = 0;

        for (UUID uuid : points.keySet()) {
            OfflinePlayer player = Bukkit.getOfflinePlayer(uuid);

            TeamManager.TeamInfo playerTeam = teamManager.getPlayerTeam(player);

            if (playerTeam != null && playerTeam.getKey().equalsIgnoreCase(teamKey)) {
                total += getPoints(player);
            }
        }

        return total;
    }

    public int getTeamPointsFast(String teamKey) {
        if (teamKey == null || teamKey.isEmpty()) return 0;

        TeamManager.TeamInfo teamInfo = teamManager.getTeamInfo(teamKey).orElse(null);
        if (teamInfo == null) return 0;

        Map<String, String> playerTeams = new HashMap<>();
        if (plugin.getConfig().isConfigurationSection("players")) {
            for (String playerName : plugin.getConfig().getConfigurationSection("players").getKeys(false)) {
                String team = plugin.getConfig().getString("players." + playerName);
                if (team != null) {
                    playerTeams.put(playerName, team);
                }
            }
        }

        int total = 0;

        for (Map.Entry<UUID, Integer> entry : points.entrySet()) {
            OfflinePlayer player = Bukkit.getOfflinePlayer(entry.getKey());
            String playerName = player.getName();

            if (playerName != null) {
                String playerTeam = playerTeams.get(playerName);
                if (playerTeam != null && playerTeam.equalsIgnoreCase(teamKey)) {
                    total += entry.getValue();
                }
            }
        }

        return total;
    }

    public TeamManager getTeamManager() {
        return teamManager;
    }

    public Map<UUID, Integer> getAllPoints() {
        return Collections.unmodifiableMap(points);
    }

    public int getPlayerRank(OfflinePlayer player) {
        if (player == null) return -1;

        List<Map.Entry<UUID, Integer>> sorted = points.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                .collect(Collectors.toList());

        for (int i = 0; i < sorted.size(); i++) {
            if (sorted.get(i).getKey().equals(player.getUniqueId())) {
                return i + 1;
            }
        }

        return -1;
    }
}
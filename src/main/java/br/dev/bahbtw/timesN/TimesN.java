package br.dev.bahbtw.timesN;

import br.dev.bahbtw.timesN.pontos.*;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;

import java.util.Objects;

public class TimesN extends JavaPlugin {

    private TeamManager teamManager;
    private PointsManager pointsManager;
    private PointsPlaceholders placeholderExpansion;
    private TeamLuckPermsListener luckPermsListener;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getLogger().info("§aTimesN iniciando...");

        try {
            // Scoreboard
            ScoreboardManager sm = Bukkit.getScoreboardManager();
            Scoreboard board = sm.getMainScoreboard();

            // Inicializa managers
            teamManager = new TeamManager(this, board);
            pointsManager = new PointsManager(this, teamManager);

            // Inicializa integração com LuckPerms (se disponível)
            initializeLuckPermsIntegration();

            // REGISTRA COMANDOS CORRETAMENTE
            registerCommands();

            // REGISTRA EVENTOS
            registerEvents();

            // PlaceholderAPI
            registerPlaceholders();

            // Aplica times a jogadores online
            applyTeamsToOnlinePlayers();

            getLogger().info("§aTimesN ativado com sucesso!");

        } catch (Exception e) {
            getLogger().severe("§cERRO CRÍTICO ao iniciar TimesN: " + e.getMessage());
            e.printStackTrace();
            Bukkit.getPluginManager().disablePlugin(this);
        }
    }

    private void initializeLuckPermsIntegration() {
        // Verifica se LuckPerms está disponível
        if (Bukkit.getPluginManager().getPlugin("LuckPerms") != null) {
            try {
                luckPermsListener = new TeamLuckPermsListener(this, teamManager);
                getLogger().info("§aIntegração com LuckPerms inicializada!");
            } catch (Exception e) {
                getLogger().warning("§cNão foi possível inicializar integração com LuckPerms: " + e.getMessage());
                luckPermsListener = null;
            }
        } else {
            getLogger().info("§7LuckPerms não encontrado. Integração desativada.");
            luckPermsListener = null;
        }
    }

    private void registerCommands() {
        try {
            // Comandos de times
            Objects.requireNonNull(getCommand("teamset")).setExecutor(new TeamSetCommand(this, teamManager));
            Objects.requireNonNull(getCommand("teamremove")).setExecutor(new TeamRemoveCommand(this, teamManager));
            Objects.requireNonNull(getCommand("aleatorizartimes")).setExecutor(new RandomizeTeamsCommand(this, teamManager));
            Objects.requireNonNull(getCommand("aleatorizarsemtime")).setExecutor(new RandomizeNoTeamCommand(this, teamManager));
            Objects.requireNonNull(getCommand("fimdodia")).setExecutor(new FimDoDiaCommand(this, pointsManager));

            // Comandos de pontos - todos em um único executor
            PointsCommands pontosCmd = new PointsCommands(this);
            Objects.requireNonNull(getCommand("points")).setExecutor(pontosCmd);
            Objects.requireNonNull(getCommand("topplayers")).setExecutor(pontosCmd);
            Objects.requireNonNull(getCommand("addpoints")).setExecutor(pontosCmd);
            Objects.requireNonNull(getCommand("removepoints")).setExecutor(pontosCmd);
            Objects.requireNonNull(getCommand("setpoints")).setExecutor(pontosCmd);
            Objects.requireNonNull(getCommand("teampoints")).setExecutor(pontosCmd);
            Objects.requireNonNull(getCommand("resetpoints")).setExecutor(pontosCmd);

            // Comando de sincronização com LuckPerms (se disponível)
            if (luckPermsListener != null) {
                if (getCommand("teamsync") != null) {
                    getCommand("teamsync").setExecutor(new TeamSyncCommand(this, teamManager, luckPermsListener));
                    getLogger().info("§aComando /teamsync registrado!");
                } else {
                    getLogger().warning("§cComando /teamsync não encontrado no plugin.yml!");
                }
            }

            // Tab completers
            Objects.requireNonNull(getCommand("points")).setTabCompleter(pontosCmd);
            Objects.requireNonNull(getCommand("addpoints")).setTabCompleter(pontosCmd);
            Objects.requireNonNull(getCommand("removepoints")).setTabCompleter(pontosCmd);
            Objects.requireNonNull(getCommand("setpoints")).setTabCompleter(pontosCmd);
            Objects.requireNonNull(getCommand("teampoints")).setTabCompleter(pontosCmd);
            Objects.requireNonNull(getCommand("topplayers")).setTabCompleter(pontosCmd);

            getLogger().info("§aTodos os comandos registrados com sucesso!");

        } catch (NullPointerException e) {
            getLogger().severe("§cERRO: Comando não encontrado no plugin.yml! Verifique se todos os comandos estão registrados.");
        } catch (Exception e) {
            getLogger().severe("§cERRO ao registrar comandos: " + e.getMessage());
        }
    }

    private void registerEvents() {
        try {
            // Eventos básicos
            Bukkit.getPluginManager().registerEvents(new PvPListener(teamManager), this);
            Bukkit.getPluginManager().registerEvents(new PlayerJoinListener(this, teamManager), this);
            Bukkit.getPluginManager().registerEvents(new ChatPrefixListener(teamManager), this);
            Bukkit.getPluginManager().registerEvents(new PointsListener(this), this);

            // Evento de LuckPerms (se disponível)
            if (luckPermsListener != null) {
                Bukkit.getPluginManager().registerEvents(luckPermsListener, this);
                getLogger().info("§aListener do LuckPerms registrado!");
            }

            getLogger().info("§aTodos os eventos registrados!");

        } catch (Exception e) {
            getLogger().severe("§cERRO ao registrar eventos: " + e.getMessage());
        }
    }

    private void registerPlaceholders() {
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            try {
                placeholderExpansion = new PointsPlaceholders(this);
                if (placeholderExpansion.register()) {
                    getLogger().info("§aPlaceholders registrados com sucesso!");
                } else {
                    getLogger().warning("§cNão foi possível registrar os placeholders.");
                }
            } catch (Exception e) {
                getLogger().warning("§cErro ao registrar placeholders: " + e.getMessage());
            }
        } else {
            getLogger().warning("§cPlaceholderAPI não encontrado.");
        }
    }

    private void applyTeamsToOnlinePlayers() {
        int count = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            try {
                teamManager.applyTeam(player);
                count++;
            } catch (Exception e) {
                getLogger().warning("§cErro ao aplicar time para " + player.getName() + ": " + e.getMessage());
            }
        }
        getLogger().info("§aTimes aplicados a " + count + " jogadores online.");
    }

    @Override
    public void onDisable() {
        getLogger().info("§cTimesN desativando...");

        try {
            if (teamManager != null) {
                teamManager.saveAllPlayerAssignments();
                getLogger().info("§aAtribuições de times salvas.");
            }
        } catch (Exception e) {
            getLogger().warning("§cErro ao salvar atribuições de times: " + e.getMessage());
        }

        try {
            if (pointsManager != null) {
                pointsManager.savePoints();
                getLogger().info("§aPontos salvos.");
            }
        } catch (Exception e) {
            getLogger().warning("§cErro ao salvar pontos: " + e.getMessage());
        }

        try {
            if (placeholderExpansion != null) {
                placeholderExpansion.unregister();
                getLogger().info("§aPlaceholders desregistrados.");
            }
        } catch (Exception e) {
            getLogger().warning("§cErro ao desregistrar placeholders: " + e.getMessage());
        }

        getLogger().info("§cTimesN desativado.");
    }

    public TeamManager getTeamManager() {
        return teamManager;
    }

    public PointsManager getPointsManager() {
        return pointsManager;
    }

    public TeamLuckPermsListener getLuckPermsListener() {
        return luckPermsListener;
    }
}
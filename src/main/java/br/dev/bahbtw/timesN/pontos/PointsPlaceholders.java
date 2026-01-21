package br.dev.bahbtw.timesN.pontos;

import br.dev.bahbtw.timesN.TimesN;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class PointsPlaceholders extends PlaceholderExpansion {

    private final TimesN plugin;
    private final PointsManager pm;

    public PointsPlaceholders(TimesN plugin) {
        this.plugin = plugin;
        this.pm = plugin.getPointsManager();
    }

    @Override
    public @NotNull String getIdentifier() {
        return "timesn";
    }

    @Override
    public @NotNull String getAuthor() {
        return "bahbtw";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer player, @NotNull String identifier) {
        if (identifier == null) return "";

        // Pontos individuais do jogador
        if (identifier.equalsIgnoreCase("player_pontos")) {
            return String.valueOf(pm.getPoints(player));
        }

        // Ranking do jogador
        if (identifier.equalsIgnoreCase("player_ranking")) {
            int rank = pm.getPlayerRank(player);
            return rank > 0 ? String.valueOf(rank) : "N/A";
        }

        // Pontos totais de um time - CORRIGIDO para placeholder %timesn_team_points_<time>%
        if (identifier.startsWith("team_pontos_")) {
            String teamKey = identifier.substring("team_pontos_".length());
            return String.valueOf(pm.getTeamPoints(teamKey));
        }

        // Alias para compatibilidade com o placeholder que você mencionou
        if (identifier.startsWith("team_points_")) {
            String teamKey = identifier.substring("team_points_".length());
            return String.valueOf(pm.getTeamPoints(teamKey));
        }

        return null;
    }
}
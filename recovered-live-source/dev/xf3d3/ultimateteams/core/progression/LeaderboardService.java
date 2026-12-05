/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.core.progression;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.core.model.CoreModels;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

public final class LeaderboardService {
    private final UltimateTeams plugin;
    private volatile List<CoreModels.LeaderboardEntry> prestige = List.of();
    private volatile List<CoreModels.LeaderboardEntry> season = List.of();
    private final AtomicLong expires = new AtomicLong();

    public LeaderboardService(UltimateTeams plugin) {
        this.plugin = plugin;
    }

    public List<CoreModels.LeaderboardEntry> prestige() {
        this.refreshIfExpired();
        return this.prestige;
    }

    public List<CoreModels.LeaderboardEntry> season() {
        this.refreshIfExpired();
        return this.season;
    }

    public void invalidate() {
        this.expires.set(0L);
    }

    public void refresh() {
        try {
            this.prestige = this.plugin.getCoreRepository().leaderboard(false, 100);
            this.season = this.plugin.getCoreRepository().leaderboard(true, 100);
            this.expires.set(System.currentTimeMillis() + (long)this.plugin.getCoreConfig().leaderboardCacheSeconds() * 1000L);
        }
        catch (SQLException ex) {
            this.plugin.getLogger().warning("Leaderboard refresh failed: " + ex.getMessage());
        }
    }

    private void refreshIfExpired() {
        if (System.currentTimeMillis() > this.expires.get()) {
            this.plugin.runAsync(task -> this.refresh());
        }
    }

    public int prestigeRank(int teamId) {
        List<CoreModels.LeaderboardEntry> rows = this.prestige();
        return rows.stream().filter(e -> e.teamId() == teamId).mapToInt(CoreModels.LeaderboardEntry::rank).findFirst().orElse(0);
    }

    public int seasonRank(int teamId) {
        return this.season().stream().filter(e -> e.teamId() == teamId).mapToInt(CoreModels.LeaderboardEntry::rank).findFirst().orElse(0);
    }
}


package dev.xf3d3.ultimateteams.core.progression;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.core.model.CoreModels.LeaderboardEntry;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

public final class LeaderboardService {
    private final UltimateTeams plugin;private volatile List<LeaderboardEntry> prestige=List.of(),season=List.of();private final AtomicLong expires=new AtomicLong();
    public LeaderboardService(UltimateTeams plugin){this.plugin=plugin;}
    public List<LeaderboardEntry> prestige(){refreshIfExpired();return prestige;}public List<LeaderboardEntry> season(){refreshIfExpired();return season;}
    public void invalidate(){expires.set(0);}public void refresh(){try{prestige=plugin.getCoreRepository().leaderboard(false,100);season=plugin.getCoreRepository().leaderboard(true,100);expires.set(System.currentTimeMillis()+plugin.getCoreConfig().leaderboardCacheSeconds()*1000L);}catch(SQLException ex){plugin.getLogger().warning("Leaderboard refresh failed: "+ex.getMessage());}}
    private void refreshIfExpired(){if(System.currentTimeMillis()>expires.get())plugin.runAsync(task->refresh());}
    public int prestigeRank(int teamId){List<LeaderboardEntry> rows=prestige();return rows.stream().filter(e->e.teamId()==teamId).mapToInt(LeaderboardEntry::rank).findFirst().orElse(0);}public int seasonRank(int teamId){return season().stream().filter(e->e.teamId()==teamId).mapToInt(LeaderboardEntry::rank).findFirst().orElse(0);}
}

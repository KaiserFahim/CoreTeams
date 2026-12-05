package dev.xf3d3.ultimateteams.core.progression;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.core.model.CoreModels.*;
import org.bukkit.command.CommandSender;
import java.sql.*;
import java.util.UUID;
import java.util.function.Consumer;

public final class SeasonService {
    private final UltimateTeams plugin;
    public SeasonService(UltimateTeams plugin){this.plugin=plugin;}

    public void archiveAndReset(CommandSender actor,Consumer<Boolean> callback){
        String correlation=UUID.randomUUID().toString(),season=plugin.getCoreConfig().currentSeason();
        plugin.runAsync(task->{
            boolean ok=false;
            try(Connection c=plugin.getCoreRepository().connection()){
                c.setAutoCommit(false);
                try{
                    try(PreparedStatement exists=c.prepareStatement("SELECT season_id FROM coreteams_season_runs WHERE season_id=?")){
                        exists.setString(1,season);try(ResultSet r=exists.executeQuery()){if(r.next()){c.rollback();plugin.runSync(sync->callback.accept(false));return;}}
                    }
                    long now=System.currentTimeMillis();
                    try(PreparedStatement marker=c.prepareStatement("INSERT INTO coreteams_season_runs(season_id,archived_at,actor_uuid,correlation_id) VALUES(?,?,?,?)")){
                        marker.setString(1,season);marker.setLong(2,now);
                        if(actor instanceof org.bukkit.entity.Player player)marker.setString(3,player.getUniqueId().toString());else marker.setNull(3,Types.VARCHAR);
                        marker.setString(4,correlation);marker.executeUpdate();
                    }
                    try(PreparedStatement read=c.prepareStatement("SELECT p.team_id,p.season_points,p.prestige_level,(SELECT COALESCE(SUM(o.completed_count),0) FROM coreteams_objectives o WHERE o.team_id=p.team_id) objectives FROM coreteams_progress p");
                        ResultSet r=read.executeQuery();
                        PreparedStatement insert=c.prepareStatement("INSERT INTO coreteams_season_archive(season_id,team_id,points,objectives,prestige,archived_at) VALUES(?,?,?,?,?,?)")){
                        while(r.next()){insert.setString(1,season);insert.setInt(2,r.getInt(1));insert.setLong(3,r.getLong(2));insert.setInt(4,r.getInt(4));insert.setInt(5,r.getInt(3));insert.setLong(6,now);insert.executeUpdate();}
                    }
                    try(PreparedStatement reset=c.prepareStatement("UPDATE coreteams_progress SET season_points=0,state_version=state_version+1")){reset.executeUpdate();}
                    try(PreparedStatement resetObjectives=c.prepareStatement("DELETE FROM coreteams_objectives")){resetObjectives.executeUpdate();}
                    AuditEvent event=AuditEvent.builder(Category.ADMIN,"SEASON_RESET").server(plugin.getCoreConfig().serverId())
                            .actor(plugin.getAuditService().actorType(actor),actor instanceof org.bukkit.entity.Player p?p.getUniqueId():null,actor.getName())
                            .metadata("{\"season\":\""+season+"\",\"objectivesReset\":true}").correlation(correlation).build();
                    plugin.getCoreRepository().insertAudit(c,event);c.commit();ok=true;
                }catch(Exception ex){c.rollback();throw ex;}finally{c.setAutoCommit(true);}
            }catch(Exception ex){plugin.getAuditService().system(Category.SYSTEM,"SEASON_RESET",Outcome.FAILED,Severity.CRITICAL,null,correlation,null,ex.getMessage());}
            if(ok){for(var team:plugin.getTeamStorageUtil().getTeams())try{plugin.getPrestigeService().prime(plugin.getCoreRepository().progress(team.getId()));}catch(Exception ignored){}plugin.getLeaderboardService().invalidate();}
            boolean result=ok;plugin.runSync(sync->callback.accept(result));
        });
    }
}

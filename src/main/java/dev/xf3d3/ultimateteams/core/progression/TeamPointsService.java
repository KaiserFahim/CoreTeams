package dev.xf3d3.ultimateteams.core.progression;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.api.events.TeamPointsChangeEvent;
import dev.xf3d3.ultimateteams.core.model.CoreModels.*;
import dev.xf3d3.ultimateteams.models.Team;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import java.sql.SQLException;
import java.util.UUID;
import java.util.function.Consumer;

public final class TeamPointsService {
    private final UltimateTeams plugin;
    public TeamPointsService(UltimateTeams plugin){this.plugin=plugin;}
    public void add(Team team,long amount,boolean season,String source,String eventId,String reason,CommandSender actor,Consumer<Boolean> callback){String correlation=UUID.randomUUID().toString();UUID actorId=actor instanceof Player p?p.getUniqueId():null;String scope=season?"SEASON":"LIFETIME";plugin.runAsync(task->{boolean success=false;try{success=plugin.getCoreRepository().pointGrant(team.getId(),amount,scope,source,eventId,reason,actorId,correlation);if(success)plugin.getPrestigeService().prime(plugin.getCoreRepository().progress(team.getId()));plugin.getAuditService().log(Category.POINTS,success?"POINTS_CHANGED":"DUPLICATE_POINT_EVENT",success?Outcome.SUCCESS:Outcome.DENIED,success?Severity.INFO:Severity.WARN,actor,team,null,correlation,"{\"delta\":"+amount+",\"scope\":\""+scope+"\"}",success?null:"DUPLICATE_EVENT",null);}catch(SQLException ex){plugin.getAuditService().system(Category.POINTS,"POINTS_CHANGED",Outcome.FAILED,Severity.CRITICAL,team,correlation,null,ex.getMessage());}boolean result=success;plugin.runSync(sync->{if(result)Bukkit.getPluginManager().callEvent(new TeamPointsChangeEvent(team.getId(),team.getName(),amount,scope,source,eventId,correlation));callback.accept(result);});});}
}

package dev.xf3d3.ultimateteams.core.progression;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.api.events.TeamObjectiveCompleteEvent;
import dev.xf3d3.ultimateteams.core.config.CoreConfigManager.ObjectiveDefinition;
import dev.xf3d3.ultimateteams.core.model.CoreModels.*;
import dev.xf3d3.ultimateteams.models.Team;
import org.bukkit.Bukkit;
import org.bukkit.Statistic;
import org.bukkit.command.CommandSender;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.sql.SQLException;
import java.util.UUID;
import java.util.function.Consumer;

public final class ObjectiveService {
    private final UltimateTeams plugin;
    public ObjectiveService(UltimateTeams plugin){this.plugin=plugin;}

    /** Snapshots Bukkit-owned statistics on the server thread, then evaluates configured safe objectives off-thread. */
    public void evaluateAutomaticObjectives(){
        if(!plugin.getCoreConfig().objectiveEvaluationEnabled())return;
        List<Snapshot> snapshots=new ArrayList<>();
        for(Team team:plugin.getTeamStorageUtil().getTeams()){
            Progress progress=plugin.getPrestigeService().progress(team);
            long playtimeTicks=0;
            for(UUID member:team.getMembers().keySet())playtimeTicks+=Bukkit.getOfflinePlayer(member).getStatistic(Statistic.PLAY_ONE_MINUTE);
            snapshots.add(new Snapshot(team,plugin.getPrestigeService().eligibleMembers(team,progress),playtimeTicks/20D/60D/60D,
                    Duration.ofMillis(System.currentTimeMillis()-progress.createdAt()).toHours(),progress));
        }
        plugin.runAsync(task->{
            List<Candidate> candidates=new ArrayList<>();
            Set<String> majorIds=new HashSet<>();
            plugin.getCoreConfig().objectives().values().stream().filter(ObjectiveDefinition::major).forEach(o->majorIds.add(o.id()));
            for(Snapshot snapshot:snapshots)try{
                int completed=plugin.getCoreRepository().completedObjectives(snapshot.team().getId());
                int major=plugin.getCoreRepository().majorObjectives(snapshot.team().getId(),majorIds);
                for(ObjectiveDefinition objective:plugin.getCoreConfig().objectives().values()){
                    if(objective.repeatable()||objective.type()==dev.xf3d3.ultimateteams.core.config.CoreConfigManager.ObjectiveType.MANUAL_ACHIEVEMENT)continue;
                    if(plugin.getCoreRepository().objectiveCompletedCount(snapshot.team().getId(),objective.id())>0)continue;
                    double value=switch(objective.type()){
                        case TEAM_AGE->snapshot.ageHours();
                        case ELIGIBLE_MEMBER_COUNT->snapshot.eligibleMembers();
                        case LIFETIME_TEAM_POINTS->snapshot.progress().lifetimePoints();
                        case SEASON_TEAM_POINTS->snapshot.progress().seasonPoints();
                        case COMPLETED_OBJECTIVE_COUNT->completed;
                        case MAJOR_ACHIEVEMENT_COUNT->major;
                        case PLAYTIME_TOTAL->snapshot.playtimeHours();
                        case MANUAL_ACHIEVEMENT->0;
                    };
                    if(value>=objective.target())candidates.add(new Candidate(snapshot.team(),objective.id()));
                }
            }catch(SQLException ex){plugin.getLogger().warning("Objective evaluation failed for "+snapshot.team().getName()+": "+ex.getMessage());}
            plugin.runSync(sync->candidates.forEach(candidate->complete(candidate.team(),candidate.objectiveId(),"auto:"+plugin.getCoreConfig().currentSeason()+":"+candidate.objectiveId(),Bukkit.getConsoleSender(),ignored->{})));
        });
    }

    public void complete(Team team,String id,String eventId,CommandSender actor,Consumer<Boolean> callback){ObjectiveDefinition objective=plugin.getCoreConfig().objectives().get(id);if(objective==null){callback.accept(false);return;}String correlation=UUID.randomUUID().toString(),actorName=actor.getName();UUID actorId=actor instanceof org.bukkit.entity.Player p?p.getUniqueId():null;ActorType actorType=plugin.getAuditService().actorType(actor);AuditEvent successAudit=AuditEvent.builder(Category.OBJECTIVE,"OBJECTIVE_COMPLETED").server(plugin.getCoreConfig().serverId()).actor(actorType,actorId,actorName).team(team.getId(),team.getName()).metadata("{\"objective\":\""+id+"\",\"points\":"+objective.points()+"}").correlation(correlation).build();plugin.runAsync(task->{boolean success=false;try{int limit=objective.repeatable()?objective.repeatLimitPerSeason():1;success=plugin.getCoreRepository().completeObjective(team.getId(),id,eventId,limit,objective.points(),actorId,correlation,successAudit);if(success)plugin.getPrestigeService().prime(plugin.getCoreRepository().progress(team.getId()));else plugin.getAuditService().log(Category.OBJECTIVE,"OBJECTIVE_DUPLICATE",Outcome.DENIED,Severity.WARN,actor,team,null,correlation,"{\"objective\":\""+id+"\",\"points\":"+objective.points()+"}","NOT_REPEATABLE_OR_DUPLICATE",null);}catch(SQLException ex){plugin.getAuditService().system(Category.OBJECTIVE,"OBJECTIVE_COMPLETED",Outcome.FAILED,Severity.CRITICAL,team,correlation,null,ex.getMessage());}boolean result=success;plugin.runSync(sync->{if(result)Bukkit.getPluginManager().callEvent(new TeamObjectiveCompleteEvent(team.getId(),team.getName(),id,objective.points(),eventId,correlation));callback.accept(result);});});}
    private record Snapshot(Team team,int eligibleMembers,double playtimeHours,long ageHours,Progress progress){}
    private record Candidate(Team team,String objectiveId){}
}

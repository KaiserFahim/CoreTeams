package dev.xf3d3.ultimateteams.core.audit;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.api.events.*;
import dev.xf3d3.ultimateteams.core.model.CoreModels.*;
import dev.xf3d3.ultimateteams.models.Team;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import java.util.UUID;

/** Bridges upstream UltimateTeams lifecycle events into immutable CoreTeams history. */
public final class CoreAuditListener implements Listener {
    private final UltimateTeams plugin;public CoreAuditListener(UltimateTeams plugin){this.plugin=plugin;}
    private void log(Category category,String action,Player actor,Team team,String metadata){plugin.runAsync(task->plugin.getAuditService().log(category,action,Outcome.SUCCESS,Severity.INFO,actor,team,null,UUID.randomUUID().toString(),metadata,null,null));}
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void created(TeamCreateEvent e){log(Category.TEAM,"TEAM_CREATED",e.getUser(),e.getTeam(),null);}
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void joined(TeamMemberJoinEvent e){log(Category.MEMBER,"MEMBER_JOIN_REQUEST_ACCEPTED",e.getNewMember(),e.getTeam(),"{\"reason\":\""+e.getJoinReason()+"\"}");}
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void left(TeamMemberLeaveEvent e){OfflinePlayer target=Bukkit.getOfflinePlayer(e.getOldMember());plugin.getEligibilityService().memberLeft(e.getTeam().getId(),e.getOldMember());plugin.runAsync(task->{try{plugin.getCoreRepository().memberHistory(e.getTeam().getId(),e.getOldMember(),target.getName(),e.getLeaveReason().name(),"MEMBER",null,e.getOldMember());}catch(Exception ignored){}AuditEvent event=AuditEvent.builder(Category.MEMBER,"MEMBER_"+e.getLeaveReason()).server(plugin.getCoreConfig().serverId()).actor(ActorType.PLAYER,e.getOldMember(),target.getName()).team(e.getTeam().getId(),e.getTeam().getName()).target(e.getOldMember(),target.getName()).metadata("{\"reason\":\""+e.getLeaveReason()+"\"}").build();plugin.getCoreRepository().insertAudit(event);});}
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void transfer(TeamTransferOwnershipEvent e){OfflinePlayer next=Bukkit.getOfflinePlayer(e.getNewOwner());AuditEvent event=AuditEvent.builder(Category.MEMBER,"OWNER_TRANSFERRED").server(plugin.getCoreConfig().serverId()).actor(ActorType.PLAYER,e.getOldOwner(),Bukkit.getOfflinePlayer(e.getOldOwner()).getName()).team(e.getTeam().getId(),e.getTeam().getName()).target(e.getNewOwner(),next.getName()).build();plugin.runAsync(task->plugin.getCoreRepository().insertAudit(event));}
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void warpSet(TeamWarpSetEvent e){log(Category.TEAM,"WARP_SET",e.getUser(),e.getTeam(),"{\"warp\":\""+e.getTeamWarp().getName()+"\"}");}
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void warpDeleted(TeamWarpDeleteEvent e){log(Category.TEAM,"WARP_DELETED",e.getUser(),e.getTeam(),null);}
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void homeSet(TeamHomeCreateEvent e){log(Category.TEAM,"HOME_SET",e.getUser(),e.getTeam(),null);}
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void homeDelete(TeamHomeDeleteEvent e){log(Category.TEAM,"HOME_DELETED",e.getUser(),e.getTeam(),null);}
}

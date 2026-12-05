/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.core.audit;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.api.events.TeamCreateEvent;
import dev.xf3d3.ultimateteams.api.events.TeamHomeCreateEvent;
import dev.xf3d3.ultimateteams.api.events.TeamHomeDeleteEvent;
import dev.xf3d3.ultimateteams.api.events.TeamMemberJoinEvent;
import dev.xf3d3.ultimateteams.api.events.TeamMemberLeaveEvent;
import dev.xf3d3.ultimateteams.api.events.TeamTransferOwnershipEvent;
import dev.xf3d3.ultimateteams.api.events.TeamWarpDeleteEvent;
import dev.xf3d3.ultimateteams.api.events.TeamWarpSetEvent;
import dev.xf3d3.ultimateteams.core.model.CoreModels;
import dev.xf3d3.ultimateteams.models.Team;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

public final class CoreAuditListener
implements Listener {
    private final UltimateTeams plugin;

    public CoreAuditListener(UltimateTeams plugin) {
        this.plugin = plugin;
    }

    private void log(CoreModels.Category category, String action, Player actor, Team team, String metadata) {
        this.plugin.runAsync(task -> this.plugin.getAuditService().log(category, action, CoreModels.Outcome.SUCCESS, CoreModels.Severity.INFO, (CommandSender)actor, team, null, UUID.randomUUID().toString(), metadata, null, null));
    }

    @EventHandler(priority=EventPriority.MONITOR, ignoreCancelled=true)
    public void created(TeamCreateEvent e) {
        this.log(CoreModels.Category.TEAM, "TEAM_CREATED", e.getUser(), e.getTeam(), null);
    }

    @EventHandler(priority=EventPriority.MONITOR, ignoreCancelled=true)
    public void joined(TeamMemberJoinEvent e) {
        this.log(CoreModels.Category.MEMBER, "MEMBER_JOIN_REQUEST_ACCEPTED", e.getNewMember(), e.getTeam(), "{\"reason\":\"" + String.valueOf((Object)e.getJoinReason()) + "\"}");
    }

    @EventHandler(priority=EventPriority.MONITOR, ignoreCancelled=true)
    public void left(TeamMemberLeaveEvent e) {
        OfflinePlayer target = Bukkit.getOfflinePlayer((UUID)e.getOldMember());
        this.plugin.getEligibilityService().memberLeft(e.getTeam().getId(), e.getOldMember());
        this.plugin.runAsync(task -> {
            try {
                this.plugin.getCoreRepository().memberHistory(e.getTeam().getId(), e.getOldMember(), target.getName(), e.getLeaveReason().name(), "MEMBER", null, e.getOldMember());
            }
            catch (Exception exception) {
                // empty catch block
            }
            CoreModels.AuditEvent event = CoreModels.AuditEvent.builder(CoreModels.Category.MEMBER, "MEMBER_" + String.valueOf((Object)e.getLeaveReason())).server(this.plugin.getCoreConfig().serverId()).actor(CoreModels.ActorType.PLAYER, e.getOldMember(), target.getName()).team(e.getTeam().getId(), e.getTeam().getName()).target(e.getOldMember(), target.getName()).metadata("{\"reason\":\"" + String.valueOf((Object)e.getLeaveReason()) + "\"}").build();
            this.plugin.getCoreRepository().insertAudit(event);
        });
    }

    @EventHandler(priority=EventPriority.MONITOR, ignoreCancelled=true)
    public void transfer(TeamTransferOwnershipEvent e) {
        OfflinePlayer next = Bukkit.getOfflinePlayer((UUID)e.getNewOwner());
        CoreModels.AuditEvent event = CoreModels.AuditEvent.builder(CoreModels.Category.MEMBER, "OWNER_TRANSFERRED").server(this.plugin.getCoreConfig().serverId()).actor(CoreModels.ActorType.PLAYER, e.getOldOwner(), Bukkit.getOfflinePlayer((UUID)e.getOldOwner()).getName()).team(e.getTeam().getId(), e.getTeam().getName()).target(e.getNewOwner(), next.getName()).build();
        this.plugin.runAsync(task -> this.plugin.getCoreRepository().insertAudit(event));
    }

    @EventHandler(priority=EventPriority.MONITOR, ignoreCancelled=true)
    public void warpSet(TeamWarpSetEvent e) {
        this.log(CoreModels.Category.TEAM, "WARP_SET", e.getUser(), e.getTeam(), "{\"warp\":\"" + e.getTeamWarp().getName() + "\"}");
    }

    @EventHandler(priority=EventPriority.MONITOR, ignoreCancelled=true)
    public void warpDeleted(TeamWarpDeleteEvent e) {
        this.log(CoreModels.Category.TEAM, "WARP_DELETED", e.getUser(), e.getTeam(), null);
    }

    @EventHandler(priority=EventPriority.MONITOR, ignoreCancelled=true)
    public void homeSet(TeamHomeCreateEvent e) {
        this.log(CoreModels.Category.TEAM, "HOME_SET", e.getUser(), e.getTeam(), null);
    }

    @EventHandler(priority=EventPriority.MONITOR, ignoreCancelled=true)
    public void homeDelete(TeamHomeDeleteEvent e) {
        this.log(CoreModels.Category.TEAM, "HOME_DELETED", e.getUser(), e.getTeam(), null);
    }
}


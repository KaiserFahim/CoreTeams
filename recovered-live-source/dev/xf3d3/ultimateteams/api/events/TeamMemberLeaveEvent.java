/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.api.events;

import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.models.Team;
import java.util.UUID;
import lombok.Generated;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class TeamMemberLeaveEvent
extends Event
implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private boolean isCancelled = false;
    private final UUID oldMember;
    private final Team team;
    private final LeaveReason leaveReason;

    public TeamMemberLeaveEvent(UUID oldMember, Team team, LeaveReason leaveReason) {
        this.oldMember = oldMember;
        this.team = team;
        this.leaveReason = leaveReason;
    }

    @NotNull
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    public boolean isCancelled() {
        return this.isCancelled;
    }

    public void setCancelled(boolean b) {
        this.isCancelled = b;
    }

    @Generated
    public UUID getOldMember() {
        return this.oldMember;
    }

    @Generated
    public Team getTeam() {
        return this.team;
    }

    @Generated
    public LeaveReason getLeaveReason() {
        return this.leaveReason;
    }

    public static enum LeaveReason {
        MEMBER_LEFT,
        EVICTED;

    }
}


/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.api.events;

import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.models.Team;
import lombok.Generated;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class TeamMemberJoinEvent
extends Event
implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private boolean isCancelled = false;
    private final Player newMember;
    private final Team team;
    private final JoinReason joinReason;

    public TeamMemberJoinEvent(Player newMember, Team team, JoinReason joinReason) {
        this.newMember = newMember;
        this.team = team;
        this.joinReason = joinReason;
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
    public Player getNewMember() {
        return this.newMember;
    }

    @Generated
    public Team getTeam() {
        return this.team;
    }

    @Generated
    public JoinReason getJoinReason() {
        return this.joinReason;
    }

    public static enum JoinReason {
        ACCEPT_INVITE,
        ADMIN_ACTION;

    }
}


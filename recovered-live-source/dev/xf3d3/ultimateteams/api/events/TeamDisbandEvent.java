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

public class TeamDisbandEvent
extends Event
implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private boolean isCancelled = false;
    private final Player teamOwner;
    private final Team team;

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    public TeamDisbandEvent(@NotNull Player teamOwner, @NotNull Team team) {
        this.teamOwner = teamOwner;
        this.team = team;
    }

    @NotNull
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public boolean isCancelled() {
        return this.isCancelled;
    }

    public void setCancelled(boolean b) {
        this.isCancelled = b;
    }

    @Generated
    public Player getTeamOwner() {
        return this.teamOwner;
    }

    @Generated
    public Team getTeam() {
        return this.team;
    }
}


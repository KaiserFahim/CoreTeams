/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.api.events;

import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.models.Team;
import java.util.UUID;
import lombok.Generated;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class TeamAllyAddEvent
extends Event
implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private boolean isCancelled = false;
    private final Player user;
    private final Team team;
    private final UUID allyTeamOwner;
    private final Team allyTeam;

    public TeamAllyAddEvent(@NotNull Player createdBy, @NotNull Team team, @NotNull Team allyTeam, @NotNull UUID allyClanCreatedBy) {
        this.user = createdBy;
        this.team = team;
        this.allyTeamOwner = allyClanCreatedBy;
        this.allyTeam = allyTeam;
    }

    public boolean isCancelled() {
        return this.isCancelled;
    }

    public void setCancelled(boolean b) {
        this.isCancelled = b;
    }

    @NotNull
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Generated
    public Player getUser() {
        return this.user;
    }

    @Generated
    public Team getTeam() {
        return this.team;
    }

    @Generated
    public UUID getAllyTeamOwner() {
        return this.allyTeamOwner;
    }

    @Generated
    public Team getAllyTeam() {
        return this.allyTeam;
    }
}


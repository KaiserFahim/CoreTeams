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

public class TeamAllyRemoveEvent
extends Event
implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private boolean isCancelled = false;
    private final Player user;
    private final Team team;
    private final UUID exAllyTeamOwner;
    private final Team exAllyTeam;

    public TeamAllyRemoveEvent(@NotNull Player teamOwner, @NotNull Team team, @NotNull Team exAllyTeam, @NotNull UUID exAllyTeamOwner) {
        this.user = teamOwner;
        this.team = team;
        this.exAllyTeamOwner = exAllyTeamOwner;
        this.exAllyTeam = exAllyTeam;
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
    public UUID getExAllyTeamOwner() {
        return this.exAllyTeamOwner;
    }

    @Generated
    public Team getExAllyTeam() {
        return this.exAllyTeam;
    }
}


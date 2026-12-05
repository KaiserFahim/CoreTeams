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

public class TeamEnemyRemoveEvent
extends Event
implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private boolean isCancelled = false;
    private final Player user;
    private final Team team;
    private final UUID exEnemyTeamOwner;
    private final Team exEnemyTeam;

    public TeamEnemyRemoveEvent(@NotNull Player user, @NotNull Team team, @NotNull Team exEnemyTeam, @NotNull UUID exEnemyTeamOwner) {
        this.user = user;
        this.team = team;
        this.exEnemyTeamOwner = exEnemyTeamOwner;
        this.exEnemyTeam = exEnemyTeam;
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
    public UUID getExEnemyTeamOwner() {
        return this.exEnemyTeamOwner;
    }

    @Generated
    public Team getExEnemyTeam() {
        return this.exEnemyTeam;
    }
}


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

public class TeamEnemyAddEvent
extends Event
implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private boolean isCancelled = false;
    private final Player user;
    private final Team team;
    private final UUID enemyTeamOwner;
    private final Team enemyTeam;

    public TeamEnemyAddEvent(@NotNull Player user, @NotNull Team team, @NotNull Team enemyTeam, @NotNull UUID enemyTeamOwner) {
        this.user = user;
        this.team = team;
        this.enemyTeamOwner = enemyTeamOwner;
        this.enemyTeam = enemyTeam;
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
    public UUID getEnemyTeamOwner() {
        return this.enemyTeamOwner;
    }

    @Generated
    public Team getEnemyTeam() {
        return this.enemyTeam;
    }
}


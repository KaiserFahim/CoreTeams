/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.api.events;

import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.models.Team;
import lombok.Generated;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class TeamFriendlyFireEvent
extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player attackingPlayer;
    private final Player victimPlayer;
    private final Team attackingTeam;
    private final Team victimTeam;

    public TeamFriendlyFireEvent(@NotNull Player attackingPlayer, @NotNull Player victimPlayer, @NotNull Team attackingTeam, @NotNull Team victimTeam) {
        this.attackingPlayer = attackingPlayer;
        this.victimPlayer = victimPlayer;
        this.attackingTeam = attackingTeam;
        this.victimTeam = victimTeam;
    }

    @NotNull
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Generated
    public Player getAttackingPlayer() {
        return this.attackingPlayer;
    }

    @Generated
    public Player getVictimPlayer() {
        return this.victimPlayer;
    }

    @Generated
    public Team getAttackingTeam() {
        return this.attackingTeam;
    }

    @Generated
    public Team getVictimTeam() {
        return this.victimTeam;
    }
}


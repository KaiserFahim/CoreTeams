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

public class TeamBankDepositEvent
extends Event
implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private boolean isCancelled = false;
    private final Player user;
    private final Team team;
    private final double previousBalance;
    private final double newBalance;

    public TeamBankDepositEvent(@NotNull Player user, @NotNull Team team, double previousBalance, double newBalance) {
        this.user = user;
        this.team = team;
        this.previousBalance = previousBalance;
        this.newBalance = newBalance;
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
    public double getPreviousBalance() {
        return this.previousBalance;
    }

    @Generated
    public double getNewBalance() {
        return this.newBalance;
    }
}


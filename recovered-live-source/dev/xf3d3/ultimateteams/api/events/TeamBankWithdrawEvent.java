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

public class TeamBankWithdrawEvent
extends Event
implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private boolean isCancelled = false;
    private final Player createdBy;
    private final Team playerTeam;
    private final double previousBalance;
    private final double newBalance;

    public TeamBankWithdrawEvent(@NotNull Player createdBy, @NotNull Team playerTeam, double previousBalance, double newBalance) {
        this.createdBy = createdBy;
        this.playerTeam = playerTeam;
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
    public Player getCreatedBy() {
        return this.createdBy;
    }

    @Generated
    public Team getPlayerTeam() {
        return this.playerTeam;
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


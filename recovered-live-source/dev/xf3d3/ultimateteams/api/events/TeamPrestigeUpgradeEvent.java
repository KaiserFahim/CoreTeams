/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.api.events;

import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import java.math.BigDecimal;
import java.util.UUID;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public final class TeamPrestigeUpgradeEvent
extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final int teamId;
    private final int fromLevel;
    private final int toLevel;
    private final String teamName;
    private final String correlationId;
    private final UUID leaderUuid;
    private final BigDecimal cost;
    private final BigDecimal balanceAfter;

    public TeamPrestigeUpgradeEvent(int teamId, String teamName, int fromLevel, int toLevel, BigDecimal cost, BigDecimal balanceAfter, UUID leaderUuid, String correlationId) {
        this.teamId = teamId;
        this.teamName = teamName;
        this.fromLevel = fromLevel;
        this.toLevel = toLevel;
        this.cost = cost;
        this.balanceAfter = balanceAfter;
        this.leaderUuid = leaderUuid;
        this.correlationId = correlationId;
    }

    public int getTeamId() {
        return this.teamId;
    }

    public String getTeamName() {
        return this.teamName;
    }

    public int getFromLevel() {
        return this.fromLevel;
    }

    public int getToLevel() {
        return this.toLevel;
    }

    public BigDecimal getCost() {
        return this.cost;
    }

    public BigDecimal getBalanceAfter() {
        return this.balanceAfter;
    }

    public UUID getLeaderUuid() {
        return this.leaderUuid;
    }

    public String getCorrelationId() {
        return this.correlationId;
    }

    @NotNull
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}


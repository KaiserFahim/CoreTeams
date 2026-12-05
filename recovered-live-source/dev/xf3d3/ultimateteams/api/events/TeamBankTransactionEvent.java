/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.api.events;

import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import java.math.BigDecimal;
import java.util.UUID;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public final class TeamBankTransactionEvent
extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final int teamId;
    private final String teamName;
    private final String type;
    private final String correlationId;
    private final UUID actorUuid;
    private final BigDecimal amount;
    private final BigDecimal balanceBefore;
    private final BigDecimal balanceAfter;

    public TeamBankTransactionEvent(int teamId, String teamName, String type, UUID actorUuid, BigDecimal amount, BigDecimal balanceBefore, BigDecimal balanceAfter, String correlationId) {
        this.teamId = teamId;
        this.teamName = teamName;
        this.type = type;
        this.actorUuid = actorUuid;
        this.amount = amount;
        this.balanceBefore = balanceBefore;
        this.balanceAfter = balanceAfter;
        this.correlationId = correlationId;
    }

    public int getTeamId() {
        return this.teamId;
    }

    public String getTeamName() {
        return this.teamName;
    }

    public String getType() {
        return this.type;
    }

    public UUID getActorUuid() {
        return this.actorUuid;
    }

    public BigDecimal getAmount() {
        return this.amount;
    }

    public BigDecimal getBalanceBefore() {
        return this.balanceBefore;
    }

    public BigDecimal getBalanceAfter() {
        return this.balanceAfter;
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


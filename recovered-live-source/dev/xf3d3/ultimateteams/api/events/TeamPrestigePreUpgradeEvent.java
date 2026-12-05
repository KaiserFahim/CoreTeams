/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.api.events;

import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import java.math.BigDecimal;
import java.util.UUID;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public final class TeamPrestigePreUpgradeEvent
extends Event
implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private boolean cancelled;
    private final int teamId;
    private final int fromLevel;
    private final int toLevel;
    private final String teamName;
    private final String leaderName;
    private final UUID leaderUuid;
    private final BigDecimal cost;

    public TeamPrestigePreUpgradeEvent(int teamId, String teamName, int fromLevel, int toLevel, BigDecimal cost, UUID leaderUuid, String leaderName) {
        this.teamId = teamId;
        this.teamName = teamName;
        this.fromLevel = fromLevel;
        this.toLevel = toLevel;
        this.cost = cost;
        this.leaderUuid = leaderUuid;
        this.leaderName = leaderName;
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

    public UUID getLeaderUuid() {
        return this.leaderUuid;
    }

    public String getLeaderName() {
        return this.leaderName;
    }

    public boolean isCancelled() {
        return this.cancelled;
    }

    public void setCancelled(boolean value) {
        this.cancelled = value;
    }

    @NotNull
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}


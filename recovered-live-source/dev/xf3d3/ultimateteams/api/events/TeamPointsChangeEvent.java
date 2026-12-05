/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.api.events;

import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public final class TeamPointsChangeEvent
extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final int teamId;
    private final String teamName;
    private final String scope;
    private final String sourceType;
    private final String sourceEventId;
    private final String correlationId;
    private final long delta;

    public TeamPointsChangeEvent(int teamId, String teamName, long delta, String scope, String sourceType, String sourceEventId, String correlationId) {
        this.teamId = teamId;
        this.teamName = teamName;
        this.delta = delta;
        this.scope = scope;
        this.sourceType = sourceType;
        this.sourceEventId = sourceEventId;
        this.correlationId = correlationId;
    }

    public int getTeamId() {
        return this.teamId;
    }

    public String getTeamName() {
        return this.teamName;
    }

    public long getDelta() {
        return this.delta;
    }

    public String getScope() {
        return this.scope;
    }

    public String getSourceType() {
        return this.sourceType;
    }

    public String getSourceEventId() {
        return this.sourceEventId;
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


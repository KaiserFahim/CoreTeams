/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.api.events;

import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public final class TeamObjectiveCompleteEvent
extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final int teamId;
    private final String teamName;
    private final String objectiveId;
    private final String sourceEventId;
    private final String correlationId;
    private final long points;

    public TeamObjectiveCompleteEvent(int teamId, String teamName, String objectiveId, long points, String sourceEventId, String correlationId) {
        this.teamId = teamId;
        this.teamName = teamName;
        this.objectiveId = objectiveId;
        this.points = points;
        this.sourceEventId = sourceEventId;
        this.correlationId = correlationId;
    }

    public int getTeamId() {
        return this.teamId;
    }

    public String getTeamName() {
        return this.teamName;
    }

    public String getObjectiveId() {
        return this.objectiveId;
    }

    public long getPoints() {
        return this.points;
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


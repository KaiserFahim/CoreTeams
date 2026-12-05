package dev.xf3d3.ultimateteams.api.events;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** Synchronous notification after an idempotent point mutation commits. */
public final class TeamPointsChangeEvent extends Event {
    private static final HandlerList HANDLERS=new HandlerList();private final int teamId;private final String teamName,scope,sourceType,sourceEventId,correlationId;private final long delta;
    public TeamPointsChangeEvent(int teamId,String teamName,long delta,String scope,String sourceType,String sourceEventId,String correlationId){this.teamId=teamId;this.teamName=teamName;this.delta=delta;this.scope=scope;this.sourceType=sourceType;this.sourceEventId=sourceEventId;this.correlationId=correlationId;}
    public int getTeamId(){return teamId;}public String getTeamName(){return teamName;}public long getDelta(){return delta;}public String getScope(){return scope;}public String getSourceType(){return sourceType;}public String getSourceEventId(){return sourceEventId;}public String getCorrelationId(){return correlationId;}@Override public @NotNull HandlerList getHandlers(){return HANDLERS;}public static HandlerList getHandlerList(){return HANDLERS;}
}

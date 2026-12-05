package dev.xf3d3.ultimateteams.api.events;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** Synchronous notification after objective state, points, and audit commit together. */
public final class TeamObjectiveCompleteEvent extends Event {
    private static final HandlerList HANDLERS=new HandlerList();private final int teamId;private final String teamName,objectiveId,sourceEventId,correlationId;private final long points;
    public TeamObjectiveCompleteEvent(int teamId,String teamName,String objectiveId,long points,String sourceEventId,String correlationId){this.teamId=teamId;this.teamName=teamName;this.objectiveId=objectiveId;this.points=points;this.sourceEventId=sourceEventId;this.correlationId=correlationId;}
    public int getTeamId(){return teamId;}public String getTeamName(){return teamName;}public String getObjectiveId(){return objectiveId;}public long getPoints(){return points;}public String getSourceEventId(){return sourceEventId;}public String getCorrelationId(){return correlationId;}@Override public @NotNull HandlerList getHandlers(){return HANDLERS;}public static HandlerList getHandlerList(){return HANDLERS;}
}

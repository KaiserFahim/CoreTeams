package dev.xf3d3.ultimateteams.api.events;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;
import java.math.BigDecimal;
import java.util.UUID;

/** Synchronous immutable snapshot fired after a committed Prestige upgrade. */
public final class TeamPrestigeUpgradeEvent extends Event {
    private static final HandlerList HANDLERS=new HandlerList();private final int teamId,fromLevel,toLevel;private final String teamName,correlationId;private final UUID leaderUuid;private final BigDecimal cost,balanceAfter;
    public TeamPrestigeUpgradeEvent(int teamId,String teamName,int fromLevel,int toLevel,BigDecimal cost,BigDecimal balanceAfter,UUID leaderUuid,String correlationId){this.teamId=teamId;this.teamName=teamName;this.fromLevel=fromLevel;this.toLevel=toLevel;this.cost=cost;this.balanceAfter=balanceAfter;this.leaderUuid=leaderUuid;this.correlationId=correlationId;}
    public int getTeamId(){return teamId;}public String getTeamName(){return teamName;}public int getFromLevel(){return fromLevel;}public int getToLevel(){return toLevel;}public BigDecimal getCost(){return cost;}public BigDecimal getBalanceAfter(){return balanceAfter;}public UUID getLeaderUuid(){return leaderUuid;}public String getCorrelationId(){return correlationId;}@Override public @NotNull HandlerList getHandlers(){return HANDLERS;}public static HandlerList getHandlerList(){return HANDLERS;}
}

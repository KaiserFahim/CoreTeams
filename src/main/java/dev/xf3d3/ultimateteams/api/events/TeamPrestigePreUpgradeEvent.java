package dev.xf3d3.ultimateteams.api.events;

import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;
import java.math.BigDecimal;
import java.util.UUID;

/** Synchronous cancellable hook fired before any Prestige money is deducted. */
public final class TeamPrestigePreUpgradeEvent extends Event implements Cancellable {
    private static final HandlerList HANDLERS=new HandlerList();private boolean cancelled;
    private final int teamId,fromLevel,toLevel;private final String teamName,leaderName;private final UUID leaderUuid;private final BigDecimal cost;
    public TeamPrestigePreUpgradeEvent(int teamId,String teamName,int fromLevel,int toLevel,BigDecimal cost,UUID leaderUuid,String leaderName){this.teamId=teamId;this.teamName=teamName;this.fromLevel=fromLevel;this.toLevel=toLevel;this.cost=cost;this.leaderUuid=leaderUuid;this.leaderName=leaderName;}
    public int getTeamId(){return teamId;}public String getTeamName(){return teamName;}public int getFromLevel(){return fromLevel;}public int getToLevel(){return toLevel;}public BigDecimal getCost(){return cost;}public UUID getLeaderUuid(){return leaderUuid;}public String getLeaderName(){return leaderName;}
    public boolean isCancelled(){return cancelled;}public void setCancelled(boolean value){cancelled=value;}@Override public @NotNull HandlerList getHandlers(){return HANDLERS;}public static HandlerList getHandlerList(){return HANDLERS;}
}

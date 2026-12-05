package dev.xf3d3.ultimateteams.api.events;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;
import java.math.BigDecimal;
import java.util.UUID;

/** Synchronous immutable snapshot fired after a committed bank ledger transaction. */
public final class TeamBankTransactionEvent extends Event {
    private static final HandlerList HANDLERS=new HandlerList();private final int teamId;private final String teamName,type,correlationId;private final UUID actorUuid;private final BigDecimal amount,balanceBefore,balanceAfter;
    public TeamBankTransactionEvent(int teamId,String teamName,String type,UUID actorUuid,BigDecimal amount,BigDecimal balanceBefore,BigDecimal balanceAfter,String correlationId){this.teamId=teamId;this.teamName=teamName;this.type=type;this.actorUuid=actorUuid;this.amount=amount;this.balanceBefore=balanceBefore;this.balanceAfter=balanceAfter;this.correlationId=correlationId;}
    public int getTeamId(){return teamId;}public String getTeamName(){return teamName;}public String getType(){return type;}public UUID getActorUuid(){return actorUuid;}public BigDecimal getAmount(){return amount;}public BigDecimal getBalanceBefore(){return balanceBefore;}public BigDecimal getBalanceAfter(){return balanceAfter;}public String getCorrelationId(){return correlationId;}@Override public @NotNull HandlerList getHandlers(){return HANDLERS;}public static HandlerList getHandlerList(){return HANDLERS;}
}

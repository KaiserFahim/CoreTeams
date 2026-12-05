package dev.xf3d3.ultimateteams.core.audit;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.core.model.CoreModels.*;
import dev.xf3d3.ultimateteams.models.Team;
import org.bukkit.entity.Player;
import java.sql.SQLException;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Heuristic signals for staff review only; this service never punishes a player. */
public final class AlertService {
    private final UltimateTeams plugin;private final Map<String,ArrayDeque<Long>> failedWithdrawals=new ConcurrentHashMap<>();
    public AlertService(UltimateTeams plugin){this.plugin=plugin;}
    public void failedWithdrawal(Player player,Team team,String reason){long now=System.currentTimeMillis(),cutoff=now-plugin.getCoreConfig().failedWithdrawalWindowMinutes()*60_000L;String key=team.getId()+":"+player.getUniqueId();ArrayDeque<Long> events=failedWithdrawals.computeIfAbsent(key,k->new ArrayDeque<>());int count;synchronized(events){events.addLast(now);while(!events.isEmpty()&&events.peekFirst()<cutoff)events.removeFirst();count=events.size();}if(count==plugin.getCoreConfig().failedWithdrawalThreshold())plugin.runAsync(task->{String metadata="{\"count\":"+count+",\"reason\":\""+reason+"\"}";try{plugin.getCoreRepository().alert(Severity.WARN,team.getId(),player.getUniqueId(),"REPEATED_FAILED_WITHDRAWALS","Repeated failed withdrawal attempts",metadata);}catch(SQLException ex){plugin.getLogger().warning("Could not persist alert: "+ex.getMessage());}plugin.getAuditService().log(Category.SYSTEM,"SUSPICIOUS_WITHDRAWAL_PATTERN",Outcome.DENIED,Severity.WARN,player,team,null,UUID.randomUUID().toString(),metadata,"WITHDRAWAL_PATTERN",null);});}
}

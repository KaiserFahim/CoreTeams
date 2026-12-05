package dev.xf3d3.ultimateteams.core.bank;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.api.events.TeamBankTransactionEvent;
import dev.xf3d3.ultimateteams.core.economy.EconomyProvider;
import dev.xf3d3.ultimateteams.core.model.CoreModels.*;
import dev.xf3d3.ultimateteams.core.repository.CoreRepository;
import dev.xf3d3.ultimateteams.core.util.TeamOperationCoordinator;
import dev.xf3d3.ultimateteams.models.Team;
import org.bukkit.entity.Player;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.logging.Level;

/** Compensating team-bank saga. Economy calls stay on the server thread; JDBC runs asynchronously. */
public final class TeamBankService {
    private final UltimateTeams plugin;private final CoreRepository repository;private final TeamOperationCoordinator operations;private EconomyProvider economy;
    private final Map<UUID,PendingConfirmation> confirmations=new ConcurrentHashMap<>();
    public TeamBankService(UltimateTeams plugin,CoreRepository repository,TeamOperationCoordinator operations){this.plugin=plugin;this.repository=repository;this.operations=operations;}
    public void setEconomy(EconomyProvider economy){this.economy=economy;}public boolean available(){return economy!=null&&economy.isAvailable();}
    public BigDecimal normalize(BigDecimal amount){if(amount==null)return null;try{return amount.setScale(2,RoundingMode.UNNECESSARY);}catch(ArithmeticException ex){return null;}}
    private String validate(BigDecimal amount,boolean deposit){if(amount==null||amount.signum()<=0)return "INVALID_AMOUNT";if(amount.compareTo(plugin.getCoreConfig().minimumTransaction())<0)return "BELOW_MINIMUM";BigDecimal max=deposit?plugin.getCoreConfig().maximumDeposit():plugin.getCoreConfig().maximumWithdrawal();if(max.signum()>=0&&amount.compareTo(max)>0)return "ABOVE_MAXIMUM";return null;}

    public void deposit(Player player,Team team,BigDecimal raw,Consumer<Result> callback){
        EconomyProvider transactionEconomy=economy==null?null:economy.snapshot();
        BigDecimal amount=normalize(raw);String error=validate(amount,true);
        if(error!=null){callback.accept(Result.fail(error,null));return;}if(transactionEconomy==null||!transactionEconomy.isAvailable()){callback.accept(Result.fail("ECONOMY_UNAVAILABLE",null));return;}
        if(!operations.tryAcquire(team.getId())){callback.accept(Result.fail("BUSY",null));return;}
        String correlation=UUID.randomUUID().toString();
        plugin.runAsync(load->{
            Progress initial;
            try{initial=repository.progress(team.getId());}
            catch(SQLException ex){operations.release(team.getId());plugin.runSync(sync->callback.accept(Result.fail("DATABASE_ERROR",correlation)));return;}
            BigDecimal capacity=plugin.getCoreConfig().capacityEnabled()?plugin.getPrestigeService().bankCapacity(initial):null;
            plugin.runSync(sync->{
                BigDecimal processed=amount;
                if(capacity!=null&&initial.bankBalance().add(processed).compareTo(capacity)>0){BigDecimal remaining=capacity.subtract(initial.bankBalance());if(!plugin.getCoreConfig().partialDeposits()||remaining.compareTo(plugin.getCoreConfig().minimumTransaction())<0){operations.release(team.getId());auditDenied(player,team,amount,correlation,"CAPACITY");callback.accept(new Result(false,"CAPACITY",correlation,initial.bankBalance(),capacity,null));return;}processed=remaining;}
                BigDecimal depositedAmount=processed;EconomyProvider.EconomyResult debit=transactionEconomy.withdraw(player,depositedAmount,"CoreTeams deposit "+correlation);
                if(!debit.successful()){operations.release(team.getId());auditDenied(player,team,depositedAmount,correlation,"ECONOMY_DEBIT_FAILED");callback.accept(Result.fail("ECONOMY_DEBIT_FAILED",correlation));return;}
                plugin.runAsync(commit->{
                    Mutation mutation;try{mutation=mutate(team,player,depositedAmount,capacity,BankType.DEPOSIT,"Player deposit",correlation);}catch(Exception ex){plugin.log(Level.SEVERE,"Bank deposit failed "+correlation,ex);mutation=null;}
                    Mutation committed=mutation;plugin.runSync(done->{
                        if(committed==null){EconomyProvider.EconomyResult refund=transactionEconomy.deposit(player,depositedAmount,"CoreTeams deposit compensation "+correlation);if(!refund.successful())compensationFailure(team,player,depositedAmount,"REFUND_PLAYER",correlation,refund.error());operations.release(team.getId());callback.accept(Result.fail(refund.successful()?"COMPENSATED":"COMPENSATION_FAILED",correlation));return;}
                        team.setBalance(committed.after.doubleValue());plugin.getPrestigeService().updateCachedBalance(team.getId(),committed.after);plugin.getServer().getPluginManager().callEvent(new TeamBankTransactionEvent(team.getId(),team.getName(),BankType.DEPOSIT.name(),player.getUniqueId(),depositedAmount,committed.before,committed.after,correlation));operations.release(team.getId());plugin.runAsync(t->plugin.getTeamStorageUtil().updateTeamData(player,team));callback.accept(new Result(true,"SUCCESS",correlation,committed.after,capacity,depositedAmount));
                    });
                });
            });
        });
    }

    public void withdraw(Player player,Team team,BigDecimal raw,Consumer<Result> callback){EconomyProvider transactionEconomy=economy==null?null:economy.snapshot();BigDecimal amount=normalize(raw);String error=validate(amount,false);if(error!=null){callback.accept(Result.fail(error,null));return;}boolean owner=team.getOwner().equals(player.getUniqueId());boolean manager=team.getMembers().getOrDefault(player.getUniqueId(),0)==2;if(!owner&&!(manager&&team.hasPermission(Team.Permission.WITHDRAW))){callback.accept(Result.fail("NO_PERMISSION",null));return;}BigDecimal threshold=plugin.getCoreConfig().largeWithdrawalThreshold();if(threshold.signum()>=0&&amount.compareTo(threshold)>=0&&!confirmed(player,amount)){confirmations.put(player.getUniqueId(),new PendingConfirmation(amount,System.currentTimeMillis()+15_000));callback.accept(Result.fail("CONFIRM_REQUIRED",null));return;}if(transactionEconomy==null||!transactionEconomy.isAvailable()){callback.accept(Result.fail("ECONOMY_UNAVAILABLE",null));return;}if(!operations.tryAcquire(team.getId())){callback.accept(Result.fail("BUSY",null));return;}String correlation=UUID.randomUUID().toString();
        plugin.runAsync(task->{try{BigDecimal daily=owner?plugin.getCoreConfig().leaderDailyLimit():plugin.getCoreConfig().managerDailyLimit();if(daily.signum()>=0){long start=LocalDate.now(ZoneId.systemDefault()).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();BigDecimal used=BigDecimal.valueOf(repository.withdrawnSince(team.getId(),player.getUniqueId(),start));if(used.add(amount).compareTo(daily)>0){operations.release(team.getId());plugin.getAlertService().failedWithdrawal(player,team,"DAILY_LIMIT");plugin.runSync(s->callback.accept(Result.fail("DAILY_LIMIT",correlation)));return;}}Mutation debit=mutate(team,player,amount.negate(),null,BankType.WITHDRAW,"Player withdrawal",correlation);if(debit==null){operations.release(team.getId());plugin.getAlertService().failedWithdrawal(player,team,"INSUFFICIENT_OR_CONFLICT");plugin.runSync(s->callback.accept(Result.fail("INSUFFICIENT_OR_CONFLICT",correlation)));return;}plugin.runSync(sync->{EconomyProvider.EconomyResult credit=transactionEconomy.deposit(player,amount,"CoreTeams withdrawal "+correlation);if(credit.successful()){team.setBalance(debit.after.doubleValue());plugin.getPrestigeService().updateCachedBalance(team.getId(),debit.after);plugin.getServer().getPluginManager().callEvent(new TeamBankTransactionEvent(team.getId(),team.getName(),BankType.WITHDRAW.name(),player.getUniqueId(),amount,debit.before,debit.after,correlation));operations.release(team.getId());plugin.runAsync(t->plugin.getTeamStorageUtil().updateTeamData(player,team));callback.accept(new Result(true,"SUCCESS",correlation,debit.after,plugin.getPrestigeService().bankCapacity(plugin.getPrestigeService().progress(team)),amount));return;}plugin.runAsync(comp->{try{Mutation restored=mutate(team,null,amount,null,BankType.COMPENSATION_CREDIT,"Withdrawal compensation",correlation);plugin.runSync(done->{if(restored!=null){team.setBalance(restored.after.doubleValue());plugin.getPrestigeService().updateCachedBalance(team.getId(),restored.after);plugin.getServer().getPluginManager().callEvent(new TeamBankTransactionEvent(team.getId(),team.getName(),BankType.COMPENSATION_CREDIT.name(),null,amount,restored.before,restored.after,correlation));}else compensationFailure(team,player,amount,"RESTORE_TEAM",correlation,credit.error());operations.release(team.getId());callback.accept(Result.fail(restored!=null?"COMPENSATED":"COMPENSATION_FAILED",correlation));});}catch(Exception ex){compensationFailure(team,player,amount,"RESTORE_TEAM",correlation,ex.getMessage());operations.release(team.getId());plugin.runSync(done->callback.accept(Result.fail("COMPENSATION_FAILED",correlation)));}});});}catch(Exception ex){operations.release(team.getId());plugin.log(Level.SEVERE,"Withdrawal failed "+correlation,ex);plugin.runSync(s->callback.accept(Result.fail("DATABASE_ERROR",correlation)));}});
    }

    /** Compensates a join-fee deposit when the final member-cap recheck loses a race. */
    public void refundJoinFee(Player player,Team team,BigDecimal amount,Consumer<Result> callback){
        EconomyProvider transactionEconomy=economy==null?null:economy.snapshot();
        if(transactionEconomy==null||!transactionEconomy.isAvailable()){callback.accept(Result.fail("ECONOMY_UNAVAILABLE",null));return;}
        if(!operations.tryAcquire(team.getId())){callback.accept(Result.fail("BUSY",null));return;}
        String correlation=UUID.randomUUID().toString();
        plugin.runAsync(task->{
            try{
                Mutation debit=mutate(team,null,amount.negate(),null,BankType.COMPENSATION_DEBIT,"Join fee refund",correlation);
                if(debit==null){operations.release(team.getId());plugin.runSync(s->callback.accept(Result.fail("COMPENSATION_FAILED",correlation)));return;}
                plugin.runSync(sync->{
                    EconomyProvider.EconomyResult credit=transactionEconomy.deposit(player,amount,"CoreTeams join fee refund "+correlation);
                    if(credit.successful()){
                        team.setBalance(debit.after.doubleValue());plugin.getPrestigeService().updateCachedBalance(team.getId(),debit.after);plugin.getServer().getPluginManager().callEvent(new TeamBankTransactionEvent(team.getId(),team.getName(),BankType.COMPENSATION_DEBIT.name(),player.getUniqueId(),amount,debit.before,debit.after,correlation));operations.release(team.getId());
                        callback.accept(new Result(true,"COMPENSATED",correlation,debit.after,plugin.getPrestigeService().bankCapacity(plugin.getPrestigeService().progress(team)),amount));
                    }else plugin.runAsync(restore->{
                        try{Mutation restored=mutate(team,null,amount,null,BankType.COMPENSATION_CREDIT,"Join fee refund restoration",correlation);plugin.runSync(done->{if(restored!=null){team.setBalance(restored.after.doubleValue());plugin.getPrestigeService().updateCachedBalance(team.getId(),restored.after);plugin.getServer().getPluginManager().callEvent(new TeamBankTransactionEvent(team.getId(),team.getName(),BankType.COMPENSATION_CREDIT.name(),null,amount,restored.before,restored.after,correlation));}else compensationFailure(team,player,amount,"RESTORE_TEAM",correlation,credit.error());operations.release(team.getId());callback.accept(Result.fail("COMPENSATION_FAILED",correlation));});}
                        catch(Exception ex){compensationFailure(team,player,amount,"RESTORE_TEAM",correlation,ex.getMessage());operations.release(team.getId());plugin.runSync(done->callback.accept(Result.fail("COMPENSATION_FAILED",correlation)));}
                    });
                });
            }catch(Exception ex){operations.release(team.getId());plugin.runSync(s->callback.accept(Result.fail("COMPENSATION_FAILED",correlation)));}
        });
    }

    private boolean confirmed(Player p,BigDecimal amount){PendingConfirmation pending=confirmations.remove(p.getUniqueId());return pending!=null&&pending.expires>=System.currentTimeMillis()&&pending.amount.compareTo(amount)==0;}
    private Mutation mutate(Team team,Player actor,BigDecimal delta,BigDecimal capacity,BankType type,String reason,String correlation)throws SQLException{try(Connection c=repository.connection()){c.setAutoCommit(false);try{Progress before;try(PreparedStatement q=c.prepareStatement("SELECT * FROM coreteams_progress WHERE team_id=?")){q.setInt(1,team.getId());try(ResultSet r=q.executeQuery()){if(!r.next())throw new SQLException("Progress missing");before=map(r);}}BigDecimal after=before.bankBalance().add(delta);if(after.signum()<0||(delta.signum()>0&&capacity!=null&&after.compareTo(capacity)>0)){c.rollback();return null;}try(PreparedStatement u=c.prepareStatement("UPDATE coreteams_progress SET bank_balance=?,state_version=state_version+1 WHERE team_id=? AND state_version=? AND bank_balance=?")){u.setBigDecimal(1,after);u.setInt(2,team.getId());u.setLong(3,before.stateVersion());u.setBigDecimal(4,before.bankBalance());if(u.executeUpdate()!=1){c.rollback();return null;}}repository.insertBankLedger(c,team.getId(),type,actor==null?null:actor.getUniqueId(),actor==null?null:actor.getName(),delta.abs(),before.bankBalance(),after,reason,correlation);AuditEvent event=AuditEvent.builder(Category.BANK,type.name()).server(plugin.getCoreConfig().serverId()).actor(actor==null?ActorType.SYSTEM:ActorType.PLAYER,actor==null?null:actor.getUniqueId(),actor==null?"CoreTeams":actor.getName()).team(team.getId(),team.getName()).amount(delta.abs(),"money").states("{\"balance\":"+before.bankBalance()+"}","{\"balance\":"+after+"}").correlation(correlation).build();repository.insertAudit(c,event);c.commit();return new Mutation(before.bankBalance(),after);}catch(Exception ex){c.rollback();if(ex instanceof SQLException sql)throw sql;throw new SQLException(ex);}finally{c.setAutoCommit(true);}}}
    private void auditDenied(Player p,Team t,BigDecimal amount,String correlation,String code){plugin.runAsync(task->plugin.getAuditService().log(Category.BANK,"DEPOSIT_DENIED",Outcome.DENIED,Severity.WARN,p,t,amount,correlation,"{\"reason\":\""+code+"\"}",code,null));}
    private void compensationFailure(Team team,Player player,BigDecimal amount,String direction,String correlation,String error){plugin.runAsync(task->{try{repository.compensation(team.getId(),player.getUniqueId(),amount,direction,correlation,error);repository.alert(Severity.CRITICAL,team.getId(),player.getUniqueId(),"COMPENSATION_FAILED","Money compensation failed", "{\"correlation\":\""+correlation+"\"}");plugin.getAuditService().log(Category.BANK,"COMPENSATION_FAILED",Outcome.FAILED,Severity.CRITICAL,player,team,amount,correlation,null,"COMPENSATION_FAILED",error);}catch(SQLException ex){plugin.log(Level.SEVERE,"Could not persist compensation failure "+correlation,ex);}});}
    private static Progress map(ResultSet r)throws SQLException{int v=r.getInt("member_limit_override");Integer m=r.wasNull()?null:v;return new Progress(r.getInt("team_id"),r.getInt("prestige_level"),r.getBigDecimal("bank_balance"),r.getLong("lifetime_points"),r.getLong("season_points"),r.getLong("created_at"),r.getLong("state_version"),m,r.getBigDecimal("bank_capacity_override"),r.getBoolean("grandfathered_bank"));}
    private record Mutation(BigDecimal before,BigDecimal after){}private record PendingConfirmation(BigDecimal amount,long expires){}
    public record Result(boolean success,String code,String correlation,BigDecimal balance,BigDecimal capacity,BigDecimal amount){public static Result fail(String code,String correlation){return new Result(false,code,correlation,null,null,null);}}
}

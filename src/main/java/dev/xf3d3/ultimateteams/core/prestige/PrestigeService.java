package dev.xf3d3.ultimateteams.core.prestige;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.api.events.TeamPrestigePreUpgradeEvent;
import dev.xf3d3.ultimateteams.api.events.TeamPrestigeUpgradeEvent;
import dev.xf3d3.ultimateteams.core.config.CoreConfigManager.PrestigeLevel;
import dev.xf3d3.ultimateteams.core.model.CoreModels.*;
import dev.xf3d3.ultimateteams.core.repository.CoreRepository;
import dev.xf3d3.ultimateteams.models.Team;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Statistic;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.math.BigDecimal;
import java.sql.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.logging.Level;

/** Authoritative, idempotent Prestige transaction and limit resolver. */
public final class PrestigeService {
    private final UltimateTeams plugin; private final CoreRepository repository;
    private final Set<Integer> upgrading=ConcurrentHashMap.newKeySet();
    private final Map<Integer, Progress> cache=new ConcurrentHashMap<>();
    public PrestigeService(UltimateTeams plugin,CoreRepository repository){this.plugin=plugin;this.repository=repository;}

    public void recoverAmbiguousRewards(){try(Connection c=repository.connection();PreparedStatement s=c.prepareStatement("UPDATE coreteams_reward_jobs SET status='UNKNOWN',error_message='Server stopped while dispatching' WHERE status='DISPATCHING'")){int changed=s.executeUpdate();if(changed>0)plugin.getLogger().warning(changed+" reward job(s) marked UNKNOWN for manual review");}catch(SQLException ex){plugin.log(Level.SEVERE,"Could not recover reward jobs",ex);}}
    public Progress progress(Team team){Progress cached=cache.get(team.getId());if(cached!=null)return cached;try{Progress loaded=repository.progress(team.getId());cache.put(team.getId(),loaded);return loaded;}catch(SQLException ex){throw new IllegalStateException("Progress unavailable",ex);}}
    public void prime(Progress progress){cache.put(progress.teamId(),progress);}
    public void updateCachedBalance(int teamId,BigDecimal balance){cache.computeIfPresent(teamId,(id,p)->new Progress(p.teamId(),p.prestige(),balance,p.lifetimePoints(),p.seasonPoints(),p.createdAt(),p.stateVersion()+1,p.memberLimitOverride(),p.bankCapacityOverride(),p.grandfathered()));}
    public int memberLimit(Progress p){return p.memberLimitOverride()!=null?p.memberLimitOverride():plugin.getCoreConfig().level(p.prestige()).reward().memberLimit();}
    public BigDecimal bankCapacity(Progress p){return p.bankCapacityOverride()!=null?p.bankCapacityOverride():plugin.getCoreConfig().level(p.prestige()).reward().bankCapacity();}
    public int warpLimit(Progress p){return plugin.getCoreConfig().level(p.prestige()).reward().warpLimit();}
    public int storageTier(Progress p){return plugin.getCoreConfig().level(p.prestige()).reward().storageTier();}

    /** Must be called from the server thread because Bukkit statistics are server-owned. */
    public int eligibleMembers(Team team){
        return eligibleMembers(team, progress(team));
    }
    public int eligibleMembers(Team team, Progress p){
        int eligible=0;
        for(UUID id:team.getMembers().keySet()){
            if(plugin.getCoreConfig().ownerAlwaysEligible()&&id.equals(team.getOwner())){eligible++;continue;}
            OfflinePlayer member=Bukkit.getOfflinePlayer(id);if(member.isBanned())continue;
            long playHours=member.getStatistic(Statistic.PLAY_ONE_MINUTE)/20/60/60;
            if(plugin.getEligibilityService().tenureHours(team.getId(),id)>=plugin.getCoreConfig().minimumTenureHours()
                    && playHours>=plugin.getCoreConfig().minimumTotalPlaytimeHours()
                    && plugin.getEligibilityService().recentHours(id)>=plugin.getCoreConfig().minimumRecentPlaytimeHours())eligible++;
        }return eligible;
    }

    public RequirementCheck requirements(Team team,int eligible){
        try{Progress p=repository.progress(team.getId());if(p.prestige()>=plugin.getCoreConfig().maximumLevel())return new RequirementCheck(false,List.of("maximum Prestige reached"),p,null,0,0);
            PrestigeLevel next=plugin.getCoreConfig().level(p.prestige()+1);int completed=repository.completedObjectives(team.getId());Set<String> majors=new HashSet<>();plugin.getCoreConfig().objectives().values().stream().filter(o->o.major()).forEach(o->majors.add(o.id()));int major=repository.majorObjectives(team.getId(),majors);long age=Duration.ofMillis(System.currentTimeMillis()-p.createdAt()).toHours();List<String> missing=new ArrayList<>();
            if(p.bankBalance().compareTo(next.cost())<0)missing.add("bank "+p.bankBalance()+"/"+next.cost());if(eligible<next.requirement().eligibleMembers())missing.add("eligible members "+eligible+"/"+next.requirement().eligibleMembers());if(age<next.requirement().teamAgeHours())missing.add("team age "+age+"h/"+next.requirement().teamAgeHours()+"h");if(p.lifetimePoints()<next.requirement().lifetimePoints())missing.add("points "+p.lifetimePoints()+"/"+next.requirement().lifetimePoints());if(completed<next.requirement().completedObjectives())missing.add("objectives "+completed+"/"+next.requirement().completedObjectives());if(major<next.requirement().majorAchievements())missing.add("major achievements "+major+"/"+next.requirement().majorAchievements());return new RequirementCheck(missing.isEmpty(),List.copyOf(missing),p,next,completed,major);
        }catch(SQLException ex){throw new IllegalStateException(ex);}
    }

    public void upgrade(Team team,Player leader,int eligible,Consumer<UpgradeResult> callback){
        if(!team.getOwner().equals(leader.getUniqueId())){callback.accept(UpgradeResult.failed("NOT_LEADER",null));return;}
        if(!upgrading.add(team.getId())){callback.accept(UpgradeResult.failed("ALREADY_PROCESSING",null));return;}
        Progress current=progress(team);if(current.prestige()>=plugin.getCoreConfig().maximumLevel()){upgrading.remove(team.getId());callback.accept(UpgradeResult.failed("MAX_PRESTIGE",null));return;}PrestigeLevel proposed=plugin.getCoreConfig().level(current.prestige()+1);TeamPrestigePreUpgradeEvent preEvent=new TeamPrestigePreUpgradeEvent(team.getId(),team.getName(),current.prestige(),proposed.number(),proposed.cost(),leader.getUniqueId(),leader.getName());Bukkit.getPluginManager().callEvent(preEvent);if(preEvent.isCancelled()){upgrading.remove(team.getId());callback.accept(UpgradeResult.failed("CANCELLED_BY_EVENT",null));return;}
        plugin.runAsync(task->{UpgradeResult result;try{result=upgradeTransaction(team,leader,eligible);}catch(Exception ex){String correlation=UUID.randomUUID().toString();plugin.log(Level.SEVERE,"Prestige failed, correlation "+correlation,ex);plugin.getAuditService().system(Category.PRESTIGE,"PRESTIGE_UPGRADE",Outcome.FAILED,Severity.CRITICAL,team,correlation,null,ex.getMessage());result=UpgradeResult.failed("DATABASE_ERROR",correlation);}finally{upgrading.remove(team.getId());}
            UpgradeResult finalResult=result;plugin.runSync(sync->{if(finalResult.success()){team.setBalance(finalResult.balanceAfter().doubleValue());Bukkit.getPluginManager().callEvent(new TeamPrestigeUpgradeEvent(team.getId(),team.getName(),finalResult.fromLevel(),finalResult.toLevel(),plugin.getCoreConfig().level(finalResult.toLevel()).cost(),finalResult.balanceAfter(),leader.getUniqueId(),finalResult.correlation()));dispatchRewards(finalResult.rewardJobIds());plugin.runAsync(t->plugin.getTeamStorageUtil().updateTeamData(leader,team));}callback.accept(finalResult);});});
    }

    private UpgradeResult upgradeTransaction(Team team,Player leader,int eligible)throws SQLException{
        String correlation=UUID.randomUUID().toString();try(Connection c=repository.connection()){c.setAutoCommit(false);try{
            Progress p;try(PreparedStatement q=c.prepareStatement("SELECT * FROM coreteams_progress WHERE team_id=?")){q.setInt(1,team.getId());try(ResultSet r=q.executeQuery()){if(!r.next())throw new SQLException("Progress row missing");p=map(r);}}
            if(p.prestige()>=plugin.getCoreConfig().maximumLevel()){c.rollback();return UpgradeResult.failed("MAX_PRESTIGE",correlation);}PrestigeLevel next=plugin.getCoreConfig().level(p.prestige()+1);
            int completed=scalar(c,"SELECT COALESCE(SUM(completed_count),0) FROM coreteams_objectives WHERE team_id=?",team.getId());int major=0;for(var o:plugin.getCoreConfig().objectives().values())if(o.major())major+=scalar(c,"SELECT COALESCE(completed_count,0) FROM coreteams_objectives WHERE team_id=? AND objective_id=?",team.getId(),o.id());long age=Duration.ofMillis(System.currentTimeMillis()-p.createdAt()).toHours();List<String> missing=new ArrayList<>();if(p.bankBalance().compareTo(next.cost())<0)missing.add("bank");if(eligible<next.requirement().eligibleMembers())missing.add("eligible-members");if(age<next.requirement().teamAgeHours())missing.add("team-age");if(p.lifetimePoints()<next.requirement().lifetimePoints())missing.add("lifetime-points");if(completed<next.requirement().completedObjectives())missing.add("objectives");if(major<next.requirement().majorAchievements())missing.add("major-achievements");if(!missing.isEmpty()){c.rollback();return new UpgradeResult(false,"MISSING_REQUIREMENTS",correlation,p.prestige(),p.prestige(),p.bankBalance(),List.of(),missing);}
            BigDecimal after=p.bankBalance().subtract(next.cost());Integer memberOverride=p.memberLimitOverride()!=null&&p.memberLimitOverride()>next.reward().memberLimit()?p.memberLimitOverride():null;boolean grandfathered=after.compareTo(next.reward().bankCapacity())>0;try(PreparedStatement u=c.prepareStatement("UPDATE coreteams_progress SET bank_balance=?,prestige_level=?,prestige_reached_at=?,state_version=state_version+1,member_limit_override=?,grandfathered_bank=? WHERE team_id=? AND prestige_level=? AND state_version=? AND bank_balance>=?")){u.setBigDecimal(1,after);u.setInt(2,next.number());u.setLong(3,System.currentTimeMillis());if(memberOverride==null)u.setNull(4,Types.INTEGER);else u.setInt(4,memberOverride);u.setBoolean(5,grandfathered);u.setInt(6,team.getId());u.setInt(7,p.prestige());u.setLong(8,p.stateVersion());u.setBigDecimal(9,next.cost());if(u.executeUpdate()!=1){c.rollback();return UpgradeResult.failed("CONCURRENCY_CONFLICT",correlation);}}
            repository.insertBankLedger(c,team.getId(),BankType.PRESTIGE_PAYMENT,leader.getUniqueId(),leader.getName(),next.cost(),p.bankBalance(),after,"Prestige "+p.prestige()+" -> "+next.number(),correlation);
            String requirements=plugin.getGson().toJson(Map.of("eligibleMembers",eligible,"teamAgeHours",age,"lifetimePoints",p.lifetimePoints(),"completedObjectives",completed,"majorAchievements",major));String rewards=plugin.getGson().toJson(next.reward());
            try(PreparedStatement h=c.prepareStatement("INSERT INTO coreteams_prestige_history(id,team_id,from_level,to_level,cost,leader_uuid,leader_name,requirements_json,rewards_json,actor_type,actor_uuid,correlation_id,created_at) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?)")){int i=1;h.setString(i++,UUID.randomUUID().toString());h.setInt(i++,team.getId());h.setInt(i++,p.prestige());h.setInt(i++,next.number());h.setBigDecimal(i++,next.cost());h.setString(i++,leader.getUniqueId().toString());h.setString(i++,leader.getName());h.setString(i++,requirements);h.setString(i++,rewards);h.setString(i++,"PLAYER");h.setString(i++,leader.getUniqueId().toString());h.setString(i++,correlation);h.setLong(i,System.currentTimeMillis());h.executeUpdate();}
            List<String> jobIds=new ArrayList<>();for(int index=0;index<next.reward().commands().size();index++){String command=resolve(next.reward().commands().get(index),team,next,leader);String id=UUID.randomUUID().toString();try(PreparedStatement j=c.prepareStatement("INSERT INTO coreteams_reward_jobs(id,team_id,prestige_level,reward_key,reward_type,recipient_uuid,recipient_name,payload_json,resolved_command,status,created_at) VALUES(?,?,?,?,?,?,?,?,?,'PENDING',?)")){j.setString(1,id);j.setInt(2,team.getId());j.setInt(3,next.number());j.setString(4,"command-"+index);j.setString(5,"CONSOLE_COMMAND");j.setString(6,leader.getUniqueId().toString());j.setString(7,leader.getName());j.setString(8,"{}");j.setString(9,command);j.setLong(10,System.currentTimeMillis());try{j.executeUpdate();jobIds.add(id);}catch(SQLException duplicate){if(duplicate.getSQLState()!=null&&duplicate.getSQLState().startsWith("23"))plugin.getLogger().warning("One-time reward already exists for team "+team.getId()+" level "+next.number()+" key command-"+index);else throw duplicate;}}}
            AuditEvent event=AuditEvent.builder(Category.PRESTIGE,"PRESTIGE_UPGRADE").server(plugin.getCoreConfig().serverId()).actor(ActorType.PLAYER,leader.getUniqueId(),leader.getName()).team(team.getId(),team.getName()).amount(next.cost(),"money").states(plugin.getGson().toJson(p),plugin.getGson().toJson(Map.of("prestige",next.number(),"balance",after))).metadata(requirements).correlation(correlation).build();repository.insertAudit(c,event);c.commit();cache.put(team.getId(),new Progress(team.getId(),next.number(),after,p.lifetimePoints(),p.seasonPoints(),p.createdAt(),p.stateVersion()+1,memberOverride,p.bankCapacityOverride(),grandfathered));return new UpgradeResult(true,"SUCCESS",correlation,p.prestige(),next.number(),after,List.copyOf(jobIds),List.of());
        }catch(Exception ex){c.rollback();throw ex;}finally{c.setAutoCommit(true);}}
    }

    private void dispatchRewards(List<String> ids){
        if(!plugin.getCoreConfig().rewardDispatchEnabled())return;
        for(String id:ids) plugin.runAsync(task->{
            try(Connection c=repository.connection();PreparedStatement claim=c.prepareStatement("UPDATE coreteams_reward_jobs SET status='DISPATCHING',attempted_at=? WHERE id=? AND status='PENDING'")){
                claim.setLong(1,System.currentTimeMillis());claim.setString(2,id);if(claim.executeUpdate()!=1)return;
                String command;int teamId;try(PreparedStatement q=c.prepareStatement("SELECT resolved_command,team_id FROM coreteams_reward_jobs WHERE id=?")){q.setString(1,id);try(ResultSet r=q.executeQuery()){if(!r.next())return;command=r.getString(1);teamId=r.getInt(2);}}
                plugin.runSync(sync->{boolean ok=Bukkit.dispatchCommand(Bukkit.getConsoleSender(),command);plugin.runAsync(finish->finishReward(id,teamId,ok));});
            }catch(Exception ex){markRewardUnknown(id,ex);}
        });
    }
    private void finishReward(String id,int teamId,boolean ok){try(Connection c=repository.connection();PreparedStatement done=c.prepareStatement("UPDATE coreteams_reward_jobs SET status=?,completed_at=?,error_message=? WHERE id=? AND status='DISPATCHING'")){done.setString(1,ok?"SUCCEEDED":"FAILED");done.setLong(2,System.currentTimeMillis());if(ok)done.setNull(3,Types.VARCHAR);else done.setString(3,"Command dispatcher returned false");done.setString(4,id);done.executeUpdate();Team rewardTeam=plugin.getTeamStorageUtil().findTeam(teamId).orElse(null);plugin.getAuditService().system(Category.PRESTIGE,ok?"REWARD_COMMAND_DISPATCHED":"REWARD_COMMAND_FAILED",ok?Outcome.SUCCESS:Outcome.FAILED,ok?Severity.INFO:Severity.WARN,rewardTeam,id,"{\"job\":\""+id+"\"}",ok?null:"Command dispatcher returned false");}catch(Exception ex){markRewardUnknown(id,ex);}}
    private void markRewardUnknown(String id,Exception ex){plugin.log(Level.SEVERE,"Reward dispatch failed for job "+id,ex);try(Connection c=repository.connection();PreparedStatement s=c.prepareStatement("UPDATE coreteams_reward_jobs SET status='UNKNOWN',error_message=? WHERE id=?")){s.setString(1,ex.getMessage());s.setString(2,id);s.executeUpdate();}catch(SQLException ignored){}}

    public void retryReward(CommandSender actor,String jobId,Consumer<Boolean> callback){String correlation=UUID.randomUUID().toString();plugin.runAsync(task->{boolean claimed=false;Integer teamId=null;try(Connection c=repository.connection()){try(PreparedStatement q=c.prepareStatement("SELECT team_id FROM coreteams_reward_jobs WHERE id=?")){q.setString(1,jobId);try(ResultSet r=q.executeQuery()){if(r.next())teamId=r.getInt(1);}}try(PreparedStatement s=c.prepareStatement("UPDATE coreteams_reward_jobs SET status='PENDING',error_message=NULL WHERE id=? AND status IN ('FAILED','UNKNOWN')")){s.setString(1,jobId);claimed=s.executeUpdate()==1;}Team team=teamId==null?null:plugin.getTeamStorageUtil().findTeam(teamId).orElse(null);plugin.getAuditService().log(Category.ADMIN,"REWARD_RETRY",claimed?Outcome.SUCCESS:Outcome.DENIED,Severity.WARN,actor,team,null,correlation,"{\"job\":\""+jobId+"\"}",claimed?null:"INVALID_STATUS",null);}catch(SQLException ex){plugin.log(Level.SEVERE,"Reward retry failed",ex);}boolean ready=claimed;plugin.runSync(sync->{if(ready)dispatchRewards(List.of(jobId));callback.accept(ready);});});}
    public void resolveReward(CommandSender actor,String jobId,Consumer<Boolean> callback){String correlation=UUID.randomUUID().toString();plugin.runAsync(task->{boolean ok=false;Integer teamId=null;try(Connection c=repository.connection()){try(PreparedStatement q=c.prepareStatement("SELECT team_id FROM coreteams_reward_jobs WHERE id=?")){q.setString(1,jobId);try(ResultSet r=q.executeQuery()){if(r.next())teamId=r.getInt(1);}}try(PreparedStatement s=c.prepareStatement("UPDATE coreteams_reward_jobs SET status='MANUALLY_RESOLVED',completed_at=? WHERE id=? AND status IN ('FAILED','UNKNOWN','PENDING')")){s.setLong(1,System.currentTimeMillis());s.setString(2,jobId);ok=s.executeUpdate()==1;}plugin.getAuditService().log(Category.ADMIN,"REWARD_MANUAL_RESOLVE",ok?Outcome.SUCCESS:Outcome.DENIED,Severity.WARN,actor,teamId==null?null:plugin.getTeamStorageUtil().findTeam(teamId).orElse(null),null,correlation,"{\"job\":\""+jobId+"\"}",ok?null:"INVALID_STATUS",null);}catch(SQLException ex){plugin.log(Level.SEVERE,"Reward resolution failed",ex);}boolean result=ok;plugin.runSync(sync->callback.accept(result));});}

    private String resolve(String template,Team team,PrestigeLevel level,Player leader){return template.replace("%team_leader%",leader.getName()).replace("%team_leader_uuid%",leader.getUniqueId().toString()).replace("%team_name%",team.getName()).replace("%team_id%",String.valueOf(team.getId())).replace("%prestige%",String.valueOf(level.number())).replace("%shard_amount%",String.valueOf(level.reward().shardAmount())).replace("%amount%",String.valueOf(level.reward().shardAmount()));}
    private static int scalar(Connection c,String sql,Object...args)throws SQLException{try(PreparedStatement s=c.prepareStatement(sql)){for(int i=0;i<args.length;i++)s.setObject(i+1,args[i]);try(ResultSet r=s.executeQuery()){return r.next()?r.getInt(1):0;}}}
    private static Progress map(ResultSet r)throws SQLException{int mo=r.getInt("member_limit_override");Integer member=r.wasNull()?null:mo;return new Progress(r.getInt("team_id"),r.getInt("prestige_level"),r.getBigDecimal("bank_balance"),r.getLong("lifetime_points"),r.getLong("season_points"),r.getLong("created_at"),r.getLong("state_version"),member,r.getBigDecimal("bank_capacity_override"),r.getBoolean("grandfathered_bank"));}
    public record RequirementCheck(boolean met,List<String> missing,Progress progress,PrestigeLevel target,int completedObjectives,int majorAchievements){}
    public record UpgradeResult(boolean success,String code,String correlation,int fromLevel,int toLevel,BigDecimal balanceAfter,List<String> rewardJobIds,List<String> missing){static UpgradeResult failed(String code,String correlation){return new UpgradeResult(false,code,correlation,0,0,null,List.of(),List.of());}}
}

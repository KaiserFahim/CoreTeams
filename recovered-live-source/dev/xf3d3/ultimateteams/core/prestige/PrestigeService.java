/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.core.prestige;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.api.events.TeamPrestigePreUpgradeEvent;
import dev.xf3d3.ultimateteams.api.events.TeamPrestigeUpgradeEvent;
import dev.xf3d3.ultimateteams.core.config.CoreConfigManager;
import dev.xf3d3.ultimateteams.core.model.CoreModels;
import dev.xf3d3.ultimateteams.core.repository.CoreRepository;
import dev.xf3d3.ultimateteams.models.Team;
import java.lang.invoke.CallSite;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Statistic;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;

public final class PrestigeService {
    private final UltimateTeams plugin;
    private final CoreRepository repository;
    private final Set<Integer> upgrading = ConcurrentHashMap.newKeySet();
    private final Map<Integer, CoreModels.Progress> cache = new ConcurrentHashMap<Integer, CoreModels.Progress>();

    public PrestigeService(UltimateTeams plugin, CoreRepository repository) {
        this.plugin = plugin;
        this.repository = repository;
    }

    public void recoverAmbiguousRewards() {
        try (Connection c = this.repository.connection();
             PreparedStatement s = c.prepareStatement("UPDATE coreteams_reward_jobs SET status='UNKNOWN',error_message='Server stopped while dispatching' WHERE status='DISPATCHING'");){
            int changed = s.executeUpdate();
            if (changed > 0) {
                this.plugin.getLogger().warning(changed + " reward job(s) marked UNKNOWN for manual review");
            }
        }
        catch (SQLException ex) {
            this.plugin.log(Level.SEVERE, "Could not recover reward jobs", ex);
        }
    }

    public CoreModels.Progress progress(Team team) {
        CoreModels.Progress cached = this.cache.get(team.getId());
        if (cached != null) {
            return cached;
        }
        try {
            CoreModels.Progress loaded = this.repository.progress(team.getId());
            this.cache.put(team.getId(), loaded);
            return loaded;
        }
        catch (SQLException ex) {
            throw new IllegalStateException("Progress unavailable", ex);
        }
    }

    public void prime(CoreModels.Progress progress) {
        this.cache.put(progress.teamId(), progress);
    }

    public void updateCachedBalance(int teamId, BigDecimal balance) {
        this.cache.computeIfPresent(teamId, (id, p) -> new CoreModels.Progress(p.teamId(), p.prestige(), balance, p.lifetimePoints(), p.seasonPoints(), p.createdAt(), p.stateVersion() + 1L, p.memberLimitOverride(), p.bankCapacityOverride(), p.grandfathered()));
    }

    public int memberLimit(CoreModels.Progress p) {
        return p.memberLimitOverride() != null ? p.memberLimitOverride().intValue() : this.plugin.getCoreConfig().level(p.prestige()).reward().memberLimit();
    }

    public BigDecimal bankCapacity(CoreModels.Progress p) {
        return p.bankCapacityOverride() != null ? p.bankCapacityOverride() : this.plugin.getCoreConfig().level(p.prestige()).reward().bankCapacity();
    }

    public int warpLimit(CoreModels.Progress p) {
        return this.plugin.getCoreConfig().level(p.prestige()).reward().warpLimit();
    }

    public int storageTier(CoreModels.Progress p) {
        return this.plugin.getCoreConfig().level(p.prestige()).reward().storageTier();
    }

    public int eligibleMembers(Team team) {
        return this.eligibleMembers(team, this.progress(team));
    }

    public int eligibleMembers(Team team, CoreModels.Progress p) {
        int eligible = 0;
        for (UUID id : team.getMembers().keySet()) {
            if (this.plugin.getCoreConfig().ownerAlwaysEligible() && id.equals(team.getOwner())) {
                ++eligible;
                continue;
            }
            OfflinePlayer member = Bukkit.getOfflinePlayer((UUID)id);
            if (member.isBanned()) continue;
            long playHours = member.getStatistic(Statistic.PLAY_ONE_MINUTE) / 20 / 60 / 60;
            if (this.plugin.getEligibilityService().tenureHours(team.getId(), id) < (long)this.plugin.getCoreConfig().minimumTenureHours() || playHours < (long)this.plugin.getCoreConfig().minimumTotalPlaytimeHours() || this.plugin.getEligibilityService().recentHours(id) < (long)this.plugin.getCoreConfig().minimumRecentPlaytimeHours()) continue;
            ++eligible;
        }
        return eligible;
    }

    public RequirementCheck requirements(Team team, int eligible) {
        try {
            CoreModels.Progress p = this.repository.progress(team.getId());
            if (p.prestige() >= this.plugin.getCoreConfig().maximumLevel()) {
                return new RequirementCheck(false, List.of("maximum Prestige reached"), p, null, 0, 0);
            }
            CoreConfigManager.PrestigeLevel next = this.plugin.getCoreConfig().level(p.prestige() + 1);
            int completed = this.repository.completedObjectives(team.getId());
            HashSet<String> majors = new HashSet<String>();
            this.plugin.getCoreConfig().objectives().values().stream().filter(o -> o.major()).forEach(o -> majors.add(o.id()));
            int major = this.repository.majorObjectives(team.getId(), majors);
            long age = Duration.ofMillis(System.currentTimeMillis() - p.createdAt()).toHours();
            ArrayList<CallSite> missing = new ArrayList<CallSite>();
            if (p.bankBalance().compareTo(next.cost()) < 0) {
                missing.add((CallSite)((Object)("bank " + String.valueOf(p.bankBalance()) + "/" + String.valueOf(next.cost()))));
            }
            if (eligible < next.requirement().eligibleMembers()) {
                missing.add((CallSite)((Object)("eligible members " + eligible + "/" + next.requirement().eligibleMembers())));
            }
            if (age < next.requirement().teamAgeHours()) {
                missing.add((CallSite)((Object)("team age " + age + "h/" + next.requirement().teamAgeHours() + "h")));
            }
            if (p.lifetimePoints() < next.requirement().lifetimePoints()) {
                missing.add((CallSite)((Object)("points " + p.lifetimePoints() + "/" + next.requirement().lifetimePoints())));
            }
            if (completed < next.requirement().completedObjectives()) {
                missing.add((CallSite)((Object)("objectives " + completed + "/" + next.requirement().completedObjectives())));
            }
            if (major < next.requirement().majorAchievements()) {
                missing.add((CallSite)((Object)("major achievements " + major + "/" + next.requirement().majorAchievements())));
            }
            return new RequirementCheck(missing.isEmpty(), List.copyOf(missing), p, next, completed, major);
        }
        catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
    }

    public void upgrade(Team team, Player leader, int eligible, Consumer<UpgradeResult> callback) {
        if (!team.getOwner().equals(leader.getUniqueId())) {
            callback.accept(UpgradeResult.failed("NOT_LEADER", null));
            return;
        }
        if (!this.upgrading.add(team.getId())) {
            callback.accept(UpgradeResult.failed("ALREADY_PROCESSING", null));
            return;
        }
        CoreModels.Progress current = this.progress(team);
        if (current.prestige() >= this.plugin.getCoreConfig().maximumLevel()) {
            this.upgrading.remove(team.getId());
            callback.accept(UpgradeResult.failed("MAX_PRESTIGE", null));
            return;
        }
        CoreConfigManager.PrestigeLevel proposed = this.plugin.getCoreConfig().level(current.prestige() + 1);
        TeamPrestigePreUpgradeEvent preEvent = new TeamPrestigePreUpgradeEvent(team.getId(), team.getName(), current.prestige(), proposed.number(), proposed.cost(), leader.getUniqueId(), leader.getName());
        Bukkit.getPluginManager().callEvent((Event)preEvent);
        if (preEvent.isCancelled()) {
            this.upgrading.remove(team.getId());
            callback.accept(UpgradeResult.failed("CANCELLED_BY_EVENT", null));
            return;
        }
        this.plugin.runAsync(task -> {
            UpgradeResult result;
            try {
                result = this.upgradeTransaction(team, leader, eligible);
            }
            catch (Exception ex) {
                String correlation = UUID.randomUUID().toString();
                this.plugin.log(Level.SEVERE, "Prestige failed, correlation " + correlation, ex);
                this.plugin.getAuditService().system(CoreModels.Category.PRESTIGE, "PRESTIGE_UPGRADE", CoreModels.Outcome.FAILED, CoreModels.Severity.CRITICAL, team, correlation, null, ex.getMessage());
                result = UpgradeResult.failed("DATABASE_ERROR", correlation);
            }
            finally {
                this.upgrading.remove(team.getId());
            }
            UpgradeResult finalResult = result;
            this.plugin.runSync(sync -> {
                if (finalResult.success()) {
                    team.setBalance(finalResult.balanceAfter().doubleValue());
                    Bukkit.getPluginManager().callEvent((Event)new TeamPrestigeUpgradeEvent(team.getId(), team.getName(), finalResult.fromLevel(), finalResult.toLevel(), this.plugin.getCoreConfig().level(finalResult.toLevel()).cost(), finalResult.balanceAfter(), leader.getUniqueId(), finalResult.correlation()));
                    this.dispatchRewards(finalResult.rewardJobIds());
                    this.plugin.runAsync(t -> this.plugin.getTeamStorageUtil().updateTeamData(leader, team));
                }
                callback.accept(finalResult);
            });
        });
    }

    /*
     * Exception decompiling
     */
    private UpgradeResult upgradeTransaction(Team team, Player leader, int eligible) throws SQLException {
        /*
         * This method has failed to decompile.  When submitting a bug report, please provide this stack trace, and (if you hold appropriate legal rights) the relevant class file.
         * 
         * org.benf.cfr.reader.util.ConfusedCFRException: Tried to end blocks [1[TRYBLOCK]], but top level block is 52[SIMPLE_IF_TAKEN]
         *     at org.benf.cfr.reader.bytecode.analysis.opgraph.Op04StructuredStatement.processEndingBlocks(Op04StructuredStatement.java:435)
         *     at org.benf.cfr.reader.bytecode.analysis.opgraph.Op04StructuredStatement.buildNestedBlocks(Op04StructuredStatement.java:484)
         *     at org.benf.cfr.reader.bytecode.analysis.opgraph.Op03SimpleStatement.createInitialStructuredBlock(Op03SimpleStatement.java:736)
         *     at org.benf.cfr.reader.bytecode.CodeAnalyser.getAnalysisInner(CodeAnalyser.java:850)
         *     at org.benf.cfr.reader.bytecode.CodeAnalyser.getAnalysisOrWrapFail(CodeAnalyser.java:278)
         *     at org.benf.cfr.reader.bytecode.CodeAnalyser.getAnalysis(CodeAnalyser.java:201)
         *     at org.benf.cfr.reader.entities.attributes.AttributeCode.analyse(AttributeCode.java:94)
         *     at org.benf.cfr.reader.entities.Method.analyse(Method.java:531)
         *     at org.benf.cfr.reader.entities.ClassFile.analyseMid(ClassFile.java:1055)
         *     at org.benf.cfr.reader.entities.ClassFile.analyseTop(ClassFile.java:942)
         *     at org.benf.cfr.reader.Driver.doJarVersionTypes(Driver.java:257)
         *     at org.benf.cfr.reader.Driver.doJar(Driver.java:139)
         *     at org.benf.cfr.reader.CfrDriverImpl.analyse(CfrDriverImpl.java:76)
         *     at org.benf.cfr.reader.Main.main(Main.java:54)
         */
        throw new IllegalStateException("Decompilation failed");
    }

    private void dispatchRewards(List<String> ids) {
        if (!this.plugin.getCoreConfig().rewardDispatchEnabled()) {
            return;
        }
        for (String id : ids) {
            this.plugin.runAsync(task -> {
                try (Connection c = this.repository.connection();
                     PreparedStatement claim = c.prepareStatement("UPDATE coreteams_reward_jobs SET status='DISPATCHING',attempted_at=? WHERE id=? AND status='PENDING'");){
                    int teamId;
                    String command;
                    claim.setLong(1, System.currentTimeMillis());
                    claim.setString(2, id);
                    if (claim.executeUpdate() != 1) {
                        return;
                    }
                    try (PreparedStatement q = c.prepareStatement("SELECT resolved_command,team_id FROM coreteams_reward_jobs WHERE id=?");){
                        q.setString(1, id);
                        try (ResultSet r = q.executeQuery();){
                            if (!r.next()) {
                                return;
                            }
                            command = r.getString(1);
                            teamId = r.getInt(2);
                        }
                    }
                    this.plugin.runSync(sync -> {
                        boolean ok = Bukkit.dispatchCommand((CommandSender)Bukkit.getConsoleSender(), (String)command);
                        this.plugin.runAsync(finish -> this.finishReward(id, teamId, ok));
                    });
                    return;
                }
                catch (Exception ex) {
                    this.markRewardUnknown(id, ex);
                }
            });
        }
    }

    private void finishReward(String id, int teamId, boolean ok) {
        try (Connection c = this.repository.connection();
             PreparedStatement done = c.prepareStatement("UPDATE coreteams_reward_jobs SET status=?,completed_at=?,error_message=? WHERE id=? AND status='DISPATCHING'");){
            done.setString(1, ok ? "SUCCEEDED" : "FAILED");
            done.setLong(2, System.currentTimeMillis());
            if (ok) {
                done.setNull(3, 12);
            } else {
                done.setString(3, "Command dispatcher returned false");
            }
            done.setString(4, id);
            done.executeUpdate();
            Team rewardTeam = this.plugin.getTeamStorageUtil().findTeam(teamId).orElse(null);
            this.plugin.getAuditService().system(CoreModels.Category.PRESTIGE, ok ? "REWARD_COMMAND_DISPATCHED" : "REWARD_COMMAND_FAILED", ok ? CoreModels.Outcome.SUCCESS : CoreModels.Outcome.FAILED, ok ? CoreModels.Severity.INFO : CoreModels.Severity.WARN, rewardTeam, id, "{\"job\":\"" + id + "\"}", ok ? null : "Command dispatcher returned false");
        }
        catch (Exception ex) {
            this.markRewardUnknown(id, ex);
        }
    }

    private void markRewardUnknown(String id, Exception ex) {
        this.plugin.log(Level.SEVERE, "Reward dispatch failed for job " + id, ex);
        try (Connection c = this.repository.connection();
             PreparedStatement s = c.prepareStatement("UPDATE coreteams_reward_jobs SET status='UNKNOWN',error_message=? WHERE id=?");){
            s.setString(1, ex.getMessage());
            s.setString(2, id);
            s.executeUpdate();
        }
        catch (SQLException sQLException) {
            // empty catch block
        }
    }

    public void retryReward(CommandSender actor, String jobId, Consumer<Boolean> callback) {
        String correlation = UUID.randomUUID().toString();
        this.plugin.runAsync(task -> {
            boolean claimed = false;
            Integer teamId = null;
            try (Connection c = this.repository.connection();){
                try (PreparedStatement q = c.prepareStatement("SELECT team_id FROM coreteams_reward_jobs WHERE id=?");){
                    q.setString(1, jobId);
                    try (ResultSet r = q.executeQuery();){
                        if (r.next()) {
                            teamId = r.getInt(1);
                        }
                    }
                }
                try (PreparedStatement s = c.prepareStatement("UPDATE coreteams_reward_jobs SET status='PENDING',error_message=NULL WHERE id=? AND status IN ('FAILED','UNKNOWN')");){
                    s.setString(1, jobId);
                    claimed = s.executeUpdate() == 1;
                }
                Team team = teamId == null ? null : (Team)this.plugin.getTeamStorageUtil().findTeam(teamId).orElse(null);
                this.plugin.getAuditService().log(CoreModels.Category.ADMIN, "REWARD_RETRY", claimed ? CoreModels.Outcome.SUCCESS : CoreModels.Outcome.DENIED, CoreModels.Severity.WARN, actor, team, null, correlation, "{\"job\":\"" + jobId + "\"}", claimed ? null : "INVALID_STATUS", null);
            }
            catch (SQLException ex) {
                this.plugin.log(Level.SEVERE, "Reward retry failed", ex);
            }
            boolean ready = claimed;
            this.plugin.runSync(sync -> {
                if (ready) {
                    this.dispatchRewards(List.of(jobId));
                }
                callback.accept(ready);
            });
        });
    }

    public void resolveReward(CommandSender actor, String jobId, Consumer<Boolean> callback) {
        String correlation = UUID.randomUUID().toString();
        this.plugin.runAsync(task -> {
            boolean ok = false;
            Integer teamId = null;
            try (Connection c = this.repository.connection();){
                try (PreparedStatement q = c.prepareStatement("SELECT team_id FROM coreteams_reward_jobs WHERE id=?");){
                    q.setString(1, jobId);
                    try (ResultSet r = q.executeQuery();){
                        if (r.next()) {
                            teamId = r.getInt(1);
                        }
                    }
                }
                try (PreparedStatement s = c.prepareStatement("UPDATE coreteams_reward_jobs SET status='MANUALLY_RESOLVED',completed_at=? WHERE id=? AND status IN ('FAILED','UNKNOWN','PENDING')");){
                    s.setLong(1, System.currentTimeMillis());
                    s.setString(2, jobId);
                    ok = s.executeUpdate() == 1;
                }
                this.plugin.getAuditService().log(CoreModels.Category.ADMIN, "REWARD_MANUAL_RESOLVE", ok ? CoreModels.Outcome.SUCCESS : CoreModels.Outcome.DENIED, CoreModels.Severity.WARN, actor, teamId == null ? null : (Team)this.plugin.getTeamStorageUtil().findTeam(teamId).orElse(null), null, correlation, "{\"job\":\"" + jobId + "\"}", ok ? null : "INVALID_STATUS", null);
            }
            catch (SQLException ex) {
                this.plugin.log(Level.SEVERE, "Reward resolution failed", ex);
            }
            boolean result = ok;
            this.plugin.runSync(sync -> callback.accept(result));
        });
    }

    private String resolve(String template, Team team, CoreConfigManager.PrestigeLevel level, Player leader) {
        return template.replace("%team_leader%", leader.getName()).replace("%team_leader_uuid%", leader.getUniqueId().toString()).replace("%team_name%", team.getName()).replace("%team_id%", String.valueOf(team.getId())).replace("%prestige%", String.valueOf(level.number())).replace("%shard_amount%", String.valueOf(level.reward().shardAmount())).replace("%amount%", String.valueOf(level.reward().shardAmount()));
    }

    private static int scalar(Connection c, String sql, Object ... args) throws SQLException {
        try (PreparedStatement s = c.prepareStatement(sql);){
            int n;
            block13: {
                for (int i = 0; i < args.length; ++i) {
                    s.setObject(i + 1, args[i]);
                }
                ResultSet r = s.executeQuery();
                try {
                    int n2 = n = r.next() ? r.getInt(1) : 0;
                    if (r == null) break block13;
                }
                catch (Throwable throwable) {
                    if (r != null) {
                        try {
                            r.close();
                        }
                        catch (Throwable throwable2) {
                            throwable.addSuppressed(throwable2);
                        }
                    }
                    throw throwable;
                }
                r.close();
            }
            return n;
        }
    }

    private static CoreModels.Progress map(ResultSet r) throws SQLException {
        int mo = r.getInt("member_limit_override");
        Integer member = r.wasNull() ? null : Integer.valueOf(mo);
        return new CoreModels.Progress(r.getInt("team_id"), r.getInt("prestige_level"), r.getBigDecimal("bank_balance"), r.getLong("lifetime_points"), r.getLong("season_points"), r.getLong("created_at"), r.getLong("state_version"), member, r.getBigDecimal("bank_capacity_override"), r.getBoolean("grandfathered_bank"));
    }

    public record RequirementCheck(boolean met, List<String> missing, CoreModels.Progress progress, CoreConfigManager.PrestigeLevel target, int completedObjectives, int majorAchievements) {
    }

    public record UpgradeResult(boolean success, String code, String correlation, int fromLevel, int toLevel, BigDecimal balanceAfter, List<String> rewardJobIds, List<String> missing) {
        static UpgradeResult failed(String code, String correlation) {
            return new UpgradeResult(false, code, correlation, 0, 0, null, List.of(), List.of());
        }
    }
}


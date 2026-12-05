/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.core.admin;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.api.events.TeamBankTransactionEvent;
import dev.xf3d3.ultimateteams.core.config.CoreConfigManager;
import dev.xf3d3.ultimateteams.core.model.CoreModels;
import dev.xf3d3.ultimateteams.models.Team;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;

public final class CoreAdminService {
    private final UltimateTeams plugin;

    public CoreAdminService(UltimateTeams plugin) {
        this.plugin = plugin;
    }

    public void setPrestige(CommandSender actor, Team team, int target, String reason, Consumer<Boolean> callback) {
        if (!this.plugin.getCoreConfig().levels().containsKey(target)) {
            callback.accept(false);
            return;
        }
        String correlation = UUID.randomUUID().toString();
        this.plugin.runAsync(task -> {
            boolean ok = false;
            try (Connection c = this.plugin.getCoreRepository().connection();){
                c.setAutoCommit(false);
                try {
                    UUID uUID;
                    Player p;
                    CoreModels.Progress before = this.plugin.getCoreRepository().progress(c, team.getId());
                    CoreConfigManager.PrestigeLevel targetLevel = this.plugin.getCoreConfig().level(target);
                    Integer memberOverride = team.getMembers().size() > targetLevel.reward().memberLimit() ? Integer.valueOf(team.getMembers().size()) : null;
                    boolean grandfathered = before.bankBalance().compareTo(targetLevel.reward().bankCapacity()) > 0;
                    try (PreparedStatement u = c.prepareStatement("UPDATE coreteams_progress SET prestige_level=?,prestige_reached_at=?,member_limit_override=?,grandfathered_bank=?,state_version=state_version+1 WHERE team_id=? AND state_version=?");){
                        u.setInt(1, target);
                        u.setLong(2, System.currentTimeMillis());
                        if (memberOverride == null) {
                            u.setNull(3, 4);
                        } else {
                            u.setInt(3, memberOverride);
                        }
                        u.setBoolean(4, grandfathered);
                        u.setInt(5, team.getId());
                        u.setLong(6, before.stateVersion());
                        if (u.executeUpdate() != 1) {
                            throw new SQLException("Concurrent state change");
                        }
                    }
                    try (PreparedStatement h = c.prepareStatement("INSERT INTO coreteams_prestige_history(id,team_id,from_level,to_level,cost,leader_uuid,leader_name,requirements_json,rewards_json,actor_type,actor_uuid,correlation_id,created_at) VALUES(?,?,?,?,0,?,?,?,?,?,?,?,?)");){
                        String string;
                        h.setString(1, UUID.randomUUID().toString());
                        h.setInt(2, team.getId());
                        h.setInt(3, before.prestige());
                        h.setInt(4, target);
                        h.setString(5, team.getOwner().toString());
                        h.setString(6, Bukkit.getOfflinePlayer((UUID)team.getOwner()).getName());
                        h.setString(7, "{\"adminOverride\":true,\"reason\":\"" + CoreAdminService.escape(reason) + "\"}");
                        h.setString(8, this.plugin.getGson().toJson(targetLevel.reward()));
                        h.setString(9, "ADMIN");
                        if (actor instanceof Player) {
                            p = (Player)actor;
                            string = p.getUniqueId().toString();
                        } else {
                            string = null;
                        }
                        h.setString(10, string);
                        h.setString(11, correlation);
                        h.setLong(12, System.currentTimeMillis());
                        h.executeUpdate();
                    }
                    CoreModels.Builder builder = CoreModels.AuditEvent.builder(CoreModels.Category.ADMIN, "ADMIN_PRESTIGE_SET").server(this.plugin.getCoreConfig().serverId());
                    CoreModels.ActorType actorType = this.plugin.getAuditService().actorType(actor);
                    if (actor instanceof Player) {
                        p = (Player)actor;
                        uUID = p.getUniqueId();
                    } else {
                        uUID = null;
                    }
                    CoreModels.AuditEvent event = builder.actor(actorType, uUID, actor.getName()).team(team.getId(), team.getName()).states("{\"prestige\":" + before.prestige() + "}", "{\"prestige\":" + target + "}").metadata("{\"reason\":\"" + CoreAdminService.escape(reason) + "\"}").correlation(correlation).build();
                    this.plugin.getCoreRepository().insertAudit(c, event);
                    c.commit();
                    CoreModels.Progress after = this.plugin.getCoreRepository().progress(c, team.getId());
                    this.plugin.getPrestigeService().prime(after);
                    ok = true;
                }
                catch (Exception ex) {
                    c.rollback();
                    throw ex;
                }
            }
            catch (Exception ex) {
                this.plugin.getAuditService().system(CoreModels.Category.ADMIN, "ADMIN_PRESTIGE_SET", CoreModels.Outcome.FAILED, CoreModels.Severity.CRITICAL, team, correlation, null, ex.getMessage());
            }
            boolean result = ok;
            this.plugin.runSync(sync -> callback.accept(result));
        });
    }

    public void adjustBank(CommandSender actor, Team team, BigDecimal delta, String reason, Consumer<Boolean> callback) {
        UUID uUID;
        String correlation = UUID.randomUUID().toString();
        if (actor instanceof Player) {
            Player p = (Player)actor;
            uUID = p.getUniqueId();
        } else {
            uUID = null;
        }
        UUID actorId = uUID;
        BigDecimal[] balances = new BigDecimal[2];
        this.plugin.runAsync(task -> {
            boolean ok = false;
            try (Connection c = this.plugin.getCoreRepository().connection();){
                c.setAutoCommit(false);
                try {
                    CoreModels.Progress before = this.plugin.getCoreRepository().progress(c, team.getId());
                    BigDecimal after = before.bankBalance().add(delta);
                    if (after.signum() < 0) {
                        throw new SQLException("Adjustment would make bank negative");
                    }
                    try (PreparedStatement u = c.prepareStatement("UPDATE coreteams_progress SET bank_balance=?,state_version=state_version+1 WHERE team_id=? AND state_version=?");){
                        u.setBigDecimal(1, after);
                        u.setInt(2, team.getId());
                        u.setLong(3, before.stateVersion());
                        if (u.executeUpdate() != 1) {
                            throw new SQLException("Concurrent state change");
                        }
                    }
                    this.plugin.getCoreRepository().insertBankLedger(c, team.getId(), delta.signum() >= 0 ? CoreModels.BankType.ADMIN_CREDIT : CoreModels.BankType.ADMIN_DEBIT, actorId, actor.getName(), delta.abs(), before.bankBalance(), after, reason, correlation);
                    CoreModels.AuditEvent event = CoreModels.AuditEvent.builder(CoreModels.Category.ADMIN, "ADMIN_BANK_ADJUST").server(this.plugin.getCoreConfig().serverId()).actor(this.plugin.getAuditService().actorType(actor), actorId, actor.getName()).team(team.getId(), team.getName()).amount(delta.abs(), "money").states("{\"balance\":" + String.valueOf(before.bankBalance()) + "}", "{\"balance\":" + String.valueOf(after) + "}").metadata("{\"reason\":\"" + CoreAdminService.escape(reason) + "\"}").correlation(correlation).build();
                    this.plugin.getCoreRepository().insertAudit(c, event);
                    c.commit();
                    team.setBalance(after.doubleValue());
                    this.plugin.getPrestigeService().prime(this.plugin.getCoreRepository().progress(c, team.getId()));
                    balances[0] = before.bankBalance();
                    balances[1] = after;
                    ok = true;
                }
                catch (Exception ex) {
                    c.rollback();
                    throw ex;
                }
            }
            catch (Exception ex) {
                this.plugin.getAuditService().system(CoreModels.Category.ADMIN, "ADMIN_BANK_ADJUST", CoreModels.Outcome.FAILED, CoreModels.Severity.CRITICAL, team, correlation, null, ex.getMessage());
            }
            boolean result = ok;
            this.plugin.runSync(sync -> {
                if (result) {
                    this.plugin.getServer().getPluginManager().callEvent((Event)new TeamBankTransactionEvent(team.getId(), team.getName(), delta.signum() >= 0 ? CoreModels.BankType.ADMIN_CREDIT.name() : CoreModels.BankType.ADMIN_DEBIT.name(), actorId, delta.abs(), balances[0], balances[1], correlation));
                }
                callback.accept(result);
            });
        });
    }

    public void revokeObjective(CommandSender actor, Team team, String objective, String reason, Consumer<Boolean> callback) {
        UUID uUID;
        String correlation = UUID.randomUUID().toString();
        CoreModels.ActorType actorType = this.plugin.getAuditService().actorType(actor);
        if (actor instanceof Player) {
            Player p = (Player)actor;
            uUID = p.getUniqueId();
        } else {
            uUID = null;
        }
        UUID actorId = uUID;
        String actorName = actor.getName();
        this.plugin.runAsync(task -> {
            boolean ok = false;
            try (Connection c = this.plugin.getCoreRepository().connection();){
                c.setAutoCommit(false);
                try (PreparedStatement s = c.prepareStatement("DELETE FROM coreteams_objectives WHERE team_id=? AND objective_id=?");){
                    s.setInt(1, team.getId());
                    s.setString(2, objective);
                    ok = s.executeUpdate() > 0;
                    CoreModels.AuditEvent event = CoreModels.AuditEvent.builder(CoreModels.Category.ADMIN, "OBJECTIVE_REVOKED").server(this.plugin.getCoreConfig().serverId()).severity(CoreModels.Severity.WARN).outcome(ok ? CoreModels.Outcome.SUCCESS : CoreModels.Outcome.DENIED).actor(actorType, actorId, actorName).team(team.getId(), team.getName()).metadata("{\"objective\":\"" + CoreAdminService.escape(objective) + "\",\"reason\":\"" + CoreAdminService.escape(reason) + "\"}").correlation(correlation).error(ok ? null : "NOT_FOUND", null).build();
                    this.plugin.getCoreRepository().insertAudit(c, event);
                    c.commit();
                }
                catch (Exception ex) {
                    c.rollback();
                    throw ex;
                }
                finally {
                    c.setAutoCommit(true);
                }
            }
            catch (SQLException ex) {
                this.plugin.getAuditService().system(CoreModels.Category.ADMIN, "OBJECTIVE_REVOKED", CoreModels.Outcome.FAILED, CoreModels.Severity.CRITICAL, team, correlation, null, ex.getMessage());
            }
            boolean result = ok;
            this.plugin.runSync(sync -> callback.accept(result));
        });
    }

    private static String escape(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}


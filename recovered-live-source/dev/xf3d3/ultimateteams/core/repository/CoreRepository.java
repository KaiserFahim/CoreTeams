/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.core.repository;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.core.model.CoreModels;
import dev.xf3d3.ultimateteams.models.Team;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Level;

public final class CoreRepository {
    private final UltimateTeams plugin;

    public CoreRepository(UltimateTeams plugin) {
        this.plugin = plugin;
    }

    public void migrate(Collection<Team> existingTeams, int defaultPrestige) throws SQLException {
        try (Connection c = this.plugin.getDatabase().getConnection();){
            boolean mysql = c.getMetaData().getDatabaseProductName().toLowerCase(Locale.ROOT).contains("mysql") || c.getMetaData().getDatabaseProductName().toLowerCase(Locale.ROOT).contains("maria");
            String text = mysql ? "LONGTEXT" : "TEXT";
            c.setAutoCommit(false);
            try (Statement s = c.createStatement();){
                for (String sql : this.schema(text)) {
                    s.execute(sql);
                }
                for (int version = 1; version <= 2; ++version) {
                    try {
                        s.execute("INSERT INTO coreteams_schema_version(version, applied_at) VALUES (" + version + "," + System.currentTimeMillis() + ")");
                        continue;
                    }
                    catch (SQLException sQLException) {
                        // empty catch block
                    }
                }
            }
            for (Team team : existingTeams) {
                this.ensureProgress(c, team, defaultPrestige);
            }
            c.commit();
        }
        this.createIndexesBestEffort();
    }

    public void ensureSchema(Connection c) throws SQLException {
        try (Statement s = c.createStatement();){
            for (String sql : this.schema("TEXT")) {
                s.execute(sql);
            }
        }
    }

    private List<String> schema(String text) {
        return List.of("CREATE TABLE IF NOT EXISTS coreteams_schema_version(version INTEGER PRIMARY KEY, applied_at BIGINT NOT NULL)", "CREATE TABLE IF NOT EXISTS coreteams_progress(team_id INTEGER PRIMARY KEY, prestige_level INTEGER NOT NULL, bank_balance DECIMAL(20,2) NOT NULL, lifetime_points BIGINT NOT NULL, season_points BIGINT NOT NULL, created_at BIGINT NOT NULL, prestige_reached_at BIGINT NOT NULL, state_version BIGINT NOT NULL, member_limit_override INTEGER NULL, bank_capacity_override DECIMAL(20,2) NULL, grandfathered_bank BOOLEAN NOT NULL)", "CREATE TABLE IF NOT EXISTS coreteams_audit(id VARCHAR(36) PRIMARY KEY, created_at BIGINT NOT NULL, server_id VARCHAR(64) NOT NULL, severity VARCHAR(16) NOT NULL, category VARCHAR(24) NOT NULL, action VARCHAR(64) NOT NULL, outcome VARCHAR(16) NOT NULL, actor_type VARCHAR(16) NOT NULL, actor_uuid VARCHAR(36) NULL, actor_name VARCHAR(64) NULL, team_id INTEGER NULL, team_name VARCHAR(64) NULL, target_uuid VARCHAR(36) NULL, target_name VARCHAR(64) NULL, amount DECIMAL(20,2) NULL, currency VARCHAR(32) NULL, before_json " + text + " NULL, after_json " + text + " NULL, metadata_json " + text + " NULL, correlation_id VARCHAR(36) NULL, error_code VARCHAR(64) NULL, error_message " + text + " NULL)", "CREATE TABLE IF NOT EXISTS coreteams_bank_ledger(id VARCHAR(36) PRIMARY KEY, team_id INTEGER NOT NULL, transaction_type VARCHAR(32) NOT NULL, actor_uuid VARCHAR(36) NULL, actor_name VARCHAR(64) NULL, amount DECIMAL(20,2) NOT NULL, balance_before DECIMAL(20,2) NOT NULL, balance_after DECIMAL(20,2) NOT NULL, reason VARCHAR(255) NULL, correlation_id VARCHAR(36) NOT NULL, created_at BIGINT NOT NULL)", "CREATE TABLE IF NOT EXISTS coreteams_prestige_history(id VARCHAR(36) PRIMARY KEY, team_id INTEGER NOT NULL, from_level INTEGER NOT NULL, to_level INTEGER NOT NULL, cost DECIMAL(20,2) NOT NULL, leader_uuid VARCHAR(36) NOT NULL, leader_name VARCHAR(64) NOT NULL, requirements_json " + text + " NOT NULL, rewards_json " + text + " NOT NULL, actor_type VARCHAR(16) NOT NULL, actor_uuid VARCHAR(36) NULL, correlation_id VARCHAR(36) NOT NULL, created_at BIGINT NOT NULL)", "CREATE TABLE IF NOT EXISTS coreteams_reward_jobs(id VARCHAR(36) PRIMARY KEY, team_id INTEGER NOT NULL, prestige_level INTEGER NOT NULL, reward_key VARCHAR(96) NOT NULL, reward_type VARCHAR(32) NOT NULL, recipient_uuid VARCHAR(36) NOT NULL, recipient_name VARCHAR(64) NOT NULL, payload_json " + text + " NOT NULL, resolved_command " + text + " NULL, status VARCHAR(24) NOT NULL, created_at BIGINT NOT NULL, attempted_at BIGINT NULL, completed_at BIGINT NULL, error_message " + text + " NULL, UNIQUE(team_id, prestige_level, reward_key))", "CREATE TABLE IF NOT EXISTS coreteams_point_ledger(id VARCHAR(36) PRIMARY KEY, team_id INTEGER NOT NULL, scope VARCHAR(16) NOT NULL, delta BIGINT NOT NULL, source_type VARCHAR(32) NOT NULL, source_event_id VARCHAR(128) NULL, reason VARCHAR(255) NOT NULL, actor_uuid VARCHAR(36) NULL, correlation_id VARCHAR(36) NULL, created_at BIGINT NOT NULL)", "CREATE TABLE IF NOT EXISTS coreteams_point_dedupe(team_id INTEGER NOT NULL, source_type VARCHAR(32) NOT NULL, source_event_id VARCHAR(128) NOT NULL, PRIMARY KEY(team_id, source_type, source_event_id))", "CREATE TABLE IF NOT EXISTS coreteams_objectives(team_id INTEGER NOT NULL, objective_id VARCHAR(96) NOT NULL, progress DECIMAL(20,4) NOT NULL, completed_count INTEGER NOT NULL, completed_at BIGINT NULL, last_source_event_id VARCHAR(128) NULL, updated_at BIGINT NOT NULL, PRIMARY KEY(team_id, objective_id))", "CREATE TABLE IF NOT EXISTS coreteams_member_history(id VARCHAR(36) PRIMARY KEY, team_id INTEGER NOT NULL, player_uuid VARCHAR(36) NOT NULL, player_name VARCHAR(64) NULL, event_type VARCHAR(32) NOT NULL, old_role VARCHAR(16) NULL, new_role VARCHAR(16) NULL, actor_uuid VARCHAR(36) NULL, created_at BIGINT NOT NULL)", "CREATE TABLE IF NOT EXISTS coreteams_playtime(player_uuid VARCHAR(36) NOT NULL, day_epoch BIGINT NOT NULL, millis BIGINT NOT NULL, PRIMARY KEY(player_uuid, day_epoch))", "CREATE TABLE IF NOT EXISTS coreteams_storage_sessions(id VARCHAR(36) PRIMARY KEY, team_id INTEGER NOT NULL, team_name VARCHAR(64) NOT NULL, player_uuid VARCHAR(36) NOT NULL, player_name VARCHAR(64) NOT NULL, container_id INTEGER NOT NULL, opened_at BIGINT NOT NULL, closed_at BIGINT NULL, changed_slots INTEGER NOT NULL, summary_json " + text + " NULL, before_snapshot " + text + " NULL, after_snapshot " + text + " NULL)", "CREATE TABLE IF NOT EXISTS coreteams_alerts(id VARCHAR(36) PRIMARY KEY, created_at BIGINT NOT NULL, severity VARCHAR(16) NOT NULL, team_id INTEGER NULL, player_uuid VARCHAR(36) NULL, alert_type VARCHAR(64) NOT NULL, message " + text + " NOT NULL, metadata_json " + text + " NULL, resolved_at BIGINT NULL, resolved_by VARCHAR(36) NULL)", "CREATE TABLE IF NOT EXISTS coreteams_compensations(id VARCHAR(36) PRIMARY KEY, team_id INTEGER NOT NULL, player_uuid VARCHAR(36) NOT NULL, amount DECIMAL(20,2) NOT NULL, direction VARCHAR(16) NOT NULL, status VARCHAR(24) NOT NULL, correlation_id VARCHAR(36) NOT NULL, error_message " + text + " NULL, created_at BIGINT NOT NULL, resolved_at BIGINT NULL)", "CREATE TABLE IF NOT EXISTS coreteams_season_archive(season_id VARCHAR(64) NOT NULL, team_id INTEGER NOT NULL, points BIGINT NOT NULL, objectives INTEGER NOT NULL, prestige INTEGER NOT NULL, archived_at BIGINT NOT NULL, PRIMARY KEY(season_id, team_id))", "CREATE TABLE IF NOT EXISTS coreteams_season_runs(season_id VARCHAR(64) PRIMARY KEY, archived_at BIGINT NOT NULL, actor_uuid VARCHAR(36) NULL, correlation_id VARCHAR(36) NOT NULL)");
    }

    private void createIndexesBestEffort() {
        List<String> indexes = List.of("CREATE INDEX coreteams_audit_created_idx ON coreteams_audit(created_at)", "CREATE INDEX coreteams_audit_team_idx ON coreteams_audit(team_id, created_at)", "CREATE INDEX coreteams_audit_actor_idx ON coreteams_audit(actor_uuid, created_at)", "CREATE INDEX coreteams_audit_target_idx ON coreteams_audit(target_uuid, created_at)", "CREATE INDEX coreteams_audit_category_idx ON coreteams_audit(category, created_at)", "CREATE INDEX coreteams_audit_severity_idx ON coreteams_audit(severity, created_at)", "CREATE INDEX coreteams_audit_correlation_idx ON coreteams_audit(correlation_id)", "CREATE INDEX coreteams_bank_team_idx ON coreteams_bank_ledger(team_id, created_at)", "CREATE INDEX coreteams_bank_actor_idx ON coreteams_bank_ledger(actor_uuid, created_at)", "CREATE INDEX coreteams_storage_team_idx ON coreteams_storage_sessions(team_id, opened_at)", "CREATE INDEX coreteams_reward_team_idx ON coreteams_reward_jobs(team_id, created_at)", "CREATE INDEX coreteams_reward_status_idx ON coreteams_reward_jobs(status, created_at)", "CREATE INDEX coreteams_alert_team_idx ON coreteams_alerts(team_id, created_at)", "CREATE INDEX coreteams_alert_player_idx ON coreteams_alerts(player_uuid, created_at)");
        try (Connection c = this.plugin.getDatabase().getConnection();
             Statement s = c.createStatement();){
            for (String index : indexes) {
                try {
                    s.execute(index);
                }
                catch (SQLException sQLException) {}
            }
        }
        catch (SQLException ex) {
            this.plugin.log(Level.WARNING, "Could not create CoreTeams indexes", ex);
        }
    }

    private void ensureProgress(Connection c, Team team, int defaultPrestige) throws SQLException {
        try (PreparedStatement q = c.prepareStatement("SELECT team_id FROM coreteams_progress WHERE team_id=?");){
            q.setInt(1, team.getId());
            try (ResultSet rs = q.executeQuery();){
                if (rs.next()) {
                    return;
                }
            }
        }
        try (PreparedStatement s = c.prepareStatement("INSERT INTO coreteams_progress(team_id,prestige_level,bank_balance,lifetime_points,season_points,created_at,prestige_reached_at,state_version,member_limit_override,bank_capacity_override,grandfathered_bank) VALUES(?,?,?,?,?,?,?,?,?,?,?)");){
            long now = System.currentTimeMillis();
            s.setInt(1, team.getId());
            s.setInt(2, defaultPrestige);
            s.setBigDecimal(3, BigDecimal.valueOf(team.getBalance()));
            s.setLong(4, 0L);
            s.setLong(5, 0L);
            s.setLong(6, now);
            s.setLong(7, now);
            s.setLong(8, 0L);
            s.setNull(9, 4);
            s.setNull(10, 3);
            s.setBoolean(11, false);
            s.executeUpdate();
        }
    }

    public void ensureTeam(Team team, int defaultPrestige) throws SQLException {
        try (Connection c = this.plugin.getDatabase().getConnection();){
            this.ensureProgress(c, team, defaultPrestige);
        }
    }

    public void grandfatherIfOverCapacity(int teamId, BigDecimal capacity) throws SQLException {
        try (Connection c = this.plugin.getDatabase().getConnection();
             PreparedStatement s = c.prepareStatement("UPDATE coreteams_progress SET grandfathered_bank=TRUE WHERE team_id=? AND bank_balance>?");){
            s.setInt(1, teamId);
            s.setBigDecimal(2, capacity);
            s.executeUpdate();
        }
    }

    public void grandfatherMemberLimit(int teamId, int currentMembers, int configuredLimit) throws SQLException {
        if (currentMembers <= configuredLimit) {
            return;
        }
        try (Connection c = this.plugin.getDatabase().getConnection();
             PreparedStatement s = c.prepareStatement("UPDATE coreteams_progress SET member_limit_override=? WHERE team_id=? AND (member_limit_override IS NULL OR member_limit_override<?)");){
            s.setInt(1, currentMembers);
            s.setInt(2, teamId);
            s.setInt(3, currentMembers);
            s.executeUpdate();
        }
    }

    public CoreModels.Progress progress(int teamId) throws SQLException {
        try (Connection c = this.plugin.getDatabase().getConnection();){
            CoreModels.Progress progress = this.progress(c, teamId);
            return progress;
        }
    }

    public CoreModels.Progress progress(Connection c, int teamId) throws SQLException {
        try (PreparedStatement s = c.prepareStatement("SELECT * FROM coreteams_progress WHERE team_id=?");){
            CoreModels.Progress progress;
            block13: {
                s.setInt(1, teamId);
                ResultSet r = s.executeQuery();
                try {
                    if (!r.next()) {
                        throw new SQLException("No progression row for team " + teamId);
                    }
                    progress = this.mapProgress(r);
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
            return progress;
        }
    }

    private CoreModels.Progress mapProgress(ResultSet r) throws SQLException {
        int member = r.getInt("member_limit_override");
        Integer memberOverride = r.wasNull() ? null : Integer.valueOf(member);
        BigDecimal capacity = r.getBigDecimal("bank_capacity_override");
        return new CoreModels.Progress(r.getInt("team_id"), r.getInt("prestige_level"), r.getBigDecimal("bank_balance"), r.getLong("lifetime_points"), r.getLong("season_points"), r.getLong("created_at"), r.getLong("state_version"), memberOverride, capacity, r.getBoolean("grandfathered_bank"));
    }

    public Optional<CoreModels.Progress> mutateBalance(int teamId, BigDecimal delta, BigDecimal capacity, long expectedVersion) throws SQLException {
        String sql = delta.signum() >= 0 ? "UPDATE coreteams_progress SET bank_balance=bank_balance+?,state_version=state_version+1 WHERE team_id=? AND state_version=? AND (? IS NULL OR bank_balance+?<=?)" : "UPDATE coreteams_progress SET bank_balance=bank_balance+?,state_version=state_version+1 WHERE team_id=? AND state_version=? AND bank_balance+?>=0";
        try (Connection c = this.plugin.getDatabase().getConnection();
             PreparedStatement s = c.prepareStatement(sql);){
            s.setBigDecimal(1, delta);
            s.setInt(2, teamId);
            s.setLong(3, expectedVersion);
            if (delta.signum() >= 0) {
                if (capacity == null) {
                    s.setNull(4, 3);
                } else {
                    s.setBigDecimal(4, capacity);
                }
                s.setBigDecimal(5, delta);
                if (capacity == null) {
                    s.setNull(6, 3);
                } else {
                    s.setBigDecimal(6, capacity);
                }
            } else {
                s.setBigDecimal(4, delta);
            }
            if (s.executeUpdate() != 1) {
                Optional<CoreModels.Progress> optional = Optional.empty();
                return optional;
            }
        }
        return Optional.of(this.progress(teamId));
    }

    public void insertBankLedger(Connection c, int teamId, CoreModels.BankType type, UUID actor, String actorName, BigDecimal amount, BigDecimal before, BigDecimal after, String reason, String correlation) throws SQLException {
        try (PreparedStatement s = c.prepareStatement("INSERT INTO coreteams_bank_ledger(id,team_id,transaction_type,actor_uuid,actor_name,amount,balance_before,balance_after,reason,correlation_id,created_at) VALUES(?,?,?,?,?,?,?,?,?,?,?)");){
            s.setString(1, UUID.randomUUID().toString());
            s.setInt(2, teamId);
            s.setString(3, type.name());
            CoreRepository.nullable(s, 4, actor == null ? null : actor.toString());
            CoreRepository.nullable(s, 5, actorName);
            s.setBigDecimal(6, amount);
            s.setBigDecimal(7, before);
            s.setBigDecimal(8, after);
            CoreRepository.nullable(s, 9, reason);
            s.setString(10, correlation);
            s.setLong(11, System.currentTimeMillis());
            s.executeUpdate();
        }
    }

    public boolean insertAudit(CoreModels.AuditEvent e) {
        boolean bl;
        block9: {
            if (!this.plugin.getCoreConfig().auditEnabled()) {
                return true;
            }
            Connection c = this.plugin.getDatabase().getConnection();
            try {
                this.insertAudit(c, e);
                bl = true;
                if (c == null) break block9;
            }
            catch (Throwable throwable) {
                try {
                    if (c != null) {
                        try {
                            c.close();
                        }
                        catch (Throwable throwable2) {
                            throwable.addSuppressed(throwable2);
                        }
                    }
                    throw throwable;
                }
                catch (SQLException ex) {
                    this.plugin.log(Level.SEVERE, "Audit write failed for " + e.id(), ex);
                    return false;
                }
            }
            c.close();
        }
        return bl;
    }

    public void insertAudit(Connection c, CoreModels.AuditEvent e) throws SQLException {
        try (PreparedStatement s = c.prepareStatement("INSERT INTO coreteams_audit(id,created_at,server_id,severity,category,action,outcome,actor_type,actor_uuid,actor_name,team_id,team_name,target_uuid,target_name,amount,currency,before_json,after_json,metadata_json,correlation_id,error_code,error_message) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)");){
            int i = 1;
            s.setString(i++, e.id());
            s.setLong(i++, e.createdAt());
            s.setString(i++, e.serverId());
            s.setString(i++, e.severity().name());
            s.setString(i++, e.category().name());
            s.setString(i++, e.action());
            s.setString(i++, e.outcome().name());
            s.setString(i++, e.actorType().name());
            CoreRepository.nullable(s, i++, e.actorUuid() == null ? null : e.actorUuid().toString());
            CoreRepository.nullable(s, i++, e.actorName());
            CoreRepository.nullableInt(s, i++, e.teamId());
            CoreRepository.nullable(s, i++, e.teamName());
            CoreRepository.nullable(s, i++, e.targetUuid() == null ? null : e.targetUuid().toString());
            CoreRepository.nullable(s, i++, e.targetName());
            CoreRepository.nullableDecimal(s, i++, e.amount());
            CoreRepository.nullable(s, i++, e.currency());
            CoreRepository.nullable(s, i++, e.beforeJson());
            CoreRepository.nullable(s, i++, e.afterJson());
            CoreRepository.nullable(s, i++, e.metadataJson());
            CoreRepository.nullable(s, i++, e.correlationId());
            CoreRepository.nullable(s, i++, e.errorCode());
            CoreRepository.nullable(s, i, e.errorMessage());
            s.executeUpdate();
        }
    }

    /*
     * Exception decompiling
     */
    public List<CoreModels.AuditEvent> audits(CoreModels.AuditFilter f) throws SQLException {
        /*
         * This method has failed to decompile.  When submitting a bug report, please provide this stack trace, and (if you hold appropriate legal rights) the relevant class file.
         * 
         * org.benf.cfr.reader.util.ConfusedCFRException: Started 2 blocks at once
         *     at org.benf.cfr.reader.bytecode.analysis.opgraph.Op04StructuredStatement.getStartingBlocks(Op04StructuredStatement.java:412)
         *     at org.benf.cfr.reader.bytecode.analysis.opgraph.Op04StructuredStatement.buildNestedBlocks(Op04StructuredStatement.java:487)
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

    private CoreModels.AuditEvent mapAudit(ResultSet r) throws SQLException {
        return new CoreModels.AuditEvent(r.getString("id"), r.getLong("created_at"), r.getString("server_id"), CoreModels.Severity.valueOf(r.getString("severity")), CoreModels.Category.valueOf(r.getString("category")), r.getString("action"), CoreModels.Outcome.valueOf(r.getString("outcome")), CoreModels.ActorType.valueOf(r.getString("actor_type")), CoreRepository.uuid(r.getString("actor_uuid")), r.getString("actor_name"), (Integer)r.getObject("team_id"), r.getString("team_name"), CoreRepository.uuid(r.getString("target_uuid")), r.getString("target_name"), r.getBigDecimal("amount"), r.getString("currency"), r.getString("before_json"), r.getString("after_json"), r.getString("metadata_json"), r.getString("correlation_id"), r.getString("error_code"), r.getString("error_message"));
    }

    /*
     * Exception decompiling
     */
    public long withdrawnSince(int teamId, UUID actor, long since) throws SQLException {
        /*
         * This method has failed to decompile.  When submitting a bug report, please provide this stack trace, and (if you hold appropriate legal rights) the relevant class file.
         * 
         * org.benf.cfr.reader.util.ConfusedCFRException: Started 2 blocks at once
         *     at org.benf.cfr.reader.bytecode.analysis.opgraph.Op04StructuredStatement.getStartingBlocks(Op04StructuredStatement.java:412)
         *     at org.benf.cfr.reader.bytecode.analysis.opgraph.Op04StructuredStatement.buildNestedBlocks(Op04StructuredStatement.java:487)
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

    /*
     * Loose catch block
     */
    public boolean pointGrant(int teamId, long delta, String scope, String sourceType, String sourceEventId, String reason, UUID actor, String correlation) throws SQLException {
        Throwable throwable2222;
        Connection c = this.plugin.getDatabase().getConnection();
        try {
            boolean bl;
            c.setAutoCommit(false);
            try {
                if (sourceEventId != null) {
                    try (PreparedStatement d = c.prepareStatement("INSERT INTO coreteams_point_dedupe(team_id,source_type,source_event_id) VALUES(?,?,?)");){
                        d.setInt(1, teamId);
                        d.setString(2, sourceType);
                        d.setString(3, sourceEventId);
                        try {
                            d.executeUpdate();
                        }
                        catch (SQLException duplicate) {
                            c.rollback();
                            boolean bl2 = false;
                            if (d != null) {
                                d.close();
                            }
                            c.setAutoCommit(true);
                            if (c != null) {
                                c.close();
                            }
                            return bl2;
                        }
                    }
                }
                String column = "SEASON".equalsIgnoreCase(scope) ? "season_points" : "lifetime_points";
                try (PreparedStatement u = c.prepareStatement("UPDATE coreteams_progress SET " + column + "=" + column + "+?,state_version=state_version+1 WHERE team_id=? AND " + column + "+?>=0");){
                    u.setLong(1, delta);
                    u.setInt(2, teamId);
                    u.setLong(3, delta);
                    if (u.executeUpdate() != 1) {
                        c.rollback();
                        boolean bl3 = false;
                        return bl3;
                    }
                }
                try (PreparedStatement l = c.prepareStatement("INSERT INTO coreteams_point_ledger(id,team_id,scope,delta,source_type,source_event_id,reason,actor_uuid,correlation_id,created_at) VALUES(?,?,?,?,?,?,?,?,?,?)");){
                    l.setString(1, UUID.randomUUID().toString());
                    l.setInt(2, teamId);
                    l.setString(3, scope);
                    l.setLong(4, delta);
                    l.setString(5, sourceType);
                    CoreRepository.nullable(l, 6, sourceEventId);
                    l.setString(7, reason);
                    CoreRepository.nullable(l, 8, actor == null ? null : actor.toString());
                    CoreRepository.nullable(l, 9, correlation);
                    l.setLong(10, System.currentTimeMillis());
                    l.executeUpdate();
                }
                c.commit();
                bl = true;
            }
            catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
            finally {
                c.setAutoCommit(true);
            }
            return bl;
            {
                catch (Throwable throwable2222) {
                    throw throwable2222;
                }
            }
        }
        finally {
            if (c != null) {
                try {
                    c.close();
                }
                catch (Throwable throwable3) {
                    throwable2222.addSuppressed(throwable3);
                }
            }
        }
    }

    public int completedObjectives(int teamId) throws SQLException {
        return this.scalarInt("SELECT COALESCE(SUM(completed_count),0) FROM coreteams_objectives WHERE team_id=?", teamId);
    }

    /*
     * Exception decompiling
     */
    public int objectiveCompletedCount(int teamId, String objectiveId) throws SQLException {
        /*
         * This method has failed to decompile.  When submitting a bug report, please provide this stack trace, and (if you hold appropriate legal rights) the relevant class file.
         * 
         * org.benf.cfr.reader.util.ConfusedCFRException: Started 2 blocks at once
         *     at org.benf.cfr.reader.bytecode.analysis.opgraph.Op04StructuredStatement.getStartingBlocks(Op04StructuredStatement.java:412)
         *     at org.benf.cfr.reader.bytecode.analysis.opgraph.Op04StructuredStatement.buildNestedBlocks(Op04StructuredStatement.java:487)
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

    public int majorObjectives(int teamId, Collection<String> majorIds) throws SQLException {
        if (majorIds.isEmpty()) {
            return 0;
        }
        int n = 0;
        try (Connection c = this.plugin.getDatabase().getConnection();
             PreparedStatement s = c.prepareStatement("SELECT completed_count FROM coreteams_objectives WHERE team_id=? AND objective_id=?");){
            for (String id : majorIds) {
                s.setInt(1, teamId);
                s.setString(2, id);
                ResultSet r = s.executeQuery();
                try {
                    if (!r.next()) continue;
                    n += r.getInt(1);
                }
                finally {
                    if (r == null) continue;
                    r.close();
                }
            }
        }
        return n;
    }

    /*
     * Exception decompiling
     */
    private int scalarInt(String sql, int teamId) throws SQLException {
        /*
         * This method has failed to decompile.  When submitting a bug report, please provide this stack trace, and (if you hold appropriate legal rights) the relevant class file.
         * 
         * org.benf.cfr.reader.util.ConfusedCFRException: Started 2 blocks at once
         *     at org.benf.cfr.reader.bytecode.analysis.opgraph.Op04StructuredStatement.getStartingBlocks(Op04StructuredStatement.java:412)
         *     at org.benf.cfr.reader.bytecode.analysis.opgraph.Op04StructuredStatement.buildNestedBlocks(Op04StructuredStatement.java:487)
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

    /*
     * Exception decompiling
     */
    public boolean completeObjective(int teamId, String objectiveId, String sourceEventId, int repeatLimit, long points, UUID actor, String correlation, CoreModels.AuditEvent successAudit) throws SQLException {
        /*
         * This method has failed to decompile.  When submitting a bug report, please provide this stack trace, and (if you hold appropriate legal rights) the relevant class file.
         * 
         * org.benf.cfr.reader.util.ConfusedCFRException: Tried to end blocks [1[TRYBLOCK]], but top level block is 67[SIMPLE_IF_TAKEN]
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

    public void memberHistory(int teamId, UUID player, String name, String event, String oldRole, String newRole, UUID actor) throws SQLException {
        try (Connection c = this.plugin.getDatabase().getConnection();
             PreparedStatement s = c.prepareStatement("INSERT INTO coreteams_member_history(id,team_id,player_uuid,player_name,event_type,old_role,new_role,actor_uuid,created_at) VALUES(?,?,?,?,?,?,?,?,?)");){
            s.setString(1, UUID.randomUUID().toString());
            s.setInt(2, teamId);
            s.setString(3, player.toString());
            CoreRepository.nullable(s, 4, name);
            s.setString(5, event);
            CoreRepository.nullable(s, 6, oldRole);
            CoreRepository.nullable(s, 7, newRole);
            CoreRepository.nullable(s, 8, actor == null ? null : actor.toString());
            s.setLong(9, System.currentTimeMillis());
            s.executeUpdate();
        }
    }

    public void openStorageSession(String id, Team team, UUID player, String playerName, int container, String before) throws SQLException {
        try (Connection c = this.plugin.getDatabase().getConnection();
             PreparedStatement s = c.prepareStatement("INSERT INTO coreteams_storage_sessions(id,team_id,team_name,player_uuid,player_name,container_id,opened_at,changed_slots,summary_json,before_snapshot,after_snapshot) VALUES(?,?,?,?,?,?,?,?,?,?,?)");){
            s.setString(1, id);
            s.setInt(2, team.getId());
            s.setString(3, team.getName());
            s.setString(4, player.toString());
            s.setString(5, playerName);
            s.setInt(6, container);
            s.setLong(7, System.currentTimeMillis());
            s.setInt(8, 0);
            CoreRepository.nullable(s, 9, null);
            CoreRepository.nullable(s, 10, before);
            CoreRepository.nullable(s, 11, null);
            s.executeUpdate();
        }
    }

    public void closeStorageSession(String id, int changed, String summary, String after) throws SQLException {
        try (Connection c = this.plugin.getDatabase().getConnection();
             PreparedStatement s = c.prepareStatement("UPDATE coreteams_storage_sessions SET closed_at=?,changed_slots=?,summary_json=?,after_snapshot=? WHERE id=? AND closed_at IS NULL");){
            s.setLong(1, System.currentTimeMillis());
            s.setInt(2, changed);
            CoreRepository.nullable(s, 3, summary);
            CoreRepository.nullable(s, 4, after);
            s.setString(5, id);
            s.executeUpdate();
        }
    }

    public List<CoreModels.LeaderboardEntry> leaderboard(boolean season, int limit) throws SQLException {
        String sql = "SELECT p.team_id,p.prestige_level,p.lifetime_points,p.season_points,p.prestige_reached_at FROM coreteams_progress p";
        HashSet<String> majorIds = new HashSet<String>();
        this.plugin.getCoreConfig().objectives().values().stream().filter(o -> o.major()).forEach(o -> majorIds.add(o.id()));
        ArrayList<CoreModels.LeaderboardEntry> rows = new ArrayList<CoreModels.LeaderboardEntry>();
        try (Connection c = this.plugin.getDatabase().getConnection();
             PreparedStatement s = c.prepareStatement(sql);
             ResultSet r = s.executeQuery();){
            while (r.next()) {
                int teamId = r.getInt(1);
                String name = this.plugin.getTeamStorageUtil().findTeam(teamId).map(Team::getName).orElse("#" + teamId);
                rows.add(new CoreModels.LeaderboardEntry(0, teamId, name, r.getInt(2), r.getLong(3), r.getLong(4), 0, 0, r.getLong(5)));
            }
        }
        for (int i = 0; i < rows.size(); ++i) {
            CoreModels.LeaderboardEntry e = (CoreModels.LeaderboardEntry)rows.get(i);
            rows.set(i, new CoreModels.LeaderboardEntry(0, e.teamId(), e.teamName(), e.prestige(), e.lifetimePoints(), e.seasonPoints(), this.completedObjectives(e.teamId()), this.majorObjectives(e.teamId(), majorIds), e.reachedAt()));
        }
        Comparator<CoreModels.LeaderboardEntry> comparator = season ? Comparator.comparingLong(CoreModels.LeaderboardEntry::seasonPoints).reversed().thenComparing(CoreModels.LeaderboardEntry::completedObjectives, Comparator.reverseOrder()).thenComparing(CoreModels.LeaderboardEntry::majorAchievements, Comparator.reverseOrder()).thenComparing(CoreModels.LeaderboardEntry::prestige, Comparator.reverseOrder()).thenComparingInt(CoreModels.LeaderboardEntry::teamId) : Comparator.comparing(CoreModels.LeaderboardEntry::prestige, Comparator.reverseOrder()).thenComparing(CoreModels.LeaderboardEntry::lifetimePoints, Comparator.reverseOrder()).thenComparing(CoreModels.LeaderboardEntry::majorAchievements, Comparator.reverseOrder()).thenComparing(CoreModels.LeaderboardEntry::seasonPoints, Comparator.reverseOrder()).thenComparingLong(CoreModels.LeaderboardEntry::reachedAt).thenComparingInt(CoreModels.LeaderboardEntry::teamId);
        rows.sort(comparator);
        ArrayList<CoreModels.LeaderboardEntry> ranked = new ArrayList<CoreModels.LeaderboardEntry>();
        for (int i = 0; i < Math.min(Math.min(100, limit), rows.size()); ++i) {
            CoreModels.LeaderboardEntry e = (CoreModels.LeaderboardEntry)rows.get(i);
            ranked.add(new CoreModels.LeaderboardEntry(i + 1, e.teamId(), e.teamName(), e.prestige(), e.lifetimePoints(), e.seasonPoints(), e.completedObjectives(), e.majorAchievements(), e.reachedAt()));
        }
        return ranked;
    }

    public void cleanup(long normalBefore, long criticalBefore, int batch) throws SQLException {
        try (Connection c = this.plugin.getDatabase().getConnection();){
            c.setAutoCommit(false);
            try {
                ArrayList<String> ids = new ArrayList<String>();
                try (PreparedStatement q = c.prepareStatement("SELECT id FROM coreteams_audit WHERE (severity='CRITICAL' AND created_at<?) OR (severity<>'CRITICAL' AND created_at<?) ORDER BY created_at LIMIT ?");){
                    q.setLong(1, criticalBefore);
                    q.setLong(2, normalBefore);
                    q.setInt(3, batch);
                    try (ResultSet r = q.executeQuery();){
                        while (r.next()) {
                            ids.add(r.getString(1));
                        }
                    }
                }
                try (PreparedStatement d = c.prepareStatement("DELETE FROM coreteams_audit WHERE id=?");){
                    for (String id : ids) {
                        d.setString(1, id);
                        d.addBatch();
                    }
                    d.executeBatch();
                }
                c.commit();
            }
            catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
            finally {
                c.setAutoCommit(true);
            }
        }
    }

    public void alert(CoreModels.Severity severity, Integer teamId, UUID player, String type, String message, String metadata) throws SQLException {
        try (Connection c = this.plugin.getDatabase().getConnection();
             PreparedStatement s = c.prepareStatement("INSERT INTO coreteams_alerts(id,created_at,severity,team_id,player_uuid,alert_type,message,metadata_json) VALUES(?,?,?,?,?,?,?,?)");){
            s.setString(1, UUID.randomUUID().toString());
            s.setLong(2, System.currentTimeMillis());
            s.setString(3, severity.name());
            CoreRepository.nullableInt(s, 4, teamId);
            CoreRepository.nullable(s, 5, player == null ? null : player.toString());
            s.setString(6, type);
            s.setString(7, message);
            CoreRepository.nullable(s, 8, metadata);
            s.executeUpdate();
        }
    }

    public void compensation(int teamId, UUID player, BigDecimal amount, String direction, String correlation, String error) throws SQLException {
        try (Connection c = this.plugin.getDatabase().getConnection();
             PreparedStatement s = c.prepareStatement("INSERT INTO coreteams_compensations(id,team_id,player_uuid,amount,direction,status,correlation_id,error_message,created_at) VALUES(?,?,?,?,?,'UNRESOLVED',?,?,?)");){
            s.setString(1, UUID.randomUUID().toString());
            s.setInt(2, teamId);
            s.setString(3, player.toString());
            s.setBigDecimal(4, amount);
            s.setString(5, direction);
            s.setString(6, correlation);
            CoreRepository.nullable(s, 7, error);
            s.setLong(8, System.currentTimeMillis());
            s.executeUpdate();
        }
    }

    public Connection connection() {
        try {
            return this.plugin.getDatabase().getConnection();
        }
        catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static void nullable(PreparedStatement s, int i, String v) throws SQLException {
        if (v == null) {
            s.setNull(i, 12);
        } else {
            s.setString(i, v);
        }
    }

    private static void nullableInt(PreparedStatement s, int i, Integer v) throws SQLException {
        if (v == null) {
            s.setNull(i, 4);
        } else {
            s.setInt(i, v);
        }
    }

    private static void nullableDecimal(PreparedStatement s, int i, BigDecimal v) throws SQLException {
        if (v == null) {
            s.setNull(i, 3);
        } else {
            s.setBigDecimal(i, v);
        }
    }

    private static UUID uuid(String v) {
        return v == null ? null : UUID.fromString(v);
    }
}


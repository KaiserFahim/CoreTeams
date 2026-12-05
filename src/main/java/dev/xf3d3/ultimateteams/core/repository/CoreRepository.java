package dev.xf3d3.ultimateteams.core.repository;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.core.model.CoreModels.*;
import dev.xf3d3.ultimateteams.models.Team;

import java.math.BigDecimal;
import java.sql.*;
import java.util.*;
import java.util.logging.Level;

/** JDBC repository shared by SQLite and MySQL. All values are parameterized and timestamps are epoch millis. */
public final class CoreRepository {
    private final UltimateTeams plugin;
    public CoreRepository(UltimateTeams plugin) { this.plugin = plugin; }

    public void migrate(Collection<Team> existingTeams, int defaultPrestige) throws SQLException {
        try (Connection c = plugin.getDatabase().getConnection()) {
            boolean mysql = c.getMetaData().getDatabaseProductName().toLowerCase(Locale.ROOT).contains("mysql")
                    || c.getMetaData().getDatabaseProductName().toLowerCase(Locale.ROOT).contains("maria");
            String text = mysql ? "LONGTEXT" : "TEXT";
            c.setAutoCommit(false);
            try (Statement s = c.createStatement()) {
                for (String sql : schema(text)) s.execute(sql);
                for(int version=1;version<=2;version++)try { s.execute("INSERT INTO coreteams_schema_version(version, applied_at) VALUES ("+version+"," + System.currentTimeMillis() + ")"); }
                catch (SQLException ignored) { }
            }
            for (Team team : existingTeams) ensureProgress(c, team, defaultPrestige);
            c.commit();
        }
        createIndexesBestEffort();
    }

    /** Recreates any missing CoreTeams tables on the given connection (used when SQLite reopens its file). */
    public void ensureSchema(Connection c) throws SQLException {
        try (Statement s = c.createStatement()) {
            for (String sql : schema("TEXT")) s.execute(sql);
        }
    }

    private List<String> schema(String text) {
        return List.of(
            "CREATE TABLE IF NOT EXISTS coreteams_schema_version(version INTEGER PRIMARY KEY, applied_at BIGINT NOT NULL)",
            "CREATE TABLE IF NOT EXISTS coreteams_progress(team_id INTEGER PRIMARY KEY, prestige_level INTEGER NOT NULL, bank_balance DECIMAL(20,2) NOT NULL, lifetime_points BIGINT NOT NULL, season_points BIGINT NOT NULL, created_at BIGINT NOT NULL, prestige_reached_at BIGINT NOT NULL, state_version BIGINT NOT NULL, member_limit_override INTEGER NULL, bank_capacity_override DECIMAL(20,2) NULL, grandfathered_bank BOOLEAN NOT NULL)",
            "CREATE TABLE IF NOT EXISTS coreteams_audit(id VARCHAR(36) PRIMARY KEY, created_at BIGINT NOT NULL, server_id VARCHAR(64) NOT NULL, severity VARCHAR(16) NOT NULL, category VARCHAR(24) NOT NULL, action VARCHAR(64) NOT NULL, outcome VARCHAR(16) NOT NULL, actor_type VARCHAR(16) NOT NULL, actor_uuid VARCHAR(36) NULL, actor_name VARCHAR(64) NULL, team_id INTEGER NULL, team_name VARCHAR(64) NULL, target_uuid VARCHAR(36) NULL, target_name VARCHAR(64) NULL, amount DECIMAL(20,2) NULL, currency VARCHAR(32) NULL, before_json " + text + " NULL, after_json " + text + " NULL, metadata_json " + text + " NULL, correlation_id VARCHAR(36) NULL, error_code VARCHAR(64) NULL, error_message " + text + " NULL)",
            "CREATE TABLE IF NOT EXISTS coreteams_bank_ledger(id VARCHAR(36) PRIMARY KEY, team_id INTEGER NOT NULL, transaction_type VARCHAR(32) NOT NULL, actor_uuid VARCHAR(36) NULL, actor_name VARCHAR(64) NULL, amount DECIMAL(20,2) NOT NULL, balance_before DECIMAL(20,2) NOT NULL, balance_after DECIMAL(20,2) NOT NULL, reason VARCHAR(255) NULL, correlation_id VARCHAR(36) NOT NULL, created_at BIGINT NOT NULL)",
            "CREATE TABLE IF NOT EXISTS coreteams_prestige_history(id VARCHAR(36) PRIMARY KEY, team_id INTEGER NOT NULL, from_level INTEGER NOT NULL, to_level INTEGER NOT NULL, cost DECIMAL(20,2) NOT NULL, leader_uuid VARCHAR(36) NOT NULL, leader_name VARCHAR(64) NOT NULL, requirements_json " + text + " NOT NULL, rewards_json " + text + " NOT NULL, actor_type VARCHAR(16) NOT NULL, actor_uuid VARCHAR(36) NULL, correlation_id VARCHAR(36) NOT NULL, created_at BIGINT NOT NULL)",
            "CREATE TABLE IF NOT EXISTS coreteams_reward_jobs(id VARCHAR(36) PRIMARY KEY, team_id INTEGER NOT NULL, prestige_level INTEGER NOT NULL, reward_key VARCHAR(96) NOT NULL, reward_type VARCHAR(32) NOT NULL, recipient_uuid VARCHAR(36) NOT NULL, recipient_name VARCHAR(64) NOT NULL, payload_json " + text + " NOT NULL, resolved_command " + text + " NULL, status VARCHAR(24) NOT NULL, created_at BIGINT NOT NULL, attempted_at BIGINT NULL, completed_at BIGINT NULL, error_message " + text + " NULL, UNIQUE(team_id, prestige_level, reward_key))",
            "CREATE TABLE IF NOT EXISTS coreteams_point_ledger(id VARCHAR(36) PRIMARY KEY, team_id INTEGER NOT NULL, scope VARCHAR(16) NOT NULL, delta BIGINT NOT NULL, source_type VARCHAR(32) NOT NULL, source_event_id VARCHAR(128) NULL, reason VARCHAR(255) NOT NULL, actor_uuid VARCHAR(36) NULL, correlation_id VARCHAR(36) NULL, created_at BIGINT NOT NULL)",
            "CREATE TABLE IF NOT EXISTS coreteams_point_dedupe(team_id INTEGER NOT NULL, source_type VARCHAR(32) NOT NULL, source_event_id VARCHAR(128) NOT NULL, PRIMARY KEY(team_id, source_type, source_event_id))",
            "CREATE TABLE IF NOT EXISTS coreteams_objectives(team_id INTEGER NOT NULL, objective_id VARCHAR(96) NOT NULL, progress DECIMAL(20,4) NOT NULL, completed_count INTEGER NOT NULL, completed_at BIGINT NULL, last_source_event_id VARCHAR(128) NULL, updated_at BIGINT NOT NULL, PRIMARY KEY(team_id, objective_id))",
            "CREATE TABLE IF NOT EXISTS coreteams_member_history(id VARCHAR(36) PRIMARY KEY, team_id INTEGER NOT NULL, player_uuid VARCHAR(36) NOT NULL, player_name VARCHAR(64) NULL, event_type VARCHAR(32) NOT NULL, old_role VARCHAR(16) NULL, new_role VARCHAR(16) NULL, actor_uuid VARCHAR(36) NULL, created_at BIGINT NOT NULL)",
            "CREATE TABLE IF NOT EXISTS coreteams_playtime(player_uuid VARCHAR(36) NOT NULL, day_epoch BIGINT NOT NULL, millis BIGINT NOT NULL, PRIMARY KEY(player_uuid, day_epoch))",
            "CREATE TABLE IF NOT EXISTS coreteams_storage_sessions(id VARCHAR(36) PRIMARY KEY, team_id INTEGER NOT NULL, team_name VARCHAR(64) NOT NULL, player_uuid VARCHAR(36) NOT NULL, player_name VARCHAR(64) NOT NULL, container_id INTEGER NOT NULL, opened_at BIGINT NOT NULL, closed_at BIGINT NULL, changed_slots INTEGER NOT NULL, summary_json " + text + " NULL, before_snapshot " + text + " NULL, after_snapshot " + text + " NULL)",
            "CREATE TABLE IF NOT EXISTS coreteams_alerts(id VARCHAR(36) PRIMARY KEY, created_at BIGINT NOT NULL, severity VARCHAR(16) NOT NULL, team_id INTEGER NULL, player_uuid VARCHAR(36) NULL, alert_type VARCHAR(64) NOT NULL, message " + text + " NOT NULL, metadata_json " + text + " NULL, resolved_at BIGINT NULL, resolved_by VARCHAR(36) NULL)",
            "CREATE TABLE IF NOT EXISTS coreteams_compensations(id VARCHAR(36) PRIMARY KEY, team_id INTEGER NOT NULL, player_uuid VARCHAR(36) NOT NULL, amount DECIMAL(20,2) NOT NULL, direction VARCHAR(16) NOT NULL, status VARCHAR(24) NOT NULL, correlation_id VARCHAR(36) NOT NULL, error_message " + text + " NULL, created_at BIGINT NOT NULL, resolved_at BIGINT NULL)",
            "CREATE TABLE IF NOT EXISTS coreteams_season_archive(season_id VARCHAR(64) NOT NULL, team_id INTEGER NOT NULL, points BIGINT NOT NULL, objectives INTEGER NOT NULL, prestige INTEGER NOT NULL, archived_at BIGINT NOT NULL, PRIMARY KEY(season_id, team_id))",
            "CREATE TABLE IF NOT EXISTS coreteams_season_runs(season_id VARCHAR(64) PRIMARY KEY, archived_at BIGINT NOT NULL, actor_uuid VARCHAR(36) NULL, correlation_id VARCHAR(36) NOT NULL)"
        );
    }

    private void createIndexesBestEffort() {
        List<String> indexes = List.of(
                "CREATE INDEX coreteams_audit_created_idx ON coreteams_audit(created_at)",
                "CREATE INDEX coreteams_audit_team_idx ON coreteams_audit(team_id, created_at)",
                "CREATE INDEX coreteams_audit_actor_idx ON coreteams_audit(actor_uuid, created_at)",
                "CREATE INDEX coreteams_audit_target_idx ON coreteams_audit(target_uuid, created_at)",
                "CREATE INDEX coreteams_audit_category_idx ON coreteams_audit(category, created_at)",
                "CREATE INDEX coreteams_audit_severity_idx ON coreteams_audit(severity, created_at)",
                "CREATE INDEX coreteams_audit_correlation_idx ON coreteams_audit(correlation_id)",
                "CREATE INDEX coreteams_bank_team_idx ON coreteams_bank_ledger(team_id, created_at)",
                "CREATE INDEX coreteams_bank_actor_idx ON coreteams_bank_ledger(actor_uuid, created_at)",
                "CREATE INDEX coreteams_storage_team_idx ON coreteams_storage_sessions(team_id, opened_at)",
                "CREATE INDEX coreteams_reward_team_idx ON coreteams_reward_jobs(team_id, created_at)",
                "CREATE INDEX coreteams_reward_status_idx ON coreteams_reward_jobs(status, created_at)",
                "CREATE INDEX coreteams_alert_team_idx ON coreteams_alerts(team_id, created_at)",
                "CREATE INDEX coreteams_alert_player_idx ON coreteams_alerts(player_uuid, created_at)");
        try (Connection c = plugin.getDatabase().getConnection(); Statement s = c.createStatement()) {
            for (String index : indexes) try { s.execute(index); } catch (SQLException ignored) { }
        } catch (SQLException ex) { plugin.log(Level.WARNING, "Could not create CoreTeams indexes", ex); }
    }

    private void ensureProgress(Connection c, Team team, int defaultPrestige) throws SQLException {
        try (PreparedStatement q = c.prepareStatement("SELECT team_id FROM coreteams_progress WHERE team_id=?")) {
            q.setInt(1, team.getId()); try (ResultSet rs = q.executeQuery()) { if (rs.next()) return; }
        }
        try (PreparedStatement s = c.prepareStatement("INSERT INTO coreteams_progress(team_id,prestige_level,bank_balance,lifetime_points,season_points,created_at,prestige_reached_at,state_version,member_limit_override,bank_capacity_override,grandfathered_bank) VALUES(?,?,?,?,?,?,?,?,?,?,?)")) {
            long now = System.currentTimeMillis(); s.setInt(1,team.getId()); s.setInt(2,defaultPrestige);
            s.setBigDecimal(3,BigDecimal.valueOf(team.getBalance())); s.setLong(4,0); s.setLong(5,0); s.setLong(6,now); s.setLong(7,now); s.setLong(8,0);
            s.setNull(9,Types.INTEGER); s.setNull(10,Types.DECIMAL); s.setBoolean(11,false); s.executeUpdate();
        }
    }

    public void ensureTeam(Team team, int defaultPrestige) throws SQLException {
        try (Connection c = plugin.getDatabase().getConnection()) { ensureProgress(c, team, defaultPrestige); }
    }

    public void grandfatherIfOverCapacity(int teamId, BigDecimal capacity) throws SQLException {
        try (Connection c=plugin.getDatabase().getConnection(); PreparedStatement s=c.prepareStatement("UPDATE coreteams_progress SET grandfathered_bank=TRUE WHERE team_id=? AND bank_balance>?")) {
            s.setInt(1,teamId);s.setBigDecimal(2,capacity);s.executeUpdate();
        }
    }

    public void grandfatherMemberLimit(int teamId,int currentMembers,int configuredLimit)throws SQLException{
        if(currentMembers<=configuredLimit)return;
        try(Connection c=plugin.getDatabase().getConnection();PreparedStatement s=c.prepareStatement("UPDATE coreteams_progress SET member_limit_override=? WHERE team_id=? AND (member_limit_override IS NULL OR member_limit_override<?)")){
            s.setInt(1,currentMembers);s.setInt(2,teamId);s.setInt(3,currentMembers);s.executeUpdate();
        }
    }

    public Progress progress(int teamId) throws SQLException {
        try (Connection c=plugin.getDatabase().getConnection()) { return progress(c,teamId); }
    }

    /** Reads progression on an existing transaction/connection without borrowing a second pool connection. */
    public Progress progress(Connection c,int teamId) throws SQLException {
        try (PreparedStatement s=c.prepareStatement("SELECT * FROM coreteams_progress WHERE team_id=?")) {
            s.setInt(1,teamId); try(ResultSet r=s.executeQuery()){ if(!r.next()) throw new SQLException("No progression row for team " + teamId); return mapProgress(r); }
        }
    }

    private Progress mapProgress(ResultSet r) throws SQLException {
        int member = r.getInt("member_limit_override"); Integer memberOverride = r.wasNull()?null:member;
        BigDecimal capacity = r.getBigDecimal("bank_capacity_override");
        return new Progress(r.getInt("team_id"),r.getInt("prestige_level"),r.getBigDecimal("bank_balance"),r.getLong("lifetime_points"),r.getLong("season_points"),r.getLong("created_at"),r.getLong("state_version"),memberOverride,capacity,r.getBoolean("grandfathered_bank"));
    }

    /** Atomic cache-independent balance mutation. Positive delta uses the optional cap. */
    public Optional<Progress> mutateBalance(int teamId, BigDecimal delta, BigDecimal capacity, long expectedVersion) throws SQLException {
        String sql = delta.signum() >= 0
                ? "UPDATE coreteams_progress SET bank_balance=bank_balance+?,state_version=state_version+1 WHERE team_id=? AND state_version=? AND (? IS NULL OR bank_balance+?<=?)"
                : "UPDATE coreteams_progress SET bank_balance=bank_balance+?,state_version=state_version+1 WHERE team_id=? AND state_version=? AND bank_balance+?>=0";
        try(Connection c=plugin.getDatabase().getConnection();PreparedStatement s=c.prepareStatement(sql)){
            s.setBigDecimal(1,delta);s.setInt(2,teamId);s.setLong(3,expectedVersion);
            if(delta.signum()>=0){ if(capacity==null)s.setNull(4,Types.DECIMAL);else s.setBigDecimal(4,capacity);s.setBigDecimal(5,delta);if(capacity==null)s.setNull(6,Types.DECIMAL);else s.setBigDecimal(6,capacity); }
            else s.setBigDecimal(4,delta);
            if(s.executeUpdate()!=1)return Optional.empty();
        }
        return Optional.of(progress(teamId));
    }

    public void insertBankLedger(Connection c, int teamId, BankType type, UUID actor, String actorName, BigDecimal amount, BigDecimal before, BigDecimal after, String reason, String correlation) throws SQLException {
        try(PreparedStatement s=c.prepareStatement("INSERT INTO coreteams_bank_ledger(id,team_id,transaction_type,actor_uuid,actor_name,amount,balance_before,balance_after,reason,correlation_id,created_at) VALUES(?,?,?,?,?,?,?,?,?,?,?)")){
            s.setString(1,UUID.randomUUID().toString());s.setInt(2,teamId);s.setString(3,type.name());nullable(s,4,actor==null?null:actor.toString());nullable(s,5,actorName);s.setBigDecimal(6,amount);s.setBigDecimal(7,before);s.setBigDecimal(8,after);nullable(s,9,reason);s.setString(10,correlation);s.setLong(11,System.currentTimeMillis());s.executeUpdate();
        }
    }

    public boolean insertAudit(AuditEvent e) {
        if (!plugin.getCoreConfig().auditEnabled()) return true;
        try(Connection c=plugin.getDatabase().getConnection()){ insertAudit(c,e); return true; }
        catch(SQLException ex){plugin.log(Level.SEVERE,"Audit write failed for "+e.id(),ex);return false;}
    }

    public void insertAudit(Connection c, AuditEvent e) throws SQLException {
        try(PreparedStatement s=c.prepareStatement("INSERT INTO coreteams_audit(id,created_at,server_id,severity,category,action,outcome,actor_type,actor_uuid,actor_name,team_id,team_name,target_uuid,target_name,amount,currency,before_json,after_json,metadata_json,correlation_id,error_code,error_message) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)")){
            int i=1;s.setString(i++,e.id());s.setLong(i++,e.createdAt());s.setString(i++,e.serverId());s.setString(i++,e.severity().name());s.setString(i++,e.category().name());s.setString(i++,e.action());s.setString(i++,e.outcome().name());s.setString(i++,e.actorType().name());nullable(s,i++,e.actorUuid()==null?null:e.actorUuid().toString());nullable(s,i++,e.actorName());nullableInt(s,i++,e.teamId());nullable(s,i++,e.teamName());nullable(s,i++,e.targetUuid()==null?null:e.targetUuid().toString());nullable(s,i++,e.targetName());nullableDecimal(s,i++,e.amount());nullable(s,i++,e.currency());nullable(s,i++,e.beforeJson());nullable(s,i++,e.afterJson());nullable(s,i++,e.metadataJson());nullable(s,i++,e.correlationId());nullable(s,i++,e.errorCode());nullable(s,i,e.errorMessage());s.executeUpdate();
        }
    }

    public List<AuditEvent> audits(AuditFilter f) throws SQLException {
        StringBuilder sql=new StringBuilder("SELECT * FROM coreteams_audit WHERE created_at>=?");List<Object> args=new ArrayList<>();args.add(f.since());
        if(f.teamId()!=null){sql.append(" AND team_id=?");args.add(f.teamId());} if(f.playerUuid()!=null){sql.append(" AND (actor_uuid=? OR target_uuid=?)");args.add(f.playerUuid().toString());args.add(f.playerUuid().toString());}
        if(f.category()!=null){sql.append(" AND category=?");args.add(f.category().name());} if(f.severity()!=null){sql.append(" AND severity=?");args.add(f.severity().name());} if(f.outcome()!=null){sql.append(" AND outcome=?");args.add(f.outcome().name());} if(f.action()!=null){sql.append(" AND action=?");args.add(f.action());}
        sql.append(" ORDER BY created_at DESC,id DESC LIMIT ? OFFSET ?");args.add(Math.min(100,f.limit()));args.add(Math.max(0,f.offset()));
        try(Connection c=plugin.getDatabase().getConnection();PreparedStatement s=c.prepareStatement(sql.toString())){for(int i=0;i<args.size();i++)s.setObject(i+1,args.get(i));try(ResultSet r=s.executeQuery()){List<AuditEvent> out=new ArrayList<>();while(r.next())out.add(mapAudit(r));return out;}}
    }

    private AuditEvent mapAudit(ResultSet r)throws SQLException{return new AuditEvent(r.getString("id"),r.getLong("created_at"),r.getString("server_id"),Severity.valueOf(r.getString("severity")),Category.valueOf(r.getString("category")),r.getString("action"),Outcome.valueOf(r.getString("outcome")),ActorType.valueOf(r.getString("actor_type")),uuid(r.getString("actor_uuid")),r.getString("actor_name"),(Integer)r.getObject("team_id"),r.getString("team_name"),uuid(r.getString("target_uuid")),r.getString("target_name"),r.getBigDecimal("amount"),r.getString("currency"),r.getString("before_json"),r.getString("after_json"),r.getString("metadata_json"),r.getString("correlation_id"),r.getString("error_code"),r.getString("error_message"));}

    public long withdrawnSince(int teamId, UUID actor, long since) throws SQLException {try(Connection c=plugin.getDatabase().getConnection();PreparedStatement s=c.prepareStatement("SELECT COALESCE(SUM(amount),0) total FROM coreteams_bank_ledger WHERE team_id=? AND actor_uuid=? AND transaction_type='WITHDRAW' AND created_at>=?")){s.setInt(1,teamId);s.setString(2,actor.toString());s.setLong(3,since);try(ResultSet r=s.executeQuery()){r.next();return r.getBigDecimal("total").longValue();}}}

    public boolean pointGrant(int teamId,long delta,String scope,String sourceType,String sourceEventId,String reason,UUID actor,String correlation)throws SQLException{
        try(Connection c=plugin.getDatabase().getConnection()){c.setAutoCommit(false);try{
            if(sourceEventId!=null){try(PreparedStatement d=c.prepareStatement("INSERT INTO coreteams_point_dedupe(team_id,source_type,source_event_id) VALUES(?,?,?)")){d.setInt(1,teamId);d.setString(2,sourceType);d.setString(3,sourceEventId);try{d.executeUpdate();}catch(SQLException duplicate){c.rollback();return false;}}}
            String column="SEASON".equalsIgnoreCase(scope)?"season_points":"lifetime_points";try(PreparedStatement u=c.prepareStatement("UPDATE coreteams_progress SET "+column+"="+column+"+?,state_version=state_version+1 WHERE team_id=? AND "+column+"+?>=0")){u.setLong(1,delta);u.setInt(2,teamId);u.setLong(3,delta);if(u.executeUpdate()!=1){c.rollback();return false;}}
            try(PreparedStatement l=c.prepareStatement("INSERT INTO coreteams_point_ledger(id,team_id,scope,delta,source_type,source_event_id,reason,actor_uuid,correlation_id,created_at) VALUES(?,?,?,?,?,?,?,?,?,?)")){l.setString(1,UUID.randomUUID().toString());l.setInt(2,teamId);l.setString(3,scope);l.setLong(4,delta);l.setString(5,sourceType);nullable(l,6,sourceEventId);l.setString(7,reason);nullable(l,8,actor==null?null:actor.toString());nullable(l,9,correlation);l.setLong(10,System.currentTimeMillis());l.executeUpdate();}c.commit();return true;
        }catch(SQLException ex){c.rollback();throw ex;}finally{c.setAutoCommit(true);}}}

    public int completedObjectives(int teamId)throws SQLException{return scalarInt("SELECT COALESCE(SUM(completed_count),0) FROM coreteams_objectives WHERE team_id=?",teamId);}
    public int objectiveCompletedCount(int teamId,String objectiveId)throws SQLException{try(Connection c=plugin.getDatabase().getConnection();PreparedStatement s=c.prepareStatement("SELECT completed_count FROM coreteams_objectives WHERE team_id=? AND objective_id=?")){s.setInt(1,teamId);s.setString(2,objectiveId);try(ResultSet r=s.executeQuery()){return r.next()?r.getInt(1):0;}}}
    public int majorObjectives(int teamId,Collection<String> majorIds)throws SQLException{if(majorIds.isEmpty())return 0;int n=0;try(Connection c=plugin.getDatabase().getConnection();PreparedStatement s=c.prepareStatement("SELECT completed_count FROM coreteams_objectives WHERE team_id=? AND objective_id=?")){for(String id:majorIds){s.setInt(1,teamId);s.setString(2,id);try(ResultSet r=s.executeQuery()){if(r.next())n+=r.getInt(1);}}}return n;}
    private int scalarInt(String sql,int teamId)throws SQLException{try(Connection c=plugin.getDatabase().getConnection();PreparedStatement s=c.prepareStatement(sql)){s.setInt(1,teamId);try(ResultSet r=s.executeQuery()){r.next();return r.getInt(1);}}}

    public boolean completeObjective(int teamId,String objectiveId,String sourceEventId,int repeatLimit,long points,UUID actor,String correlation,AuditEvent successAudit)throws SQLException{
        try(Connection c=plugin.getDatabase().getConnection()){c.setAutoCommit(false);try{
            int count=0;try(PreparedStatement q=c.prepareStatement("SELECT completed_count,last_source_event_id FROM coreteams_objectives WHERE team_id=? AND objective_id=?")){q.setInt(1,teamId);q.setString(2,objectiveId);try(ResultSet r=q.executeQuery()){if(r.next()){count=r.getInt(1);if(sourceEventId!=null&&sourceEventId.equals(r.getString(2))){c.rollback();return false;}}}}
            if(count>=repeatLimit){c.rollback();return false;}long now=System.currentTimeMillis();
            if(count==0){try(PreparedStatement i=c.prepareStatement("INSERT INTO coreteams_objectives(team_id,objective_id,progress,completed_count,completed_at,last_source_event_id,updated_at) VALUES(?,?,?,?,?,?,?)")){i.setInt(1,teamId);i.setString(2,objectiveId);i.setBigDecimal(3,BigDecimal.ONE);i.setInt(4,1);i.setLong(5,now);nullable(i,6,sourceEventId);i.setLong(7,now);i.executeUpdate();}}
            else{try(PreparedStatement u=c.prepareStatement("UPDATE coreteams_objectives SET completed_count=completed_count+1,completed_at=?,last_source_event_id=?,updated_at=? WHERE team_id=? AND objective_id=? AND completed_count=?")){u.setLong(1,now);nullable(u,2,sourceEventId);u.setLong(3,now);u.setInt(4,teamId);u.setString(5,objectiveId);u.setInt(6,count);if(u.executeUpdate()!=1){c.rollback();return false;}}}
            if(points!=0){
                if(sourceEventId!=null)try(PreparedStatement d=c.prepareStatement("INSERT INTO coreteams_point_dedupe(team_id,source_type,source_event_id) VALUES(?,'OBJECTIVE',?)")){d.setInt(1,teamId);d.setString(2,sourceEventId);try{d.executeUpdate();}catch(SQLException duplicate){if(duplicate.getSQLState()!=null&&duplicate.getSQLState().startsWith("23")){c.rollback();return false;}throw duplicate;}}
                try(PreparedStatement u=c.prepareStatement("UPDATE coreteams_progress SET lifetime_points=lifetime_points+?,state_version=state_version+1 WHERE team_id=? AND lifetime_points+?>=0")){u.setLong(1,points);u.setInt(2,teamId);u.setLong(3,points);if(u.executeUpdate()!=1)throw new SQLException("Objective point grant rejected");}
                try(PreparedStatement l=c.prepareStatement("INSERT INTO coreteams_point_ledger(id,team_id,scope,delta,source_type,source_event_id,reason,actor_uuid,correlation_id,created_at) VALUES(?,?,'LIFETIME',?,'OBJECTIVE',?,?,?,?,?)")){l.setString(1,UUID.randomUUID().toString());l.setInt(2,teamId);l.setLong(3,points);nullable(l,4,sourceEventId);l.setString(5,"Objective "+objectiveId);nullable(l,6,actor==null?null:actor.toString());nullable(l,7,correlation);l.setLong(8,now);l.executeUpdate();}
            }
            if(successAudit!=null)insertAudit(c,successAudit);c.commit();return true;
        }catch(SQLException ex){c.rollback();throw ex;}finally{c.setAutoCommit(true);}}
    }

    public void memberHistory(int teamId,UUID player,String name,String event,String oldRole,String newRole,UUID actor)throws SQLException{try(Connection c=plugin.getDatabase().getConnection();PreparedStatement s=c.prepareStatement("INSERT INTO coreteams_member_history(id,team_id,player_uuid,player_name,event_type,old_role,new_role,actor_uuid,created_at) VALUES(?,?,?,?,?,?,?,?,?)")){s.setString(1,UUID.randomUUID().toString());s.setInt(2,teamId);s.setString(3,player.toString());nullable(s,4,name);s.setString(5,event);nullable(s,6,oldRole);nullable(s,7,newRole);nullable(s,8,actor==null?null:actor.toString());s.setLong(9,System.currentTimeMillis());s.executeUpdate();}}

    public void openStorageSession(String id,Team team,UUID player,String playerName,int container,String before)throws SQLException{try(Connection c=plugin.getDatabase().getConnection();PreparedStatement s=c.prepareStatement("INSERT INTO coreteams_storage_sessions(id,team_id,team_name,player_uuid,player_name,container_id,opened_at,changed_slots,summary_json,before_snapshot,after_snapshot) VALUES(?,?,?,?,?,?,?,?,?,?,?)")){s.setString(1,id);s.setInt(2,team.getId());s.setString(3,team.getName());s.setString(4,player.toString());s.setString(5,playerName);s.setInt(6,container);s.setLong(7,System.currentTimeMillis());s.setInt(8,0);nullable(s,9,null);nullable(s,10,before);nullable(s,11,null);s.executeUpdate();}}
    public void closeStorageSession(String id,int changed,String summary,String after)throws SQLException{try(Connection c=plugin.getDatabase().getConnection();PreparedStatement s=c.prepareStatement("UPDATE coreteams_storage_sessions SET closed_at=?,changed_slots=?,summary_json=?,after_snapshot=? WHERE id=? AND closed_at IS NULL")){s.setLong(1,System.currentTimeMillis());s.setInt(2,changed);nullable(s,3,summary);nullable(s,4,after);s.setString(5,id);s.executeUpdate();}}

    public List<LeaderboardEntry> leaderboard(boolean season,int limit)throws SQLException{
        String sql="SELECT p.team_id,p.prestige_level,p.lifetime_points,p.season_points,p.prestige_reached_at FROM coreteams_progress p";Set<String> majorIds=new HashSet<>();plugin.getCoreConfig().objectives().values().stream().filter(o->o.major()).forEach(o->majorIds.add(o.id()));List<LeaderboardEntry> rows=new ArrayList<>();
        try(Connection c=plugin.getDatabase().getConnection();PreparedStatement s=c.prepareStatement(sql);ResultSet r=s.executeQuery()){while(r.next()){int teamId=r.getInt(1);String name=plugin.getTeamStorageUtil().findTeam(teamId).map(Team::getName).orElse("#"+teamId);rows.add(new LeaderboardEntry(0,teamId,name,r.getInt(2),r.getLong(3),r.getLong(4),0,0,r.getLong(5)));}}
        for(int i=0;i<rows.size();i++){LeaderboardEntry e=rows.get(i);rows.set(i,new LeaderboardEntry(0,e.teamId(),e.teamName(),e.prestige(),e.lifetimePoints(),e.seasonPoints(),completedObjectives(e.teamId()),majorObjectives(e.teamId(),majorIds),e.reachedAt()));}
        Comparator<LeaderboardEntry> comparator=season?Comparator.comparingLong(LeaderboardEntry::seasonPoints).reversed().thenComparing(LeaderboardEntry::completedObjectives,Comparator.reverseOrder()).thenComparing(LeaderboardEntry::majorAchievements,Comparator.reverseOrder()).thenComparing(LeaderboardEntry::prestige,Comparator.reverseOrder()).thenComparingInt(LeaderboardEntry::teamId):Comparator.comparing(LeaderboardEntry::prestige,Comparator.reverseOrder()).thenComparing(LeaderboardEntry::lifetimePoints,Comparator.reverseOrder()).thenComparing(LeaderboardEntry::majorAchievements,Comparator.reverseOrder()).thenComparing(LeaderboardEntry::seasonPoints,Comparator.reverseOrder()).thenComparingLong(LeaderboardEntry::reachedAt).thenComparingInt(LeaderboardEntry::teamId);
        rows.sort(comparator);List<LeaderboardEntry> ranked=new ArrayList<>();for(int i=0;i<Math.min(Math.min(100,limit),rows.size());i++){LeaderboardEntry e=rows.get(i);ranked.add(new LeaderboardEntry(i+1,e.teamId(),e.teamName(),e.prestige(),e.lifetimePoints(),e.seasonPoints(),e.completedObjectives(),e.majorAchievements(),e.reachedAt()));}return ranked;
    }

    public void cleanup(long normalBefore,long criticalBefore,int batch)throws SQLException{try(Connection c=plugin.getDatabase().getConnection()){c.setAutoCommit(false);try{List<String> ids=new ArrayList<>();try(PreparedStatement q=c.prepareStatement("SELECT id FROM coreteams_audit WHERE (severity='CRITICAL' AND created_at<?) OR (severity<>'CRITICAL' AND created_at<?) ORDER BY created_at LIMIT ?")){q.setLong(1,criticalBefore);q.setLong(2,normalBefore);q.setInt(3,batch);try(ResultSet r=q.executeQuery()){while(r.next())ids.add(r.getString(1));}}try(PreparedStatement d=c.prepareStatement("DELETE FROM coreteams_audit WHERE id=?")){for(String id:ids){d.setString(1,id);d.addBatch();}d.executeBatch();}c.commit();}catch(SQLException ex){c.rollback();throw ex;}finally{c.setAutoCommit(true);}}}

    public void alert(Severity severity,Integer teamId,UUID player,String type,String message,String metadata)throws SQLException{try(Connection c=plugin.getDatabase().getConnection();PreparedStatement s=c.prepareStatement("INSERT INTO coreteams_alerts(id,created_at,severity,team_id,player_uuid,alert_type,message,metadata_json) VALUES(?,?,?,?,?,?,?,?)")){s.setString(1,UUID.randomUUID().toString());s.setLong(2,System.currentTimeMillis());s.setString(3,severity.name());nullableInt(s,4,teamId);nullable(s,5,player==null?null:player.toString());s.setString(6,type);s.setString(7,message);nullable(s,8,metadata);s.executeUpdate();}}
    public void compensation(int teamId,UUID player,BigDecimal amount,String direction,String correlation,String error)throws SQLException{try(Connection c=plugin.getDatabase().getConnection();PreparedStatement s=c.prepareStatement("INSERT INTO coreteams_compensations(id,team_id,player_uuid,amount,direction,status,correlation_id,error_message,created_at) VALUES(?,?,?,?,?,'UNRESOLVED',?,?,?)")){s.setString(1,UUID.randomUUID().toString());s.setInt(2,teamId);s.setString(3,player.toString());s.setBigDecimal(4,amount);s.setString(5,direction);s.setString(6,correlation);nullable(s,7,error);s.setLong(8,System.currentTimeMillis());s.executeUpdate();}}

    public Connection connection(){try{return plugin.getDatabase().getConnection();}catch(SQLException ex){throw new IllegalStateException(ex);}}
    private static void nullable(PreparedStatement s,int i,String v)throws SQLException{if(v==null)s.setNull(i,Types.VARCHAR);else s.setString(i,v);} private static void nullableInt(PreparedStatement s,int i,Integer v)throws SQLException{if(v==null)s.setNull(i,Types.INTEGER);else s.setInt(i,v);} private static void nullableDecimal(PreparedStatement s,int i,BigDecimal v)throws SQLException{if(v==null)s.setNull(i,Types.DECIMAL);else s.setBigDecimal(i,v);} private static UUID uuid(String v){return v==null?null:UUID.fromString(v);}
}

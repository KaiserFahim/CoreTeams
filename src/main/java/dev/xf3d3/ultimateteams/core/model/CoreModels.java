package dev.xf3d3.ultimateteams.core.model;

import java.math.BigDecimal;
import java.util.UUID;

/** Compact immutable persistence models used by the CoreTeams service layer. */
public final class CoreModels {
    private CoreModels() {}

    public record Progress(int teamId, int prestige, BigDecimal bankBalance, long lifetimePoints,
                           long seasonPoints, long createdAt, long stateVersion,
                           Integer memberLimitOverride, BigDecimal bankCapacityOverride, boolean grandfathered) {}

    public enum Severity { INFO, WARN, CRITICAL }
    public enum Category { TEAM, MEMBER, BANK, PRESTIGE, STORAGE, POINTS, OBJECTIVE, ADMIN, SYSTEM }
    public enum Outcome { SUCCESS, DENIED, FAILED, PARTIAL, COMPENSATED }
    public enum ActorType { PLAYER, ADMIN, SYSTEM, CONSOLE }
    public enum RewardStatus { PENDING, DISPATCHING, SUCCEEDED, FAILED, UNKNOWN, MANUALLY_RESOLVED }
    public enum BankType { DEPOSIT, WITHDRAW, PRESTIGE_PAYMENT, ADMIN_CREDIT, ADMIN_DEBIT, COMPENSATION_CREDIT, COMPENSATION_DEBIT, MIGRATION_ADJUSTMENT }

    public record AuditEvent(String id, long createdAt, String serverId, Severity severity, Category category,
                             String action, Outcome outcome, ActorType actorType, UUID actorUuid,
                             String actorName, Integer teamId, String teamName, UUID targetUuid,
                             String targetName, BigDecimal amount, String currency, String beforeJson,
                             String afterJson, String metadataJson, String correlationId, String errorCode,
                             String errorMessage) {
        public static Builder builder(Category category, String action) { return new Builder(category, action); }
    }

    public static final class Builder {
        private final Category category; private final String action;
        private String id = UUID.randomUUID().toString(), serverId = "bms-survival", actorName, teamName, targetName,
                currency, beforeJson, afterJson, metadataJson, correlationId, errorCode, errorMessage;
        private long createdAt = System.currentTimeMillis(); private Severity severity = Severity.INFO;
        private Outcome outcome = Outcome.SUCCESS; private ActorType actorType = ActorType.SYSTEM;
        private UUID actorUuid, targetUuid; private Integer teamId; private BigDecimal amount;
        private Builder(Category category, String action) { this.category = category; this.action = action; }
        public Builder server(String v){serverId=v;return this;} public Builder severity(Severity v){severity=v;return this;}
        public Builder outcome(Outcome v){outcome=v;return this;} public Builder actor(ActorType t, UUID u, String n){actorType=t;actorUuid=u;actorName=n;return this;}
        public Builder team(int i,String n){teamId=i;teamName=n;return this;} public Builder target(UUID u,String n){targetUuid=u;targetName=n;return this;}
        public Builder amount(BigDecimal v,String c){amount=v;currency=c;return this;} public Builder states(String b,String a){beforeJson=b;afterJson=a;return this;}
        public Builder metadata(String v){metadataJson=v;return this;} public Builder correlation(String v){correlationId=v;return this;}
        public Builder error(String c,String m){errorCode=c;errorMessage=m;return this;}
        public AuditEvent build(){return new AuditEvent(id,createdAt,serverId,severity,category,action,outcome,actorType,actorUuid,actorName,teamId,teamName,targetUuid,targetName,amount,currency,beforeJson,afterJson,metadataJson,correlationId,errorCode,errorMessage);}
    }

    public record RewardJob(String id, int teamId, int prestigeLevel, String rewardKey, String rewardType,
                            UUID recipientUuid, String recipientName, String payloadJson, String resolvedCommand,
                            RewardStatus status, long createdAt, Long attemptedAt, Long completedAt, String errorMessage) {}

    public record AuditFilter(Integer teamId, UUID playerUuid, Category category, Severity severity,
                              Outcome outcome, String action, long since, int limit, int offset) {
        public static AuditFilter newest(int limit, int offset) { return new AuditFilter(null,null,null,null,null,null,0,limit,offset); }
    }

    public record LeaderboardEntry(int rank, int teamId, String teamName, int prestige, long lifetimePoints,
                                   long seasonPoints, int completedObjectives, int majorAchievements, long reachedAt) {}
}

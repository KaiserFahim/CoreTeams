/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.core.model;

import java.math.BigDecimal;
import java.util.UUID;

public final class CoreModels {
    private CoreModels() {
    }

    public record LeaderboardEntry(int rank, int teamId, String teamName, int prestige, long lifetimePoints, long seasonPoints, int completedObjectives, int majorAchievements, long reachedAt) {
    }

    public record AuditFilter(Integer teamId, UUID playerUuid, Category category, Severity severity, Outcome outcome, String action, long since, int limit, int offset) {
        public static AuditFilter newest(int limit, int offset) {
            return new AuditFilter(null, null, null, null, null, null, 0L, limit, offset);
        }
    }

    public record RewardJob(String id, int teamId, int prestigeLevel, String rewardKey, String rewardType, UUID recipientUuid, String recipientName, String payloadJson, String resolvedCommand, RewardStatus status, long createdAt, Long attemptedAt, Long completedAt, String errorMessage) {
    }

    public static final class Builder {
        private final Category category;
        private final String action;
        private String id = UUID.randomUUID().toString();
        private String serverId = "bms-survival";
        private String actorName;
        private String teamName;
        private String targetName;
        private String currency;
        private String beforeJson;
        private String afterJson;
        private String metadataJson;
        private String correlationId;
        private String errorCode;
        private String errorMessage;
        private long createdAt = System.currentTimeMillis();
        private Severity severity = Severity.INFO;
        private Outcome outcome = Outcome.SUCCESS;
        private ActorType actorType = ActorType.SYSTEM;
        private UUID actorUuid;
        private UUID targetUuid;
        private Integer teamId;
        private BigDecimal amount;

        private Builder(Category category, String action) {
            this.category = category;
            this.action = action;
        }

        public Builder server(String v) {
            this.serverId = v;
            return this;
        }

        public Builder severity(Severity v) {
            this.severity = v;
            return this;
        }

        public Builder outcome(Outcome v) {
            this.outcome = v;
            return this;
        }

        public Builder actor(ActorType t, UUID u, String n) {
            this.actorType = t;
            this.actorUuid = u;
            this.actorName = n;
            return this;
        }

        public Builder team(int i, String n) {
            this.teamId = i;
            this.teamName = n;
            return this;
        }

        public Builder target(UUID u, String n) {
            this.targetUuid = u;
            this.targetName = n;
            return this;
        }

        public Builder amount(BigDecimal v, String c) {
            this.amount = v;
            this.currency = c;
            return this;
        }

        public Builder states(String b, String a) {
            this.beforeJson = b;
            this.afterJson = a;
            return this;
        }

        public Builder metadata(String v) {
            this.metadataJson = v;
            return this;
        }

        public Builder correlation(String v) {
            this.correlationId = v;
            return this;
        }

        public Builder error(String c, String m) {
            this.errorCode = c;
            this.errorMessage = m;
            return this;
        }

        public AuditEvent build() {
            return new AuditEvent(this.id, this.createdAt, this.serverId, this.severity, this.category, this.action, this.outcome, this.actorType, this.actorUuid, this.actorName, this.teamId, this.teamName, this.targetUuid, this.targetName, this.amount, this.currency, this.beforeJson, this.afterJson, this.metadataJson, this.correlationId, this.errorCode, this.errorMessage);
        }
    }

    public record AuditEvent(String id, long createdAt, String serverId, Severity severity, Category category, String action, Outcome outcome, ActorType actorType, UUID actorUuid, String actorName, Integer teamId, String teamName, UUID targetUuid, String targetName, BigDecimal amount, String currency, String beforeJson, String afterJson, String metadataJson, String correlationId, String errorCode, String errorMessage) {
        public static Builder builder(Category category, String action) {
            return new Builder(category, action);
        }
    }

    public static enum BankType {
        DEPOSIT,
        WITHDRAW,
        PRESTIGE_PAYMENT,
        ADMIN_CREDIT,
        ADMIN_DEBIT,
        COMPENSATION_CREDIT,
        COMPENSATION_DEBIT,
        MIGRATION_ADJUSTMENT;

    }

    public static enum RewardStatus {
        PENDING,
        DISPATCHING,
        SUCCEEDED,
        FAILED,
        UNKNOWN,
        MANUALLY_RESOLVED;

    }

    public static enum ActorType {
        PLAYER,
        ADMIN,
        SYSTEM,
        CONSOLE;

    }

    public static enum Outcome {
        SUCCESS,
        DENIED,
        FAILED,
        PARTIAL,
        COMPENSATED;

    }

    public static enum Category {
        TEAM,
        MEMBER,
        BANK,
        PRESTIGE,
        STORAGE,
        POINTS,
        OBJECTIVE,
        ADMIN,
        SYSTEM;

    }

    public static enum Severity {
        INFO,
        WARN,
        CRITICAL;

    }

    public record Progress(int teamId, int prestige, BigDecimal bankBalance, long lifetimePoints, long seasonPoints, long createdAt, long stateVersion, Integer memberLimitOverride, BigDecimal bankCapacityOverride, boolean grandfathered) {
    }
}


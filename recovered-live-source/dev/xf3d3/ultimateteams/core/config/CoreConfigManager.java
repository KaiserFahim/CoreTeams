/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.core.config;

import dev.xf3d3.ultimateteams.UltimateTeams;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.TreeMap;
import java.util.logging.Level;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

public final class CoreConfigManager {
    private static final List<String> FILES = List.of("prestige.yml", "objectives.yml", "audit.yml", "core-gui.yml", "core-messages.yml", "seasons.yml");
    private final UltimateTeams plugin;
    private YamlConfiguration prestige;
    private YamlConfiguration objectives;
    private YamlConfiguration audit;
    private YamlConfiguration gui;
    private YamlConfiguration messages;
    private YamlConfiguration seasons;
    private NavigableMap<Integer, PrestigeLevel> levels = new TreeMap<Integer, PrestigeLevel>();
    private Map<Integer, StorageTier> storageTiers = Map.of();
    private Map<String, ObjectiveDefinition> objectiveDefinitions = Map.of();

    public CoreConfigManager(UltimateTeams plugin) {
        this.plugin = plugin;
    }

    public void load() {
        for (String file : FILES) {
            File target = new File(this.plugin.getDataFolder(), file);
            if (target.exists()) continue;
            this.plugin.saveResource(file, false);
        }
        this.prestige = this.load("prestige.yml");
        this.objectives = this.load("objectives.yml");
        this.audit = this.load("audit.yml");
        this.gui = this.load("core-gui.yml");
        this.messages = this.load("core-messages.yml");
        this.seasons = this.load("seasons.yml");
        this.parseLevels();
        this.parseStorageTiers();
        this.parseObjectives();
        this.validate();
    }

    private YamlConfiguration load(String name) {
        return YamlConfiguration.loadConfiguration((File)new File(this.plugin.getDataFolder(), name));
    }

    private void parseLevels() {
        TreeMap<Integer, PrestigeLevel> parsed = new TreeMap<Integer, PrestigeLevel>();
        ConfigurationSection root = CoreConfigManager.requiredSection(this.prestige, "levels");
        for (String key : root.getKeys(false)) {
            int level;
            try {
                level = Integer.parseInt(key);
            }
            catch (NumberFormatException ex) {
                throw new IllegalStateException("Invalid Prestige level: " + key);
            }
            String base = "levels." + key;
            Requirement req = new Requirement(this.prestige.getInt(base + ".requirements.minimum-eligible-members"), this.prestige.getLong(base + ".requirements.minimum-team-age-hours"), this.prestige.getLong(base + ".requirements.lifetime-team-points"), this.prestige.getInt(base + ".requirements.completed-objectives"), this.prestige.getInt(base + ".requirements.major-achievements"));
            Reward reward = new Reward(this.prestige.getInt(base + ".rewards.member-limit"), this.decimal(base + ".rewards.bank-capacity"), this.prestige.getInt(base + ".rewards.warp-limit"), this.prestige.getInt(base + ".rewards.storage-tier"), this.prestige.getLong(base + ".rewards.shard-amount"), List.copyOf(this.prestige.getStringList(base + ".rewards.commands")));
            parsed.put(level, new PrestigeLevel(level, this.prestige.getString(base + ".name", "P" + level), this.prestige.getString(base + ".badge", "[" + level + "]"), this.decimal(base + ".cost"), req, reward));
        }
        this.levels = Collections.unmodifiableNavigableMap(parsed);
    }

    private void parseStorageTiers() {
        HashMap<Integer, StorageTier> parsed = new HashMap<Integer, StorageTier>();
        ConfigurationSection root = CoreConfigManager.requiredSection(this.prestige, "storage-tiers");
        for (String key : root.getKeys(false)) {
            int id = Integer.parseInt(key);
            String base = "storage-tiers." + key;
            parsed.put(id, new StorageTier(id, this.prestige.getString(base + ".name", "Tier " + id), this.prestige.getInt(base + ".containers", 1), this.prestige.getInt(base + ".rows-per-container", 2)));
        }
        this.storageTiers = Map.copyOf(parsed);
    }

    private void parseObjectives() {
        LinkedHashMap<String, ObjectiveDefinition> parsed = new LinkedHashMap<String, ObjectiveDefinition>();
        ConfigurationSection root = CoreConfigManager.requiredSection(this.objectives, "objectives");
        for (String id : root.getKeys(false)) {
            ObjectiveType type;
            String base = "objectives." + id;
            try {
                type = ObjectiveType.valueOf(this.objectives.getString(base + ".type", "MANUAL_ACHIEVEMENT").toUpperCase(Locale.ROOT));
            }
            catch (IllegalArgumentException ex) {
                throw new IllegalStateException("Unknown objective type for " + id, ex);
            }
            Material material = Material.matchMaterial((String)this.objectives.getString(base + ".material", this.objectives.getBoolean(base + ".major-achievement") ? "NETHER_STAR" : "WRITABLE_BOOK"));
            if (material == null) {
                throw new IllegalStateException("Unknown objective material for " + id);
            }
            ObjectiveDefinition previous = parsed.put(id, new ObjectiveDefinition(id, this.objectives.getString(base + ".display-name", id), type, this.objectives.getDouble(base + ".target", 1.0), this.objectives.getLong(base + ".points", 0L), this.objectives.getBoolean(base + ".major-achievement"), this.objectives.getBoolean(base + ".repeatable"), this.objectives.getInt(base + ".repeat-limit-per-season", 1), material));
            if (previous == null) continue;
            throw new IllegalStateException("Duplicate objective ID: " + id);
        }
        this.objectiveDefinitions = Map.copyOf(parsed);
    }

    private void validate() {
        int min = this.defaultLevel();
        int max = this.maximumLevel();
        if (!this.levels.containsKey(min) || !this.levels.containsKey(max)) {
            throw new IllegalStateException("Default/maximum Prestige level is missing");
        }
        for (int i = min; i <= max; ++i) {
            if (this.levels.containsKey(i)) continue;
            throw new IllegalStateException("Prestige levels must be continuous; missing " + i);
        }
        for (PrestigeLevel level : this.levels.values()) {
            if (level.cost().signum() < 0 || level.reward().bankCapacity().signum() < 0 || level.reward().memberLimit() < 1) {
                throw new IllegalStateException("Negative/invalid value at Prestige " + level.number());
            }
            if (!this.storageTiers.containsKey(level.reward().storageTier())) {
                throw new IllegalStateException("Unknown storage tier at Prestige " + level.number());
            }
            if (level.number() < max) {
                BigDecimal nextCost = ((PrestigeLevel)this.levels.get(level.number() + 1)).cost();
                if (this.capacityEnabled() && level.reward().bankCapacity().compareTo(nextCost) < 0) {
                    this.plugin.log(Level.WARNING, "Prestige " + level.number() + " bank capacity cannot pay level " + (level.number() + 1) + " cost", new Throwable[0]);
                }
            }
            for (String command : level.reward().commands()) {
                if (!command.contains("%") || this.validCommandPlaceholders(command)) continue;
                throw new IllegalStateException("Unsupported command placeholder at Prestige " + level.number() + ": " + command);
            }
        }
        if (this.auditPageSize() < 1 || this.auditPageSize() > 45) {
            throw new IllegalStateException("audit.gui.page-size must be 1..45");
        }
        if (this.normalRetentionDays() < 1 || this.criticalRetentionDays() < this.normalRetentionDays()) {
            throw new IllegalStateException("Audit retention must be positive and critical-days must be >= normal-days");
        }
        if (this.cleanupIntervalHours() < 1 || this.cleanupBatchSize() < 1) {
            throw new IllegalStateException("Invalid audit cleanup configuration");
        }
        if (this.minimumTenureHours() < 0 || this.minimumTotalPlaytimeHours() < 0 || this.minimumRecentPlaytimeHours() < 0 || this.recentPlaytimeWindowDays() < 1) {
            throw new IllegalStateException("Eligible-member durations cannot be negative");
        }
        if (this.minimumTransaction().signum() <= 0) {
            throw new IllegalStateException("bank.minimum-transaction must be positive");
        }
        for (BigDecimal optionalLimit : List.of(this.maximumDeposit(), this.maximumWithdrawal(), this.leaderDailyLimit(), this.managerDailyLimit(), this.largeWithdrawalThreshold())) {
            if (optionalLimit.signum() >= 0 || optionalLimit.compareTo(BigDecimal.valueOf(-1L)) == 0) continue;
            throw new IllegalStateException("Optional bank limits must be -1 or nonnegative");
        }
        for (StorageTier tier : this.storageTiers.values()) {
            if (tier.containers() >= 1 && tier.rowsPerContainer() >= 1 && tier.rowsPerContainer() <= 6) continue;
            throw new IllegalStateException("Storage tiers require at least one container and 1..6 rows");
        }
        for (ObjectiveDefinition objective : this.objectiveDefinitions.values()) {
            if (!(objective.target() < 0.0) && objective.points() >= 0L && objective.repeatLimitPerSeason() >= 1) continue;
            throw new IllegalStateException("Invalid objective target or repeat limit: " + objective.id());
        }
        this.validateSlots("admin-gui.home", List.of("global", "teams", "players", "finance", "prestige", "membership", "storage", "objectives", "rewards", "alerts", "failed", "admin"));
        this.validateSlots("team-inspection.buttons", List.of("members", "finance", "prestige", "storage", "objectives", "rewards", "audit", "alerts", "admin"));
        this.validateSlots("navigation", List.of("previous", "back", "next"));
        this.validateSlots("admin-confirmation", List.of("details", "confirm", "cancel"));
    }

    private void validateSlots(String root, List<String> keys) {
        HashSet<Integer> used = new HashSet<Integer>();
        for (String key : keys) {
            int slot = this.gui.getInt(root + "." + key + ".slot", -1);
            if (slot < 0 || slot > 53) {
                throw new IllegalStateException("GUI slot out of range: " + root + "." + key);
            }
            if (used.add(slot)) continue;
            throw new IllegalStateException("Duplicate GUI slot under " + root + ": " + slot);
        }
    }

    private boolean validCommandPlaceholders(String command) {
        String stripped = command.replace("%team_leader%", "").replace("%team_leader_uuid%", "").replace("%team_name%", "").replace("%team_id%", "").replace("%prestige%", "").replace("%shard_amount%", "").replace("%amount%", "");
        return !stripped.contains("%");
    }

    private BigDecimal decimal(String path) {
        Object value = this.prestige.get(path);
        try {
            return new BigDecimal(String.valueOf(value == null ? "0" : value));
        }
        catch (NumberFormatException ex) {
            throw new IllegalStateException("Invalid decimal at " + path, ex);
        }
    }

    private static ConfigurationSection requiredSection(YamlConfiguration yaml, String path) {
        ConfigurationSection section = yaml.getConfigurationSection(path);
        if (section == null) {
            throw new IllegalStateException("Missing configuration section: " + path);
        }
        return section;
    }

    public boolean enabled() {
        return this.prestige.getBoolean("enabled", true);
    }

    public int defaultLevel() {
        return this.prestige.getInt("default-level", 1);
    }

    public int maximumLevel() {
        return this.prestige.getInt("maximum-level", 10);
    }

    public PrestigeLevel level(int number) {
        return Optional.ofNullable((PrestigeLevel)this.levels.get(number)).orElse((PrestigeLevel)this.levels.get(this.defaultLevel()));
    }

    public NavigableMap<Integer, PrestigeLevel> levels() {
        return this.levels;
    }

    public StorageTier storageTier(int id) {
        return this.storageTiers.getOrDefault(id, this.storageTiers.get(0));
    }

    public Map<String, ObjectiveDefinition> objectives() {
        return this.objectiveDefinitions;
    }

    public boolean capacityEnabled() {
        return this.prestige.getBoolean("bank.capacity-enabled", true);
    }

    public boolean partialDeposits() {
        return this.prestige.getBoolean("bank.allow-partial-deposit", false);
    }

    public BigDecimal minimumTransaction() {
        return this.decimal("bank.minimum-transaction");
    }

    public BigDecimal maximumDeposit() {
        return this.decimal("bank.maximum-single-deposit");
    }

    public BigDecimal maximumWithdrawal() {
        return this.decimal("bank.maximum-single-withdrawal");
    }

    public BigDecimal leaderDailyLimit() {
        return this.decimal("bank.leader-daily-withdrawal-limit");
    }

    public BigDecimal managerDailyLimit() {
        return this.decimal("bank.manager-daily-withdrawal-limit");
    }

    public BigDecimal largeWithdrawalThreshold() {
        return this.decimal("bank.large-withdrawal-confirmation-threshold");
    }

    public String disbandPolicy() {
        return this.prestige.getString("team-disband.bank-policy", "BLOCK_IF_NONZERO");
    }

    public int minimumTenureHours() {
        return this.prestige.getInt("eligible-member.minimum-team-tenure-hours", 72);
    }

    public int minimumTotalPlaytimeHours() {
        return this.prestige.getInt("eligible-member.minimum-total-server-playtime-hours", 8);
    }

    public int minimumRecentPlaytimeHours() {
        return this.prestige.getInt("eligible-member.minimum-recent-playtime-hours", 2);
    }

    public int recentPlaytimeWindowDays() {
        return this.prestige.getInt("eligible-member.recent-playtime-window-days", 14);
    }

    public boolean objectiveEvaluationEnabled() {
        return this.objectives.getBoolean("evaluation.enabled", true);
    }

    public int objectiveEvaluationMinutes() {
        return Math.max(1, this.objectives.getInt("evaluation.interval-minutes", 5));
    }

    public boolean ownerAlwaysEligible() {
        return this.prestige.getBoolean("eligible-member.owner-always-eligible", true);
    }

    public boolean rewardDispatchEnabled() {
        return this.prestige.getBoolean("rewards.command-dispatch-enabled", true);
    }

    public boolean auditEnabled() {
        return this.audit.getBoolean("enabled", true);
    }

    public String serverId() {
        return this.audit.getString("server-id", "bms-survival");
    }

    public boolean strictFinancialAudit() {
        return this.audit.getBoolean("require-audit-for-financial-mutations", true);
    }

    public boolean strictPrestigeAudit() {
        return this.audit.getBoolean("require-audit-for-prestige-mutations", true);
    }

    public int auditPageSize() {
        return this.audit.getInt("gui.page-size", 45);
    }

    public int normalRetentionDays() {
        return this.audit.getInt("retention.normal-days", 180);
    }

    public int criticalRetentionDays() {
        return this.audit.getInt("retention.critical-days", 365);
    }

    public boolean cleanupEnabled() {
        return this.audit.getBoolean("cleanup.enabled", true);
    }

    public int cleanupIntervalHours() {
        return this.audit.getInt("cleanup.interval-hours", 24);
    }

    public int cleanupBatchSize() {
        return Math.max(1, this.audit.getInt("cleanup.batch-size", 5000));
    }

    public boolean storageAuditEnabled() {
        return this.audit.getBoolean("storage-audit.enabled", true);
    }

    public boolean captureStorageSnapshots() {
        return this.audit.getBoolean("storage-audit.capture-item-snapshots", true);
    }

    public int failedWithdrawalThreshold() {
        return this.audit.getInt("alerts.failed-withdrawals-threshold", 5);
    }

    public int failedWithdrawalWindowMinutes() {
        return this.audit.getInt("alerts.failed-withdrawals-window-minutes", 10);
    }

    public String currentSeason() {
        return this.seasons.getString("current-season-id", "season-1");
    }

    public synchronized void setCurrentSeason(String id) {
        if (id == null || !id.matches("[a-zA-Z0-9_-]{1,64}")) {
            throw new IllegalArgumentException("Season ID must match [a-zA-Z0-9_-]{1,64}");
        }
        this.seasons.set("current-season-id", (Object)id);
        try {
            this.seasons.save(new File(this.plugin.getDataFolder(), "seasons.yml"));
        }
        catch (IOException ex) {
            throw new IllegalStateException("Could not save seasons.yml", ex);
        }
    }

    public int leaderboardCacheSeconds() {
        return this.seasons.getInt("leaderboard-cache-seconds", 60);
    }

    public String message(String key) {
        return this.messages.getString(key, key);
    }

    public String message(String key, String fallback) {
        return this.messages.getString(key, fallback);
    }

    public String prefix() {
        return this.messages.getString("prefix", "&8[&bCoreTeams&8] ");
    }

    public String guiTitle(String path, String fallback) {
        return this.gui.getString(path, fallback);
    }

    public int guiInt(String path, int fallback) {
        return this.gui.getInt(path, fallback);
    }

    public Material guiMaterial(String path, Material fallback) {
        return Material.matchMaterial((String)this.gui.getString(path, fallback.name())) == null ? fallback : Material.matchMaterial((String)this.gui.getString(path));
    }

    public record Requirement(int eligibleMembers, long teamAgeHours, long lifetimePoints, int completedObjectives, int majorAchievements) {
    }

    public record Reward(int memberLimit, BigDecimal bankCapacity, int warpLimit, int storageTier, long shardAmount, List<String> commands) {
    }

    public record PrestigeLevel(int number, String name, String badge, BigDecimal cost, Requirement requirement, Reward reward) {
    }

    public record StorageTier(int id, String name, int containers, int rowsPerContainer) {
    }

    public static enum ObjectiveType {
        TEAM_AGE,
        ELIGIBLE_MEMBER_COUNT,
        LIFETIME_TEAM_POINTS,
        SEASON_TEAM_POINTS,
        COMPLETED_OBJECTIVE_COUNT,
        MAJOR_ACHIEVEMENT_COUNT,
        MANUAL_ACHIEVEMENT,
        PLAYTIME_TOTAL;

    }

    public record ObjectiveDefinition(String id, String displayName, ObjectiveType type, double target, long points, boolean major, boolean repeatable, int repeatLimitPerSeason, Material material) {
    }
}


package dev.xf3d3.ultimateteams.core.config;

import dev.xf3d3.ultimateteams.UltimateTeams;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.math.BigDecimal;
import java.util.*;
import java.util.logging.Level;

/** Loads and validates all BMS progression configuration without hard-coded gameplay limits. */
public final class CoreConfigManager {
    private static final List<String> FILES = List.of("prestige.yml", "objectives.yml", "audit.yml", "core-gui.yml", "core-messages.yml", "seasons.yml");
    private final UltimateTeams plugin;
    private YamlConfiguration prestige, objectives, audit, gui, messages, seasons;
    private NavigableMap<Integer, PrestigeLevel> levels = new TreeMap<>();
    private Map<Integer, StorageTier> storageTiers = Map.of();
    private Map<String, ObjectiveDefinition> objectiveDefinitions = Map.of();

    public CoreConfigManager(UltimateTeams plugin) { this.plugin = plugin; }

    public void load() {
        for (String file : FILES) {
            File target = new File(plugin.getDataFolder(), file);
            if (!target.exists()) plugin.saveResource(file, false);
        }
        prestige = load("prestige.yml"); objectives = load("objectives.yml"); audit = load("audit.yml");
        gui = load("core-gui.yml"); messages = load("core-messages.yml"); seasons = load("seasons.yml");
        parseLevels(); parseStorageTiers(); parseObjectives(); validate();
    }

    private YamlConfiguration load(String name) { return YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), name)); }

    private void parseLevels() {
        NavigableMap<Integer, PrestigeLevel> parsed = new TreeMap<>();
        ConfigurationSection root = requiredSection(prestige, "levels");
        for (String key : root.getKeys(false)) {
            int level;
            try { level = Integer.parseInt(key); } catch (NumberFormatException ex) { throw new IllegalStateException("Invalid Prestige level: " + key); }
            String base = "levels." + key;
            Requirement req = new Requirement(
                    prestige.getInt(base + ".requirements.minimum-eligible-members"),
                    prestige.getLong(base + ".requirements.minimum-team-age-hours"),
                    prestige.getLong(base + ".requirements.lifetime-team-points"),
                    prestige.getInt(base + ".requirements.completed-objectives"),
                    prestige.getInt(base + ".requirements.major-achievements"));
            Reward reward = new Reward(
                    prestige.getInt(base + ".rewards.member-limit"),
                    decimal(base + ".rewards.bank-capacity"),
                    prestige.getInt(base + ".rewards.warp-limit"),
                    prestige.getInt(base + ".rewards.storage-tier"),
                    prestige.getLong(base + ".rewards.shard-amount"),
                    List.copyOf(prestige.getStringList(base + ".rewards.commands")));
            parsed.put(level, new PrestigeLevel(level, prestige.getString(base + ".name", "P" + level),
                    prestige.getString(base + ".badge", "[" + level + "]"), decimal(base + ".cost"), req, reward));
        }
        levels = Collections.unmodifiableNavigableMap(parsed);
    }

    private void parseStorageTiers() {
        Map<Integer, StorageTier> parsed = new HashMap<>();
        ConfigurationSection root = requiredSection(prestige, "storage-tiers");
        for (String key : root.getKeys(false)) {
            int id = Integer.parseInt(key); String base = "storage-tiers." + key;
            parsed.put(id, new StorageTier(id, prestige.getString(base + ".name", "Tier " + id),
                    prestige.getInt(base + ".containers", 1), prestige.getInt(base + ".rows-per-container", 2)));
        }
        storageTiers = Map.copyOf(parsed);
    }

    private void parseObjectives() {
        Map<String, ObjectiveDefinition> parsed = new LinkedHashMap<>();
        ConfigurationSection root = requiredSection(objectives, "objectives");
        for (String id : root.getKeys(false)) {
            String base = "objectives." + id;
            ObjectiveType type;
            try { type = ObjectiveType.valueOf(objectives.getString(base + ".type", "MANUAL_ACHIEVEMENT").toUpperCase(Locale.ROOT)); }
            catch (IllegalArgumentException ex) { throw new IllegalStateException("Unknown objective type for " + id, ex); }
            Material material=Material.matchMaterial(objectives.getString(base+".material",objectives.getBoolean(base+".major-achievement")?"NETHER_STAR":"WRITABLE_BOOK"));
            if(material==null)throw new IllegalStateException("Unknown objective material for "+id);
            ObjectiveDefinition previous = parsed.put(id, new ObjectiveDefinition(id,
                    objectives.getString(base + ".display-name", id), type, objectives.getDouble(base + ".target", 1),
                    objectives.getLong(base + ".points", 0), objectives.getBoolean(base + ".major-achievement"),
                    objectives.getBoolean(base + ".repeatable"), objectives.getInt(base + ".repeat-limit-per-season", 1),material));
            if (previous != null) throw new IllegalStateException("Duplicate objective ID: " + id);
        }
        objectiveDefinitions = Map.copyOf(parsed);
    }

    private void validate() {
        int min = defaultLevel(), max = maximumLevel();
        if (!levels.containsKey(min) || !levels.containsKey(max)) throw new IllegalStateException("Default/maximum Prestige level is missing");
        for (int i = min; i <= max; i++) if (!levels.containsKey(i)) throw new IllegalStateException("Prestige levels must be continuous; missing " + i);
        for (PrestigeLevel level : levels.values()) {
            if (level.cost().signum() < 0 || level.reward().bankCapacity().signum() < 0 || level.reward().memberLimit() < 1)
                throw new IllegalStateException("Negative/invalid value at Prestige " + level.number());
            if (!storageTiers.containsKey(level.reward().storageTier())) throw new IllegalStateException("Unknown storage tier at Prestige " + level.number());
            if (level.number() < max) {
                BigDecimal nextCost = levels.get(level.number() + 1).cost();
                if (capacityEnabled() && level.reward().bankCapacity().compareTo(nextCost) < 0)
                    plugin.log(Level.WARNING, "Prestige " + level.number() + " bank capacity cannot pay level " + (level.number() + 1) + " cost");
            }
            for (String command : level.reward().commands()) if (command.contains("%") && !validCommandPlaceholders(command))
                throw new IllegalStateException("Unsupported command placeholder at Prestige " + level.number() + ": " + command);
        }
        if (auditPageSize() < 1 || auditPageSize() > 45) throw new IllegalStateException("audit.gui.page-size must be 1..45");
        if (normalRetentionDays() < 1 || criticalRetentionDays() < normalRetentionDays())
            throw new IllegalStateException("Audit retention must be positive and critical-days must be >= normal-days");
        if (cleanupIntervalHours() < 1 || cleanupBatchSize() < 1) throw new IllegalStateException("Invalid audit cleanup configuration");
        if (minimumTenureHours() < 0 || minimumTotalPlaytimeHours() < 0 || minimumRecentPlaytimeHours() < 0 || recentPlaytimeWindowDays() < 1)
            throw new IllegalStateException("Eligible-member durations cannot be negative");
        if (minimumTransaction().signum() <= 0) throw new IllegalStateException("bank.minimum-transaction must be positive");
        for (BigDecimal optionalLimit : List.of(maximumDeposit(), maximumWithdrawal(), leaderDailyLimit(), managerDailyLimit(), largeWithdrawalThreshold()))
            if (optionalLimit.signum() < 0 && optionalLimit.compareTo(BigDecimal.valueOf(-1)) != 0) throw new IllegalStateException("Optional bank limits must be -1 or nonnegative");
        for (StorageTier tier : storageTiers.values()) if (tier.containers() < 1 || tier.rowsPerContainer() < 1 || tier.rowsPerContainer() > 6)
            throw new IllegalStateException("Storage tiers require at least one container and 1..6 rows");
        for (ObjectiveDefinition objective : objectiveDefinitions.values()) if (objective.target() < 0 || objective.points() < 0 || objective.repeatLimitPerSeason() < 1)
            throw new IllegalStateException("Invalid objective target or repeat limit: " + objective.id());
        validateSlots("admin-gui.home",List.of("global","teams","players","finance","prestige","membership","storage","objectives","rewards","alerts","failed","admin"));
        validateSlots("team-inspection.buttons",List.of("members","finance","prestige","storage","objectives","rewards","audit","alerts","admin"));
        validateSlots("navigation",List.of("previous","back","next"));
        validateSlots("admin-confirmation",List.of("details","confirm","cancel"));
    }

    private void validateSlots(String root,List<String> keys){Set<Integer> used=new HashSet<>();for(String key:keys){int slot=gui.getInt(root+"."+key+".slot",-1);if(slot<0||slot>53)throw new IllegalStateException("GUI slot out of range: "+root+"."+key);if(!used.add(slot))throw new IllegalStateException("Duplicate GUI slot under "+root+": "+slot);}}

    private boolean validCommandPlaceholders(String command) {
        String stripped = command.replace("%team_leader%", "").replace("%team_leader_uuid%", "")
                .replace("%team_name%", "").replace("%team_id%", "").replace("%prestige%", "")
                .replace("%shard_amount%", "").replace("%amount%", "");
        return !stripped.contains("%");
    }

    private BigDecimal decimal(String path) {
        Object value = prestige.get(path);
        try { return new BigDecimal(String.valueOf(value == null ? "0" : value)); }
        catch (NumberFormatException ex) { throw new IllegalStateException("Invalid decimal at " + path, ex); }
    }

    private static ConfigurationSection requiredSection(YamlConfiguration yaml, String path) {
        ConfigurationSection section = yaml.getConfigurationSection(path);
        if (section == null) throw new IllegalStateException("Missing configuration section: " + path);
        return section;
    }

    public boolean enabled() { return prestige.getBoolean("enabled", true); }
    public int defaultLevel() { return prestige.getInt("default-level", 1); }
    public int maximumLevel() { return prestige.getInt("maximum-level", 10); }
    public PrestigeLevel level(int number) { return Optional.ofNullable(levels.get(number)).orElse(levels.get(defaultLevel())); }
    public NavigableMap<Integer, PrestigeLevel> levels() { return levels; }
    public StorageTier storageTier(int id) { return storageTiers.getOrDefault(id, storageTiers.get(0)); }
    public Map<String, ObjectiveDefinition> objectives() { return objectiveDefinitions; }
    public boolean capacityEnabled() { return prestige.getBoolean("bank.capacity-enabled", true); }
    public boolean partialDeposits() { return prestige.getBoolean("bank.allow-partial-deposit", false); }
    public BigDecimal minimumTransaction() { return decimal("bank.minimum-transaction"); }
    public BigDecimal maximumDeposit() { return decimal("bank.maximum-single-deposit"); }
    public BigDecimal maximumWithdrawal() { return decimal("bank.maximum-single-withdrawal"); }
    public BigDecimal leaderDailyLimit() { return decimal("bank.leader-daily-withdrawal-limit"); }
    public BigDecimal managerDailyLimit() { return decimal("bank.manager-daily-withdrawal-limit"); }
    public BigDecimal largeWithdrawalThreshold() { return decimal("bank.large-withdrawal-confirmation-threshold"); }
    public String disbandPolicy() { return prestige.getString("team-disband.bank-policy", "BLOCK_IF_NONZERO"); }
    public int minimumTenureHours() { return prestige.getInt("eligible-member.minimum-team-tenure-hours", 72); }
    public int minimumTotalPlaytimeHours() { return prestige.getInt("eligible-member.minimum-total-server-playtime-hours", 8); }
    public int minimumRecentPlaytimeHours() { return prestige.getInt("eligible-member.minimum-recent-playtime-hours", 2); }
    public int recentPlaytimeWindowDays() { return prestige.getInt("eligible-member.recent-playtime-window-days", 14); }
    public boolean objectiveEvaluationEnabled() { return objectives.getBoolean("evaluation.enabled", true); }
    public int objectiveEvaluationMinutes() { return Math.max(1, objectives.getInt("evaluation.interval-minutes", 5)); }
    public boolean ownerAlwaysEligible() { return prestige.getBoolean("eligible-member.owner-always-eligible", true); }
    public boolean rewardDispatchEnabled() { return prestige.getBoolean("rewards.command-dispatch-enabled", true); }
    public boolean auditEnabled() { return audit.getBoolean("enabled", true); }
    public String serverId() { return audit.getString("server-id", "bms-survival"); }
    public boolean strictFinancialAudit() { return audit.getBoolean("require-audit-for-financial-mutations", true); }
    public boolean strictPrestigeAudit() { return audit.getBoolean("require-audit-for-prestige-mutations", true); }
    public int auditPageSize() { return audit.getInt("gui.page-size", 45); }
    public int normalRetentionDays() { return audit.getInt("retention.normal-days", 180); }
    public int criticalRetentionDays() { return audit.getInt("retention.critical-days", 365); }
    public boolean cleanupEnabled() { return audit.getBoolean("cleanup.enabled", true); }
    public int cleanupIntervalHours() { return audit.getInt("cleanup.interval-hours", 24); }
    public int cleanupBatchSize() { return Math.max(1, audit.getInt("cleanup.batch-size", 5000)); }
    public boolean storageAuditEnabled() { return audit.getBoolean("storage-audit.enabled", true); }
    public boolean captureStorageSnapshots() { return audit.getBoolean("storage-audit.capture-item-snapshots", true); }
    public int failedWithdrawalThreshold() { return audit.getInt("alerts.failed-withdrawals-threshold", 5); }
    public int failedWithdrawalWindowMinutes() { return audit.getInt("alerts.failed-withdrawals-window-minutes", 10); }
    public String currentSeason() { return seasons.getString("current-season-id", "season-1"); }
    public synchronized void setCurrentSeason(String id) {
        if (id == null || !id.matches("[a-zA-Z0-9_-]{1,64}")) throw new IllegalArgumentException("Season ID must match [a-zA-Z0-9_-]{1,64}");
        seasons.set("current-season-id", id);
        try { seasons.save(new File(plugin.getDataFolder(), "seasons.yml")); }
        catch (java.io.IOException ex) { throw new IllegalStateException("Could not save seasons.yml", ex); }
    }
    public int leaderboardCacheSeconds() { return seasons.getInt("leaderboard-cache-seconds", 60); }
    public String message(String key) { return messages.getString(key, key); }
    public String message(String key, String fallback) { return messages.getString(key, fallback); }
    public String prefix() { return messages.getString("prefix", "&8[&bCoreTeams&8] "); }
    public String guiTitle(String path, String fallback) { return gui.getString(path, fallback); }
    public int guiInt(String path, int fallback) { return gui.getInt(path, fallback); }
    public Material guiMaterial(String path, Material fallback) { return Material.matchMaterial(gui.getString(path, fallback.name())) == null ? fallback : Material.matchMaterial(gui.getString(path)); }

    public record Requirement(int eligibleMembers, long teamAgeHours, long lifetimePoints, int completedObjectives, int majorAchievements) {}
    public record Reward(int memberLimit, BigDecimal bankCapacity, int warpLimit, int storageTier, long shardAmount, List<String> commands) {}
    public record PrestigeLevel(int number, String name, String badge, BigDecimal cost, Requirement requirement, Reward reward) {}
    public record StorageTier(int id, String name, int containers, int rowsPerContainer) {}
    public record ObjectiveDefinition(String id, String displayName, ObjectiveType type, double target, long points, boolean major, boolean repeatable, int repeatLimitPerSeason,Material material) {}
    public enum ObjectiveType { TEAM_AGE, ELIGIBLE_MEMBER_COUNT, LIFETIME_TEAM_POINTS, SEASON_TEAM_POINTS, COMPLETED_OBJECTIVE_COUNT, MAJOR_ACHIEVEMENT_COUNT, MANUAL_ACHIEVEMENT, PLAYTIME_TOTAL }
}

package dev.xf3d3.ultimateteams;

import co.aikar.commands.PaperCommandManager;
import com.tcoded.folialib.FoliaLib;
import com.tcoded.folialib.impl.PlatformScheduler;
import de.exlll.configlib.NameFormatters;
import de.exlll.configlib.YamlConfigurationProperties;
import de.exlll.configlib.YamlConfigurations;
import de.themoep.minedown.adventure.MineDown;
import dev.xf3d3.ultimateteams.api.UltimateTeamsAPI;
import dev.xf3d3.ultimateteams.commands.TeamAdmin;
import dev.xf3d3.ultimateteams.commands.TeamCommand;
import dev.xf3d3.ultimateteams.commands.chat.TeamAllyChatCommand;
import dev.xf3d3.ultimateteams.commands.chat.TeamChatCommand;
import dev.xf3d3.ultimateteams.commands.chat.TeamChatSpyCommand;
import dev.xf3d3.ultimateteams.commands.subCommands.echest.TeamAdminEnderChestSubCommand;
import dev.xf3d3.ultimateteams.commands.subCommands.echest.TeamEnderChestSubCommand;
import dev.xf3d3.ultimateteams.commands.subCommands.members.TeamInvites;
import dev.xf3d3.ultimateteams.config.Messages;
import dev.xf3d3.ultimateteams.config.Settings;
import dev.xf3d3.ultimateteams.config.TeamsGui;
import dev.xf3d3.ultimateteams.core.audit.AuditService;
import dev.xf3d3.ultimateteams.core.audit.IntegrityService;
import dev.xf3d3.ultimateteams.core.audit.CoreAuditListener;
import dev.xf3d3.ultimateteams.core.audit.AlertService;
import dev.xf3d3.ultimateteams.core.admin.CoreAdminService;
import dev.xf3d3.ultimateteams.core.admin.AdminConfirmationService;
import dev.xf3d3.ultimateteams.core.bank.TeamBankService;
import dev.xf3d3.ultimateteams.core.config.CoreConfigManager;
import dev.xf3d3.ultimateteams.core.economy.VaultEconomyProvider;
import dev.xf3d3.ultimateteams.core.gui.CoreGuiService;
import dev.xf3d3.ultimateteams.core.migration.LegacyDataMigrator;
import dev.xf3d3.ultimateteams.core.prestige.PrestigeService;
import dev.xf3d3.ultimateteams.core.progression.*;
import dev.xf3d3.ultimateteams.core.repository.CoreRepository;
import dev.xf3d3.ultimateteams.core.storage.TeamStorageAuditService;
import dev.xf3d3.ultimateteams.core.util.TeamOperationCoordinator;
import dev.xf3d3.ultimateteams.database.*;
import dev.xf3d3.ultimateteams.hooks.*;
import dev.xf3d3.ultimateteams.listeners.*;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.models.User;
import dev.xf3d3.ultimateteams.network.Broker;
import dev.xf3d3.ultimateteams.network.PluginMessageBroker;
import dev.xf3d3.ultimateteams.network.RedisBroker;
import dev.xf3d3.ultimateteams.utils.*;
import dev.xf3d3.ultimateteams.utils.gson.GsonUtils;
import lombok.Getter;
import lombok.Setter;
import me.clip.placeholderapi.PlaceholderAPI;
import net.william278.desertwell.util.ThrowingConsumer;
import net.william278.desertwell.util.Version;
import org.bstats.bukkit.Metrics;
import org.bstats.charts.SimplePie;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.geysermc.floodgate.api.FloodgateApi;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Collection;
import java.sql.SQLException;
import java.time.Duration;
import java.util.logging.Level;
import java.util.stream.Collectors;

@SuppressWarnings("unused")
public final class UltimateTeams extends JavaPlugin implements TaskRunner, GsonUtils, PluginMessageListener {
    private static UltimateTeams instance;

    @Getter @Setter
    public boolean loaded = false;

    private static final int METRICS_ID = 18842;
    private final PluginDescriptionFile pluginInfo = getDescription();
    private final String pluginVersion = pluginInfo.getVersion();

    @Getter private Database database;
    @Nullable private Broker broker;

    private FoliaLib foliaLib;
    private PaperCommandManager manager;
    private TeamsStorage teamsStorage;
    private UsersStorage usersStorage;
    private TeamInviteUtil teamInviteUtil;
    private FloodgateHook floodgateHook;
    private UpdateCheck updateChecker;

    @Getter @Setter private Settings settings;
    @Getter @Setter private TeamsGui teamsGui;
    @Getter @Setter private Messages  messages;

    @Getter private HuskHomesHook huskHomesHook;
    @Getter private Utils utils;
    @Getter private EnderChestBackupManager backupManager;
    @Getter private TeamEnderChestSubCommand teamEnderChestSubCommand;
    @Getter private TeamAdminEnderChestSubCommand teamAdminEnderChestSubCommand;

    @Getter @Nullable private VaultHook economyHook;
    @Getter private CoreConfigManager coreConfig;
    @Getter private CoreRepository coreRepository;
    @Getter private AuditService auditService;
    @Getter private PrestigeService prestigeService;
    @Getter private TeamBankService coreBankService;
    @Getter private TeamPointsService pointsService;
    @Getter private ObjectiveService objectiveService;
    @Getter private LeaderboardService leaderboardService;
    @Getter private SeasonService seasonService;
    @Getter private EligibilityService eligibilityService;
    @Getter private TeamStorageAuditService storageAuditService;
    @Getter private IntegrityService integrityService;
    @Getter private CoreGuiService coreGuiService;
    @Getter private CoreAdminService coreAdminService;
    @Getter private AdminConfirmationService adminConfirmationService;
    @Getter private AlertService alertService;


    @Override
    public void onLoad() {
        instance = this;
    }

    @Override
    public void onEnable() {
        LegacyDataMigrator.prepare(this);
        this.foliaLib = new FoliaLib(this);
        this.manager = new PaperCommandManager(this);
        this.teamsStorage = new TeamsStorage(this);
        this.usersStorage = new UsersStorage(this);
        this.teamInviteUtil = new TeamInviteUtil(this);
        this.utils = new Utils(this);
        this.updateChecker = new UpdateCheck(this);

        // Load settings and locales
        initialize("plugin config & locale files", (plugin) -> loadConfigs());

        // Initialize the database
        initialize(getSettings().getDatabase().getType().getDisplayName() + " database connection", (plugin) -> {
            this.database = switch (getSettings().getDatabase().getType()) {
                case MYSQL, MARIADB -> new MySqlDatabase(this);
                case SQLITE -> new SQLiteDatabase(this);
                case H2 -> new H2Database(this);
                case POSTGRESQL -> new PostgreSqlDatabase(this);
            };

            database.initialize();
        });

        initialize("CoreTeams services", (plugin) -> {
            this.coreRepository = new CoreRepository(this);
            this.auditService = new AuditService(this, coreRepository);
            TeamOperationCoordinator coordinator = new TeamOperationCoordinator();
            this.prestigeService = new PrestigeService(this, coreRepository);
            this.coreBankService = new TeamBankService(this, coreRepository, coordinator);
            this.pointsService = new TeamPointsService(this);
            this.objectiveService = new ObjectiveService(this);
            this.leaderboardService = new LeaderboardService(this);
            this.seasonService = new SeasonService(this);
            this.eligibilityService = new EligibilityService(this);
            this.storageAuditService = new TeamStorageAuditService(this);
            this.integrityService = new IntegrityService(this);
            this.coreGuiService = new CoreGuiService(this);
            this.coreAdminService = new CoreAdminService(this);
            this.adminConfirmationService = new AdminConfirmationService(this);
            this.alertService = new AlertService(this);
        });

        // Initialize message broker
        if (getSettings().getCrossServer().isEnable()) {
            initialize(getSettings().getCrossServer().getBroker().getDisplayName() + " broker", (plugin) -> {

                this.broker = switch (getSettings().getCrossServer().getBroker()) {
                    case PLUGIN_MESSAGE -> new PluginMessageBroker(this);
                    case REDIS -> new RedisBroker(this);
                };

                broker.initialize();
            });
        }

        // Initialize team ender chest handlers before commands (TeamAdmin depends on these)
        this.teamEnderChestSubCommand = new TeamEnderChestSubCommand(this);
        this.teamAdminEnderChestSubCommand = new TeamAdminEnderChestSubCommand(this, teamEnderChestSubCommand);

        // Register commands
        initialize("commands", (plugin) -> {
            manager.enableUnstableAPI("help");

            this.manager.getCommandReplacements().addReplacement("main-command", this.settings.getMainCommand());

            this.manager.registerCommand(new TeamCommand(this));
            this.manager.registerCommand(new TeamChatSpyCommand(this));
            this.manager.registerCommand(new TeamChatCommand(this));
            this.manager.registerCommand(new TeamAllyChatCommand(this));
            this.manager.registerCommand(new TeamAdmin(this));
            this.manager.registerCommand(new TeamInvites(this));
        });

        // Register events
        initialize("events", (plugin) -> {
            this.getServer().getPluginManager().registerEvents(new PlayerConnectEvent(this), this);
            this.getServer().getPluginManager().registerEvents(new PlayerDisconnectEvent(this), this);
            this.getServer().getPluginManager().registerEvents(new PlayerDamageEvent(this), this);
            this.getServer().getPluginManager().registerEvents(new LegacyChatPrivacyListener(usersStorage.getChatPlayers()), this);
            this.getServer().getPluginManager().registerEvents(new PlayerChatEvent(this), this);
            this.getServer().getPluginManager().registerEvents(coreGuiService, this);
            this.getServer().getPluginManager().registerEvents(adminConfirmationService, this);
            this.getServer().getPluginManager().registerEvents(new CoreAuditListener(this), this);
            this.getServer().getPluginManager().registerEvents(eligibilityService, this);

            if (getSettings().getTeam().isCancelTp()) {
                this.getServer().getPluginManager().registerEvents(new PlayerTeleportHelper(this), this);
            }
        });

        // Load the teams
        initialize("teams", (plugin) -> runAsync(task -> teamsStorage.loadTeams()));

        // Initialize backup manager and echest listener (only if enabled)
        if (getSettings().getTeam().getEchest().isEnabled()) {
            initialize("ender chest system", (plugin) -> {
                getServer().getPluginManager().registerEvents(teamEnderChestSubCommand, this);
                this.backupManager = new EnderChestBackupManager(this);
            });
        } else {
            log(Level.INFO, "Team ender chests system disabled in config");
        }

        // Initialize HuskHomes hook
        if (Bukkit.getPluginManager().getPlugin("HuskHomes") != null && getSettings().isUseHuskhomes()) {
            initialize("huskhomes" , (plugin) -> this.huskHomesHook = new HuskHomesHook(this));
        }

        // Initialize LuckPerms hook
        if (Bukkit.getPluginManager().getPlugin("LuckPerms") != null && getSettings().isLuckpermsHook()) {
            initialize("luckperms" , (plugin) -> new LuckPermsHook(this));
        }

        // Initialize Apollo (Lunar Client) teamview hook
        if (getSettings().isApolloHook()) {
            initialize("apollo", (plugin) -> new ApolloHook(this));
        }

        // Register command completions
        this.manager.getCommandCompletions().registerAsyncCompletion("onlineUsers", c -> getUsersStorageUtil().getUserList().stream().map(User::getUsername).collect(Collectors.toList()));
        this.manager.getCommandCompletions().registerAsyncCompletion("teams", c -> teamsStorage.getTeamsName().stream().map(Utils::removeColors).collect(Collectors.toList()));
        this.manager.getCommandCompletions().registerAsyncCompletion("warps", c -> getTeamStorageUtil().findTeamByMember(c.getPlayer().getUniqueId())
                .map(team -> team.getWarps().keySet())
                .orElse(Collections.emptySet())
        );
        this.manager.getCommandCompletions().registerAsyncCompletion("teamPlayers", c -> getTeamStorageUtil().findTeamByMember(c.getPlayer().getUniqueId())
                .map(team -> team.getMembers().keySet().stream()
                        .map(uuid -> Bukkit.getOfflinePlayer(uuid).getName())
                        .collect(Collectors.toSet()))
                .orElse(Collections.emptySet())
        );
        this.manager.getCommandCompletions().registerAsyncCompletion("allies", c -> getTeamStorageUtil().findTeamByMember(c.getPlayer().getUniqueId())
                .map(team -> team.getRelations(this).entrySet().stream()
                        .filter(teamRelationEntry -> teamRelationEntry.getValue() == Team.Relation.ALLY)
                        .map(entry -> entry.getKey().getName())
                        .map(Utils::removeColors)
                        .collect(Collectors.toSet())
                )
                .orElse(Collections.emptySet())
        );
        this.manager.getCommandCompletions().registerAsyncCompletion("enemies", c -> getTeamStorageUtil().findTeamByMember(c.getPlayer().getUniqueId())
                .map(team -> team.getRelations(this).entrySet().stream()
                        .filter(teamRelationEntry -> teamRelationEntry.getValue() == Team.Relation.ENEMY)
                        .map(entry -> entry.getKey().getName())
                        .map(Utils::removeColors)
                        .collect(Collectors.toSet())
                )
                .orElse(Collections.emptySet())
        );
        this.manager.getCommandCompletions().registerAsyncCompletion("teamChests", c -> getTeamStorageUtil().findTeamByMember(c.getPlayer().getUniqueId())
                .map(team -> team.getEnderChests().keySet().stream()
                        .map(String::valueOf)
                        .collect(Collectors.toSet()))
                .orElse(Collections.emptySet())
        );
        this.manager.getCommandCompletions().registerAsyncCompletion("teamPermissions", c -> getTeamStorageUtil().findTeamByMember(c.getPlayer().getUniqueId())
                .map(team -> team.getPermissions().stream()
                        .map(String::valueOf)
                        .collect(Collectors.toSet())
                )
                .orElse(Collections.emptySet())
        );
        this.manager.getCommandCompletions().registerAsyncCompletion("permissions", c -> Arrays.stream(Team.Permission.values()).map(String::valueOf).collect(Collectors.toSet())
        );

        // Update banned tags list
        TeamCommand.updateBannedTagsList();

        // Register PlaceHolderAPI hooks
        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI") || isPlaceholderAPIEnabled()) {

            sendConsole("-------------------------------------------");
            sendConsole("&bCoreTeams: &3PlaceholderAPI found!");

            initialize("placeholderapi", (plugin) -> new PapiExpansion(this).register());

            sendConsole("&bCoreTeams: &3External placeholders enabled!");
            sendConsole("-------------------------------------------");
        } else {
            sendConsole("-------------------------------------------");
            sendConsole("&bCoreTeams: &cPlaceholderAPI not found!");
            sendConsole("&bCoreTeams: &cExternal placeholders disabled!");
            sendConsole("-------------------------------------------");
        }

        // Register FloodgateApi hooks
        if (getServer().getPluginManager().isPluginEnabled("floodgate") && getSettings().isFloodgateHook()) {

            sendConsole("-------------------------------------------");
            sendConsole("&bCoreTeams: &3FloodgateApi found!");

            initialize("floodgate", (plugin) -> this.floodgateHook = new FloodgateHook());

            sendConsole("&bCoreTeams: &3Full Bedrock support enabled!");
            sendConsole("-------------------------------------------");
        } else {
            sendConsole("-------------------------------------------");
            sendConsole("&bCoreTeams: &3FloodgateApi not found/feature disabled!");
            sendConsole("&bCoreTeams: &3Bedrock support won't work!");
            sendConsole("-------------------------------------------");
        }

        // The CoreTeams bank uses Vault independently of the legacy fee/economy toggle.
        // Resolve the service on demand so providers registered after startup also work.
        if (getServer().getPluginManager().isPluginEnabled("Vault")) {
            VaultEconomyProvider bankEconomy = VaultEconomyProvider.fromServices(getServer().getServicesManager());
            this.coreBankService.setEconomy(bankEconomy);
            if (!bankEconomy.isAvailable()) {
                log(Level.WARNING, "Vault is enabled, but no active economy provider is registered yet. Team bank transactions will become available when one registers.");
            }
            if (getSettings().getEconomy().isEnable() && bankEconomy.isAvailable()) {
                initialize("economy", (plugin) -> this.economyHook = new VaultHook(this));
            }
        } else {
            log(Level.WARNING, "Vault is not enabled. Team bank deposits and withdrawals require Vault and an economy provider.");
        }

        // Register the API
        UltimateTeamsAPI.register(this);

        // Start auto invite clear task
        if (getSettings().getGeneral().isRunAutoInviteWipeTask()) {
            runSyncRepeating(() -> {
                teamInviteUtil.emptyInviteList();
                if (getSettings().getGeneral().isRunAutoInviteWipeTaskLog()){
                    Bukkit.getConsoleSender().sendMessage(MineDown.parse(getMessages().getGeneral().getInviteWipeComplete()));
                }
            }, 12000);
        }

        // The fork deliberately does not report installations to UltimateTeams' upstream bStats project.

        // Check for updates
        if (getSettings().getPluginUpdateNotifications().isEnabled()) {
            updateChecker.checkForUpdates();
        }

        // Plugin enabled message
        sendConsole("-------------------------------------------");
        sendConsole("&bCoreTeams: &3UltimateTeams fork by BMS; upstream author: &b&lxF3d3");
        sendConsole("&bCoreTeams: &3Contributors: &b&ldei0 (TeamEnderChest)");
        sendConsole("&bCoreTeams: &3Version: &d&l" + pluginVersion);
        sendConsole("&bCoreTeams: &aSuccessfully enabled!");
        sendConsole("-------------------------------------------");
    }

    @Override
    public void onDisable() {
        // Plugin shutdown logic
        sendConsole("-------------------------------------------");
        sendConsole("&bCoreTeams: &3Upstream author: &b&lxF3d3");
        sendConsole("&bCoreTeams: &3Contributors: &b&ldei0 (TeamEnderChest)");

        // Shutdown backup manager
        if (backupManager != null) {
            backupManager.shutdown();
        }

        // Cancel plugin tasks and close the database connection
        getScheduler().cancelAllTasks();
        database.close();

        // Final plugin shutdown message
        sendConsole("&bCoreTeams: &3Plugin Version: &d&l" + pluginVersion);
        sendConsole("&bCoreTeams: &3Has been shutdown successfully");
        sendConsole("&bCoreTeams: &3Goodbye!");
        sendConsole("-------------------------------------------");
    }

    YamlConfigurationProperties.Builder<?> YAML_CONFIGURATION_PROPERTIES = YamlConfigurationProperties.newBuilder()
            .charset(StandardCharsets.UTF_8)
            .setNameFormatter(NameFormatters.LOWER_UNDERSCORE);

    private void initialize(@NotNull String name, @NotNull ThrowingConsumer<UltimateTeams> runner) {
        log(Level.INFO, "Initializing " + name + "...");
        try {
            runner.accept(this);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to initialize " + name, e);
        }
        log(Level.INFO, "Successfully initialized " + name);
    }

    /**
     * Configs written before the CoreTeams rename list the old UltimateTeams table names; point them at the
     * new names (the database classes rename the tables themselves on startup).
     */
    private void renameLegacyTableNames(@NotNull Path configFile) {
        if (!Files.exists(configFile)) {
            return;
        }

        try {
            final String original = Files.readString(configFile);
            String updated = original;
            for (Database.Table table : Database.Table.values()) {
                updated = updated.replaceAll("\\b" + table.getLegacyName() + "\\b", table.getDefaultName());
            }
            if (!updated.equals(original)) {
                Files.writeString(configFile, updated);
                log(Level.INFO, "Updated database table names in config.yml to the CoreTeams names");
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to update table names in config.yml", e);
        }
    }

     /**
     * Reloads the {@link Settings} from its config file
     *
     */
    public void loadConfigs() {
        renameLegacyTableNames(getDataFolder().toPath().resolve("config.yml"));

        // Load settings
        setSettings(YamlConfigurations.update(
                getDataFolder().toPath().resolve("config.yml"),
                Settings.class,
                YAML_CONFIGURATION_PROPERTIES.header(Settings.CONFIG_HEADER).build()
        ));

        // Load Gui File
        setTeamsGui(YamlConfigurations.update(
                getDataFolder().toPath().resolve("teamgui.yml"),
                TeamsGui.class,
                YAML_CONFIGURATION_PROPERTIES.header(TeamsGui.GUI_HEADER).build()
        ));

        // Load messages
        setMessages(YamlConfigurations.update(
                getDataFolder().toPath().resolve("messages.yml"),
                Messages.class,
                YAML_CONFIGURATION_PROPERTIES.header(Messages.MESSAGES_HEADER).build()
        ));

        if (coreConfig == null) coreConfig = new CoreConfigManager(this);
        coreConfig.load();
    }

    /** Called from the existing async team loader after legacy JSON teams are available. */
    public void initializeCoreData(@NotNull Collection<Team> teams) {
        try {
            coreRepository.migrate(teams, coreConfig.defaultLevel());
            eligibilityService.initialize(teams);
            for (Team team : teams) {
                var progress = coreRepository.progress(team.getId());
                var configuredLevel = coreConfig.level(progress.prestige());
                coreRepository.grandfatherIfOverCapacity(team.getId(), configuredLevel.reward().bankCapacity());
                coreRepository.grandfatherMemberLimit(team.getId(), team.getMembers().size(), configuredLevel.reward().memberLimit());
                progress = coreRepository.progress(team.getId());
                prestigeService.prime(progress);
                team.setBalance(progress.bankBalance().doubleValue());
                storageAuditService.applyTier(team);
                database.updateTeam(team);
            }
            prestigeService.recoverAmbiguousRewards();
            leaderboardService.refresh();
        } catch (SQLException ex) {
            throw new IllegalStateException("CoreTeams migration/initialization failed", ex);
        }

        if (coreConfig.cleanupEnabled()) {
            long periodTicks = coreConfig.cleanupIntervalHours() * 60L * 60L * 20L;
            runSyncRepeating(() -> runAsync(task -> {
                long now = System.currentTimeMillis();
                try {
                    coreRepository.cleanup(now - Duration.ofDays(coreConfig.normalRetentionDays()).toMillis(),
                            now - Duration.ofDays(coreConfig.criticalRetentionDays()).toMillis(), coreConfig.cleanupBatchSize());
                } catch (SQLException ex) {
                    log(Level.WARNING, "CoreTeams audit retention cleanup failed", ex);
                }
            }), periodTicks);
        }
        if (coreConfig.objectiveEvaluationEnabled()) {
            long periodTicks = coreConfig.objectiveEvaluationMinutes() * 60L * 20L;
            runSync(task -> objectiveService.evaluateAutomaticObjectives());
            runSyncRepeating(() -> objectiveService.evaluateAutomaticObjectives(), periodTicks);
        }
    }

    private boolean isPlaceholderAPIEnabled() {
        try {
            Class.forName("me.clip.placeholderapi.PlaceholderAPIPlugin");

            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    public void registerMetrics(int metricsId) {
        try {
            final Metrics metrics = new Metrics(this, metricsId);

            metrics.addCustomChart(new SimplePie("database_type", () -> getSettings().getDatabase().getType().getDisplayName()));
            metrics.addCustomChart(new SimplePie("huskhomes_hook", () -> Boolean.toString(getSettings().isUseHuskhomes())));
            metrics.addCustomChart(new SimplePie("floodgate_hook", () -> Boolean.toString(getSettings().isFloodgateHook())));
            metrics.addCustomChart(new SimplePie("economy", () -> Boolean.toString(getSettings().getEconomy().isEnable())));

            metrics.addCustomChart(new SimplePie("cross_server", () -> Boolean.toString(getSettings().getCrossServer().isEnable())));
            if (getSettings().getCrossServer().isEnable()) {
                metrics.addCustomChart(new SimplePie("broker_type", () -> getSettings().getCrossServer().getBroker().name().toLowerCase()));
            }

        } catch (Exception e) {
            log(Level.WARNING, "Failed to register bStats metrics", e);
        }
    }

    public void initializePluginChannels() {
        getServer().getMessenger().registerIncomingPluginChannel(this, PluginMessageBroker.BUNGEE_CHANNEL_ID, this);
        getServer().getMessenger().registerOutgoingPluginChannel(this, PluginMessageBroker.BUNGEE_CHANNEL_ID);
    }

    @Override
    public void onPluginMessageReceived(@NotNull String channel, @NotNull Player player, @NotNull byte[] message) {
        if (broker != null && broker instanceof PluginMessageBroker pluginMessenger
                && getSettings().getCrossServer().getBroker() == Broker.Type.PLUGIN_MESSAGE) {
            pluginMessenger.onReceive(channel, player, message);
        }
    }

    public void log(@NotNull Level level, @NotNull String message, @Nullable Throwable... throwable) {
        if (throwable != null && throwable.length > 0) {
            getLogger().log(level, message, throwable[0]);
            return;
        }
        getLogger().log(level, message);
    }

    @NotNull
    public Optional<Broker> getMessageBroker() {
        return Optional.ofNullable(broker);
    }

    @NotNull
    public Version getPluginVersion() {
        return Version.fromString(getDescription().getVersion());
    }

    public void sendConsole(String text) {
        Bukkit.getConsoleSender().sendMessage(Utils.Color(text));
    }

    public static UltimateTeams getPlugin() {
        return instance;
    }

    @NotNull
    public TeamsStorage getTeamStorageUtil() {
        return teamsStorage;
    }

    @NotNull
    public UsersStorage getUsersStorageUtil() {
        return usersStorage;
    }

    @NotNull
    public TeamInviteUtil getTeamInviteUtil() {
        return teamInviteUtil;
    }

    public FloodgateApi getFloodgateApi() {
        return floodgateHook.getHook();
    }

    @Override
    @NotNull
    public PlatformScheduler getScheduler() {
        return foliaLib.getScheduler();
    }

    public String replacePlaceholders(OfflinePlayer player, String text) {
        if (text == null) return "";

        if (isPlaceholderAPIEnabled()) {

            return PlaceholderAPI.setPlaceholders(player, text);
        } else {

            return text;
        }
    }

    public List<String> replacePlaceholders(OfflinePlayer player, List<String> text) {
        if (text == null) return Collections.emptyList();

        if (isPlaceholderAPIEnabled()) {

            return text.stream().map(line -> PlaceholderAPI.setPlaceholders(player, line)).collect(Collectors.toList());
        } else {

            return text;
        }
    }
}

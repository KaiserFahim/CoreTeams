/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams;

import de.exlll.configlib.NameFormatters;
import de.exlll.configlib.YamlConfigurationProperties;
import de.exlll.configlib.YamlConfigurations;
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
import dev.xf3d3.ultimateteams.core.admin.AdminConfirmationService;
import dev.xf3d3.ultimateteams.core.admin.CoreAdminService;
import dev.xf3d3.ultimateteams.core.audit.AlertService;
import dev.xf3d3.ultimateteams.core.audit.AuditService;
import dev.xf3d3.ultimateteams.core.audit.CoreAuditListener;
import dev.xf3d3.ultimateteams.core.audit.IntegrityService;
import dev.xf3d3.ultimateteams.core.bank.TeamBankService;
import dev.xf3d3.ultimateteams.core.config.CoreConfigManager;
import dev.xf3d3.ultimateteams.core.economy.VaultEconomyProvider;
import dev.xf3d3.ultimateteams.core.gui.CoreGuiService;
import dev.xf3d3.ultimateteams.core.migration.LegacyDataMigrator;
import dev.xf3d3.ultimateteams.core.model.CoreModels;
import dev.xf3d3.ultimateteams.core.prestige.PrestigeService;
import dev.xf3d3.ultimateteams.core.progression.EligibilityService;
import dev.xf3d3.ultimateteams.core.progression.LeaderboardService;
import dev.xf3d3.ultimateteams.core.progression.ObjectiveService;
import dev.xf3d3.ultimateteams.core.progression.SeasonService;
import dev.xf3d3.ultimateteams.core.progression.TeamPointsService;
import dev.xf3d3.ultimateteams.core.repository.CoreRepository;
import dev.xf3d3.ultimateteams.core.storage.TeamStorageAuditService;
import dev.xf3d3.ultimateteams.core.util.TeamOperationCoordinator;
import dev.xf3d3.ultimateteams.database.Database;
import dev.xf3d3.ultimateteams.database.H2Database;
import dev.xf3d3.ultimateteams.database.MySqlDatabase;
import dev.xf3d3.ultimateteams.database.PostgreSqlDatabase;
import dev.xf3d3.ultimateteams.database.SQLiteDatabase;
import dev.xf3d3.ultimateteams.hooks.ApolloHook;
import dev.xf3d3.ultimateteams.hooks.FloodgateHook;
import dev.xf3d3.ultimateteams.hooks.HuskHomesHook;
import dev.xf3d3.ultimateteams.hooks.LuckPermsHook;
import dev.xf3d3.ultimateteams.hooks.PapiExpansion;
import dev.xf3d3.ultimateteams.hooks.VaultHook;
import dev.xf3d3.ultimateteams.libraries.aikar.commands.PaperCommandManager;
import dev.xf3d3.ultimateteams.libraries.bstats.bukkit.Metrics;
import dev.xf3d3.ultimateteams.libraries.bstats.charts.SimplePie;
import dev.xf3d3.ultimateteams.libraries.folialib.FoliaLib;
import dev.xf3d3.ultimateteams.libraries.folialib.impl.PlatformScheduler;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.Nullable;
import dev.xf3d3.ultimateteams.libraries.minedown.adventure.MineDown;
import dev.xf3d3.ultimateteams.libraries.william278.desertwell.util.ThrowingConsumer;
import dev.xf3d3.ultimateteams.libraries.william278.desertwell.util.Version;
import dev.xf3d3.ultimateteams.listeners.LegacyChatPrivacyListener;
import dev.xf3d3.ultimateteams.listeners.PlayerChatEvent;
import dev.xf3d3.ultimateteams.listeners.PlayerConnectEvent;
import dev.xf3d3.ultimateteams.listeners.PlayerDamageEvent;
import dev.xf3d3.ultimateteams.listeners.PlayerDisconnectEvent;
import dev.xf3d3.ultimateteams.listeners.PlayerTeleportHelper;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.models.User;
import dev.xf3d3.ultimateteams.network.Broker;
import dev.xf3d3.ultimateteams.network.PluginMessageBroker;
import dev.xf3d3.ultimateteams.network.RedisBroker;
import dev.xf3d3.ultimateteams.utils.EnderChestBackupManager;
import dev.xf3d3.ultimateteams.utils.TaskRunner;
import dev.xf3d3.ultimateteams.utils.TeamInviteUtil;
import dev.xf3d3.ultimateteams.utils.TeamsStorage;
import dev.xf3d3.ultimateteams.utils.UpdateCheck;
import dev.xf3d3.ultimateteams.utils.UsersStorage;
import dev.xf3d3.ultimateteams.utils.Utils;
import dev.xf3d3.ultimateteams.utils.gson.GsonUtils;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Duration;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Level;
import java.util.stream.Collectors;
import lombok.Generated;
import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.geysermc.floodgate.api.FloodgateApi;

public final class UltimateTeams
extends JavaPlugin
implements TaskRunner,
GsonUtils,
PluginMessageListener {
    private static UltimateTeams instance;
    public boolean loaded = false;
    private static final int METRICS_ID = 18842;
    private final PluginDescriptionFile pluginInfo = this.getDescription();
    private final String pluginVersion = this.pluginInfo.getVersion();
    private Database database;
    @Nullable
    private Broker broker;
    private FoliaLib foliaLib;
    private PaperCommandManager manager;
    private TeamsStorage teamsStorage;
    private UsersStorage usersStorage;
    private TeamInviteUtil teamInviteUtil;
    private FloodgateHook floodgateHook;
    private UpdateCheck updateChecker;
    private Settings settings;
    private TeamsGui teamsGui;
    private Messages messages;
    private HuskHomesHook huskHomesHook;
    private Utils utils;
    private EnderChestBackupManager backupManager;
    private TeamEnderChestSubCommand teamEnderChestSubCommand;
    private TeamAdminEnderChestSubCommand teamAdminEnderChestSubCommand;
    @Nullable
    private VaultHook economyHook;
    private CoreConfigManager coreConfig;
    private CoreRepository coreRepository;
    private AuditService auditService;
    private PrestigeService prestigeService;
    private TeamBankService coreBankService;
    private TeamPointsService pointsService;
    private ObjectiveService objectiveService;
    private LeaderboardService leaderboardService;
    private SeasonService seasonService;
    private EligibilityService eligibilityService;
    private TeamStorageAuditService storageAuditService;
    private IntegrityService integrityService;
    private CoreGuiService coreGuiService;
    private CoreAdminService coreAdminService;
    private AdminConfirmationService adminConfirmationService;
    private AlertService alertService;
    YamlConfigurationProperties.Builder<?> YAML_CONFIGURATION_PROPERTIES = (YamlConfigurationProperties.Builder)((YamlConfigurationProperties.Builder)YamlConfigurationProperties.newBuilder().charset(StandardCharsets.UTF_8)).setNameFormatter(NameFormatters.LOWER_UNDERSCORE);

    public void onLoad() {
        instance = this;
    }

    public void onEnable() {
        LegacyDataMigrator.prepare(this);
        this.foliaLib = new FoliaLib((Plugin)this);
        this.manager = new PaperCommandManager((Plugin)this);
        this.teamsStorage = new TeamsStorage(this);
        this.usersStorage = new UsersStorage(this);
        this.teamInviteUtil = new TeamInviteUtil(this);
        this.utils = new Utils(this);
        this.updateChecker = new UpdateCheck(this);
        this.initialize("plugin config & locale files", plugin -> this.loadConfigs());
        this.initialize(this.getSettings().getDatabase().getType().getDisplayName() + " database connection", plugin -> {
            this.database = switch (this.getSettings().getDatabase().getType()) {
                default -> throw new MatchException(null, null);
                case Database.Type.MYSQL, Database.Type.MARIADB -> new MySqlDatabase(this);
                case Database.Type.SQLITE -> new SQLiteDatabase(this);
                case Database.Type.H2 -> new H2Database(this);
                case Database.Type.POSTGRESQL -> new PostgreSqlDatabase(this);
            };
            this.database.initialize();
        });
        this.initialize("CoreTeams services", plugin -> {
            this.coreRepository = new CoreRepository(this);
            this.auditService = new AuditService(this, this.coreRepository);
            TeamOperationCoordinator coordinator = new TeamOperationCoordinator();
            this.prestigeService = new PrestigeService(this, this.coreRepository);
            this.coreBankService = new TeamBankService(this, this.coreRepository, coordinator);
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
        if (this.getSettings().getCrossServer().isEnable()) {
            this.initialize(this.getSettings().getCrossServer().getBroker().getDisplayName() + " broker", plugin -> {
                this.broker = switch (this.getSettings().getCrossServer().getBroker()) {
                    default -> throw new MatchException(null, null);
                    case Broker.Type.PLUGIN_MESSAGE -> new PluginMessageBroker(this);
                    case Broker.Type.REDIS -> new RedisBroker(this);
                };
                this.broker.initialize();
            });
        }
        this.teamEnderChestSubCommand = new TeamEnderChestSubCommand(this);
        this.teamAdminEnderChestSubCommand = new TeamAdminEnderChestSubCommand(this, this.teamEnderChestSubCommand);
        this.initialize("commands", plugin -> {
            this.manager.enableUnstableAPI("help");
            this.manager.getCommandReplacements().addReplacement("main-command", this.settings.getMainCommand());
            this.manager.registerCommand(new TeamCommand(this));
            this.manager.registerCommand(new TeamChatSpyCommand(this));
            this.manager.registerCommand(new TeamChatCommand(this));
            this.manager.registerCommand(new TeamAllyChatCommand(this));
            this.manager.registerCommand(new TeamAdmin(this));
            this.manager.registerCommand(new TeamInvites(this));
        });
        this.initialize("events", plugin -> {
            this.getServer().getPluginManager().registerEvents((Listener)new PlayerConnectEvent(this), (Plugin)this);
            this.getServer().getPluginManager().registerEvents((Listener)new PlayerDisconnectEvent(this), (Plugin)this);
            this.getServer().getPluginManager().registerEvents((Listener)new PlayerDamageEvent(this), (Plugin)this);
            this.getServer().getPluginManager().registerEvents((Listener)new LegacyChatPrivacyListener(this.usersStorage.getChatPlayers()), (Plugin)this);
            this.getServer().getPluginManager().registerEvents((Listener)new PlayerChatEvent(this), (Plugin)this);
            this.getServer().getPluginManager().registerEvents((Listener)this.coreGuiService, (Plugin)this);
            this.getServer().getPluginManager().registerEvents((Listener)this.adminConfirmationService, (Plugin)this);
            this.getServer().getPluginManager().registerEvents((Listener)new CoreAuditListener(this), (Plugin)this);
            this.getServer().getPluginManager().registerEvents((Listener)this.eligibilityService, (Plugin)this);
            if (this.getSettings().getTeam().isCancelTp()) {
                this.getServer().getPluginManager().registerEvents((Listener)new PlayerTeleportHelper(this), (Plugin)this);
            }
        });
        this.initialize("teams", plugin -> this.runAsync(task -> this.teamsStorage.loadTeams()));
        if (this.getSettings().getTeam().getEchest().isEnabled()) {
            this.initialize("ender chest system", plugin -> {
                this.getServer().getPluginManager().registerEvents((Listener)this.teamEnderChestSubCommand, (Plugin)this);
                this.backupManager = new EnderChestBackupManager(this);
            });
        } else {
            this.log(Level.INFO, "Team ender chests system disabled in config", new Throwable[0]);
        }
        if (Bukkit.getPluginManager().getPlugin("HuskHomes") != null && this.getSettings().isUseHuskhomes()) {
            this.initialize("huskhomes", plugin -> {
                this.huskHomesHook = new HuskHomesHook(this);
            });
        }
        if (Bukkit.getPluginManager().getPlugin("LuckPerms") != null && this.getSettings().isLuckpermsHook()) {
            this.initialize("luckperms", plugin -> new LuckPermsHook(this));
        }
        if (this.getSettings().isApolloHook()) {
            this.initialize("apollo", plugin -> new ApolloHook(this));
        }
        this.manager.getCommandCompletions().registerAsyncCompletion("onlineUsers", c -> this.getUsersStorageUtil().getUserList().stream().map(User::getUsername).collect(Collectors.toList()));
        this.manager.getCommandCompletions().registerAsyncCompletion("teams", c -> this.teamsStorage.getTeamsName().stream().map(Utils::removeColors).collect(Collectors.toList()));
        this.manager.getCommandCompletions().registerAsyncCompletion("warps", c -> this.getTeamStorageUtil().findTeamByMember(c.getPlayer().getUniqueId()).map(team -> team.getWarps().keySet()).orElse(Collections.emptySet()));
        this.manager.getCommandCompletions().registerAsyncCompletion("teamPlayers", c -> this.getTeamStorageUtil().findTeamByMember(c.getPlayer().getUniqueId()).map(team -> team.getMembers().keySet().stream().map(uuid -> Bukkit.getOfflinePlayer((UUID)uuid).getName()).collect(Collectors.toSet())).orElse(Collections.emptySet()));
        this.manager.getCommandCompletions().registerAsyncCompletion("allies", c -> this.getTeamStorageUtil().findTeamByMember(c.getPlayer().getUniqueId()).map(team -> team.getRelations(this).entrySet().stream().filter(teamRelationEntry -> teamRelationEntry.getValue() == Team.Relation.ALLY).map(entry -> ((Team)entry.getKey()).getName()).map(Utils::removeColors).collect(Collectors.toSet())).orElse(Collections.emptySet()));
        this.manager.getCommandCompletions().registerAsyncCompletion("enemies", c -> this.getTeamStorageUtil().findTeamByMember(c.getPlayer().getUniqueId()).map(team -> team.getRelations(this).entrySet().stream().filter(teamRelationEntry -> teamRelationEntry.getValue() == Team.Relation.ENEMY).map(entry -> ((Team)entry.getKey()).getName()).map(Utils::removeColors).collect(Collectors.toSet())).orElse(Collections.emptySet()));
        this.manager.getCommandCompletions().registerAsyncCompletion("teamChests", c -> this.getTeamStorageUtil().findTeamByMember(c.getPlayer().getUniqueId()).map(team -> team.getEnderChests().keySet().stream().map(String::valueOf).collect(Collectors.toSet())).orElse(Collections.emptySet()));
        this.manager.getCommandCompletions().registerAsyncCompletion("teamPermissions", c -> this.getTeamStorageUtil().findTeamByMember(c.getPlayer().getUniqueId()).map(team -> team.getPermissions().stream().map(String::valueOf).collect(Collectors.toSet())).orElse(Collections.emptySet()));
        this.manager.getCommandCompletions().registerAsyncCompletion("permissions", c -> Arrays.stream(Team.Permission.values()).map(String::valueOf).collect(Collectors.toSet()));
        TeamCommand.updateBannedTagsList();
        if (this.getServer().getPluginManager().isPluginEnabled("PlaceholderAPI") || this.isPlaceholderAPIEnabled()) {
            this.sendConsole("-------------------------------------------");
            this.sendConsole("&bCoreTeams: &3PlaceholderAPI found!");
            this.initialize("placeholderapi", plugin -> new PapiExpansion(this).register());
            this.sendConsole("&bCoreTeams: &3External placeholders enabled!");
            this.sendConsole("-------------------------------------------");
        } else {
            this.sendConsole("-------------------------------------------");
            this.sendConsole("&bCoreTeams: &cPlaceholderAPI not found!");
            this.sendConsole("&bCoreTeams: &cExternal placeholders disabled!");
            this.sendConsole("-------------------------------------------");
        }
        if (this.getServer().getPluginManager().isPluginEnabled("floodgate") && this.getSettings().isFloodgateHook()) {
            this.sendConsole("-------------------------------------------");
            this.sendConsole("&bCoreTeams: &3FloodgateApi found!");
            this.initialize("floodgate", plugin -> {
                this.floodgateHook = new FloodgateHook();
            });
            this.sendConsole("&bCoreTeams: &3Full Bedrock support enabled!");
            this.sendConsole("-------------------------------------------");
        } else {
            this.sendConsole("-------------------------------------------");
            this.sendConsole("&bCoreTeams: &3FloodgateApi not found/feature disabled!");
            this.sendConsole("&bCoreTeams: &3Bedrock support won't work!");
            this.sendConsole("-------------------------------------------");
        }
        if (this.getServer().getPluginManager().isPluginEnabled("Vault")) {
            VaultEconomyProvider bankEconomy = VaultEconomyProvider.fromServices(this.getServer().getServicesManager());
            this.coreBankService.setEconomy(bankEconomy);
            if (!bankEconomy.isAvailable()) {
                this.log(Level.WARNING, "Vault is enabled, but no active economy provider is registered yet. Team bank transactions will become available when one registers.", new Throwable[0]);
            }
            if (this.getSettings().getEconomy().isEnable() && bankEconomy.isAvailable()) {
                this.initialize("economy", plugin -> {
                    this.economyHook = new VaultHook(this);
                });
            }
        } else {
            this.log(Level.WARNING, "Vault is not enabled. Team bank deposits and withdrawals require Vault and an economy provider.", new Throwable[0]);
        }
        UltimateTeamsAPI.register(this);
        if (this.getSettings().getGeneral().isRunAutoInviteWipeTask()) {
            this.runSyncRepeating(() -> {
                this.teamInviteUtil.emptyInviteList();
                if (this.getSettings().getGeneral().isRunAutoInviteWipeTaskLog()) {
                    Bukkit.getConsoleSender().sendMessage(MineDown.parse(this.getMessages().getGeneral().getInviteWipeComplete(), new String[0]));
                }
            }, 12000L);
        }
        if (this.getSettings().getPluginUpdateNotifications().isEnabled()) {
            this.updateChecker.checkForUpdates();
        }
        this.sendConsole("-------------------------------------------");
        this.sendConsole("&bCoreTeams: &3UltimateTeams fork by BMS; upstream author: &b&lxF3d3");
        this.sendConsole("&bCoreTeams: &3Contributors: &b&ldei0 (TeamEnderChest)");
        this.sendConsole("&bCoreTeams: &3Version: &d&l" + this.pluginVersion);
        this.sendConsole("&bCoreTeams: &aSuccessfully enabled!");
        this.sendConsole("-------------------------------------------");
    }

    public void onDisable() {
        this.sendConsole("-------------------------------------------");
        this.sendConsole("&bCoreTeams: &3Upstream author: &b&lxF3d3");
        this.sendConsole("&bCoreTeams: &3Contributors: &b&ldei0 (TeamEnderChest)");
        if (this.backupManager != null) {
            this.backupManager.shutdown();
        }
        this.getScheduler().cancelAllTasks();
        this.database.close();
        this.sendConsole("&bCoreTeams: &3Plugin Version: &d&l" + this.pluginVersion);
        this.sendConsole("&bCoreTeams: &3Has been shutdown successfully");
        this.sendConsole("&bCoreTeams: &3Goodbye!");
        this.sendConsole("-------------------------------------------");
    }

    private void initialize(@NotNull String name, @NotNull ThrowingConsumer<UltimateTeams> runner) {
        this.log(Level.INFO, "Initializing " + name + "...", new Throwable[0]);
        try {
            runner.accept(this);
        }
        catch (Exception e) {
            throw new IllegalStateException("Failed to initialize " + name, e);
        }
        this.log(Level.INFO, "Successfully initialized " + name, new Throwable[0]);
    }

    private void renameLegacyTableNames(@NotNull Path configFile) {
        if (!Files.exists(configFile, new LinkOption[0])) {
            return;
        }
        try {
            String original;
            String updated = original = Files.readString(configFile);
            for (Database.Table table : Database.Table.values()) {
                updated = updated.replaceAll("\\b" + table.getLegacyName() + "\\b", table.getDefaultName());
            }
            if (!updated.equals(original)) {
                Files.writeString(configFile, (CharSequence)updated, new OpenOption[0]);
                this.log(Level.INFO, "Updated database table names in config.yml to the CoreTeams names", new Throwable[0]);
            }
        }
        catch (IOException e) {
            throw new UncheckedIOException("Failed to update table names in config.yml", e);
        }
    }

    public void loadConfigs() {
        this.renameLegacyTableNames(this.getDataFolder().toPath().resolve("config.yml"));
        this.setSettings(YamlConfigurations.update(this.getDataFolder().toPath().resolve("config.yml"), Settings.class, ((YamlConfigurationProperties.Builder)this.YAML_CONFIGURATION_PROPERTIES.header("\u250f\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2513\n\u2503       CoreTeams Config       \u2503\n\u2503      Developed by xF3d3      \u2503\n\u2523\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u251b\n\u2503\n\u2517\u2578 Information: https://modrinth.com/plugin/ultimate-teams")).build()));
        this.setTeamsGui(YamlConfigurations.update(this.getDataFolder().toPath().resolve("teamgui.yml"), TeamsGui.class, ((YamlConfigurationProperties.Builder)this.YAML_CONFIGURATION_PROPERTIES.header("\u250f\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2513\n\u2503       CoreTeams Config       \u2503\n\u2503      Developed by xF3d3      \u2503\n\u2523\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u251b\n\u2503\n\u2517\u2578 Information: https://modrinth.com/plugin/ultimate-teams")).build()));
        this.setMessages(YamlConfigurations.update(this.getDataFolder().toPath().resolve("messages.yml"), Messages.class, ((YamlConfigurationProperties.Builder)this.YAML_CONFIGURATION_PROPERTIES.header("#~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~#\n#~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~#\n#                                   ----[CoreTeams]----                                         #\n#                                     ----[By xF3d3]----                                            #\n#~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~#\n#                                  ----[Plugin Messages File]----                                   #\n#~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~#\n#~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~#\n\nYou can use MineDown: https://github.com/Phoenix616/MineDown?tab=readme-ov-file#syntax (if a specific message isn't already in MineDown then you need to use the default color codes / hex)\n\nYou can also use Hex colors anywhere in the messages (#ffffffthis message is white)\n\nYou can use \\n anywhere to go to a new line.\n")).build()));
        if (this.coreConfig == null) {
            this.coreConfig = new CoreConfigManager(this);
        }
        this.coreConfig.load();
    }

    public void initializeCoreData(@NotNull Collection<Team> teams) {
        try {
            this.coreRepository.migrate(teams, this.coreConfig.defaultLevel());
            this.eligibilityService.initialize(teams);
            for (Team team : teams) {
                CoreModels.Progress progress = this.coreRepository.progress(team.getId());
                CoreConfigManager.PrestigeLevel configuredLevel = this.coreConfig.level(progress.prestige());
                this.coreRepository.grandfatherIfOverCapacity(team.getId(), configuredLevel.reward().bankCapacity());
                this.coreRepository.grandfatherMemberLimit(team.getId(), team.getMembers().size(), configuredLevel.reward().memberLimit());
                progress = this.coreRepository.progress(team.getId());
                this.prestigeService.prime(progress);
                team.setBalance(progress.bankBalance().doubleValue());
                this.storageAuditService.applyTier(team);
                this.database.updateTeam(team);
            }
            this.prestigeService.recoverAmbiguousRewards();
            this.leaderboardService.refresh();
        }
        catch (SQLException ex) {
            throw new IllegalStateException("CoreTeams migration/initialization failed", ex);
        }
        if (this.coreConfig.cleanupEnabled()) {
            long periodTicks = (long)this.coreConfig.cleanupIntervalHours() * 60L * 60L * 20L;
            this.runSyncRepeating(() -> this.runAsync(task -> {
                long now = System.currentTimeMillis();
                try {
                    this.coreRepository.cleanup(now - Duration.ofDays(this.coreConfig.normalRetentionDays()).toMillis(), now - Duration.ofDays(this.coreConfig.criticalRetentionDays()).toMillis(), this.coreConfig.cleanupBatchSize());
                }
                catch (SQLException ex) {
                    this.log(Level.WARNING, "CoreTeams audit retention cleanup failed", ex);
                }
            }), periodTicks);
        }
        if (this.coreConfig.objectiveEvaluationEnabled()) {
            long periodTicks = (long)this.coreConfig.objectiveEvaluationMinutes() * 60L * 20L;
            this.runSync(task -> this.objectiveService.evaluateAutomaticObjectives());
            this.runSyncRepeating(() -> this.objectiveService.evaluateAutomaticObjectives(), periodTicks);
        }
    }

    private boolean isPlaceholderAPIEnabled() {
        try {
            Class.forName("me.clip.placeholderapi.PlaceholderAPIPlugin");
            return true;
        }
        catch (ClassNotFoundException e) {
            return false;
        }
    }

    public void registerMetrics(int metricsId) {
        try {
            Metrics metrics = new Metrics((Plugin)this, metricsId);
            metrics.addCustomChart(new SimplePie("database_type", () -> this.getSettings().getDatabase().getType().getDisplayName()));
            metrics.addCustomChart(new SimplePie("huskhomes_hook", () -> Boolean.toString(this.getSettings().isUseHuskhomes())));
            metrics.addCustomChart(new SimplePie("floodgate_hook", () -> Boolean.toString(this.getSettings().isFloodgateHook())));
            metrics.addCustomChart(new SimplePie("economy", () -> Boolean.toString(this.getSettings().getEconomy().isEnable())));
            metrics.addCustomChart(new SimplePie("cross_server", () -> Boolean.toString(this.getSettings().getCrossServer().isEnable())));
            if (this.getSettings().getCrossServer().isEnable()) {
                metrics.addCustomChart(new SimplePie("broker_type", () -> this.getSettings().getCrossServer().getBroker().name().toLowerCase()));
            }
        }
        catch (Exception e) {
            this.log(Level.WARNING, "Failed to register bStats metrics", e);
        }
    }

    public void initializePluginChannels() {
        this.getServer().getMessenger().registerIncomingPluginChannel((Plugin)this, "BungeeCord", (PluginMessageListener)this);
        this.getServer().getMessenger().registerOutgoingPluginChannel((Plugin)this, "BungeeCord");
    }

    public void onPluginMessageReceived(@NotNull String channel, @NotNull Player player, @NotNull byte[] message) {
        Broker broker;
        if (this.broker != null && (broker = this.broker) instanceof PluginMessageBroker) {
            PluginMessageBroker pluginMessenger = (PluginMessageBroker)broker;
            if (this.getSettings().getCrossServer().getBroker() == Broker.Type.PLUGIN_MESSAGE) {
                pluginMessenger.onReceive(channel, player, message);
            }
        }
    }

    public void log(@NotNull Level level, @NotNull String message, Throwable ... throwable) {
        if (throwable != null && throwable.length > 0) {
            this.getLogger().log(level, message, throwable[0]);
            return;
        }
        this.getLogger().log(level, message);
    }

    @NotNull
    public Optional<Broker> getMessageBroker() {
        return Optional.ofNullable(this.broker);
    }

    @NotNull
    public Version getPluginVersion() {
        return Version.fromString(this.getDescription().getVersion());
    }

    public void sendConsole(String text) {
        Bukkit.getConsoleSender().sendMessage(Utils.Color(text));
    }

    public static UltimateTeams getPlugin() {
        return instance;
    }

    @NotNull
    public TeamsStorage getTeamStorageUtil() {
        return this.teamsStorage;
    }

    @NotNull
    public UsersStorage getUsersStorageUtil() {
        return this.usersStorage;
    }

    @NotNull
    public TeamInviteUtil getTeamInviteUtil() {
        return this.teamInviteUtil;
    }

    public FloodgateApi getFloodgateApi() {
        return this.floodgateHook.getHook();
    }

    @Override
    @NotNull
    public PlatformScheduler getScheduler() {
        return this.foliaLib.getScheduler();
    }

    public String replacePlaceholders(OfflinePlayer player, String text) {
        if (text == null) {
            return "";
        }
        if (this.isPlaceholderAPIEnabled()) {
            return PlaceholderAPI.setPlaceholders((OfflinePlayer)player, (String)text);
        }
        return text;
    }

    public List<String> replacePlaceholders(OfflinePlayer player, List<String> text) {
        if (text == null) {
            return Collections.emptyList();
        }
        if (this.isPlaceholderAPIEnabled()) {
            return text.stream().map(line -> PlaceholderAPI.setPlaceholders((OfflinePlayer)player, (String)line)).collect(Collectors.toList());
        }
        return text;
    }

    @Generated
    public boolean isLoaded() {
        return this.loaded;
    }

    @Generated
    public void setLoaded(boolean loaded) {
        this.loaded = loaded;
    }

    @Generated
    public Database getDatabase() {
        return this.database;
    }

    @Generated
    public Settings getSettings() {
        return this.settings;
    }

    @Generated
    public void setSettings(Settings settings) {
        this.settings = settings;
    }

    @Generated
    public TeamsGui getTeamsGui() {
        return this.teamsGui;
    }

    @Generated
    public void setTeamsGui(TeamsGui teamsGui) {
        this.teamsGui = teamsGui;
    }

    @Generated
    public Messages getMessages() {
        return this.messages;
    }

    @Generated
    public void setMessages(Messages messages) {
        this.messages = messages;
    }

    @Generated
    public HuskHomesHook getHuskHomesHook() {
        return this.huskHomesHook;
    }

    @Generated
    public Utils getUtils() {
        return this.utils;
    }

    @Generated
    public EnderChestBackupManager getBackupManager() {
        return this.backupManager;
    }

    @Generated
    public TeamEnderChestSubCommand getTeamEnderChestSubCommand() {
        return this.teamEnderChestSubCommand;
    }

    @Generated
    public TeamAdminEnderChestSubCommand getTeamAdminEnderChestSubCommand() {
        return this.teamAdminEnderChestSubCommand;
    }

    @Nullable
    @Generated
    public VaultHook getEconomyHook() {
        return this.economyHook;
    }

    @Generated
    public CoreConfigManager getCoreConfig() {
        return this.coreConfig;
    }

    @Generated
    public CoreRepository getCoreRepository() {
        return this.coreRepository;
    }

    @Generated
    public AuditService getAuditService() {
        return this.auditService;
    }

    @Generated
    public PrestigeService getPrestigeService() {
        return this.prestigeService;
    }

    @Generated
    public TeamBankService getCoreBankService() {
        return this.coreBankService;
    }

    @Generated
    public TeamPointsService getPointsService() {
        return this.pointsService;
    }

    @Generated
    public ObjectiveService getObjectiveService() {
        return this.objectiveService;
    }

    @Generated
    public LeaderboardService getLeaderboardService() {
        return this.leaderboardService;
    }

    @Generated
    public SeasonService getSeasonService() {
        return this.seasonService;
    }

    @Generated
    public EligibilityService getEligibilityService() {
        return this.eligibilityService;
    }

    @Generated
    public TeamStorageAuditService getStorageAuditService() {
        return this.storageAuditService;
    }

    @Generated
    public IntegrityService getIntegrityService() {
        return this.integrityService;
    }

    @Generated
    public CoreGuiService getCoreGuiService() {
        return this.coreGuiService;
    }

    @Generated
    public CoreAdminService getCoreAdminService() {
        return this.coreAdminService;
    }

    @Generated
    public AdminConfirmationService getAdminConfirmationService() {
        return this.adminConfirmationService;
    }

    @Generated
    public AlertService getAlertService() {
        return this.alertService;
    }
}


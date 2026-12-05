/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.config;

import de.exlll.configlib.Comment;
import de.exlll.configlib.Configuration;
import dev.xf3d3.ultimateteams.database.Database;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.network.Broker;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import lombok.Generated;

@Configuration
public class Settings {
    public static final String CONFIG_HEADER = "\u250f\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2513\n\u2503       CoreTeams Config       \u2503\n\u2503      Developed by xF3d3      \u2503\n\u2523\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u251b\n\u2503\n\u2517\u2578 Information: https://modrinth.com/plugin/ultimate-teams";
    @Comment(value={"The plugin main command (changes require a server restart)"})
    private String mainCommand = "team";
    @Comment(value={"Hook into luckperms to create contexts (e.g. is-in-team) [Default value: false]. Needs LuckPerms"})
    private boolean luckpermsHook = false;
    @Comment(value={"use HuskHomes to teleport players instead of built-in teleport handler [Default value: false]"})
    private boolean useHuskhomes = false;
    @Comment(value={"Hook into floodgate to handle bedrock players properly [Default value: false]. Needs FloodGate"})
    private boolean floodgateHook = false;
    @Comment(value={"Enable the Apollo Team View integration for Lunar Client players. Teammates will appear as markers on the minimap and direction HUD. [Default value: true]"})
    private boolean apolloHook = true;
    @Comment(value={"GUI Settings"})
    private GuiSettings gui = new GuiSettings();
    @Comment(value={"Database Settings"})
    private DatabaseSettings database = new DatabaseSettings();
    @Comment(value={"Cross-Server Settings"})
    private CrossServerSettings crossServer = new CrossServerSettings();
    @Comment(value={"Placeholder Settings"})
    private PlaceholderSettings placeholder = new PlaceholderSettings();
    @Comment(value={"Team Settings"})
    private TeamSettings team = new TeamSettings();
    @Comment(value={"Chat Spy Settings"})
    private GlobalChatSettings chat = new GlobalChatSettings();
    @Comment(value={"Economy Settings"})
    private EconomySettings economy = new EconomySettings();
    @Comment(value={"Update Checker Notifications"})
    private PluginUpdateNotifications pluginUpdateNotifications = new PluginUpdateNotifications();
    @Comment(value={"General Settings"})
    private GeneralSettings general = new GeneralSettings();

    @Generated
    public String getMainCommand() {
        return this.mainCommand;
    }

    @Generated
    public boolean isLuckpermsHook() {
        return this.luckpermsHook;
    }

    @Generated
    public boolean isUseHuskhomes() {
        return this.useHuskhomes;
    }

    @Generated
    public boolean isFloodgateHook() {
        return this.floodgateHook;
    }

    @Generated
    public boolean isApolloHook() {
        return this.apolloHook;
    }

    @Generated
    public GuiSettings getGui() {
        return this.gui;
    }

    @Generated
    public DatabaseSettings getDatabase() {
        return this.database;
    }

    @Generated
    public CrossServerSettings getCrossServer() {
        return this.crossServer;
    }

    @Generated
    public PlaceholderSettings getPlaceholder() {
        return this.placeholder;
    }

    @Generated
    public TeamSettings getTeam() {
        return this.team;
    }

    @Generated
    public GlobalChatSettings getChat() {
        return this.chat;
    }

    @Generated
    public EconomySettings getEconomy() {
        return this.economy;
    }

    @Generated
    public PluginUpdateNotifications getPluginUpdateNotifications() {
        return this.pluginUpdateNotifications;
    }

    @Generated
    public GeneralSettings getGeneral() {
        return this.general;
    }

    @Generated
    private Settings() {
    }

    @Configuration
    public static class GuiSettings {
        @Comment(value={"Do you want to use the GUI system? [Default value: true]"})
        private boolean enable = true;
        @Comment(value={"Should the plugin open the team list GUI instead of sending a chat message when /team list is used? [Default value: false]"})
        private boolean useGuiForTeamList = false;
        @Comment(value={"Determines how teams are sorted in the team list GUI. [Default: true]", "true  = Sort by most members first, then by owner online status.", "false = Sort by online owners first, then by most members."})
        private boolean sortByMostPlayers = true;

        @Generated
        public boolean isEnable() {
            return this.enable;
        }

        @Generated
        public boolean isUseGuiForTeamList() {
            return this.useGuiForTeamList;
        }

        @Generated
        public boolean isSortByMostPlayers() {
            return this.sortByMostPlayers;
        }

        @Generated
        private GuiSettings() {
        }
    }

    @Configuration
    public static class DatabaseSettings {
        @Comment(value={"Type of database to use (SQLITE, H2, MYSQL, MARIADB, or POSTGRESQL). MARIADB is preferred over MYSQL. H2 is preferred over SQLITE"})
        private Database.Type type = Database.Type.SQLITE;
        private MysqlSettings mysql = new MysqlSettings();
        @Comment(value={"Names of tables to use on your database. Don't modify this unless you know what you're doing!"})
        private Map<String, String> tableNames = Map.of(Database.Table.TEAM_DATA.name().toLowerCase(Locale.ENGLISH), Database.Table.TEAM_DATA.getDefaultName(), Database.Table.USER_DATA.name().toLowerCase(Locale.ENGLISH), Database.Table.USER_DATA.getDefaultName());

        @NotNull
        public String getTableName(@NotNull Database.Table table) {
            return Optional.ofNullable(this.tableNames.get(table.name().toLowerCase(Locale.ENGLISH))).orElse(table.getDefaultName());
        }

        @Generated
        public Database.Type getType() {
            return this.type;
        }

        @Generated
        public MysqlSettings getMysql() {
            return this.mysql;
        }

        @Generated
        private DatabaseSettings() {
        }

        @Configuration
        public static class MysqlSettings {
            @Comment(value={"Specify credentials here if you are using MYSQL, MARIADB or POSTGRESQL as database type"})
            private Credentials credentials = new Credentials();
            @Comment(value={"MYSQL / MARIADB / POSTGRESQL database connection pool properties. Don't modify this unless you know what you're doing!"})
            private ConnectionPool connectionPool = new ConnectionPool();

            @Generated
            public Credentials getCredentials() {
                return this.credentials;
            }

            @Generated
            public ConnectionPool getConnectionPool() {
                return this.connectionPool;
            }

            @Generated
            private MysqlSettings() {
            }

            @Configuration
            public static class Credentials {
                private String host = "localhost";
                private int port = 3306;
                private String database = "ultimate_teams";
                private String username = "root";
                private String password = "pa55w0rd";
                private String parameters = "?autoReconnect=true&useSSL=false&useUnicode=true&characterEncoding=UTF-8";

                @Generated
                public String getHost() {
                    return this.host;
                }

                @Generated
                public int getPort() {
                    return this.port;
                }

                @Generated
                public String getDatabase() {
                    return this.database;
                }

                @Generated
                public String getUsername() {
                    return this.username;
                }

                @Generated
                public String getPassword() {
                    return this.password;
                }

                @Generated
                public String getParameters() {
                    return this.parameters;
                }

                @Generated
                private Credentials() {
                }
            }

            @Configuration
            public static class ConnectionPool {
                private int size = 12;
                private int idle = 12;
                private long lifetime = 1800000L;
                private long keepalive = 30000L;
                private long timeout = 20000L;

                @Generated
                public int getSize() {
                    return this.size;
                }

                @Generated
                public int getIdle() {
                    return this.idle;
                }

                @Generated
                public long getLifetime() {
                    return this.lifetime;
                }

                @Generated
                public long getKeepalive() {
                    return this.keepalive;
                }

                @Generated
                public long getTimeout() {
                    return this.timeout;
                }

                @Generated
                private ConnectionPool() {
                }
            }
        }
    }

    @Configuration
    public static class CrossServerSettings {
        @Comment(value={"Whether enable cross-server mode. You must use MYSQL/MARIADB/POSTGRESQL to use cross-server"})
        private boolean enable = false;
        @Comment(value={"The name of the server as it appears on Bungee/Velocity (case-sensitive)"})
        private String serverName = "Survival";
        @Comment(value={"The cluster ID, for if you're networking multiple separate groups of CoreTeams-enabled servers. Do not change unless you know what you're doing"})
        private String clusterId = "main";
        @Comment(value={"Type of network message broker to ues for data synchronization (PLUGIN_MESSAGE or REDIS). Always use REDIS if possible."})
        private Broker.Type broker = Broker.Type.PLUGIN_MESSAGE;
        @Comment(value={"Settings for if you're using REDIS as your message broker"})
        private RedisSettings redis = new RedisSettings();

        @Generated
        public boolean isEnable() {
            return this.enable;
        }

        @Generated
        public String getServerName() {
            return this.serverName;
        }

        @Generated
        public String getClusterId() {
            return this.clusterId;
        }

        @Generated
        public Broker.Type getBroker() {
            return this.broker;
        }

        @Generated
        public RedisSettings getRedis() {
            return this.redis;
        }

        @Generated
        private CrossServerSettings() {
        }

        @Configuration
        public static class RedisSettings {
            private String host = "localhost";
            private int port = 6379;
            private String password = "";
            private boolean useSsl = false;

            @Generated
            public String getHost() {
                return this.host;
            }

            @Generated
            public int getPort() {
                return this.port;
            }

            @Generated
            public String getPassword() {
                return this.password;
            }

            @Generated
            public boolean isUseSsl() {
                return this.useSsl;
            }

            @Generated
            private RedisSettings() {
            }
        }
    }

    @Configuration
    public static class PlaceholderSettings {
        @Comment(value={"When the placeholder would be blank, the text below will be shown instead (you can use color codes)"})
        private String notInATeam = "Not in a team";

        @Generated
        public String getNotInATeam() {
            return this.notInATeam;
        }

        @Generated
        private PlaceholderSettings() {
        }
    }

    @Configuration
    public static class TeamSettings {
        @Comment(value={"Should the plugin cancel teleports if the player moves or is damaged during the tp delay? [Changes require restart]"})
        private boolean cancelTp = true;
        private NameSettings name = new NameSettings();
        private JoinSettings join = new JoinSettings();
        private LeaveSettings leave = new LeaveSettings();
        private SizeSettings size = new SizeSettings();
        private HomeSettings home = new HomeSettings();
        private PvpSettings pvp = new PvpSettings();
        private WarpSettings warp = new WarpSettings();
        private ChatSettings chat = new ChatSettings();
        private AlliesSettings allies = new AlliesSettings();
        private EnemiesSettings enemies = new EnemiesSettings();
        private PrefixSettings prefix = new PrefixSettings();
        private MotdSettings motd = new MotdSettings();
        private EchestSettings echest = new EchestSettings();

        @Generated
        public boolean isCancelTp() {
            return this.cancelTp;
        }

        @Generated
        public NameSettings getName() {
            return this.name;
        }

        @Generated
        public JoinSettings getJoin() {
            return this.join;
        }

        @Generated
        public LeaveSettings getLeave() {
            return this.leave;
        }

        @Generated
        public SizeSettings getSize() {
            return this.size;
        }

        @Generated
        public HomeSettings getHome() {
            return this.home;
        }

        @Generated
        public PvpSettings getPvp() {
            return this.pvp;
        }

        @Generated
        public WarpSettings getWarp() {
            return this.warp;
        }

        @Generated
        public ChatSettings getChat() {
            return this.chat;
        }

        @Generated
        public AlliesSettings getAllies() {
            return this.allies;
        }

        @Generated
        public EnemiesSettings getEnemies() {
            return this.enemies;
        }

        @Generated
        public PrefixSettings getPrefix() {
            return this.prefix;
        }

        @Generated
        public MotdSettings getMotd() {
            return this.motd;
        }

        @Generated
        public EchestSettings getEchest() {
            return this.echest;
        }

        @Generated
        private TeamSettings() {
        }

        @Configuration
        public static class NameSettings {
            @Comment(value={"Whether to allow color codes (& and #) in the team name"})
            private boolean allowColorCodes = false;
            @Comment(value={"If enabled, players will need the ultimateteams.team.create.usecolors permission to use color codes"})
            private boolean requirePermForColorCodes = false;
            private int minLength = 4;
            private int maxLength = 10;
            private RegexSettings regex = new RegexSettings("[a-zA-Z]+");

            @Generated
            public boolean isAllowColorCodes() {
                return this.allowColorCodes;
            }

            @Generated
            public boolean isRequirePermForColorCodes() {
                return this.requirePermForColorCodes;
            }

            @Generated
            public int getMinLength() {
                return this.minLength;
            }

            @Generated
            public int getMaxLength() {
                return this.maxLength;
            }

            @Generated
            public RegexSettings getRegex() {
                return this.regex;
            }

            @Generated
            private NameSettings() {
            }
        }

        @Configuration
        public static class JoinSettings {
            @Comment(value={"Do you want a message to be sent to team players when a player joins a team? [Default value: true]"})
            private boolean announce = true;

            @Generated
            public boolean isAnnounce() {
                return this.announce;
            }

            @Generated
            private JoinSettings() {
            }
        }

        @Configuration
        public static class LeaveSettings {
            @Comment(value={"Do you want a message to be sent to team players when a player leaves a team? [Default value: true]"})
            private boolean announce = true;

            @Generated
            public boolean isAnnounce() {
                return this.announce;
            }

            @Generated
            private LeaveSettings() {
            }
        }

        @Configuration
        public static class SizeSettings {
            @Comment(value={"Set the default maximum amount of members that can join a players' team. [Default value: 8]"})
            private int defaultMaxTeamSize = 8;
            @Comment(value={"If true, the default members limit will be stacked with permission limit.", "If a player has ultimateteams.max_members.2 and the default limit is 8, he will be able to have 10 members. otherwise only 2."})
            private boolean stackMembers = false;

            @Generated
            public int getDefaultMaxTeamSize() {
                return this.defaultMaxTeamSize;
            }

            @Generated
            public boolean isStackMembers() {
                return this.stackMembers;
            }

            @Generated
            private SizeSettings() {
            }
        }

        @Configuration
        public static class HomeSettings {
            @Comment(value={"Enable the '/team [sethome|home]' system. [Default value: true]"})
            private boolean enabled = true;
            @Comment(value={"Define the delay (cooldown) in seconds before the tp starts.", "This value has no effect if using HuskHomes as teleport handler"})
            private int tpDelay = 3;
            private CooldownSettings coolDown = new CooldownSettings(true, 120);

            @Generated
            public boolean isEnabled() {
                return this.enabled;
            }

            @Generated
            public int getTpDelay() {
                return this.tpDelay;
            }

            @Generated
            public CooldownSettings getCoolDown() {
                return this.coolDown;
            }

            @Generated
            private HomeSettings() {
            }
        }

        @Configuration
        public static class PvpSettings {
            @Comment(value={"Globally enable the team friendly fire system (the friendly fire is disabled by default in new teams). [Default value: true]"})
            private boolean enabled = true;
            @Comment(value={"Enable the ability for a player to bypass the pvp protection using 'ultimateteams.bypass.pvp'. [Default value: true]"})
            private boolean bypassPermission = true;
            @Comment(value={"If this is enabled, new teams will have PvP (friendly fire) enabled by default. [Default value: false]"})
            private boolean defaultAllowPvp = false;

            @Generated
            public boolean isEnabled() {
                return this.enabled;
            }

            @Generated
            public boolean isBypassPermission() {
                return this.bypassPermission;
            }

            @Generated
            public boolean isDefaultAllowPvp() {
                return this.defaultAllowPvp;
            }

            @Generated
            private PvpSettings() {
            }
        }

        @Configuration
        public static class WarpSettings {
            @Comment(value={"Enable the '/team [setwarp|warp]' system. [Default value: true]"})
            private boolean enable = true;
            @Comment(value={"Define the delay (cooldown) in seconds before the tp starts.", "This value has no effect if using HuskHomes as teleport handler"})
            private int tpDelay = 3;
            @Comment(value={"Decide how many warps a team owner can set.", "Can be overwritten by giving a player the ultimateteams.max_warps.<number> permission"})
            private int limit = 2;
            @Comment(value={"If true, the default warp limit will be stacked with permission limit.", "For example: If a player has ultimateteams.max_warps.3 and the default limit is 2, he will be able to set 5 warps."})
            private boolean stackWarps = false;
            private CooldownSettings coolDown = new CooldownSettings(true, 120);

            @Generated
            public boolean isEnable() {
                return this.enable;
            }

            @Generated
            public int getTpDelay() {
                return this.tpDelay;
            }

            @Generated
            public int getLimit() {
                return this.limit;
            }

            @Generated
            public boolean isStackWarps() {
                return this.stackWarps;
            }

            @Generated
            public CooldownSettings getCoolDown() {
                return this.coolDown;
            }

            @Generated
            private WarpSettings() {
            }
        }

        @Configuration
        public static class ChatSettings {
            @Comment(value={"Enable the team chat system. [Default value: true]"})
            private boolean enabled = true;
            @Comment(value={"Below is the prefix for the team chat messages. (you can also use any other PAPI placeholder)"})
            private String prefix = "&6[&3TC&6]&r %TEAM% %PLAYER%:";

            @Generated
            public boolean isEnabled() {
                return this.enabled;
            }

            @Generated
            public String getPrefix() {
                return this.prefix;
            }

            @Generated
            private ChatSettings() {
            }
        }

        @Configuration
        public static class AlliesSettings {
            @Comment(value={"Enable the team ally system. [Default value: true]"})
            private boolean enabled = true;
            @Comment(value={"Set the maximum amount of allied teams that can a team can have. [Default value: 4]"})
            private int maxAllies = 4;
            private ChatSettings chat = new ChatSettings("&6[&eAC&6]&r");

            @Generated
            public boolean isEnabled() {
                return this.enabled;
            }

            @Generated
            public int getMaxAllies() {
                return this.maxAllies;
            }

            @Generated
            public ChatSettings getChat() {
                return this.chat;
            }

            @Generated
            private AlliesSettings() {
            }

            @Configuration
            public static class ChatSettings {
                @Comment(value={"Enable the team ally chat system. [Default value: true]"})
                private boolean enabled = true;
                @Comment(value={"Below is the prefix for the team ally chat messages. (you can also use any other PAPI placeholder)"})
                private String prefix;

                public ChatSettings(String prefix) {
                    this.prefix = prefix;
                }

                @Generated
                public boolean isEnabled() {
                    return this.enabled;
                }

                @Generated
                public String getPrefix() {
                    return this.prefix;
                }

                @Generated
                private ChatSettings() {
                }
            }
        }

        @Configuration
        public static class EnemiesSettings {
            @Comment(value={"Enable the team enemies system. [Default value: true]"})
            private boolean enabled = true;
            @Comment(value={"Set the maximum amount of enemies teams that can a team can have. [Default value: 2"})
            private int maxEnemies = 2;

            @Generated
            public boolean isEnabled() {
                return this.enabled;
            }

            @Generated
            public int getMaxEnemies() {
                return this.maxEnemies;
            }

            @Generated
            private EnemiesSettings() {
            }
        }

        @Configuration
        public static class PrefixSettings {
            @Comment(value={"Whether to allow color codes (& and #) in the teams prefix"})
            private boolean allowColorCodes = true;
            @Comment(value={"If enabled, players need the ultimateteams.team.tag.usecolors permission to use color codes"})
            private boolean requirePermForColorCodes = false;
            @Comment(value={"Set the minimum length of the team prefix. [Default value: 3]"})
            private int minLength = 3;
            @Comment(value={"Set the maximum length of the team prefix. [Default value: 8]"})
            private int maxLength = 8;
            private RegexSettings regex = new RegexSettings("[a-zA-Z]+");
            @Comment(value={"Set below names that are not allowed to be used in prefixes or names. [They are NOT casesensitive]"})
            private List<String> disallowedTags = List.of("Gamers", "Rise", "Up");
            @Comment(value={"Add a space after the team prefix in chat. [Default value: false]."})
            private boolean prefixAddSpaceAfter = false;
            @Comment(value={"Add `[]` characters before and after the team prefix in the chat. [Default value: false]"})
            private boolean prefixAddBrackets = false;
            @Comment(value={"Below is how the above brackets should appear."})
            private String bracketsOpening = "&f[";
            private String bracketsClosing = "&f]";

            @Generated
            public boolean isAllowColorCodes() {
                return this.allowColorCodes;
            }

            @Generated
            public boolean isRequirePermForColorCodes() {
                return this.requirePermForColorCodes;
            }

            @Generated
            public int getMinLength() {
                return this.minLength;
            }

            @Generated
            public int getMaxLength() {
                return this.maxLength;
            }

            @Generated
            public RegexSettings getRegex() {
                return this.regex;
            }

            @Generated
            public List<String> getDisallowedTags() {
                return this.disallowedTags;
            }

            @Generated
            public boolean isPrefixAddSpaceAfter() {
                return this.prefixAddSpaceAfter;
            }

            @Generated
            public boolean isPrefixAddBrackets() {
                return this.prefixAddBrackets;
            }

            @Generated
            public String getBracketsOpening() {
                return this.bracketsOpening;
            }

            @Generated
            public String getBracketsClosing() {
                return this.bracketsClosing;
            }

            @Generated
            private PrefixSettings() {
            }
        }

        @Configuration
        public static class MotdSettings {
            @Comment(value={"Should players be allowed to set a MOTD for their team?"})
            private boolean enable = true;
            @Comment(value={"Should players be be sent the team MOTD when they join the team?"})
            private boolean sendOnJoin = true;
            private boolean allowColors = false;
            @Comment(value={"If enabled, players will need the ultimateteams.team.motd.usecolors permission to use color codes"})
            private boolean colorsRequirePerm = false;
            private LengthSettings length = new LengthSettings();
            private RegexSettings regex = new RegexSettings("[a-zA-Z]+");

            @Generated
            public boolean isEnable() {
                return this.enable;
            }

            @Generated
            public boolean isSendOnJoin() {
                return this.sendOnJoin;
            }

            @Generated
            public boolean isAllowColors() {
                return this.allowColors;
            }

            @Generated
            public boolean isColorsRequirePerm() {
                return this.colorsRequirePerm;
            }

            @Generated
            public LengthSettings getLength() {
                return this.length;
            }

            @Generated
            public RegexSettings getRegex() {
                return this.regex;
            }

            @Generated
            private MotdSettings() {
            }

            @Configuration
            public static class LengthSettings {
                private int min = 5;
                private int max = 30;

                @Generated
                public int getMin() {
                    return this.min;
                }

                @Generated
                public int getMax() {
                    return this.max;
                }

                @Generated
                private LengthSettings() {
                }
            }
        }

        @Configuration
        public static class EchestSettings {
            @Comment(value={"Enable the team enderchest system. [Default value: true]", "This is not compatible with cross-server (yet).", "If you are currently on 1.21.4 or below, and you want to update your server remember to migrate the team enderchests (guide in the docs)"})
            private boolean enabled = true;
            @Comment(value={"How many rows will the default enderchest have? [Default value: 3]", "Value can go from 1 to 6, being 3 a normal chest and 6 a double chest"})
            private int rows = 3;
            @Comment(value={"ONLY FOR SERVERS WHO JUST UPDATED TO A VERSION THAT SUPPORTS THIS FEATURE!", "Should the plugin add an enderchest to each team on startup? [Default value: false]", "Since teams created before this version didn't have enderchests, add one.", "", "AFTER A FULL STARTUP DISABLE THIS AND RESTART THE SERVER!"})
            private boolean migrate = false;

            @Generated
            public boolean isEnabled() {
                return this.enabled;
            }

            @Generated
            public int getRows() {
                return this.rows;
            }

            @Generated
            public boolean isMigrate() {
                return this.migrate;
            }

            @Generated
            private EchestSettings() {
            }
        }
    }

    @Configuration
    public static class GlobalChatSettings {
        private ChatSpySettings chatSpy = new ChatSpySettings();

        @Generated
        public ChatSpySettings getChatSpy() {
            return this.chatSpy;
        }

        @Generated
        private GlobalChatSettings() {
        }

        @Configuration
        public static class ChatSpySettings {
            @Comment(value={"Do you want players with the perm 'ultimateteams.chat.spy' be able to spy on all team chat messages? [Default value: true]"})
            private boolean enabled = true;
            @Comment(value={"Below is the prefix for th chat spy messages. [Default value: &6[&cSPY&6]&r]"})
            private String prefix = "&6[&cSPY&6]&r";

            @Generated
            public boolean isEnabled() {
                return this.enabled;
            }

            @Generated
            public String getPrefix() {
                return this.prefix;
            }

            @Generated
            private ChatSpySettings() {
            }
        }
    }

    @Configuration
    public static class EconomySettings {
        @Comment(value={"Enable legacy economy/fee features (Vault required). The CoreTeams bank connects to Vault independently. Changes might require a restart."})
        private boolean enable = false;
        private TeamCreateSettings teamCreate = new TeamCreateSettings();
        private TeamBankSettings teamBank = new TeamBankSettings();
        private TeamJoinFeeSettings teamJoinFee = new TeamJoinFeeSettings();

        @Generated
        public boolean isEnable() {
            return this.enable;
        }

        @Generated
        public TeamCreateSettings getTeamCreate() {
            return this.teamCreate;
        }

        @Generated
        public TeamBankSettings getTeamBank() {
            return this.teamBank;
        }

        @Generated
        public TeamJoinFeeSettings getTeamJoinFee() {
            return this.teamJoinFee;
        }

        @Generated
        private EconomySettings() {
        }

        @Configuration
        public static class TeamCreateSettings {
            @Comment(value={"Should players pay to create a team?"})
            private boolean enabled = false;
            @Comment(value={"The cost to create a team"})
            private double cost = 100.0;

            @Generated
            public boolean isEnabled() {
                return this.enabled;
            }

            @Generated
            public double getCost() {
                return this.cost;
            }

            @Generated
            private TeamCreateSettings() {
            }
        }

        @Configuration
        public static class TeamBankSettings {
            @Comment(value={"Whether to enable the team bank"})
            private boolean enabled = false;
            @Comment(value={"Whether to enable the team bank limit"})
            private boolean bankLimit = false;
            @Comment(value={"The bank limit"})
            private double limit = 20000.0;

            @Generated
            public boolean isEnabled() {
                return this.enabled;
            }

            @Generated
            public boolean isBankLimit() {
                return this.bankLimit;
            }

            @Generated
            public double getLimit() {
                return this.limit;
            }

            @Generated
            private TeamBankSettings() {
            }
        }

        @Configuration
        public static class TeamJoinFeeSettings {
            @Comment(value={"Should players be allowed to ask who joins a team a fee (that will be deposited in the team bank)?"})
            private boolean enabled = false;
            @Comment(value={"The default cost of the join fee"})
            private double defaultValue = 100.0;
            @Comment(value={"The max cost of the join fee"})
            private double maxFee = 10000.0;

            @Generated
            public boolean isEnabled() {
                return this.enabled;
            }

            @Generated
            public double getDefaultValue() {
                return this.defaultValue;
            }

            @Generated
            public double getMaxFee() {
                return this.maxFee;
            }

            @Generated
            private TeamJoinFeeSettings() {
            }
        }
    }

    @Configuration
    public static class PluginUpdateNotifications {
        @Comment(value={"Do you want to enable in game plugin update notifications? (Permission:'ultimateteams.update'). [Default value: true]"})
        private boolean enabled = true;

        @Generated
        public boolean isEnabled() {
            return this.enabled;
        }

        @Generated
        private PluginUpdateNotifications() {
        }
    }

    @Configuration
    public static class GeneralSettings {
        @Comment(value={"Do you want to enable the plugins ability to auto-wipe the invites list? [Default value: true]"})
        private boolean runAutoInviteWipeTask = true;
        @Comment(value={"Do you want the plugin to send a message in console when it does the auto-wipe of the invites list? [Default value: true]"})
        private boolean runAutoInviteWipeTaskLog = true;
        @Comment(value={"Do you want the plugin to send a message in console when it does the team echests backup? [Default value: true]"})
        private boolean echestBackupLog = true;
        @Comment(value={"Do you want to see a lot of debug messages in console when most actions are performed? [Default value: false]"})
        private boolean developerDebugMode = false;

        @Generated
        public boolean isRunAutoInviteWipeTask() {
            return this.runAutoInviteWipeTask;
        }

        @Generated
        public boolean isRunAutoInviteWipeTaskLog() {
            return this.runAutoInviteWipeTaskLog;
        }

        @Generated
        public boolean isEchestBackupLog() {
            return this.echestBackupLog;
        }

        @Generated
        public boolean isDeveloperDebugMode() {
            return this.developerDebugMode;
        }

        @Generated
        private GeneralSettings() {
        }
    }

    @Configuration
    public static class CooldownSettings {
        @Comment(value={"Enable the cool down to prevent spamming (RECOMMENDED)."})
        private boolean enabled = true;
        @Comment(value={"Cool-down time in seconds."})
        private int time = 120;

        public CooldownSettings(boolean enabled, int time) {
            this.enabled = enabled;
            this.time = time;
        }

        @Generated
        public boolean isEnabled() {
            return this.enabled;
        }

        @Generated
        public int getTime() {
            return this.time;
        }

        @Generated
        private CooldownSettings() {
        }
    }

    @Configuration
    public static class RegexSettings {
        @Comment(value={"If enabled, it will need to additionally pass the regex in order to be used. Advanced users only."})
        private boolean enable = false;
        private String value;

        public RegexSettings(String value) {
            this.value = value;
        }

        @Generated
        public boolean isEnable() {
            return this.enable;
        }

        @Generated
        public String getValue() {
            return this.value;
        }

        @Generated
        private RegexSettings() {
        }
    }
}


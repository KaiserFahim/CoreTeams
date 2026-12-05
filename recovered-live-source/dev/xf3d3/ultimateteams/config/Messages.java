/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.config;

import de.exlll.configlib.Comment;
import de.exlll.configlib.Configuration;
import java.util.List;
import lombok.Generated;

@Configuration
public class Messages {
    public static final String MESSAGES_HEADER = "#~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~#\n#~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~#\n#                                   ----[CoreTeams]----                                         #\n#                                     ----[By xF3d3]----                                            #\n#~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~#\n#                                  ----[Plugin Messages File]----                                   #\n#~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~#\n#~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~#\n\nYou can use MineDown: https://github.com/Phoenix616/MineDown?tab=readme-ov-file#syntax (if a specific message isn't already in MineDown then you need to use the default color codes / hex)\n\nYou can also use Hex colors anywhere in the messages (#ffffffthis message is white)\n\nYou can use \\n anywhere to go to a new line.\n";
    private TeamSettings team = new TeamSettings();
    private InvitesSettings invites = new InvitesSettings();
    private EconomySettings economy = new EconomySettings();
    private GeneralSettings general = new GeneralSettings();
    private AdminSettings admin = new AdminSettings();
    private CommandsSettings commands = new CommandsSettings();

    @Generated
    public TeamSettings getTeam() {
        return this.team;
    }

    @Generated
    public InvitesSettings getInvites() {
        return this.invites;
    }

    @Generated
    public EconomySettings getEconomy() {
        return this.economy;
    }

    @Generated
    public GeneralSettings getGeneral() {
        return this.general;
    }

    @Generated
    public AdminSettings getAdmin() {
        return this.admin;
    }

    @Generated
    public CommandsSettings getCommands() {
        return this.commands;
    }

    @Generated
    private Messages() {
    }

    @Configuration
    public static class TeamSettings {
        private CreateSettings create = new CreateSettings();
        @Comment(value={"Team Rename"})
        private RenameSettings rename = new RenameSettings();
        @Comment(value={"Team Disbanded Messages"})
        private DisbandSettings disband = new DisbandSettings();
        @Comment(value={"Team Transfer Ownership Messages"})
        private TransferSettings transfer = new TransferSettings();
        @Comment(value={"Team Invite Messages"})
        private InviteSettings invite = new InviteSettings();
        @Comment(value={"Team Join Messages"})
        private JoinSettings join = new JoinSettings();
        @Comment(value={"Team Leave Messages"})
        private LeaveSettings leave = new LeaveSettings();
        @Comment(value={"Team Warp Messages"})
        private WarpSettings warp = new WarpSettings();
        @Comment(value={"Team Kick Messages"})
        private KickSettings kick = new KickSettings();
        @Comment(value={"Team Prefix Messages"})
        private PrefixSettings prefix = new PrefixSettings();
        @Comment(value={"Team MOTD Messages"})
        private MotdSettings motd = new MotdSettings();
        @Comment(value={"Team List Messages"})
        private ListSettings list = new ListSettings();
        @Comment(value={"Team Info Messages"})
        private InfoSettings info = new InfoSettings();
        @Comment(value={"Team Ally Messages"})
        private AllySettings ally = new AllySettings();
        @Comment(value={"Team Enemy Messages"})
        private EnemySettings enemy = new EnemySettings();
        @Comment(value={"Team Friendly Fire"})
        private PvpSettings pvp = new PvpSettings();
        @Comment(value={"Team Homes"})
        private HomeSettings home = new HomeSettings();
        @Comment(value={"Team Chat"})
        private ChatSettings chat = new ChatSettings();
        private AllychatSettings allychat = new AllychatSettings();
        @Comment(value={"Team Managers"})
        private ManagerSettings manager = new ManagerSettings();
        @Comment(value={"Team permissions"})
        private PermissionSettings permission = new PermissionSettings();
        @Comment(value={"Team Ender Chest Messages"})
        private EchestSettings echest = new EchestSettings();
        @Comment(value={"Fee"})
        private FeeSettings fee = new FeeSettings();

        @Generated
        public CreateSettings getCreate() {
            return this.create;
        }

        @Generated
        public RenameSettings getRename() {
            return this.rename;
        }

        @Generated
        public DisbandSettings getDisband() {
            return this.disband;
        }

        @Generated
        public TransferSettings getTransfer() {
            return this.transfer;
        }

        @Generated
        public InviteSettings getInvite() {
            return this.invite;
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
        public WarpSettings getWarp() {
            return this.warp;
        }

        @Generated
        public KickSettings getKick() {
            return this.kick;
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
        public ListSettings getList() {
            return this.list;
        }

        @Generated
        public InfoSettings getInfo() {
            return this.info;
        }

        @Generated
        public AllySettings getAlly() {
            return this.ally;
        }

        @Generated
        public EnemySettings getEnemy() {
            return this.enemy;
        }

        @Generated
        public PvpSettings getPvp() {
            return this.pvp;
        }

        @Generated
        public HomeSettings getHome() {
            return this.home;
        }

        @Generated
        public ChatSettings getChat() {
            return this.chat;
        }

        @Generated
        public AllychatSettings getAllychat() {
            return this.allychat;
        }

        @Generated
        public ManagerSettings getManager() {
            return this.manager;
        }

        @Generated
        public PermissionSettings getPermission() {
            return this.permission;
        }

        @Generated
        public EchestSettings getEchest() {
            return this.echest;
        }

        @Generated
        public FeeSettings getFee() {
            return this.fee;
        }

        @Generated
        private TeamSettings() {
        }

        @Configuration
        public static class CreateSettings {
            @Comment(value={"Team Creation Messages"})
            private String incorrectUsage = "[use /team create <name>.](dark_aqua)";
            private String nameTooShort = "[Team name too short - minimum length is](dark_aqua) [%CHARMIN%](gold) [characters.](dark_aqua)";
            private String nameTooLong = "[Team name too long - maximum length is](dark_aqua) [%CHARMAX%](gold) [characters.](dark_aqua)";
            private String successful = "[Team](dark_aqua) [%TEAM%](gold) [was Created!](dark_aqua)";
            private String nameTaken = "[Sorry but](dark_aqua) [%TEAM%](gold) [is already taken.](dark_aqua)\n[Please choose another!](dark_aqua)";
            private String nameBanned = "[Sorry but](dark_aqua) [%TEAM%](gold) [is a](dark_aqua) [BANNED](red) [name!](dark_aqua)\n[Please choose another!](dark_aqua)";
            private String nameContainsSpace = "[Sorry but, since it contains a space,](dark_aqua) [%TEAM%](gold) [is a](dark_aqua) [BANNED](red) [name!](dark_aqua)\n[Please choose another!](dark_aqua)";
            private String nameCannotContainColours = "[Sorry, the team name cannot contain '&' or '#' characters.](dark_aqua)";
            private String failed = "[Team](dark_aqua) [%TEAM%](gold) [was NOT created, please make sure you're not already in a team!](dark_aqua)";
            private String broadcastChat = "[%TEAMOWNER%](gold) [Created a new team!](dark_aqua)\n[The new team is called](dark_aqua) [%TEAM%](gold)[!](dark_aqua)";
            private String broadcastTitle1 = "[%TEAMOWNER%](gold) [Created a new team!](dark_aqua)";
            private String broadcastTitle2 = "[The new team is called](dark_aqua) [%TEAM%](gold)[!](dark_aqua)";

            @Generated
            public String getIncorrectUsage() {
                return this.incorrectUsage;
            }

            @Generated
            public String getNameTooShort() {
                return this.nameTooShort;
            }

            @Generated
            public String getNameTooLong() {
                return this.nameTooLong;
            }

            @Generated
            public String getSuccessful() {
                return this.successful;
            }

            @Generated
            public String getNameTaken() {
                return this.nameTaken;
            }

            @Generated
            public String getNameBanned() {
                return this.nameBanned;
            }

            @Generated
            public String getNameContainsSpace() {
                return this.nameContainsSpace;
            }

            @Generated
            public String getNameCannotContainColours() {
                return this.nameCannotContainColours;
            }

            @Generated
            public String getFailed() {
                return this.failed;
            }

            @Generated
            public String getBroadcastChat() {
                return this.broadcastChat;
            }

            @Generated
            public String getBroadcastTitle1() {
                return this.broadcastTitle1;
            }

            @Generated
            public String getBroadcastTitle2() {
                return this.broadcastTitle2;
            }

            @Generated
            private CreateSettings() {
            }
        }

        @Configuration
        public static class RenameSettings {
            private String successful = "[Successfully changed team name to](dark_aqua) [%TEAM%](gold)[!](dark_aqua)";

            @Generated
            public String getSuccessful() {
                return this.successful;
            }

            @Generated
            private RenameSettings() {
            }
        }

        @Configuration
        public static class DisbandSettings {
            private String warning = "[If you're sure you want to delete your team type:](dark_aqua) [/team disband confirm](gold)[.](dark_aqua) [This action cannot be undone!](red)";
            private String successful = "[Team was disbanded!](dark_aqua)";
            private String failure = "[Failed to disband team - Please make sure you're the owner!](dark_aqua)";

            @Generated
            public String getWarning() {
                return this.warning;
            }

            @Generated
            public String getSuccessful() {
                return this.successful;
            }

            @Generated
            public String getFailure() {
                return this.failure;
            }

            @Generated
            private DisbandSettings() {
            }
        }

        @Configuration
        public static class TransferSettings {
            private String successful = "[You successfully transferred your team to](dark_aqua) [%PLAYER%](gold)[.](dark_aqua)";
            private String newOwnerMessage = "[You are now the owner of](dark_aqua) [%TEAM%](gold)[.](dark_aqua)";
            private String failureNotSameTeam = "[Failed to transfer team ownership as the player is not in your team.](dark_aqua)";
            private String failureOwnerOffline = "[Failed to transfer team ownership to](dark_aqua) [%PLAYER%](gold)[!](dark_aqua)\n[They may be offline.](dark_aqua)";
            private String failedCannotTransferToSelf = "[Failed to transfer team ownership to](dark_aqua) [%PLAYER%](gold)[!](dark_aqua)\n[The specified player cannot be yourself!](dark_aqua)";
            private String failedTargetInTeam = "[Failed to transfer team as the target is already in/owns a team!](dark_aqua)";
            private String incorrectUsage = "[Unrecognised argument please use](dark_aqua) [/team transfer <player-name>](gold)[.](dark_aqua)";

            @Generated
            public String getSuccessful() {
                return this.successful;
            }

            @Generated
            public String getNewOwnerMessage() {
                return this.newOwnerMessage;
            }

            @Generated
            public String getFailureNotSameTeam() {
                return this.failureNotSameTeam;
            }

            @Generated
            public String getFailureOwnerOffline() {
                return this.failureOwnerOffline;
            }

            @Generated
            public String getFailedCannotTransferToSelf() {
                return this.failedCannotTransferToSelf;
            }

            @Generated
            public String getFailedTargetInTeam() {
                return this.failedTargetInTeam;
            }

            @Generated
            public String getIncorrectUsage() {
                return this.incorrectUsage;
            }

            @Generated
            private TransferSettings() {
            }
        }

        @Configuration
        public static class InviteSettings {
            private String noValidPlayer = "[Please specify a player to invite!](dark_aqua)";
            private String notTeamOwner = "[You must be a team owner to invite people!](dark_aqua)";
            private String selfError = "[You can't invite yourself!](dark_aqua)";
            private String feeWillExceedLimit = "[You can't invite more players as the join fee will exceed the team bank limit (](dark_aqua)[%CURRENCY%%LIMIT%](gold)[)!](dark_aqua)";
            private String cantJoinFeeWillExceedLimit = "[You can't accept the invite as the join fee will exceed the team bank limit (](dark_aqua)[%CURRENCY%%LIMIT%](gold)[)!](dark_aqua)";
            private String inviteeNotFound = "[Player](dark_aqua) [%INVITED%](gold) [was not found, make sure they are online!](dark_aqua)";
            private String invitedAlreadyInTeam = "[Player](dark_aqua) [%INVITED%](gold) [is already in a team!](dark_aqua)";
            private String maxSizeReached = "[You have reached the team members size limit](dark_aqua) [%LIMIT%](green)[!](dark_aqua)";
            private String successful = "[You have invited](dark_aqua) [%INVITED%](gold) [to your team!](dark_aqua)";
            private String failed = "[Failed to send invite to](dark_aqua) [%INVITED%](gold)[, this player might already have an invitation!](dark_aqua)";
            private String invitePending = "[You have been invited to a team by](dark_aqua) [%TEAMOWNER%](gold) [- use /team invite accept](dark_aqua)";
            private String request = "[%PLAYER%](gold) [would like you to invite them to your team.](dark_aqua)\n[Use](dark_aqua) [/team invite %PLAYER%](gold) [to send the invite.](dark_aqua)";
            private String requestFailed = "[Failed to send request, check that the team owner is online!](dark_aqua)";
            private String requestSentSuccessfully = "[You have successfully sent a request to %TEAMOWNER%](dark_aqua)";
            private String requestFailedOwnTeam = "[Failed to send request, this is YOUR team!](dark_aqua)";
            private String requestFailedAlreadyInTeam = "[Failed to send request, you are already in a team!](dark_aqua)";
            private String denyFailedNoInvite = "[Failed to deny invite - you don't have an active invite.](dark_aqua)";
            private String denied = "[Invite successfully denied.](dark_aqua)";
            private String deniedInviter = "[%PLAYER% denied your invite.](dark_aqua)";
            private String denyFail = "[Failed to deny the invite.](dark_aqua)";
            @Comment(value={"You can remove the join fee line if you have it disabled"})
            private List<String> receivedMessage = List.of("&7&m                                                    &r", "[Team Invitation](gold bold)", "[You've been invited to join](yellow) [%TEAM%](gold) [by](yellow) [%INVITER%](gold)", "[Join fee:](yellow) [%FEE%](gold)[%CURRENCY_NAME%](green)", "", "[[\u2714 ACCEPT]](green bold run_command=/team invite accept hover=[Click to accept the invitation](green)) [[\u2714 DECLINE]](red bold run_command=/team invite deny hover=[Click to deny the invitation](red))", "&7&m                                                    &r");
            private String errorInvitesDisabled = "[%NAME%](gold) [has invites disabled, you can't invite him!](dark_aqua)";

            @Generated
            public String getNoValidPlayer() {
                return this.noValidPlayer;
            }

            @Generated
            public String getNotTeamOwner() {
                return this.notTeamOwner;
            }

            @Generated
            public String getSelfError() {
                return this.selfError;
            }

            @Generated
            public String getFeeWillExceedLimit() {
                return this.feeWillExceedLimit;
            }

            @Generated
            public String getCantJoinFeeWillExceedLimit() {
                return this.cantJoinFeeWillExceedLimit;
            }

            @Generated
            public String getInviteeNotFound() {
                return this.inviteeNotFound;
            }

            @Generated
            public String getInvitedAlreadyInTeam() {
                return this.invitedAlreadyInTeam;
            }

            @Generated
            public String getMaxSizeReached() {
                return this.maxSizeReached;
            }

            @Generated
            public String getSuccessful() {
                return this.successful;
            }

            @Generated
            public String getFailed() {
                return this.failed;
            }

            @Generated
            public String getInvitePending() {
                return this.invitePending;
            }

            @Generated
            public String getRequest() {
                return this.request;
            }

            @Generated
            public String getRequestFailed() {
                return this.requestFailed;
            }

            @Generated
            public String getRequestSentSuccessfully() {
                return this.requestSentSuccessfully;
            }

            @Generated
            public String getRequestFailedOwnTeam() {
                return this.requestFailedOwnTeam;
            }

            @Generated
            public String getRequestFailedAlreadyInTeam() {
                return this.requestFailedAlreadyInTeam;
            }

            @Generated
            public String getDenyFailedNoInvite() {
                return this.denyFailedNoInvite;
            }

            @Generated
            public String getDenied() {
                return this.denied;
            }

            @Generated
            public String getDeniedInviter() {
                return this.deniedInviter;
            }

            @Generated
            public String getDenyFail() {
                return this.denyFail;
            }

            @Generated
            public List<String> getReceivedMessage() {
                return this.receivedMessage;
            }

            @Generated
            public String getErrorInvitesDisabled() {
                return this.errorInvitesDisabled;
            }

            @Generated
            private InviteSettings() {
            }
        }

        @Configuration
        public static class JoinSettings {
            private String successful = "[Successfully joined](dark_aqua) [%TEAM%](gold)[!](dark_aqua)";
            private String failed = "[Failed to join](dark_aqua) [%TEAM%](gold)";
            private String failedNoValidTeam = "[Failed to join a team - no team was found!](dark_aqua)";
            private String failedNoInvite = "[Failed to join a team - no invite was found!](dark_aqua)";
            private String broadcastChat = "[The player](dark_aqua) [%PLAYER%](gold) [has joined your team!](dark_aqua)";

            @Generated
            public String getSuccessful() {
                return this.successful;
            }

            @Generated
            public String getFailed() {
                return this.failed;
            }

            @Generated
            public String getFailedNoValidTeam() {
                return this.failedNoValidTeam;
            }

            @Generated
            public String getFailedNoInvite() {
                return this.failedNoInvite;
            }

            @Generated
            public String getBroadcastChat() {
                return this.broadcastChat;
            }

            @Generated
            private JoinSettings() {
            }
        }

        @Configuration
        public static class LeaveSettings {
            private String failedOwner = "[You are the owner of a team, use](dark_aqua) [/team disband](gold)[.](dark_aqua)";
            private String successful = "[You have left](dark_aqua) [%TEAM%](gold)[.](dark_aqua)";
            private String failed = "[Failed to leave team, please try again later.](dark_aqua)";
            private String broadcastChat = "[The player](dark_aqua) [%PLAYER%](gold) [has left your team!](dark_aqua)";

            @Generated
            public String getFailedOwner() {
                return this.failedOwner;
            }

            @Generated
            public String getSuccessful() {
                return this.successful;
            }

            @Generated
            public String getFailed() {
                return this.failed;
            }

            @Generated
            public String getBroadcastChat() {
                return this.broadcastChat;
            }

            @Generated
            private LeaveSettings() {
            }
        }

        @Configuration
        public static class WarpSettings {
            private String invalidName = "[Use a warp name of 1-32 letters, numbers, underscores or hyphens.](red)";
            private String worldUnavailable = "[This team warp's world is unavailable. Ask your team leader to set the warp again.](red)";
            private String cooldownWait = "[You must wait %TIMELEFT%s before using a team warp again.](dark_aqua)";
            private String successful = "[Successfully added team warp](dark_aqua) [%WARP_NAME%](gold)[!](dark_aqua)";
            private String nameUsed = "[A warp with that name already exists!](dark_aqua)";
            private String limitReached = "[You have reached the team warps limit!](dark_aqua)";
            private String deletedSuccessful = "[Successfully deleted team warp](dark_aqua) [%WARP_NAME%](gold)[!](dark_aqua)";
            private String notFound = "[There is no warp with that name!](dark_aqua)";
            private String cooldownStart = "[You will be teleported in %SECONDS%s!](dark_aqua)";
            private String teleportedSuccessful = "[Successfully teleported to the team warp!](dark_aqua)";
            private String noWarps = "[Your team has no warps!](red)";
            private MenuSettings menu = new MenuSettings();

            @Generated
            public String getInvalidName() {
                return this.invalidName;
            }

            @Generated
            public String getWorldUnavailable() {
                return this.worldUnavailable;
            }

            @Generated
            public String getCooldownWait() {
                return this.cooldownWait;
            }

            @Generated
            public String getSuccessful() {
                return this.successful;
            }

            @Generated
            public String getNameUsed() {
                return this.nameUsed;
            }

            @Generated
            public String getLimitReached() {
                return this.limitReached;
            }

            @Generated
            public String getDeletedSuccessful() {
                return this.deletedSuccessful;
            }

            @Generated
            public String getNotFound() {
                return this.notFound;
            }

            @Generated
            public String getCooldownStart() {
                return this.cooldownStart;
            }

            @Generated
            public String getTeleportedSuccessful() {
                return this.teleportedSuccessful;
            }

            @Generated
            public String getNoWarps() {
                return this.noWarps;
            }

            @Generated
            public MenuSettings getMenu() {
                return this.menu;
            }

            @Generated
            private WarpSettings() {
            }

            @Configuration
            public static class MenuSettings {
                private List<String> header = List.of("[List of](dark_aqua) [%TEAM%](gold) [warps.](dark_aqua)", "[You can Hover each warp name to get details](dark_aqua)", "");
                private String warp = "[[%WARP_NAME%]](#1055C9 hover=%WARP_INFO% run_command=/team warp %WARP_NAME%)";
                private List<String> warpInfo = List.of("[Left click to TP to](gray) [%WARP_NAME%](gold) [position](gray)", "", "[Coordinates:](gray) [X:](gray)[%X%](dark_aqua) [Y:](gray)[%Y%](dark_aqua) [Z:](gray)[%Z%](dark_aqua)", "[World:](gray) [%WORLD_NAME%](dark_aqua) [Server:](gray) [%SERVER_NAME%](dark_aqua)");

                @Generated
                public List<String> getHeader() {
                    return this.header;
                }

                @Generated
                public String getWarp() {
                    return this.warp;
                }

                @Generated
                public List<String> getWarpInfo() {
                    return this.warpInfo;
                }

                @Generated
                private MenuSettings() {
                }
            }
        }

        @Configuration
        public static class KickSettings {
            private String successful = "[Player](dark_aqua) [%KICKEDPLAYER%](gold) [was kicked from your team.](dark_aqua)";
            private String kickedPlayerMessage = "[You were kicked from](dark_aqua) [%TEAM%](gold)[!](dark_aqua)";
            private String targetNotInTeam = "[Player](dark_aqua) [%KICKEDPLAYER%](gold) [is not in your team.](dark_aqua)";
            private String playerNotFound = "[Could not find player](dark_aqua) [%KICKEDPLAYER%](gold)[. They may be have not joined before.](dark_aqua)";
            private String mustBeOwner = "[You are not an owner of a team!](dark_aqua)";
            private String incorrectUsage = "[Unrecognised argument please use](dark_aqua) [/team kick <member>](gold)[.](dark_aqua)";
            private String failedCannotKickYourself = "[You cannot kick yourself, use](dark_aqua) [/team leave](gold)[.](dark_aqua)";

            @Generated
            public String getSuccessful() {
                return this.successful;
            }

            @Generated
            public String getKickedPlayerMessage() {
                return this.kickedPlayerMessage;
            }

            @Generated
            public String getTargetNotInTeam() {
                return this.targetNotInTeam;
            }

            @Generated
            public String getPlayerNotFound() {
                return this.playerNotFound;
            }

            @Generated
            public String getMustBeOwner() {
                return this.mustBeOwner;
            }

            @Generated
            public String getIncorrectUsage() {
                return this.incorrectUsage;
            }

            @Generated
            public String getFailedCannotKickYourself() {
                return this.failedCannotKickYourself;
            }

            @Generated
            private KickSettings() {
            }
        }

        @Configuration
        public static class PrefixSettings {
            private String changeSuccessful = "[Successfully changed team prefix to ](dark_aqua)%TEAMPREFIX%[!](dark_aqua)";
            private String tooLong = "[Team prefix too long - maximum length is](dark_aqua) [%CHARMAX%](gold) [characters.](dark_aqua)";
            private String tooShort = "[Team prefix too short - minimum length is](dark_aqua) [%CHARMIN%](gold) [characters.](dark_aqua)";
            private String invalidPrefix = "[Please provide a new prefix. Use](dark_aqua) [/team prefix <prefix>](aqua)[!](dark_aqua)";
            private String colorHint = "[Tip: Use](gray) [&&](yellow) [for color codes (e.g. &c&a for green) or](gray) [#](yellow) [for hex colors (e.g. &#FF5555)](gray)";
            private String alreadyTaken = "[Sorry but](dark_aqua) [%TEAMPREFIX%](gold) [is already taken.](dark_aqua)\n[Please choose another!](dark_aqua)";
            private String isBanned = "[Sorry but](dark_aqua) [%TEAMPREFIX%](gold) [is a](dark_aqua) [BANNED](red) [name!](dark_aqua)\n[Please choose another!](dark_aqua)";
            private String mustBeOwner = "[You are not an owner of a team!](dark_aqua)";
            private String cannotContainColours = "[Sorry, the team prefix cannot contain '&' or '#' characters.](dark_aqua)";

            @Generated
            public String getChangeSuccessful() {
                return this.changeSuccessful;
            }

            @Generated
            public String getTooLong() {
                return this.tooLong;
            }

            @Generated
            public String getTooShort() {
                return this.tooShort;
            }

            @Generated
            public String getInvalidPrefix() {
                return this.invalidPrefix;
            }

            @Generated
            public String getColorHint() {
                return this.colorHint;
            }

            @Generated
            public String getAlreadyTaken() {
                return this.alreadyTaken;
            }

            @Generated
            public String getIsBanned() {
                return this.isBanned;
            }

            @Generated
            public String getMustBeOwner() {
                return this.mustBeOwner;
            }

            @Generated
            public String getCannotContainColours() {
                return this.cannotContainColours;
            }

            @Generated
            private PrefixSettings() {
            }
        }

        @Configuration
        public static class MotdSettings {
            private String cannotContainColours = "[Sorry, the team MOTD cannot contain '&' or '#' characters.](dark_aqua)";
            private String changeSuccessful = "[Successfully changed team MOTD to:](dark_aqua) %MOTD%[!](dark_aqua)";
            private String notValid = "[The team MOTD contains invalid characters!](dark_aqua)";
            private String disabled = "[Successfully disabled the team MOTD.](dark_aqua)";
            private String notSet = "&3Team MOTD not set.";
            private String tooLong = "[Team MOTD too long - maximum length is](dark_aqua) [%CHARMAX%](gold) [characters.](dark_aqua)";
            private String tooShort = "[Team MOTD too short - minimum length is](dark_aqua) [%CHARMIN%](gold) [characters.](dark_aqua)";

            @Generated
            public String getCannotContainColours() {
                return this.cannotContainColours;
            }

            @Generated
            public String getChangeSuccessful() {
                return this.changeSuccessful;
            }

            @Generated
            public String getNotValid() {
                return this.notValid;
            }

            @Generated
            public String getDisabled() {
                return this.disabled;
            }

            @Generated
            public String getNotSet() {
                return this.notSet;
            }

            @Generated
            public String getTooLong() {
                return this.tooLong;
            }

            @Generated
            public String getTooShort() {
                return this.tooShort;
            }

            @Generated
            private MotdSettings() {
            }
        }

        @Configuration
        public static class ListSettings {
            private String noTeams = "&3No teams found!\n&3Create one using &b/team create <name>&3!";
            private String header = "&7----- &6TeamsList&7 -----\n&3&lCurrent teams:\n";
            private String footer = "&7-----";

            @Generated
            public String getNoTeams() {
                return this.noTeams;
            }

            @Generated
            public String getHeader() {
                return this.header;
            }

            @Generated
            public String getFooter() {
                return this.footer;
            }

            @Generated
            private ListSettings() {
            }
        }

        @Configuration
        public static class InfoSettings {
            private String header = "&7----- &6TeamInfo&7 -----\n&3Name: %TEAM%\n&3Prefix: &7(&r%TEAMPREFIX%&7)";
            private String ownerOnline = "&3Owner: &a%OWNER%";
            private String ownerOffline = "&3Owner: &c%OWNER% &7&o(offline)";
            private String membersHeader = "&3Members: &3&o(%NUMBER%)";
            private String managersHeader = "&3Managers: &3&o(%NUMBER%)";
            private String membersOnline = "&a%MEMBER%";
            private String membersOffline = "&c%MEMBER% &7&o(offline)";
            private String alliesHeader = "&3Allied Teams:";
            private String allyListEntry = "&a%ALLYTEAM%";
            private String allyListNotFound = "&aAlly not found";
            private String enemiesHeader = "&3Enemy Teams:";
            private String enemyListEntry = "&c%ENEMYTEAM%";
            private String enemyListNotFound = "&aEnemy not found";
            private String joinFee = "&3Join Fee: &a%AMOUNT%";
            private String motd = "&3MOTD: &a%MOTD%";
            private String pvpEnabled = "&3Friendly Fire: &a&oENABLED";
            private String pvpDisabled = "&3Friendly Fire: &c&oDISABLED";
            private String homeSet = "&3Home Set: &a&oTRUE";
            private String homeNotSet = "&3Home Set: &c&oFALSE";
            private String bankAmount = "&3Bank Amount: &6%AMOUNT%";
            private String footer = "&7-----";
            private String notInTeam = "&3You are not in a team!";

            @Generated
            public String getHeader() {
                return this.header;
            }

            @Generated
            public String getOwnerOnline() {
                return this.ownerOnline;
            }

            @Generated
            public String getOwnerOffline() {
                return this.ownerOffline;
            }

            @Generated
            public String getMembersHeader() {
                return this.membersHeader;
            }

            @Generated
            public String getManagersHeader() {
                return this.managersHeader;
            }

            @Generated
            public String getMembersOnline() {
                return this.membersOnline;
            }

            @Generated
            public String getMembersOffline() {
                return this.membersOffline;
            }

            @Generated
            public String getAlliesHeader() {
                return this.alliesHeader;
            }

            @Generated
            public String getAllyListEntry() {
                return this.allyListEntry;
            }

            @Generated
            public String getAllyListNotFound() {
                return this.allyListNotFound;
            }

            @Generated
            public String getEnemiesHeader() {
                return this.enemiesHeader;
            }

            @Generated
            public String getEnemyListEntry() {
                return this.enemyListEntry;
            }

            @Generated
            public String getEnemyListNotFound() {
                return this.enemyListNotFound;
            }

            @Generated
            public String getJoinFee() {
                return this.joinFee;
            }

            @Generated
            public String getMotd() {
                return this.motd;
            }

            @Generated
            public String getPvpEnabled() {
                return this.pvpEnabled;
            }

            @Generated
            public String getPvpDisabled() {
                return this.pvpDisabled;
            }

            @Generated
            public String getHomeSet() {
                return this.homeSet;
            }

            @Generated
            public String getHomeNotSet() {
                return this.homeNotSet;
            }

            @Generated
            public String getBankAmount() {
                return this.bankAmount;
            }

            @Generated
            public String getFooter() {
                return this.footer;
            }

            @Generated
            public String getNotInTeam() {
                return this.notInTeam;
            }

            @Generated
            private InfoSettings() {
            }
        }

        @Configuration
        public static class AllySettings {
            private String addedSuccessful = "[You successfully added](dark_aqua) [%ALLYTEAM%](gold) [to your allies!](dark_aqua)";
            private String addedNotification = "[%TEAMOWNER%](gold) [has added your team to their allies!](dark_aqua)";
            private String failedToAdd = "[Unable to add](dark_aqua) [%ALLYTEAM%](gold)[! Make sure the owner is online!](dark_aqua)";
            private String failedAlreadyAlly = "[This team is already your ally!](dark_aqua)";
            private String failedPlayerNotOwner = "[%ALLYOWNER%](gold) [is not a team owner!](dark_aqua)";
            private String removedSuccessful = "[You Successfully removed](dark_aqua) [%ALLYTEAM%](gold) [from your allies!](dark_aqua)";
            private String removedOwnerNotification = "[Your team owner has removed](dark_aqua) [%TEAM%](gold) [from your allies!](dark_aqua)";
            private String removedOtherNotification = "[The team](dark_aqua) [%TEAM%](gold) [has removed your team from their allies!](dark_aqua)";
            private String failedToRemove = "[Unable to remove](dark_aqua) [%ALLYOWNER%](gold)[! Make sure they're your ally](dark_aqua)";
            private String addOwnerOffline = "[Unable to add](dark_aqua) [%ALLYTEAM%](gold)[! Make sure the owner is online!](dark_aqua)";
            private String removeOwnerOffline = "[Unable to remove](dark_aqua) [%ALLYTEAM%](gold)[! Make sure the owner is online!](dark_aqua)";
            private String incorrectUsage = "[Unrecognised argument please use](dark_aqua) [/team ally [add|remove] <team-owner>](gold)[.](dark_aqua)";
            private String failedCannotAllySelf = "[You cannot be an ally with your](dark_aqua) [OWN](dark_aqua bold) [team!](dark_aqua)";
            private String maxAmountReached = "[You have reached the team allies amount limit](dark_aqua) [%LIMIT%](green)[!](dark_aqua)";
            private String failedCannotAllyEnemy = "[You cannot be an ally with an](dark_aqua) [ENEMY](red bold) [team!](dark_aqua)";

            @Generated
            public String getAddedSuccessful() {
                return this.addedSuccessful;
            }

            @Generated
            public String getAddedNotification() {
                return this.addedNotification;
            }

            @Generated
            public String getFailedToAdd() {
                return this.failedToAdd;
            }

            @Generated
            public String getFailedAlreadyAlly() {
                return this.failedAlreadyAlly;
            }

            @Generated
            public String getFailedPlayerNotOwner() {
                return this.failedPlayerNotOwner;
            }

            @Generated
            public String getRemovedSuccessful() {
                return this.removedSuccessful;
            }

            @Generated
            public String getRemovedOwnerNotification() {
                return this.removedOwnerNotification;
            }

            @Generated
            public String getRemovedOtherNotification() {
                return this.removedOtherNotification;
            }

            @Generated
            public String getFailedToRemove() {
                return this.failedToRemove;
            }

            @Generated
            public String getAddOwnerOffline() {
                return this.addOwnerOffline;
            }

            @Generated
            public String getRemoveOwnerOffline() {
                return this.removeOwnerOffline;
            }

            @Generated
            public String getIncorrectUsage() {
                return this.incorrectUsage;
            }

            @Generated
            public String getFailedCannotAllySelf() {
                return this.failedCannotAllySelf;
            }

            @Generated
            public String getMaxAmountReached() {
                return this.maxAmountReached;
            }

            @Generated
            public String getFailedCannotAllyEnemy() {
                return this.failedCannotAllyEnemy;
            }

            @Generated
            private AllySettings() {
            }
        }

        @Configuration
        public static class EnemySettings {
            private String addedSuccessful = "[You successfully added](dark_aqua) [%ENEMYTEAM%](gold) [to your enemies!](dark_aqua)";
            private String addedNotification = "[%TEAMOWNER%](gold) [has added your team to their enemies!](dark_aqua)";
            private String failedToAdd = "[Unable to add](dark_aqua) [%ENEMYOWNER%](gold)[! Make sure the owner is online!](dark_aqua)";
            private String failedAlreadyEnemy = "[This team is already your enemy!](dark_aqua)";
            private String failedPlayerNotOwner = "[%ENEMYOWNER%](gold) [is not a team owner!](dark_aqua)";
            private String removedSuccessful = "[You Successfully removed](dark_aqua) [%ENEMYTEAM%](gold) [from your enemies!](dark_aqua)";
            private String removedNotification = "[The team](dark_aqua) [%TEAMOWNER%](gold) [has removed your team from their enemies!](dark_aqua)";
            private String failedToRemove = "[Unable to remove](dark_aqua) [%ENEMYTEAM%](gold)[! Make sure they're your enemy!](dark_aqua)";
            private String addOwnerOffline = "[Unable to add](dark_aqua) [%ENEMYTEAM%](gold)[! Make sure the owner is online!](dark_aqua)";
            private String removeOwnerOffline = "[Unable to remove](dark_aqua) [%ENEMYTEAM%](gold)[! Make sure the owner is online!](dark_aqua)";
            private String incorrectUsage = "[Unrecognised argument please use](dark_aqua) [/team enemy [add|remove] <team-owner>](gold)[.](dark_aqua)";
            private String failedCannotEnemySelf = "[You cannot be an enemy with your](dark_aqua) [OWN](dark_aqua bold) [team!](dark_aqua)";
            private String maxAmountReached = "[You have reached the team enemies amount limit](dark_aqua) [%LIMIT%](green)[!](dark_aqua)";
            private String failedCannotEnemyAlly = "[You cannot be an enemy with an](dark_aqua) [ALLIED](green bold) [team!](dark_aqua)";
            private String warDeclaredTitle1 = "[YOUR TEAM IS NOW AT WAR WITH:](red bold)";
            private String warDeclaredTitle2 = "[%TEAMOWNER%'s](gold) [Team!](red)";
            private String peaceDeclaredTitle1 = "[YOUR TEAM IS NO LONGER AT WAR WITH:](green bold)";
            private String peaceDeclaredTitle2 = "[%TEAMOWNER%'s](gold) [Team!](green)";
            private String warReceivedTitle1 = "[YOUR TEAM IS NOW AT WAR WITH:](red bold)";
            private String warReceivedTitle2 = "[%TEAMOWNER%'s](gold) [Team!](red)";
            private String peaceReceivedTitle1 = "[YOUR TEAM IS NO LONGER AT WAR WITH:](green bold)";
            private String peaceReceivedTitle2 = "[%TEAMOWNER%'s](gold) [Team!](green)";

            @Generated
            public String getAddedSuccessful() {
                return this.addedSuccessful;
            }

            @Generated
            public String getAddedNotification() {
                return this.addedNotification;
            }

            @Generated
            public String getFailedToAdd() {
                return this.failedToAdd;
            }

            @Generated
            public String getFailedAlreadyEnemy() {
                return this.failedAlreadyEnemy;
            }

            @Generated
            public String getFailedPlayerNotOwner() {
                return this.failedPlayerNotOwner;
            }

            @Generated
            public String getRemovedSuccessful() {
                return this.removedSuccessful;
            }

            @Generated
            public String getRemovedNotification() {
                return this.removedNotification;
            }

            @Generated
            public String getFailedToRemove() {
                return this.failedToRemove;
            }

            @Generated
            public String getAddOwnerOffline() {
                return this.addOwnerOffline;
            }

            @Generated
            public String getRemoveOwnerOffline() {
                return this.removeOwnerOffline;
            }

            @Generated
            public String getIncorrectUsage() {
                return this.incorrectUsage;
            }

            @Generated
            public String getFailedCannotEnemySelf() {
                return this.failedCannotEnemySelf;
            }

            @Generated
            public String getMaxAmountReached() {
                return this.maxAmountReached;
            }

            @Generated
            public String getFailedCannotEnemyAlly() {
                return this.failedCannotEnemyAlly;
            }

            @Generated
            public String getWarDeclaredTitle1() {
                return this.warDeclaredTitle1;
            }

            @Generated
            public String getWarDeclaredTitle2() {
                return this.warDeclaredTitle2;
            }

            @Generated
            public String getPeaceDeclaredTitle1() {
                return this.peaceDeclaredTitle1;
            }

            @Generated
            public String getPeaceDeclaredTitle2() {
                return this.peaceDeclaredTitle2;
            }

            @Generated
            public String getWarReceivedTitle1() {
                return this.warReceivedTitle1;
            }

            @Generated
            public String getWarReceivedTitle2() {
                return this.warReceivedTitle2;
            }

            @Generated
            public String getPeaceReceivedTitle1() {
                return this.peaceReceivedTitle1;
            }

            @Generated
            public String getPeaceReceivedTitle2() {
                return this.peaceReceivedTitle2;
            }

            @Generated
            private EnemySettings() {
            }
        }

        @Configuration
        public static class PvpSettings {
            private String enabled = "[You successfully](dark_aqua) [enabled](green) [friendly fire.](dark_aqua)\n[Your team members can now pvp each other!](dark_aqua)";
            private String disabled = "[You successfully](dark_aqua) [disabled](red) [friendly fire.](dark_aqua)\n[Your team members can no longer pvp each other!](dark_aqua)";
            private String failedNotInTeam = "[You need to be in a team first! Use](dark_aqua) [/team](gold) [for details how.](dark_aqua)";
            private String isDisabled = "[Your team has friendly fire disabled.](dark_aqua)";
            private String isDisabledForAllies = "[You can't hurt a member of an allied team!](dark_aqua)";

            @Generated
            public String getEnabled() {
                return this.enabled;
            }

            @Generated
            public String getDisabled() {
                return this.disabled;
            }

            @Generated
            public String getFailedNotInTeam() {
                return this.failedNotInTeam;
            }

            @Generated
            public String getIsDisabled() {
                return this.isDisabled;
            }

            @Generated
            public String getIsDisabledForAllies() {
                return this.isDisabledForAllies;
            }

            @Generated
            private PvpSettings() {
            }
        }

        @Configuration
        public static class HomeSettings {
            private String setSuccessful = "[You](dark_aqua) [Successfully](green) [set the team home to your current location!](dark_aqua)";
            private String deleteSuccessful = "[You](dark_aqua) [Successfully](green) [deleted the team home!](dark_aqua)";
            private String cooldownWait = "[Sorry, you can't use that again for another](dark_aqua) [%TIMELEFT%](gold) [seconds.](dark_aqua)";
            private String cooldownStart = "[You will be teleported in %SECONDS%s!](dark_aqua)";
            private String teleportSuccessful = "[You teleported to your team's home.](dark_aqua)";
            private String teleportMoved = "[The teleport has been cancelled because you moved!](dark_aqua)";
            private String teleportDamage = "[The teleport has been cancelled because you took damage!](dark_aqua)";
            private String noHomeSet = "[Your team does not have a home set!](dark_aqua)";
            private String failedNotInTeam = "[You need to be in a team first! Use](dark_aqua) [/team](gold) [for details how.](dark_aqua)";

            @Generated
            public String getSetSuccessful() {
                return this.setSuccessful;
            }

            @Generated
            public String getDeleteSuccessful() {
                return this.deleteSuccessful;
            }

            @Generated
            public String getCooldownWait() {
                return this.cooldownWait;
            }

            @Generated
            public String getCooldownStart() {
                return this.cooldownStart;
            }

            @Generated
            public String getTeleportSuccessful() {
                return this.teleportSuccessful;
            }

            @Generated
            public String getTeleportMoved() {
                return this.teleportMoved;
            }

            @Generated
            public String getTeleportDamage() {
                return this.teleportDamage;
            }

            @Generated
            public String getNoHomeSet() {
                return this.noHomeSet;
            }

            @Generated
            public String getFailedNotInTeam() {
                return this.failedNotInTeam;
            }

            @Generated
            private HomeSettings() {
            }
        }

        @Configuration
        public static class ChatSettings {
            private String failedNotInTeam = "[You need to be in a team first! Use](dark_aqua) [/team](gold) [for details how.](dark_aqua)";
            private String cooldownWait = "[Sorry, you can't use that again for another](dark_aqua) [%TIMELEFT%](gold) [seconds.](dark_aqua)";
            private String toggleOn = "[Toggled Team Chat](dark_aqua) [ON](green bold)[.](dark_aqua)";
            private String toggleOff = "[Toggled Team Chat](dark_aqua) [OFF](red bold)[.](dark_aqua)";
            private String spyToggleOn = "[Toggled Team Chat spy](dark_aqua) [ON](green bold)[.](dark_aqua)";
            private String spyToggleOff = "[Toggled Team Chat spy](dark_aqua) [OFF](red bold)[.](dark_aqua)";

            @Generated
            public String getFailedNotInTeam() {
                return this.failedNotInTeam;
            }

            @Generated
            public String getCooldownWait() {
                return this.cooldownWait;
            }

            @Generated
            public String getToggleOn() {
                return this.toggleOn;
            }

            @Generated
            public String getToggleOff() {
                return this.toggleOff;
            }

            @Generated
            public String getSpyToggleOn() {
                return this.spyToggleOn;
            }

            @Generated
            public String getSpyToggleOff() {
                return this.spyToggleOff;
            }

            @Generated
            private ChatSettings() {
            }
        }

        @Configuration
        public static class AllychatSettings {
            private String incorrectUsage = "[CoreTeams team chat usage:](gold)\n[/allychat <message>](dark_aqua)";
            private String toggleOn = "[Toggled Ally Chat](dark_aqua) [ON](green bold)[.](dark_aqua)";
            private String toggleOff = "[Toggled Ally Chat](dark_aqua) [OFF](red bold)[.](dark_aqua)";

            @Generated
            public String getIncorrectUsage() {
                return this.incorrectUsage;
            }

            @Generated
            public String getToggleOn() {
                return this.toggleOn;
            }

            @Generated
            public String getToggleOff() {
                return this.toggleOff;
            }

            @Generated
            private AllychatSettings() {
            }
        }

        @Configuration
        public static class ManagerSettings {
            private String promoteSelfError = "[You can't promote yourself!](dark_aqua)";
            private String promoteSuccessful = "[Player](dark_aqua) [%PLAYER%](gold) [has been successfully promoted to team manager.](dark_aqua)";
            private String demoteSelfError = "[You can't demote yourself!](dark_aqua)";
            private String demoteSuccessful = "[Player](dark_aqua) [%PLAYER%](gold) [has been successfully demoted.](dark_aqua)";

            @Generated
            public String getPromoteSelfError() {
                return this.promoteSelfError;
            }

            @Generated
            public String getPromoteSuccessful() {
                return this.promoteSuccessful;
            }

            @Generated
            public String getDemoteSelfError() {
                return this.demoteSelfError;
            }

            @Generated
            public String getDemoteSuccessful() {
                return this.demoteSuccessful;
            }

            @Generated
            private ManagerSettings() {
            }
        }

        @Configuration
        public static class PermissionSettings {
            private String notFound = "[The permission %PERM% doesn't exist.](dark_aqua)";
            private String addedSuccessful = "[The permission](dark_aqua) [%PERM%](gold bold) [has been successfully added.](dark_aqua)";
            private String removedSuccessful = "[The permission](dark_aqua) [%PERM%](gold bold) [has been successfully removed.](dark_aqua)";

            @Generated
            public String getNotFound() {
                return this.notFound;
            }

            @Generated
            public String getAddedSuccessful() {
                return this.addedSuccessful;
            }

            @Generated
            public String getRemovedSuccessful() {
                return this.removedSuccessful;
            }

            @Generated
            private PermissionSettings() {
            }
        }

        @Configuration
        public static class EchestSettings {
            private String opened = "[Opened team ender chest #%NUMBER%](dark_aqua)";
            private String notExist = "[Team ender chest #%NUMBER% does not exist!](red)";

            @Generated
            public String getOpened() {
                return this.opened;
            }

            @Generated
            public String getNotExist() {
                return this.notExist;
            }

            @Generated
            private EchestSettings() {
            }
        }

        @Configuration
        public static class FeeSettings {
            private String current = "[The fee to join your team is set to:](dark_aqua) [%AMOUNT%](gold)";
            private String disable = "[You have disabled the team fee!](dark_aqua)\n[new players will now join the team for free!](dark_aqua)";
            private String success = "[You have successfully set the team fee to:](dark_aqua) [%AMOUNT%](gold)";
            private String amountTooBig = "[The fee value exceeds the maximum limit, which is:](dark_aqua) [%AMOUNT%](gold)";
            private String cantJoinNotEnoughMoney = "[You can't join](dark_aqua) [%TEAM%](gold) [Because you don't have enough money to pay the join fee. The join fee is:](dark_aqua) [%AMOUNT%](gold)";
            private String feeDeposited = "[%PLAYER%](gold) [has deposited his join fee](dark_aqua) [(](dark_aqua)[%AMOUNT%](gold)[)](dark_aqua) [in the team bank](dark_aqua)";

            @Generated
            public String getCurrent() {
                return this.current;
            }

            @Generated
            public String getDisable() {
                return this.disable;
            }

            @Generated
            public String getSuccess() {
                return this.success;
            }

            @Generated
            public String getAmountTooBig() {
                return this.amountTooBig;
            }

            @Generated
            public String getCantJoinNotEnoughMoney() {
                return this.cantJoinNotEnoughMoney;
            }

            @Generated
            public String getFeeDeposited() {
                return this.feeDeposited;
            }

            @Generated
            private FeeSettings() {
            }
        }
    }

    @Configuration
    public static class InvitesSettings {
        @Comment(value={"Invites"})
        private String invitesDisabled = "[Invites successfully disabled!](green)\n [Players can't invite you in their teams anymore.](dark_aqua)";
        private String invitesEnabled = "[Invites successfully enabled!](green)\n [Players can now invite you in their teams.](dark_aqua)";

        @Generated
        public String getInvitesDisabled() {
            return this.invitesDisabled;
        }

        @Generated
        public String getInvitesEnabled() {
            return this.invitesEnabled;
        }

        @Generated
        private InvitesSettings() {
        }
    }

    @Configuration
    public static class EconomySettings {
        @Comment(value={"Economy"})
        private String notEnoughMoney = "[You don't have enough money for this action. Required balance is:](dark_aqua) [%MONEY%](gold)";
        private String invalidAmount = "[%MONEY%](gold) [is not a valid amount](dark_aqua)";
        private String limitReached = "[You reached the bank limit](dark_aqua) [%CURRENCY%%LIMIT%](gold)[!](dark_aqua)";
        private String deposited = "[You have successfully deposited](dark_aqua) [%CURRENCY%%MONEY%](gold) [in the team bank](dark_aqua)";
        private WithdrawSettings withdraw = new WithdrawSettings();

        @Generated
        public String getNotEnoughMoney() {
            return this.notEnoughMoney;
        }

        @Generated
        public String getInvalidAmount() {
            return this.invalidAmount;
        }

        @Generated
        public String getLimitReached() {
            return this.limitReached;
        }

        @Generated
        public String getDeposited() {
            return this.deposited;
        }

        @Generated
        public WithdrawSettings getWithdraw() {
            return this.withdraw;
        }

        @Generated
        private EconomySettings() {
        }

        @Configuration
        public static class WithdrawSettings {
            private String success = "[You have successfully withdrawn](dark_aqua) [%CURRENCY%%MONEY%](gold) [from the team bank](dark_aqua)";
            @Comment(value={"You can use %MONEY% to display the amount in this message."})
            private String notEnoughFunds = "[The team bank does not have enough funds!](dark_aqua)";

            @Generated
            public String getSuccess() {
                return this.success;
            }

            @Generated
            public String getNotEnoughFunds() {
                return this.notEnoughFunds;
            }

            @Generated
            private WithdrawSettings() {
            }
        }
    }

    @Configuration
    public static class GeneralSettings {
        @Comment(value={"General Plugin Messages"})
        private String noColourPermission = "[You don't have the required permission to use color codes](dark_aqua)";
        private String playerNotFound = "[The player doesn't exist.](dark_aqua)";
        private String mustBeOwner = "[You must be the team owner to do this.](dark_aqua)";
        private String teamNotFound = "[The team doesn't exist.](dark_aqua)";
        private String functionDisabled = "[Sorry, that has been disabled. :(](dark_aqua)";
        private String noPermission = "[You don't have permission to do that.](red)";
        private String pluginReloadBegin = "[CoreTeams:](aqua) [Beginning plugin reload...](green)";
        private String pluginReloadSuccessful = "[CoreTeams:](aqua) [The plugin has been successfully reloaded!](green)";
        private String incorrectCommandUsage = "[Unrecognised argument please use](dark_aqua) [/team](gold)[.](dark_aqua)";
        private String playerOnlyCommand = "[Sorry, that command can only be run by a player!](dark_red)";
        private String inviteWipeStarted = "[CoreTeams:](aqua) [Auto invite wipe task has started.](green)";
        private String inviteWipeComplete = "[CoreTeams:](aqua) [Cleared all outstanding team invites!](green)";
        private String inviteWipeFailed = "[CoreTeams:](aqua) [Failed to clear all outstanding team invites!](red)";

        @Generated
        public String getNoColourPermission() {
            return this.noColourPermission;
        }

        @Generated
        public String getPlayerNotFound() {
            return this.playerNotFound;
        }

        @Generated
        public String getMustBeOwner() {
            return this.mustBeOwner;
        }

        @Generated
        public String getTeamNotFound() {
            return this.teamNotFound;
        }

        @Generated
        public String getFunctionDisabled() {
            return this.functionDisabled;
        }

        @Generated
        public String getNoPermission() {
            return this.noPermission;
        }

        @Generated
        public String getPluginReloadBegin() {
            return this.pluginReloadBegin;
        }

        @Generated
        public String getPluginReloadSuccessful() {
            return this.pluginReloadSuccessful;
        }

        @Generated
        public String getIncorrectCommandUsage() {
            return this.incorrectCommandUsage;
        }

        @Generated
        public String getPlayerOnlyCommand() {
            return this.playerOnlyCommand;
        }

        @Generated
        public String getInviteWipeStarted() {
            return this.inviteWipeStarted;
        }

        @Generated
        public String getInviteWipeComplete() {
            return this.inviteWipeComplete;
        }

        @Generated
        public String getInviteWipeFailed() {
            return this.inviteWipeFailed;
        }

        @Generated
        private GeneralSettings() {
        }
    }

    @Configuration
    public static class AdminSettings {
        @Comment(value={"Admin Disband Messages"})
        private DisbandSettings disband = new DisbandSettings();
        @Comment(value={"Admin Ender Chest Messages"})
        private EchestSettings echest = new EchestSettings();

        @Generated
        public DisbandSettings getDisband() {
            return this.disband;
        }

        @Generated
        public EchestSettings getEchest() {
            return this.echest;
        }

        @Generated
        private AdminSettings() {
        }

        @Configuration
        public static class DisbandSettings {
            private String failure = "[Failed to disband team - make sure that the provided player is a team owner!](dark_aqua)";
            private String incorrectUsage = "[Unrecognised argument please use](dark_aqua) [/teamadmin disband <team-owner>](gold)[.](dark_aqua)";

            @Generated
            public String getFailure() {
                return this.failure;
            }

            @Generated
            public String getIncorrectUsage() {
                return this.incorrectUsage;
            }

            @Generated
            private DisbandSettings() {
            }
        }

        @Configuration
        public static class EchestSettings {
            private String added = "[Added ender chest #%NUMBER% with %ROWS% rows to team %TEAM%](green)";
            private String removed = "[Removed ender chest #%NUMBER% from team %TEAM%](green)";
            private String rowsAdded = "[Added %ROWS% rows to chest #%NUMBER% (now %TOTAL% rows / %SLOTS% slots) for team %TEAM%](green)";
            private String pageAdded = "[Added %TYPE% page #%NUMBER% (%ROWS% rows / %SLOTS% slots) to team %TEAM%](green)";
            @Comment(value={"Admin Ender Chest Rollback Messages"})
            private BackupSettings backup = new BackupSettings();
            private RollbackSettings rollback = new RollbackSettings();
            private AllBackupSettings allBackup = new AllBackupSettings();
            private RemoveRowSettings removeRow = new RemoveRowSettings();

            @Generated
            public String getAdded() {
                return this.added;
            }

            @Generated
            public String getRemoved() {
                return this.removed;
            }

            @Generated
            public String getRowsAdded() {
                return this.rowsAdded;
            }

            @Generated
            public String getPageAdded() {
                return this.pageAdded;
            }

            @Generated
            public BackupSettings getBackup() {
                return this.backup;
            }

            @Generated
            public RollbackSettings getRollback() {
                return this.rollback;
            }

            @Generated
            public AllBackupSettings getAllBackup() {
                return this.allBackup;
            }

            @Generated
            public RemoveRowSettings getRemoveRow() {
                return this.removeRow;
            }

            @Generated
            private EchestSettings() {
            }

            @Configuration
            public static class BackupSettings {
                private String listHeader = "[\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac\u25ac](gold bold)";
                private String listTitle = "[Ender Chest #%CHEST% Backups](yellow bold)";
                private String listTeam = "[Team:](gray) [%TEAM%](white)";
                private String listEntry = "[#%NUMBER%](yellow) [-](gray) [%TIMESTAMP%](white) [(%TIMEAGO%)](gray)";
                private String listFooterAdmin = "[Use](gray) [/ta echest rollback <team> %CHEST% <backup#>](yellow) [to restore](gray)";
                private String listFooterForce = "[Use](gray) [/ta echest forcerollback <team> %CHEST% <backup#>](yellow) [to force restore](gray)";
                private String noBackups = "[No backups available for chest #%CHEST%](red)";

                @Generated
                public String getListHeader() {
                    return this.listHeader;
                }

                @Generated
                public String getListTitle() {
                    return this.listTitle;
                }

                @Generated
                public String getListTeam() {
                    return this.listTeam;
                }

                @Generated
                public String getListEntry() {
                    return this.listEntry;
                }

                @Generated
                public String getListFooterAdmin() {
                    return this.listFooterAdmin;
                }

                @Generated
                public String getListFooterForce() {
                    return this.listFooterForce;
                }

                @Generated
                public String getNoBackups() {
                    return this.noBackups;
                }

                @Generated
                private BackupSettings() {
                }
            }

            @Configuration
            public static class RollbackSettings {
                private String success = "[\u2713 Successfully rolled back Ender Chest #%CHEST%!](green)";
                private String successAdmin = "[\u2713 Successfully rolled back Ender Chest #%CHEST% for team %TEAM%!](green)";
                private String restoredFrom = "[Restored from:](gray) [%TIMESTAMP%](white) [(%TIMEAGO%)](gray)";
                private String failed = "[\u2717 Failed to rollback Ender Chest #%CHEST%!](red)";
                private String invalidBackup = "[Backup #%NUMBER% does not exist! Only %TOTAL% backup(s) available.](red)";
                private String broadcast = "[[!]](yellow bold) [Team Ender Chest #%CHEST% has been rolled back by %PLAYER%](yellow)";
                private String adminBroadcast = "[[!]](red bold) [ADMIN ALERT:](red) [Team Ender Chest #%CHEST% has been rolled back by an administrator](yellow)";
                private String forceWarning = "[\u26a0 FORCE ROLLBACK - Team was not notified](red bold)";

                @Generated
                public String getSuccess() {
                    return this.success;
                }

                @Generated
                public String getSuccessAdmin() {
                    return this.successAdmin;
                }

                @Generated
                public String getRestoredFrom() {
                    return this.restoredFrom;
                }

                @Generated
                public String getFailed() {
                    return this.failed;
                }

                @Generated
                public String getInvalidBackup() {
                    return this.invalidBackup;
                }

                @Generated
                public String getBroadcast() {
                    return this.broadcast;
                }

                @Generated
                public String getAdminBroadcast() {
                    return this.adminBroadcast;
                }

                @Generated
                public String getForceWarning() {
                    return this.forceWarning;
                }

                @Generated
                private RollbackSettings() {
                }
            }

            @Configuration
            public static class AllBackupSettings {
                private String success = "[\u2713 Successfully backed up all %COUNT% ender chest(s) for team %TEAM%!](green)";
                private String noChests = "[Team %TEAM% has no ender chests to backup.](yellow)";

                @Generated
                public String getSuccess() {
                    return this.success;
                }

                @Generated
                public String getNoChests() {
                    return this.noChests;
                }

                @Generated
                private AllBackupSettings() {
                }
            }

            @Configuration
            public static class RemoveRowSettings {
                private String success = "[\u2713 Removed %ROWS% row(s) from chest #%CHEST% for team %TEAM%](green)";
                private String newSize = "[New size: %NEW_ROWS% rows (%SLOTS% slots)](gray)";
                private String warning = "[\u26a0 Warning: Items in removed slots will be lost!](red)";
                private String invalid = "[Cannot remove %ROWS% rows! Chest #%CHEST% only has %CURRENT_ROWS% rows.](red)";
                private String minimum = "[Minimum is 1 row. Use](yellow) [/ta removechest %TEAM% %CHEST%](gold) [to delete the entire chest.](yellow)";

                @Generated
                public String getSuccess() {
                    return this.success;
                }

                @Generated
                public String getNewSize() {
                    return this.newSize;
                }

                @Generated
                public String getWarning() {
                    return this.warning;
                }

                @Generated
                public String getInvalid() {
                    return this.invalid;
                }

                @Generated
                public String getMinimum() {
                    return this.minimum;
                }

                @Generated
                private RemoveRowSettings() {
                }
            }
        }
    }

    @Configuration
    public static class CommandsSettings {
        @Comment(value={"/team Command Responses"})
        private List<String> teamHelp = List.of("&6CoreTeams usage:", "&3/team create <name>", "&3/team disband", "&3/team invite accept/deny/send <player>", "&3/team leave", "&3/team kick <player>", "&3/team info", "&3/team list", "&3/team prefix <prefix>", "&3/team transfer <player-name>", "&3/team ally [add|remove] <team-owner>", "&3/team enemy [add|remove] <team-owner>", "&3/team pvp", "&3/team [sethome|delhome|home]", "&3/team setwarp [name] - create or move a team warp", "&3/team warp [name] - teleport to a team warp", "&3/team warps - list team warps", "&3/team delwarp [name] - delete a team warp", "&3/team promote <player>", "&3/team demote <player>", "&3/team permissions add <permission>", "&3/team permissions remove <permission>", "&3/team echest [number]", "");
        @Comment(value={"/teamadmin Command Responses"})
        private List<String> adminHelp = List.of("[CoreTeams Admin usage:](gold)", "[/teamadmin save](dark_aqua)", "[/teamadmin reload](dark_aqua)", "[/teamadmin disband <team-owner>](dark_aqua)", "[/teamadmin about](dark_aqua)", "[/teamadmin see <team-name> <chest-number>](dark_aqua)", "[/teamadmin addechest <team-name> <rows|chest|doublechest>](dark_aqua)", "[/teamadmin removeechest <team-name> <chest-number>](dark_aqua)", "[/teamadmin listechests <team-name>](dark_aqua)", "[/teamadmin echest backups <team-name> <chest-number>](dark_aqua)", "[/teamadmin echest rollback <team-name> <chest-number> <backup#>](dark_aqua)", "[/teamadmin echest forcerollback <team-name> <chest-number> <backup#>](dark_aqua)", "[/teamadmin echest allbackup <team-name>](dark_aqua)", "[/teamadmin removerow <team-name> <chest-number> <rows>](dark_aqua)", "[/teamadmin removechest <team-name> <chest-number>](dark_aqua)");

        @Generated
        public List<String> getTeamHelp() {
            return this.teamHelp;
        }

        @Generated
        public List<String> getAdminHelp() {
            return this.adminHelp;
        }

        @Generated
        private CommandsSettings() {
        }
    }
}


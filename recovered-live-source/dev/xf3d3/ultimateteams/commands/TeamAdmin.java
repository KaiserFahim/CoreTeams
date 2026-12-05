/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.commands;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.api.events.TeamMemberJoinEvent;
import dev.xf3d3.ultimateteams.api.events.TeamTransferOwnershipEvent;
import dev.xf3d3.ultimateteams.commands.TeamCommand;
import dev.xf3d3.ultimateteams.commands.subCommands.TeamCreateSubCommand;
import dev.xf3d3.ultimateteams.commands.subCommands.TeamMotdSubCommand;
import dev.xf3d3.ultimateteams.commands.subCommands.TeamPrefixSubCommand;
import dev.xf3d3.ultimateteams.commands.subCommands.echest.TeamAdminEnderChestSubCommand;
import dev.xf3d3.ultimateteams.commands.subCommands.echest.TeamEnderChestRollbackSubCommand;
import dev.xf3d3.ultimateteams.commands.subCommands.echest.TeamEnderChestSubCommand;
import dev.xf3d3.ultimateteams.core.model.CoreModels;
import dev.xf3d3.ultimateteams.libraries.aikar.commands.BaseCommand;
import dev.xf3d3.ultimateteams.libraries.aikar.commands.annotation.CommandAlias;
import dev.xf3d3.ultimateteams.libraries.aikar.commands.annotation.CommandCompletion;
import dev.xf3d3.ultimateteams.libraries.aikar.commands.annotation.CommandPermission;
import dev.xf3d3.ultimateteams.libraries.aikar.commands.annotation.Default;
import dev.xf3d3.ultimateteams.libraries.aikar.commands.annotation.Subcommand;
import dev.xf3d3.ultimateteams.libraries.aikar.commands.annotation.Syntax;
import dev.xf3d3.ultimateteams.libraries.aikar.commands.annotation.Values;
import dev.xf3d3.ultimateteams.libraries.aikar.commands.bukkit.contexts.OnlinePlayer;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.libraries.minedown.adventure.MineDown;
import dev.xf3d3.ultimateteams.migrator.EchestsMigrator;
import dev.xf3d3.ultimateteams.migrator.Migrator;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.utils.Utils;
import java.lang.invoke.CallSite;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

@CommandAlias(value="teamadmin|ta")
public class TeamAdmin
extends BaseCommand {
    private static final String PLAYER_TO_KICK = "%KICKEDPLAYER%";
    private final UltimateTeams plugin;
    private Migrator migrator;
    private final TeamEnderChestSubCommand teamEnderChestSubCommand;
    private final TeamAdminEnderChestSubCommand teamAdminEnderChestSubCommand;

    public TeamAdmin(@NotNull UltimateTeams plugin) {
        this.plugin = plugin;
        this.teamEnderChestSubCommand = plugin.getTeamEnderChestSubCommand();
        this.teamAdminEnderChestSubCommand = plugin.getTeamAdminEnderChestSubCommand();
    }

    @Default
    @Subcommand(value="about")
    @CommandCompletion(value="@nothing")
    @CommandPermission(value="ultimateteams.admin.about")
    public void aboutSubcommand(CommandSender sender) {
        sender.sendMessage(Utils.Color("&3~~~~~~~~~~ &6&nCoreTeams&r &3~~~~~~~~~~"));
        sender.sendMessage(Utils.Color("&3Version: &6" + this.plugin.getDescription().getVersion()));
        sender.sendMessage(Utils.Color("&3Database Type: &6" + this.plugin.getSettings().getDatabase().getType().getDisplayName()));
        this.plugin.getMessageBroker().ifPresent(broker -> sender.sendMessage(Utils.Color("&3Broker Type: &6" + this.plugin.getSettings().getCrossServer().getBroker().getDisplayName())));
        sender.sendMessage(Utils.Color("&3Author: &6" + String.valueOf(this.plugin.getDescription().getAuthors())));
        sender.sendMessage(Utils.Color("&3Contributors: &6" + String.valueOf(this.plugin.getDescription().getContributors())));
        sender.sendMessage(Utils.Color("&3Description: &6" + this.plugin.getDescription().getDescription()));
        sender.sendMessage(Utils.Color("&3Website: https://ultimateteams.gitbook.io/ultimateteams-docs"));
        sender.sendMessage(Utils.Color("&6" + this.plugin.getDescription().getWebsite()));
        sender.sendMessage(Utils.Color("&3Discord: &6 https://discord.gg/qASBT4YcZE"));
        sender.sendMessage(Utils.Color("&3~~~~~~~~~~ &6&nCoreTeams&r &3~~~~~~~~~~"));
    }

    @Subcommand(value="reload")
    @CommandCompletion(value="@nothing")
    @CommandPermission(value="ultimateteams.admin.reload")
    public void reloadSubcommand(CommandSender sender) {
        sender.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getPluginReloadBegin(), new String[0]));
        this.plugin.runSync(task -> {
            this.plugin.loadConfigs();
            TeamCommand.updateBannedTagsList();
            TeamMotdSubCommand.motdRegex = Pattern.compile(this.plugin.getSettings().getTeam().getMotd().getRegex().getValue());
            TeamCreateSubCommand.teamNameRegex = Pattern.compile(this.plugin.getSettings().getTeam().getName().getRegex().getValue());
            TeamPrefixSubCommand.teamPrefixRegex = Pattern.compile(this.plugin.getSettings().getTeam().getPrefix().getRegex().getValue());
            sender.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getPluginReloadSuccessful(), new String[0]));
        });
    }

    @Subcommand(value="migrate")
    @CommandCompletion(value="@nothing")
    @CommandPermission(value="ultimateteams.admin.migrate")
    public void migrateSubcommand(CommandSender sender) {
        sender.sendMessage("Visit: https://ultimateteams.gitbook.io/ultimateteams-docs/setup/legacy-migration for a guida on how to migrate");
    }

    @Subcommand(value="migrate set")
    @CommandCompletion(value="<parameter> <value>")
    @CommandPermission(value="ultimateteams.admin.migrate")
    public void migrateSetSubcommand(CommandSender sender, String parameter, String value) {
        if (this.migrator == null) {
            this.migrator = new Migrator(this.plugin);
        }
        this.migrator.setParameter(parameter, value);
        sender.sendMessage(Utils.Color(String.format("Parameter %s set to %s", parameter, value)));
    }

    @Subcommand(value="migrate start")
    @CommandCompletion(value="<parameter> <value>")
    @CommandPermission(value="ultimateteams.admin.migrate")
    public void migrateStartSubcommand(CommandSender sender) {
        if (this.migrator == null) {
            sender.sendMessage(Utils.Color("&3Set migrator's parameters first!"));
            return;
        }
        this.migrator.startMigration();
    }

    @Subcommand(value="team disband")
    @CommandCompletion(value="@teams")
    @CommandPermission(value="ultimateteams.admin.team.disband")
    @Syntax(value="<teamName>")
    public void disbandSubcommand(CommandSender sender, @Values(value="@teams") String teamName) {
        this.plugin.getTeamStorageUtil().findTeamByName(teamName).ifPresentOrElse(team -> {
            if (!this.plugin.getSettings().getCrossServer().isEnable()) {
                this.plugin.runAsync(task -> this.plugin.getTeamStorageUtil().deleteTeamData(null, (Team)team));
                sender.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getDisband().getSuccessful(), new String[0]));
                return;
            }
            Bukkit.getOnlinePlayers().stream().findAny().ifPresentOrElse(randomPlayer -> this.plugin.runAsync(task -> this.plugin.getTeamStorageUtil().deleteTeamData((Player)randomPlayer, (Team)team)), () -> this.plugin.runAsync(task -> this.plugin.getTeamStorageUtil().deleteTeamData(null, (Team)team)));
        }, () -> sender.sendMessage(MineDown.parse(this.plugin.getMessages().getAdmin().getDisband().getFailure(), new String[0])));
    }

    @Subcommand(value="team join")
    @CommandCompletion(value="@players @teams @nothing")
    @CommandPermission(value="ultimateteams.admin.team.join")
    @Syntax(value="<Player> <teamName>")
    public void teamJoinSubCommand(CommandSender sender, OnlinePlayer user, @Values(value="@teams") String teamName) {
        Player player = user.getPlayer();
        if (this.plugin.getTeamStorageUtil().findTeamByMember(player.getUniqueId()).isPresent()) {
            sender.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getInvite().getInvitedAlreadyInTeam(), new String[0]));
            return;
        }
        this.plugin.getTeamStorageUtil().findTeamByName(teamName).ifPresentOrElse(team -> {
            if (!new TeamMemberJoinEvent(player, (Team)team, TeamMemberJoinEvent.JoinReason.ADMIN_ACTION).callEvent()) {
                return;
            }
            this.plugin.getTeamStorageUtil().addTeamMember((Team)team, player, sender.hasPermission("ultimateteams.bypass.memberlimit"));
            sender.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getJoin().getSuccessful().replace("%TEAM%", team.getName()), new String[0]));
            team.sendTeamMessage(MineDown.parse(this.plugin.getMessages().getTeam().getJoin().getBroadcastChat().replace("%PLAYER%", player.getName()).replace("%TEAM%", Utils.Color(team.getName())), new String[0]));
        }, () -> sender.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getJoin().getFailed().replace("%TEAM%", teamName), new String[0])));
    }

    @Subcommand(value="team transfer")
    @CommandCompletion(value="@teams @onlineUsers @nothing")
    @CommandPermission(value="ultimateteams.admin.team.transfer")
    @Syntax(value="<team> <player>")
    public void teamTransferSubCommand(CommandSender sender, @Values(value="@teams") String teamName, @Values(value="@onlineUsers") OfflinePlayer user) {
        if (!user.hasPlayedBefore() || user.getName() == null) {
            sender.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getPlayerNotFound(), new String[0]));
            return;
        }
        this.plugin.getTeamStorageUtil().findTeamByName(teamName).ifPresentOrElse(team -> {
            if (!team.getMembers().containsKey(user.getUniqueId())) {
                sender.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getTransfer().getFailureNotSameTeam(), new String[0]));
                return;
            }
            if (!new TeamTransferOwnershipEvent(team.getOwner(), user.getUniqueId(), (Team)team).callEvent()) {
                return;
            }
            this.plugin.getTeamStorageUtil().transferTeamOwner((Team)team, user.getUniqueId());
            sender.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getTransfer().getSuccessful().replace("%PLAYER%", user.getName()), new String[0]));
            if (user.isOnline() && user.getPlayer() != null) {
                user.getPlayer().sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getTransfer().getNewOwnerMessage().replace("%TEAM%", team.getName()), new String[0]));
            }
        }, () -> sender.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getTeamNotFound(), new String[0])));
    }

    @Subcommand(value="logs")
    @CommandPermission(value="ultimateteams.admin.audit")
    public void logs(CommandSender sender) {
        if (sender instanceof Player) {
            Player player = (Player)sender;
            this.plugin.getCoreGuiService().openAdminHome(player);
        } else {
            this.plugin.getAuditService().query(CoreModels.AuditFilter.newest(20, 0)).forEach(e -> sender.sendMessage(e.createdAt() + " " + String.valueOf((Object)e.category()) + " " + e.action() + " " + String.valueOf((Object)e.outcome()) + " team=" + e.teamName()));
        }
    }

    @Subcommand(value="logs team")
    @CommandCompletion(value="@teams")
    @CommandPermission(value="ultimateteams.admin.audit.team")
    public void logsTeam(CommandSender sender, @Values(value="@teams") String name) {
        this.plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team -> {
            if (sender instanceof Player) {
                Player p = (Player)sender;
                this.plugin.getCoreGuiService().openAudit(p, new CoreModels.AuditFilter(team.getId(), null, null, null, null, null, 0L, 45, 0), 0);
            }
        });
    }

    @Subcommand(value="logs player")
    @CommandPermission(value="ultimateteams.admin.audit.player")
    public void logsPlayer(CommandSender sender, OfflinePlayer target) {
        if (sender instanceof Player) {
            Player p = (Player)sender;
            this.plugin.getCoreGuiService().openAudit(p, new CoreModels.AuditFilter(null, target.getUniqueId(), null, null, null, null, 0L, 45, 0), 0);
        }
    }

    @Subcommand(value="logs category")
    @CommandPermission(value="ultimateteams.admin.audit.global")
    public void logsCategory(CommandSender sender, String value) {
        if (sender instanceof Player) {
            Player p = (Player)sender;
            try {
                this.plugin.getCoreGuiService().openAudit(p, new CoreModels.AuditFilter(null, null, CoreModels.Category.valueOf(value.toUpperCase()), null, null, null, 0L, 45, 0), 0);
            }
            catch (IllegalArgumentException ex) {
                sender.sendMessage("Unknown category");
            }
        }
    }

    @Subcommand(value="logs severity")
    @CommandPermission(value="ultimateteams.admin.audit.global")
    public void logsSeverity(CommandSender sender, String value) {
        try {
            this.showAudit(sender, new CoreModels.AuditFilter(null, null, null, CoreModels.Severity.valueOf(value.toUpperCase()), null, null, 0L, 45, 0));
        }
        catch (IllegalArgumentException ex) {
            sender.sendMessage("Unknown severity. Use INFO, WARN, or CRITICAL.");
        }
    }

    @Subcommand(value="logs action")
    @CommandPermission(value="ultimateteams.admin.audit.global")
    public void logsAction(CommandSender sender, String value) {
        this.showAudit(sender, new CoreModels.AuditFilter(null, null, null, null, null, value.toUpperCase(), 0L, 45, 0));
    }

    @Subcommand(value="logs since")
    @CommandPermission(value="ultimateteams.admin.audit.global")
    public void logsSince(CommandSender sender, String duration) {
        try {
            this.showAudit(sender, new CoreModels.AuditFilter(null, null, null, null, null, null, System.currentTimeMillis() - TeamAdmin.parseDurationMillis(duration), 45, 0));
        }
        catch (IllegalArgumentException ex) {
            sender.sendMessage(ex.getMessage());
        }
    }

    @Subcommand(value="inspect team")
    @CommandCompletion(value="@teams")
    @CommandPermission(value="ultimateteams.admin.audit.team")
    public void inspectTeam(CommandSender sender, @Values(value="@teams") String name) {
        if (sender instanceof Player) {
            Player p = (Player)sender;
            this.plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team -> this.plugin.getCoreGuiService().openTeamInspection(p, (Team)team));
        }
    }

    @Subcommand(value="inspect player")
    @CommandPermission(value="ultimateteams.admin.audit.player")
    public void inspectPlayer(CommandSender sender, OfflinePlayer target) {
        if (sender instanceof Player) {
            Player p = (Player)sender;
            this.plugin.getCoreGuiService().openPlayerInspection(p, target);
        }
    }

    @Subcommand(value="prestige")
    @CommandCompletion(value="@teams info")
    @CommandPermission(value="ultimateteams.admin.prestige.view")
    public void prestigeInfo(CommandSender sender, @Values(value="@teams") String name, String action) {
        this.plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team -> {
            CoreModels.Progress progress = this.plugin.getPrestigeService().progress((Team)team);
            sender.sendMessage("Team " + team.getName() + ": Prestige " + progress.prestige() + ", bank " + String.valueOf(progress.bankBalance()));
        });
    }

    @Subcommand(value="prestige set")
    @CommandCompletion(value="@teams <level> <reason>")
    @CommandPermission(value="ultimateteams.admin.prestige.set")
    public void prestigeSet(CommandSender sender, @Values(value="@teams") String name, int level, String reason) {
        this.plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team -> {
            int current = this.plugin.getPrestigeService().progress((Team)team).prestige();
            this.confirmOrRun(sender, "ultimateteams.admin.prestige.set", "Set team Prestige", team.getName(), "P" + current, "P" + level, "Changes limits and progression state", () -> this.plugin.getCoreAdminService().setPrestige(sender, (Team)team, level, reason, ok -> {
                if (ok.booleanValue()) {
                    this.plugin.getStorageAuditService().applyTier((Team)team);
                }
                sender.sendMessage(ok != false ? "Prestige updated." : "Prestige update failed.");
            }));
        });
    }

    @Subcommand(value="prestige add")
    @CommandCompletion(value="@teams <levels> <reason>")
    @CommandPermission(value="ultimateteams.admin.prestige.add")
    public void prestigeAdd(CommandSender sender, @Values(value="@teams") String name, int levels, String reason) {
        this.plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team -> {
            int target = Math.min(this.plugin.getCoreConfig().maximumLevel(), this.plugin.getPrestigeService().progress((Team)team).prestige() + levels);
            this.plugin.getCoreAdminService().setPrestige(sender, (Team)team, target, reason, ok -> {
                if (ok.booleanValue()) {
                    this.plugin.getStorageAuditService().applyTier((Team)team);
                }
                sender.sendMessage(ok != false ? "Prestige updated." : "Prestige update failed.");
            });
        });
    }

    @Subcommand(value="prestige remove")
    @CommandCompletion(value="@teams <levels> <reason>")
    @CommandPermission(value="ultimateteams.admin.prestige.remove")
    public void prestigeRemove(CommandSender sender, @Values(value="@teams") String name, int levels, String reason) {
        this.plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team -> {
            int current = this.plugin.getPrestigeService().progress((Team)team).prestige();
            int target = Math.max(this.plugin.getCoreConfig().defaultLevel(), current - levels);
            this.confirmOrRun(sender, "ultimateteams.admin.prestige.remove", "Remove team Prestige", team.getName(), "P" + current, "P" + target, "Reduces unlocked team limits", () -> this.plugin.getCoreAdminService().setPrestige(sender, (Team)team, target, reason, ok -> {
                if (ok.booleanValue()) {
                    this.plugin.getStorageAuditService().applyTier((Team)team);
                }
                sender.sendMessage(ok != false ? "Prestige updated." : "Prestige update failed.");
            }));
        });
    }

    @Subcommand(value="points add")
    @CommandCompletion(value="@teams <amount> <reason>")
    @CommandPermission(value="ultimateteams.admin.points.add")
    public void pointsAdd(CommandSender sender, @Values(value="@teams") String name, long amount, String reason) {
        this.plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team -> this.plugin.getPointsService().add((Team)team, amount, false, "ADMIN", UUID.randomUUID().toString(), reason, sender, ok -> sender.sendMessage(ok != false ? "Points added." : "Point change failed.")));
    }

    @Subcommand(value="points remove")
    @CommandCompletion(value="@teams <amount> <reason>")
    @CommandPermission(value="ultimateteams.admin.points.remove")
    public void pointsRemove(CommandSender sender, @Values(value="@teams") String name, long amount, String reason) {
        this.plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team -> this.plugin.getPointsService().add((Team)team, -Math.abs(amount), false, "ADMIN", UUID.randomUUID().toString(), reason, sender, ok -> sender.sendMessage(ok != false ? "Points removed." : "Point change failed.")));
    }

    @Subcommand(value="objective complete")
    @CommandCompletion(value="@teams <objective-id>")
    @CommandPermission(value="ultimateteams.admin.objective.complete")
    public void objectiveComplete(CommandSender sender, @Values(value="@teams") String name, String objective) {
        this.plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team -> this.plugin.getObjectiveService().complete((Team)team, objective, "admin:" + String.valueOf(UUID.randomUUID()), sender, ok -> sender.sendMessage(ok != false ? "Objective completed." : "Objective completion denied.")));
    }

    @Subcommand(value="objective revoke")
    @CommandCompletion(value="@teams <objective-id> <reason>")
    @CommandPermission(value="ultimateteams.admin.objective.revoke")
    public void objectiveRevoke(CommandSender sender, @Values(value="@teams") String name, String objective, String reason) {
        this.plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team -> this.confirmOrRun(sender, "ultimateteams.admin.objective.revoke", "Revoke objective", team.getName(), objective, "Not completed", "Removes objective completion state", () -> this.plugin.getCoreAdminService().revokeObjective(sender, (Team)team, objective, reason, ok -> sender.sendMessage(ok != false ? "Objective revoked." : "Objective not found."))));
    }

    @Subcommand(value="bank info")
    @CommandCompletion(value="@teams")
    @CommandPermission(value="ultimateteams.admin.audit.finance")
    public void bankInfo(CommandSender sender, @Values(value="@teams") String name) {
        this.plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team -> {
            CoreModels.Progress p = this.plugin.getPrestigeService().progress((Team)team);
            sender.sendMessage(team.getName() + " bank: " + String.valueOf(p.bankBalance()) + " / " + String.valueOf(this.plugin.getPrestigeService().bankCapacity(p)));
        });
    }

    @Subcommand(value="bank add")
    @CommandCompletion(value="@teams <amount> <reason>")
    @CommandPermission(value="ultimateteams.admin.bank.adjust")
    public void bankAdd(CommandSender sender, @Values(value="@teams") String name, double amount, String reason) {
        this.plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team -> this.plugin.getCoreAdminService().adjustBank(sender, (Team)team, BigDecimal.valueOf(Math.abs(amount)), reason, ok -> sender.sendMessage(ok != false ? "Bank credited." : "Bank change failed.")));
    }

    @Subcommand(value="bank remove")
    @CommandCompletion(value="@teams <amount> <reason>")
    @CommandPermission(value="ultimateteams.admin.bank.adjust")
    public void bankRemove(CommandSender sender, @Values(value="@teams") String name, double amount, String reason) {
        this.plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team -> {
            BigDecimal before = this.plugin.getPrestigeService().progress((Team)team).bankBalance();
            BigDecimal debit = BigDecimal.valueOf(Math.abs(amount));
            this.confirmOrRun(sender, "ultimateteams.admin.bank.adjust", "Debit team bank", team.getName(), before.toPlainString(), before.subtract(debit).toPlainString(), "Removes " + debit.toPlainString() + " from the authoritative team bank", () -> this.plugin.getCoreAdminService().adjustBank(sender, (Team)team, debit.negate(), reason, ok -> sender.sendMessage(ok != false ? "Bank debited." : "Bank change failed.")));
        });
    }

    @Subcommand(value="reward retry")
    @CommandPermission(value="ultimateteams.admin.reward.retry")
    public void rewardRetry(CommandSender sender, String jobId) {
        this.confirmOrRun(sender, "ultimateteams.admin.reward.retry", "Retry external reward", jobId, "FAILED / UNKNOWN", "PENDING then dispatch", "May execute a third-party economy command", () -> this.plugin.getPrestigeService().retryReward(sender, jobId, ok -> sender.sendMessage(ok != false ? "Reward retry dispatched." : "Reward is not retryable or does not exist.")));
    }

    @Subcommand(value="reward resolve")
    @CommandPermission(value="ultimateteams.admin.reward.resolve")
    public void rewardResolve(CommandSender sender, String jobId) {
        this.confirmOrRun(sender, "ultimateteams.admin.reward.resolve", "Resolve reward manually", jobId, "Unresolved", "MANUALLY_RESOLVED", "Suppresses future retry without dispatching value", () -> this.plugin.getPrestigeService().resolveReward(sender, jobId, ok -> sender.sendMessage(ok != false ? "Reward marked manually resolved." : "Reward is not resolvable or does not exist.")));
    }

    @Subcommand(value="reward list")
    @CommandCompletion(value="@teams")
    @CommandPermission(value="ultimateteams.admin.audit.rewards")
    public void rewardList(CommandSender sender, @Values(value="@teams") String name) {
        this.plugin.getTeamStorageUtil().findTeamByName(name).ifPresentOrElse(team -> this.plugin.runAsync(task -> {
            ArrayList<CallSite> lines = new ArrayList<CallSite>();
            try (Connection c = this.plugin.getCoreRepository().connection();
                 PreparedStatement s = c.prepareStatement("SELECT id,prestige_level,reward_key,status,error_message FROM coreteams_reward_jobs WHERE team_id=? ORDER BY created_at DESC LIMIT 20");){
                s.setInt(1, team.getId());
                try (ResultSet r = s.executeQuery();){
                    while (r.next()) {
                        lines.add((CallSite)((Object)(r.getString(1) + " P" + r.getInt(2) + " " + r.getString(3) + " " + r.getString(4) + (String)(r.getString(5) == null ? "" : " error=" + r.getString(5)))));
                    }
                }
            }
            catch (Exception ex) {
                lines.add((CallSite)((Object)("Reward query failed: " + ex.getMessage())));
            }
            this.plugin.runSync(sync -> {
                sender.sendMessage("Reward jobs for " + team.getName() + ":");
                if (lines.isEmpty()) {
                    sender.sendMessage("No reward jobs found.");
                } else {
                    lines.forEach(arg_0 -> ((CommandSender)sender).sendMessage(arg_0));
                }
            });
        }), () -> sender.sendMessage("Team not found."));
    }

    @Subcommand(value="season info")
    @CommandPermission(value="ultimateteams.admin.season.manage")
    public void seasonInfo(CommandSender sender) {
        sender.sendMessage("Current season: " + this.plugin.getCoreConfig().currentSeason());
    }

    @Subcommand(value="season start")
    @CommandPermission(value="ultimateteams.admin.season.manage")
    public void seasonStart(CommandSender sender, String id) {
        this.plugin.runAsync(task -> {
            boolean archived = false;
            try (Connection c = this.plugin.getCoreRepository().connection();
                 PreparedStatement s = c.prepareStatement("SELECT season_id FROM coreteams_season_runs WHERE season_id=?");){
                s.setString(1, id);
                try (ResultSet r = s.executeQuery();){
                    archived = r.next();
                }
            }
            catch (Exception ex) {
                this.plugin.runSync(sync -> sender.sendMessage("Could not validate season ID."));
                return;
            }
            boolean used = archived;
            this.plugin.runSync(sync -> {
                if (used) {
                    sender.sendMessage("That season ID was already archived and cannot be reused.");
                    return;
                }
                try {
                    this.plugin.getCoreConfig().setCurrentSeason(id);
                    sender.sendMessage("Season started: " + id);
                    this.plugin.runAsync(audit -> this.plugin.getAuditService().log(CoreModels.Category.ADMIN, "SEASON_STARTED", CoreModels.Outcome.SUCCESS, CoreModels.Severity.WARN, sender, null, null, UUID.randomUUID().toString(), "{\"season\":\"" + id + "\"}", null, null));
                }
                catch (Exception ex) {
                    sender.sendMessage("Could not start season: " + ex.getMessage());
                }
            });
        });
    }

    @Subcommand(value="season end")
    @CommandPermission(value="ultimateteams.admin.season.manage")
    public void seasonEnd(CommandSender sender) {
        this.confirmOrRun(sender, "ultimateteams.admin.season.manage", "End and archive season", this.plugin.getCoreConfig().currentSeason(), "Active season", "Archived with zeroed season state", "Resets all season points and objective progress", () -> this.plugin.getSeasonService().archiveAndReset(sender, ok -> sender.sendMessage(ok != false ? "Season archived and ended." : "Season end failed.")));
    }

    @Subcommand(value="season preview")
    @CommandPermission(value="ultimateteams.admin.season.manage")
    public void seasonPreview(CommandSender sender) {
        this.plugin.runAsync(task -> {
            try (Connection c = this.plugin.getCoreRepository().connection();
                 PreparedStatement s = c.prepareStatement("SELECT COUNT(*),COALESCE(SUM(season_points),0) FROM coreteams_progress");
                 ResultSet r = s.executeQuery();){
                r.next();
                int teams = r.getInt(1);
                long points = r.getLong(2);
                this.plugin.runSync(sync -> sender.sendMessage("Reset preview: " + teams + " teams, " + points + " season points; archive ID " + this.plugin.getCoreConfig().currentSeason()));
            }
            catch (Exception ex) {
                this.plugin.runSync(sync -> sender.sendMessage("Preview failed: " + ex.getMessage()));
            }
        });
    }

    @Subcommand(value="season reset")
    @CommandPermission(value="ultimateteams.admin.season.manage")
    public void seasonReset(CommandSender sender) {
        this.confirmOrRun(sender, "ultimateteams.admin.season.manage", "Reset season", this.plugin.getCoreConfig().currentSeason(), "Current season data", "Archived then zeroed", "Resets all season points and objective progress", () -> this.plugin.getSeasonService().archiveAndReset(sender, ok -> sender.sendMessage(ok != false ? "Season archived and reset." : "Season reset failed or was already archived.")));
    }

    @Subcommand(value="integrity")
    @CommandPermission(value="ultimateteams.admin.audit")
    public void integrity(CommandSender sender) {
        int issues = 0;
        for (Team team : this.plugin.getTeamStorageUtil().getTeams()) {
            List<String> found = this.plugin.getIntegrityService().check(team);
            for (String issue : found) {
                sender.sendMessage(team.getName() + ": " + issue);
            }
            issues += found.size();
        }
        sender.sendMessage("Integrity scan complete: " + issues + " issue(s).");
    }

    @Subcommand(value="integrity team")
    @CommandCompletion(value="@teams")
    @CommandPermission(value="ultimateteams.admin.audit.team")
    public void integrityTeam(CommandSender sender, @Values(value="@teams") String name) {
        this.plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team -> {
            List<String> issues = this.plugin.getIntegrityService().check((Team)team);
            if (issues.isEmpty()) {
                sender.sendMessage("No integrity issues.");
            } else {
                issues.forEach(arg_0 -> ((CommandSender)sender).sendMessage(arg_0));
            }
        });
    }

    private void confirmOrRun(CommandSender sender, String permission, String action, String target, String current, String next, String impact, Runnable confirmed) {
        if (sender instanceof Player) {
            Player player = (Player)sender;
            this.plugin.getAdminConfirmationService().request(player, permission, action, target, current, next, impact, confirmed);
        } else {
            confirmed.run();
        }
    }

    private void showAudit(CommandSender sender, CoreModels.AuditFilter filter) {
        if (sender instanceof Player) {
            Player player = (Player)sender;
            this.plugin.getCoreGuiService().openAudit(player, filter, 0);
            return;
        }
        this.plugin.runAsync(task -> {
            List<CoreModels.AuditEvent> events = this.plugin.getAuditService().query(filter);
            this.plugin.runSync(sync -> {
                if (events.isEmpty()) {
                    sender.sendMessage("No matching audit events.");
                } else {
                    events.forEach(e -> sender.sendMessage(e.createdAt() + " " + String.valueOf((Object)e.severity()) + " " + String.valueOf((Object)e.category()) + " " + e.action() + " " + String.valueOf((Object)e.outcome()) + " team=" + e.teamName()));
                }
            });
        });
    }

    private static long parseDurationMillis(String value) {
        Matcher matcher = Pattern.compile("(?i)^(\\d+)(m|h|d|w)$").matcher(value);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Invalid duration. Examples: 30m, 12h, 7d, 4w.");
        }
        long amount = Long.parseLong(matcher.group(1));
        long unit = switch (matcher.group(2).toLowerCase()) {
            case "m" -> 60000L;
            case "h" -> 3600000L;
            case "d" -> 86400000L;
            default -> 604800000L;
        };
        try {
            return Math.multiplyExact(amount, unit);
        }
        catch (ArithmeticException ex) {
            throw new IllegalArgumentException("Duration is too large.");
        }
    }

    @Subcommand(value="echest add")
    @CommandCompletion(value="@teams 1-6|chest|doublechest @nothing")
    @CommandPermission(value="ultimateteams.admin.echest.add")
    @Syntax(value="<team-name> <rows|chest|doublechest>")
    public void addEnderChestSubCommand(CommandSender sender, @Values(value="@teams") String teamName, String rowsOrType) {
        this.teamAdminEnderChestSubCommand.addEnderChest(sender, teamName, rowsOrType);
    }

    @Subcommand(value="echest remove")
    @CommandCompletion(value="@teams <chest-number> @nothing")
    @CommandPermission(value="ultimateteams.admin.echest.remove")
    @Syntax(value="<team-name> <chest-number>")
    public void removeEnderChestSubCommand(CommandSender sender, @Values(value="@teams") String teamName, int chestNumber) {
        this.teamAdminEnderChestSubCommand.removeEnderChest(sender, teamName, chestNumber);
    }

    @Subcommand(value="echest list")
    @CommandCompletion(value="@teams @nothing")
    @CommandPermission(value="ultimateteams.admin.echest.list")
    @Syntax(value="<team-name>")
    public void listEnderChestsSubCommand(CommandSender sender, @Values(value="@teams") String teamName) {
        this.teamAdminEnderChestSubCommand.listEnderChests(sender, teamName);
    }

    @Subcommand(value="echest see")
    @CommandCompletion(value="@teams <chest-number> @nothing")
    @CommandPermission(value="ultimateteams.admin.echest.see")
    @Syntax(value="<team-name> <chest-number>")
    public void seeEnderChestSubCommand(CommandSender sender, @Values(value="@teams") String teamName, int chestNumber) {
        this.teamAdminEnderChestSubCommand.seeEnderChest(sender, teamName, chestNumber);
    }

    @Subcommand(value="echest backups")
    @CommandCompletion(value="@teams <chest-number> @nothing")
    @CommandPermission(value="ultimateteams.admin.echest.rollback")
    @Syntax(value="<team-name> <chest-number>")
    public void echestBackupsSubCommand(CommandSender sender, @Values(value="@teams") String teamName, int chestNumber) {
        new TeamEnderChestRollbackSubCommand(this.plugin).listBackupsAdmin(sender, teamName, chestNumber);
    }

    @Subcommand(value="echest rollback")
    @CommandCompletion(value="@teams <chest-number> <backup#> @nothing")
    @CommandPermission(value="ultimateteams.admin.echest.rollback")
    @Syntax(value="<team-name> <chest-number> <backup-number>")
    public void echestRollbackSubCommand(CommandSender sender, @Values(value="@teams") String teamName, int chestNumber, int backupNumber) {
        this.confirmOrRun(sender, "ultimateteams.admin.echest.rollback", "Rollback Team Vault", teamName + " chest #" + chestNumber, "Current contents", "Backup #" + backupNumber, "Overwrites the shared container contents", () -> new TeamEnderChestRollbackSubCommand(this.plugin).rollbackChestAdmin(sender, teamName, chestNumber, backupNumber, false));
    }

    @Subcommand(value="echest forcerollback")
    @CommandCompletion(value="@teams <chest-number> <backup#> @nothing")
    @CommandPermission(value="ultimateteams.admin.echest.rollback")
    @Syntax(value="<team-name> <chest-number> <backup-number>")
    public void echestForceRollbackSubCommand(CommandSender sender, @Values(value="@teams") String teamName, int chestNumber, int backupNumber) {
        this.confirmOrRun(sender, "ultimateteams.admin.echest.rollback", "Force rollback Team Vault", teamName + " chest #" + chestNumber, "Current contents", "Backup #" + backupNumber, "Overwrites contents without notifying team members", () -> new TeamEnderChestRollbackSubCommand(this.plugin).rollbackChestAdmin(sender, teamName, chestNumber, backupNumber, true));
    }

    @Subcommand(value="echest backupall")
    @CommandCompletion(value="@teams @nothing")
    @CommandPermission(value="ultimateteams.admin.echest.backup")
    @Syntax(value="<team-name>")
    public void echestAllBackupSubCommand(CommandSender sender, @Values(value="@teams") String teamName) {
        this.teamAdminEnderChestSubCommand.backupAllChests(sender, teamName);
    }

    @Subcommand(value="echest removerow")
    @CommandCompletion(value="@teams <chest-number> <rows> @nothing")
    @CommandPermission(value="ultimateteams.admin.echest.remove")
    @Syntax(value="<team-name> <chest-number> <rows-to-remove>")
    public void removeRowSubCommand(CommandSender sender, @Values(value="@teams") String teamName, int chestNumber, int rowsToRemove) {
        this.teamAdminEnderChestSubCommand.removeRows(sender, teamName, chestNumber, rowsToRemove);
    }

    @Subcommand(value="echest removechest")
    @CommandCompletion(value="@teams <chest-number> @nothing")
    @CommandPermission(value="ultimateteams.admin.echest.remove")
    @Syntax(value="<team-name> <chest-number>")
    public void removeChestSubCommand(CommandSender sender, @Values(value="@teams") String teamName, int chestNumber) {
        this.teamAdminEnderChestSubCommand.removeEnderChest(sender, teamName, chestNumber);
    }

    @Subcommand(value="echest migrate")
    @CommandCompletion(value="@nothing")
    @CommandPermission(value="ultimateteams.admin.echest.migrate")
    public void migrateChestSubCommand(CommandSender sender) {
        sender.sendMessage(MineDown.parse("Use [/ta echest migrate start](bold) to start the migrator. This will migrate all the enderchest to the new format", new String[0]));
    }

    @Subcommand(value="echest migrate start")
    @CommandCompletion(value="@nothing")
    @CommandPermission(value="ultimateteams.admin.echest.migrate")
    public void migrateStartChestSubCommand(CommandSender sender) {
        new EchestsMigrator(this.plugin, sender);
    }
}


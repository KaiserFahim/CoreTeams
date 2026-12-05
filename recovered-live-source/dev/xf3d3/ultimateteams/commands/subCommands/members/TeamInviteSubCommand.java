/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.commands.subCommands.members;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.api.events.TeamMemberJoinEvent;
import dev.xf3d3.ultimateteams.core.model.CoreModels;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.libraries.minedown.adventure.MineDown;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.models.TeamInvite;
import dev.xf3d3.ultimateteams.utils.Utils;
import java.math.BigDecimal;
import java.util.Optional;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TeamInviteSubCommand {
    private static final String INVITED_PLAYER = "%INVITED%";
    public static final String PLAYER_PLACEHOLDER = "%PLAYER%";
    public static final String TEAM_PLACEHOLDER = "%TEAM%";
    private final UltimateTeams plugin;

    public TeamInviteSubCommand(@NotNull UltimateTeams plugin) {
        this.plugin = plugin;
    }

    public void teamInviteSendSubCommand(CommandSender sender, String inviteeName) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getPlayerOnlyCommand(), new String[0]));
            return;
        }
        Player player = (Player)sender;
        OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer((String)inviteeName);
        this.plugin.getTeamStorageUtil().findTeamByMember(player.getUniqueId()).ifPresentOrElse(team -> {
            if (!(this.plugin.getTeamStorageUtil().isTeamOwner(player) || this.plugin.getTeamStorageUtil().isTeamManager(player) && team.hasPermission(Team.Permission.INVITE))) {
                sender.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getNoPermission(), new String[0]));
                return;
            }
            if (offlinePlayer.getUniqueId().toString().equals(player.getUniqueId().toString())) {
                sender.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getInvite().getSelfError(), new String[0]));
                return;
            }
            if (this.plugin.getTeamStorageUtil().findTeamByMember(offlinePlayer.getUniqueId()).isPresent()) {
                sender.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getInvite().getInvitedAlreadyInTeam().replace(INVITED_PLAYER, inviteeName), new String[0]));
                return;
            }
            if (this.plugin.getTeamInviteUtil().hasInvitee(offlinePlayer.getUniqueId())) {
                player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getInvite().getFailed().replaceAll(INVITED_PLAYER, inviteeName), new String[0]));
                return;
            }
            CoreModels.Progress progress = this.plugin.getPrestigeService().progress((Team)team);
            if (this.plugin.getSettings().getEconomy().getTeamJoinFee().isEnabled() && team.getJoin_fee() > 0.0 && this.plugin.getCoreConfig().capacityEnabled() && progress.bankBalance().add(BigDecimal.valueOf(team.getJoin_fee())).compareTo(this.plugin.getPrestigeService().bankCapacity(progress)) > 0) {
                player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getInvite().getFeeWillExceedLimit().replace("%LIMIT%", String.valueOf(this.plugin.getPrestigeService().bankCapacity(progress))).replace("%CURRENCY%", this.plugin.getEconomyHook().getCurrencyNamePlural()), new String[0]));
                return;
            }
            int maxMembers = this.plugin.getPrestigeService().memberLimit(this.plugin.getPrestigeService().progress((Team)team));
            if (team.getMembers().size() >= maxMembers) {
                player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getInvite().getMaxSizeReached().replace("%LIMIT%", String.valueOf(maxMembers)), new String[0]));
                return;
            }
            this.plugin.getUsersStorageUtil().getPlayer(offlinePlayer.getUniqueId()).thenAccept(invitedTeamPlayer -> {
                if (!invitedTeamPlayer.getPreferences().isAcceptInvitations()) {
                    player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getInvite().getErrorInvitesDisabled().replace("%NAME%", inviteeName), new String[0]));
                    return;
                }
                boolean invited = this.plugin.getTeamInviteUtil().createInvite(team.getId(), player, offlinePlayer.getUniqueId());
                if (invited) {
                    player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getInvite().getSuccessful().replace(INVITED_PLAYER, inviteeName), new String[0]));
                    Optional.ofNullable(offlinePlayer.getPlayer()).ifPresent(invitedPlayer -> invitedPlayer.sendMessage(MineDown.parse(String.join((CharSequence)"\n", this.plugin.getMessages().getTeam().getInvite().getReceivedMessage()).replace(TEAM_PLACEHOLDER, team.getName()).replace("%INVITER%", player.getName()).replace("%FEE%", String.valueOf(team.getJoin_fee())).replace("%CURRENCY_NAME%", this.plugin.getEconomyHook() != null ? this.plugin.getEconomyHook().getCurrencyNamePlural() : "$"), new String[0])));
                } else {
                    player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getInvite().getFailed().replace(INVITED_PLAYER, inviteeName), new String[0]));
                }
            });
        }, () -> sender.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getInfo().getNotInTeam(), new String[0])));
    }

    public void teamInviteDenySubCommand(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getPlayerOnlyCommand(), new String[0]));
            return;
        }
        Player player = (Player)sender;
        if (!this.plugin.getTeamInviteUtil().hasInvitee(player.getUniqueId())) {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getInvite().getDenyFail(), new String[0]));
            return;
        }
        if (this.plugin.getTeamInviteUtil().declineInvite(player)) {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getInvite().getDenied(), new String[0]));
        } else {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getInvite().getDenyFail(), new String[0]));
        }
    }

    public void teamInviteAcceptSubCommand(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getPlayerOnlyCommand(), new String[0]));
            return;
        }
        Player player = (Player)sender;
        if (!this.plugin.getTeamInviteUtil().hasInvitee(player.getUniqueId())) {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getJoin().getFailedNoInvite(), new String[0]));
            return;
        }
        this.plugin.getTeamInviteUtil().getInvite(player.getUniqueId()).ifPresentOrElse(invite -> this.plugin.getTeamStorageUtil().findTeamByMember(invite.getInviter()).ifPresentOrElse(team -> {
            int memberLimit = this.plugin.getPrestigeService().memberLimit(this.plugin.getPrestigeService().progress((Team)team));
            if (team.getMembers().size() >= memberLimit) {
                player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getInvite().getMaxSizeReached().replace("%LIMIT%", String.valueOf(memberLimit)), new String[0]));
                return;
            }
            if (this.plugin.getSettings().getEconomy().getTeamJoinFee().isEnabled() && team.getJoin_fee() > 0.0) {
                this.plugin.getCoreBankService().deposit(player, (Team)team, BigDecimal.valueOf(team.getJoin_fee()), result -> {
                    if (!result.success()) {
                        player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getFee().getCantJoinNotEnoughMoney().replace(TEAM_PLACEHOLDER, team.getName()).replace("%AMOUNT%", String.valueOf(team.getJoin_fee())), new String[0]));
                        return;
                    }
                    team.sendTeamMessage(MineDown.parse(this.plugin.getMessages().getTeam().getFee().getFeeDeposited().replace(PLAYER_PLACEHOLDER, player.getName()).replace("%AMOUNT%", String.valueOf(team.getJoin_fee())), new String[0]));
                    if (!this.completeJoin(player, (Team)team, (TeamInvite)invite, memberLimit)) {
                        this.plugin.getCoreBankService().refundJoinFee(player, (Team)team, BigDecimal.valueOf(team.getJoin_fee()), refund -> {
                            if (!refund.success()) {
                                player.sendMessage(MineDown.parse("&cJoin-fee compensation needs staff review. Reference: " + refund.correlation(), new String[0]));
                            }
                        });
                    }
                });
            } else {
                this.completeJoin(player, (Team)team, (TeamInvite)invite, memberLimit);
            }
        }, () -> player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getJoin().getFailedNoValidTeam(), new String[0]))), () -> player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getJoin().getFailedNoInvite(), new String[0])));
    }

    private boolean completeJoin(Player player, Team team, TeamInvite invite, int memberLimit) {
        if (!new TeamMemberJoinEvent(player, team, TeamMemberJoinEvent.JoinReason.ACCEPT_INVITE).callEvent()) {
            return false;
        }
        if (!this.plugin.getTeamStorageUtil().addTeamMember(team, player)) {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getInvite().getMaxSizeReached().replace("%LIMIT%", String.valueOf(memberLimit)), new String[0]));
            return false;
        }
        this.plugin.getTeamInviteUtil().acceptInvite(invite, player);
        player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getJoin().getSuccessful().replace(TEAM_PLACEHOLDER, team.getName()), new String[0]));
        if (this.plugin.getSettings().getTeam().getJoin().isAnnounce()) {
            team.sendTeamMessage(MineDown.parse(this.plugin.getMessages().getTeam().getJoin().getBroadcastChat().replace(PLAYER_PLACEHOLDER, player.getName()).replace(TEAM_PLACEHOLDER, Utils.Color(team.getName())), new String[0]));
        }
        return true;
    }
}


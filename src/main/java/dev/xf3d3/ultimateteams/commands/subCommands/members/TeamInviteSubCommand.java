package dev.xf3d3.ultimateteams.commands.subCommands.members;

import de.themoep.minedown.adventure.MineDown;
import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.api.events.TeamMemberJoinEvent;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.models.TeamInvite;
import dev.xf3d3.ultimateteams.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public class TeamInviteSubCommand {

    private static final String INVITED_PLAYER = "%INVITED%";
    public static final String PLAYER_PLACEHOLDER = "%PLAYER%";
    public static final String TEAM_PLACEHOLDER = "%TEAM%";

    private final UltimateTeams plugin;

    public TeamInviteSubCommand(@NotNull UltimateTeams plugin) {
        this.plugin = plugin;
    }

    public void teamInviteSendSubCommand(CommandSender sender, String inviteeName) {
        if (!(sender instanceof final Player player)) {
            sender.sendMessage(MineDown.parse(plugin.getMessages().getGeneral().getPlayerOnlyCommand()));
            return;
        }

        final OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(inviteeName);

        plugin.getTeamStorageUtil().findTeamByMember(player.getUniqueId()).ifPresentOrElse(
                team -> {

                    // Check permission
                    if (!(plugin.getTeamStorageUtil().isTeamOwner(player) || (plugin.getTeamStorageUtil().isTeamManager(player) && team.hasPermission(Team.Permission.INVITE)))) {
                        sender.sendMessage(MineDown.parse(plugin.getMessages().getGeneral().getNoPermission()));

                        return;
                    }

                    if (offlinePlayer.getUniqueId().toString().equals(player.getUniqueId().toString())) {
                        sender.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getInvite().getSelfError()));

                        return;
                    }

                    // Check if the player is already in a team
                    if (plugin.getTeamStorageUtil().findTeamByMember(offlinePlayer.getUniqueId()).isPresent()) {
                        sender.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getInvite().getInvitedAlreadyInTeam().replace(INVITED_PLAYER, inviteeName)));

                        return;
                    }

                    // Check if the player has another active invite
                    if (plugin.getTeamInviteUtil().hasInvitee(offlinePlayer.getUniqueId())) {
                        player.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getInvite().getFailed().replaceAll("%INVITED%", inviteeName)));

                        return;
                    }

                    // Check if the join fee will exceed the bank limit
                    var progress = plugin.getPrestigeService().progress(team);
                    if (plugin.getSettings().getEconomy().getTeamJoinFee().isEnabled() && team.getJoin_fee() > 0
                            && plugin.getCoreConfig().capacityEnabled()
                            && progress.bankBalance().add(java.math.BigDecimal.valueOf(team.getJoin_fee())).compareTo(plugin.getPrestigeService().bankCapacity(progress)) > 0) {
                        player.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getInvite().getFeeWillExceedLimit()
                                .replace("%LIMIT%", String.valueOf(plugin.getPrestigeService().bankCapacity(progress)))
                                .replace("%CURRENCY%", plugin.getEconomyHook().getCurrencyNamePlural())
                        ));

                        return;
                    }


                    final int maxMembers = plugin.getPrestigeService().memberLimit(plugin.getPrestigeService().progress(team));
                    if (team.getMembers().size() >= maxMembers) {
                        player.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getInvite().getMaxSizeReached().replace("%LIMIT%", String.valueOf(maxMembers))));
                        return;
                    }

                    plugin.getUsersStorageUtil().getPlayer(offlinePlayer.getUniqueId()).thenAccept(invitedTeamPlayer -> {
                            if (!invitedTeamPlayer.getPreferences().isAcceptInvitations()) {
                                player.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getInvite().getErrorInvitesDisabled().replace("%NAME%", inviteeName)));

                                return;
                            }

                            boolean invited = plugin.getTeamInviteUtil().createInvite(team.getId(), player, offlinePlayer.getUniqueId());

                            if (invited) {
                                player.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getInvite().getSuccessful().replace(INVITED_PLAYER, inviteeName)));

                                Optional.ofNullable(offlinePlayer.getPlayer())
                                        .ifPresent(invitedPlayer -> invitedPlayer.sendMessage(MineDown.parse(String.join("\n", plugin.getMessages().getTeam().getInvite().getReceivedMessage())
                                                .replace("%TEAM%", team.getName())
                                                .replace("%INVITER%", player.getName())
                                                .replace("%FEE%", String.valueOf(team.getJoin_fee()))
                                                .replace("%CURRENCY_NAME%", plugin.getEconomyHook() != null ? plugin.getEconomyHook().getCurrencyNamePlural() : "$")
                                        )));
                            } else {
                                player.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getInvite().getFailed().replace(INVITED_PLAYER, inviteeName)));
                            }
                    });
                },
                () -> sender.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getInfo().getNotInTeam()))
        );


            /*if (plugin.getSettings().FloodGateHook()) {
                if (plugin.getFloodgateApi() != null) {
                    if (plugin.getBedrockPlayers().containsKey(invitedPlayer)) {
                        String bedrockInvitedPlayerUUIDString = plugin.getBedrockPlayers().get(String.valueOf(invitedPlayer.getUniqueId()));


                        if (plugin.getTeamInviteUtil().createInvite(player.getUniqueId().toString(), bedrockInvitedPlayerUUIDString) != null) {
                            String confirmationString = Utils.Color(messagesConfig.getString("team-invite-successful")).replace(INVITED_PLAYER, invitedPlayer.getName());
                            player.sendMessage(confirmationString);
                            String invitationString = Utils.Color(messagesConfig.getString("team-invited-player-invite-pending")).replace("%TEAMOWNER%", player.getName());
                            invitedPlayer.sendMessage(invitationString);
                            return;
                        } else {
                            String failureString = Utils.Color(messagesConfig.getString("team-invite-failed")).replace(INVITED_PLAYER, invitedPlayer.getName());
                            player.sendMessage(failureString);
                            return;
                        }
                    } else {
                        if (plugin.getTeamInviteUtil().createInvite(player.getUniqueId().toString(), invitedPlayer.getUniqueId().toString()) != null) {
                            String confirmationString = Utils.Color(messagesConfig.getString("team-invite-successful")).replace(INVITED_PLAYER, invitedPlayer.getName());
                            player.sendMessage(confirmationString);
                            String invitationString = Utils.Color(messagesConfig.getString("team-invited-player-invite-pending")).replace("%TEAMOWNER%", player.getName());
                            invitedPlayer.sendMessage(invitationString);
                            return;
                        } else {
                            String failureString = Utils.Color(messagesConfig.getString("team-invite-failed")).replace(INVITED_PLAYER, invitedPlayer.getName());
                            player.sendMessage(failureString);
                            return;
                        }
                    }
                }
            }*/
    }

    public void teamInviteDenySubCommand(CommandSender sender) {
        if (!(sender instanceof final Player player)) {
            sender.sendMessage(MineDown.parse(plugin.getMessages().getGeneral().getPlayerOnlyCommand()));
            return;
        }

        if (!plugin.getTeamInviteUtil().hasInvitee(player.getUniqueId())) {
            player.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getInvite().getDenyFail()));
            return;
        }

        if (plugin.getTeamInviteUtil().declineInvite(player)) {
            player.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getInvite().getDenied()));
        } else {
            player.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getInvite().getDenyFail()));
        }
    }


    // ACCEPT
    public void teamInviteAcceptSubCommand(CommandSender sender) {
        if (!(sender instanceof final Player player)) {
            sender.sendMessage(MineDown.parse(plugin.getMessages().getGeneral().getPlayerOnlyCommand()));
            return;
        }

        if (!plugin.getTeamInviteUtil().hasInvitee(player.getUniqueId())) {
            player.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getJoin().getFailedNoInvite()));
            return;
        }

        plugin.getTeamInviteUtil().getInvite(player.getUniqueId()).ifPresentOrElse(
                invite -> plugin.getTeamStorageUtil().findTeamByMember(invite.getInviter()).ifPresentOrElse(
                        team -> {

                            int memberLimit = plugin.getPrestigeService().memberLimit(plugin.getPrestigeService().progress(team));
                            if (team.getMembers().size() >= memberLimit) {
                                player.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getInvite().getMaxSizeReached().replace("%LIMIT%", String.valueOf(memberLimit))));
                                return;
                            }

                            if (plugin.getSettings().getEconomy().getTeamJoinFee().isEnabled() && team.getJoin_fee() > 0) {
                                plugin.getCoreBankService().deposit(player, team, java.math.BigDecimal.valueOf(team.getJoin_fee()), result -> {
                                    if (!result.success()) {
                                        player.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getFee().getCantJoinNotEnoughMoney().replace("%TEAM%", team.getName()).replace("%AMOUNT%", String.valueOf(team.getJoin_fee()))));
                                        return;
                                    }
                                    team.sendTeamMessage(MineDown.parse(plugin.getMessages().getTeam().getFee().getFeeDeposited().replace("%PLAYER%", player.getName()).replace("%AMOUNT%", String.valueOf(team.getJoin_fee()))));
                                    if (!completeJoin(player, team, invite, memberLimit)) {
                                        plugin.getCoreBankService().refundJoinFee(player, team, java.math.BigDecimal.valueOf(team.getJoin_fee()), refund -> {
                                            if (!refund.success()) player.sendMessage(MineDown.parse("&cJoin-fee compensation needs staff review. Reference: " + refund.correlation()));
                                        });
                                    }
                                });
                            } else completeJoin(player, team, invite, memberLimit);
                        },
                        () -> player.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getJoin().getFailedNoValidTeam()))
                ),
                () -> player.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getJoin().getFailedNoInvite()))
        );
    }

    private boolean completeJoin(Player player, Team team, TeamInvite invite, int memberLimit) {
        if (!(new TeamMemberJoinEvent(player, team, TeamMemberJoinEvent.JoinReason.ACCEPT_INVITE).callEvent())) return false;
        if (!plugin.getTeamStorageUtil().addTeamMember(team, player)) { player.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getInvite().getMaxSizeReached().replace("%LIMIT%", String.valueOf(memberLimit)))); return false; }
        plugin.getTeamInviteUtil().acceptInvite(invite, player);
        player.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getJoin().getSuccessful().replace(TEAM_PLACEHOLDER, team.getName())));
        if (plugin.getSettings().getTeam().getJoin().isAnnounce()) team.sendTeamMessage(MineDown.parse(plugin.getMessages().getTeam().getJoin().getBroadcastChat().replace(PLAYER_PLACEHOLDER, player.getName()).replace(TEAM_PLACEHOLDER, Utils.Color(team.getName()))));
        return true;
    }
}

/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.commands.chat;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.libraries.aikar.commands.BaseCommand;
import dev.xf3d3.ultimateteams.libraries.aikar.commands.annotation.CommandAlias;
import dev.xf3d3.ultimateteams.libraries.aikar.commands.annotation.CommandCompletion;
import dev.xf3d3.ultimateteams.libraries.aikar.commands.annotation.CommandPermission;
import dev.xf3d3.ultimateteams.libraries.aikar.commands.annotation.Default;
import dev.xf3d3.ultimateteams.libraries.aikar.commands.annotation.Syntax;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.libraries.minedown.adventure.MineDown;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.models.TeamPlayer;
import dev.xf3d3.ultimateteams.network.Broker;
import dev.xf3d3.ultimateteams.network.Message;
import dev.xf3d3.ultimateteams.network.Payload;
import dev.xf3d3.ultimateteams.utils.UsersStorage;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

@CommandAlias(value="ac|allychat|achat")
public class TeamAllyChatCommand
extends BaseCommand {
    private final Logger logger;
    private final UltimateTeams plugin;

    public TeamAllyChatCommand(@NotNull UltimateTeams plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
    }

    @Default
    @CommandCompletion(value="<message>")
    @Syntax(value="/allychat <message>")
    @CommandPermission(value="ultimateteams.allychat")
    public void onCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getPlayerOnlyCommand(), new String[0]));
            return;
        }
        Player player = (Player)sender;
        if (!this.plugin.getSettings().getTeam().getAllies().isEnabled()) {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getFunctionDisabled(), new String[0]));
            return;
        }
        if (!this.plugin.getSettings().getTeam().getAllies().getChat().isEnabled()) {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getFunctionDisabled(), new String[0]));
            return;
        }
        if (args.length < 1) {
            boolean chatTalking = UsersStorage.ChatType.ALLY_CHAT.equals(this.plugin.getUsersStorageUtil().getChatPlayers().get(player.getUniqueId()));
            if (chatTalking) {
                this.plugin.getUsersStorageUtil().getChatPlayers().remove(player.getUniqueId());
                player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getAllychat().getToggleOff(), new String[0]));
                this.plugin.getUsersStorageUtil().getPlayer(player.getUniqueId()).thenAcceptAsync(teamPlayer -> {
                    teamPlayer.getPreferences().setAllyChatTalking(false);
                    this.plugin.getDatabase().updatePlayer((TeamPlayer)teamPlayer);
                });
            } else {
                this.plugin.getUsersStorageUtil().getChatPlayers().put(player.getUniqueId(), UsersStorage.ChatType.ALLY_CHAT);
                player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getAllychat().getToggleOn(), new String[0]));
                this.plugin.getUsersStorageUtil().getPlayer(player.getUniqueId()).thenAcceptAsync(teamPlayer -> {
                    teamPlayer.getPreferences().setAllyChatTalking(true);
                    this.plugin.getDatabase().updatePlayer((TeamPlayer)teamPlayer);
                });
            }
            return;
        }
        this.plugin.getTeamStorageUtil().findTeamByMember(player.getUniqueId()).ifPresentOrElse(team -> {
            Map<Team, Team.Relation> relations = team.getRelations(this.plugin);
            Set<Team> allies = relations.entrySet().stream().filter(entry -> entry.getValue() == Team.Relation.ALLY).map(Map.Entry::getKey).filter(otherTeam -> team.areRelationsBilateral((Team)otherTeam, Team.Relation.ALLY)).collect(Collectors.toSet());
            String chatSpyPrefix = this.plugin.getSettings().getChat().getChatSpy().getPrefix();
            String msg = this.plugin.replacePlaceholders((OfflinePlayer)player, this.plugin.getSettings().getTeam().getAllies().getChat().getPrefix() + " " + String.join((CharSequence)" ", args).replace("%TEAM%", team.getName()).replace("%PLAYER%", player.getName()));
            team.sendTeamMessage(MineDown.parse(msg, new String[0]));
            allies.forEach(alliedTeam -> alliedTeam.sendTeamMessage(MineDown.parse(msg, new String[0])));
            if (this.plugin.getSettings().getChat().getChatSpy().isEnabled()) {
                this.plugin.getUtils().sendSpyMessage(MineDown.parse(chatSpyPrefix + " " + msg, new String[0]));
            }
            this.plugin.getMessageBroker().ifPresent(broker -> Message.builder().type(Message.Type.TEAM_ALLY_CHAT_MESSAGE).payload(Payload.string(msg)).target("ALL", Message.TargetType.SERVER).build().send((Broker)broker, player));
        }, () -> player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getInfo().getNotInTeam(), new String[0])));
    }
}


/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.listeners;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.network.Broker;
import dev.xf3d3.ultimateteams.network.Message;
import dev.xf3d3.ultimateteams.network.Payload;
import dev.xf3d3.ultimateteams.utils.UsersStorage;
import dev.xf3d3.ultimateteams.utils.Utils;
import io.papermc.paper.event.player.AsyncChatEvent;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

public class PlayerChatEvent
implements Listener {
    private final UltimateTeams plugin;

    public PlayerChatEvent(@NotNull UltimateTeams plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority=EventPriority.LOWEST)
    public void onPlayerChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        boolean teamChatTalking = UsersStorage.ChatType.TEAM_CHAT.equals(this.plugin.getUsersStorageUtil().getChatPlayers().get(player.getUniqueId()));
        boolean allyChatTalking = UsersStorage.ChatType.ALLY_CHAT.equals(this.plugin.getUsersStorageUtil().getChatPlayers().get(player.getUniqueId()));
        if (teamChatTalking) {
            event.setCancelled(true);
            event.viewers().clear();
            this.sendToTeamChat(player, event.message());
            return;
        }
        if (allyChatTalking) {
            event.setCancelled(true);
            event.viewers().clear();
            this.sendToAllyChat(player, event.message());
        }
    }

    private void sendToTeamChat(Player player, Component message) {
        this.plugin.getTeamStorageUtil().findTeamByMember(player.getUniqueId()).ifPresentOrElse(team -> {
            String prefixStr = Utils.Color(this.plugin.replacePlaceholders((OfflinePlayer)player, this.plugin.getSettings().getTeam().getChat().getPrefix().replace("%TEAM%", team.getName()).replace("%PLAYER%", player.getName())));
            TextComponent prefixComponent = LegacyComponentSerializer.legacySection().deserialize(prefixStr);
            Component newMessage = prefixComponent.append((Component)Component.text((String)" ")).append(message);
            team.sendTeamMessage(newMessage);
            if (this.plugin.getSettings().getChat().getChatSpy().isEnabled()) {
                String spyPrefixStr = Utils.Color(this.plugin.getSettings().getChat().getChatSpy().getPrefix());
                Component spyMessage = ((TextComponent)LegacyComponentSerializer.legacySection().deserialize(spyPrefixStr).append((Component)Component.text((String)(" " + player.getName() + ": ")))).append(message);
                this.plugin.getUtils().sendSpyMessage(spyMessage);
            }
            String msg = LegacyComponentSerializer.legacySection().serialize(newMessage);
            this.plugin.getMessageBroker().ifPresent(broker -> Message.builder().type(Message.Type.TEAM_CHAT_MESSAGE).payload(Payload.string(msg)).target("ALL", Message.TargetType.SERVER).build().send((Broker)broker, player));
        }, () -> this.plugin.getUsersStorageUtil().getChatPlayers().remove(player.getUniqueId()));
    }

    private void sendToAllyChat(Player player, Component message) {
        this.plugin.getTeamStorageUtil().findTeamByMember(player.getUniqueId()).ifPresentOrElse(team -> {
            Map<Team, Team.Relation> relations = team.getRelations(this.plugin);
            Set<Team> allies = relations.entrySet().stream().filter(entry -> entry.getValue() == Team.Relation.ALLY).map(Map.Entry::getKey).filter(otherTeam -> team.areRelationsBilateral((Team)otherTeam, Team.Relation.ALLY)).collect(Collectors.toSet());
            String prefixStr = Utils.Color(this.plugin.replacePlaceholders((OfflinePlayer)player, this.plugin.getSettings().getTeam().getAllies().getChat().getPrefix().replace("%TEAM%", team.getName()).replace("%PLAYER%", player.getName())));
            TextComponent prefixComponent = LegacyComponentSerializer.legacySection().deserialize(prefixStr);
            Component newMessage = prefixComponent.append((Component)Component.text((String)" ")).append(message);
            team.sendTeamMessage(newMessage);
            allies.forEach(alliedTeam -> alliedTeam.sendTeamMessage(newMessage));
            if (this.plugin.getSettings().getChat().getChatSpy().isEnabled()) {
                String spyPrefixStr = Utils.Color(this.plugin.getSettings().getChat().getChatSpy().getPrefix());
                Component spyMessage = ((TextComponent)LegacyComponentSerializer.legacySection().deserialize(spyPrefixStr).append((Component)Component.text((String)(" [Ally] " + player.getName() + ": ")))).append(message);
                this.plugin.getUtils().sendSpyMessage(spyMessage);
            }
            String msg = LegacyComponentSerializer.legacySection().serialize(newMessage);
            this.plugin.getMessageBroker().ifPresent(broker -> Message.builder().type(Message.Type.TEAM_ALLY_CHAT_MESSAGE).payload(Payload.string(msg)).target("ALL", Message.TargetType.SERVER).build().send((Broker)broker, player));
        }, () -> this.plugin.getUsersStorageUtil().getChatPlayers().remove(player.getUniqueId()));
    }
}


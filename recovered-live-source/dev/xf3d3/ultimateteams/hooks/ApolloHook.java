/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.hooks;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.api.events.TeamDisbandEvent;
import dev.xf3d3.ultimateteams.api.events.TeamHomeCreateEvent;
import dev.xf3d3.ultimateteams.api.events.TeamHomeDeleteEvent;
import dev.xf3d3.ultimateteams.api.events.TeamMemberJoinEvent;
import dev.xf3d3.ultimateteams.api.events.TeamMemberLeaveEvent;
import dev.xf3d3.ultimateteams.libraries.gson.JsonArray;
import dev.xf3d3.ultimateteams.libraries.gson.JsonObject;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.models.TeamHome;
import java.awt.Color;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.messaging.Messenger;

public final class ApolloHook
implements Listener {
    private static final String APOLLO_CHANNEL = "apollo:json";
    private static final String LUNAR_CHANNEL = "lunar:apollo";
    private static final Color DEFAULT_COLOR = Color.WHITE;
    private final UltimateTeams plugin;
    private final Set<UUID> apolloPlayers = ConcurrentHashMap.newKeySet();
    private static final String HOME_WAYPOINT_NAME = "Team Home";

    public ApolloHook(UltimateTeams plugin) {
        this.plugin = plugin;
        Messenger messenger = Bukkit.getServer().getMessenger();
        messenger.registerIncomingPluginChannel((Plugin)plugin, LUNAR_CHANNEL, (channel, player, bytes) -> {});
        messenger.registerIncomingPluginChannel((Plugin)plugin, APOLLO_CHANNEL, (channel, player, bytes) -> {});
        messenger.registerOutgoingPluginChannel((Plugin)plugin, APOLLO_CHANNEL);
        Bukkit.getPluginManager().registerEvents((Listener)this, (Plugin)plugin);
        plugin.getScheduler().runTimerAsync(task -> this.refreshAllTeams(), 0L, 20L);
        plugin.sendConsole("-------------------------------------------");
        plugin.sendConsole("&6CoreTeams: &3Apollo Teamview integration enabled!");
        plugin.sendConsole("-------------------------------------------");
    }

    @EventHandler
    public void onRegisterChannel(PlayerRegisterChannelEvent event) {
        if (!event.getChannel().equalsIgnoreCase(LUNAR_CHANNEL)) {
            return;
        }
        Player player = event.getPlayer();
        this.apolloPlayers.add(player.getUniqueId());
        this.plugin.getTeamStorageUtil().findTeamByMember(player.getUniqueId()).ifPresent(team -> {
            this.refreshTeam((Team)team);
            if (team.getHome() != null) {
                this.sendHomeWaypoint(player, team.getHome());
            }
        });
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        this.apolloPlayers.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority=EventPriority.MONITOR, ignoreCancelled=true)
    public void onPlayerJoinTeam(TeamMemberJoinEvent event) {
        this.refreshTeam(event.getTeam());
    }

    @EventHandler(priority=EventPriority.MONITOR, ignoreCancelled=true)
    public void onPlayerLeaveTeam(TeamMemberLeaveEvent event) {
        Player leaving = Bukkit.getPlayer((UUID)event.getOldMember());
        if (leaving != null && this.apolloPlayers.contains(leaving.getUniqueId())) {
            this.sendResetTeamMembers(leaving);
        }
        this.refreshTeam(event.getTeam());
    }

    @EventHandler(priority=EventPriority.MONITOR, ignoreCancelled=true)
    public void onHomeCreate(TeamHomeCreateEvent event) {
        for (Player member : event.getTeam().getOnlineMembers()) {
            if (!this.apolloPlayers.contains(member.getUniqueId())) continue;
            this.sendHomeWaypoint(member, event.getTeamHome());
        }
    }

    @EventHandler(priority=EventPriority.MONITOR, ignoreCancelled=true)
    public void onHomeDelete(TeamHomeDeleteEvent event) {
        for (Player member : event.getTeam().getOnlineMembers()) {
            if (!this.apolloPlayers.contains(member.getUniqueId())) continue;
            this.sendRemoveHomeWaypoint(member);
        }
    }

    @EventHandler(priority=EventPriority.MONITOR, ignoreCancelled=true)
    public void onDisbandTeam(TeamDisbandEvent event) {
        for (Player member : event.getTeam().getOnlineMembers()) {
            if (!this.apolloPlayers.contains(member.getUniqueId())) continue;
            this.sendResetTeamMembers(member);
        }
    }

    private void refreshAllTeams() {
        this.plugin.getTeamStorageUtil().getTeams().forEach(this::refreshTeam);
    }

    private void refreshTeam(Team team) {
        JsonArray members = new JsonArray();
        for (Player member : team.getOnlineMembers()) {
            members.add(this.createTeamMemberObject(member));
        }
        if (members.size() == 0) {
            return;
        }
        JsonObject message = new JsonObject();
        message.addProperty("@type", "type.googleapis.com/lunarclient.apollo.team.v1.UpdateTeamMembersMessage");
        message.add("members", members);
        for (Player member : team.getOnlineMembers()) {
            if (!this.apolloPlayers.contains(member.getUniqueId())) continue;
            this.sendPacket(member, message);
        }
    }

    private JsonObject createTeamMemberObject(Player member) {
        JsonObject obj = new JsonObject();
        obj.add("player_uuid", ApolloHook.createUuidObject(member.getUniqueId()));
        obj.addProperty("adventure_json_player_name", ApolloHook.toJson(Component.text((String)member.getName()).color(TextColor.color((int)DEFAULT_COLOR.getRGB()))));
        obj.add("marker_color", ApolloHook.createColorObject(DEFAULT_COLOR));
        obj.add("location", ApolloHook.createLocationObject(member.getLocation()));
        return obj;
    }

    private void sendHomeWaypoint(Player player, TeamHome home) {
        JsonObject message = new JsonObject();
        message.addProperty("@type", "type.googleapis.com/lunarclient.apollo.waypoint.v1.DisplayWaypointMessage");
        message.addProperty("name", HOME_WAYPOINT_NAME);
        message.add("location", ApolloHook.createBlockLocationObject(home.getLocation()));
        message.add("color", ApolloHook.createColorObject(Color.GREEN));
        message.addProperty("prevent_removal", false);
        message.addProperty("hidden", false);
        this.sendPacket(player, message);
    }

    private void sendRemoveHomeWaypoint(Player player) {
        JsonObject message = new JsonObject();
        message.addProperty("@type", "type.googleapis.com/lunarclient.apollo.waypoint.v1.RemoveWaypointMessage");
        message.addProperty("name", HOME_WAYPOINT_NAME);
        this.sendPacket(player, message);
    }

    private void sendResetTeamMembers(Player player) {
        JsonObject message = new JsonObject();
        message.addProperty("@type", "type.googleapis.com/lunarclient.apollo.team.v1.ResetTeamMembersMessage");
        this.sendPacket(player, message);
    }

    private void sendPacket(Player player, JsonObject message) {
        byte[] bytes = message.toString().getBytes(StandardCharsets.UTF_8);
        player.sendPluginMessage((Plugin)this.plugin, APOLLO_CHANNEL, bytes);
    }

    private static JsonObject createUuidObject(UUID uuid) {
        JsonObject obj = new JsonObject();
        obj.addProperty("high64", Long.toUnsignedString(uuid.getMostSignificantBits()));
        obj.addProperty("low64", Long.toUnsignedString(uuid.getLeastSignificantBits()));
        return obj;
    }

    private static JsonObject createColorObject(Color color) {
        JsonObject obj = new JsonObject();
        obj.addProperty("color", color.getRGB());
        return obj;
    }

    private static JsonObject createLocationObject(Location location) {
        JsonObject obj = new JsonObject();
        obj.addProperty("world", location.getWorld().getName());
        obj.addProperty("x", location.getX());
        obj.addProperty("y", location.getY());
        obj.addProperty("z", location.getZ());
        return obj;
    }

    private static JsonObject createBlockLocationObject(Location location) {
        JsonObject obj = new JsonObject();
        obj.addProperty("world", location.getWorld().getName());
        obj.addProperty("x", location.getBlockX());
        obj.addProperty("y", location.getBlockY());
        obj.addProperty("z", location.getBlockZ());
        return obj;
    }

    private static String toJson(Component component) {
        return (String)GsonComponentSerializer.gson().serialize(component);
    }
}


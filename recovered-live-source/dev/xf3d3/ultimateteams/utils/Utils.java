/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.utils;

import com.google.common.collect.Maps;
import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.libraries.folialib.wrapper.task.WrappedTask;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.Nullable;
import dev.xf3d3.ultimateteams.libraries.minedown.adventure.MineDown;
import dev.xf3d3.ultimateteams.models.Position;
import dev.xf3d3.ultimateteams.models.TeamPlayer;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import lombok.Generated;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.permissions.PermissionAttachmentInfo;

public class Utils {
    private final UltimateTeams plugin;
    private static final Pattern HEX_PATTERN = Pattern.compile("#([A-Fa-f0-9]{6})");
    private final Map<UUID, WrappedTask> pendingTeleport = Maps.newConcurrentMap();

    public Utils(@NotNull UltimateTeams plugin) {
        this.plugin = plugin;
    }

    public void teleportPlayer(@NotNull Player player, @NotNull Location location, @Nullable String server, @NotNull TeleportType teleportType, @Nullable String warpName) {
        String targetServer;
        String string = targetServer = server != null ? server : this.plugin.getSettings().getCrossServer().getServerName();
        if (Bukkit.getPluginManager().getPlugin("HuskHomes") != null && this.plugin.getSettings().isUseHuskhomes()) {
            this.plugin.getHuskHomesHook().teleportPlayer(player, location, targetServer);
            return;
        }
        if (this.plugin.getSettings().getCrossServer().isEnable() && !targetServer.equals(this.plugin.getSettings().getCrossServer().getServerName())) {
            this.plugin.getUsersStorageUtil().getPlayer(player.getUniqueId()).thenAccept(teamPlayer -> {
                teamPlayer.getPreferences().setTeleportTarget(Position.at(location.getX(), location.getY(), location.getZ(), location.getWorld().getName(), location.getYaw(), location.getPitch()));
                this.plugin.getUsersStorageUtil().updatePlayer((TeamPlayer)teamPlayer);
                this.plugin.getMessageBroker().ifPresent(broker -> broker.changeServer(player, targetServer));
            });
            return;
        }
        if (this.plugin.getSettings().getTeam().getHome().getTpDelay() > 0 && teleportType.equals((Object)TeleportType.HOME)) {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getHome().getCooldownStart().replaceAll("%SECONDS%", String.valueOf(this.plugin.getSettings().getTeam().getHome().getTpDelay())), new String[0]));
            WrappedTask task = this.plugin.runLater(() -> {
                this.plugin.getScheduler().teleportAsync((Entity)player, location, PlayerTeleportEvent.TeleportCause.PLUGIN);
                this.getPendingTeleport().remove(player.getUniqueId());
                player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getHome().getTeleportSuccessful(), new String[0]));
            }, this.plugin.getSettings().getTeam().getHome().getTpDelay());
            this.pendingTeleport.put(player.getUniqueId(), task);
            return;
        }
        if (this.plugin.getSettings().getTeam().getWarp().getTpDelay() > 0 && teleportType.equals((Object)TeleportType.WARP)) {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getWarp().getCooldownStart().replaceAll("%SECONDS%", String.valueOf(this.plugin.getSettings().getTeam().getWarp().getTpDelay())), new String[0]));
            WrappedTask task = this.plugin.runLater(() -> {
                this.plugin.getScheduler().teleportAsync((Entity)player, location, PlayerTeleportEvent.TeleportCause.PLUGIN);
                this.getPendingTeleport().remove(player.getUniqueId());
                player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getWarp().getTeleportedSuccessful().replaceAll("%WARP_NAME%", String.valueOf(warpName)), new String[0]));
            }, this.plugin.getSettings().getTeam().getWarp().getTpDelay());
            this.pendingTeleport.put(player.getUniqueId(), task);
            return;
        }
        this.plugin.getScheduler().teleportAsync((Entity)player, location, PlayerTeleportEvent.TeleportCause.PLUGIN).thenAccept(success -> {
            if (success.booleanValue() && teleportType == TeleportType.WARP) {
                player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getWarp().getTeleportedSuccessful().replace("%WARP_NAME%", String.valueOf(warpName)), new String[0]));
            }
        });
    }

    public void sendSpyMessage(@NotNull Component message) {
        this.plugin.runSync(task -> this.plugin.getUsersStorageUtil().getUsermap().values().stream().filter(user -> user.getPreferences().isTeamChatSpying()).forEach(teamPlayer -> {
            Player player = Bukkit.getPlayer((UUID)teamPlayer.getJavaUUID());
            if (player == null) {
                return;
            }
            if (!player.hasPermission("ultimateteams.chat.spy")) {
                return;
            }
            player.sendMessage(message);
        }));
    }

    public List<Integer> getNumberPermission(@NotNull Player player, @NotNull String permissionPrefix) {
        Map<String, Boolean> playerPermissions = player.getEffectivePermissions().stream().collect(Collectors.toMap(PermissionAttachmentInfo::getPermission, PermissionAttachmentInfo::getValue, (a, b) -> b));
        return playerPermissions.entrySet().stream().filter(Map.Entry::getValue).filter(permission -> ((String)permission.getKey()).startsWith(permissionPrefix)).filter(permission -> {
            try {
                Integer.parseInt(((String)permission.getKey()).substring(permissionPrefix.length()));
            }
            catch (NumberFormatException e) {
                return false;
            }
            return true;
        }).map(permission -> Integer.parseInt(((String)permission.getKey()).substring(permissionPrefix.length()))).sorted(Collections.reverseOrder()).toList();
    }

    public static String Color(String message) {
        if (message == null) {
            return null;
        }
        Matcher matcher = HEX_PATTERN.matcher(message);
        StringBuilder buffer = new StringBuilder();
        while (matcher.find()) {
            String hex = matcher.group(1);
            StringBuilder colorCode = new StringBuilder("\u00a7x");
            for (char c : hex.toCharArray()) {
                colorCode.append('\u00a7').append(c);
            }
            matcher.appendReplacement(buffer, colorCode.toString());
        }
        matcher.appendTail(buffer);
        return ChatColor.translateAlternateColorCodes((char)'&', (String)buffer.toString());
    }

    public static String removeColors(String message) {
        if (message == null) {
            return null;
        }
        message = message.replaceAll("\u00a7[0-9A-FK-ORa-fk-or]", "");
        message = message.replaceAll("\u00a7x(\u00a7[0-9A-Fa-f]){6}", "");
        message = message.replaceAll("&[0-9A-FK-ORa-fk-or]", "");
        message = message.replaceAll("#[A-Fa-f0-9]{6}", "");
        return message;
    }

    @Generated
    public Map<UUID, WrappedTask> getPendingTeleport() {
        return this.pendingTeleport;
    }

    public static enum TeleportType {
        WARP,
        HOME,
        SERVER;

    }
}


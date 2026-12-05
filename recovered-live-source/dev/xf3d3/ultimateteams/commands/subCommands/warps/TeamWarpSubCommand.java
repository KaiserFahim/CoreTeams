/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.commands.subCommands.warps;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.api.events.TeamTeleportEvent;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.libraries.minedown.adventure.MineDown;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.models.TeamWarp;
import dev.xf3d3.ultimateteams.utils.Utils;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TeamWarpSubCommand {
    private final UltimateTeams plugin;
    private static final ConcurrentHashMap<UUID, Long> warpCoolDownTimer = new ConcurrentHashMap();
    private static final String TIME_LEFT = "%TIMELEFT%";

    public TeamWarpSubCommand(@NotNull UltimateTeams plugin) {
        this.plugin = plugin;
    }

    public void WarpCommand(CommandSender sender, String name) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getPlayerOnlyCommand(), new String[0]));
            return;
        }
        Player player = (Player)sender;
        if (!this.plugin.getSettings().getTeam().getWarp().isEnable()) {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getFunctionDisabled(), new String[0]));
            return;
        }
        this.plugin.getTeamStorageUtil().findTeamByMember(player.getUniqueId()).ifPresentOrElse(team -> {
            if (name == null && team.getTeamWarp("default").isEmpty()) {
                this.showWarpsMenu((CommandSender)player);
                return;
            }
            this.tpWarp(player, (Team)team, name == null ? "default" : name);
        }, () -> player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getInfo().getNotInTeam(), new String[0])));
    }

    private void tpWarp(Player player, Team team, String name) {
        team.getTeamWarp(name).ifPresentOrElse(warp -> {
            Location location = warp.getLocation();
            if (location == null) {
                player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getWarp().getWorldUnavailable(), new String[0]));
                return;
            }
            boolean cooldown = this.plugin.getSettings().getTeam().getWarp().getCoolDown().isEnabled() && !player.hasPermission("ultimateteams.bypass.warpcooldown");
            long now = System.currentTimeMillis();
            long expires = warpCoolDownTimer.getOrDefault(player.getUniqueId(), 0L);
            if (cooldown && expires > now) {
                long timeLeft = (expires - now + 999L) / 1000L;
                player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getWarp().getCooldownWait().replace(TIME_LEFT, Long.toString(timeLeft)), new String[0]));
                return;
            }
            if (!new TeamTeleportEvent(player, team, location).callEvent()) {
                return;
            }
            this.plugin.getUtils().teleportPlayer(player, location, warp.getServer(), Utils.TeleportType.WARP, warp.getName());
            if (cooldown) {
                warpCoolDownTimer.put(player.getUniqueId(), now + (long)this.plugin.getSettings().getTeam().getWarp().getCoolDown().getTime() * 1000L);
            }
        }, () -> player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getWarp().getNotFound(), new String[0])));
    }

    public void showWarpsMenu(@NotNull CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getPlayerOnlyCommand(), new String[0]));
            return;
        }
        Player player = (Player)sender;
        if (!this.plugin.getSettings().getTeam().getWarp().isEnable()) {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getFunctionDisabled(), new String[0]));
            return;
        }
        this.plugin.getTeamStorageUtil().findTeamByMember(player.getUniqueId()).ifPresentOrElse(team -> {
            if (team.getWarps().isEmpty()) {
                player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getWarp().getNoWarps(), new String[0]));
                return;
            }
            player.sendMessage(MineDown.parse(String.join((CharSequence)"\n", this.plugin.getMessages().getTeam().getWarp().getMenu().getHeader()).replaceAll("%TEAM%", team.getName()), new String[0]));
            for (TeamWarp warp : team.getWarps().values()) {
                String warpInfo = String.join((CharSequence)"\n", this.plugin.getMessages().getTeam().getWarp().getMenu().getWarpInfo()).replaceAll("%WARP_NAME%", warp.getName()).replaceAll("%X%", String.valueOf((int)warp.getWarpX())).replaceAll("%Y%", String.valueOf((int)warp.getWarpY())).replaceAll("%Z%", String.valueOf((int)warp.getWarpZ())).replaceAll("%WORLD_NAME%", warp.getWarpWorld()).replaceAll("%SERVER_NAME%", Objects.requireNonNullElse(warp.getServer(), this.plugin.getSettings().getCrossServer().getServerName()));
                player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getWarp().getMenu().getWarp().replaceAll("%WARP_NAME%", warp.getName()).replaceAll("%WARP_INFO%", warpInfo), new String[0]));
            }
        }, () -> player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getInfo().getNotInTeam(), new String[0])));
    }
}


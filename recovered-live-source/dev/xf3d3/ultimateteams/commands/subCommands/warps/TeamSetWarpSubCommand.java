/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.commands.subCommands.warps;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.api.events.TeamWarpSetEvent;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.libraries.minedown.adventure.MineDown;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.models.TeamWarp;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TeamSetWarpSubCommand {
    private final UltimateTeams plugin;

    public TeamSetWarpSubCommand(@NotNull UltimateTeams plugin) {
        this.plugin = plugin;
    }

    public void setWarpCommand(CommandSender sender, String name) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getPlayerOnlyCommand(), new String[0]));
            return;
        }
        Player player = (Player)sender;
        if (!this.plugin.getSettings().getTeam().getWarp().isEnable()) {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getFunctionDisabled(), new String[0]));
            return;
        }
        if (!name.matches("[A-Za-z0-9_-]{1,32}")) {
            sender.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getWarp().getInvalidName(), new String[0]));
            return;
        }
        this.plugin.getTeamStorageUtil().findTeamByMember(player.getUniqueId()).ifPresentOrElse(team -> {
            if (!(this.plugin.getTeamStorageUtil().isTeamOwner(player) || this.plugin.getTeamStorageUtil().isTeamManager(player) && team.hasPermission(Team.Permission.WARPS))) {
                sender.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getNoPermission(), new String[0]));
                return;
            }
            int warpLimit = this.plugin.getPrestigeService().warpLimit(this.plugin.getPrestigeService().progress((Team)team));
            if (team.getTeamWarp(name).isEmpty() && team.getWarps().size() >= warpLimit) {
                player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getWarp().getLimitReached(), new String[0]));
                return;
            }
            TeamWarp warp = TeamWarp.of(name, player.getLocation(), this.plugin.getSettings().getCrossServer().getServerName());
            if (!new TeamWarpSetEvent(player, (Team)team, warp).callEvent()) {
                return;
            }
            team.addTeamWarp(warp);
            this.plugin.runAsync(task -> this.plugin.getTeamStorageUtil().updateTeamData(player, (Team)team));
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getWarp().getSuccessful().replace("%WARP_NAME%", warp.getName()), new String[0]));
        }, () -> player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getInfo().getNotInTeam(), new String[0])));
    }
}


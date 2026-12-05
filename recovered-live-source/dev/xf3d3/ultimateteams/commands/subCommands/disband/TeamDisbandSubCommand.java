/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.commands.subCommands.disband;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.libraries.minedown.adventure.MineDown;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TeamDisbandSubCommand {
    private final UltimateTeams plugin;

    public TeamDisbandSubCommand(@NotNull UltimateTeams plugin) {
        this.plugin = plugin;
    }

    public void disbandTeamSubCommand(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getPlayerOnlyCommand(), new String[0]));
            return;
        }
        Player player = (Player)sender;
        if (!this.plugin.getTeamStorageUtil().isTeamOwner(player)) {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getMustBeOwner(), new String[0]));
            return;
        }
        sender.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getDisband().getWarning(), new String[0]));
    }
}


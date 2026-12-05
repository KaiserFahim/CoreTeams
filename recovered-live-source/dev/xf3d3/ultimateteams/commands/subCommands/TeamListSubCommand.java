/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.commands.subCommands;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.libraries.minedown.adventure.MineDown;
import dev.xf3d3.ultimateteams.utils.Utils;
import org.bukkit.command.CommandSender;

public class TeamListSubCommand {
    private final UltimateTeams plugin;

    public TeamListSubCommand(@NotNull UltimateTeams plugin) {
        this.plugin = plugin;
    }

    public void teamListSubCommand(CommandSender sender) {
        StringBuilder teamsString = new StringBuilder();
        if (this.plugin.getTeamStorageUtil().getTeams().isEmpty()) {
            sender.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getList().getNoTeams(), new String[0]));
        } else {
            teamsString.append(Utils.Color(this.plugin.getMessages().getTeam().getList().getHeader() + "\n"));
            this.plugin.getTeamStorageUtil().getTeams().forEach(team -> teamsString.append(Utils.Color(team.getName() + "&r\n")));
            teamsString.append(" ");
            teamsString.append(Utils.Color(this.plugin.getMessages().getTeam().getList().getFooter()));
            sender.sendMessage(teamsString.toString());
        }
    }
}


/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.commands.subCommands;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.commands.subCommands.TeamCreateSubCommand;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.libraries.minedown.adventure.MineDown;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.utils.Utils;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TeamRenameSubCommand {
    private final int MIN_CHAR_LIMIT;
    private final int MAX_CHAR_LIMIT;
    private static final String TEAM_PLACEHOLDER = "%TEAM%";
    private final UltimateTeams plugin;

    public TeamRenameSubCommand(@NotNull UltimateTeams plugin) {
        this.plugin = plugin;
        this.MIN_CHAR_LIMIT = plugin.getSettings().getTeam().getName().getMinLength();
        this.MAX_CHAR_LIMIT = plugin.getSettings().getTeam().getName().getMaxLength();
    }

    public void renameTeamSubCommand(CommandSender sender, String newName, List<String> bannedTags) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getPlayerOnlyCommand(), new String[0]));
            return;
        }
        Player player = (Player)sender;
        if (this.plugin.getSettings().getTeam().getName().getRegex().isEnable() && !TeamCreateSubCommand.teamNameRegex.matcher(newName).matches()) {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getCreate().getNameBanned(), new String[0]));
            return;
        }
        if (newName.contains(" ")) {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getCreate().getNameContainsSpace().replace(TEAM_PLACEHOLDER, newName), new String[0]));
            return;
        }
        if (bannedTags.stream().map(String::toLowerCase).toList().contains(newName.toLowerCase())) {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getCreate().getNameBanned().replace(TEAM_PLACEHOLDER, newName), new String[0]));
            return;
        }
        if (this.plugin.getTeamStorageUtil().getTeamsName().stream().map(String::toLowerCase).toList().contains(newName.toLowerCase())) {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getCreate().getNameTaken().replace(TEAM_PLACEHOLDER, newName), new String[0]));
            return;
        }
        if (!this.plugin.getSettings().getTeam().getName().isAllowColorCodes() && (newName.contains("&") || newName.contains("#"))) {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getCreate().getNameCannotContainColours(), new String[0]));
            return;
        }
        if (this.plugin.getSettings().getTeam().getName().isRequirePermForColorCodes() && !player.hasPermission("ultimateteams.team.create.usecolors") && (newName.contains("&") || newName.contains("#"))) {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getNoColourPermission(), new String[0]));
            return;
        }
        int nameLength = Utils.removeColors(newName).length();
        if (nameLength < this.MIN_CHAR_LIMIT) {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getCreate().getNameTooShort().replace("%CHARMIN%", Integer.toString(this.MIN_CHAR_LIMIT)), new String[0]));
            return;
        }
        if (nameLength > this.MAX_CHAR_LIMIT) {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getCreate().getNameTooLong().replace("%CHARMAX%", Integer.toString(this.MAX_CHAR_LIMIT)), new String[0]));
            return;
        }
        this.plugin.getTeamStorageUtil().findTeamByMember(player.getUniqueId()).ifPresentOrElse(team -> {
            if (!(this.plugin.getTeamStorageUtil().isTeamOwner(player) || this.plugin.getTeamStorageUtil().isTeamManager(player) && team.hasPermission(Team.Permission.RENAME))) {
                sender.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getNoPermission(), new String[0]));
                return;
            }
            team.setName(newName);
            this.plugin.runAsync(task -> this.plugin.getTeamStorageUtil().updateTeamData(player, (Team)team));
            sender.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getRename().getSuccessful().replace(TEAM_PLACEHOLDER, newName), new String[0]));
        }, () -> sender.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getInfo().getNotInTeam(), new String[0])));
    }
}


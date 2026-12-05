/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.commands.subCommands;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.libraries.minedown.adventure.MineDown;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.utils.Utils;
import java.util.regex.Pattern;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TeamMotdSubCommand {
    private final int MIN_CHAR_LIMIT;
    private final int MAX_CHAR_LIMIT;
    private final UltimateTeams plugin;
    public static Pattern motdRegex;

    public TeamMotdSubCommand(@NotNull UltimateTeams plugin) {
        this.plugin = plugin;
        this.MAX_CHAR_LIMIT = plugin.getSettings().getTeam().getMotd().getLength().getMax();
        this.MIN_CHAR_LIMIT = plugin.getSettings().getTeam().getMotd().getLength().getMin();
        if (motdRegex == null) {
            motdRegex = Pattern.compile(plugin.getSettings().getTeam().getMotd().getRegex().getValue());
        }
    }

    public void teamSetMotdSubCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getPlayerOnlyCommand(), new String[0]));
            return;
        }
        Player player = (Player)sender;
        if (!this.plugin.getSettings().getTeam().getMotd().isEnable()) {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getFunctionDisabled(), new String[0]));
            return;
        }
        String motd = String.join((CharSequence)" ", args);
        if (this.plugin.getSettings().getTeam().getMotd().getRegex().isEnable() && !motdRegex.matcher(motd).matches()) {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getMotd().getNotValid(), new String[0]));
            return;
        }
        if (!this.plugin.getSettings().getTeam().getMotd().isAllowColors() && (motd.contains("&") || motd.contains("#"))) {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getMotd().getCannotContainColours(), new String[0]));
            return;
        }
        if (this.plugin.getSettings().getTeam().getMotd().isAllowColors() && !player.hasPermission("ultimateteams.team.motd.usecolors") && (motd.contains("&") || motd.contains("#"))) {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getNoColourPermission(), new String[0]));
            return;
        }
        int motdLength = Utils.removeColors(motd).length();
        if (motdLength >= this.MIN_CHAR_LIMIT && motdLength <= this.MAX_CHAR_LIMIT) {
            this.plugin.getTeamStorageUtil().findTeamByMember(player.getUniqueId()).ifPresentOrElse(team -> {
                if (!(this.plugin.getTeamStorageUtil().isTeamOwner(player) || this.plugin.getTeamStorageUtil().isTeamManager(player) && team.hasPermission(Team.Permission.MOTD))) {
                    sender.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getNoPermission(), new String[0]));
                    return;
                }
                team.setMotd(motd);
                this.plugin.runAsync(task -> this.plugin.getTeamStorageUtil().updateTeamData(player, (Team)team));
                sender.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getMotd().getChangeSuccessful().replace("%MOTD%", Utils.Color(motd)), new String[0]));
            }, () -> sender.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getInfo().getNotInTeam(), new String[0])));
        } else if (motdLength > this.MAX_CHAR_LIMIT) {
            sender.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getMotd().getTooLong().replace("%CHARMAX%", String.valueOf(this.MAX_CHAR_LIMIT)), new String[0]));
        } else {
            sender.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getMotd().getTooShort().replace("%CHARMIN%", String.valueOf(this.MIN_CHAR_LIMIT)), new String[0]));
        }
    }

    public void teamRemoveMotdSubCommand(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getPlayerOnlyCommand(), new String[0]));
            return;
        }
        Player player = (Player)sender;
        if (!this.plugin.getSettings().getTeam().getMotd().isEnable()) {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getFunctionDisabled(), new String[0]));
            return;
        }
        this.plugin.getTeamStorageUtil().findTeamByMember(player.getUniqueId()).ifPresentOrElse(team -> {
            if (!(this.plugin.getTeamStorageUtil().isTeamOwner(player) || this.plugin.getTeamStorageUtil().isTeamManager(player) && team.hasPermission(Team.Permission.MOTD))) {
                sender.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getNoPermission(), new String[0]));
                return;
            }
            team.setMotd(null);
            this.plugin.runAsync(task -> this.plugin.getTeamStorageUtil().updateTeamData(player, (Team)team));
            sender.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getMotd().getDisabled(), new String[0]));
        }, () -> sender.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getInfo().getNotInTeam(), new String[0])));
    }
}


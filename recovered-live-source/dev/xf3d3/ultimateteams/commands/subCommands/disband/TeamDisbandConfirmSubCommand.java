/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.commands.subCommands.disband;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.api.events.TeamDisbandEvent;
import dev.xf3d3.ultimateteams.core.model.CoreModels;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.libraries.minedown.adventure.MineDown;
import dev.xf3d3.ultimateteams.models.Team;
import java.util.UUID;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TeamDisbandConfirmSubCommand {
    private final UltimateTeams plugin;

    public TeamDisbandConfirmSubCommand(@NotNull UltimateTeams plugin) {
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
        this.plugin.getTeamStorageUtil().findTeamByOwner(player.getUniqueId()).ifPresentOrElse(team -> {
            if ("BLOCK_IF_NONZERO".equalsIgnoreCase(this.plugin.getCoreConfig().disbandPolicy()) && this.plugin.getPrestigeService().progress((Team)team).bankBalance().signum() != 0) {
                player.sendMessage(MineDown.parse("&cWithdraw the full team bank before disbanding this team.", new String[0]));
                this.plugin.runAsync(task -> this.plugin.getAuditService().log(CoreModels.Category.TEAM, "TEAM_DISBAND_BLOCKED", CoreModels.Outcome.DENIED, CoreModels.Severity.WARN, (CommandSender)player, (Team)team, null, UUID.randomUUID().toString(), "{\"reason\":\"BANK_NONZERO\"}", "BANK_NONZERO", null));
                return;
            }
            if (!new TeamDisbandEvent(player, (Team)team).callEvent()) {
                return;
            }
            this.plugin.runAsync(task -> {
                this.plugin.getAuditService().log(CoreModels.Category.TEAM, "TEAM_DISBANDED", CoreModels.Outcome.SUCCESS, CoreModels.Severity.WARN, (CommandSender)player, (Team)team, null, UUID.randomUUID().toString(), null, null, null);
                this.plugin.getTeamStorageUtil().deleteTeamData(player, (Team)team);
            });
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getDisband().getSuccessful(), new String[0]));
        }, () -> sender.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getDisband().getFailure(), new String[0])));
    }
}


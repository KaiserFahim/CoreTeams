package dev.xf3d3.ultimateteams.commands.subCommands.disband;

import de.themoep.minedown.adventure.MineDown;
import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.api.events.TeamDisbandEvent;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class TeamDisbandConfirmSubCommand {

    private final UltimateTeams plugin;

    public TeamDisbandConfirmSubCommand(@NotNull UltimateTeams plugin) {
        this.plugin = plugin;
    }

    public void disbandTeamSubCommand(CommandSender sender) {
        if (!(sender instanceof final Player player)) {
            sender.sendMessage(MineDown.parse(plugin.getMessages().getGeneral().getPlayerOnlyCommand()));
            return;
        }

        if (!plugin.getTeamStorageUtil().isTeamOwner(player)) {
            player.sendMessage(MineDown.parse(plugin.getMessages().getGeneral().getMustBeOwner()));
            return;
        }

        plugin.getTeamStorageUtil().findTeamByOwner(player.getUniqueId()).ifPresentOrElse(
                team -> {
                    if ("BLOCK_IF_NONZERO".equalsIgnoreCase(plugin.getCoreConfig().disbandPolicy())
                            && plugin.getPrestigeService().progress(team).bankBalance().signum() != 0) {
                        player.sendMessage(MineDown.parse("&cWithdraw the full team bank before disbanding this team."));
                        plugin.runAsync(task -> plugin.getAuditService().log(
                                dev.xf3d3.ultimateteams.core.model.CoreModels.Category.TEAM, "TEAM_DISBAND_BLOCKED",
                                dev.xf3d3.ultimateteams.core.model.CoreModels.Outcome.DENIED,
                                dev.xf3d3.ultimateteams.core.model.CoreModels.Severity.WARN,
                                player, team, null, java.util.UUID.randomUUID().toString(), "{\"reason\":\"BANK_NONZERO\"}", "BANK_NONZERO", null));
                        return;
                    }
                    if (!(new TeamDisbandEvent(player, team).callEvent())) return;

                    plugin.runAsync(task -> {
                        plugin.getAuditService().log(dev.xf3d3.ultimateteams.core.model.CoreModels.Category.TEAM, "TEAM_DISBANDED",
                                dev.xf3d3.ultimateteams.core.model.CoreModels.Outcome.SUCCESS,
                                dev.xf3d3.ultimateteams.core.model.CoreModels.Severity.WARN,
                                player, team, null, java.util.UUID.randomUUID().toString(), null, null, null);
                        plugin.getTeamStorageUtil().deleteTeamData(player, team);
                    });
                    player.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getDisband().getSuccessful()));
                },
                () -> sender.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getDisband().getFailure()))
        );
    }
}

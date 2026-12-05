/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.commands.subCommands.economy;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.core.bank.TeamBankService;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.libraries.minedown.adventure.MineDown;
import dev.xf3d3.ultimateteams.models.Team;
import java.math.BigDecimal;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class TeamBankSubCommand {
    private final UltimateTeams plugin;

    public TeamBankSubCommand(@NotNull UltimateTeams plugin) {
        this.plugin = plugin;
    }

    public void teamBankDepositSubCommand(CommandSender sender, double value) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getPlayerOnlyCommand(), new String[0]));
            return;
        }
        Player player = (Player)sender;
        this.plugin.getTeamStorageUtil().findTeamByMember(player.getUniqueId()).ifPresentOrElse(team -> this.plugin.getCoreBankService().deposit(player, (Team)team, this.amount(value), result -> this.respond(player, (TeamBankService.Result)result, true, value)), () -> sender.sendMessage(MineDown.parse(this.plugin.getCoreConfig().prefix() + this.plugin.getCoreConfig().message("no-team"), new String[0])));
    }

    public void teamBankWithdrawSubCommand(CommandSender sender, double value) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getPlayerOnlyCommand(), new String[0]));
            return;
        }
        Player player = (Player)sender;
        this.plugin.getTeamStorageUtil().findTeamByMember(player.getUniqueId()).ifPresentOrElse(team -> this.plugin.getCoreBankService().withdraw(player, (Team)team, this.amount(value), result -> this.respond(player, (TeamBankService.Result)result, false, value)), () -> sender.sendMessage(MineDown.parse(this.plugin.getCoreConfig().prefix() + this.plugin.getCoreConfig().message("no-team"), new String[0])));
    }

    private BigDecimal amount(double value) {
        return Double.isFinite(value) ? BigDecimal.valueOf(value) : null;
    }

    private void respond(Player player, TeamBankService.Result result, boolean deposit, double attempted) {
        Object text = result.success() ? this.plugin.getCoreConfig().message(deposit ? "deposit-success" : "withdraw-success").replace("%amount%", String.valueOf(result.amount() == null ? Double.valueOf(attempted) : result.amount())).replace("%balance%", String.valueOf(result.balance())).replace("%capacity%", String.valueOf(result.capacity())) : ("ECONOMY_UNAVAILABLE".equals(result.code()) ? this.plugin.getCoreConfig().message("economy-unavailable", "&cThe team bank cannot connect to the server economy. Ask an administrator to check Vault and the economy provider.") : ("CONFIRM_REQUIRED".equals(result.code()) ? "&eThis is a large withdrawal. Repeat the same command within 15 seconds to confirm." : ("CAPACITY".equals(result.code()) ? this.plugin.getCoreConfig().message("bank-capacity-reached").replace("%balance%", String.valueOf(result.balance())).replace("%capacity%", String.valueOf(result.capacity())).replace("%remaining%", String.valueOf(result.capacity().subtract(result.balance()))).replace("%amount%", String.valueOf(attempted)) : (result.correlation() == null ? this.plugin.getCoreConfig().message("transaction-denied", "&cTransaction denied (%reason%). No money was moved.").replace("%reason%", result.code()) : this.plugin.getCoreConfig().message("transaction-failed").replace("%correlation%", result.correlation()) + " &7(" + result.code() + ")"))));
        player.sendMessage(MineDown.parse(this.plugin.getCoreConfig().prefix() + (String)text, new String[0]));
    }
}


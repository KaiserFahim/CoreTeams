package dev.xf3d3.ultimateteams.commands.subCommands.economy;

import de.themoep.minedown.adventure.MineDown;
import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.core.bank.TeamBankService.Result;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import java.math.BigDecimal;

/** Player-facing adapter for the atomic CoreTeams bank service. */
public final class TeamBankSubCommand {
    private final UltimateTeams plugin;public TeamBankSubCommand(@NotNull UltimateTeams plugin){this.plugin=plugin;}
    public void teamBankDepositSubCommand(CommandSender sender,double value){if(!(sender instanceof Player player)){sender.sendMessage(MineDown.parse(plugin.getMessages().getGeneral().getPlayerOnlyCommand()));return;}plugin.getTeamStorageUtil().findTeamByMember(player.getUniqueId()).ifPresentOrElse(team->plugin.getCoreBankService().deposit(player,team,amount(value),result->respond(player,result,true,value)),()->sender.sendMessage(MineDown.parse(plugin.getCoreConfig().prefix()+plugin.getCoreConfig().message("no-team"))));}
    public void teamBankWithdrawSubCommand(CommandSender sender,double value){if(!(sender instanceof Player player)){sender.sendMessage(MineDown.parse(plugin.getMessages().getGeneral().getPlayerOnlyCommand()));return;}plugin.getTeamStorageUtil().findTeamByMember(player.getUniqueId()).ifPresentOrElse(team->plugin.getCoreBankService().withdraw(player,team,amount(value),result->respond(player,result,false,value)),()->sender.sendMessage(MineDown.parse(plugin.getCoreConfig().prefix()+plugin.getCoreConfig().message("no-team"))));}
    private BigDecimal amount(double value){return Double.isFinite(value)?BigDecimal.valueOf(value):null;}
    private void respond(Player player, Result result, boolean deposit, double attempted) {
        String text;
        if (result.success()) {
            text = plugin.getCoreConfig().message(deposit ? "deposit-success" : "withdraw-success")
                    .replace("%amount%", String.valueOf(result.amount() == null ? attempted : result.amount()))
                    .replace("%balance%", String.valueOf(result.balance()))
                    .replace("%capacity%", String.valueOf(result.capacity()));
        } else if ("ECONOMY_UNAVAILABLE".equals(result.code())) {
            text = plugin.getCoreConfig().message("economy-unavailable",
                    "&cThe team bank cannot connect to the server economy. Ask an administrator to check Vault and the economy provider.");
        } else if ("CONFIRM_REQUIRED".equals(result.code())) {
            text = "&eThis is a large withdrawal. Repeat the same command within 15 seconds to confirm.";
        } else if ("CAPACITY".equals(result.code())) {
            text = plugin.getCoreConfig().message("bank-capacity-reached")
                    .replace("%balance%", String.valueOf(result.balance()))
                    .replace("%capacity%", String.valueOf(result.capacity()))
                    .replace("%remaining%", String.valueOf(result.capacity().subtract(result.balance())))
                    .replace("%amount%", String.valueOf(attempted));
        } else if (result.correlation() == null) {
            text = plugin.getCoreConfig().message("transaction-denied", "&cTransaction denied (%reason%). No money was moved.")
                    .replace("%reason%", result.code());
        } else {
            text = plugin.getCoreConfig().message("transaction-failed")
                    .replace("%correlation%", result.correlation()) + " &7(" + result.code() + ")";
        }
        player.sendMessage(MineDown.parse(plugin.getCoreConfig().prefix() + text));
    }
}

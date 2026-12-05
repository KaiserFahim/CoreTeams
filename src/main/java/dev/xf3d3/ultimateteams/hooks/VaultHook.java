package dev.xf3d3.ultimateteams.hooks;

import dev.xf3d3.ultimateteams.UltimateTeams;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.jetbrains.annotations.NotNull;
import lombok.Getter;

public class VaultHook {

    @Getter private final Economy economyAPI;
    private final UltimateTeams plugin;

    public VaultHook(@NotNull UltimateTeams plugin) {
        RegisteredServiceProvider<Economy> economyProvider = plugin.getServer().getServicesManager().getRegistration(Economy.class);
        if (economyProvider == null) {
            throw new IllegalStateException("Could not resolve economy provider");
        }

        this.economyAPI = economyProvider.getProvider();
        this.plugin = plugin;
        sendMessages();
    }

    public boolean hasMoney(@NotNull Player player, @NotNull Double amount) {
        return economyAPI.has(player, amount);
    }

    public String getCurrencyNameSingular() { return economyAPI.currencyNameSingular(); }

    public String getCurrencyNamePlural() { return economyAPI.currencyNamePlural(); }

    public boolean takeMoney(@NotNull Player player, @NotNull Double amount) {
        return economyAPI.withdrawPlayer(player, amount).transactionSuccess();
    }

    public boolean giveMoney(@NotNull Player player, @NotNull Double amount) {
        return economyAPI.depositPlayer(player, amount).transactionSuccess();
    }

    private void sendMessages() {
        plugin.sendConsole("-------------------------------------------");
        plugin.sendConsole("&bCoreTeams: &3Hooked into Vault");
        plugin.sendConsole("&bCoreTeams: &3Economy features enabled!");
        plugin.sendConsole("-------------------------------------------");
    }
}

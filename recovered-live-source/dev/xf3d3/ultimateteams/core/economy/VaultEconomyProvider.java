/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.core.economy;

import dev.xf3d3.ultimateteams.core.economy.EconomyProvider;
import java.math.BigDecimal;
import java.util.function.Supplier;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.ServicesManager;

public final class VaultEconomyProvider
implements EconomyProvider {
    private final Supplier<Economy> resolver;

    public VaultEconomyProvider(Economy economy) {
        this.resolver = () -> economy;
    }

    private VaultEconomyProvider(Supplier<Economy> resolver) {
        this.resolver = resolver;
    }

    public static VaultEconomyProvider fromServices(ServicesManager services) {
        return new VaultEconomyProvider(() -> {
            RegisteredServiceProvider registration = services.getRegistration(Economy.class);
            return registration == null ? null : (Economy)registration.getProvider();
        });
    }

    private Economy activeEconomy() {
        Economy economy = this.resolver.get();
        return economy != null && economy.isEnabled() ? economy : null;
    }

    @Override
    public boolean isAvailable() {
        return this.activeEconomy() != null;
    }

    @Override
    public EconomyProvider snapshot() {
        return new VaultEconomyProvider(this.activeEconomy());
    }

    @Override
    public BigDecimal getBalance(OfflinePlayer player) {
        Economy economy = this.activeEconomy();
        if (economy == null) {
            throw new IllegalStateException("Economy provider unavailable");
        }
        return BigDecimal.valueOf(economy.getBalance(player));
    }

    @Override
    public EconomyProvider.EconomyResult withdraw(OfflinePlayer player, BigDecimal amount, String reason) {
        Economy economy = this.activeEconomy();
        if (economy == null) {
            return EconomyProvider.EconomyResult.unavailable(amount);
        }
        EconomyResponse result = economy.withdrawPlayer(player, amount.doubleValue());
        return new EconomyProvider.EconomyResult(result.transactionSuccess(), amount, result.errorMessage);
    }

    @Override
    public EconomyProvider.EconomyResult deposit(OfflinePlayer player, BigDecimal amount, String reason) {
        Economy economy = this.activeEconomy();
        if (economy == null) {
            return EconomyProvider.EconomyResult.unavailable(amount);
        }
        EconomyResponse result = economy.depositPlayer(player, amount.doubleValue());
        return new EconomyProvider.EconomyResult(result.transactionSuccess(), amount, result.errorMessage);
    }

    @Override
    public String format(BigDecimal amount) {
        Economy economy = this.activeEconomy();
        return economy == null ? amount.toPlainString() : economy.format(amount.doubleValue());
    }
}


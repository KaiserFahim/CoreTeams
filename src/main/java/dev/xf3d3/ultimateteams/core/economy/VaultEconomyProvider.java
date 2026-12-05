package dev.xf3d3.ultimateteams.core.economy;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.ServicesManager;
import java.math.BigDecimal;
import java.util.function.Supplier;

/** Uses the server's registered Vault money provider. */
public final class VaultEconomyProvider implements EconomyProvider {
    private final Supplier<Economy> resolver;

    public VaultEconomyProvider(Economy economy) { this.resolver = () -> economy; }

    private VaultEconomyProvider(Supplier<Economy> resolver) { this.resolver = resolver; }

    public static VaultEconomyProvider fromServices(ServicesManager services) {
        return new VaultEconomyProvider(() -> {
            var registration = services.getRegistration(Economy.class);
            return registration == null ? null : registration.getProvider();
        });
    }

    private Economy activeEconomy() {
        Economy economy = resolver.get();
        return economy != null && economy.isEnabled() ? economy : null;
    }

    public boolean isAvailable() { return activeEconomy() != null; }

    @Override public EconomyProvider snapshot() { return new VaultEconomyProvider(activeEconomy()); }

    public BigDecimal getBalance(OfflinePlayer player) {
        Economy economy = activeEconomy();
        if (economy == null) throw new IllegalStateException("Economy provider unavailable");
        return BigDecimal.valueOf(economy.getBalance(player));
    }

    public EconomyResult withdraw(OfflinePlayer player, BigDecimal amount, String reason) {
        Economy economy = activeEconomy();
        if (economy == null) return EconomyResult.unavailable(amount);
        EconomyResponse result = economy.withdrawPlayer(player, amount.doubleValue());
        return new EconomyResult(result.transactionSuccess(), amount, result.errorMessage);
    }

    public EconomyResult deposit(OfflinePlayer player, BigDecimal amount, String reason) {
        Economy economy = activeEconomy();
        if (economy == null) return EconomyResult.unavailable(amount);
        EconomyResponse result = economy.depositPlayer(player, amount.doubleValue());
        return new EconomyResult(result.transactionSuccess(), amount, result.errorMessage);
    }

    public String format(BigDecimal amount) {
        Economy economy = activeEconomy();
        return economy == null ? amount.toPlainString() : economy.format(amount.doubleValue());
    }
}

package dev.xf3d3.ultimateteams.core.economy;

import org.bukkit.OfflinePlayer;
import java.math.BigDecimal;

public interface EconomyProvider {
    /** Bind one provider for a transaction and any compensation it may need. */
    default EconomyProvider snapshot() { return this; }
    boolean isAvailable();
    BigDecimal getBalance(OfflinePlayer player);
    EconomyResult withdraw(OfflinePlayer player, BigDecimal amount, String reason);
    EconomyResult deposit(OfflinePlayer player, BigDecimal amount, String reason);
    String format(BigDecimal amount);
    record EconomyResult(boolean successful, BigDecimal amount, String error) {
        public static EconomyResult unavailable(BigDecimal amount) { return new EconomyResult(false, amount, "Economy provider unavailable"); }
    }
}

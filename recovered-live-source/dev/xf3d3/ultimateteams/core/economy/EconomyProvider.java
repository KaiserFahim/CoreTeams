/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.core.economy;

import java.math.BigDecimal;
import org.bukkit.OfflinePlayer;

public interface EconomyProvider {
    default public EconomyProvider snapshot() {
        return this;
    }

    public boolean isAvailable();

    public BigDecimal getBalance(OfflinePlayer var1);

    public EconomyResult withdraw(OfflinePlayer var1, BigDecimal var2, String var3);

    public EconomyResult deposit(OfflinePlayer var1, BigDecimal var2, String var3);

    public String format(BigDecimal var1);

    public record EconomyResult(boolean successful, BigDecimal amount, String error) {
        public static EconomyResult unavailable(BigDecimal amount) {
            return new EconomyResult(false, amount, "Economy provider unavailable");
        }
    }
}


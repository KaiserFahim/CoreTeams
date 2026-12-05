package dev.xf3d3.ultimateteams.core.economy;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.OfflinePlayer;
import java.math.BigDecimal;

/** PixelProfiler exposes server money through Vault, so this is the stable BMS money adapter. */
public final class VaultEconomyProvider implements EconomyProvider {
    private final Economy economy;
    public VaultEconomyProvider(Economy economy) { this.economy=economy; }
    public boolean isAvailable(){return economy!=null;}
    public BigDecimal getBalance(OfflinePlayer p){return BigDecimal.valueOf(economy.getBalance(p));}
    public EconomyResult withdraw(OfflinePlayer p,BigDecimal amount,String reason){EconomyResponse r=economy.withdrawPlayer(p,amount.doubleValue());return new EconomyResult(r.transactionSuccess(),amount,r.errorMessage);}
    public EconomyResult deposit(OfflinePlayer p,BigDecimal amount,String reason){EconomyResponse r=economy.depositPlayer(p,amount.doubleValue());return new EconomyResult(r.transactionSuccess(),amount,r.errorMessage);}
    public String format(BigDecimal amount){return economy.format(amount.doubleValue());}
}

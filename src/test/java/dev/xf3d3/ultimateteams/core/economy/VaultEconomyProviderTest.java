package dev.xf3d3.ultimateteams.core.economy;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.ServicesManager;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VaultEconomyProviderTest {
    private final ServicesManager services = mock(ServicesManager.class);
    private final Economy economy = mock(Economy.class);
    private final OfflinePlayer player = mock(OfflinePlayer.class);
    private final VaultEconomyProvider provider = VaultEconomyProvider.fromServices(services);
    private final BigDecimal amount = new BigDecimal("100.00");

    @Test void providerRegisteredAfterStartupBecomesAvailable() {
        assertFalse(provider.isAvailable());
        when(economy.isEnabled()).thenReturn(true);
        register(economy);
        assertTrue(provider.isAvailable());

        when(economy.withdrawPlayer(player, 100.0)).thenReturn(response(EconomyResponse.ResponseType.SUCCESS, null));
        assertTrue(provider.withdraw(player, amount, "team deposit").successful());
        verify(economy).withdrawPlayer(player, 100.0);
    }

    @Test void withdrawalAndDepositUseTheSameServerMoneyAccount() {
        register(economy);
        when(economy.isEnabled()).thenReturn(true);
        when(economy.getBalance(player)).thenReturn(2350.0);
        when(economy.withdrawPlayer(player, 100.0)).thenReturn(response(EconomyResponse.ResponseType.SUCCESS, null));
        when(economy.depositPlayer(player, 100.0)).thenReturn(response(EconomyResponse.ResponseType.SUCCESS, null));

        assertEquals(0, new BigDecimal("2350.00").compareTo(provider.getBalance(player)));
        assertTrue(provider.withdraw(player, amount, "team deposit").successful());
        assertTrue(provider.deposit(player, amount, "team withdrawal").successful());
        verify(economy).withdrawPlayer(player, 100.0);
        verify(economy).depositPlayer(player, 100.0);
    }

    @Test void removedOrDisabledProviderCannotMoveMoney() {
        register(economy);
        when(economy.isEnabled()).thenReturn(true);
        assertTrue(provider.isAvailable());
        when(economy.isEnabled()).thenReturn(false);
        assertFalse(provider.isAvailable());
        assertFalse(provider.withdraw(player, amount, "deposit").successful());
        when(services.getRegistration(Economy.class)).thenReturn(null);
        assertFalse(provider.deposit(player, amount, "withdrawal").successful());
        verify(economy, never()).withdrawPlayer(any(OfflinePlayer.class), anyDouble());
        verify(economy, never()).depositPlayer(any(OfflinePlayer.class), anyDouble());
    }

    @Test void economyFailureIsPropagatedWithoutReportingSuccess() {
        register(economy);
        when(economy.isEnabled()).thenReturn(true);
        when(economy.withdrawPlayer(player, 100.0)).thenReturn(response(EconomyResponse.ResponseType.FAILURE, "Insufficient funds"));
        var result = provider.withdraw(player, amount, "team deposit");
        assertFalse(result.successful());
        assertEquals("Insufficient funds", result.error());
        assertEquals(amount, result.amount());
    }

    @Test void compensationKeepsTheOriginalProviderWhenRegistrationChanges() {
        register(economy);
        when(economy.isEnabled()).thenReturn(true);
        var transaction = provider.snapshot();
        Economy replacement = mock(Economy.class);
        register(replacement);
        when(economy.depositPlayer(player, 100.0)).thenReturn(response(EconomyResponse.ResponseType.SUCCESS, null));
        assertTrue(transaction.deposit(player, amount, "compensation").successful());
        verify(economy).depositPlayer(player, 100.0);
        verifyNoInteractions(replacement);
    }

    private void register(Economy value) {
        when(services.getRegistration(Economy.class)).thenReturn(
                new RegisteredServiceProvider<>(Economy.class, value, ServicePriority.Normal, null));
    }

    private EconomyResponse response(EconomyResponse.ResponseType type, String error) {
        return new EconomyResponse(100, 2250, type, error);
    }
}

/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.core.audit;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.core.model.CoreModels;
import dev.xf3d3.ultimateteams.models.Team;
import java.sql.SQLException;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class AlertService {
    private final UltimateTeams plugin;
    private final Map<String, ArrayDeque<Long>> failedWithdrawals = new ConcurrentHashMap<String, ArrayDeque<Long>>();

    public AlertService(UltimateTeams plugin) {
        this.plugin = plugin;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public void failedWithdrawal(Player player, Team team, String reason) {
        int count;
        ArrayDeque events;
        long now = System.currentTimeMillis();
        long cutoff = now - (long)this.plugin.getCoreConfig().failedWithdrawalWindowMinutes() * 60000L;
        String key = team.getId() + ":" + String.valueOf(player.getUniqueId());
        ArrayDeque arrayDeque = events = this.failedWithdrawals.computeIfAbsent(key, k -> new ArrayDeque());
        synchronized (arrayDeque) {
            events.addLast(now);
            while (!events.isEmpty() && (Long)events.peekFirst() < cutoff) {
                events.removeFirst();
            }
            count = events.size();
        }
        if (count == this.plugin.getCoreConfig().failedWithdrawalThreshold()) {
            this.plugin.runAsync(task -> {
                String metadata = "{\"count\":" + count + ",\"reason\":\"" + reason + "\"}";
                try {
                    this.plugin.getCoreRepository().alert(CoreModels.Severity.WARN, team.getId(), player.getUniqueId(), "REPEATED_FAILED_WITHDRAWALS", "Repeated failed withdrawal attempts", metadata);
                }
                catch (SQLException ex) {
                    this.plugin.getLogger().warning("Could not persist alert: " + ex.getMessage());
                }
                this.plugin.getAuditService().log(CoreModels.Category.SYSTEM, "SUSPICIOUS_WITHDRAWAL_PATTERN", CoreModels.Outcome.DENIED, CoreModels.Severity.WARN, (CommandSender)player, team, null, UUID.randomUUID().toString(), metadata, "WITHDRAWAL_PATTERN", null);
            });
        }
    }
}


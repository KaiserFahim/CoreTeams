/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.core.progression;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.api.events.TeamPointsChangeEvent;
import dev.xf3d3.ultimateteams.core.model.CoreModels;
import dev.xf3d3.ultimateteams.models.Team;
import java.sql.SQLException;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;

public final class TeamPointsService {
    private final UltimateTeams plugin;

    public TeamPointsService(UltimateTeams plugin) {
        this.plugin = plugin;
    }

    public void add(Team team, long amount, boolean season, String source, String eventId, String reason, CommandSender actor, Consumer<Boolean> callback) {
        UUID uUID;
        String correlation = UUID.randomUUID().toString();
        if (actor instanceof Player) {
            Player p = (Player)actor;
            uUID = p.getUniqueId();
        } else {
            uUID = null;
        }
        UUID actorId = uUID;
        String scope = season ? "SEASON" : "LIFETIME";
        this.plugin.runAsync(task -> {
            boolean success = false;
            try {
                success = this.plugin.getCoreRepository().pointGrant(team.getId(), amount, scope, source, eventId, reason, actorId, correlation);
                if (success) {
                    this.plugin.getPrestigeService().prime(this.plugin.getCoreRepository().progress(team.getId()));
                }
                this.plugin.getAuditService().log(CoreModels.Category.POINTS, success ? "POINTS_CHANGED" : "DUPLICATE_POINT_EVENT", success ? CoreModels.Outcome.SUCCESS : CoreModels.Outcome.DENIED, success ? CoreModels.Severity.INFO : CoreModels.Severity.WARN, actor, team, null, correlation, "{\"delta\":" + amount + ",\"scope\":\"" + scope + "\"}", success ? null : "DUPLICATE_EVENT", null);
            }
            catch (SQLException ex) {
                this.plugin.getAuditService().system(CoreModels.Category.POINTS, "POINTS_CHANGED", CoreModels.Outcome.FAILED, CoreModels.Severity.CRITICAL, team, correlation, null, ex.getMessage());
            }
            boolean result = success;
            this.plugin.runSync(sync -> {
                if (result) {
                    Bukkit.getPluginManager().callEvent((Event)new TeamPointsChangeEvent(team.getId(), team.getName(), amount, scope, source, eventId, correlation));
                }
                callback.accept(result);
            });
        });
    }
}


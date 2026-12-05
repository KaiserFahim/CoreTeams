/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.core.audit;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.core.model.CoreModels;
import dev.xf3d3.ultimateteams.core.repository.CoreRepository;
import dev.xf3d3.ultimateteams.models.Team;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class AuditService {
    private final UltimateTeams plugin;
    private final CoreRepository repository;

    public AuditService(UltimateTeams plugin, CoreRepository repository) {
        this.plugin = plugin;
        this.repository = repository;
    }

    public String correlation() {
        return UUID.randomUUID().toString();
    }

    public CoreModels.ActorType actorType(CommandSender sender) {
        return sender instanceof Player ? (sender.hasPermission("ultimateteams.admin.audit") ? CoreModels.ActorType.ADMIN : CoreModels.ActorType.PLAYER) : CoreModels.ActorType.CONSOLE;
    }

    public boolean log(CoreModels.Category category, String action, CoreModels.Outcome outcome, CoreModels.Severity severity, CommandSender actor, Team team, BigDecimal amount, String correlation, String metadata, String errorCode, String error) {
        UUID uUID;
        if (actor instanceof Player) {
            Player p = (Player)actor;
            uUID = p.getUniqueId();
        } else {
            uUID = null;
        }
        UUID uuid = uUID;
        CoreModels.Builder b = CoreModels.AuditEvent.builder(category, action).server(this.plugin.getCoreConfig().serverId()).severity(severity).outcome(outcome).actor(this.actorType(actor), uuid, actor.getName()).correlation(correlation).metadata(metadata).error(errorCode, error);
        if (team != null) {
            b.team(team.getId(), team.getName());
        }
        if (amount != null) {
            b.amount(amount, "money");
        }
        return this.repository.insertAudit(b.build());
    }

    public boolean system(CoreModels.Category category, String action, CoreModels.Outcome outcome, CoreModels.Severity severity, Team team, String correlation, String metadata, String error) {
        CoreModels.Builder b = CoreModels.AuditEvent.builder(category, action).server(this.plugin.getCoreConfig().serverId()).severity(severity).outcome(outcome).actor(CoreModels.ActorType.SYSTEM, null, "CoreTeams").correlation(correlation).metadata(metadata).error(error == null ? null : "SYSTEM_ERROR", error);
        if (team != null) {
            b.team(team.getId(), team.getName());
        }
        return this.repository.insertAudit(b.build());
    }

    public List<CoreModels.AuditEvent> query(CoreModels.AuditFilter filter) {
        try {
            return this.repository.audits(filter);
        }
        catch (SQLException ex) {
            this.plugin.log(Level.SEVERE, "Audit query failed", ex);
            return List.of();
        }
    }
}


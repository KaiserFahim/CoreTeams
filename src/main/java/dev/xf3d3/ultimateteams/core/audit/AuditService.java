package dev.xf3d3.ultimateteams.core.audit;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.core.model.CoreModels.*;
import dev.xf3d3.ultimateteams.core.repository.CoreRepository;
import dev.xf3d3.ultimateteams.models.Team;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;

public final class AuditService {
    private final UltimateTeams plugin; private final CoreRepository repository;
    public AuditService(UltimateTeams plugin,CoreRepository repository){this.plugin=plugin;this.repository=repository;}
    public String correlation(){return UUID.randomUUID().toString();}
    public ActorType actorType(CommandSender sender){return sender instanceof Player?(sender.hasPermission("ultimateteams.admin.audit")?ActorType.ADMIN:ActorType.PLAYER):ActorType.CONSOLE;}
    public boolean log(Category category,String action,Outcome outcome,Severity severity,CommandSender actor,Team team,BigDecimal amount,String correlation,String metadata,String errorCode,String error){
        UUID uuid=actor instanceof Player p?p.getUniqueId():null;dev.xf3d3.ultimateteams.core.model.CoreModels.Builder b=AuditEvent.builder(category,action).server(plugin.getCoreConfig().serverId()).severity(severity).outcome(outcome).actor(actorType(actor),uuid,actor.getName()).correlation(correlation).metadata(metadata).error(errorCode,error);
        if(team!=null)b.team(team.getId(),team.getName());if(amount!=null)b.amount(amount,"money");return repository.insertAudit(b.build());
    }
    public boolean system(Category category,String action,Outcome outcome,Severity severity,Team team,String correlation,String metadata,String error){dev.xf3d3.ultimateteams.core.model.CoreModels.Builder b=AuditEvent.builder(category,action).server(plugin.getCoreConfig().serverId()).severity(severity).outcome(outcome).actor(ActorType.SYSTEM,null,"CoreTeams").correlation(correlation).metadata(metadata).error(error==null?null:"SYSTEM_ERROR",error);if(team!=null)b.team(team.getId(),team.getName());return repository.insertAudit(b.build());}
    public List<AuditEvent> query(AuditFilter filter){try{return repository.audits(filter);}catch(SQLException ex){plugin.log(Level.SEVERE,"Audit query failed",ex);return List.of();}}
}

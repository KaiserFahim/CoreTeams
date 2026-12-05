/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.core.progression;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.api.events.TeamObjectiveCompleteEvent;
import dev.xf3d3.ultimateteams.core.config.CoreConfigManager;
import dev.xf3d3.ultimateteams.core.model.CoreModels;
import dev.xf3d3.ultimateteams.models.Team;
import java.sql.SQLException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.Statistic;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;

public final class ObjectiveService {
    private final UltimateTeams plugin;

    public ObjectiveService(UltimateTeams plugin) {
        this.plugin = plugin;
    }

    public void evaluateAutomaticObjectives() {
        if (!this.plugin.getCoreConfig().objectiveEvaluationEnabled()) {
            return;
        }
        ArrayList<Snapshot> snapshots = new ArrayList<Snapshot>();
        for (Team team : this.plugin.getTeamStorageUtil().getTeams()) {
            CoreModels.Progress progress = this.plugin.getPrestigeService().progress(team);
            long playtimeTicks = 0L;
            for (UUID member : team.getMembers().keySet()) {
                playtimeTicks += (long)Bukkit.getOfflinePlayer((UUID)member).getStatistic(Statistic.PLAY_ONE_MINUTE);
            }
            snapshots.add(new Snapshot(team, this.plugin.getPrestigeService().eligibleMembers(team, progress), (double)playtimeTicks / 20.0 / 60.0 / 60.0, Duration.ofMillis(System.currentTimeMillis() - progress.createdAt()).toHours(), progress));
        }
        this.plugin.runAsync(task -> {
            ArrayList<Candidate> candidates = new ArrayList<Candidate>();
            HashSet<String> majorIds = new HashSet<String>();
            this.plugin.getCoreConfig().objectives().values().stream().filter(CoreConfigManager.ObjectiveDefinition::major).forEach(o -> majorIds.add(o.id()));
            for (Snapshot snapshot : snapshots) {
                try {
                    int completed = this.plugin.getCoreRepository().completedObjectives(snapshot.team().getId());
                    int major = this.plugin.getCoreRepository().majorObjectives(snapshot.team().getId(), majorIds);
                    for (CoreConfigManager.ObjectiveDefinition objective : this.plugin.getCoreConfig().objectives().values()) {
                        double value;
                        if (objective.repeatable() || objective.type() == CoreConfigManager.ObjectiveType.MANUAL_ACHIEVEMENT || this.plugin.getCoreRepository().objectiveCompletedCount(snapshot.team().getId(), objective.id()) > 0) continue;
                        if (!((value = (switch (objective.type()) {
                            default -> throw new MatchException(null, null);
                            case CoreConfigManager.ObjectiveType.TEAM_AGE -> snapshot.ageHours();
                            case CoreConfigManager.ObjectiveType.ELIGIBLE_MEMBER_COUNT -> snapshot.eligibleMembers();
                            case CoreConfigManager.ObjectiveType.LIFETIME_TEAM_POINTS -> snapshot.progress().lifetimePoints();
                            case CoreConfigManager.ObjectiveType.SEASON_TEAM_POINTS -> snapshot.progress().seasonPoints();
                            case CoreConfigManager.ObjectiveType.COMPLETED_OBJECTIVE_COUNT -> completed;
                            case CoreConfigManager.ObjectiveType.MAJOR_ACHIEVEMENT_COUNT -> major;
                            case CoreConfigManager.ObjectiveType.PLAYTIME_TOTAL -> snapshot.playtimeHours();
                            case CoreConfigManager.ObjectiveType.MANUAL_ACHIEVEMENT -> 0.0;
                        })) >= objective.target())) continue;
                        candidates.add(new Candidate(snapshot.team(), objective.id()));
                    }
                }
                catch (SQLException ex) {
                    this.plugin.getLogger().warning("Objective evaluation failed for " + snapshot.team().getName() + ": " + ex.getMessage());
                }
            }
            this.plugin.runSync(sync -> candidates.forEach(candidate -> this.complete(candidate.team(), candidate.objectiveId(), "auto:" + this.plugin.getCoreConfig().currentSeason() + ":" + candidate.objectiveId(), (CommandSender)Bukkit.getConsoleSender(), ignored -> {})));
        });
    }

    public void complete(Team team, String id, String eventId, CommandSender actor, Consumer<Boolean> callback) {
        UUID uUID;
        CoreConfigManager.ObjectiveDefinition objective = this.plugin.getCoreConfig().objectives().get(id);
        if (objective == null) {
            callback.accept(false);
            return;
        }
        String correlation = UUID.randomUUID().toString();
        String actorName = actor.getName();
        if (actor instanceof Player) {
            Player p = (Player)actor;
            uUID = p.getUniqueId();
        } else {
            uUID = null;
        }
        UUID actorId = uUID;
        CoreModels.ActorType actorType = this.plugin.getAuditService().actorType(actor);
        CoreModels.AuditEvent successAudit = CoreModels.AuditEvent.builder(CoreModels.Category.OBJECTIVE, "OBJECTIVE_COMPLETED").server(this.plugin.getCoreConfig().serverId()).actor(actorType, actorId, actorName).team(team.getId(), team.getName()).metadata("{\"objective\":\"" + id + "\",\"points\":" + objective.points() + "}").correlation(correlation).build();
        this.plugin.runAsync(task -> {
            boolean success = false;
            try {
                int limit = objective.repeatable() ? objective.repeatLimitPerSeason() : 1;
                success = this.plugin.getCoreRepository().completeObjective(team.getId(), id, eventId, limit, objective.points(), actorId, correlation, successAudit);
                if (success) {
                    this.plugin.getPrestigeService().prime(this.plugin.getCoreRepository().progress(team.getId()));
                } else {
                    this.plugin.getAuditService().log(CoreModels.Category.OBJECTIVE, "OBJECTIVE_DUPLICATE", CoreModels.Outcome.DENIED, CoreModels.Severity.WARN, actor, team, null, correlation, "{\"objective\":\"" + id + "\",\"points\":" + objective.points() + "}", "NOT_REPEATABLE_OR_DUPLICATE", null);
                }
            }
            catch (SQLException ex) {
                this.plugin.getAuditService().system(CoreModels.Category.OBJECTIVE, "OBJECTIVE_COMPLETED", CoreModels.Outcome.FAILED, CoreModels.Severity.CRITICAL, team, correlation, null, ex.getMessage());
            }
            boolean result = success;
            this.plugin.runSync(sync -> {
                if (result) {
                    Bukkit.getPluginManager().callEvent((Event)new TeamObjectiveCompleteEvent(team.getId(), team.getName(), id, objective.points(), eventId, correlation));
                }
                callback.accept(result);
            });
        });
    }

    private record Snapshot(Team team, int eligibleMembers, double playtimeHours, long ageHours, CoreModels.Progress progress) {
    }

    private record Candidate(Team team, String objectiveId) {
    }
}


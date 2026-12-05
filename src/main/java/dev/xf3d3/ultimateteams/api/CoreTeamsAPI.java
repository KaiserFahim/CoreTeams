package dev.xf3d3.ultimateteams.api;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.core.audit.AuditService;
import dev.xf3d3.ultimateteams.core.bank.TeamBankService;
import dev.xf3d3.ultimateteams.core.prestige.PrestigeService;
import dev.xf3d3.ultimateteams.core.progression.ObjectiveService;
import dev.xf3d3.ultimateteams.core.progression.TeamPointsService;
import org.jetbrains.annotations.NotNull;

/** Stable service entry point for future BMS integrations. */
public final class CoreTeamsAPI {
    private CoreTeamsAPI() {}
    private static UltimateTeams plugin(){UltimateTeams plugin=UltimateTeams.getPlugin();if(plugin==null||!plugin.isEnabled())throw new IllegalStateException("CoreTeams is not enabled");return plugin;}
    public static @NotNull PrestigeService prestige(){return plugin().getPrestigeService();}
    public static @NotNull TeamBankService bank(){return plugin().getCoreBankService();}
    public static @NotNull TeamPointsService points(){return plugin().getPointsService();}
    public static @NotNull ObjectiveService objectives(){return plugin().getObjectiveService();}
    public static @NotNull AuditService audit(){return plugin().getAuditService();}
}

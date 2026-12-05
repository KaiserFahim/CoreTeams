/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.api;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.core.audit.AuditService;
import dev.xf3d3.ultimateteams.core.bank.TeamBankService;
import dev.xf3d3.ultimateteams.core.prestige.PrestigeService;
import dev.xf3d3.ultimateteams.core.progression.ObjectiveService;
import dev.xf3d3.ultimateteams.core.progression.TeamPointsService;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;

public final class CoreTeamsAPI {
    private CoreTeamsAPI() {
    }

    private static UltimateTeams plugin() {
        UltimateTeams plugin = UltimateTeams.getPlugin();
        if (plugin == null || !plugin.isEnabled()) {
            throw new IllegalStateException("CoreTeams is not enabled");
        }
        return plugin;
    }

    @NotNull
    public static PrestigeService prestige() {
        return CoreTeamsAPI.plugin().getPrestigeService();
    }

    @NotNull
    public static TeamBankService bank() {
        return CoreTeamsAPI.plugin().getCoreBankService();
    }

    @NotNull
    public static TeamPointsService points() {
        return CoreTeamsAPI.plugin().getPointsService();
    }

    @NotNull
    public static ObjectiveService objectives() {
        return CoreTeamsAPI.plugin().getObjectiveService();
    }

    @NotNull
    public static AuditService audit() {
        return CoreTeamsAPI.plugin().getAuditService();
    }
}


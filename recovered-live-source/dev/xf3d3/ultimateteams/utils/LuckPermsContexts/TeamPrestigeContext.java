/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.utils.LuckPermsContexts;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.models.Team;
import net.luckperms.api.context.ContextCalculator;
import net.luckperms.api.context.ContextConsumer;
import org.bukkit.entity.Player;

public final class TeamPrestigeContext
implements ContextCalculator<Player> {
    private final UltimateTeams plugin;

    public TeamPrestigeContext(UltimateTeams plugin) {
        this.plugin = plugin;
    }

    public void calculate(@NotNull Player target, @NotNull ContextConsumer consumer) {
        this.plugin.getTeamStorageUtil().findTeamByMember(target.getUniqueId()).ifPresent(team -> consumer.accept("team-prestige", String.valueOf(this.plugin.getPrestigeService().progress((Team)team).prestige())));
    }
}


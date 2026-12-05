/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.utils.LuckPermsContexts;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import net.luckperms.api.context.ContextCalculator;
import net.luckperms.api.context.ContextConsumer;
import org.bukkit.entity.Player;

public final class TeamRoleContext
implements ContextCalculator<Player> {
    private final UltimateTeams plugin;

    public TeamRoleContext(UltimateTeams plugin) {
        this.plugin = plugin;
    }

    public void calculate(@NotNull Player target, @NotNull ContextConsumer consumer) {
        this.plugin.getTeamStorageUtil().findTeamByMember(target.getUniqueId()).ifPresent(team -> {
            int role = team.getMembers().getOrDefault(target.getUniqueId(), 1);
            consumer.accept("team-role", role == 3 ? "owner" : (role == 2 ? "manager" : "member"));
        });
    }
}


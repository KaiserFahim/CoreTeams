/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.utils.LuckPermsContexts;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import net.luckperms.api.context.ContextCalculator;
import net.luckperms.api.context.ContextConsumer;
import net.luckperms.api.context.ContextSet;
import net.luckperms.api.context.ImmutableContextSet;
import org.bukkit.entity.Player;

public class IsInTeamContext
implements ContextCalculator<Player> {
    private final UltimateTeams plugin;
    private static final String KEY = "is-in-team";

    public IsInTeamContext(@NotNull UltimateTeams plugin) {
        this.plugin = plugin;
    }

    public void calculate(@NotNull Player target, @NotNull ContextConsumer consumer) {
        consumer.accept(KEY, String.valueOf(this.plugin.getTeamStorageUtil().isInTeam(target.getPlayer())));
    }

    @NotNull
    public ContextSet estimatePotentialContexts() {
        return ImmutableContextSet.builder().add(KEY, "true").add(KEY, "false").build();
    }
}


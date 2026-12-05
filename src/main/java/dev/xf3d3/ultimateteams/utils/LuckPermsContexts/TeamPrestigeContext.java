package dev.xf3d3.ultimateteams.utils.LuckPermsContexts;

import dev.xf3d3.ultimateteams.UltimateTeams;
import net.luckperms.api.context.ContextConsumer;
import net.luckperms.api.context.ContextCalculator;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class TeamPrestigeContext implements ContextCalculator<Player> {
    private final UltimateTeams plugin;public TeamPrestigeContext(UltimateTeams plugin){this.plugin=plugin;}
    public void calculate(@NotNull Player target,@NotNull ContextConsumer consumer){plugin.getTeamStorageUtil().findTeamByMember(target.getUniqueId()).ifPresent(team->consumer.accept("team-prestige",String.valueOf(plugin.getPrestigeService().progress(team).prestige())));}
}

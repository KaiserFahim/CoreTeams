package dev.xf3d3.ultimateteams.utils.LuckPermsContexts;

import dev.xf3d3.ultimateteams.UltimateTeams;
import net.luckperms.api.context.ContextConsumer;
import net.luckperms.api.context.ContextCalculator;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public final class TeamRoleContext implements ContextCalculator<Player> {
    private final UltimateTeams plugin;public TeamRoleContext(UltimateTeams plugin){this.plugin=plugin;}
    public void calculate(@NotNull Player target,@NotNull ContextConsumer consumer){plugin.getTeamStorageUtil().findTeamByMember(target.getUniqueId()).ifPresent(team->{int role=team.getMembers().getOrDefault(target.getUniqueId(),1);consumer.accept("team-role",role==3?"owner":role==2?"manager":"member");});}
}

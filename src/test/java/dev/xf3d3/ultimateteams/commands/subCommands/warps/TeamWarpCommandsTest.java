package dev.xf3d3.ultimateteams.commands.subCommands.warps;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.api.events.TeamTeleportEvent;
import dev.xf3d3.ultimateteams.api.events.TeamWarpSetEvent;
import dev.xf3d3.ultimateteams.commands.TeamCommand;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.models.TeamWarp;
import dev.xf3d3.ultimateteams.utils.Utils;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TeamWarpCommandsTest {
    private final UltimateTeams plugin = mock(UltimateTeams.class, RETURNS_DEEP_STUBS);
    private final Player player = mock(Player.class);
    private final Team team = Team.builder().name("TestTeam").build();
    private final Location location = new Location(mock(World.class), 10, 70, 20);

    @BeforeEach void setup() {
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        team.addMember(player.getUniqueId(), 1);
        when(plugin.getTeamStorageUtil().findTeamByMember(player.getUniqueId())).thenReturn(Optional.of(team));
        when(plugin.getSettings().getTeam().getWarp().isEnable()).thenReturn(true);
        when(plugin.getMessages().getGeneral().getNoPermission()).thenReturn("No permission");
        when(plugin.getMessages().getTeam().getWarp().getNotFound()).thenReturn("Warp not found");
        when(plugin.getMessages().getTeam().getWarp().getWorldUnavailable()).thenReturn("World unavailable");
        when(plugin.getMessages().getTeam().getWarp().getCooldownWait()).thenReturn("Wait %TIMELEFT%");
        when(plugin.getMessages().getTeam().getWarp().getLimitReached()).thenReturn("Warp limit reached");
        when(plugin.getMessages().getTeam().getWarp().getSuccessful()).thenReturn("Warp %WARP_NAME% saved");
    }

    @Test void leaderCanSetDefaultWarpAndMoveItAtTheLimit() {
        when(plugin.getTeamStorageUtil().isTeamOwner(player)).thenReturn(true);
        when(plugin.getPrestigeService().warpLimit(any())).thenReturn(1);
        when(location.getWorld().getName()).thenReturn("world");
        when(player.getLocation()).thenReturn(location);
        try (var events = mockConstruction(TeamWarpSetEvent.class, (event, context) -> when(event.callEvent()).thenReturn(true))) {
            TeamCommand command = new TeamCommand(plugin);
            command.onTeamSetWarpCommand(player, null);
            assertEquals(10, team.getTeamWarp(TeamWarp.DEFAULT_NAME).orElseThrow().getWarpX());
            when(player.getLocation()).thenReturn(new Location(location.getWorld(), 30, 80, 40));
            command.onTeamSetWarpCommand(player, null);
            assertEquals(1, team.getWarps().size());
            assertEquals(30, team.getTeamWarp(TeamWarp.DEFAULT_NAME).orElseThrow().getWarpX());
            command.onTeamSetWarpCommand(player, "extra");
            assertTrue(team.getTeamWarp("extra").isEmpty());
            assertEquals(2, events.constructed().size());
        }
    }

    @Test void ordinaryMembersCannotCreateWarps() {
        new TeamSetWarpSubCommand(plugin).setWarpCommand(player, "mine");
        assertTrue(team.getWarps().isEmpty());
        verify(player).sendMessage(any(Component.class));
        verify(plugin, never()).runAsync(any());
    }

    @Test void managerNeedsExplicitTeamPermission() {
        when(plugin.getTeamStorageUtil().isTeamManager(player)).thenReturn(true);
        new TeamSetWarpSubCommand(plugin).setWarpCommand(player, "mine");
        assertTrue(team.getWarps().isEmpty());

        team.addPermission(Team.Permission.WARPS);
        when(plugin.getPrestigeService().warpLimit(any())).thenReturn(1);
        when(location.getWorld().getName()).thenReturn("world");
        when(player.getLocation()).thenReturn(location);
        try (var events = mockConstruction(TeamWarpSetEvent.class, (event, context) -> when(event.callEvent()).thenReturn(true))) {
            new TeamSetWarpSubCommand(plugin).setWarpCommand(player, "mine");
            assertTrue(team.getTeamWarp("mine").isPresent());
        }
    }

    @Test void ordinaryMemberCanTeleportToDefaultWarp() {
        addWarp(TeamWarp.DEFAULT_NAME, location);
        try (var events = mockConstruction(TeamTeleportEvent.class, (event, context) -> when(event.callEvent()).thenReturn(true))) {
            new TeamCommand(plugin).onTeamWarpCommand(player, null);
            verify(plugin.getUtils()).teleportPlayer(player, location, "server", Utils.TeleportType.WARP, TeamWarp.DEFAULT_NAME);
        }
    }

    @Test void missingWarpDoesNotConsumeCooldownAndValidWarpDoes() {
        enableCooldown();
        addWarp("mine", location);
        try (var events = mockConstruction(TeamTeleportEvent.class, (event, context) -> when(event.callEvent()).thenReturn(true))) {
            TeamWarpSubCommand command = new TeamWarpSubCommand(plugin);
            command.WarpCommand(player, "missing");
            command.WarpCommand(player, "mine");
            command.WarpCommand(player, "mine");
            verify(plugin.getUtils(), times(1)).teleportPlayer(player, location, "server", Utils.TeleportType.WARP, "mine");
            assertEquals(1, events.constructed().size());
        }
    }

    @Test void cancelledTeleportAndUnavailableWorldDoNotConsumeCooldown() {
        enableCooldown();
        TeamWarp warp = addWarp("mine", null);
        TeamWarpSubCommand command = new TeamWarpSubCommand(plugin);
        command.WarpCommand(player, "mine");
        verify(plugin.getUtils(), never()).teleportPlayer(any(), any(), any(), any(), any());
        when(warp.getLocation()).thenReturn(location);
        try (var events = mockConstruction(TeamTeleportEvent.class, (event, context) -> when(event.callEvent()).thenReturn(false))) {
            command.WarpCommand(player, "mine");
            assertEquals(1, events.constructed().size());
        }
        try (var events = mockConstruction(TeamTeleportEvent.class, (event, context) -> when(event.callEvent()).thenReturn(true))) {
            command.WarpCommand(player, "mine");
            verify(plugin.getUtils()).teleportPlayer(player, location, "server", Utils.TeleportType.WARP, "mine");
        }
    }

    private void enableCooldown() {
        when(plugin.getSettings().getTeam().getWarp().getCoolDown().isEnabled()).thenReturn(true);
        when(plugin.getSettings().getTeam().getWarp().getCoolDown().getTime()).thenReturn(120);
    }

    private TeamWarp addWarp(String name, Location destination) {
        TeamWarp warp = mock(TeamWarp.class);
        when(warp.getName()).thenReturn(name);
        when(warp.getLocation()).thenReturn(destination);
        when(warp.getServer()).thenReturn("server");
        team.addTeamWarp(warp);
        return warp;
    }
}

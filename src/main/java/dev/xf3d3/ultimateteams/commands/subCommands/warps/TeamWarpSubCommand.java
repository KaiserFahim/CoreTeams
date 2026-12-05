package dev.xf3d3.ultimateteams.commands.subCommands.warps;

import de.themoep.minedown.adventure.MineDown;
import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.api.events.TeamTeleportEvent;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.models.TeamWarp;
import dev.xf3d3.ultimateteams.utils.Utils;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class TeamWarpSubCommand {
    private final UltimateTeams plugin;
    private static final ConcurrentHashMap<UUID, Long> warpCoolDownTimer = new ConcurrentHashMap<>();
    private static final String TIME_LEFT = "%TIMELEFT%";

    public TeamWarpSubCommand(@NotNull UltimateTeams plugin) {
        this.plugin = plugin;
    }

    public void WarpCommand(CommandSender sender, String name) {
        if (!(sender instanceof final Player player)) {
            sender.sendMessage(MineDown.parse(plugin.getMessages().getGeneral().getPlayerOnlyCommand()));
            return;
        }

        if (!plugin.getSettings().getTeam().getWarp().isEnable()) {
            player.sendMessage(MineDown.parse(plugin.getMessages().getGeneral().getFunctionDisabled()));
            return;
        }

        plugin.getTeamStorageUtil().findTeamByMember(player.getUniqueId()).ifPresentOrElse(
                team -> {
                    if (name == null && team.getTeamWarp(TeamWarp.DEFAULT_NAME).isEmpty()) {
                        showWarpsMenu(player);
                        return;
                    }
                    tpWarp(player, team, name == null ? TeamWarp.DEFAULT_NAME : name);
                },
                () -> player.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getInfo().getNotInTeam()))
        );
    }

    private void tpWarp(Player player, Team team, String name) {

        team.getTeamWarp(name).ifPresentOrElse(
                warp -> {
                    Location location = warp.getLocation();
                    if (location == null) {
                        player.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getWarp().getWorldUnavailable()));
                        return;
                    }

                    boolean cooldown = plugin.getSettings().getTeam().getWarp().getCoolDown().isEnabled()
                            && !player.hasPermission("ultimateteams.bypass.warpcooldown");
                    long now = System.currentTimeMillis();
                    long expires = warpCoolDownTimer.getOrDefault(player.getUniqueId(), 0L);
                    if (cooldown && expires > now) {
                        long timeLeft = (expires - now + 999) / 1000;
                        player.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getWarp().getCooldownWait()
                                .replace(TIME_LEFT, Long.toString(timeLeft))));
                        return;
                    }

                    if (!(new TeamTeleportEvent(player, team, location).callEvent())) return;

                    plugin.getUtils().teleportPlayer(player, location, warp.getServer(), Utils.TeleportType.WARP, warp.getName());
                    if (cooldown) {
                        warpCoolDownTimer.put(player.getUniqueId(), now + plugin.getSettings().getTeam().getWarp().getCoolDown().getTime() * 1000L);
                    }
                },
                () -> player.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getWarp().getNotFound()))
        );
    }


    public void showWarpsMenu(@NotNull CommandSender sender) {
        if (!(sender instanceof final Player player)) {
            sender.sendMessage(MineDown.parse(plugin.getMessages().getGeneral().getPlayerOnlyCommand()));
            return;
        }

        if (!plugin.getSettings().getTeam().getWarp().isEnable()) {
            player.sendMessage(MineDown.parse(plugin.getMessages().getGeneral().getFunctionDisabled()));
            return;
        }

        plugin.getTeamStorageUtil().findTeamByMember(player.getUniqueId()).ifPresentOrElse(
          team -> {
              if (team.getWarps().isEmpty()) {
                  player.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getWarp().getNoWarps()));

                  return;
              }

              player.sendMessage(MineDown.parse(String.join("\n", plugin.getMessages().getTeam().getWarp().getMenu().getHeader())
                      .replaceAll("%TEAM%", team.getName())
              ));

              for (TeamWarp warp : team.getWarps().values()) {
                  String warpInfo = String.join("\n", plugin.getMessages().getTeam().getWarp().getMenu().getWarpInfo())
                          .replaceAll("%WARP_NAME%", warp.getName())
                          .replaceAll("%X%", String.valueOf((int) warp.getWarpX()))
                          .replaceAll("%Y%", String.valueOf((int) warp.getWarpY()))
                          .replaceAll("%Z%", String.valueOf((int) warp.getWarpZ()))
                          .replaceAll("%WORLD_NAME%", warp.getWarpWorld())
                          .replaceAll("%SERVER_NAME%", Objects.requireNonNullElse(warp.getServer(), plugin.getSettings().getCrossServer().getServerName()));

                  player.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getWarp().getMenu().getWarp()
                          .replaceAll("%WARP_NAME%", warp.getName())
                          .replaceAll("%WARP_INFO%", warpInfo)
                  ));
              }

          },
                () -> player.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getInfo().getNotInTeam()))
        );
    }


}

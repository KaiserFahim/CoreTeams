package dev.xf3d3.ultimateteams.utils;

import com.google.common.collect.Sets;
import de.themoep.minedown.adventure.MineDown;
import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.api.events.TeamCreateEvent;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.models.TeamEnderChest;
import dev.xf3d3.ultimateteams.network.Message;
import dev.xf3d3.ultimateteams.network.Payload;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class TeamsStorage {
    private static final Pattern STRIP_COLOR_PATTERN = Pattern.compile("(?i)" + '&' + "[0-9A-FK-OR]");

    @Getter
    private final Set<Team> teams = Sets.newConcurrentHashSet();

    private final UltimateTeams plugin;

    public TeamsStorage(@NotNull UltimateTeams plugin) {
        this.plugin = plugin;
    }

    public void loadTeams() {
        teams.addAll(plugin.getDatabase().getAllTeams());
        plugin.initializeCoreData(teams);

        if (plugin.getSettings().getTeam().getEchest().isMigrate()) {
            teams.forEach(team -> {
               if (team.getEnderChestCount() < 1) {
                   TeamEnderChest defaultChest = TeamEnderChest.builder()
                           .chestNumber(1)
                           .rows(plugin.getSettings().getTeam().getEchest().getRows())
                           .serializedContents("")
                           .build();

                   team.setEnderChest(defaultChest);
                   plugin.getTeamStorageUtil().updateTeamData(null, team);
               }

            });
        }

        plugin.sendConsole(Utils.Color("&eLoaded " + teams.size() + " teams!"));
        plugin.setLoaded(true);
    }

    public Collection<String> getTeamsName() {
        return teams.stream().map(Team::getName).sorted().toList();
    }

    public void removeTeam(@NotNull Team team) {
        teams.removeIf(t -> t.getId() == team.getId());
    }

    public void updateTeamLocal(@NotNull Team team) {
        removeTeam(team);
        teams.add(team);
    }

    public void updateTeamLocal(Team team, Integer id) {
        teams.removeIf(team1 -> team1.getId() == id);
        teams.add(team);
    }

    public void createTeam(Player player, String teamName) {
        plugin.runAsync(task -> {
            final Team team = plugin.getDatabase().createTeam(teamName, player);

            try {
                plugin.getCoreRepository().ensureTeam(team, plugin.getCoreConfig().defaultLevel());
                plugin.getPrestigeService().prime(plugin.getCoreRepository().progress(team.getId()));
                plugin.getStorageAuditService().applyTier(team);
            } catch (java.sql.SQLException ex) {
                plugin.getDatabase().deleteTeam(team.getId());
                plugin.log(java.util.logging.Level.SEVERE, "Failed to initialize CoreTeams progression for new team", ex);
                return;
            }

            teams.add(team);
            plugin.getMessageBroker().ifPresent(broker -> Message.builder()
                    .type(Message.Type.TEAM_UPDATE)
                    .payload(Payload.integer(team.getId()))
                    .target(Message.TARGET_ALL, Message.TargetType.SERVER)
                    .build()
                    .send(broker, player));

            plugin.runSync(task2 -> new TeamCreateEvent(player, team).callEvent());
        });
    }

    public void updateTeamData(@Nullable Player actor, @NotNull Team team) {
        // update team in the cache
        updateTeamLocal(team);

        // Update in the database
        plugin.getDatabase().updateTeam(team);

        // Propagate to other servers
        plugin.getMessageBroker().ifPresent(broker -> Message.builder()
                .type(Message.Type.TEAM_UPDATE)
                .payload(Payload.integer(team.getId()))
                .target(Message.TARGET_ALL, Message.TargetType.SERVER)
                .build()
                .send(broker, actor));
    }

    public void deleteTeamData(@Nullable Player player, @NotNull Team team) {
        plugin.getDatabase().deleteTeam(team.getId());
        removeTeam(team);

        // Propagate the town deletion to all servers
        plugin.getMessageBroker().ifPresent(broker -> Message.builder()
                .type(Message.Type.TEAM_DELETE)
                .payload(Payload.integer(team.getId()))
                .target(Message.TARGET_ALL, Message.TargetType.SERVER)
                .build()
                .send(broker, player));
    }

    public boolean isInTeam(Player player) {
        return teams.stream().anyMatch(team -> team.getMembers().containsKey(player.getUniqueId()));
    }

    public boolean isTeamOwner(Player player) {
        return teams.stream().anyMatch(team -> team.getOwner().equals(player.getUniqueId()));
    }

    public boolean isTeamManager(Player player) {
        return teams.stream().anyMatch(team -> team.getMembers().getOrDefault(player.getUniqueId(), 0) == 2);
    }

    public Optional<Team> findTeam(int id) {
        return teams.stream().filter(team -> team.getId() == id).findFirst();
    }

    public Optional<Team> findTeamByName(String name) {
        return teams.stream().filter(team -> Utils.removeColors(team.getName()).equalsIgnoreCase(Utils.removeColors(name))).findFirst();

    }

    public Optional<Team> findTeamByOwner(UUID ownerUUID) {
        return teams.stream().filter(team -> team.getOwner().equals(ownerUUID)).findFirst();
    }

    public Optional<Team> findTeamByMember(UUID memberUUID) {
        return teams.stream().filter(team -> team.getMembers().containsKey(memberUUID)).findFirst();
    }

    public boolean addTeamMember(Team team, Player player) {
        return addTeamMember(team, player, false);
    }

    public boolean addTeamMember(Team team, Player player, boolean bypassLimit) {
        int limit = plugin.getPrestigeService().memberLimit(plugin.getPrestigeService().progress(team));
        synchronized (team) {
            if (!bypassLimit && team.getMembers().size() >= limit) {
                plugin.runAsync(task -> plugin.getAuditService().log(
                    dev.xf3d3.ultimateteams.core.model.CoreModels.Category.MEMBER, "MEMBER_JOIN_DENIED_CAPACITY",
                    dev.xf3d3.ultimateteams.core.model.CoreModels.Outcome.DENIED,
                    dev.xf3d3.ultimateteams.core.model.CoreModels.Severity.WARN,
                    player, team, null, java.util.UUID.randomUUID().toString(),
                    "{\"current\":" + team.getMembers().size() + ",\"limit\":" + limit + "}", "MEMBER_CAP", null));
                return false;
            }
            team.addMember(player.getUniqueId(), null);
            plugin.getEligibilityService().memberJoined(team.getId(), player.getUniqueId());
        }
        plugin.runAsync(task -> {
            updateTeamData(player, team);
            try { plugin.getCoreRepository().memberHistory(team.getId(), player.getUniqueId(), player.getName(), "JOIN", null, "MEMBER", player.getUniqueId()); }
            catch (java.sql.SQLException ex) { plugin.log(java.util.logging.Level.SEVERE, "Failed to write member history", ex); }
            plugin.getAuditService().log(dev.xf3d3.ultimateteams.core.model.CoreModels.Category.MEMBER, "MEMBER_JOINED",
                    dev.xf3d3.ultimateteams.core.model.CoreModels.Outcome.SUCCESS,
                    dev.xf3d3.ultimateteams.core.model.CoreModels.Severity.INFO,
                    player, team, null, java.util.UUID.randomUUID().toString(), null, null, null);
        });

        if (plugin.getSettings().getTeam().getMotd().isEnable() && plugin.getSettings().getTeam().getMotd().isSendOnJoin() && team.getMotd() != null) {
            player.sendMessage(Utils.Color(team.getMotd()));
        }
        return true;
    }

    public void addTeamEnemy(Team team, Team otherTeam, Player player) {
        // team uuid
        team.setRelationWith(otherTeam, Team.Relation.ENEMY);

        // Update the team
        plugin.runAsync(task -> updateTeamData(player, team));

    }

    public void removeTeamEnemy(Team team, Team otherTeam, Player player) {
        // team uuid
        team.removeRelationWith(otherTeam);

        // Update the team
        plugin.runAsync(task -> updateTeamData(player, team));
    }

    public void addTeamAlly(Team team, Team otherTeam, Player player) {
        // team uuid
        team.setRelationWith(otherTeam, Team.Relation.ALLY);

        // Update the team
        plugin.runAsync(task -> updateTeamData(player, team));
    }

    public void removeTeamAlly(Team team, Team otherTeam, Player player) {
        // team uuid
        team.removeRelationWith(otherTeam);

        // Update the team
        plugin.runAsync(task -> updateTeamData(player, team));
    }

    public boolean isHomeSet(Team team) {
        return team.getHome() != null;
    }

    public void deleteHome(Player player, Team team) {
        team.setHome(null);

        plugin.runAsync(task -> updateTeamData(player, team));
    }

    public void kickPlayer(Player teamOwner, Team team, OfflinePlayer player) {
        final String name = Objects.requireNonNullElse(player.getName(), "");
        team.removeMember(player.getUniqueId());

        plugin.getUsersStorageUtil().getOnlineUsers().stream()
                .filter(online -> online.getUniqueId().equals(player.getUniqueId()))
                .findFirst()
                .ifPresentOrElse(onlineUser -> {
                            onlineUser.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getKick().getKickedPlayerMessage().replace("%TEAM%", team.getName())));

                            plugin.getUsersStorageUtil().getPlayer(player.getUniqueId()).thenAcceptAsync(teamPlayer -> {
                                if (teamPlayer.getPreferences().isTeamChatTalking() || teamPlayer.getPreferences().isAllyChatTalking()) {
                                    teamPlayer.getPreferences().setTeamChatTalking(false);
                                    teamPlayer.getPreferences().setAllyChatTalking(false);

                                    plugin.getDatabase().updatePlayer(teamPlayer);
                                }
                            });
                        },
                        () -> plugin.getMessageBroker().ifPresent(broker -> Message.builder()
                                .type(Message.Type.TEAM_EVICTED)
                                .target(name, Message.TargetType.PLAYER)
                                .build()
                                .send(broker, teamOwner)));

        plugin.runAsync(task -> updateTeamData(teamOwner, team));
    }

    public void transferTeamOwner(Team team, UUID newOwnerUUID) {
        team.getMembers().put(team.getOwner(), 1);
        team.getMembers().put(newOwnerUUID, 3);

        Player randomPlayer = Bukkit.getOnlinePlayers().stream().findAny().orElse(null);
        final String newOwnerName = Bukkit.getOfflinePlayer(newOwnerUUID).getName();
        final Player newOwnerPlayer = Bukkit.getPlayer(newOwnerUUID);
        
        plugin.runAsync(task -> {
            // Update team data once (database + cache + TEAM_UPDATE message)
            updateTeamData(randomPlayer, team);

            if (newOwnerName == null) {

                return;
            }

            // Send message to new owner
            if (newOwnerPlayer != null) {

                // New owner is on same server - send message directly
                // (Broker ignores same-server messages, so we must send directly)
                newOwnerPlayer.sendMessage(
                        MineDown.parse(plugin.getMessages().getTeam().getTransfer().getNewOwnerMessage()
                                .replace("%TEAM%", team.getName()))
                );
            } else {
                // New owner is on different server - send via broker if cross-server is enabled
                plugin.getMessageBroker().ifPresent(broker -> {
                    Message.builder()
                            .type(Message.Type.TEAM_TRANSFERRED)
                            .payload(Payload.integer(team.getId()))
                            .target(newOwnerName, Message.TargetType.PLAYER)
                            .build()
                            .send(broker, randomPlayer);
                });
            }
            
            // Note: Team data updates are handled by TEAM_UPDATE message sent in updateTeamData()
        });
    }

    /**
     * Sorts a set of teams based on the sortByMostPlayers configuration.
     * @return A sorted list of teams ready for the GUI
     */
    public List<Team> getSortedTeams() {

        // Sorts 'true' (Online) before 'false' (Offline)
        Comparator<Team> ownerOnlineComparator = Comparator.comparing(
                (Team team) -> Bukkit.getPlayer(team.getOwner()) != null,
                Comparator.reverseOrder()
        );

        // Sorts largest member count to smallest
        Comparator<Team> sizeComparator = Comparator.comparing(
                (Team team) -> team.getMembers().size(),
                Comparator.reverseOrder()
        );

        // Sorts alphabetical by team name (in case there's an exact tie)
        Comparator<Team> nameComparator = Comparator.comparing(
                Team::getName,
                String.CASE_INSENSITIVE_ORDER
        );

        // Combine the comparators based on the boolean config
        Comparator<Team> finalComparator;

        if (plugin.getSettings().getGui().isSortByMostPlayers()) {
            // Primary: Size | Secondary: Owner Online | Tie-breaker: Name
            finalComparator = sizeComparator
                    .thenComparing(ownerOnlineComparator)
                    .thenComparing(nameComparator);
        } else {
            // Primary: Owner Online | Secondary: Size | Tie-breaker: Name
            finalComparator = ownerOnlineComparator
                    .thenComparing(sizeComparator)
                    .thenComparing(nameComparator);
        }

        // Apply the sort and return as a List
        return getTeams().stream()
                .sorted(finalComparator)
                .collect(Collectors.toList());
    }
}

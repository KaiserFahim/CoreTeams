/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.utils;

import com.google.common.collect.Sets;
import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.api.events.TeamCreateEvent;
import dev.xf3d3.ultimateteams.core.model.CoreModels;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.Nullable;
import dev.xf3d3.ultimateteams.libraries.minedown.adventure.MineDown;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.models.TeamEnderChest;
import dev.xf3d3.ultimateteams.models.TeamPlayer;
import dev.xf3d3.ultimateteams.network.Broker;
import dev.xf3d3.ultimateteams.network.Message;
import dev.xf3d3.ultimateteams.network.Payload;
import dev.xf3d3.ultimateteams.utils.Utils;
import java.sql.SQLException;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import lombok.Generated;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TeamsStorage {
    private static final Pattern STRIP_COLOR_PATTERN = Pattern.compile("(?i)&[0-9A-FK-OR]");
    private final Set<Team> teams = Sets.newConcurrentHashSet();
    private final UltimateTeams plugin;

    public TeamsStorage(@NotNull UltimateTeams plugin) {
        this.plugin = plugin;
    }

    public void loadTeams() {
        this.teams.addAll(this.plugin.getDatabase().getAllTeams());
        this.plugin.initializeCoreData(this.teams);
        if (this.plugin.getSettings().getTeam().getEchest().isMigrate()) {
            this.teams.forEach(team -> {
                if (team.getEnderChestCount() < 1) {
                    TeamEnderChest defaultChest = TeamEnderChest.builder().chestNumber(1).rows(this.plugin.getSettings().getTeam().getEchest().getRows()).serializedContents("").build();
                    team.setEnderChest(defaultChest);
                    this.plugin.getTeamStorageUtil().updateTeamData(null, (Team)team);
                }
            });
        }
        this.plugin.sendConsole(Utils.Color("&eLoaded " + this.teams.size() + " teams!"));
        this.plugin.setLoaded(true);
    }

    public Collection<String> getTeamsName() {
        return this.teams.stream().map(Team::getName).sorted().toList();
    }

    public void removeTeam(@NotNull Team team) {
        this.teams.removeIf(t -> t.getId() == team.getId());
    }

    public void updateTeamLocal(@NotNull Team team) {
        this.removeTeam(team);
        this.teams.add(team);
    }

    public void updateTeamLocal(Team team, Integer id) {
        this.teams.removeIf(team1 -> team1.getId() == id.intValue());
        this.teams.add(team);
    }

    public void createTeam(Player player, String teamName) {
        this.plugin.runAsync(task -> {
            Team team = this.plugin.getDatabase().createTeam(teamName, player);
            try {
                this.plugin.getCoreRepository().ensureTeam(team, this.plugin.getCoreConfig().defaultLevel());
                this.plugin.getPrestigeService().prime(this.plugin.getCoreRepository().progress(team.getId()));
                this.plugin.getStorageAuditService().applyTier(team);
            }
            catch (SQLException ex) {
                this.plugin.getDatabase().deleteTeam(team.getId());
                this.plugin.log(Level.SEVERE, "Failed to initialize CoreTeams progression for new team", ex);
                return;
            }
            this.teams.add(team);
            this.plugin.getMessageBroker().ifPresent(broker -> Message.builder().type(Message.Type.TEAM_UPDATE).payload(Payload.integer(team.getId())).target("ALL", Message.TargetType.SERVER).build().send((Broker)broker, player));
            this.plugin.runSync(task2 -> new TeamCreateEvent(player, team).callEvent());
        });
    }

    public void updateTeamData(@Nullable Player actor, @NotNull Team team) {
        this.updateTeamLocal(team);
        this.plugin.getDatabase().updateTeam(team);
        this.plugin.getMessageBroker().ifPresent(broker -> Message.builder().type(Message.Type.TEAM_UPDATE).payload(Payload.integer(team.getId())).target("ALL", Message.TargetType.SERVER).build().send((Broker)broker, actor));
    }

    public void deleteTeamData(@Nullable Player player, @NotNull Team team) {
        this.plugin.getDatabase().deleteTeam(team.getId());
        this.removeTeam(team);
        this.plugin.getMessageBroker().ifPresent(broker -> Message.builder().type(Message.Type.TEAM_DELETE).payload(Payload.integer(team.getId())).target("ALL", Message.TargetType.SERVER).build().send((Broker)broker, player));
    }

    public boolean isInTeam(Player player) {
        return this.teams.stream().anyMatch(team -> team.getMembers().containsKey(player.getUniqueId()));
    }

    public boolean isTeamOwner(Player player) {
        return this.teams.stream().anyMatch(team -> team.getOwner().equals(player.getUniqueId()));
    }

    public boolean isTeamManager(Player player) {
        return this.teams.stream().anyMatch(team -> team.getMembers().getOrDefault(player.getUniqueId(), 0) == 2);
    }

    public Optional<Team> findTeam(int id) {
        return this.teams.stream().filter(team -> team.getId() == id).findFirst();
    }

    public Optional<Team> findTeamByName(String name) {
        return this.teams.stream().filter(team -> Utils.removeColors(team.getName()).equalsIgnoreCase(Utils.removeColors(name))).findFirst();
    }

    public Optional<Team> findTeamByOwner(UUID ownerUUID) {
        return this.teams.stream().filter(team -> team.getOwner().equals(ownerUUID)).findFirst();
    }

    public Optional<Team> findTeamByMember(UUID memberUUID) {
        return this.teams.stream().filter(team -> team.getMembers().containsKey(memberUUID)).findFirst();
    }

    public boolean addTeamMember(Team team, Player player) {
        return this.addTeamMember(team, player, false);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public boolean addTeamMember(Team team, Player player, boolean bypassLimit) {
        int limit = this.plugin.getPrestigeService().memberLimit(this.plugin.getPrestigeService().progress(team));
        Team team2 = team;
        synchronized (team2) {
            if (!bypassLimit && team.getMembers().size() >= limit) {
                this.plugin.runAsync(task -> this.plugin.getAuditService().log(CoreModels.Category.MEMBER, "MEMBER_JOIN_DENIED_CAPACITY", CoreModels.Outcome.DENIED, CoreModels.Severity.WARN, (CommandSender)player, team, null, UUID.randomUUID().toString(), "{\"current\":" + team.getMembers().size() + ",\"limit\":" + limit + "}", "MEMBER_CAP", null));
                return false;
            }
            team.addMember(player.getUniqueId(), null);
            this.plugin.getEligibilityService().memberJoined(team.getId(), player.getUniqueId());
        }
        this.plugin.runAsync(task -> {
            this.updateTeamData(player, team);
            try {
                this.plugin.getCoreRepository().memberHistory(team.getId(), player.getUniqueId(), player.getName(), "JOIN", null, "MEMBER", player.getUniqueId());
            }
            catch (SQLException ex) {
                this.plugin.log(Level.SEVERE, "Failed to write member history", ex);
            }
            this.plugin.getAuditService().log(CoreModels.Category.MEMBER, "MEMBER_JOINED", CoreModels.Outcome.SUCCESS, CoreModels.Severity.INFO, (CommandSender)player, team, null, UUID.randomUUID().toString(), null, null, null);
        });
        if (this.plugin.getSettings().getTeam().getMotd().isEnable() && this.plugin.getSettings().getTeam().getMotd().isSendOnJoin() && team.getMotd() != null) {
            player.sendMessage(Utils.Color(team.getMotd()));
        }
        return true;
    }

    public void addTeamEnemy(Team team, Team otherTeam, Player player) {
        team.setRelationWith(otherTeam, Team.Relation.ENEMY);
        this.plugin.runAsync(task -> this.updateTeamData(player, team));
    }

    public void removeTeamEnemy(Team team, Team otherTeam, Player player) {
        team.removeRelationWith(otherTeam);
        this.plugin.runAsync(task -> this.updateTeamData(player, team));
    }

    public void addTeamAlly(Team team, Team otherTeam, Player player) {
        team.setRelationWith(otherTeam, Team.Relation.ALLY);
        this.plugin.runAsync(task -> this.updateTeamData(player, team));
    }

    public void removeTeamAlly(Team team, Team otherTeam, Player player) {
        team.removeRelationWith(otherTeam);
        this.plugin.runAsync(task -> this.updateTeamData(player, team));
    }

    public boolean isHomeSet(Team team) {
        return team.getHome() != null;
    }

    public void deleteHome(Player player, Team team) {
        team.setHome(null);
        this.plugin.runAsync(task -> this.updateTeamData(player, team));
    }

    public void kickPlayer(Player teamOwner, Team team, OfflinePlayer player) {
        String name = Objects.requireNonNullElse(player.getName(), "");
        team.removeMember(player.getUniqueId());
        this.plugin.getUsersStorageUtil().getOnlineUsers().stream().filter(online -> online.getUniqueId().equals(player.getUniqueId())).findFirst().ifPresentOrElse(onlineUser -> {
            onlineUser.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getKick().getKickedPlayerMessage().replace("%TEAM%", team.getName()), new String[0]));
            this.plugin.getUsersStorageUtil().getPlayer(player.getUniqueId()).thenAcceptAsync(teamPlayer -> {
                if (teamPlayer.getPreferences().isTeamChatTalking() || teamPlayer.getPreferences().isAllyChatTalking()) {
                    teamPlayer.getPreferences().setTeamChatTalking(false);
                    teamPlayer.getPreferences().setAllyChatTalking(false);
                    this.plugin.getDatabase().updatePlayer((TeamPlayer)teamPlayer);
                }
            });
        }, () -> this.plugin.getMessageBroker().ifPresent(broker -> Message.builder().type(Message.Type.TEAM_EVICTED).target(name, Message.TargetType.PLAYER).build().send((Broker)broker, teamOwner)));
        this.plugin.runAsync(task -> this.updateTeamData(teamOwner, team));
    }

    public void transferTeamOwner(Team team, UUID newOwnerUUID) {
        team.getMembers().put(team.getOwner(), 1);
        team.getMembers().put(newOwnerUUID, 3);
        Player randomPlayer = Bukkit.getOnlinePlayers().stream().findAny().orElse(null);
        String newOwnerName = Bukkit.getOfflinePlayer((UUID)newOwnerUUID).getName();
        Player newOwnerPlayer = Bukkit.getPlayer((UUID)newOwnerUUID);
        this.plugin.runAsync(task -> {
            this.updateTeamData(randomPlayer, team);
            if (newOwnerName == null) {
                return;
            }
            if (newOwnerPlayer != null) {
                newOwnerPlayer.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getTransfer().getNewOwnerMessage().replace("%TEAM%", team.getName()), new String[0]));
            } else {
                this.plugin.getMessageBroker().ifPresent(broker -> Message.builder().type(Message.Type.TEAM_TRANSFERRED).payload(Payload.integer(team.getId())).target(newOwnerName, Message.TargetType.PLAYER).build().send((Broker)broker, randomPlayer));
            }
        });
    }

    public List<Team> getSortedTeams() {
        Comparator<Team> ownerOnlineComparator = Comparator.comparing(team -> Bukkit.getPlayer((UUID)team.getOwner()) != null, Comparator.reverseOrder());
        Comparator<Team> sizeComparator = Comparator.comparing(team -> team.getMembers().size(), Comparator.reverseOrder());
        Comparator<Team> nameComparator = Comparator.comparing(Team::getName, String.CASE_INSENSITIVE_ORDER);
        Comparator<Team> finalComparator = this.plugin.getSettings().getGui().isSortByMostPlayers() ? sizeComparator.thenComparing(ownerOnlineComparator).thenComparing(nameComparator) : ownerOnlineComparator.thenComparing(sizeComparator).thenComparing(nameComparator);
        return this.getTeams().stream().sorted(finalComparator).collect(Collectors.toList());
    }

    @Generated
    public Set<Team> getTeams() {
        return this.teams;
    }
}


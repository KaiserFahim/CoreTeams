/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.hooks;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.core.config.CoreConfigManager;
import dev.xf3d3.ultimateteams.core.model.CoreModels;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.models.Preferences;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.models.TeamHome;
import dev.xf3d3.ultimateteams.models.TeamPlayer;
import dev.xf3d3.ultimateteams.utils.UsersStorage;
import dev.xf3d3.ultimateteams.utils.Utils;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Statistic;

public class PapiExpansion
extends PlaceholderExpansion {
    private final UltimateTeams plugin;

    public PapiExpansion(@NotNull UltimateTeams plugin) {
        this.plugin = plugin;
    }

    @NotNull
    public String getIdentifier() {
        return "UltimateTeams";
    }

    @NotNull
    public String getAuthor() {
        return "xF3d3";
    }

    @NotNull
    public String getVersion() {
        return this.plugin.getPluginVersion().toStringWithoutMetadata();
    }

    public boolean persist() {
        return true;
    }

    private String getNotInTeamPlaceholder() {
        return this.plugin.getSettings().getPlaceholder().getNotInATeam();
    }

    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) {
            return null;
        }
        Optional<Team> optionalTeam = this.plugin.getTeamStorageUtil().findTeamByMember(player.getUniqueId());
        if (params.startsWith("team_balance_")) {
            return Optional.of(params.substring("team_balance_".length())).map(name -> name.replace("%", "")).filter(name -> !name.isEmpty()).flatMap(name -> this.plugin.getTeamStorageUtil().findTeamByName((String)name)).map(Team::getBalance).map(String::valueOf).orElse(null);
        }
        if (params.startsWith("is_in_team_")) {
            return Optional.of(params.substring("is_in_team_".length())).map(name -> name.replace("%", "")).filter(name -> !name.isEmpty()).map(Bukkit::getOfflinePlayerIfCached).map(OfflinePlayer::getUniqueId).flatMap(uuid -> this.plugin.getTeamStorageUtil().findTeamByMember((UUID)uuid)).map(team -> "true").orElse("false");
        }
        switch (params.toLowerCase()) {
            case "prestige": {
                return optionalTeam.map(this.plugin.getPrestigeService()::progress).map(p -> String.valueOf(p.prestige())).orElse("0");
            }
            case "prestige_name": {
                return optionalTeam.map(this.plugin.getPrestigeService()::progress).map(p -> this.plugin.getCoreConfig().level(p.prestige()).name()).orElse(this.getNotInTeamPlaceholder());
            }
            case "prestige_badge": {
                return optionalTeam.map(this.plugin.getPrestigeService()::progress).map(p -> this.plugin.getCoreConfig().level(p.prestige()).badge()).orElse("");
            }
            case "team_bank": 
            case "team_bank_formatted": {
                return optionalTeam.map(this.plugin.getPrestigeService()::progress).map(p -> params.endsWith("formatted") ? NumberFormat.getCurrencyInstance(Locale.US).format(p.bankBalance()) : p.bankBalance().toPlainString()).orElse("0");
            }
            case "team_bank_capacity": 
            case "team_bank_capacity_formatted": {
                return optionalTeam.map(this.plugin.getPrestigeService()::progress).map(p -> this.plugin.getPrestigeService().bankCapacity((CoreModels.Progress)p)).map(v -> params.endsWith("formatted") ? NumberFormat.getCurrencyInstance(Locale.US).format(v) : v.toPlainString()).orElse("0");
            }
            case "member_limit": {
                return optionalTeam.map(this.plugin.getPrestigeService()::progress).map(this.plugin.getPrestigeService()::memberLimit).map(String::valueOf).orElse("0");
            }
            case "warp_limit": {
                return optionalTeam.map(this.plugin.getPrestigeService()::progress).map(this.plugin.getPrestigeService()::warpLimit).map(String::valueOf).orElse("0");
            }
            case "storage_tier": {
                return optionalTeam.map(this.plugin.getPrestigeService()::progress).map(this.plugin.getPrestigeService()::storageTier).map(id -> this.plugin.getCoreConfig().storageTier((int)id).name()).orElse(this.getNotInTeamPlaceholder());
            }
            case "lifetime_points": {
                return optionalTeam.map(this.plugin.getPrestigeService()::progress).map(p -> String.valueOf(p.lifetimePoints())).orElse("0");
            }
            case "season_points": {
                return optionalTeam.map(this.plugin.getPrestigeService()::progress).map(p -> String.valueOf(p.seasonPoints())).orElse("0");
            }
            case "prestige_rank": {
                return optionalTeam.map(Team::getId).map(this.plugin.getLeaderboardService()::prestigeRank).map(String::valueOf).orElse("0");
            }
            case "season_rank": {
                return optionalTeam.map(Team::getId).map(this.plugin.getLeaderboardService()::seasonRank).map(String::valueOf).orElse("0");
            }
            case "next_prestige": 
            case "next_prestige_name": 
            case "next_prestige_cost": 
            case "next_prestige_cost_formatted": {
                return optionalTeam.map(this.plugin.getPrestigeService()::progress).map(progress -> {
                    if (progress.prestige() >= this.plugin.getCoreConfig().maximumLevel()) {
                        return "MAX";
                    }
                    CoreConfigManager.PrestigeLevel next = this.plugin.getCoreConfig().level(progress.prestige() + 1);
                    if (params.equalsIgnoreCase("next_prestige")) {
                        return String.valueOf(next.number());
                    }
                    if (params.equalsIgnoreCase("next_prestige_name")) {
                        return next.name();
                    }
                    if (params.endsWith("formatted")) {
                        return NumberFormat.getCurrencyInstance(Locale.US).format(next.cost());
                    }
                    return next.cost().toPlainString();
                }).orElse("0");
            }
            case "team_name": 
            case "teamname": {
                return Utils.Color(optionalTeam.map(Team::getName).orElse(this.getNotInTeamPlaceholder()));
            }
            case "team_name_raw": {
                return Utils.Color(optionalTeam.map(Team::getName).map(Utils::removeColors).orElse(this.getNotInTeamPlaceholder()));
            }
            case "team_prefix": 
            case "teamprefix": {
                String openBracket = this.plugin.getSettings().getTeam().getPrefix().getBracketsOpening();
                String closeBracket = this.plugin.getSettings().getTeam().getPrefix().getBracketsClosing();
                return Utils.Color(optionalTeam.map(team -> {
                    String prefix = team.getPrefix();
                    if (prefix == null || prefix.isEmpty()) {
                        return "";
                    }
                    return this.plugin.getSettings().getTeam().getPrefix().isPrefixAddBrackets() ? openBracket + prefix + closeBracket : prefix + "&r" + (this.plugin.getSettings().getTeam().getPrefix().isPrefixAddSpaceAfter() ? " " : "");
                }).orElse("") + (optionalTeam.isPresent() ? "" : this.getNotInTeamPlaceholder()));
            }
            case "team_owner": {
                return optionalTeam.map(Team::getOwner).map(Bukkit::getOfflinePlayer).map(OfflinePlayer::getName).orElse(this.getNotInTeamPlaceholder());
            }
            case "team_role": {
                return optionalTeam.map(team -> team.getMembers().get(player.getUniqueId())).map(role -> switch (role) {
                    case 3 -> "Owner";
                    case 2 -> "Manager";
                    default -> "Member";
                }).orElse(this.getNotInTeamPlaceholder());
            }
            case "team_online_members_count": {
                return optionalTeam.map(Team::getOnlineMembers).map(List::size).map(String::valueOf).orElse(this.getNotInTeamPlaceholder());
            }
            case "team_balance": {
                return optionalTeam.map(Team::getBalance).map(String::valueOf).orElse(this.getNotInTeamPlaceholder());
            }
            case "team_motd": {
                return optionalTeam.map(team -> Objects.requireNonNullElse(team.getMotd(), this.plugin.getMessages().getTeam().getMotd().getNotSet())).orElse(this.getNotInTeamPlaceholder());
            }
            case "team_fee": {
                return optionalTeam.map(Team::getJoin_fee).map(String::valueOf).orElse(this.getNotInTeamPlaceholder());
            }
            case "team_fee_status": {
                return optionalTeam.map(Team::getJoin_fee).map(fee -> fee > 0.0).map(String::valueOf).orElse(this.getNotInTeamPlaceholder());
            }
            case "team_pvp": 
            case "friendlyfire": {
                return Utils.Color(optionalTeam.map(Team::isFriendlyFire).map(String::valueOf).orElse(this.getNotInTeamPlaceholder()));
            }
            case "team_home_set": 
            case "teamhomeset": {
                return Utils.Color(optionalTeam.map(this.plugin.getTeamStorageUtil()::isHomeSet).map(String::valueOf).orElse(this.getNotInTeamPlaceholder()));
            }
            case "team_home_world": {
                return optionalTeam.map(Team::getHome).map(TeamHome::getWarpWorld).orElse(this.getNotInTeamPlaceholder());
            }
            case "team_home_x": {
                return optionalTeam.map(Team::getHome).map(TeamHome::getWarpX).map(Double::intValue).map(String::valueOf).orElse(this.getNotInTeamPlaceholder());
            }
            case "team_home_y": {
                return optionalTeam.map(Team::getHome).map(TeamHome::getWarpY).map(Double::intValue).map(String::valueOf).orElse(this.getNotInTeamPlaceholder());
            }
            case "team_home_z": {
                return optionalTeam.map(Team::getHome).map(TeamHome::getWarpZ).map(Double::intValue).map(String::valueOf).orElse(this.getNotInTeamPlaceholder());
            }
            case "team_members_count": 
            case "teammemberssize": {
                return Utils.Color(optionalTeam.map(Team::getMembers).map(Map::size).map(String::valueOf).orElse(this.getNotInTeamPlaceholder()));
            }
            case "team_allies_count": 
            case "teamallysize": {
                return Utils.Color(optionalTeam.map(team -> team.getRelations(this.plugin).values().stream()).map(relationStream -> relationStream.filter(relation -> relation == Team.Relation.ALLY).count()).map(String::valueOf).orElse(this.getNotInTeamPlaceholder()));
            }
            case "team_enemies_count": 
            case "teamenemysize": {
                return Utils.Color(optionalTeam.map(team -> team.getRelations(this.plugin).values().stream()).map(relationStream -> relationStream.filter(relation -> relation == Team.Relation.ENEMY).count()).map(String::valueOf).orElse(this.getNotInTeamPlaceholder()));
            }
            case "is_in_team": 
            case "isinteam": {
                return String.valueOf(optionalTeam.isPresent());
            }
            case "team_max_members": {
                return optionalTeam.map(this.plugin.getPrestigeService()::progress).map(this.plugin.getPrestigeService()::memberLimit).map(String::valueOf).orElse("0");
            }
            case "team_kills_total": {
                return optionalTeam.map(team -> team.getMembers().keySet().stream().map(Bukkit::getOfflinePlayer).mapToInt(offlinePlayer -> offlinePlayer.getStatistic(Statistic.PLAYER_KILLS)).sum()).map(String::valueOf).orElse(this.getNotInTeamPlaceholder());
            }
            case "team_deaths_total": {
                return optionalTeam.map(team -> team.getMembers().keySet().stream().map(Bukkit::getOfflinePlayer).mapToInt(offlinePlayer -> offlinePlayer.getStatistic(Statistic.DEATHS)).sum()).map(String::valueOf).orElse(this.getNotInTeamPlaceholder());
            }
            case "player_invites_status": {
                return Optional.ofNullable(this.plugin.getUsersStorageUtil().getUsermap().get(player.getUniqueId())).map(TeamPlayer::getPreferences).map(Preferences::isAcceptInvitations).map(String::valueOf).orElse(null);
            }
            case "player_team_chat_talking": {
                return Optional.of(UsersStorage.ChatType.TEAM_CHAT.equals(this.plugin.getUsersStorageUtil().getChatPlayers().get(player.getUniqueId()))).map(String::valueOf).orElse(this.getNotInTeamPlaceholder());
            }
            case "player_ally_chat_talking": {
                return Optional.of(UsersStorage.ChatType.ALLY_CHAT.equals(this.plugin.getUsersStorageUtil().getChatPlayers().get(player.getUniqueId()))).map(String::valueOf).orElse(this.getNotInTeamPlaceholder());
            }
        }
        return null;
    }
}


/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.core.progression;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.models.Team;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class EligibilityService
implements Listener {
    private final UltimateTeams plugin;
    private final Map<UUID, Long> onlineSince = new ConcurrentHashMap<UUID, Long>();
    private final Map<UUID, Long> recentMillis = new ConcurrentHashMap<UUID, Long>();
    private final Map<String, Long> joinedAt = new ConcurrentHashMap<String, Long>();

    public EligibilityService(UltimateTeams plugin) {
        this.plugin = plugin;
    }

    public void initialize(Collection<Team> teams) throws SQLException {
        ResultSet r;
        PreparedStatement p;
        long cutoff = LocalDate.now().minusDays(this.plugin.getCoreConfig().recentPlaytimeWindowDays()).toEpochDay();
        try (Connection c = this.plugin.getCoreRepository().connection();){
            p = c.prepareStatement("SELECT player_uuid,SUM(millis) FROM coreteams_playtime WHERE day_epoch>=? GROUP BY player_uuid");
            try {
                p.setLong(1, cutoff);
                r = p.executeQuery();
                try {
                    while (r.next()) {
                        this.recentMillis.put(UUID.fromString(r.getString(1)), r.getLong(2));
                    }
                }
                finally {
                    if (r != null) {
                        r.close();
                    }
                }
            }
            finally {
                if (p != null) {
                    p.close();
                }
            }
        }
        c = this.plugin.getCoreRepository().connection();
        try {
            p = c.prepareStatement("SELECT team_id,player_uuid,MAX(created_at) FROM coreteams_member_history WHERE event_type='JOIN' GROUP BY team_id,player_uuid");
            try {
                r = p.executeQuery();
                try {
                    while (r.next()) {
                        this.joinedAt.put(EligibilityService.key(r.getInt(1), UUID.fromString(r.getString(2))), r.getLong(3));
                    }
                }
                finally {
                    if (r != null) {
                        r.close();
                    }
                }
            }
            finally {
                if (p != null) {
                    p.close();
                }
            }
        }
        finally {
            if (c != null) {
                c.close();
            }
        }
        for (Team team : teams) {
            long fallback = this.plugin.getCoreRepository().progress(team.getId()).createdAt();
            for (UUID member : team.getMembers().keySet()) {
                this.joinedAt.putIfAbsent(EligibilityService.key(team.getId(), member), fallback);
            }
        }
    }

    public void memberJoined(int teamId, UUID player) {
        this.joinedAt.put(EligibilityService.key(teamId, player), System.currentTimeMillis());
    }

    public void memberLeft(int teamId, UUID player) {
        this.joinedAt.remove(EligibilityService.key(teamId, player));
    }

    public long tenureHours(int teamId, UUID player) {
        return Math.max(0L, (System.currentTimeMillis() - this.joinedAt.getOrDefault(EligibilityService.key(teamId, player), System.currentTimeMillis())) / 3600000L);
    }

    public long recentHours(UUID player) {
        long millis = this.recentMillis.getOrDefault(player, 0L);
        Long start = this.onlineSince.get(player);
        if (start != null) {
            millis += System.currentTimeMillis() - start;
        }
        return millis / 3600000L;
    }

    @EventHandler
    public void join(PlayerJoinEvent e) {
        this.onlineSince.put(e.getPlayer().getUniqueId(), System.currentTimeMillis());
    }

    @EventHandler
    public void quit(PlayerQuitEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        Long start = this.onlineSince.remove(id);
        if (start == null) {
            return;
        }
        long elapsed = Math.max(0L, System.currentTimeMillis() - start);
        this.recentMillis.merge(id, elapsed, Long::sum);
        this.plugin.runAsync(task -> this.persist(id, elapsed));
    }

    private void persist(UUID player, long elapsed) {
        long day = LocalDate.now().toEpochDay();
        try (Connection c = this.plugin.getCoreRepository().connection();){
            c.setAutoCommit(false);
            try {
                long current = 0L;
                try (PreparedStatement q = c.prepareStatement("SELECT millis FROM coreteams_playtime WHERE player_uuid=? AND day_epoch=?");){
                    q.setString(1, player.toString());
                    q.setLong(2, day);
                    try (ResultSet r = q.executeQuery();){
                        if (r.next()) {
                            current = r.getLong(1);
                        }
                    }
                }
                if (current == 0L) {
                    try (PreparedStatement i = c.prepareStatement("INSERT INTO coreteams_playtime(player_uuid,day_epoch,millis) VALUES(?,?,?)");){
                        i.setString(1, player.toString());
                        i.setLong(2, day);
                        i.setLong(3, elapsed);
                        try {
                            i.executeUpdate();
                        }
                        catch (SQLException duplicate) {
                            try (PreparedStatement u = c.prepareStatement("UPDATE coreteams_playtime SET millis=millis+? WHERE player_uuid=? AND day_epoch=?");){
                                u.setLong(1, elapsed);
                                u.setString(2, player.toString());
                                u.setLong(3, day);
                                u.executeUpdate();
                            }
                        }
                    }
                } else {
                    try (PreparedStatement u = c.prepareStatement("UPDATE coreteams_playtime SET millis=millis+? WHERE player_uuid=? AND day_epoch=?");){
                        u.setLong(1, elapsed);
                        u.setString(2, player.toString());
                        u.setLong(3, day);
                        u.executeUpdate();
                    }
                }
                c.commit();
            }
            catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
        }
        catch (SQLException ex) {
            this.plugin.getLogger().warning("Could not persist recent playtime: " + ex.getMessage());
        }
    }

    private static String key(int teamId, UUID player) {
        return teamId + ":" + String.valueOf(player);
    }
}


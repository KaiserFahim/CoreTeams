package dev.xf3d3.ultimateteams.core.progression;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.models.Team;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Lightweight recent-playtime and team-tenure cache used by eligible-member rules. */
public final class EligibilityService implements Listener {
    private final UltimateTeams plugin;private final Map<UUID,Long> onlineSince=new ConcurrentHashMap<>(),recentMillis=new ConcurrentHashMap<>();private final Map<String,Long> joinedAt=new ConcurrentHashMap<>();
    public EligibilityService(UltimateTeams plugin){this.plugin=plugin;}
    public void initialize(Collection<Team> teams)throws SQLException{long cutoff=LocalDate.now().minusDays(plugin.getCoreConfig().recentPlaytimeWindowDays()).toEpochDay();try(Connection c=plugin.getCoreRepository().connection();PreparedStatement p=c.prepareStatement("SELECT player_uuid,SUM(millis) FROM coreteams_playtime WHERE day_epoch>=? GROUP BY player_uuid")){p.setLong(1,cutoff);try(ResultSet r=p.executeQuery()){while(r.next())recentMillis.put(UUID.fromString(r.getString(1)),r.getLong(2));}}try(Connection c=plugin.getCoreRepository().connection();PreparedStatement p=c.prepareStatement("SELECT team_id,player_uuid,MAX(created_at) FROM coreteams_member_history WHERE event_type='JOIN' GROUP BY team_id,player_uuid");ResultSet r=p.executeQuery()){while(r.next())joinedAt.put(key(r.getInt(1),UUID.fromString(r.getString(2))),r.getLong(3));}for(Team team:teams){long fallback=plugin.getCoreRepository().progress(team.getId()).createdAt();for(UUID member:team.getMembers().keySet())joinedAt.putIfAbsent(key(team.getId(),member),fallback);}}
    public void memberJoined(int teamId,UUID player){joinedAt.put(key(teamId,player),System.currentTimeMillis());}public void memberLeft(int teamId,UUID player){joinedAt.remove(key(teamId,player));}
    public long tenureHours(int teamId,UUID player){return Math.max(0,(System.currentTimeMillis()-joinedAt.getOrDefault(key(teamId,player),System.currentTimeMillis()))/3_600_000L);}
    public long recentHours(UUID player){long millis=recentMillis.getOrDefault(player,0L);Long start=onlineSince.get(player);if(start!=null)millis+=System.currentTimeMillis()-start;return millis/3_600_000L;}
    @EventHandler public void join(PlayerJoinEvent e){onlineSince.put(e.getPlayer().getUniqueId(),System.currentTimeMillis());}
    @EventHandler public void quit(PlayerQuitEvent e){UUID id=e.getPlayer().getUniqueId();Long start=onlineSince.remove(id);if(start==null)return;long elapsed=Math.max(0,System.currentTimeMillis()-start);recentMillis.merge(id,elapsed,Long::sum);plugin.runAsync(task->persist(id,elapsed));}
    private void persist(UUID player,long elapsed){long day=LocalDate.now().toEpochDay();try(Connection c=plugin.getCoreRepository().connection()){c.setAutoCommit(false);try{long current=0;try(PreparedStatement q=c.prepareStatement("SELECT millis FROM coreteams_playtime WHERE player_uuid=? AND day_epoch=?")){q.setString(1,player.toString());q.setLong(2,day);try(ResultSet r=q.executeQuery()){if(r.next())current=r.getLong(1);}}if(current==0){try(PreparedStatement i=c.prepareStatement("INSERT INTO coreteams_playtime(player_uuid,day_epoch,millis) VALUES(?,?,?)")){i.setString(1,player.toString());i.setLong(2,day);i.setLong(3,elapsed);try{i.executeUpdate();}catch(SQLException duplicate){try(PreparedStatement u=c.prepareStatement("UPDATE coreteams_playtime SET millis=millis+? WHERE player_uuid=? AND day_epoch=?")){u.setLong(1,elapsed);u.setString(2,player.toString());u.setLong(3,day);u.executeUpdate();}}}}else try(PreparedStatement u=c.prepareStatement("UPDATE coreteams_playtime SET millis=millis+? WHERE player_uuid=? AND day_epoch=?")){u.setLong(1,elapsed);u.setString(2,player.toString());u.setLong(3,day);u.executeUpdate();}c.commit();}catch(SQLException ex){c.rollback();throw ex;}}catch(SQLException ex){plugin.getLogger().warning("Could not persist recent playtime: "+ex.getMessage());}}
    private static String key(int teamId,UUID player){return teamId+":"+player;}
}

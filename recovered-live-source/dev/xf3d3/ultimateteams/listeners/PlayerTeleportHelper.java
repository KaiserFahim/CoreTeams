/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.listeners;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.libraries.minedown.adventure.MineDown;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class PlayerTeleportHelper
implements Listener {
    private final UltimateTeams plugin;

    public PlayerTeleportHelper(@NotNull UltimateTeams plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (!this.plugin.getUtils().getPendingTeleport().containsKey(event.getPlayer().getUniqueId())) {
            return;
        }
        if (event.getFrom().getBlockX() != event.getTo().getBlockX() || event.getFrom().getBlockY() != event.getTo().getBlockY() || event.getFrom().getBlockZ() != event.getTo().getBlockZ()) {
            event.getPlayer().sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getHome().getTeleportMoved(), new String[0]));
            this.plugin.getUtils().getPendingTeleport().get(event.getPlayer().getUniqueId()).cancel();
            this.plugin.getUtils().getPendingTeleport().remove(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof Player) {
            Player player = (Player)entity;
            if (this.plugin.getUtils().getPendingTeleport().containsKey(player.getUniqueId())) {
                event.getEntity().sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getHome().getTeleportMoved(), new String[0]));
                this.plugin.getUtils().getPendingTeleport().get(player.getUniqueId()).cancel();
                this.plugin.getUtils().getPendingTeleport().remove(player.getUniqueId());
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (!this.plugin.getUtils().getPendingTeleport().containsKey(event.getPlayer().getUniqueId())) {
            return;
        }
        this.plugin.getUtils().getPendingTeleport().get(event.getPlayer().getUniqueId()).cancel();
        this.plugin.getUtils().getPendingTeleport().remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        if (!this.plugin.getUtils().getPendingTeleport().containsKey(event.getPlayer().getUniqueId())) {
            return;
        }
        this.plugin.getUtils().getPendingTeleport().get(event.getPlayer().getUniqueId()).cancel();
        this.plugin.getUtils().getPendingTeleport().remove(event.getPlayer().getUniqueId());
    }
}


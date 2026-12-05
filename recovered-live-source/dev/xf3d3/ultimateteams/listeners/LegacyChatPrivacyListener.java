/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.listeners;

import dev.xf3d3.ultimateteams.utils.UsersStorage;
import java.util.Map;
import java.util.UUID;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

public final class LegacyChatPrivacyListener
implements Listener {
    private final Map<UUID, UsersStorage.ChatType> chatPlayers;

    public LegacyChatPrivacyListener(Map<UUID, UsersStorage.ChatType> chatPlayers) {
        this.chatPlayers = chatPlayers;
    }

    @EventHandler(priority=EventPriority.LOWEST)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        UsersStorage.ChatType chatType = this.chatPlayers.get(event.getPlayer().getUniqueId());
        if (chatType == UsersStorage.ChatType.TEAM_CHAT || chatType == UsersStorage.ChatType.ALLY_CHAT) {
            event.setCancelled(true);
            event.getRecipients().clear();
        }
    }
}


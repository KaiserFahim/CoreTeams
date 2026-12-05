package dev.xf3d3.ultimateteams.listeners;

import dev.xf3d3.ultimateteams.utils.UsersStorage;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

import java.util.Map;
import java.util.UUID;

/** Prevents legacy chat bridges from forwarding private chat before Paper's chat event fires. */
@SuppressWarnings("deprecation")
public final class LegacyChatPrivacyListener implements Listener {
    private final Map<UUID, UsersStorage.ChatType> chatPlayers;

    public LegacyChatPrivacyListener(Map<UUID, UsersStorage.ChatType> chatPlayers) {
        this.chatPlayers = chatPlayers;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        UsersStorage.ChatType chatType = chatPlayers.get(event.getPlayer().getUniqueId());
        if (chatType == UsersStorage.ChatType.TEAM_CHAT || chatType == UsersStorage.ChatType.ALLY_CHAT) {
            event.setCancelled(true);
            event.getRecipients().clear();
        }
        // Paper propagates cancellation to AsyncChatEvent. PlayerChatEvent still handles
        // that cancelled event and delivers the private message exactly once.
    }
}

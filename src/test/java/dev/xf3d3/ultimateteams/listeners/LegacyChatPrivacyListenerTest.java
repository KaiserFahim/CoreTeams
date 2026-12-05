package dev.xf3d3.ultimateteams.listeners;

import dev.xf3d3.ultimateteams.utils.UsersStorage;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SuppressWarnings("deprecation")
class LegacyChatPrivacyListenerTest {
    private final UUID playerId = UUID.randomUUID();
    private final Player player = (Player) Proxy.newProxyInstance(
            Player.class.getClassLoader(), new Class<?>[]{Player.class}, (proxy, method, args) -> switch (method.getName()) {
                case "getUniqueId" -> playerId;
                case "hashCode" -> playerId.hashCode();
                case "equals" -> proxy == args[0];
                case "toString" -> "ChatTestPlayer";
                default -> throw new UnsupportedOperationException(method.getName());
            });
    private final Map<UUID, UsersStorage.ChatType> chatPlayers = new HashMap<>();
    private final LegacyChatPrivacyListener listener = new LegacyChatPrivacyListener(chatPlayers);

    @Test
    void teamChatIsCancelledBeforeLegacyBridgeCanForwardIt() {
        assertPrivateChatBlocked(UsersStorage.ChatType.TEAM_CHAT);
    }

    @Test
    void allyChatIsCancelledBeforeLegacyBridgeCanForwardIt() {
        assertPrivateChatBlocked(UsersStorage.ChatType.ALLY_CHAT);
    }

    @Test
    void globalChatKeepsMessageAndRecipients() {
        AsyncPlayerChatEvent event = event();
        listener.onPlayerChat(event);

        assertFalse(event.isCancelled());
        assertEquals(Set.of(player), event.getRecipients());
        assertEquals("private message", event.getMessage());
    }

    @Test
    void returningToGlobalChatStopsBlockingMessages() {
        chatPlayers.put(playerId, UsersStorage.ChatType.TEAM_CHAT);
        listener.onPlayerChat(event());
        chatPlayers.remove(playerId);

        AsyncPlayerChatEvent global = event();
        listener.onPlayerChat(global);
        assertFalse(global.isCancelled());
        assertEquals(Set.of(player), global.getRecipients());
    }

    @Test
    void existingGlobalCancellationIsPreserved() {
        AsyncPlayerChatEvent event = event();
        event.setCancelled(true);
        listener.onPlayerChat(event);
        assertTrue(event.isCancelled());
    }

    @Test
    void privateRoutingStillReceivesCancelledPaperEvents() throws Exception {
        EventHandler guard = LegacyChatPrivacyListener.class
                .getMethod("onPlayerChat", AsyncPlayerChatEvent.class).getAnnotation(EventHandler.class);
        assertEquals(EventPriority.LOWEST, guard.priority());
        EventHandler routing = PlayerChatEvent.class
                .getMethod("onPlayerChat", io.papermc.paper.event.player.AsyncChatEvent.class)
                .getAnnotation(EventHandler.class);
        assertFalse(routing.ignoreCancelled(), "Paper propagates the legacy guard's cancellation to private routing");
    }

    private void assertPrivateChatBlocked(UsersStorage.ChatType chatType) {
        chatPlayers.put(playerId, chatType);
        AsyncPlayerChatEvent event = event();
        listener.onPlayerChat(event);

        assertTrue(event.isCancelled());
        assertTrue(event.getRecipients().isEmpty());
        assertEquals("private message", event.getMessage(), "The private router still needs the original message");
    }

    private AsyncPlayerChatEvent event() {
        return new AsyncPlayerChatEvent(true, player, "private message", new HashSet<>(Set.of(player)));
    }
}

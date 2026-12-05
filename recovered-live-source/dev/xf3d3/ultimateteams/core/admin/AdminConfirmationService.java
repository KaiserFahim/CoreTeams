/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.core.admin;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.libraries.minedown.adventure.MineDown;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class AdminConfirmationService
implements Listener {
    private final UltimateTeams plugin;
    private final Map<UUID, Pending> pending = new ConcurrentHashMap<UUID, Pending>();

    public AdminConfirmationService(UltimateTeams plugin) {
        this.plugin = plugin;
    }

    public void request(Player player, String permission, String action, String target, String current, String next, String impact, Runnable confirmed) {
        UUID token = UUID.randomUUID();
        this.pending.put(token, new Pending(player.getUniqueId(), permission, System.currentTimeMillis() + 30000L, confirmed));
        Inventory inventory = Bukkit.createInventory((InventoryHolder)new ConfirmationHolder(token), (int)27, (Component)MineDown.parse(this.plugin.getCoreConfig().guiTitle("admin-confirmation.title", "&8Confirm \u2022 %action%").replace("%action%", action), new String[0]));
        inventory.setItem(this.plugin.getCoreConfig().guiInt("admin-confirmation.details.slot", 13), AdminConfirmationService.item(this.plugin.getCoreConfig().guiMaterial("admin-confirmation.details.material", Material.WRITABLE_BOOK), "&e" + action, "&7Target: " + target, "&7Current: " + current, "&7New: " + next, "&7Impact: " + impact, "&cThis action may be irreversible."));
        inventory.setItem(this.plugin.getCoreConfig().guiInt("admin-confirmation.confirm.slot", 11), AdminConfirmationService.item(this.plugin.getCoreConfig().guiMaterial("admin-confirmation.confirm.material", Material.LIME_CONCRETE), this.plugin.getCoreConfig().guiTitle("admin-confirmation.confirm.name", "&aCONFIRM"), "&7Permission and state are checked again."));
        inventory.setItem(this.plugin.getCoreConfig().guiInt("admin-confirmation.cancel.slot", 15), AdminConfirmationService.item(this.plugin.getCoreConfig().guiMaterial("admin-confirmation.cancel.material", Material.RED_CONCRETE), this.plugin.getCoreConfig().guiTitle("admin-confirmation.cancel.name", "&cCANCEL"), "&7No changes will be made."));
        player.openInventory(inventory);
    }

    @EventHandler
    public void click(InventoryClickEvent event) {
        ConfirmationHolder holder;
        InventoryHolder inventoryHolder;
        block8: {
            block7: {
                inventoryHolder = event.getInventory().getHolder();
                if (!(inventoryHolder instanceof ConfirmationHolder)) break block7;
                holder = (ConfirmationHolder)inventoryHolder;
                inventoryHolder = event.getWhoClicked();
                if (inventoryHolder instanceof Player) break block8;
            }
            return;
        }
        Player player = (Player)inventoryHolder;
        event.setCancelled(true);
        int slot = event.getRawSlot();
        int confirmSlot = this.plugin.getCoreConfig().guiInt("admin-confirmation.confirm.slot", 11);
        int cancelSlot = this.plugin.getCoreConfig().guiInt("admin-confirmation.cancel.slot", 15);
        if (slot != confirmSlot && slot != cancelSlot) {
            return;
        }
        Pending request = this.pending.remove(holder.token);
        player.closeInventory();
        if (slot == cancelSlot || request == null) {
            return;
        }
        if (!request.player().equals(player.getUniqueId()) || System.currentTimeMillis() > request.expiresAt()) {
            player.sendMessage(MineDown.parse("&cThat confirmation expired.", new String[0]));
            return;
        }
        if (!player.hasPermission(request.permission())) {
            player.sendMessage(MineDown.parse("&cYou no longer have permission for that action.", new String[0]));
            return;
        }
        request.confirmed().run();
    }

    @EventHandler
    public void close(InventoryCloseEvent event) {
        InventoryHolder inventoryHolder = event.getInventory().getHolder();
        if (inventoryHolder instanceof ConfirmationHolder) {
            ConfirmationHolder holder = (ConfirmationHolder)inventoryHolder;
            this.plugin.runSyncDelayed(() -> this.pending.remove(holder.token), 1L);
        }
    }

    private static ItemStack item(Material material, String name, String ... lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(MineDown.parse(name, new String[0]));
        ArrayList<Component> lines = new ArrayList<Component>();
        for (String line : lore) {
            lines.add(MineDown.parse(line, new String[0]));
        }
        meta.lore(lines);
        stack.setItemMeta(meta);
        return stack;
    }

    private record Pending(UUID player, String permission, long expiresAt, Runnable confirmed) {
    }

    private record ConfirmationHolder(UUID token) implements InventoryHolder
    {
        public Inventory getInventory() {
            return null;
        }
    }
}


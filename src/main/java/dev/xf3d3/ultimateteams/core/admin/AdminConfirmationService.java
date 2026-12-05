package dev.xf3d3.ultimateteams.core.admin;

import de.themoep.minedown.adventure.MineDown;
import dev.xf3d3.ultimateteams.UltimateTeams;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** One-use, expiring confirmation inventory for destructive staff actions. */
public final class AdminConfirmationService implements Listener {
    private final UltimateTeams plugin;
    private final Map<UUID,Pending> pending=new ConcurrentHashMap<>();

    public AdminConfirmationService(UltimateTeams plugin){this.plugin=plugin;}

    public void request(Player player,String permission,String action,String target,String current,String next,String impact,Runnable confirmed){
        UUID token=UUID.randomUUID();pending.put(token,new Pending(player.getUniqueId(),permission,System.currentTimeMillis()+30_000L,confirmed));
        Inventory inventory=Bukkit.createInventory(new ConfirmationHolder(token),27,MineDown.parse(plugin.getCoreConfig().guiTitle("admin-confirmation.title","&8Confirm • %action%").replace("%action%",action)));
        inventory.setItem(plugin.getCoreConfig().guiInt("admin-confirmation.details.slot",13),item(plugin.getCoreConfig().guiMaterial("admin-confirmation.details.material",Material.WRITABLE_BOOK),"&e"+action,"&7Target: "+target,"&7Current: "+current,"&7New: "+next,"&7Impact: "+impact,"&cThis action may be irreversible."));
        inventory.setItem(plugin.getCoreConfig().guiInt("admin-confirmation.confirm.slot",11),item(plugin.getCoreConfig().guiMaterial("admin-confirmation.confirm.material",Material.LIME_CONCRETE),plugin.getCoreConfig().guiTitle("admin-confirmation.confirm.name","&aCONFIRM"),"&7Permission and state are checked again."));
        inventory.setItem(plugin.getCoreConfig().guiInt("admin-confirmation.cancel.slot",15),item(plugin.getCoreConfig().guiMaterial("admin-confirmation.cancel.material",Material.RED_CONCRETE),plugin.getCoreConfig().guiTitle("admin-confirmation.cancel.name","&cCANCEL"),"&7No changes will be made."));
        player.openInventory(inventory);
    }

    @EventHandler public void click(InventoryClickEvent event){
        if(!(event.getInventory().getHolder() instanceof ConfirmationHolder holder)||!(event.getWhoClicked() instanceof Player player))return;
        event.setCancelled(true);int slot=event.getRawSlot(),confirmSlot=plugin.getCoreConfig().guiInt("admin-confirmation.confirm.slot",11),cancelSlot=plugin.getCoreConfig().guiInt("admin-confirmation.cancel.slot",15);if(slot!=confirmSlot&&slot!=cancelSlot)return;
        Pending request=pending.remove(holder.token);player.closeInventory();
        if(slot==cancelSlot||request==null)return;
        if(!request.player().equals(player.getUniqueId())||System.currentTimeMillis()>request.expiresAt()){player.sendMessage(MineDown.parse("&cThat confirmation expired."));return;}
        if(!player.hasPermission(request.permission())){player.sendMessage(MineDown.parse("&cYou no longer have permission for that action."));return;}
        request.confirmed().run();
    }

    @EventHandler public void close(InventoryCloseEvent event){
        if(event.getInventory().getHolder() instanceof ConfirmationHolder holder)
            plugin.runSyncDelayed(()->pending.remove(holder.token),1);
    }

    private static ItemStack item(Material material,String name,String... lore){ItemStack stack=new ItemStack(material);ItemMeta meta=stack.getItemMeta();meta.displayName(MineDown.parse(name));List<net.kyori.adventure.text.Component> lines=new ArrayList<>();for(String line:lore)lines.add(MineDown.parse(line));meta.lore(lines);stack.setItemMeta(meta);return stack;}
    private record Pending(UUID player,String permission,long expiresAt,Runnable confirmed){}
    private record ConfirmationHolder(UUID token) implements InventoryHolder{public Inventory getInventory(){return null;}}
}

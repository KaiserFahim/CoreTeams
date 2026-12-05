/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.commands.subCommands.echest;

import com.google.common.collect.Maps;
import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.libraries.folialib.wrapper.task.WrappedTask;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.libraries.minedown.adventure.MineDown;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.models.TeamEnderChest;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

public class TeamEnderChestSubCommand
implements Listener {
    private final UltimateTeams plugin;
    private static final Map<UUID, TeamChestView> activeViews = Maps.newConcurrentMap();
    private static final Map<String, Inventory> sharedInventories = Maps.newConcurrentMap();
    private static final Map<String, Set<UUID>> inventoryViewers = Maps.newConcurrentMap();
    private static final Map<String, WrappedTask> pendingSaveTasks = Maps.newConcurrentMap();
    private static final long SAVE_DELAY_TICKS = 20L;
    private static final Object INVENTORY_LOCK = new Object();
    private static final Set<UUID> openingChests = ConcurrentHashMap.newKeySet();

    public TeamEnderChestSubCommand(@NotNull UltimateTeams plugin) {
        this.plugin = plugin;
    }

    private String getInventoryKey(int teamId, int chestNumber) {
        return teamId + "-" + chestNumber;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public void invalidateChest(int teamId, int chestNumber) {
        String key = this.getInventoryKey(teamId, chestNumber);
        Map<String, WrappedTask> map = INVENTORY_LOCK;
        synchronized (map) {
            Set<UUID> viewers = inventoryViewers.remove(key);
            sharedInventories.remove(key);
            if (viewers != null) {
                for (UUID viewerId : viewers) {
                    Player viewer = Bukkit.getPlayer((UUID)viewerId);
                    if (viewer == null || !viewer.isOnline()) continue;
                    activeViews.remove(viewerId);
                    this.plugin.getScheduler().runLater(() -> viewer.closeInventory(), 1L);
                }
            }
        }
        map = pendingSaveTasks;
        synchronized (map) {
            WrappedTask pendingTask = pendingSaveTasks.remove(key);
            if (pendingTask != null) {
                this.plugin.getScheduler().cancelTask(pendingTask);
            }
        }
    }

    private Inventory getOrCreateSharedInventory(@NotNull Team team, @NotNull TeamEnderChest chest, int chestNumber) {
        String key = this.getInventoryKey(team.getId(), chestNumber);
        Inventory inventory = sharedInventories.get(key);
        if (inventory == null) {
            String title = "Team Chest #" + chestNumber;
            inventory = Bukkit.createInventory((InventoryHolder)new TeamChestHolder(team.getId(), chestNumber), (int)chest.getSize(), (Component)MineDown.parse(title, new String[0]));
            ItemStack[] contents = chest.getContents();
            for (int i = 0; i < contents.length && i < inventory.getSize(); ++i) {
                inventory.setItem(i, contents[i]);
            }
            sharedInventories.put(key, inventory);
            inventoryViewers.put(key, ConcurrentHashMap.newKeySet());
            if (this.plugin.getSettings().getGeneral().isDeveloperDebugMode()) {
                this.plugin.log(Level.INFO, "Created shared inventory for team " + team.getName() + " chest #" + chestNumber, new Throwable[0]);
            }
        }
        return inventory;
    }

    public void openDirectEnderChest(@NotNull Player viewer, @NotNull Team team, int chestNumber) {
        if (this.plugin.getStorageAuditService() != null && !this.plugin.getStorageAuditService().canOpen(team, chestNumber) && !viewer.hasPermission("ultimateteams.admin.echest.see")) {
            viewer.sendMessage(MineDown.parse("&cYour team's Prestige storage tier does not unlock that container.", new String[0]));
            return;
        }
        if (!team.hasEnderChest(chestNumber)) {
            viewer.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getEchest().getNotExist().replace("%NUMBER%", String.valueOf(chestNumber)), new String[0]));
            return;
        }
        UUID playerUUID = viewer.getUniqueId();
        if (openingChests.contains(playerUUID)) {
            return;
        }
        openingChests.add(playerUUID);
        if (viewer.getOpenInventory().getType() != InventoryType.CRAFTING) {
            viewer.closeInventory();
        }
        this.plugin.getScheduler().runAtEntityLater((Entity)viewer, () -> {
            try {
                Inventory inventory;
                if (!viewer.isOnline()) {
                    return;
                }
                Optional<TeamEnderChest> chestOpt = team.getEnderChest(chestNumber);
                if (chestOpt.isEmpty()) {
                    return;
                }
                TeamEnderChest chest = chestOpt.get();
                String key = this.getInventoryKey(team.getId(), chestNumber);
                Object object = INVENTORY_LOCK;
                synchronized (object) {
                    inventory = this.getOrCreateSharedInventory(team, chest, chestNumber);
                    activeViews.put(playerUUID, new TeamChestView(team.getId(), chestNumber));
                    inventoryViewers.computeIfAbsent(key, k -> ConcurrentHashMap.newKeySet()).add(playerUUID);
                }
                viewer.openInventory(inventory);
                viewer.updateInventory();
                if (this.plugin.getStorageAuditService() != null) {
                    this.plugin.getStorageAuditService().opened(viewer, team, chestNumber, inventory.getContents());
                }
                if (this.plugin.getSettings().getGeneral().isDeveloperDebugMode()) {
                    this.plugin.log(Level.INFO, "Player/Admin " + viewer.getName() + " opened chest #" + chestNumber + " for team " + team.getName(), new Throwable[0]);
                }
            }
            finally {
                openingChests.remove(playerUUID);
            }
        }, () -> openingChests.remove(playerUUID), 1L);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void scheduleDebouncedSave(@NotNull Team team, int chestNumber, @NotNull ItemStack[] snapshot) {
        String key = this.getInventoryKey(team.getId(), chestNumber);
        Map<String, WrappedTask> map = pendingSaveTasks;
        synchronized (map) {
            WrappedTask existingTask = pendingSaveTasks.get(key);
            if (existingTask != null) {
                this.plugin.getScheduler().cancelTask(existingTask);
                pendingSaveTasks.remove(key);
            }
            WrappedTask task = this.plugin.getScheduler().runLater(() -> {
                Map<String, WrappedTask> map = pendingSaveTasks;
                synchronized (map) {
                    pendingSaveTasks.remove(key);
                }
                team.getEnderChest(chestNumber).ifPresent(chest -> {
                    chest.setContents(snapshot);
                    this.plugin.runAsync(t -> this.plugin.getTeamStorageUtil().updateTeamData(null, team));
                    if (this.plugin.getSettings().getGeneral().isDeveloperDebugMode()) {
                        this.plugin.log(Level.INFO, "Auto-saved team ender chest #" + chestNumber + " for team " + team.getName(), new Throwable[0]);
                    }
                });
            }, 20L);
            pendingSaveTasks.put(key, task);
        }
    }

    public void openEnderChest(@NotNull CommandSender sender, int chestNumber) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getPlayerOnlyCommand(), new String[0]));
            return;
        }
        Player player = (Player)sender;
        if (!this.plugin.getSettings().getTeam().getEchest().isEnabled()) {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getFunctionDisabled(), new String[0]));
            return;
        }
        Optional<Team> teamOpt = this.plugin.getTeamStorageUtil().findTeamByMember(player.getUniqueId());
        if (teamOpt.isEmpty()) {
            player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getInfo().getNotInTeam(), new String[0]));
            return;
        }
        Team team = teamOpt.get();
        this.openDirectEnderChest(player, team, chestNumber);
        sender.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getEchest().getOpened().replace("%NUMBER%", String.valueOf(chestNumber)), new String[0]));
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    @EventHandler(priority=EventPriority.MONITOR)
    public void onInventoryClick(InventoryClickEvent event) {
        int teamId;
        int n2;
        int n;
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        if (!activeViews.containsKey(event.getWhoClicked().getUniqueId())) {
            return;
        }
        InventoryHolder inventoryHolder = event.getInventory().getHolder();
        if (!(inventoryHolder instanceof TeamChestHolder)) return;
        TeamChestHolder teamChestHolder = (TeamChestHolder)inventoryHolder;
        try {
            n2 = n = teamChestHolder.teamId();
            if (!true) return;
            teamId = n;
        }
        catch (Throwable throwable) {
            throw new MatchException(throwable.toString(), throwable);
        }
        n2 = n = teamChestHolder.chestNumber();
        if (!true) return;
        int chestNumber = n;
        if (event.isCancelled()) {
            return;
        }
        ItemStack[] snapshot = event.getInventory().getContents();
        this.plugin.getTeamStorageUtil().findTeam(teamId).ifPresent(team -> this.scheduleDebouncedSave((Team)team, chestNumber, snapshot));
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    @EventHandler(priority=EventPriority.MONITOR)
    public void onInventoryDrag(InventoryDragEvent event) {
        int teamId;
        int n2;
        int n;
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        InventoryHolder inventoryHolder = event.getInventory().getHolder();
        if (!(inventoryHolder instanceof TeamChestHolder)) return;
        TeamChestHolder teamChestHolder = (TeamChestHolder)inventoryHolder;
        try {
            n2 = n = teamChestHolder.teamId();
            if (!true) return;
            teamId = n;
        }
        catch (Throwable throwable) {
            throw new MatchException(throwable.toString(), throwable);
        }
        n2 = n = teamChestHolder.chestNumber();
        if (!true) return;
        int chestNumber = n;
        if (event.isCancelled()) {
            return;
        }
        ItemStack[] snapshot = event.getInventory().getContents();
        this.plugin.getTeamStorageUtil().findTeam(teamId).ifPresent(team -> this.scheduleDebouncedSave((Team)team, chestNumber, snapshot));
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        HumanEntity humanEntity = event.getPlayer();
        if (!(humanEntity instanceof Player)) {
            return;
        }
        Player player = (Player)humanEntity;
        UUID playerUUID = player.getUniqueId();
        TeamChestView view = activeViews.remove(playerUUID);
        if (view == null) {
            return;
        }
        if (!(event.getInventory().getHolder() instanceof TeamChestHolder)) {
            return;
        }
        this.plugin.getTeamStorageUtil().findTeam(view.teamId).ifPresent(team -> {
            if (this.plugin.getStorageAuditService() != null) {
                this.plugin.getStorageAuditService().closed(player, (Team)team, view.chestNumber, event.getInventory().getContents());
            }
        });
        String key = this.getInventoryKey(view.teamId, view.chestNumber);
        Object object = INVENTORY_LOCK;
        synchronized (object) {
            Set<UUID> viewers = inventoryViewers.get(key);
            if (viewers != null) {
                viewers.remove(playerUUID);
                if (viewers.isEmpty()) {
                    Team team2;
                    Optional<TeamEnderChest> chestOpt;
                    Map<String, WrappedTask> map = pendingSaveTasks;
                    synchronized (map) {
                        WrappedTask pendingTaskId = pendingSaveTasks.remove(key);
                        if (pendingTaskId != null) {
                            this.plugin.getScheduler().cancelTask(pendingTaskId);
                        }
                    }
                    Optional<Team> teamOpt = this.plugin.getTeamStorageUtil().findTeam(view.teamId);
                    if (teamOpt.isPresent() && (chestOpt = (team2 = teamOpt.get()).getEnderChest(view.chestNumber)).isPresent()) {
                        TeamEnderChest chest = chestOpt.get();
                        ItemStack[] contents = event.getInventory().getContents();
                        chest.setContents(contents);
                        this.plugin.runAsync(task -> this.plugin.getTeamStorageUtil().updateTeamData(player, team2));
                        if (this.plugin.getSettings().getGeneral().isDeveloperDebugMode()) {
                            this.plugin.log(Level.INFO, "Saved and unloaded team ender chest #" + view.chestNumber + " for team " + team2.getName(), new Throwable[0]);
                        }
                    }
                    sharedInventories.remove(key);
                    inventoryViewers.remove(key);
                    if (this.plugin.getSettings().getGeneral().isDeveloperDebugMode()) {
                        this.plugin.log(Level.INFO, "Removed shared inventory " + key + " (no more viewers)", new Throwable[0]);
                    }
                } else if (this.plugin.getSettings().getGeneral().isDeveloperDebugMode()) {
                    this.plugin.log(Level.INFO, "Player " + player.getName() + " closed chest, " + viewers.size() + " viewer(s) remaining", new Throwable[0]);
                }
            }
        }
    }

    private record TeamChestHolder(int teamId, int chestNumber) implements InventoryHolder
    {
        @NotNull
        public Inventory getInventory() {
            return null;
        }
    }

    private record TeamChestView(int teamId, int chestNumber) {
    }
}


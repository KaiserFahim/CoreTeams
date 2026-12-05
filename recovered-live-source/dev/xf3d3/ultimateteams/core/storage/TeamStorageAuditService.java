/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.core.storage;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.core.config.CoreConfigManager;
import dev.xf3d3.ultimateteams.core.model.CoreModels;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.models.TeamEnderChest;
import java.sql.SQLException;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class TeamStorageAuditService {
    private final UltimateTeams plugin;
    private final Map<UUID, Session> sessions = new ConcurrentHashMap<UUID, Session>();

    public TeamStorageAuditService(UltimateTeams plugin) {
        this.plugin = plugin;
    }

    public CoreConfigManager.StorageTier tier(Team team) {
        return this.plugin.getCoreConfig().storageTier(this.plugin.getPrestigeService().storageTier(this.plugin.getPrestigeService().progress(team)));
    }

    public boolean canOpen(Team team, int container) {
        return container > 0 && container <= this.tier(team).containers();
    }

    public void applyTier(Team team) {
        CoreConfigManager.StorageTier tier = this.tier(team);
        for (int i = 1; i <= tier.containers(); ++i) {
            int number = i;
            TeamEnderChest chest = team.getEnderChest(i).orElseGet(() -> TeamEnderChest.builder().chestNumber(number).rows(tier.rowsPerContainer()).serializedContents("").build());
            if (chest.getRows() < tier.rowsPerContainer()) {
                chest.setRows(tier.rowsPerContainer());
            }
            team.setEnderChest(chest);
        }
    }

    public void opened(Player player, Team team, int container, ItemStack[] contents) {
        if (!this.plugin.getCoreConfig().storageAuditEnabled()) {
            return;
        }
        String before = this.plugin.getCoreConfig().captureStorageSnapshots() ? TeamEnderChest.serializeContents(contents) : null;
        String id = UUID.randomUUID().toString();
        CompletableFuture<Void> persisted = new CompletableFuture<Void>();
        this.sessions.put(player.getUniqueId(), new Session(id, TeamStorageAuditService.cloneItems(contents), team.getId(), container, persisted));
        UUID playerId = player.getUniqueId();
        String playerName = player.getName();
        this.plugin.runAsync(task -> {
            try {
                this.plugin.getCoreRepository().openStorageSession(id, team, playerId, playerName, container, before);
                this.plugin.getAuditService().log(CoreModels.Category.STORAGE, "STORAGE_OPENED", CoreModels.Outcome.SUCCESS, CoreModels.Severity.INFO, (CommandSender)player, team, null, id, "{\"container\":" + container + "}", null, null);
                persisted.complete(null);
            }
            catch (SQLException ex) {
                persisted.completeExceptionally(ex);
                this.plugin.log(Level.SEVERE, "Storage audit open failed", ex);
            }
        });
    }

    public void closed(Player player, Team team, int container, ItemStack[] contents) {
        Session session = this.sessions.remove(player.getUniqueId());
        if (session == null) {
            return;
        }
        ItemStack[] after = TeamStorageAuditService.cloneItems(contents);
        session.persisted.whenComplete((ignored, openError) -> {
            if (openError != null) {
                return;
            }
            this.plugin.runAsync(task -> {
                try {
                    Diff diff = TeamStorageAuditService.diff(session.before, after);
                    String summary = this.plugin.getGson().toJson(diff.materialDelta);
                    String snapshot = this.plugin.getCoreConfig().captureStorageSnapshots() ? TeamEnderChest.serializeContents(after) : null;
                    this.plugin.getCoreRepository().closeStorageSession(session.id, diff.changedSlots, summary, snapshot);
                    this.plugin.getAuditService().log(CoreModels.Category.STORAGE, "STORAGE_CLOSED", CoreModels.Outcome.SUCCESS, CoreModels.Severity.INFO, (CommandSender)player, team, null, session.id, "{\"container\":" + container + ",\"changedSlots\":" + diff.changedSlots + ",\"items\":" + summary + "}", null, null);
                }
                catch (SQLException ex) {
                    this.plugin.log(Level.SEVERE, "Storage audit close failed", ex);
                }
            });
        });
    }

    private static Diff diff(ItemStack[] before, ItemStack[] after) {
        int max = Math.max(before.length, after.length);
        int changed = 0;
        TreeMap<String, Integer> delta = new TreeMap<String, Integer>();
        for (int i = 0; i < max; ++i) {
            ItemStack a;
            ItemStack b = i < before.length ? before[i] : null;
            ItemStack itemStack = a = i < after.length ? after[i] : null;
            if (!Objects.equals(b, a)) {
                ++changed;
            }
            if (b != null) {
                delta.merge(b.getType().name(), -b.getAmount(), Integer::sum);
            }
            if (a == null) continue;
            delta.merge(a.getType().name(), a.getAmount(), Integer::sum);
        }
        delta.values().removeIf(v -> v == 0);
        return new Diff(changed, delta);
    }

    private static ItemStack[] cloneItems(ItemStack[] items) {
        ItemStack[] copy = new ItemStack[items.length];
        for (int i = 0; i < items.length; ++i) {
            copy[i] = items[i] == null ? null : items[i].clone();
        }
        return copy;
    }

    private record Session(String id, ItemStack[] before, int teamId, int container, CompletableFuture<Void> persisted) {
    }

    private record Diff(int changedSlots, Map<String, Integer> materialDelta) {
    }
}


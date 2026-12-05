/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.core.gui;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.core.config.CoreConfigManager;
import dev.xf3d3.ultimateteams.core.model.CoreModels;
import dev.xf3d3.ultimateteams.core.prestige.PrestigeService;
import dev.xf3d3.ultimateteams.libraries.minedown.adventure.MineDown;
import dev.xf3d3.ultimateteams.models.Team;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Statistic;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class CoreGuiService
implements Listener {
    private final UltimateTeams plugin;
    private final NumberFormat money = NumberFormat.getCurrencyInstance(Locale.US);
    private final DateTimeFormatter time = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());

    public CoreGuiService(UltimateTeams plugin) {
        this.plugin = plugin;
    }

    public void openPrestige(Player player) {
        Optional<Team> found = this.plugin.getTeamStorageUtil().findTeamByMember(player.getUniqueId());
        if (found.isEmpty()) {
            this.msg(player, "no-team");
            return;
        }
        Team team = found.get();
        this.plugin.runAsync(task -> {
            CoreModels.Progress p = this.plugin.getPrestigeService().progress(team);
            this.plugin.runSync(sync -> {
                int eligible = this.plugin.getPrestigeService().eligibleMembers(team, p);
                this.plugin.runAsync(second -> {
                    PrestigeService.RequirementCheck check = this.plugin.getPrestigeService().requirements(team, eligible);
                    this.plugin.runSync(done -> this.renderPrestige(player, team, check));
                });
            });
        });
    }

    private void renderPrestige(Player p, Team team, PrestigeService.RequirementCheck check) {
        int rows = this.plugin.getCoreConfig().guiInt("prestige-gui.rows", 6);
        Inventory inv = Bukkit.createInventory((InventoryHolder)new Holder(View.PRESTIGE, team.getId(), 0, List.of()), (int)(rows * 9), (Component)MineDown.parse(this.plugin.getCoreConfig().guiTitle("prestige-gui.title", "&8Team Prestige"), new String[0]));
        CoreModels.Progress progress = check.progress();
        CoreConfigManager.PrestigeLevel current = this.plugin.getCoreConfig().level(progress.prestige());
        inv.setItem(this.plugin.getCoreConfig().guiInt("prestige-gui.current.slot", 11), this.item(this.plugin.getCoreConfig().guiMaterial("prestige-gui.current.material", Material.NETHER_STAR), "&bCurrent: " + current.badge() + " " + current.name(), "&7Prestige " + current.number(), "&7Members: " + this.plugin.getPrestigeService().memberLimit(progress), "&7Bank: " + this.money.format(progress.bankBalance()) + " / " + this.money.format(this.plugin.getPrestigeService().bankCapacity(progress))));
        if (check.target() != null) {
            CoreConfigManager.PrestigeLevel next = check.target();
            inv.setItem(this.plugin.getCoreConfig().guiInt("prestige-gui.next.slot", 15), this.item(this.plugin.getCoreConfig().guiMaterial("prestige-gui.next.material", Material.BEACON), "&eNext: " + next.badge() + " " + next.name(), "&7Cost: " + this.money.format(next.cost()), "&7Leader reward: " + next.reward().shardAmount() + " shards"));
            ArrayList<String> requirementLore = new ArrayList<String>();
            requirementLore.add(check.met() ? "&aAll requirements met" : "&cMissing requirements");
            if (check.missing().isEmpty()) {
                requirementLore.add("&aReady to upgrade");
            } else {
                check.missing().forEach(v -> requirementLore.add("&c\u2022 " + v));
            }
            inv.setItem(this.plugin.getCoreConfig().guiInt("prestige-gui.requirements.slot", 29), this.item(Material.WRITABLE_BOOK, "&fRequirements", (String[])requirementLore.toArray(String[]::new)));
            inv.setItem(this.plugin.getCoreConfig().guiInt("prestige-gui.rewards.slot", 31), this.item(Material.CHEST, "&fRewards", "&7Member limit: " + next.reward().memberLimit(), "&7Bank capacity: " + this.money.format(next.reward().bankCapacity()), "&7Warps: " + next.reward().warpLimit(), "&7Storage: " + this.plugin.getCoreConfig().storageTier(next.reward().storageTier()).name(), "&7Shards: " + next.reward().shardAmount()));
            inv.setItem(this.plugin.getCoreConfig().guiInt("prestige-gui.upgrade.slot", 33), this.item(check.met() ? Material.EMERALD_BLOCK : Material.BARRIER, check.met() ? "&aUpgrade Team" : "&cLocked", "&7Click to review and confirm"));
        } else {
            inv.setItem(15, this.item(Material.DRAGON_EGG, "&dMaximum Prestige", "&7Your team has reached the top."));
        }
        p.openInventory(inv);
    }

    private void openConfirm(Player p, Team team) {
        this.plugin.runAsync(task -> {
            CoreModels.Progress progress = this.plugin.getPrestigeService().progress(team);
            CoreConfigManager.PrestigeLevel next = this.plugin.getCoreConfig().level(progress.prestige() + 1);
            this.plugin.runSync(sync -> {
                Inventory inv = Bukkit.createInventory((InventoryHolder)new Holder(View.PRESTIGE_CONFIRM, team.getId(), 0, List.of()), (int)27, (Component)MineDown.parse("&8Confirm Prestige Upgrade", new String[0]));
                inv.setItem(11, this.item(Material.LIME_CONCRETE, "&aCONFIRM", "&7Team: " + team.getName(), "&7" + progress.prestige() + " \u2192 " + next.number(), "&7Cost: " + this.money.format(next.cost()), "&7After: " + this.money.format(progress.bankBalance().subtract(next.cost())), "&7Shard recipient: " + Bukkit.getOfflinePlayer((UUID)team.getOwner()).getName()));
                inv.setItem(15, this.item(Material.RED_CONCRETE, "&cCANCEL", "&7No money will be deducted."));
                p.openInventory(inv);
            });
        });
    }

    public void openAdminHome(Player p) {
        if (!p.hasPermission("ultimateteams.admin.audit")) {
            p.sendMessage(MineDown.parse("&cNo permission.", new String[0]));
            return;
        }
        int rows = this.plugin.getCoreConfig().guiInt("admin-gui.rows", 6);
        Inventory inv = Bukkit.createInventory((InventoryHolder)new Holder(View.ADMIN_HOME, 0, 0, List.of()), (int)(rows * 9), (Component)MineDown.parse(this.plugin.getCoreConfig().guiTitle("admin-gui.title", "&8CoreTeams Investigation"), new String[0]));
        String[] keys = new String[]{"global", "teams", "players", "finance", "prestige", "membership", "storage", "objectives", "rewards", "alerts", "failed", "admin"};
        String[] names = new String[]{"Global Activity", "Teams", "Players", "Finance", "Prestige", "Membership", "Storage", "Points / Objectives", "Reward Jobs", "Alerts / Suspicious", "Failed Actions", "Admin Actions"};
        Material[] icons = new Material[]{Material.CLOCK, Material.SHIELD, Material.PLAYER_HEAD, Material.GOLD_INGOT, Material.NETHER_STAR, Material.NAME_TAG, Material.ENDER_CHEST, Material.EXPERIENCE_BOTTLE, Material.COMMAND_BLOCK, Material.REDSTONE_TORCH, Material.BARRIER, Material.WRITABLE_BOOK};
        for (int i = 0; i < names.length; ++i) {
            String base = "admin-gui.home." + keys[i];
            int slot = this.plugin.getCoreConfig().guiInt(base + ".slot", 10 + i + i / 7 * 2);
            inv.setItem(slot, this.item(this.plugin.getCoreConfig().guiMaterial(base + ".material", icons[i]), this.plugin.getCoreConfig().guiTitle(base + ".name", "&b" + names[i]), this.plugin.getCoreConfig().guiTitle(base + ".lore", "&7Click to investigate")));
        }
        p.openInventory(inv);
    }

    public void openAudit(Player player, CoreModels.AuditFilter filter, int page) {
        if (!player.hasPermission("ultimateteams.admin.audit")) {
            return;
        }
        int pageSize = this.plugin.getCoreConfig().auditPageSize();
        CoreModels.AuditFilter paged = new CoreModels.AuditFilter(filter.teamId(), filter.playerUuid(), filter.category(), filter.severity(), filter.outcome(), filter.action(), filter.since(), pageSize, page * pageSize);
        this.plugin.runAsync(task -> {
            List<CoreModels.AuditEvent> events = this.plugin.getAuditService().query(paged);
            this.plugin.runSync(sync -> {
                String title = this.plugin.getCoreConfig().guiTitle("audit-list.title", "&8Audit Log \u2022 Page %page%").replace("%page%", String.valueOf(page + 1));
                Inventory inv = Bukkit.createInventory((InventoryHolder)new Holder(View.AUDIT_LIST, filter.teamId() == null ? 0 : filter.teamId(), page, events, filter), (int)54, (Component)MineDown.parse(title, new String[0]));
                for (int i = 0; i < events.size() && i < pageSize; ++i) {
                    CoreModels.AuditEvent e = (CoreModels.AuditEvent)events.get(i);
                    Material fallback = switch (e.category()) {
                        case CoreModels.Category.BANK -> Material.GOLD_INGOT;
                        case CoreModels.Category.PRESTIGE -> Material.NETHER_STAR;
                        case CoreModels.Category.MEMBER -> Material.PLAYER_HEAD;
                        case CoreModels.Category.STORAGE -> Material.ENDER_CHEST;
                        case CoreModels.Category.POINTS, CoreModels.Category.OBJECTIVE -> Material.EXPERIENCE_BOTTLE;
                        case CoreModels.Category.ADMIN -> Material.COMMAND_BLOCK;
                        case CoreModels.Category.SYSTEM -> Material.COMPARATOR;
                        default -> Material.PAPER;
                    };
                    Material icon = this.plugin.getCoreConfig().guiMaterial("audit-list.category-materials." + e.category().name().toLowerCase(Locale.ROOT), fallback);
                    inv.setItem(i, this.item(icon, "&f" + e.action(), "&7" + this.time.format(Instant.ofEpochMilli(e.createdAt())), "&7" + String.valueOf((Object)e.severity()) + " \u2022 " + String.valueOf((Object)e.outcome()), "&7Actor: " + Objects.toString(e.actorName(), "System"), "&7Team: " + Objects.toString(e.teamName(), "\u2014"), "&8Click for event details"));
                }
                this.nav(inv, page, events.size() == pageSize);
                player.openInventory(inv);
            });
        });
    }

    private void openEvent(Player p, CoreModels.AuditEvent e) {
        Inventory inv = Bukkit.createInventory((InventoryHolder)new Holder(View.EVENT_DETAIL, e.teamId() == null ? 0 : e.teamId(), 0, List.of(e)), (int)54, (Component)MineDown.parse("&8Audit Event", new String[0]));
        inv.setItem(22, this.item(Material.BOOK, "&b" + e.action(), "&7ID: " + e.id(), "&7Time: " + this.time.format(Instant.ofEpochMilli(e.createdAt())), "&7Category: " + String.valueOf((Object)e.category()), "&7Severity: " + String.valueOf((Object)e.severity()), "&7Outcome: " + String.valueOf((Object)e.outcome()), "&7Actor: " + Objects.toString(e.actorName(), "System"), "&7Team: " + Objects.toString(e.teamName(), "\u2014"), "&7Target: " + Objects.toString(e.targetName(), "\u2014"), "&7Amount: " + (e.amount() == null ? "\u2014" : this.money.format(e.amount())), "&7Before: " + CoreGuiService.shorten(e.beforeJson()), "&7After: " + CoreGuiService.shorten(e.afterJson()), "&7Metadata: " + CoreGuiService.shorten(e.metadataJson()), "&7Correlation: " + Objects.toString(e.correlationId(), "\u2014"), "&cError: " + Objects.toString(e.errorMessage(), "\u2014")));
        if (e.teamId() != null) {
            inv.setItem(30, this.item(Material.SHIELD, "&bView Team", new String[0]));
        }
        if (e.targetUuid() != null || e.actorUuid() != null) {
            inv.setItem(32, this.item(Material.PLAYER_HEAD, "&bView Player", new String[0]));
        }
        inv.setItem(40, this.item(Material.COMPASS, "&bRelated Events", "&7Same team, category, and action"));
        inv.setItem(this.navSlot("back", 49), this.item(this.plugin.getCoreConfig().guiMaterial("navigation.back.material", Material.BARRIER), this.plugin.getCoreConfig().guiTitle("navigation.back.name", "&cBack"), new String[0]));
        p.openInventory(inv);
    }

    public void openTeamInspection(Player player, Team team) {
        if (!player.hasPermission("ultimateteams.admin.audit.team")) {
            return;
        }
        CoreModels.Progress progress = this.plugin.getPrestigeService().progress(team);
        int eligible = this.plugin.getPrestigeService().eligibleMembers(team, progress);
        String ownerName = Objects.toString(Bukkit.getOfflinePlayer((UUID)team.getOwner()).getName(), team.getOwner().toString());
        this.plugin.runAsync(task -> {
            TeamSummary summary = this.loadTeamSummary(team.getId());
            this.plugin.runSync(sync -> {
                Inventory inv = Bukkit.createInventory((InventoryHolder)new Holder(View.TEAM_INSPECT, team.getId(), 0, List.of()), (int)54, (Component)MineDown.parse(this.plugin.getCoreConfig().guiTitle("team-inspection.title", "&8Inspect \u2022 %team%").replace("%team%", team.getName()), new String[0]));
                CoreConfigManager.PrestigeLevel level = this.plugin.getCoreConfig().level(progress.prestige());
                inv.setItem(4, this.item(Material.SHIELD, "&b" + team.getName(), "&7Immutable ID: " + team.getId(), "&7Owner: " + ownerName, "&7Created: " + this.time.format(Instant.ofEpochMilli(progress.createdAt())), "&7Prestige: " + level.badge() + " " + level.name(), "&7Members: " + team.getMembers().size() + " / " + this.plugin.getPrestigeService().memberLimit(progress) + " (&f" + eligible + " eligible&7)", "&7Bank: " + this.money.format(progress.bankBalance()) + " / " + this.money.format(this.plugin.getPrestigeService().bankCapacity(progress)), "&7Deposited / withdrawn: " + this.money.format(summary.deposited()) + " / " + this.money.format(summary.withdrawn()), "&7Prestige spend: " + this.money.format(summary.prestigeSpend()), "&7Lifetime / season points: " + progress.lifetimePoints() + " / " + progress.seasonPoints(), "&7Objectives / major: " + summary.objectives() + " / " + summary.major(), "&7Storage: " + this.plugin.getCoreConfig().storageTier(this.plugin.getPrestigeService().storageTier(progress)).name() + " \u2022 Warps: " + this.plugin.getPrestigeService().warpLimit(progress), "&7Open alerts: " + summary.alerts() + " \u2022 Recent events: " + summary.recentEvents()));
                String[] keys = new String[]{"members", "finance", "prestige", "storage", "objectives", "rewards", "audit", "alerts", "admin"};
                String[] labels = new String[]{"Members", "Finance", "Prestige History", "Storage Activity", "Points / Objectives", "Rewards", "Full Audit Log", "Alerts", "Admin Tools"};
                Material[] mats = new Material[]{Material.PLAYER_HEAD, Material.GOLD_INGOT, Material.NETHER_STAR, Material.ENDER_CHEST, Material.EXPERIENCE_BOTTLE, Material.COMMAND_BLOCK, Material.BOOK, Material.REDSTONE_TORCH, Material.ANVIL};
                for (int i = 0; i < labels.length; ++i) {
                    String base = "team-inspection.buttons." + keys[i];
                    inv.setItem(this.plugin.getCoreConfig().guiInt(base + ".slot", 19 + i), this.item(this.plugin.getCoreConfig().guiMaterial(base + ".material", mats[i]), this.plugin.getCoreConfig().guiTitle(base + ".name", "&e" + labels[i]), this.plugin.getCoreConfig().guiTitle(base + ".lore", "&7Click to investigate")));
                }
                player.openInventory(inv);
            });
        });
    }

    public void openObjectives(Player p, Team team) {
        Inventory inv = Bukkit.createInventory((InventoryHolder)new Holder(View.OBJECTIVES, team.getId(), 0, List.of()), (int)54, (Component)MineDown.parse("&8Team Objectives", new String[0]));
        int slot = 0;
        for (CoreConfigManager.ObjectiveDefinition objective : this.plugin.getCoreConfig().objectives().values()) {
            inv.setItem(slot++, this.item(objective.material(), "&b" + objective.displayName(), new String[]{"&7ID: " + objective.id(), "&7Type: " + String.valueOf((Object)objective.type()), "&7Target: " + objective.target(), "&7Reward: " + objective.points() + " points", objective.repeatable() ? "&eRepeatable \u2022 limit " + objective.repeatLimitPerSeason() : "&7One time"}));
        }
        p.openInventory(inv);
    }

    public void openLeaderboard(Player p, boolean season) {
        this.plugin.runAsync(task -> {
            this.plugin.getLeaderboardService().refresh();
            List<CoreModels.LeaderboardEntry> rows = season ? this.plugin.getLeaderboardService().season() : this.plugin.getLeaderboardService().prestige();
            this.plugin.runSync(sync -> {
                Inventory inv = Bukkit.createInventory((InventoryHolder)new Holder(View.LEADERBOARD, 0, 0, List.of()), (int)54, (Component)MineDown.parse(season ? "&8Season Rankings" : "&8Prestige Rankings", new String[0]));
                for (int i = 0; i < Math.min(45, rows.size()); ++i) {
                    CoreModels.LeaderboardEntry e = (CoreModels.LeaderboardEntry)rows.get(i);
                    inv.setItem(i, this.item(Material.SHIELD, "&e#" + e.rank() + " &f" + e.teamName(), "&7Prestige: " + e.prestige(), "&7Lifetime: " + e.lifetimePoints(), "&7Season: " + e.seasonPoints()));
                }
                p.openInventory(inv);
            });
        });
    }

    public void openTeamMembers(Player player, Team team) {
        if (!player.hasPermission("ultimateteams.admin.audit.team")) {
            return;
        }
        ArrayList<UUID> ids = new ArrayList<UUID>(team.getMembers().keySet());
        Inventory inv = Bukkit.createInventory((InventoryHolder)new Holder(View.TEAM_MEMBERS, team.getId(), 0, List.of(), CoreModels.AuditFilter.newest(45, 0), ids, null), (int)54, (Component)MineDown.parse(this.plugin.getCoreConfig().guiTitle("team-members.title", "&8Members \u2022 %team%").replace("%team%", team.getName()), new String[0]));
        for (int slot = 0; slot < ids.size() && slot < 45; ++slot) {
            UUID id = (UUID)ids.get(slot);
            OfflinePlayer member = Bukkit.getOfflinePlayer((UUID)id);
            int weight = team.getMembers().getOrDefault(id, 1);
            long totalHours = member.getStatistic(Statistic.PLAY_ONE_MINUTE) / 20 / 60 / 60;
            boolean eligible = id.equals(team.getOwner()) && this.plugin.getCoreConfig().ownerAlwaysEligible() || !member.isBanned() && this.plugin.getEligibilityService().tenureHours(team.getId(), id) >= (long)this.plugin.getCoreConfig().minimumTenureHours() && totalHours >= (long)this.plugin.getCoreConfig().minimumTotalPlaytimeHours() && this.plugin.getEligibilityService().recentHours(id) >= (long)this.plugin.getCoreConfig().minimumRecentPlaytimeHours();
            inv.setItem(slot, this.item(Material.PLAYER_HEAD, "&b" + Objects.toString(member.getName(), id.toString()), "&7UUID: " + String.valueOf(id), "&7Role: " + CoreGuiService.role(weight), "&7Tenure: " + this.plugin.getEligibilityService().tenureHours(team.getId(), id) + "h", "&7Recent playtime: " + this.plugin.getEligibilityService().recentHours(id) + "h", eligible ? "&aPrestige eligible" : "&cNot Prestige eligible", "&8Click to inspect player"));
        }
        inv.setItem(this.navSlot("back", 49), this.item(this.plugin.getCoreConfig().guiMaterial("navigation.back.material", Material.BARRIER), this.plugin.getCoreConfig().guiTitle("navigation.back.name", "&cBack"), new String[0]));
        player.openInventory(inv);
    }

    public void openPlayerInspection(Player player, OfflinePlayer target) {
        if (!player.hasPermission("ultimateteams.admin.audit.player")) {
            return;
        }
        Optional<Team> current = this.plugin.getTeamStorageUtil().findTeamByMember(target.getUniqueId());
        int teamId = current.map(Team::getId).orElse(0);
        String teamName = current.map(Team::getName).orElse("\u2014");
        String role = current.map(t -> CoreGuiService.role(t.getMembers().getOrDefault(target.getUniqueId(), 1))).orElse("\u2014");
        long tenure = current.map(t -> this.plugin.getEligibilityService().tenureHours(t.getId(), target.getUniqueId())).orElse(0L);
        long recent = this.plugin.getEligibilityService().recentHours(target.getUniqueId());
        this.plugin.runAsync(task -> {
            PlayerSummary summary = this.loadPlayerSummary(target.getUniqueId());
            this.plugin.runSync(sync -> {
                Inventory inv = Bukkit.createInventory((InventoryHolder)new Holder(View.PLAYER_INSPECT, teamId, 0, List.of(), CoreModels.AuditFilter.newest(45, 0), List.of(), target.getUniqueId()), (int)54, (Component)MineDown.parse(this.plugin.getCoreConfig().guiTitle("player-inspection.title", "&8Player \u2022 %player%").replace("%player%", Objects.toString(target.getName(), target.getUniqueId().toString())), new String[0]));
                inv.setItem(4, this.item(Material.PLAYER_HEAD, "&b" + Objects.toString(target.getName(), target.getUniqueId().toString()), "&7UUID: " + String.valueOf(target.getUniqueId()), "&7Current team: " + teamName, "&7Role: " + role, "&7Team tenure: " + tenure + "h", "&7Recent playtime: " + recent + "h", "&7Deposited: " + this.money.format(summary.deposited()), "&7Withdrawn: " + this.money.format(summary.withdrawn()), "&7Membership events: " + summary.membershipEvents(), "&7Audit events: " + summary.auditEvents()));
                inv.setItem(29, this.item(Material.BOOK, "&eFull Player Activity", "&7Actor and target events"));
                if (teamId != 0) {
                    inv.setItem(31, this.item(Material.SHIELD, "&eCurrent Team", "&7Open team investigation"));
                }
                inv.setItem(33, this.item(Material.REDSTONE_TORCH, "&eSuspicious Activity", "&7Warnings and failed actions"));
                inv.setItem(this.navSlot("back", 49), this.item(this.plugin.getCoreConfig().guiMaterial("navigation.back.material", Material.BARRIER), this.plugin.getCoreConfig().guiTitle("navigation.back.name", "&cBack"), new String[0]));
                player.openInventory(inv);
            });
        });
    }

    public void openFinance(Player player, int teamId, int page) {
        if (!player.hasPermission("ultimateteams.admin.audit.finance")) {
            return;
        }
        this.plugin.runAsync(task -> {
            FinancePage data = this.loadFinance(teamId, page);
            this.plugin.runSync(sync -> {
                String name = this.plugin.getTeamStorageUtil().findTeam(teamId).map(Team::getName).orElse("#" + teamId);
                Inventory inv = Bukkit.createInventory((InventoryHolder)new Holder(View.FINANCE, teamId, page, List.of()), (int)54, (Component)MineDown.parse(this.plugin.getCoreConfig().guiTitle("finance.title", "&8Finance \u2022 %team%").replace("%team%", name), new String[0]));
                inv.setItem(4, this.item(Material.GOLD_BLOCK, "&6Financial Summary", "&7Deposits: " + this.money.format(data.deposited()), "&7Withdrawals: " + this.money.format(data.withdrawn()), "&7Prestige spend: " + this.money.format(data.prestige()), "&7Admin credits / debits: " + this.money.format(data.adminCredits()) + " / " + this.money.format(data.adminDebits()), "&7Largest deposit / withdrawal: " + this.money.format(data.largestDeposit()) + " / " + this.money.format(data.largestWithdrawal())));
                Material rowMaterial = this.plugin.getCoreConfig().guiMaterial("finance.row-material", Material.GOLD_INGOT);
                for (int i = 0; i < data.rows().size() && i < 36; ++i) {
                    TextRow row = data.rows().get(i);
                    inv.setItem(9 + i, this.item(rowMaterial, row.title(), (String[])row.lore().toArray(String[]::new)));
                }
                this.nav(inv, page, data.rows().size() == 36);
                player.openInventory(inv);
            });
        });
    }

    public void openPrestigeHistory(Player player, int teamId, int page) {
        this.openSqlRows(player, View.PRESTIGE_HISTORY, teamId, page, this.plugin.getCoreConfig().guiTitle("prestige-history.title", "&8Prestige History"), this.plugin.getCoreConfig().guiMaterial("prestige-history.material", Material.NETHER_STAR), "SELECT from_level,to_level,cost,leader_name,requirements_json,rewards_json,actor_type,created_at,correlation_id FROM coreteams_prestige_history WHERE team_id=? ORDER BY created_at DESC LIMIT 45 OFFSET ?", r -> new TextRow("&bP" + r.getInt(1) + " \u2192 P" + r.getInt(2), List.of("&7Time: " + this.time.format(Instant.ofEpochMilli(r.getLong(8))), "&7Cost: " + this.money.format(r.getBigDecimal(3)), "&7Leader: " + r.getString(4), "&7Actor: " + r.getString(7), "&7Requirements: " + CoreGuiService.shorten(r.getString(5)), "&7Rewards: " + CoreGuiService.shorten(r.getString(6)), "&7Correlation: " + r.getString(9))));
    }

    public void openStorageActivity(Player player, int teamId, int page) {
        this.openSqlRows(player, View.STORAGE_ACTIVITY, teamId, page, this.plugin.getCoreConfig().guiTitle("storage-activity.title", "&8Storage Activity"), this.plugin.getCoreConfig().guiMaterial("storage-activity.material", Material.ENDER_CHEST), "SELECT player_name,container_id,opened_at,closed_at,changed_slots,summary_json,id FROM coreteams_storage_sessions WHERE team_id=? ORDER BY opened_at DESC LIMIT 45 OFFSET ?", r -> new TextRow("&d" + r.getString(1) + " \u2022 Container " + r.getInt(2), List.of("&7Opened: " + this.time.format(Instant.ofEpochMilli(r.getLong(3))), "&7Duration: " + CoreGuiService.duration(r.getLong(3), r.getLong(4)), "&7Changed slots: " + r.getInt(5), "&7Diff: " + CoreGuiService.shorten(r.getString(6)), "&7Session: " + r.getString(7))));
    }

    public void openRewards(Player player, int teamId, int page) {
        if (!player.hasPermission("ultimateteams.admin.audit.rewards")) {
            return;
        }
        this.plugin.runAsync(task -> {
            ArrayList<TextRow> rows = new ArrayList<TextRow>();
            ArrayList<String> ids = new ArrayList<String>();
            String where = teamId == 0 ? "" : " WHERE team_id=?";
            try (Connection c = this.plugin.getCoreRepository().connection();
                 PreparedStatement s = c.prepareStatement("SELECT id,team_id,prestige_level,reward_key,recipient_name,resolved_command,status,attempted_at,error_message FROM coreteams_reward_jobs" + where + " ORDER BY created_at DESC LIMIT 45 OFFSET ?");){
                int index = 1;
                if (teamId != 0) {
                    s.setInt(index++, teamId);
                }
                s.setInt(index, page * 45);
                try (ResultSet r = s.executeQuery();){
                    while (r.next()) {
                        ids.add(r.getString(1));
                        rows.add(new TextRow("&e" + r.getString(7) + " \u2022 " + r.getString(4), List.of("&7Job: " + r.getString(1), "&7Team ID: " + r.getInt(2) + " \u2022 Prestige: P" + r.getInt(3), "&7Recipient: " + r.getString(5), "&7Command: " + CoreGuiService.shorten(r.getString(6)), "&7Attempt: " + this.formatNullableTime(r, 8), "&cError: " + Objects.toString(r.getString(9), "\u2014"), "&8Click for reward actions")));
                    }
                }
            }
            catch (Exception ex) {
                this.plugin.getLogger().warning("Reward investigation query failed: " + ex.getMessage());
            }
            this.plugin.runSync(sync -> {
                Inventory inv = Bukkit.createInventory((InventoryHolder)new Holder(View.REWARDS, teamId, page, List.of(), CoreModels.AuditFilter.newest(45, 0), List.of(), null, List.copyOf(ids), null), (int)54, (Component)MineDown.parse(this.plugin.getCoreConfig().guiTitle("reward-jobs.title", "&8Reward Jobs") + " \u2022 Page " + (page + 1), new String[0]));
                Material material = this.plugin.getCoreConfig().guiMaterial("reward-jobs.material", Material.COMMAND_BLOCK);
                for (int i = 0; i < rows.size(); ++i) {
                    TextRow row = (TextRow)rows.get(i);
                    inv.setItem(i, this.item(material, row.title(), (String[])row.lore().toArray(String[]::new)));
                }
                this.nav(inv, page, rows.size() == 45);
                player.openInventory(inv);
            });
        });
    }

    private void openRewardDetail(Player player, String jobId, int returnTeam, int returnPage) {
        if (!player.hasPermission("ultimateteams.admin.audit.rewards")) {
            return;
        }
        this.plugin.runAsync(task -> {
            RewardDetail detail = null;
            try (Connection c = this.plugin.getCoreRepository().connection();
                 PreparedStatement s = c.prepareStatement("SELECT id,team_id,prestige_level,reward_key,recipient_uuid,recipient_name,resolved_command,status,created_at,attempted_at,completed_at,error_message FROM coreteams_reward_jobs WHERE id=?");){
                s.setString(1, jobId);
                try (ResultSet r = s.executeQuery();){
                    if (r.next()) {
                        detail = new RewardDetail(r.getString(1), r.getInt(2), r.getInt(3), r.getString(4), r.getString(5), r.getString(6), r.getString(7), r.getString(8), r.getLong(9), CoreGuiService.nullableLong(r, 10), CoreGuiService.nullableLong(r, 11), r.getString(12));
                    }
                }
            }
            catch (Exception ex) {
                this.plugin.getLogger().warning("Reward detail query failed: " + ex.getMessage());
            }
            RewardDetail found = detail;
            this.plugin.runSync(sync -> {
                if (found == null) {
                    player.sendMessage(MineDown.parse("&cReward job no longer exists.", new String[0]));
                    return;
                }
                Inventory inv = Bukkit.createInventory((InventoryHolder)new Holder(View.REWARD_DETAIL, returnTeam, returnPage, List.of(), CoreModels.AuditFilter.newest(45, 0), List.of(), null, List.of(), jobId), (int)54, (Component)MineDown.parse(this.plugin.getCoreConfig().guiTitle("reward-jobs.detail-title", "&8Reward Job"), new String[0]));
                inv.setItem(22, this.item(Material.COMMAND_BLOCK, "&e" + found.status() + " \u2022 " + found.key(), "&7Job: " + found.id(), "&7Team ID: " + found.teamId() + " \u2022 Prestige P" + found.prestige(), "&7Recipient: " + found.recipientName() + " (" + found.recipientUuid() + ")", "&7Created: " + this.time.format(Instant.ofEpochMilli(found.createdAt())), "&7Attempted: " + this.formatTime(found.attemptedAt()), "&7Completed: " + this.formatTime(found.completedAt()), "&7Command: " + CoreGuiService.shorten(found.command()), "&cError: " + Objects.toString(found.error(), "\u2014")));
                inv.setItem(this.plugin.getCoreConfig().guiInt("reward-jobs.retry.slot", 30), this.item(this.plugin.getCoreConfig().guiMaterial("reward-jobs.retry.material", Material.REPEATER), this.plugin.getCoreConfig().guiTitle("reward-jobs.retry.name", "&eRetry Reward"), "&cExecutes the captured external command"));
                inv.setItem(this.plugin.getCoreConfig().guiInt("reward-jobs.resolve.slot", 32), this.item(this.plugin.getCoreConfig().guiMaterial("reward-jobs.resolve.material", Material.LIME_DYE), this.plugin.getCoreConfig().guiTitle("reward-jobs.resolve.name", "&aMark Manually Resolved"), "&cNo command is dispatched"));
                this.nav(inv, 0, false);
                player.openInventory(inv);
            });
        });
    }

    public void openAlerts(Player player, int teamId, int page) {
        if (!player.hasPermission("ultimateteams.admin.audit.alerts")) {
            return;
        }
        String where = teamId == 0 ? "" : " WHERE team_id=?";
        this.openRows(player, View.ALERTS, teamId, page, this.plugin.getCoreConfig().guiTitle("alerts.title", "&8Alerts / Suspicious"), this.plugin.getCoreConfig().guiMaterial("alerts.material", Material.REDSTONE_TORCH), "SELECT id,created_at,severity,team_id,player_uuid,alert_type,message,resolved_at FROM coreteams_alerts" + where + " ORDER BY created_at DESC LIMIT 45 OFFSET ?", teamId != 0, r -> new TextRow("&c" + r.getString(3) + " \u2022 " + r.getString(6), List.of("&7Time: " + this.time.format(Instant.ofEpochMilli(r.getLong(2))), "&7Team: " + r.getInt(4), "&7Player: " + Objects.toString(r.getString(5), "\u2014"), "&7" + CoreGuiService.shorten(r.getString(7)), "&7Resolved: " + (r.getObject(8) == null ? "No" : "Yes"), "&7Alert: " + r.getString(1))));
    }

    private void openSqlRows(Player player, View view, int teamId, int page, String title, Material material, String sql, RowMapper mapper) {
        if (!player.hasPermission("ultimateteams.admin.audit.team")) {
            return;
        }
        this.openRows(player, view, teamId, page, title, material, sql, true, mapper);
    }

    private void openRows(Player player, View view, int teamId, int page, String title, Material material, String sql, boolean bindTeam, RowMapper mapper) {
        this.plugin.runAsync(task -> {
            ArrayList<TextRow> rows = new ArrayList<TextRow>();
            try (Connection c = this.plugin.getCoreRepository().connection();
                 PreparedStatement s = c.prepareStatement(sql);){
                int index = 1;
                if (bindTeam) {
                    s.setInt(index++, teamId);
                }
                s.setInt(index, page * 45);
                try (ResultSet r = s.executeQuery();){
                    while (r.next()) {
                        rows.add(mapper.map(r));
                    }
                }
            }
            catch (Exception ex) {
                this.plugin.getLogger().warning("Investigation query failed: " + ex.getMessage());
            }
            this.plugin.runSync(sync -> {
                Inventory inv = Bukkit.createInventory((InventoryHolder)new Holder(view, teamId, page, List.of()), (int)54, (Component)MineDown.parse(title + " \u2022 Page " + (page + 1), new String[0]));
                for (int i = 0; i < rows.size(); ++i) {
                    TextRow row = (TextRow)rows.get(i);
                    inv.setItem(i, this.item(material, row.title(), (String[])row.lore().toArray(String[]::new)));
                }
                this.nav(inv, page, rows.size() == 45);
                player.openInventory(inv);
            });
        });
    }

    private TeamSummary loadTeamSummary(int teamId) {
        BigDecimal deposited = BigDecimal.ZERO;
        BigDecimal withdrawn = BigDecimal.ZERO;
        BigDecimal prestige = BigDecimal.ZERO;
        int objectives = 0;
        int major = 0;
        int alerts = 0;
        int recent = 0;
        try (Connection c = this.plugin.getCoreRepository().connection();){
            ResultSet r;
            try (PreparedStatement s = c.prepareStatement("SELECT COALESCE(SUM(CASE WHEN transaction_type='DEPOSIT' THEN amount ELSE 0 END),0),COALESCE(SUM(CASE WHEN transaction_type='WITHDRAW' THEN amount ELSE 0 END),0),COALESCE(SUM(CASE WHEN transaction_type='PRESTIGE_PAYMENT' THEN amount ELSE 0 END),0) FROM coreteams_bank_ledger WHERE team_id=?");){
                s.setInt(1, teamId);
                r = s.executeQuery();
                try {
                    if (r.next()) {
                        deposited = r.getBigDecimal(1);
                        withdrawn = r.getBigDecimal(2);
                        prestige = r.getBigDecimal(3);
                    }
                }
                finally {
                    if (r != null) {
                        r.close();
                    }
                }
            }
            s = c.prepareStatement("SELECT objective_id,completed_count FROM coreteams_objectives WHERE team_id=?");
            try {
                s.setInt(1, teamId);
                r = s.executeQuery();
                try {
                    while (r.next()) {
                        int count = r.getInt(2);
                        objectives += count;
                        CoreConfigManager.ObjectiveDefinition def = this.plugin.getCoreConfig().objectives().get(r.getString(1));
                        if (def == null || !def.major()) continue;
                        major += count;
                    }
                }
                finally {
                    if (r != null) {
                        r.close();
                    }
                }
            }
            finally {
                if (s != null) {
                    s.close();
                }
            }
            s = c.prepareStatement("SELECT COUNT(*) FROM coreteams_alerts WHERE team_id=? AND resolved_at IS NULL");
            try {
                s.setInt(1, teamId);
                r = s.executeQuery();
                try {
                    if (r.next()) {
                        alerts = r.getInt(1);
                    }
                }
                finally {
                    if (r != null) {
                        r.close();
                    }
                }
            }
            finally {
                if (s != null) {
                    s.close();
                }
            }
            s = c.prepareStatement("SELECT COUNT(*) FROM coreteams_audit WHERE team_id=? AND created_at>=?");
            try {
                s.setInt(1, teamId);
                s.setLong(2, System.currentTimeMillis() - 604800000L);
                r = s.executeQuery();
                try {
                    if (r.next()) {
                        recent = r.getInt(1);
                    }
                }
                finally {
                    if (r != null) {
                        r.close();
                    }
                }
            }
            finally {
                if (s != null) {
                    s.close();
                }
            }
        }
        catch (SQLException ex) {
            this.plugin.getLogger().warning("Could not load team investigation summary: " + ex.getMessage());
        }
        return new TeamSummary(CoreGuiService.nvl(deposited), CoreGuiService.nvl(withdrawn), CoreGuiService.nvl(prestige), objectives, major, alerts, recent);
    }

    private PlayerSummary loadPlayerSummary(UUID player) {
        BigDecimal deposited = BigDecimal.ZERO;
        BigDecimal withdrawn = BigDecimal.ZERO;
        int history = 0;
        int audits = 0;
        try (Connection c = this.plugin.getCoreRepository().connection();){
            ResultSet r;
            try (PreparedStatement s = c.prepareStatement("SELECT COALESCE(SUM(CASE WHEN transaction_type='DEPOSIT' THEN amount ELSE 0 END),0),COALESCE(SUM(CASE WHEN transaction_type='WITHDRAW' THEN amount ELSE 0 END),0) FROM coreteams_bank_ledger WHERE actor_uuid=?");){
                s.setString(1, player.toString());
                r = s.executeQuery();
                try {
                    if (r.next()) {
                        deposited = r.getBigDecimal(1);
                        withdrawn = r.getBigDecimal(2);
                    }
                }
                finally {
                    if (r != null) {
                        r.close();
                    }
                }
            }
            s = c.prepareStatement("SELECT COUNT(*) FROM coreteams_member_history WHERE player_uuid=?");
            try {
                s.setString(1, player.toString());
                r = s.executeQuery();
                try {
                    if (r.next()) {
                        history = r.getInt(1);
                    }
                }
                finally {
                    if (r != null) {
                        r.close();
                    }
                }
            }
            finally {
                if (s != null) {
                    s.close();
                }
            }
            s = c.prepareStatement("SELECT COUNT(*) FROM coreteams_audit WHERE actor_uuid=? OR target_uuid=?");
            try {
                s.setString(1, player.toString());
                s.setString(2, player.toString());
                r = s.executeQuery();
                try {
                    if (r.next()) {
                        audits = r.getInt(1);
                    }
                }
                finally {
                    if (r != null) {
                        r.close();
                    }
                }
            }
            finally {
                if (s != null) {
                    s.close();
                }
            }
        }
        catch (SQLException ex) {
            this.plugin.getLogger().warning("Could not load player investigation summary: " + ex.getMessage());
        }
        return new PlayerSummary(CoreGuiService.nvl(deposited), CoreGuiService.nvl(withdrawn), history, audits);
    }

    private FinancePage loadFinance(int teamId, int page) {
        BigDecimal deposits = BigDecimal.ZERO;
        BigDecimal withdrawals = BigDecimal.ZERO;
        BigDecimal prestige = BigDecimal.ZERO;
        BigDecimal credits = BigDecimal.ZERO;
        BigDecimal debits = BigDecimal.ZERO;
        BigDecimal maxDeposit = BigDecimal.ZERO;
        BigDecimal maxWithdraw = BigDecimal.ZERO;
        ArrayList<TextRow> rows = new ArrayList<TextRow>();
        NumberFormat formatter = NumberFormat.getCurrencyInstance(Locale.US);
        try (Connection c = this.plugin.getCoreRepository().connection();){
            ResultSet r;
            String sums = "SELECT COALESCE(SUM(CASE WHEN transaction_type='DEPOSIT' THEN amount ELSE 0 END),0),COALESCE(SUM(CASE WHEN transaction_type='WITHDRAW' THEN amount ELSE 0 END),0),COALESCE(SUM(CASE WHEN transaction_type='PRESTIGE_PAYMENT' THEN amount ELSE 0 END),0),COALESCE(SUM(CASE WHEN transaction_type='ADMIN_CREDIT' THEN amount ELSE 0 END),0),COALESCE(SUM(CASE WHEN transaction_type='ADMIN_DEBIT' THEN amount ELSE 0 END),0),COALESCE(MAX(CASE WHEN transaction_type='DEPOSIT' THEN amount ELSE 0 END),0),COALESCE(MAX(CASE WHEN transaction_type='WITHDRAW' THEN amount ELSE 0 END),0) FROM coreteams_bank_ledger WHERE team_id=?";
            try (PreparedStatement s = c.prepareStatement(sums);){
                s.setInt(1, teamId);
                r = s.executeQuery();
                try {
                    if (r.next()) {
                        deposits = r.getBigDecimal(1);
                        withdrawals = r.getBigDecimal(2);
                        prestige = r.getBigDecimal(3);
                        credits = r.getBigDecimal(4);
                        debits = r.getBigDecimal(5);
                        maxDeposit = r.getBigDecimal(6);
                        maxWithdraw = r.getBigDecimal(7);
                    }
                }
                finally {
                    if (r != null) {
                        r.close();
                    }
                }
            }
            s = c.prepareStatement("SELECT transaction_type,actor_name,amount,balance_before,balance_after,reason,created_at,correlation_id FROM coreteams_bank_ledger WHERE team_id=? ORDER BY created_at DESC LIMIT 36 OFFSET ?");
            try {
                s.setInt(1, teamId);
                s.setInt(2, page * 36);
                r = s.executeQuery();
                try {
                    while (r.next()) {
                        rows.add(new TextRow("&e" + r.getString(1) + " " + formatter.format(r.getBigDecimal(3)), List.of("&7Time: " + this.time.format(Instant.ofEpochMilli(r.getLong(7))), "&7Actor: " + Objects.toString(r.getString(2), "System"), "&7Balance: " + formatter.format(r.getBigDecimal(4)) + " \u2192 " + formatter.format(r.getBigDecimal(5)), "&7Reason: " + Objects.toString(r.getString(6), "\u2014"), "&7Correlation: " + r.getString(8))));
                    }
                }
                finally {
                    if (r != null) {
                        r.close();
                    }
                }
            }
            finally {
                if (s != null) {
                    s.close();
                }
            }
        }
        catch (SQLException ex) {
            this.plugin.getLogger().warning("Could not load finance view: " + ex.getMessage());
        }
        return new FinancePage(CoreGuiService.nvl(deposits), CoreGuiService.nvl(withdrawals), CoreGuiService.nvl(prestige), CoreGuiService.nvl(credits), CoreGuiService.nvl(debits), CoreGuiService.nvl(maxDeposit), CoreGuiService.nvl(maxWithdraw), List.copyOf(rows));
    }

    private void nav(Inventory inv, int page, boolean hasNext) {
        if (page > 0) {
            inv.setItem(this.navSlot("previous", 45), this.item(this.plugin.getCoreConfig().guiMaterial("navigation.previous.material", Material.ARROW), this.plugin.getCoreConfig().guiTitle("navigation.previous.name", "&ePrevious"), new String[0]));
        }
        inv.setItem(this.navSlot("back", 49), this.item(this.plugin.getCoreConfig().guiMaterial("navigation.back.material", Material.BARRIER), this.plugin.getCoreConfig().guiTitle("navigation.back.name", "&cBack"), new String[0]));
        if (hasNext) {
            inv.setItem(this.navSlot("next", 53), this.item(this.plugin.getCoreConfig().guiMaterial("navigation.next.material", Material.ARROW), this.plugin.getCoreConfig().guiTitle("navigation.next.name", "&eNext"), new String[0]));
        }
    }

    private static BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static String role(int weight) {
        return switch (weight) {
            case 3 -> "Leader";
            case 2 -> "Manager";
            default -> "Member";
        };
    }

    private static String shorten(String value) {
        if (value == null || value.isBlank()) {
            return "\u2014";
        }
        return value.length() > 120 ? value.substring(0, 117) + "..." : value;
    }

    private static String duration(long opened, long closed) {
        if (closed <= 0L) {
            return "Open/unclean close";
        }
        return Math.max(0L, (closed - opened) / 1000L) + "s";
    }

    private String formatNullableTime(ResultSet r, int column) throws SQLException {
        long value = r.getLong(column);
        return r.wasNull() ? "\u2014" : this.time.format(Instant.ofEpochMilli(value));
    }

    private static Long nullableLong(ResultSet result, int column) throws SQLException {
        long value = result.getLong(column);
        return result.wasNull() ? null : Long.valueOf(value);
    }

    private String formatTime(Long value) {
        return value == null ? "\u2014" : this.time.format(Instant.ofEpochMilli(value));
    }

    @EventHandler
    public void click(InventoryClickEvent event) {
        Player player;
        HumanEntity humanEntity;
        block68: {
            block67: {
                humanEntity = event.getWhoClicked();
                if (!(humanEntity instanceof Player)) break block67;
                player = (Player)humanEntity;
                humanEntity = event.getInventory().getHolder();
                if (humanEntity instanceof Holder) break block68;
            }
            return;
        }
        Holder holder = (Holder)humanEntity;
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= event.getInventory().getSize()) {
            return;
        }
        switch (holder.view.ordinal()) {
            case 0: {
                if (slot != this.plugin.getCoreConfig().guiInt("prestige-gui.upgrade.slot", 33)) break;
                this.plugin.getTeamStorageUtil().findTeam(holder.teamId).ifPresent(team -> {
                    if (team.getOwner().equals(player.getUniqueId())) {
                        this.openConfirm(player, (Team)team);
                    } else {
                        this.msg(player, "not-leader");
                    }
                });
                break;
            }
            case 1: {
                if (slot == 15) {
                    player.closeInventory();
                    break;
                }
                if (slot != 11) break;
                this.plugin.getTeamStorageUtil().findTeam(holder.teamId).ifPresent(team -> {
                    player.closeInventory();
                    this.plugin.runAsync(task -> {
                        CoreModels.Progress progress = this.plugin.getPrestigeService().progress((Team)team);
                        this.plugin.runSync(sync -> {
                            int eligible = this.plugin.getPrestigeService().eligibleMembers((Team)team, progress);
                            this.plugin.getPrestigeService().upgrade((Team)team, player, eligible, result -> {
                                if (result.success()) {
                                    this.plugin.getStorageAuditService().applyTier((Team)team);
                                    this.plugin.getLeaderboardService().invalidate();
                                    player.sendMessage(MineDown.parse(this.plugin.getCoreConfig().prefix() + this.plugin.getCoreConfig().message("prestige-success").replace("%name%", this.plugin.getCoreConfig().level(result.toLevel()).name()).replace("%badge%", this.plugin.getCoreConfig().level(result.toLevel()).badge()).replace("%cost%", String.valueOf(this.plugin.getCoreConfig().level(result.toLevel()).cost())), new String[0]));
                                } else {
                                    player.sendMessage(MineDown.parse("&cPrestige failed: " + result.code() + " " + String.join((CharSequence)", ", result.missing()), new String[0]));
                                }
                            });
                        });
                    });
                });
                break;
            }
            case 2: {
                String key = this.adminHomeKey(slot);
                if (key == null) break;
                if (key.equals("rewards")) {
                    this.openRewards(player, 0, 0);
                    break;
                }
                if (key.equals("alerts")) {
                    this.openAlerts(player, 0, 0);
                    break;
                }
                CoreModels.Category category = switch (key) {
                    case "teams" -> CoreModels.Category.TEAM;
                    case "players", "membership" -> CoreModels.Category.MEMBER;
                    case "finance" -> CoreModels.Category.BANK;
                    case "prestige" -> CoreModels.Category.PRESTIGE;
                    case "storage" -> CoreModels.Category.STORAGE;
                    case "objectives" -> CoreModels.Category.OBJECTIVE;
                    case "admin" -> CoreModels.Category.ADMIN;
                    default -> null;
                };
                CoreModels.Outcome outcome = key.equals("failed") ? CoreModels.Outcome.FAILED : null;
                this.openAudit(player, new CoreModels.AuditFilter(null, null, category, null, outcome, null, 0L, 45, 0), 0);
                break;
            }
            case 3: {
                if (slot < this.plugin.getCoreConfig().auditPageSize() && slot < holder.events.size()) {
                    this.openEvent(player, holder.events.get(slot));
                    break;
                }
                if (this.isNav(slot, "previous", 45) && holder.page > 0) {
                    this.openAudit(player, holder.filter, holder.page - 1);
                    break;
                }
                if (this.isNav(slot, "next", 53)) {
                    this.openAudit(player, holder.filter, holder.page + 1);
                    break;
                }
                if (!this.isNav(slot, "back", 49)) break;
                this.openAdminHome(player);
                break;
            }
            case 4: {
                if (holder.events.isEmpty()) break;
                CoreModels.AuditEvent selected = holder.events.getFirst();
                if (slot == 30 && selected.teamId() != null) {
                    this.plugin.getTeamStorageUtil().findTeam(selected.teamId()).ifPresent(team -> this.openTeamInspection(player, (Team)team));
                    break;
                }
                if (slot == 32) {
                    UUID id;
                    UUID uUID = id = selected.targetUuid() != null ? selected.targetUuid() : selected.actorUuid();
                    if (id == null) break;
                    this.openPlayerInspection(player, Bukkit.getOfflinePlayer((UUID)id));
                    break;
                }
                if (slot == 40) {
                    this.openAudit(player, new CoreModels.AuditFilter(selected.teamId(), null, selected.category(), null, null, selected.action(), 0L, 45, 0), 0);
                    break;
                }
                if (!this.isNav(slot, "back", 49)) break;
                this.openAdminHome(player);
                break;
            }
            case 5: {
                this.plugin.getTeamStorageUtil().findTeam(holder.teamId).ifPresent(team -> {
                    String key = this.teamButtonKey(slot);
                    if (key == null) {
                        return;
                    }
                    switch (key) {
                        case "members": {
                            this.openTeamMembers(player, (Team)team);
                            break;
                        }
                        case "finance": {
                            this.openFinance(player, holder.teamId, 0);
                            break;
                        }
                        case "prestige": {
                            this.openPrestigeHistory(player, holder.teamId, 0);
                            break;
                        }
                        case "storage": {
                            this.openStorageActivity(player, holder.teamId, 0);
                            break;
                        }
                        case "objectives": {
                            this.openAudit(player, new CoreModels.AuditFilter(holder.teamId, null, CoreModels.Category.OBJECTIVE, null, null, null, 0L, 45, 0), 0);
                            break;
                        }
                        case "rewards": {
                            this.openRewards(player, holder.teamId, 0);
                            break;
                        }
                        case "audit": {
                            this.openAudit(player, new CoreModels.AuditFilter(holder.teamId, null, null, null, null, null, 0L, 45, 0), 0);
                            break;
                        }
                        case "alerts": {
                            this.openAlerts(player, holder.teamId, 0);
                            break;
                        }
                        case "admin": {
                            this.openAudit(player, new CoreModels.AuditFilter(holder.teamId, null, CoreModels.Category.ADMIN, null, null, null, 0L, 45, 0), 0);
                            break;
                        }
                    }
                });
                break;
            }
            case 6: {
                if (slot < holder.playerIds.size()) {
                    this.openPlayerInspection(player, Bukkit.getOfflinePlayer((UUID)holder.playerIds.get(slot)));
                    break;
                }
                if (!this.isNav(slot, "back", 49)) break;
                this.backToTeam(player, holder.teamId);
                break;
            }
            case 7: {
                if (slot == 29) {
                    this.openAudit(player, new CoreModels.AuditFilter(null, holder.playerId, null, null, null, null, 0L, 45, 0), 0);
                    break;
                }
                if (slot == 31 && holder.teamId != 0) {
                    this.backToTeam(player, holder.teamId);
                    break;
                }
                if (slot == 33) {
                    this.openAudit(player, new CoreModels.AuditFilter(null, holder.playerId, null, CoreModels.Severity.WARN, null, null, 0L, 45, 0), 0);
                    break;
                }
                if (!this.isNav(slot, "back", 49)) break;
                this.openAdminHome(player);
                break;
            }
            case 8: {
                if (this.isNav(slot, "previous", 45) && holder.page > 0) {
                    this.openFinance(player, holder.teamId, holder.page - 1);
                    break;
                }
                if (this.isNav(slot, "next", 53)) {
                    this.openFinance(player, holder.teamId, holder.page + 1);
                    break;
                }
                if (!this.isNav(slot, "back", 49)) break;
                this.backToTeam(player, holder.teamId);
                break;
            }
            case 9: {
                if (this.isNav(slot, "previous", 45) && holder.page > 0) {
                    this.openPrestigeHistory(player, holder.teamId, holder.page - 1);
                    break;
                }
                if (this.isNav(slot, "next", 53)) {
                    this.openPrestigeHistory(player, holder.teamId, holder.page + 1);
                    break;
                }
                if (!this.isNav(slot, "back", 49)) break;
                this.backToTeam(player, holder.teamId);
                break;
            }
            case 10: {
                if (this.isNav(slot, "previous", 45) && holder.page > 0) {
                    this.openStorageActivity(player, holder.teamId, holder.page - 1);
                    break;
                }
                if (this.isNav(slot, "next", 53)) {
                    this.openStorageActivity(player, holder.teamId, holder.page + 1);
                    break;
                }
                if (!this.isNav(slot, "back", 49)) break;
                this.backToTeam(player, holder.teamId);
                break;
            }
            case 11: {
                if (slot < holder.rowIds.size()) {
                    this.openRewardDetail(player, holder.rowIds.get(slot), holder.teamId, holder.page);
                    break;
                }
                if (this.isNav(slot, "previous", 45) && holder.page > 0) {
                    this.openRewards(player, holder.teamId, holder.page - 1);
                    break;
                }
                if (this.isNav(slot, "next", 53)) {
                    this.openRewards(player, holder.teamId, holder.page + 1);
                    break;
                }
                if (!this.isNav(slot, "back", 49)) break;
                if (holder.teamId == 0) {
                    this.openAdminHome(player);
                    break;
                }
                this.backToTeam(player, holder.teamId);
                break;
            }
            case 12: {
                if (slot == this.plugin.getCoreConfig().guiInt("reward-jobs.retry.slot", 30)) {
                    String job = holder.subject;
                    this.plugin.getAdminConfirmationService().request(player, "ultimateteams.admin.reward.retry", "Retry external reward", job, "FAILED / UNKNOWN", "PENDING then dispatch", "May execute a third-party economy command", () -> this.plugin.getPrestigeService().retryReward((CommandSender)player, job, ok -> {
                        player.sendMessage(MineDown.parse(ok != false ? "&aReward retry dispatched." : "&cReward is not retryable.", new String[0]));
                        this.openRewardDetail(player, job, holder.teamId, holder.page);
                    }));
                    break;
                }
                if (slot == this.plugin.getCoreConfig().guiInt("reward-jobs.resolve.slot", 32)) {
                    String job = holder.subject;
                    this.plugin.getAdminConfirmationService().request(player, "ultimateteams.admin.reward.resolve", "Resolve reward manually", job, "Unresolved", "MANUALLY_RESOLVED", "No command will be dispatched", () -> this.plugin.getPrestigeService().resolveReward((CommandSender)player, job, ok -> {
                        player.sendMessage(MineDown.parse(ok != false ? "&aReward resolved." : "&cReward is not resolvable.", new String[0]));
                        this.openRewardDetail(player, job, holder.teamId, holder.page);
                    }));
                    break;
                }
                if (!this.isNav(slot, "back", 49)) break;
                this.openRewards(player, holder.teamId, holder.page);
                break;
            }
            case 13: {
                if (this.isNav(slot, "previous", 45) && holder.page > 0) {
                    this.openAlerts(player, holder.teamId, holder.page - 1);
                    break;
                }
                if (this.isNav(slot, "next", 53)) {
                    this.openAlerts(player, holder.teamId, holder.page + 1);
                    break;
                }
                if (!this.isNav(slot, "back", 49)) break;
                if (holder.teamId == 0) {
                    this.openAdminHome(player);
                    break;
                }
                this.backToTeam(player, holder.teamId);
                break;
            }
        }
    }

    private void backToTeam(Player player, int teamId) {
        this.plugin.getTeamStorageUtil().findTeam(teamId).ifPresentOrElse(team -> this.openTeamInspection(player, (Team)team), () -> this.openAdminHome(player));
    }

    private int navSlot(String key, int fallback) {
        return this.plugin.getCoreConfig().guiInt("navigation." + key + ".slot", fallback);
    }

    private boolean isNav(int slot, String key, int fallback) {
        return slot == this.navSlot(key, fallback);
    }

    private String adminHomeKey(int slot) {
        String[] keys = new String[]{"global", "teams", "players", "finance", "prestige", "membership", "storage", "objectives", "rewards", "alerts", "failed", "admin"};
        for (int i = 0; i < keys.length; ++i) {
            if (slot != this.plugin.getCoreConfig().guiInt("admin-gui.home." + keys[i] + ".slot", 10 + i + i / 7 * 2)) continue;
            return keys[i];
        }
        return null;
    }

    private String teamButtonKey(int slot) {
        String[] keys = new String[]{"members", "finance", "prestige", "storage", "objectives", "rewards", "audit", "alerts", "admin"};
        for (int i = 0; i < keys.length; ++i) {
            if (slot != this.plugin.getCoreConfig().guiInt("team-inspection.buttons." + keys[i] + ".slot", 19 + i)) continue;
            return keys[i];
        }
        return null;
    }

    private ItemStack item(Material material, String name, String ... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(MineDown.parse(name, new String[0]));
        ArrayList<Component> lines = new ArrayList<Component>();
        for (String line : lore) {
            lines.add(MineDown.parse(line, new String[0]));
        }
        meta.lore(lines);
        meta.addItemFlags(new ItemFlag[]{ItemFlag.HIDE_ATTRIBUTES});
        item.setItemMeta(meta);
        return item;
    }

    private void msg(Player p, String key) {
        p.sendMessage(MineDown.parse(this.plugin.getCoreConfig().prefix() + this.plugin.getCoreConfig().message(key), new String[0]));
    }

    private static final class Holder
    implements InventoryHolder {
        final View view;
        final int teamId;
        final int page;
        final List<CoreModels.AuditEvent> events;
        final CoreModels.AuditFilter filter;
        final List<UUID> playerIds;
        final UUID playerId;
        final List<String> rowIds;
        final String subject;

        Holder(View view, int teamId, int page, List<CoreModels.AuditEvent> events) {
            this(view, teamId, page, events, CoreModels.AuditFilter.newest(45, 0), List.of(), null, List.of(), null);
        }

        Holder(View view, int teamId, int page, List<CoreModels.AuditEvent> events, CoreModels.AuditFilter filter) {
            this(view, teamId, page, events, filter, List.of(), null, List.of(), null);
        }

        Holder(View view, int teamId, int page, List<CoreModels.AuditEvent> events, CoreModels.AuditFilter filter, List<UUID> playerIds, UUID playerId) {
            this(view, teamId, page, events, filter, playerIds, playerId, List.of(), null);
        }

        Holder(View view, int teamId, int page, List<CoreModels.AuditEvent> events, CoreModels.AuditFilter filter, List<UUID> playerIds, UUID playerId, List<String> rowIds, String subject) {
            this.view = view;
            this.teamId = teamId;
            this.page = page;
            this.events = events;
            this.filter = filter;
            this.playerIds = playerIds;
            this.playerId = playerId;
            this.rowIds = rowIds;
            this.subject = subject;
        }

        public Inventory getInventory() {
            return null;
        }
    }

    private static enum View {
        PRESTIGE,
        PRESTIGE_CONFIRM,
        ADMIN_HOME,
        AUDIT_LIST,
        EVENT_DETAIL,
        TEAM_INSPECT,
        TEAM_MEMBERS,
        PLAYER_INSPECT,
        FINANCE,
        PRESTIGE_HISTORY,
        STORAGE_ACTIVITY,
        REWARDS,
        REWARD_DETAIL,
        ALERTS,
        OBJECTIVES,
        LEADERBOARD;

    }

    @FunctionalInterface
    private static interface RowMapper {
        public TextRow map(ResultSet var1) throws SQLException;
    }

    private record TeamSummary(BigDecimal deposited, BigDecimal withdrawn, BigDecimal prestigeSpend, int objectives, int major, int alerts, int recentEvents) {
    }

    private record PlayerSummary(BigDecimal deposited, BigDecimal withdrawn, int membershipEvents, int auditEvents) {
    }

    private record TextRow(String title, List<String> lore) {
    }

    private record FinancePage(BigDecimal deposited, BigDecimal withdrawn, BigDecimal prestige, BigDecimal adminCredits, BigDecimal adminDebits, BigDecimal largestDeposit, BigDecimal largestWithdrawal, List<TextRow> rows) {
    }

    private record RewardDetail(String id, int teamId, int prestige, String key, String recipientUuid, String recipientName, String command, String status, long createdAt, Long attemptedAt, Long completedAt, String error) {
    }
}


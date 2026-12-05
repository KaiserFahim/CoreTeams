/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.gui;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.gui.AlliesManager;
import dev.xf3d3.ultimateteams.gui.EnemiesManager;
import dev.xf3d3.ultimateteams.gui.MembersManager;
import dev.xf3d3.ultimateteams.gui.TeamList;
import dev.xf3d3.ultimateteams.gui.WarpsManager;
import dev.xf3d3.ultimateteams.libraries.inventorygui.inventorygui.DynamicGuiElement;
import dev.xf3d3.ultimateteams.libraries.inventorygui.inventorygui.GuiElement;
import dev.xf3d3.ultimateteams.libraries.inventorygui.inventorygui.InventoryGui;
import dev.xf3d3.ultimateteams.libraries.inventorygui.inventorygui.StaticGuiElement;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.libraries.minedown.adventure.MineDown;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.utils.Utils;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

public class TeamManager {
    private final UltimateTeams plugin;
    private final Player player;

    public TeamManager(@NotNull UltimateTeams plugin, @NotNull Player player) {
        this.plugin = plugin;
        this.player = player;
        this.open();
    }

    private void open() {
        InventoryGui gui = new InventoryGui((Plugin)this.plugin, (InventoryHolder)this.player, Utils.Color(this.plugin.replacePlaceholders((OfflinePlayer)this.player, this.plugin.getTeamsGui().getTeamManager().getName())), this.plugin.getTeamsGui().getTeamManager().getLayout().toArray(new String[0]), new GuiElement[0]);
        Optional<Team> OptionalTeam = this.plugin.getTeamStorageUtil().findTeamByMember(this.player.getUniqueId());
        if (OptionalTeam.isEmpty()) {
            throw new IllegalStateException("Team not found");
        }
        Team team = OptionalTeam.get();
        gui.addElement(new StaticGuiElement('y', new ItemStack(this.plugin.getTeamsGui().getGui().getCloseButton().getMaterial()), 1, click -> {
            click.getGui().close();
            return true;
        }, this.plugin.replacePlaceholders((OfflinePlayer)this.player, this.plugin.getTeamsGui().getGui().getCloseButton().getName())));
        gui.addElement(new StaticGuiElement('x', new ItemStack(this.plugin.getTeamsGui().getTeamManager().getInfo().getMaterial()), 1, click -> true, TeamList.getTeamInfo(this.plugin, team).toArray(new String[0])));
        DynamicGuiElement home = new DynamicGuiElement('a', viewer -> new StaticGuiElement('a', new ItemStack(this.plugin.getTeamsGui().getTeamManager().getHome().getMaterial()), 1, click -> {
            if (click.getType().isLeftClick()) {
                if (team.getHome() != null) {
                    this.plugin.getUtils().teleportPlayer(this.player, team.getHome().getLocation(), team.getHome().getServer(), Utils.TeleportType.HOME, null);
                }
                click.getGui().close();
            }
            if (click.getType().isRightClick()) {
                if (this.plugin.getTeamStorageUtil().isTeamOwner(this.player) || this.plugin.getTeamStorageUtil().isTeamManager(this.player) && team.hasPermission(Team.Permission.HOME)) {
                    this.plugin.getTeamStorageUtil().deleteHome(this.player, team);
                    this.player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getHome().getDeleteSuccessful(), new String[0]));
                    click.getGui().draw();
                } else {
                    this.player.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getNoPermission(), new String[0]));
                }
            }
            return true;
        }, (String[])this.plugin.replacePlaceholders((OfflinePlayer)this.player, this.plugin.getTeamsGui().getTeamManager().getHome().getText()).stream().map(s -> s.replaceAll("%HOMESET%", this.plugin.getTeamStorageUtil().findTeamByMember(this.player.getUniqueId()).map(t -> team.getHome() != null ? "TRUE" : "FALSE").orElse("Team Not Found"))).toArray(String[]::new)));
        if (this.plugin.getSettings().getTeam().getHome().isEnabled()) {
            gui.addElement(home);
        }
        StaticGuiElement warps = new StaticGuiElement('b', new ItemStack(this.plugin.getTeamsGui().getTeamManager().getWarps().getMaterial()), 1, click -> {
            if (click.getType().isLeftClick()) {
                click.getGui().close();
                new WarpsManager(this.plugin, this.player);
            }
            return true;
        }, this.plugin.replacePlaceholders((OfflinePlayer)this.player, this.plugin.getTeamsGui().getTeamManager().getWarps().getText()).toArray(new String[0]));
        if (this.plugin.getSettings().getTeam().getWarp().isEnable()) {
            gui.addElement(warps);
        }
        gui.addElement(new StaticGuiElement('c', new ItemStack(this.plugin.getTeamsGui().getTeamManager().getMembers().getMaterial()), 1, click -> {
            if (click.getType().isLeftClick()) {
                click.getGui().close();
                new MembersManager(this.plugin, this.player);
            }
            return true;
        }, this.plugin.replacePlaceholders((OfflinePlayer)this.player, this.plugin.getTeamsGui().getTeamManager().getMembers().getText()).toArray(new String[0])));
        DynamicGuiElement pvp = new DynamicGuiElement('d', viewer -> new StaticGuiElement('d', new ItemStack(this.plugin.getTeamsGui().getTeamManager().getPvp().getMaterial()), 1, click -> {
            if (click.getType().isLeftClick()) {
                if (this.plugin.getTeamStorageUtil().isTeamOwner(this.player) || this.plugin.getTeamStorageUtil().isTeamManager(this.player) && team.hasPermission(Team.Permission.PVP)) {
                    if (team.isFriendlyFireAllowed()) {
                        team.setFriendlyFire(false);
                        this.player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getPvp().getDisabled(), new String[0]));
                    } else {
                        team.setFriendlyFire(true);
                        this.player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getPvp().getEnabled(), new String[0]));
                    }
                    this.plugin.runAsync(task -> this.plugin.getTeamStorageUtil().updateTeamData(this.player, team));
                    click.getGui().draw();
                } else {
                    this.player.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getNoPermission(), new String[0]));
                }
            }
            return true;
        }, (String[])this.plugin.replacePlaceholders((OfflinePlayer)this.player, this.plugin.getTeamsGui().getTeamManager().getPvp().getText()).stream().map(s -> s.replaceAll("%ENABLED%", String.valueOf(this.plugin.getTeamStorageUtil().findTeamByMember(this.player.getUniqueId()).map(Team::isFriendlyFire).orElse(null)).toUpperCase())).toArray(String[]::new)));
        if (this.plugin.getSettings().getTeam().getPvp().isEnabled()) {
            gui.addElement(pvp);
        }
        StaticGuiElement allies = new StaticGuiElement('e', new ItemStack(this.plugin.getTeamsGui().getTeamManager().getAllies().getMaterial()), 1, click -> {
            if (click.getType().isLeftClick()) {
                click.getGui().close();
                new AlliesManager(this.plugin, this.player);
            }
            return true;
        }, this.plugin.replacePlaceholders((OfflinePlayer)this.player, this.plugin.getTeamsGui().getTeamManager().getAllies().getText()).toArray(new String[0]));
        if (this.plugin.getSettings().getTeam().getAllies().isEnabled()) {
            gui.addElement(allies);
        }
        StaticGuiElement enemies = new StaticGuiElement('h', new ItemStack(this.plugin.getTeamsGui().getTeamManager().getEnemies().getMaterial()), 1, click -> {
            if (click.getType().isLeftClick()) {
                click.getGui().close();
                new EnemiesManager(this.plugin, this.player);
            }
            return true;
        }, this.plugin.replacePlaceholders((OfflinePlayer)this.player, this.plugin.getTeamsGui().getTeamManager().getEnemies().getText()).toArray(new String[0]));
        if (this.plugin.getSettings().getTeam().getEnemies().isEnabled()) {
            gui.addElement(enemies);
        }
        gui.addElement(new StaticGuiElement('p', new ItemStack(this.plugin.getCoreConfig().guiMaterial("player-team-menu.prestige.material", Material.NETHER_STAR)), 1, click -> {
            if (!this.player.hasPermission("ultimateteams.team.prestige")) {
                return true;
            }
            click.getGui().close();
            this.plugin.getCoreGuiService().openPrestige(this.player);
            return true;
        }, this.plugin.getCoreConfig().guiTitle("player-team-menu.prestige.name", "&bTeam Prestige")));
        gui.addElement(new StaticGuiElement('o', new ItemStack(this.plugin.getCoreConfig().guiMaterial("player-team-menu.objectives.material", Material.WRITABLE_BOOK)), 1, click -> {
            if (!this.player.hasPermission("ultimateteams.team.objectives")) {
                return true;
            }
            click.getGui().close();
            this.plugin.getCoreGuiService().openObjectives(this.player, team);
            return true;
        }, this.plugin.getCoreConfig().guiTitle("player-team-menu.objectives.name", "&eObjectives")));
        gui.addElement(new StaticGuiElement('v', new ItemStack(this.plugin.getCoreConfig().guiMaterial("player-team-menu.vault.material", Material.ENDER_CHEST)), 1, click -> {
            if (!this.player.hasPermission("ultimateteams.team.echest")) {
                return true;
            }
            click.getGui().close();
            this.plugin.getTeamEnderChestSubCommand().openEnderChest((CommandSender)this.player, 1);
            return true;
        }, this.plugin.getCoreConfig().guiTitle("player-team-menu.vault.name", "&dTeam Vault")));
        gui.addElement(new StaticGuiElement('r', new ItemStack(this.plugin.getCoreConfig().guiMaterial("player-team-menu.rankings.material", Material.GOLD_BLOCK)), 1, click -> {
            if (!this.player.hasPermission("ultimateteams.team.top")) {
                return true;
            }
            click.getGui().close();
            this.plugin.getCoreGuiService().openLeaderboard(this.player, false);
            return true;
        }, this.plugin.getCoreConfig().guiTitle("player-team-menu.rankings.name", "&6Team Rankings")));
        gui.show((HumanEntity)this.player);
    }
}


/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.gui;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.libraries.inventorygui.inventorygui.GuiElement;
import dev.xf3d3.ultimateteams.libraries.inventorygui.inventorygui.GuiElementGroup;
import dev.xf3d3.ultimateteams.libraries.inventorygui.inventorygui.GuiPageElement;
import dev.xf3d3.ultimateteams.libraries.inventorygui.inventorygui.InventoryGui;
import dev.xf3d3.ultimateteams.libraries.inventorygui.inventorygui.StaticGuiElement;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.utils.Utils;
import java.util.ArrayList;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.Plugin;

public class TeamList {
    private final UltimateTeams plugin;
    private final Player player;

    public TeamList(@NotNull UltimateTeams plugin, @NotNull Player player) {
        this.plugin = plugin;
        this.player = player;
        this.open();
    }

    private void open() {
        InventoryGui gui = new InventoryGui((Plugin)this.plugin, (InventoryHolder)this.player, Utils.Color(this.plugin.replacePlaceholders((OfflinePlayer)this.player, this.plugin.getTeamsGui().getTeamList().getName())), this.plugin.getTeamsGui().getTeamList().getLayout().toArray(new String[0]), new GuiElement[0]);
        gui.addElement(new GuiPageElement('f', new ItemStack(this.plugin.getTeamsGui().getGui().getPreviousPage().getMaterial()), GuiPageElement.PageAction.PREVIOUS, this.plugin.replacePlaceholders((OfflinePlayer)this.player, this.plugin.replacePlaceholders((OfflinePlayer)this.player, this.plugin.getTeamsGui().getGui().getPreviousPage().getName()))));
        gui.addElement(new GuiPageElement('n', new ItemStack(this.plugin.getTeamsGui().getGui().getNextPage().getMaterial()), GuiPageElement.PageAction.NEXT, this.plugin.replacePlaceholders((OfflinePlayer)this.player, this.plugin.getTeamsGui().getGui().getNextPage().getName())));
        gui.addElement(new StaticGuiElement('c', new ItemStack(this.plugin.getTeamsGui().getGui().getCloseButton().getMaterial()), 1, click -> {
            click.getGui().close();
            return true;
        }, this.plugin.replacePlaceholders((OfflinePlayer)this.player, this.plugin.getTeamsGui().getGui().getCloseButton().getName())));
        GuiElementGroup group = new GuiElementGroup('g', new GuiElement[0]);
        for (Team team : this.plugin.getTeamStorageUtil().getSortedTeams()) {
            OfflinePlayer player = Bukkit.getOfflinePlayer((UUID)team.getOwner());
            group.addElement(new StaticGuiElement('e', TeamList.createPlayerSkull(player), TeamList.getTeamInfo(this.plugin, team).toArray(new String[0])));
        }
        gui.addElement(group);
        gui.show((HumanEntity)this.player);
    }

    public static ArrayList<String> getTeamInfo(UltimateTeams plugin, Team team) {
        OfflinePlayer player = Bukkit.getOfflinePlayer((UUID)team.getOwner());
        Map<Team, Team.Relation> relations = team.getRelations(plugin);
        Map<Team, Team.Relation> allies = relations.entrySet().stream().filter(entry -> entry.getValue() == Team.Relation.ALLY).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        Map<Team, Team.Relation> enemies = relations.entrySet().stream().filter(entry -> entry.getValue() == Team.Relation.ENEMY).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        Set teamMembers = team.getMembers().entrySet().stream().filter(entry -> (Integer)entry.getValue() == 1).map(Map.Entry::getKey).collect(Collectors.toSet());
        Set teamManagers = team.getMembers().entrySet().stream().filter(entry -> (Integer)entry.getValue() == 2).map(Map.Entry::getKey).collect(Collectors.toSet());
        ArrayList<String> lore = new ArrayList<String>();
        lore.add(Utils.Color(plugin.replacePlaceholders(player, plugin.getTeamsGui().getTeamList().getIcons().getLore().get("header"))));
        lore.add(Utils.Color(plugin.replacePlaceholders(player, plugin.getTeamsGui().getTeamList().getIcons().getLore().get("team-name") + team.getName())));
        if (player.isOnline()) {
            lore.add(Utils.Color(plugin.replacePlaceholders(player, plugin.getTeamsGui().getTeamList().getIcons().getLore().get("owner-online") + player.getName())));
        } else {
            lore.add(Utils.Color(plugin.replacePlaceholders(player, plugin.getTeamsGui().getTeamList().getIcons().getLore().get("owner-offline") + player.getName())));
        }
        if (!team.getMembers().isEmpty()) {
            String offlinePlayer;
            lore.add(Utils.Color(plugin.replacePlaceholders(player, plugin.getTeamsGui().getTeamList().getIcons().getLore().get("members"))));
            for (UUID teamMember : teamMembers) {
                offlinePlayer = Bukkit.getOfflinePlayer((UUID)teamMember).getName();
                lore.add(Utils.Color(plugin.replacePlaceholders(player, offlinePlayer != null ? plugin.getTeamsGui().getTeamList().getIcons().getLore().get("members-color") + offlinePlayer : plugin.getTeamsGui().getTeamList().getIcons().getLore().get("members-color") + "&rplayer not found")));
            }
            lore.add(Utils.Color(plugin.replacePlaceholders(player, plugin.getTeamsGui().getTeamList().getIcons().getLore().get("managers"))));
            for (UUID teamMember : teamManagers) {
                offlinePlayer = Bukkit.getOfflinePlayer((UUID)teamMember).getName();
                lore.add(Utils.Color(plugin.replacePlaceholders(player, offlinePlayer != null ? plugin.getTeamsGui().getTeamList().getIcons().getLore().get("managers-color") + offlinePlayer : plugin.getTeamsGui().getTeamList().getIcons().getLore().get("managers-color") + "&rplayer not found")));
            }
        }
        if (!allies.isEmpty()) {
            lore.add(" ");
            lore.add(Utils.Color(plugin.replacePlaceholders(player, plugin.getTeamsGui().getTeamList().getIcons().getLore().get("allies"))));
            allies.keySet().forEach(t -> lore.add(Utils.Color(plugin.replacePlaceholders(player, plugin.getTeamsGui().getTeamList().getIcons().getLore().get("allies-color") + t.getName()))));
        }
        if (!enemies.isEmpty()) {
            lore.add(" ");
            lore.add(Utils.Color(plugin.replacePlaceholders(player, plugin.getTeamsGui().getTeamList().getIcons().getLore().get("enemies"))));
            enemies.keySet().forEach(t -> lore.add(Utils.Color(plugin.replacePlaceholders(player, plugin.getTeamsGui().getTeamList().getIcons().getLore().get("enemies-color") + t.getName()))));
        }
        lore.add(" ");
        lore.add(Utils.Color(plugin.replacePlaceholders(player, plugin.getTeamsGui().getTeamList().getIcons().getLore().get("prefix") + "&r&f" + (team.getPrefix() != null ? team.getPrefix() : ""))));
        if (plugin.getSettings().getEconomy().isEnable()) {
            if (plugin.getSettings().getEconomy().getTeamBank().isEnabled()) {
                lore.add(Utils.Color(plugin.replacePlaceholders(player, plugin.getMessages().getTeam().getInfo().getBankAmount().replace("%AMOUNT%", String.format("%.2f", team.getBalance())))));
            }
            if (plugin.getSettings().getEconomy().getTeamJoinFee().isEnabled()) {
                lore.add(Utils.Color(plugin.replacePlaceholders(player, plugin.getMessages().getTeam().getInfo().getMotd().replace("%MOTD%", plugin.getMessages().getTeam().getInfo().getJoinFee().replace("%AMOUNT%", String.valueOf(team.getJoin_fee()))))));
            }
        }
        if (plugin.getSettings().getTeam().getMotd().isEnable()) {
            lore.add(Utils.Color(plugin.replacePlaceholders(player, plugin.getMessages().getTeam().getInfo().getMotd().replace("%MOTD%", Objects.requireNonNullElse(Utils.Color(team.getMotd()), plugin.getMessages().getTeam().getMotd().getNotSet())))));
        }
        if (team.isFriendlyFire()) {
            lore.add(Utils.Color(plugin.replacePlaceholders(player, plugin.getTeamsGui().getTeamList().getIcons().getLore().get("pvp") + " &cTRUE")));
        } else {
            lore.add(Utils.Color(plugin.replacePlaceholders(player, plugin.getTeamsGui().getTeamList().getIcons().getLore().get("pvp") + " &cFALSE")));
        }
        if (plugin.getTeamStorageUtil().isHomeSet(team)) {
            lore.add(Utils.Color(plugin.replacePlaceholders(player, plugin.getTeamsGui().getTeamList().getIcons().getLore().get("home") + " &cTRUE")));
        } else {
            lore.add(Utils.Color(plugin.replacePlaceholders(player, plugin.getTeamsGui().getTeamList().getIcons().getLore().get("home") + " &cFALSE")));
        }
        lore.add(Utils.Color(plugin.replacePlaceholders(player, plugin.getTeamsGui().getTeamList().getIcons().getLore().get("footer-1"))));
        lore.add(Utils.Color(plugin.replacePlaceholders(player, plugin.getTeamsGui().getTeamList().getIcons().getLore().get("action"))));
        lore.add(Utils.Color(plugin.replacePlaceholders(player, plugin.getTeamsGui().getTeamList().getIcons().getLore().get("footer-2"))));
        return lore;
    }

    public static ItemStack createPlayerSkull(OfflinePlayer owner) {
        ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta skullMeta = (SkullMeta)skull.getItemMeta();
        if (skullMeta != null) {
            skullMeta.setOwningPlayer(owner);
            skull.setItemMeta((ItemMeta)skullMeta);
        }
        return skull;
    }
}


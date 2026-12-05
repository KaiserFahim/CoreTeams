/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.gui;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.commands.subCommands.warps.TeamDelWarpSubCommand;
import dev.xf3d3.ultimateteams.commands.subCommands.warps.TeamWarpSubCommand;
import dev.xf3d3.ultimateteams.gui.TeamManager;
import dev.xf3d3.ultimateteams.libraries.inventorygui.inventorygui.DynamicGuiElement;
import dev.xf3d3.ultimateteams.libraries.inventorygui.inventorygui.GuiElement;
import dev.xf3d3.ultimateteams.libraries.inventorygui.inventorygui.GuiElementGroup;
import dev.xf3d3.ultimateteams.libraries.inventorygui.inventorygui.GuiPageElement;
import dev.xf3d3.ultimateteams.libraries.inventorygui.inventorygui.InventoryGui;
import dev.xf3d3.ultimateteams.libraries.inventorygui.inventorygui.StaticGuiElement;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.models.TeamWarp;
import dev.xf3d3.ultimateteams.utils.Utils;
import java.util.Optional;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

public class WarpsManager {
    private final UltimateTeams plugin;
    private final Player player;

    public WarpsManager(@NotNull UltimateTeams plugin, @NotNull Player player) {
        this.plugin = plugin;
        this.player = player;
        this.open();
    }

    private void open() {
        InventoryGui gui = new InventoryGui((Plugin)this.plugin, (InventoryHolder)this.player, Utils.Color(this.plugin.replacePlaceholders((OfflinePlayer)this.player, this.plugin.getTeamsGui().getTeamManager().getWarps().getManager().getName())), this.plugin.getTeamsGui().getTeamManager().getWarps().getLayout().toArray(new String[0]), new GuiElement[0]);
        gui.addElement(new GuiPageElement('f', new ItemStack(this.plugin.getTeamsGui().getGui().getPreviousPage().getMaterial()), GuiPageElement.PageAction.PREVIOUS, this.plugin.replacePlaceholders((OfflinePlayer)this.player, this.plugin.replacePlaceholders((OfflinePlayer)this.player, this.plugin.getTeamsGui().getGui().getPreviousPage().getName()))));
        gui.addElement(new GuiPageElement('n', new ItemStack(this.plugin.getTeamsGui().getGui().getNextPage().getMaterial()), GuiPageElement.PageAction.NEXT, this.plugin.replacePlaceholders((OfflinePlayer)this.player, this.plugin.getTeamsGui().getGui().getNextPage().getName())));
        gui.addElement(new StaticGuiElement('b', new ItemStack(this.plugin.getTeamsGui().getGui().getBackButton().getMaterial()), 1, click -> {
            click.getGui().close();
            new TeamManager(this.plugin, this.player);
            return true;
        }, this.plugin.replacePlaceholders((OfflinePlayer)this.player, this.plugin.getTeamsGui().getGui().getBackButton().getName())));
        GuiElementGroup group = new GuiElementGroup('g', new GuiElement[0]);
        Optional<Team> OptionalTeam = this.plugin.getTeamStorageUtil().findTeamByMember(this.player.getUniqueId());
        if (OptionalTeam.isEmpty()) {
            throw new IllegalStateException("Team not found");
        }
        Team team = OptionalTeam.get();
        for (TeamWarp warp : team.getWarps().values()) {
            group.addElement(new DynamicGuiElement('g', viewer -> new StaticGuiElement('g', new ItemStack(this.plugin.getTeamsGui().getTeamManager().getWarps().getMaterial()), 1, click -> {
                if (click.getType().isLeftClick()) {
                    new TeamWarpSubCommand(this.plugin).WarpCommand((CommandSender)this.player, warp.getName());
                    click.getGui().close();
                }
                if (click.getType().isRightClick()) {
                    new TeamDelWarpSubCommand(this.plugin).delWarpCommand((CommandSender)this.player, warp.getName());
                    click.getGui().close();
                    if (this.plugin.getTeamStorageUtil().findTeamByMember(this.player.getUniqueId()).isPresent()) {
                        new WarpsManager(this.plugin, this.player);
                    }
                }
                return true;
            }, (String[])this.plugin.replacePlaceholders((OfflinePlayer)this.player, this.plugin.getTeamsGui().getTeamManager().getWarps().getManager().getText()).stream().map(s -> s.replaceAll("%WARP%", warp.getName())).toArray(String[]::new))));
        }
        gui.addElement(group);
        gui.show((HumanEntity)this.player);
    }
}


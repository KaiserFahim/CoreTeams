/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.gui;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.gui.TeamList;
import dev.xf3d3.ultimateteams.libraries.inventorygui.inventorygui.GuiElement;
import dev.xf3d3.ultimateteams.libraries.inventorygui.inventorygui.InventoryGui;
import dev.xf3d3.ultimateteams.libraries.inventorygui.inventorygui.StaticGuiElement;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.utils.Utils;
import java.util.Optional;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

public class NotInTeamManager {
    private final UltimateTeams plugin;
    private final Player player;

    public NotInTeamManager(@NotNull UltimateTeams plugin, @NotNull Player player) {
        this.plugin = plugin;
        this.player = player;
        this.open();
    }

    private void open() {
        InventoryGui gui = new InventoryGui((Plugin)this.plugin, (InventoryHolder)this.player, Utils.Color(this.plugin.replacePlaceholders((OfflinePlayer)this.player, this.plugin.getTeamsGui().getNotInTeam().getName())), this.plugin.getTeamsGui().getNotInTeam().getLayout().toArray(new String[0]), new GuiElement[0]);
        Optional<Team> optionalTeam = this.plugin.getTeamStorageUtil().findTeamByMember(this.player.getUniqueId());
        if (optionalTeam.isPresent()) {
            throw new IllegalStateException("Player is already in a team");
        }
        gui.addElement(new StaticGuiElement('y', new ItemStack(this.plugin.getTeamsGui().getGui().getCloseButton().getMaterial()), 1, click -> {
            click.getGui().close();
            return true;
        }, this.plugin.getTeamsGui().getGui().getCloseButton().getName()));
        gui.addElement(new StaticGuiElement('+', new ItemStack(this.plugin.getTeamsGui().getNotInTeam().getCreateTeam().getMaterial()), 1, click -> {
            if (click.getType().isLeftClick()) {
                click.getGui().close();
                this.player.performCommand("team create");
            }
            return true;
        }, this.plugin.replacePlaceholders((OfflinePlayer)this.player, this.plugin.getTeamsGui().getNotInTeam().getCreateTeam().getText()).toArray(new String[0])));
        gui.addElement(new StaticGuiElement('i', new ItemStack(this.plugin.getTeamsGui().getNotInTeam().getTeamListButton().getMaterial()), 1, click -> {
            if (click.getType().isLeftClick()) {
                click.getGui().close();
                new TeamList(this.plugin, this.player);
            }
            return true;
        }, this.plugin.replacePlaceholders((OfflinePlayer)this.player, this.plugin.getTeamsGui().getNotInTeam().getTeamListButton().getText()).toArray(new String[0])));
        gui.show((HumanEntity)this.player);
    }
}


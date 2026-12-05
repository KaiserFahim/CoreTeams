/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.gui;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.api.events.TeamMemberLeaveEvent;
import dev.xf3d3.ultimateteams.gui.TeamList;
import dev.xf3d3.ultimateteams.gui.TeamManager;
import dev.xf3d3.ultimateteams.libraries.inventorygui.inventorygui.DynamicGuiElement;
import dev.xf3d3.ultimateteams.libraries.inventorygui.inventorygui.GuiElement;
import dev.xf3d3.ultimateteams.libraries.inventorygui.inventorygui.GuiElementGroup;
import dev.xf3d3.ultimateteams.libraries.inventorygui.inventorygui.GuiPageElement;
import dev.xf3d3.ultimateteams.libraries.inventorygui.inventorygui.InventoryGui;
import dev.xf3d3.ultimateteams.libraries.inventorygui.inventorygui.StaticGuiElement;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.libraries.minedown.adventure.MineDown;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.utils.Utils;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

public class MembersManager {
    private final UltimateTeams plugin;
    private final Player player;

    public MembersManager(@NotNull UltimateTeams plugin, @NotNull Player player) {
        this.plugin = plugin;
        this.player = player;
        this.open();
    }

    private void open() {
        InventoryGui gui = new InventoryGui((Plugin)this.plugin, (InventoryHolder)this.player, Utils.Color(this.plugin.replacePlaceholders((OfflinePlayer)this.player, this.plugin.getTeamsGui().getTeamManager().getMembers().getManager().getName())), this.plugin.getTeamsGui().getTeamManager().getMembers().getLayout().toArray(new String[0]), new GuiElement[0]);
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
        Set members = team.getMembers().keySet().stream().filter(member -> !member.equals(team.getOwner())).collect(Collectors.toSet());
        for (UUID memberUUID : members) {
            OfflinePlayer offlineMember = Bukkit.getOfflinePlayer((UUID)memberUUID);
            group.addElement(new DynamicGuiElement('g', viewer -> new StaticGuiElement('g', TeamList.createPlayerSkull(offlineMember), 1, click -> {
                if (click.getType().isRightClick()) {
                    if (this.plugin.getTeamStorageUtil().isTeamOwner(this.player) || this.plugin.getTeamStorageUtil().isTeamManager(this.player) && team.hasPermission(Team.Permission.KICK)) {
                        if (this.player.getName().equalsIgnoreCase(offlineMember.getName())) {
                            this.player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getKick().getFailedCannotKickYourself(), new String[0]));
                            return true;
                        }
                        if (!new TeamMemberLeaveEvent(memberUUID, team, TeamMemberLeaveEvent.LeaveReason.EVICTED).callEvent()) {
                            return true;
                        }
                        this.plugin.getTeamStorageUtil().kickPlayer(this.player, team, offlineMember);
                        this.player.sendMessage(MineDown.parse(this.plugin.getMessages().getTeam().getKick().getSuccessful().replace("%KICKEDPLAYER%", Objects.requireNonNullElse(offlineMember.getName(), "Player Not Found")), new String[0]));
                        click.getGui().close();
                        new MembersManager(this.plugin, this.player);
                    } else {
                        this.player.sendMessage(MineDown.parse(this.plugin.getMessages().getGeneral().getNoPermission(), new String[0]));
                    }
                }
                return true;
            }, (String[])this.plugin.replacePlaceholders((OfflinePlayer)this.player, this.plugin.getTeamsGui().getTeamManager().getMembers().getManager().getText()).stream().map(s -> s.replaceAll("%NAME%", Objects.requireNonNullElse(offlineMember.getName(), "Player Not Found"))).toArray(String[]::new))));
        }
        gui.addElement(group);
        gui.show((HumanEntity)this.player);
    }
}


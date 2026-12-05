/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.migrator;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.Nullable;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.models.TeamEnderChest;
import dev.xf3d3.ultimateteams.utils.Utils;
import java.util.ArrayList;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class EchestsMigrator {
    private final UltimateTeams plugin;
    private final CommandSender sender;
    private int convertedTeams = 0;
    @Nullable
    Player randomPlayer;

    public EchestsMigrator(@NotNull UltimateTeams plugin, @NotNull CommandSender sender) {
        this.plugin = plugin;
        this.sender = sender;
        this.randomPlayer = sender instanceof Player ? (Player)sender : (Player)Bukkit.getOnlinePlayers().stream().findAny().orElse(null);
        this.startMigration();
    }

    public void startMigration() {
        this.sender.sendMessage(Utils.Color("&7Starting team echests migration..."));
        this.plugin.runAsync(task -> {
            try {
                this.plugin.getLogger().info("DEBUG: Async thread started. Fetching teams...");
                ArrayList<Team> safeTeamList = new ArrayList<Team>(this.plugin.getTeamStorageUtil().getTeams());
                this.plugin.getLogger().info("DEBUG: Found " + safeTeamList.size() + " teams. Starting migration...");
                int errors = 0;
                for (Team team : safeTeamList) {
                    boolean needsSave = false;
                    for (TeamEnderChest chest : team.getEnderChests().values()) {
                        try {
                            ItemStack[] items = chest.getContents();
                            chest.setContents(items);
                            needsSave = true;
                        }
                        catch (Throwable t) {
                            this.plugin.log(Level.WARNING, "Corrupted chest in Team '" + team.getName() + "'.", new Throwable[0]);
                            try {
                                chest.setContents(new ItemStack[0]);
                                needsSave = true;
                                ++errors;
                            }
                            catch (Exception exception) {}
                        }
                    }
                    if (!needsSave) continue;
                    try {
                        this.plugin.getTeamStorageUtil().updateTeamData(this.randomPlayer, team);
                        ++this.convertedTeams;
                    }
                    catch (Throwable t) {
                        this.plugin.getLogger().warning("Could not save Team '" + team.getName() + "': " + t.getMessage());
                        ++errors;
                    }
                }
                this.sender.sendMessage(Utils.Color("&aMigration Complete! Updated: " + this.convertedTeams + " | Errors: " + errors));
                this.plugin.getLogger().info("DEBUG: Migration finished successfully.");
            }
            catch (Throwable fatal) {
                this.plugin.log(Level.SEVERE, "!!!!! FATAL CRASH IN MIGRATION THREAD !!!!!", fatal);
                this.sender.sendMessage(Utils.Color("&cMigration crashed! Check console for the 'FATAL CRASH' error."));
            }
        });
    }
}


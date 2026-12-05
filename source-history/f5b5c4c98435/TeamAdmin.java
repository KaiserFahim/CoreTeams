package dev.xf3d3.ultimateteams.commands;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.*;
import co.aikar.commands.bukkit.contexts.OnlinePlayer;
import de.themoep.minedown.adventure.MineDown;
import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.api.events.TeamMemberJoinEvent;
import dev.xf3d3.ultimateteams.api.events.TeamTransferOwnershipEvent;
import dev.xf3d3.ultimateteams.commands.subCommands.TeamCreateSubCommand;
import dev.xf3d3.ultimateteams.commands.subCommands.TeamMotdSubCommand;
import dev.xf3d3.ultimateteams.commands.subCommands.TeamPrefixSubCommand;
import dev.xf3d3.ultimateteams.commands.subCommands.echest.TeamAdminEnderChestSubCommand;
import dev.xf3d3.ultimateteams.commands.subCommands.echest.TeamEnderChestRollbackSubCommand;
import dev.xf3d3.ultimateteams.commands.subCommands.echest.TeamEnderChestSubCommand;
import dev.xf3d3.ultimateteams.migrator.EchestsMigrator;
import dev.xf3d3.ultimateteams.migrator.Migrator;
import dev.xf3d3.ultimateteams.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.regex.Pattern;
import java.math.BigDecimal;
import java.util.UUID;
import dev.xf3d3.ultimateteams.core.model.CoreModels.*;

@SuppressWarnings("unused")
@CommandAlias("teamadmin|ta")
public class TeamAdmin extends BaseCommand {


    private static final String PLAYER_TO_KICK = "%KICKEDPLAYER%";

    private final UltimateTeams plugin;
    private Migrator migrator;
    
    // Ender chest subcommand instances (shared for real-time sync between admin and players)
    private final TeamEnderChestSubCommand teamEnderChestSubCommand;
    private final TeamAdminEnderChestSubCommand teamAdminEnderChestSubCommand;

    public TeamAdmin(@NotNull UltimateTeams plugin) {
        this.plugin = plugin;
        this.teamEnderChestSubCommand = plugin.getTeamEnderChestSubCommand();
        this.teamAdminEnderChestSubCommand = plugin.getTeamAdminEnderChestSubCommand();
    }


    @Default
    @Subcommand("about")
    @CommandCompletion("@nothing")
    @CommandPermission("ultimateteams.admin.about")
    public void aboutSubcommand(CommandSender sender) {
        sender.sendMessage(Utils.Color("&3~~~~~~~~~~ &6&nUltimateTeams&r &3~~~~~~~~~~"));
        sender.sendMessage(Utils.Color("&3Version: &6" + plugin.getDescription().getVersion()));
        sender.sendMessage(Utils.Color("&3Database Type: &6" + plugin.getSettings().getDatabase().getType().getDisplayName()));
        plugin.getMessageBroker().ifPresent(broker -> sender.sendMessage(Utils.Color("&3Broker Type: &6" + plugin.getSettings().getCrossServer().getBroker().getDisplayName())));
        sender.sendMessage(Utils.Color("&3Author: &6" + plugin.getDescription().getAuthors()));
        sender.sendMessage(Utils.Color("&3Contributors: &6" + plugin.getDescription().getContributors()));
        sender.sendMessage(Utils.Color("&3Description: &6" + plugin.getDescription().getDescription()));
        sender.sendMessage(Utils.Color("&3Website: https://ultimateteams.gitbook.io/ultimateteams-docs"));
        sender.sendMessage(Utils.Color("&6" + plugin.getDescription().getWebsite()));
        sender.sendMessage(Utils.Color("&3Discord: &6 https://discord.gg/qASBT4YcZE"));
        sender.sendMessage(Utils.Color("&3~~~~~~~~~~ &6&nUltimateTeams&r &3~~~~~~~~~~"));
    }

    @Subcommand("reload")
    @CommandCompletion("@nothing")
    @CommandPermission("ultimateteams.admin.reload")
    public void reloadSubcommand(CommandSender sender) {
        sender.sendMessage(MineDown.parse(plugin.getMessages().getGeneral().getPluginReloadBegin()));

        plugin.runSync(task -> {
            plugin.loadConfigs();

            TeamCommand.updateBannedTagsList();
            TeamMotdSubCommand.motdRegex = Pattern.compile(plugin.getSettings().getTeam().getMotd().getRegex().getValue());
            TeamCreateSubCommand.teamNameRegex = Pattern.compile(plugin.getSettings().getTeam().getName().getRegex().getValue());
            TeamPrefixSubCommand.teamPrefixRegex = Pattern.compile(plugin.getSettings().getTeam().getPrefix().getRegex().getValue());

            sender.sendMessage(MineDown.parse(plugin.getMessages().getGeneral().getPluginReloadSuccessful()));
        });
    }

    @Subcommand("migrate")
    @CommandCompletion("@nothing")
    @CommandPermission("ultimateteams.admin.migrate")
    public void migrateSubcommand(CommandSender sender) {
        sender.sendMessage("Visit: https://ultimateteams.gitbook.io/ultimateteams-docs/setup/legacy-migration for a guida on how to migrate");
    }

    @Subcommand("migrate set")
    @CommandCompletion("<parameter> <value>")
    @CommandPermission("ultimateteams.admin.migrate")
    public void migrateSetSubcommand(CommandSender sender, String parameter, String value) {

        if (migrator == null)
            migrator = new Migrator(plugin);

        migrator.setParameter(parameter, value);

        sender.sendMessage(Utils.Color(String.format("Parameter %s set to %s", parameter, value)));
    }

    @Subcommand("migrate start")
    @CommandCompletion("<parameter> <value>")
    @CommandPermission("ultimateteams.admin.migrate")
    public void migrateStartSubcommand(CommandSender sender) {
        if (migrator == null) {
            sender.sendMessage(Utils.Color("&3Set migrator's parameters first!"));
            return;
        }

        migrator.startMigration();
    }

    @Subcommand("team disband")
    @CommandCompletion("@teams")
    @CommandPermission("ultimateteams.admin.team.disband")
    @Syntax("<teamName>")
    public void disbandSubcommand(CommandSender sender, @Values("@teams") String teamName) {

        plugin.getTeamStorageUtil().findTeamByName(teamName).ifPresentOrElse(
                team -> {
                    if (!plugin.getSettings().getCrossServer().isEnable()) {
                        plugin.runAsync(task -> plugin.getTeamStorageUtil().deleteTeamData(null, team));
                        sender.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getDisband().getSuccessful()));

                        return;
                    }


                    Bukkit.getOnlinePlayers().stream().findAny().ifPresentOrElse(
                            randomPlayer -> plugin.runAsync(task -> plugin.getTeamStorageUtil().deleteTeamData(randomPlayer, team)),
                            () -> plugin.runAsync(task -> plugin.getTeamStorageUtil().deleteTeamData(null, team))
                    );
                },
                () -> sender.sendMessage(MineDown.parse(plugin.getMessages().getAdmin().getDisband().getFailure()))
        );
    }

    @Subcommand("team join")
    @CommandCompletion("@players @teams @nothing")
    @CommandPermission("ultimateteams.admin.team.join")
    @Syntax("<Player> <teamName>")
    public void teamJoinSubCommand(CommandSender sender, OnlinePlayer user, @Values("@teams") String teamName) {
        Player player = user.getPlayer();

        if (plugin.getTeamStorageUtil().findTeamByMember(player.getUniqueId()).isPresent()) {
            sender.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getInvite().getInvitedAlreadyInTeam()));

            return;
        }

        plugin.getTeamStorageUtil().findTeamByName(teamName).ifPresentOrElse(
                team -> {
                    if (!(new TeamMemberJoinEvent(player, team, TeamMemberJoinEvent.JoinReason.ADMIN_ACTION).callEvent())) return;

                    plugin.getTeamStorageUtil().addTeamMember(team, player, sender.hasPermission("ultimateteams.bypass.memberlimit"));

                    sender.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getJoin().getSuccessful().replace("%TEAM%", team.getName())));


                    // Send message to team players
                    team.sendTeamMessage(MineDown.parse(plugin.getMessages().getTeam().getJoin().getBroadcastChat()
                            .replace("%PLAYER%", player.getName())
                            .replace("%TEAM%", Utils.Color(team.getName()))));
                },
                () -> sender.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getJoin().getFailed().replace("%TEAM%", teamName))
        ));
    }

    @Subcommand("team transfer")
    @CommandCompletion("@teams @onlineUsers @nothing")
    @CommandPermission("ultimateteams.admin.team.transfer")
    @Syntax("<team> <player>")
    public void teamTransferSubCommand(CommandSender sender, @Values("@teams") String teamName, @Values("@onlineUsers") OfflinePlayer user) {

        if (!user.hasPlayedBefore() || user.getName() == null) {
            sender.sendMessage(MineDown.parse(plugin.getMessages().getGeneral().getPlayerNotFound()));
            return;
        }

        plugin.getTeamStorageUtil().findTeamByName(teamName).ifPresentOrElse(
                team -> {
                    if (!team.getMembers().containsKey(user.getUniqueId())) {
                        sender.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getTransfer().getFailureNotSameTeam()));
                        return;
                    }

                    if (!(new TeamTransferOwnershipEvent(team.getOwner(), user.getUniqueId(), team).callEvent())) return;

                    plugin.getTeamStorageUtil().transferTeamOwner(team, user.getUniqueId());


                    sender.sendMessage(MineDown.parse(plugin.getMessages().getTeam().getTransfer().getSuccessful()
                            .replace("%PLAYER%", user.getName())));

                    if (user.isOnline() && user.getPlayer() != null) {
                        user.getPlayer().sendMessage(MineDown.parse(plugin.getMessages().getTeam().getTransfer().getNewOwnerMessage()
                                .replace("%TEAM%", team.getName())));
                    }

                },
                () -> sender.sendMessage(MineDown.parse(plugin.getMessages().getGeneral().getTeamNotFound()))
        );

    }

    @Subcommand("logs")
    @CommandPermission("ultimateteams.admin.audit")
    public void logs(CommandSender sender) {
        if (sender instanceof Player player) plugin.getCoreGuiService().openAdminHome(player);
        else plugin.getAuditService().query(AuditFilter.newest(20,0)).forEach(e -> sender.sendMessage(e.createdAt()+" "+e.category()+" "+e.action()+" "+e.outcome()+" team="+e.teamName()));
    }

    @Subcommand("logs team") @CommandCompletion("@teams") @CommandPermission("ultimateteams.admin.audit.team")
    public void logsTeam(CommandSender sender,@Values("@teams") String name){plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team->{if(sender instanceof Player p)plugin.getCoreGuiService().openAudit(p,new AuditFilter(team.getId(),null,null,null,null,null,0,45,0),0);});}
    @Subcommand("logs player") @CommandPermission("ultimateteams.admin.audit.player")
    public void logsPlayer(CommandSender sender,OfflinePlayer target){if(sender instanceof Player p)plugin.getCoreGuiService().openAudit(p,new AuditFilter(null,target.getUniqueId(),null,null,null,null,0,45,0),0);}
    @Subcommand("logs category") @CommandPermission("ultimateteams.admin.audit.global")
    public void logsCategory(CommandSender sender,String value){if(sender instanceof Player p)try{plugin.getCoreGuiService().openAudit(p,new AuditFilter(null,null,Category.valueOf(value.toUpperCase()),null,null,null,0,45,0),0);}catch(IllegalArgumentException ex){sender.sendMessage("Unknown category");}}
    @Subcommand("logs severity") @CommandPermission("ultimateteams.admin.audit.global")
    public void logsSeverity(CommandSender sender,String value){try{showAudit(sender,new AuditFilter(null,null,null,Severity.valueOf(value.toUpperCase()),null,null,0,45,0));}catch(IllegalArgumentException ex){sender.sendMessage("Unknown severity. Use INFO, WARN, or CRITICAL.");}}
    @Subcommand("logs action") @CommandPermission("ultimateteams.admin.audit.global")
    public void logsAction(CommandSender sender,String value){showAudit(sender,new AuditFilter(null,null,null,null,null,value.toUpperCase(),0,45,0));}
    @Subcommand("logs since") @CommandPermission("ultimateteams.admin.audit.global")
    public void logsSince(CommandSender sender,String duration){try{showAudit(sender,new AuditFilter(null,null,null,null,null,null,System.currentTimeMillis()-parseDurationMillis(duration),45,0));}catch(IllegalArgumentException ex){sender.sendMessage(ex.getMessage());}}

    @Subcommand("inspect team") @CommandCompletion("@teams") @CommandPermission("ultimateteams.admin.audit.team")
    public void inspectTeam(CommandSender sender,@Values("@teams") String name){if(sender instanceof Player p)plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team->plugin.getCoreGuiService().openTeamInspection(p,team));}
    @Subcommand("inspect player") @CommandPermission("ultimateteams.admin.audit.player")
    public void inspectPlayer(CommandSender sender,OfflinePlayer target){if(sender instanceof Player p)plugin.getCoreGuiService().openPlayerInspection(p,target);}

    @Subcommand("prestige") @CommandCompletion("@teams info") @CommandPermission("ultimateteams.admin.prestige.view")
    public void prestigeInfo(CommandSender sender,@Values("@teams") String name,String action){plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team->{var progress=plugin.getPrestigeService().progress(team);sender.sendMessage("Team "+team.getName()+": Prestige "+progress.prestige()+", bank "+progress.bankBalance());});}
    @Subcommand("prestige set") @CommandCompletion("@teams <level> <reason>") @CommandPermission("ultimateteams.admin.prestige.set")
    public void prestigeSet(CommandSender sender,@Values("@teams") String name,int level,String reason){plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team->{int current=plugin.getPrestigeService().progress(team).prestige();confirmOrRun(sender,"ultimateteams.admin.prestige.set","Set team Prestige",team.getName(),"P"+current,"P"+level,"Changes limits and progression state",()->plugin.getCoreAdminService().setPrestige(sender,team,level,reason,ok->{if(ok)plugin.getStorageAuditService().applyTier(team);sender.sendMessage(ok?"Prestige updated.":"Prestige update failed.");}));});}
    @Subcommand("prestige add") @CommandCompletion("@teams <levels> <reason>") @CommandPermission("ultimateteams.admin.prestige.add")
    public void prestigeAdd(CommandSender sender,@Values("@teams") String name,int levels,String reason){plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team->{int target=Math.min(plugin.getCoreConfig().maximumLevel(),plugin.getPrestigeService().progress(team).prestige()+levels);plugin.getCoreAdminService().setPrestige(sender,team,target,reason,ok->{if(ok)plugin.getStorageAuditService().applyTier(team);sender.sendMessage(ok?"Prestige updated.":"Prestige update failed.");});});}
    @Subcommand("prestige remove") @CommandCompletion("@teams <levels> <reason>") @CommandPermission("ultimateteams.admin.prestige.remove")
    public void prestigeRemove(CommandSender sender,@Values("@teams") String name,int levels,String reason){plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team->{int current=plugin.getPrestigeService().progress(team).prestige();int target=Math.max(plugin.getCoreConfig().defaultLevel(),current-levels);confirmOrRun(sender,"ultimateteams.admin.prestige.remove","Remove team Prestige",team.getName(),"P"+current,"P"+target,"Reduces unlocked team limits",()->plugin.getCoreAdminService().setPrestige(sender,team,target,reason,ok->{if(ok)plugin.getStorageAuditService().applyTier(team);sender.sendMessage(ok?"Prestige updated.":"Prestige update failed.");}));});}

    @Subcommand("points add") @CommandCompletion("@teams <amount> <reason>") @CommandPermission("ultimateteams.admin.points.add")
    public void pointsAdd(CommandSender sender,@Values("@teams") String name,long amount,String reason){plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team->plugin.getPointsService().add(team,amount,false,"ADMIN",UUID.randomUUID().toString(),reason,sender,ok->sender.sendMessage(ok?"Points added.":"Point change failed.")));}
    @Subcommand("points remove") @CommandCompletion("@teams <amount> <reason>") @CommandPermission("ultimateteams.admin.points.remove")
    public void pointsRemove(CommandSender sender,@Values("@teams") String name,long amount,String reason){plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team->plugin.getPointsService().add(team,-Math.abs(amount),false,"ADMIN",UUID.randomUUID().toString(),reason,sender,ok->sender.sendMessage(ok?"Points removed.":"Point change failed.")));}

    @Subcommand("objective complete") @CommandCompletion("@teams <objective-id>") @CommandPermission("ultimateteams.admin.objective.complete")
    public void objectiveComplete(CommandSender sender,@Values("@teams") String name,String objective){plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team->plugin.getObjectiveService().complete(team,objective,"admin:"+UUID.randomUUID(),sender,ok->sender.sendMessage(ok?"Objective completed.":"Objective completion denied.")));}
    @Subcommand("objective revoke") @CommandCompletion("@teams <objective-id> <reason>") @CommandPermission("ultimateteams.admin.objective.revoke")
    public void objectiveRevoke(CommandSender sender,@Values("@teams") String name,String objective,String reason){plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team->confirmOrRun(sender,"ultimateteams.admin.objective.revoke","Revoke objective",team.getName(),objective,"Not completed","Removes objective completion state",()->plugin.getCoreAdminService().revokeObjective(sender,team,objective,reason,ok->sender.sendMessage(ok?"Objective revoked.":"Objective not found."))));}

    @Subcommand("bank info") @CommandCompletion("@teams") @CommandPermission("ultimateteams.admin.audit.finance")
    public void bankInfo(CommandSender sender,@Values("@teams") String name){plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team->{var p=plugin.getPrestigeService().progress(team);sender.sendMessage(team.getName()+" bank: "+p.bankBalance()+" / "+plugin.getPrestigeService().bankCapacity(p));});}
    @Subcommand("bank add") @CommandCompletion("@teams <amount> <reason>") @CommandPermission("ultimateteams.admin.bank.adjust")
    public void bankAdd(CommandSender sender,@Values("@teams") String name,double amount,String reason){plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team->plugin.getCoreAdminService().adjustBank(sender,team,BigDecimal.valueOf(Math.abs(amount)),reason,ok->sender.sendMessage(ok?"Bank credited.":"Bank change failed.")));}
    @Subcommand("bank remove") @CommandCompletion("@teams <amount> <reason>") @CommandPermission("ultimateteams.admin.bank.adjust")
    public void bankRemove(CommandSender sender,@Values("@teams") String name,double amount,String reason){plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team->{var before=plugin.getPrestigeService().progress(team).bankBalance();var debit=BigDecimal.valueOf(Math.abs(amount));confirmOrRun(sender,"ultimateteams.admin.bank.adjust","Debit team bank",team.getName(),before.toPlainString(),before.subtract(debit).toPlainString(),"Removes "+debit.toPlainString()+" from the authoritative team bank",()->plugin.getCoreAdminService().adjustBank(sender,team,debit.negate(),reason,ok->sender.sendMessage(ok?"Bank debited.":"Bank change failed.")));});}

    @Subcommand("reward retry") @CommandPermission("ultimateteams.admin.reward.retry") public void rewardRetry(CommandSender sender,String jobId){confirmOrRun(sender,"ultimateteams.admin.reward.retry","Retry external reward",jobId,"FAILED / UNKNOWN","PENDING then dispatch","May execute a third-party economy command",()->plugin.getPrestigeService().retryReward(sender,jobId,ok->sender.sendMessage(ok?"Reward retry dispatched.":"Reward is not retryable or does not exist.")));}
    @Subcommand("reward resolve") @CommandPermission("ultimateteams.admin.reward.resolve") public void rewardResolve(CommandSender sender,String jobId){confirmOrRun(sender,"ultimateteams.admin.reward.resolve","Resolve reward manually",jobId,"Unresolved","MANUALLY_RESOLVED","Suppresses future retry without dispatching value",()->plugin.getPrestigeService().resolveReward(sender,jobId,ok->sender.sendMessage(ok?"Reward marked manually resolved.":"Reward is not resolvable or does not exist.")));}
    @Subcommand("reward list") @CommandCompletion("@teams") @CommandPermission("ultimateteams.admin.audit.rewards")
    public void rewardList(CommandSender sender,@Values("@teams") String name){plugin.getTeamStorageUtil().findTeamByName(name).ifPresentOrElse(team->plugin.runAsync(task->{java.util.List<String> lines=new java.util.ArrayList<>();try(var c=plugin.getCoreRepository().connection();var s=c.prepareStatement("SELECT id,prestige_level,reward_key,status,error_message FROM coreteams_reward_jobs WHERE team_id=? ORDER BY created_at DESC LIMIT 20")){s.setInt(1,team.getId());try(var r=s.executeQuery()){while(r.next())lines.add(r.getString(1)+" P"+r.getInt(2)+" "+r.getString(3)+" "+r.getString(4)+(r.getString(5)==null?"":" error="+r.getString(5)));}}catch(Exception ex){lines.add("Reward query failed: "+ex.getMessage());}plugin.runSync(sync->{sender.sendMessage("Reward jobs for "+team.getName()+":");if(lines.isEmpty())sender.sendMessage("No reward jobs found.");else lines.forEach(sender::sendMessage);});}),()->sender.sendMessage("Team not found."));}

    @Subcommand("season info") @CommandPermission("ultimateteams.admin.season.manage") public void seasonInfo(CommandSender sender){sender.sendMessage("Current season: "+plugin.getCoreConfig().currentSeason());}
    @Subcommand("season start") @CommandPermission("ultimateteams.admin.season.manage") public void seasonStart(CommandSender sender,String id){plugin.runAsync(task->{boolean archived=false;try(var c=plugin.getCoreRepository().connection();var s=c.prepareStatement("SELECT season_id FROM coreteams_season_runs WHERE season_id=?")){s.setString(1,id);try(var r=s.executeQuery()){archived=r.next();}}catch(Exception ex){plugin.runSync(sync->sender.sendMessage("Could not validate season ID."));return;}boolean used=archived;plugin.runSync(sync->{if(used){sender.sendMessage("That season ID was already archived and cannot be reused.");return;}try{plugin.getCoreConfig().setCurrentSeason(id);sender.sendMessage("Season started: "+id);plugin.runAsync(audit->plugin.getAuditService().log(Category.ADMIN,"SEASON_STARTED",Outcome.SUCCESS,Severity.WARN,sender,null,null,UUID.randomUUID().toString(),"{\"season\":\""+id+"\"}",null,null));}catch(Exception ex){sender.sendMessage("Could not start season: "+ex.getMessage());}});});}
    @Subcommand("season end") @CommandPermission("ultimateteams.admin.season.manage") public void seasonEnd(CommandSender sender){confirmOrRun(sender,"ultimateteams.admin.season.manage","End and archive season",plugin.getCoreConfig().currentSeason(),"Active season","Archived with zeroed season state","Resets all season points and objective progress",()->plugin.getSeasonService().archiveAndReset(sender,ok->sender.sendMessage(ok?"Season archived and ended.":"Season end failed.")));}
    @Subcommand("season preview") @CommandPermission("ultimateteams.admin.season.manage") public void seasonPreview(CommandSender sender){plugin.runAsync(task->{try(var c=plugin.getCoreRepository().connection();var s=c.prepareStatement("SELECT COUNT(*),COALESCE(SUM(season_points),0) FROM coreteams_progress");var r=s.executeQuery()){r.next();int teams=r.getInt(1);long points=r.getLong(2);plugin.runSync(sync->sender.sendMessage("Reset preview: "+teams+" teams, "+points+" season points; archive ID "+plugin.getCoreConfig().currentSeason()));}catch(Exception ex){plugin.runSync(sync->sender.sendMessage("Preview failed: "+ex.getMessage()));}});}
    @Subcommand("season reset") @CommandPermission("ultimateteams.admin.season.manage") public void seasonReset(CommandSender sender){confirmOrRun(sender,"ultimateteams.admin.season.manage","Reset season",plugin.getCoreConfig().currentSeason(),"Current season data","Archived then zeroed","Resets all season points and objective progress",()->plugin.getSeasonService().archiveAndReset(sender,ok->sender.sendMessage(ok?"Season archived and reset.":"Season reset failed or was already archived.")));}
    @Subcommand("integrity") @CommandPermission("ultimateteams.admin.audit") public void integrity(CommandSender sender){int issues=0;for(var team:plugin.getTeamStorageUtil().getTeams()){var found=plugin.getIntegrityService().check(team);for(String issue:found)sender.sendMessage(team.getName()+": "+issue);issues+=found.size();}sender.sendMessage("Integrity scan complete: "+issues+" issue(s).");}
    @Subcommand("integrity team") @CommandCompletion("@teams") @CommandPermission("ultimateteams.admin.audit.team") public void integrityTeam(CommandSender sender,@Values("@teams") String name){plugin.getTeamStorageUtil().findTeamByName(name).ifPresent(team->{var issues=plugin.getIntegrityService().check(team);if(issues.isEmpty())sender.sendMessage("No integrity issues.");else issues.forEach(sender::sendMessage);});}

    private void confirmOrRun(CommandSender sender,String permission,String action,String target,String current,String next,String impact,Runnable confirmed) {
        if (sender instanceof Player player) plugin.getAdminConfirmationService().request(player,permission,action,target,current,next,impact,confirmed);
        else confirmed.run();
    }

    private void showAudit(CommandSender sender, AuditFilter filter) {
        if (sender instanceof Player player) {
            plugin.getCoreGuiService().openAudit(player, filter, 0);
            return;
        }
        plugin.runAsync(task -> {
            var events = plugin.getAuditService().query(filter);
            plugin.runSync(sync -> {
                if (events.isEmpty()) sender.sendMessage("No matching audit events.");
                else events.forEach(e -> sender.sendMessage(e.createdAt()+" "+e.severity()+" "+e.category()+" "+e.action()+" "+e.outcome()+" team="+e.teamName()));
            });
        });
    }

    private static long parseDurationMillis(String value) {
        var matcher = Pattern.compile("(?i)^(\\d+)(m|h|d|w)$").matcher(value);
        if (!matcher.matches()) throw new IllegalArgumentException("Invalid duration. Examples: 30m, 12h, 7d, 4w.");
        long amount = Long.parseLong(matcher.group(1));
        long unit = switch (matcher.group(2).toLowerCase()) { case "m" -> 60_000L; case "h" -> 3_600_000L; case "d" -> 86_400_000L; default -> 604_800_000L; };
        try { return Math.multiplyExact(amount, unit); }
        catch (ArithmeticException ex) { throw new IllegalArgumentException("Duration is too large."); }
    }

    // TEAM ENDER CHEST ADMIN COMMANDS
    @Subcommand("echest add")
    @CommandCompletion("@teams 1-6|chest|doublechest @nothing")
    @CommandPermission("ultimateteams.admin.echest.add")
    @Syntax("<team-name> <rows|chest|doublechest>")
    public void addEnderChestSubCommand(CommandSender sender, @Values("@teams") String teamName, String rowsOrType) {
        teamAdminEnderChestSubCommand.addEnderChest(sender, teamName, rowsOrType);
    }

    @Subcommand("echest remove")
    @CommandCompletion("@teams <chest-number> @nothing")
    @CommandPermission("ultimateteams.admin.echest.remove")
    @Syntax("<team-name> <chest-number>")
    public void removeEnderChestSubCommand(CommandSender sender, @Values("@teams") String teamName, int chestNumber) {
        teamAdminEnderChestSubCommand.removeEnderChest(sender, teamName, chestNumber);
    }

    @Subcommand("echest list")
    @CommandCompletion("@teams @nothing")
    @CommandPermission("ultimateteams.admin.echest.list")
    @Syntax("<team-name>")
    public void listEnderChestsSubCommand(CommandSender sender, @Values("@teams") String teamName) {
        teamAdminEnderChestSubCommand.listEnderChests(sender, teamName);
    }

    @Subcommand("echest see")
    @CommandCompletion("@teams <chest-number> @nothing")
    @CommandPermission("ultimateteams.admin.echest.see")
    @Syntax("<team-name> <chest-number>")
    public void seeEnderChestSubCommand(CommandSender sender, @Values("@teams") String teamName, int chestNumber) {
        teamAdminEnderChestSubCommand.seeEnderChest(sender, teamName, chestNumber);
    }

    @Subcommand("echest backups")
    @CommandCompletion("@teams <chest-number> @nothing")
    @CommandPermission("ultimateteams.admin.echest.rollback")
    @Syntax("<team-name> <chest-number>")
    public void echestBackupsSubCommand(CommandSender sender, @Values("@teams") String teamName, int chestNumber) {
        new TeamEnderChestRollbackSubCommand(plugin).listBackupsAdmin(sender, teamName, chestNumber);
    }

    @Subcommand("echest rollback")
    @CommandCompletion("@teams <chest-number> <backup#> @nothing")
    @CommandPermission("ultimateteams.admin.echest.rollback")
    @Syntax("<team-name> <chest-number> <backup-number>")
    public void echestRollbackSubCommand(CommandSender sender, @Values("@teams") String teamName, int chestNumber, int backupNumber) {
        confirmOrRun(sender,"ultimateteams.admin.echest.rollback","Rollback Team Vault",teamName+" chest #"+chestNumber,"Current contents","Backup #"+backupNumber,"Overwrites the shared container contents",()->new TeamEnderChestRollbackSubCommand(plugin).rollbackChestAdmin(sender, teamName, chestNumber, backupNumber, false));
    }

    @Subcommand("echest forcerollback")
    @CommandCompletion("@teams <chest-number> <backup#> @nothing")
    @CommandPermission("ultimateteams.admin.echest.rollback")
    @Syntax("<team-name> <chest-number> <backup-number>")
    public void echestForceRollbackSubCommand(CommandSender sender, @Values("@teams") String teamName, int chestNumber, int backupNumber) {
        confirmOrRun(sender,"ultimateteams.admin.echest.rollback","Force rollback Team Vault",teamName+" chest #"+chestNumber,"Current contents","Backup #"+backupNumber,"Overwrites contents without notifying team members",()->new TeamEnderChestRollbackSubCommand(plugin).rollbackChestAdmin(sender, teamName, chestNumber, backupNumber, true));
    }

    @Subcommand("echest backupall")
    @CommandCompletion("@teams @nothing")
    @CommandPermission("ultimateteams.admin.echest.backup")
    @Syntax("<team-name>")
    public void echestAllBackupSubCommand(CommandSender sender, @Values("@teams") String teamName) {
        teamAdminEnderChestSubCommand.backupAllChests(sender, teamName);
    }

    @Subcommand("echest removerow")
    @CommandCompletion("@teams <chest-number> <rows> @nothing")
    @CommandPermission("ultimateteams.admin.echest.remove")
    @Syntax("<team-name> <chest-number> <rows-to-remove>")
    public void removeRowSubCommand(CommandSender sender, @Values("@teams") String teamName, int chestNumber, int rowsToRemove) {
        teamAdminEnderChestSubCommand.removeRows(sender, teamName, chestNumber, rowsToRemove);
    }

    @Subcommand("echest removechest")
    @CommandCompletion("@teams <chest-number> @nothing")
    @CommandPermission("ultimateteams.admin.echest.remove")
    @Syntax("<team-name> <chest-number>")
    public void removeChestSubCommand(CommandSender sender, @Values("@teams") String teamName, int chestNumber) {
        teamAdminEnderChestSubCommand.removeEnderChest(sender, teamName, chestNumber);
    }


    @Subcommand("echest migrate")
    @CommandCompletion("@nothing")
    @CommandPermission("ultimateteams.admin.echest.migrate")
    public void migrateChestSubCommand(CommandSender sender) {

        sender.sendMessage(MineDown.parse("Use [/ta echest migrate start](bold) to start the migrator. This will migrate all the enderchest to the new format"));
    }

    @Subcommand("echest migrate start")
    @CommandCompletion("@nothing")
    @CommandPermission("ultimateteams.admin.echest.migrate")
    public void migrateStartChestSubCommand(CommandSender sender) {

        new EchestsMigrator(plugin, sender);
    }

}

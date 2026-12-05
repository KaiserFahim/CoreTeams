package dev.xf3d3.ultimateteams.core.gui;

import de.themoep.minedown.adventure.MineDown;
import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.core.model.CoreModels.*;
import dev.xf3d3.ultimateteams.core.prestige.PrestigeService.RequirementCheck;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.utils.Utils;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.text.NumberFormat;
import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Config-backed progression and investigation inventories with click-time authorization checks. */
public final class CoreGuiService implements Listener {
    private final UltimateTeams plugin;private final NumberFormat money=NumberFormat.getCurrencyInstance(Locale.US);private final DateTimeFormatter time=DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());
    public CoreGuiService(UltimateTeams plugin){this.plugin=plugin;}

    public void openPrestige(Player player){Optional<Team> found=plugin.getTeamStorageUtil().findTeamByMember(player.getUniqueId());if(found.isEmpty()){msg(player,"no-team");return;}Team team=found.get();plugin.runAsync(task->{Progress p=plugin.getPrestigeService().progress(team);plugin.runSync(sync->{int eligible=plugin.getPrestigeService().eligibleMembers(team,p);plugin.runAsync(second->{RequirementCheck check=plugin.getPrestigeService().requirements(team,eligible);plugin.runSync(done->renderPrestige(player,team,check));});});});}
    private void renderPrestige(Player p,Team team,RequirementCheck check){int rows=plugin.getCoreConfig().guiInt("prestige-gui.rows",6);Inventory inv=Bukkit.createInventory(new Holder(View.PRESTIGE,team.getId(),0,List.of()),rows*9,MineDown.parse(plugin.getCoreConfig().guiTitle("prestige-gui.title","&8Team Prestige")));Progress progress=check.progress();var current=plugin.getCoreConfig().level(progress.prestige());inv.setItem(plugin.getCoreConfig().guiInt("prestige-gui.current.slot",11),item(plugin.getCoreConfig().guiMaterial("prestige-gui.current.material",Material.NETHER_STAR),"&bCurrent: "+current.badge()+" "+current.name(),"&7Prestige "+current.number(),"&7Members: "+plugin.getPrestigeService().memberLimit(progress),"&7Bank: "+money.format(progress.bankBalance())+" / "+money.format(plugin.getPrestigeService().bankCapacity(progress))));
        if(check.target()!=null){var next=check.target();inv.setItem(plugin.getCoreConfig().guiInt("prestige-gui.next.slot",15),item(plugin.getCoreConfig().guiMaterial("prestige-gui.next.material",Material.BEACON),"&eNext: "+next.badge()+" "+next.name(),"&7Cost: "+money.format(next.cost()),"&7Leader reward: "+next.reward().shardAmount()+" shards"));List<String> requirementLore=new ArrayList<>();requirementLore.add(check.met()?"&aAll requirements met":"&cMissing requirements");if(check.missing().isEmpty())requirementLore.add("&aReady to upgrade");else check.missing().forEach(v->requirementLore.add("&c• "+v));inv.setItem(plugin.getCoreConfig().guiInt("prestige-gui.requirements.slot",29),item(Material.WRITABLE_BOOK,"&fRequirements",requirementLore.toArray(String[]::new)));inv.setItem(plugin.getCoreConfig().guiInt("prestige-gui.rewards.slot",31),item(Material.CHEST,"&fRewards","&7Member limit: "+next.reward().memberLimit(),"&7Bank capacity: "+money.format(next.reward().bankCapacity()),"&7Warps: "+next.reward().warpLimit(),"&7Storage: "+plugin.getCoreConfig().storageTier(next.reward().storageTier()).name(),"&7Shards: "+next.reward().shardAmount()));inv.setItem(plugin.getCoreConfig().guiInt("prestige-gui.upgrade.slot",33),item(check.met()?Material.EMERALD_BLOCK:Material.BARRIER,check.met()?"&aUpgrade Team":"&cLocked","&7Click to review and confirm"));}else inv.setItem(15,item(Material.DRAGON_EGG,"&dMaximum Prestige","&7Your team has reached the top."));p.openInventory(inv);}

    private void openConfirm(Player p,Team team){plugin.runAsync(task->{Progress progress=plugin.getPrestigeService().progress(team);var next=plugin.getCoreConfig().level(progress.prestige()+1);plugin.runSync(sync->{Inventory inv=Bukkit.createInventory(new Holder(View.PRESTIGE_CONFIRM,team.getId(),0,List.of()),27,MineDown.parse("&8Confirm Prestige Upgrade"));inv.setItem(11,item(Material.LIME_CONCRETE,"&aCONFIRM","&7Team: "+team.getName(),"&7"+progress.prestige()+" → "+next.number(),"&7Cost: "+money.format(next.cost()),"&7After: "+money.format(progress.bankBalance().subtract(next.cost())),"&7Shard recipient: "+Bukkit.getOfflinePlayer(team.getOwner()).getName()));inv.setItem(15,item(Material.RED_CONCRETE,"&cCANCEL","&7No money will be deducted."));p.openInventory(inv);});});}

    public void openAdminHome(Player p){if(!p.hasPermission("ultimateteams.admin.audit")){p.sendMessage(MineDown.parse("&cNo permission."));return;}int rows=plugin.getCoreConfig().guiInt("admin-gui.rows",6);Inventory inv=Bukkit.createInventory(new Holder(View.ADMIN_HOME,0,0,List.of()),rows*9,MineDown.parse(plugin.getCoreConfig().guiTitle("admin-gui.title","&8CoreTeams Investigation")));String[] keys={"global","teams","players","finance","prestige","membership","storage","objectives","rewards","alerts","failed","admin"};String[] names={"Global Activity","Teams","Players","Finance","Prestige","Membership","Storage","Points / Objectives","Reward Jobs","Alerts / Suspicious","Failed Actions","Admin Actions"};Material[] icons={Material.CLOCK,Material.SHIELD,Material.PLAYER_HEAD,Material.GOLD_INGOT,Material.NETHER_STAR,Material.NAME_TAG,Material.ENDER_CHEST,Material.EXPERIENCE_BOTTLE,Material.COMMAND_BLOCK,Material.REDSTONE_TORCH,Material.BARRIER,Material.WRITABLE_BOOK};for(int i=0;i<names.length;i++){String base="admin-gui.home."+keys[i];int slot=plugin.getCoreConfig().guiInt(base+".slot",10+i+(i/7)*2);inv.setItem(slot,item(plugin.getCoreConfig().guiMaterial(base+".material",icons[i]),plugin.getCoreConfig().guiTitle(base+".name","&b"+names[i]),plugin.getCoreConfig().guiTitle(base+".lore","&7Click to investigate")));}p.openInventory(inv);}
    public void openAudit(Player player,AuditFilter filter,int page){
        if(!player.hasPermission("ultimateteams.admin.audit"))return;int pageSize=plugin.getCoreConfig().auditPageSize();
        AuditFilter paged=new AuditFilter(filter.teamId(),filter.playerUuid(),filter.category(),filter.severity(),filter.outcome(),filter.action(),filter.since(),pageSize,page*pageSize);
        plugin.runAsync(task->{List<AuditEvent> events=plugin.getAuditService().query(paged);plugin.runSync(sync->{
            String title=plugin.getCoreConfig().guiTitle("audit-list.title","&8Audit Log • Page %page%").replace("%page%",String.valueOf(page+1));
            Inventory inv=Bukkit.createInventory(new Holder(View.AUDIT_LIST,filter.teamId()==null?0:filter.teamId(),page,events,filter),54,MineDown.parse(title));
            for(int i=0;i<events.size()&&i<pageSize;i++){AuditEvent e=events.get(i);Material fallback=switch(e.category()){case BANK->Material.GOLD_INGOT;case PRESTIGE->Material.NETHER_STAR;case MEMBER->Material.PLAYER_HEAD;case STORAGE->Material.ENDER_CHEST;case POINTS,OBJECTIVE->Material.EXPERIENCE_BOTTLE;case ADMIN->Material.COMMAND_BLOCK;case SYSTEM->Material.COMPARATOR;default->Material.PAPER;};Material icon=plugin.getCoreConfig().guiMaterial("audit-list.category-materials."+e.category().name().toLowerCase(Locale.ROOT),fallback);inv.setItem(i,item(icon,"&f"+e.action(),"&7"+time.format(Instant.ofEpochMilli(e.createdAt())),"&7"+e.severity()+" • "+e.outcome(),"&7Actor: "+Objects.toString(e.actorName(),"System"),"&7Team: "+Objects.toString(e.teamName(),"—"),"&8Click for event details"));}
            nav(inv,page,events.size()==pageSize);player.openInventory(inv);
        });});
    }
    private void openEvent(Player p,AuditEvent e){Inventory inv=Bukkit.createInventory(new Holder(View.EVENT_DETAIL,e.teamId()==null?0:e.teamId(),0,List.of(e)),54,MineDown.parse("&8Audit Event"));inv.setItem(22,item(Material.BOOK,"&b"+e.action(),"&7ID: "+e.id(),"&7Time: "+time.format(Instant.ofEpochMilli(e.createdAt())),"&7Category: "+e.category(),"&7Severity: "+e.severity(),"&7Outcome: "+e.outcome(),"&7Actor: "+Objects.toString(e.actorName(),"System"),"&7Team: "+Objects.toString(e.teamName(),"—"),"&7Target: "+Objects.toString(e.targetName(),"—"),"&7Amount: "+(e.amount()==null?"—":money.format(e.amount())),"&7Before: "+shorten(e.beforeJson()),"&7After: "+shorten(e.afterJson()),"&7Metadata: "+shorten(e.metadataJson()),"&7Correlation: "+Objects.toString(e.correlationId(),"—"),"&cError: "+Objects.toString(e.errorMessage(),"—")));if(e.teamId()!=null)inv.setItem(30,item(Material.SHIELD,"&bView Team"));if(e.targetUuid()!=null||e.actorUuid()!=null)inv.setItem(32,item(Material.PLAYER_HEAD,"&bView Player"));inv.setItem(40,item(Material.COMPASS,"&bRelated Events","&7Same team, category, and action"));inv.setItem(navSlot("back",49),item(plugin.getCoreConfig().guiMaterial("navigation.back.material",Material.BARRIER),plugin.getCoreConfig().guiTitle("navigation.back.name","&cBack")));p.openInventory(inv);}
    public void openTeamInspection(Player player,Team team){
        if(!player.hasPermission("ultimateteams.admin.audit.team"))return;
        Progress progress=plugin.getPrestigeService().progress(team);
        int eligible=plugin.getPrestigeService().eligibleMembers(team,progress);
        String ownerName=Objects.toString(Bukkit.getOfflinePlayer(team.getOwner()).getName(),team.getOwner().toString());
        plugin.runAsync(task->{
            TeamSummary summary=loadTeamSummary(team.getId());
            plugin.runSync(sync->{
                Inventory inv=Bukkit.createInventory(new Holder(View.TEAM_INSPECT,team.getId(),0,List.of()),54,MineDown.parse(plugin.getCoreConfig().guiTitle("team-inspection.title","&8Inspect • %team%").replace("%team%",team.getName())));
                var level=plugin.getCoreConfig().level(progress.prestige());
                inv.setItem(4,item(Material.SHIELD,"&b"+team.getName(),
                        "&7Immutable ID: "+team.getId(),"&7Owner: "+ownerName,
                        "&7Created: "+time.format(Instant.ofEpochMilli(progress.createdAt())),
                        "&7Prestige: "+level.badge()+" "+level.name(),
                        "&7Members: "+team.getMembers().size()+" / "+plugin.getPrestigeService().memberLimit(progress)+" (&f"+eligible+" eligible&7)",
                        "&7Bank: "+money.format(progress.bankBalance())+" / "+money.format(plugin.getPrestigeService().bankCapacity(progress)),
                        "&7Deposited / withdrawn: "+money.format(summary.deposited())+" / "+money.format(summary.withdrawn()),
                        "&7Prestige spend: "+money.format(summary.prestigeSpend()),
                        "&7Lifetime / season points: "+progress.lifetimePoints()+" / "+progress.seasonPoints(),
                        "&7Objectives / major: "+summary.objectives()+" / "+summary.major(),
                        "&7Storage: "+plugin.getCoreConfig().storageTier(plugin.getPrestigeService().storageTier(progress)).name()+" • Warps: "+plugin.getPrestigeService().warpLimit(progress),
                        "&7Open alerts: "+summary.alerts()+" • Recent events: "+summary.recentEvents()));
                String[] keys={"members","finance","prestige","storage","objectives","rewards","audit","alerts","admin"};String[] labels={"Members","Finance","Prestige History","Storage Activity","Points / Objectives","Rewards","Full Audit Log","Alerts","Admin Tools"};
                Material[] mats={Material.PLAYER_HEAD,Material.GOLD_INGOT,Material.NETHER_STAR,Material.ENDER_CHEST,Material.EXPERIENCE_BOTTLE,Material.COMMAND_BLOCK,Material.BOOK,Material.REDSTONE_TORCH,Material.ANVIL};
                for(int i=0;i<labels.length;i++){String base="team-inspection.buttons."+keys[i];inv.setItem(plugin.getCoreConfig().guiInt(base+".slot",19+i),item(plugin.getCoreConfig().guiMaterial(base+".material",mats[i]),plugin.getCoreConfig().guiTitle(base+".name","&e"+labels[i]),plugin.getCoreConfig().guiTitle(base+".lore","&7Click to investigate")));}
                player.openInventory(inv);
            });
        });
    }
    public void openObjectives(Player p,Team team){Inventory inv=Bukkit.createInventory(new Holder(View.OBJECTIVES,team.getId(),0,List.of()),54,MineDown.parse("&8Team Objectives"));int slot=0;for(var objective:plugin.getCoreConfig().objectives().values())inv.setItem(slot++,item(objective.material(),"&b"+objective.displayName(),"&7ID: "+objective.id(),"&7Type: "+objective.type(),"&7Target: "+objective.target(),"&7Reward: "+objective.points()+" points",objective.repeatable()?"&eRepeatable • limit "+objective.repeatLimitPerSeason():"&7One time"));p.openInventory(inv);}
    public void openLeaderboard(Player p,boolean season){plugin.runAsync(task->{plugin.getLeaderboardService().refresh();List<LeaderboardEntry> rows=season?plugin.getLeaderboardService().season():plugin.getLeaderboardService().prestige();plugin.runSync(sync->{Inventory inv=Bukkit.createInventory(new Holder(View.LEADERBOARD,0,0,List.of()),54,MineDown.parse(season?"&8Season Rankings":"&8Prestige Rankings"));for(int i=0;i<Math.min(45,rows.size());i++){LeaderboardEntry e=rows.get(i);inv.setItem(i,item(Material.SHIELD,"&e#"+e.rank()+" &f"+e.teamName(),"&7Prestige: "+e.prestige(),"&7Lifetime: "+e.lifetimePoints(),"&7Season: "+e.seasonPoints()));}p.openInventory(inv);});});}

    public void openTeamMembers(Player player,Team team){
        if(!player.hasPermission("ultimateteams.admin.audit.team"))return;
        List<UUID> ids=new ArrayList<>(team.getMembers().keySet());
        Inventory inv=Bukkit.createInventory(new Holder(View.TEAM_MEMBERS,team.getId(),0,List.of(),AuditFilter.newest(45,0),ids,null),54,MineDown.parse(plugin.getCoreConfig().guiTitle("team-members.title","&8Members • %team%").replace("%team%",team.getName())));
        for(int slot=0;slot<ids.size()&&slot<45;slot++){
            UUID id=ids.get(slot);OfflinePlayer member=Bukkit.getOfflinePlayer(id);int weight=team.getMembers().getOrDefault(id,1);
            long totalHours=member.getStatistic(org.bukkit.Statistic.PLAY_ONE_MINUTE)/20/60/60;
            boolean eligible=id.equals(team.getOwner())&&plugin.getCoreConfig().ownerAlwaysEligible()||!member.isBanned()
                    &&plugin.getEligibilityService().tenureHours(team.getId(),id)>=plugin.getCoreConfig().minimumTenureHours()
                    &&totalHours>=plugin.getCoreConfig().minimumTotalPlaytimeHours()
                    &&plugin.getEligibilityService().recentHours(id)>=plugin.getCoreConfig().minimumRecentPlaytimeHours();
            inv.setItem(slot,item(Material.PLAYER_HEAD,"&b"+Objects.toString(member.getName(),id.toString()),"&7UUID: "+id,"&7Role: "+role(weight),
                    "&7Tenure: "+plugin.getEligibilityService().tenureHours(team.getId(),id)+"h","&7Recent playtime: "+plugin.getEligibilityService().recentHours(id)+"h",
                    eligible?"&aPrestige eligible":"&cNot Prestige eligible","&8Click to inspect player"));
        }
        inv.setItem(navSlot("back",49),item(plugin.getCoreConfig().guiMaterial("navigation.back.material",Material.BARRIER),plugin.getCoreConfig().guiTitle("navigation.back.name","&cBack")));player.openInventory(inv);
    }

    public void openPlayerInspection(Player player,OfflinePlayer target){
        if(!player.hasPermission("ultimateteams.admin.audit.player"))return;
        Optional<Team> current=plugin.getTeamStorageUtil().findTeamByMember(target.getUniqueId());
        int teamId=current.map(Team::getId).orElse(0);String teamName=current.map(Team::getName).orElse("—");
        String role=current.map(t->role(t.getMembers().getOrDefault(target.getUniqueId(),1))).orElse("—");
        long tenure=current.map(t->plugin.getEligibilityService().tenureHours(t.getId(),target.getUniqueId())).orElse(0L);
        long recent=plugin.getEligibilityService().recentHours(target.getUniqueId());
        plugin.runAsync(task->{
            PlayerSummary summary=loadPlayerSummary(target.getUniqueId());
            plugin.runSync(sync->{
                Inventory inv=Bukkit.createInventory(new Holder(View.PLAYER_INSPECT,teamId,0,List.of(),AuditFilter.newest(45,0),List.of(),target.getUniqueId()),54,MineDown.parse(plugin.getCoreConfig().guiTitle("player-inspection.title","&8Player • %player%").replace("%player%",Objects.toString(target.getName(),target.getUniqueId().toString()))));
                inv.setItem(4,item(Material.PLAYER_HEAD,"&b"+Objects.toString(target.getName(),target.getUniqueId().toString()),"&7UUID: "+target.getUniqueId(),"&7Current team: "+teamName,
                        "&7Role: "+role,"&7Team tenure: "+tenure+"h","&7Recent playtime: "+recent+"h","&7Deposited: "+money.format(summary.deposited()),
                        "&7Withdrawn: "+money.format(summary.withdrawn()),"&7Membership events: "+summary.membershipEvents(),"&7Audit events: "+summary.auditEvents()));
                inv.setItem(29,item(Material.BOOK,"&eFull Player Activity","&7Actor and target events"));
                if(teamId!=0)inv.setItem(31,item(Material.SHIELD,"&eCurrent Team","&7Open team investigation"));
                inv.setItem(33,item(Material.REDSTONE_TORCH,"&eSuspicious Activity","&7Warnings and failed actions"));
                inv.setItem(navSlot("back",49),item(plugin.getCoreConfig().guiMaterial("navigation.back.material",Material.BARRIER),plugin.getCoreConfig().guiTitle("navigation.back.name","&cBack")));player.openInventory(inv);
            });
        });
    }

    public void openFinance(Player player,int teamId,int page){
        if(!player.hasPermission("ultimateteams.admin.audit.finance"))return;
        plugin.runAsync(task->{FinancePage data=loadFinance(teamId,page);plugin.runSync(sync->{
            String name=plugin.getTeamStorageUtil().findTeam(teamId).map(Team::getName).orElse("#"+teamId);
            Inventory inv=Bukkit.createInventory(new Holder(View.FINANCE,teamId,page,List.of()),54,MineDown.parse(plugin.getCoreConfig().guiTitle("finance.title","&8Finance • %team%").replace("%team%",name)));
            inv.setItem(4,item(Material.GOLD_BLOCK,"&6Financial Summary","&7Deposits: "+money.format(data.deposited()),"&7Withdrawals: "+money.format(data.withdrawn()),
                    "&7Prestige spend: "+money.format(data.prestige()),"&7Admin credits / debits: "+money.format(data.adminCredits())+" / "+money.format(data.adminDebits()),
                    "&7Largest deposit / withdrawal: "+money.format(data.largestDeposit())+" / "+money.format(data.largestWithdrawal())));
            Material rowMaterial=plugin.getCoreConfig().guiMaterial("finance.row-material",Material.GOLD_INGOT);for(int i=0;i<data.rows().size()&&i<36;i++){TextRow row=data.rows().get(i);inv.setItem(9+i,item(rowMaterial,row.title(),row.lore().toArray(String[]::new)));}
            nav(inv,page,data.rows().size()==36);player.openInventory(inv);
        });});
    }

    public void openPrestigeHistory(Player player,int teamId,int page){openSqlRows(player,View.PRESTIGE_HISTORY,teamId,page,plugin.getCoreConfig().guiTitle("prestige-history.title","&8Prestige History"),plugin.getCoreConfig().guiMaterial("prestige-history.material",Material.NETHER_STAR),
            "SELECT from_level,to_level,cost,leader_name,requirements_json,rewards_json,actor_type,created_at,correlation_id FROM coreteams_prestige_history WHERE team_id=? ORDER BY created_at DESC LIMIT 45 OFFSET ?",
            r->new TextRow("&bP"+r.getInt(1)+" → P"+r.getInt(2),List.of("&7Time: "+time.format(Instant.ofEpochMilli(r.getLong(8))),"&7Cost: "+money.format(r.getBigDecimal(3)),"&7Leader: "+r.getString(4),"&7Actor: "+r.getString(7),"&7Requirements: "+shorten(r.getString(5)),"&7Rewards: "+shorten(r.getString(6)),"&7Correlation: "+r.getString(9))));}

    public void openStorageActivity(Player player,int teamId,int page){openSqlRows(player,View.STORAGE_ACTIVITY,teamId,page,plugin.getCoreConfig().guiTitle("storage-activity.title","&8Storage Activity"),plugin.getCoreConfig().guiMaterial("storage-activity.material",Material.ENDER_CHEST),
            "SELECT player_name,container_id,opened_at,closed_at,changed_slots,summary_json,id FROM coreteams_storage_sessions WHERE team_id=? ORDER BY opened_at DESC LIMIT 45 OFFSET ?",
            r->new TextRow("&d"+r.getString(1)+" • Container "+r.getInt(2),List.of("&7Opened: "+time.format(Instant.ofEpochMilli(r.getLong(3))),"&7Duration: "+duration(r.getLong(3),r.getLong(4)),"&7Changed slots: "+r.getInt(5),"&7Diff: "+shorten(r.getString(6)),"&7Session: "+r.getString(7))));}

    public void openRewards(Player player,int teamId,int page){
        if(!player.hasPermission("ultimateteams.admin.audit.rewards"))return;
        plugin.runAsync(task->{List<TextRow> rows=new ArrayList<>();List<String> ids=new ArrayList<>();String where=teamId==0?"":" WHERE team_id=?";try(var c=plugin.getCoreRepository().connection();var s=c.prepareStatement("SELECT id,team_id,prestige_level,reward_key,recipient_name,resolved_command,status,attempted_at,error_message FROM coreteams_reward_jobs"+where+" ORDER BY created_at DESC LIMIT 45 OFFSET ?")){int index=1;if(teamId!=0)s.setInt(index++,teamId);s.setInt(index,page*45);try(var r=s.executeQuery()){while(r.next()){ids.add(r.getString(1));rows.add(new TextRow("&e"+r.getString(7)+" • "+r.getString(4),List.of("&7Job: "+r.getString(1),"&7Team ID: "+r.getInt(2)+" • Prestige: P"+r.getInt(3),"&7Recipient: "+r.getString(5),"&7Command: "+shorten(r.getString(6)),"&7Attempt: "+formatNullableTime(r,8),"&cError: "+Objects.toString(r.getString(9),"—"),"&8Click for reward actions")));}}}catch(Exception ex){plugin.getLogger().warning("Reward investigation query failed: "+ex.getMessage());}
            plugin.runSync(sync->{Inventory inv=Bukkit.createInventory(new Holder(View.REWARDS,teamId,page,List.of(),AuditFilter.newest(45,0),List.of(),null,List.copyOf(ids),null),54,MineDown.parse(plugin.getCoreConfig().guiTitle("reward-jobs.title","&8Reward Jobs")+" • Page "+(page+1)));Material material=plugin.getCoreConfig().guiMaterial("reward-jobs.material",Material.COMMAND_BLOCK);for(int i=0;i<rows.size();i++){TextRow row=rows.get(i);inv.setItem(i,item(material,row.title(),row.lore().toArray(String[]::new)));}nav(inv,page,rows.size()==45);player.openInventory(inv);});
        });
    }

    private void openRewardDetail(Player player,String jobId,int returnTeam,int returnPage){
        if(!player.hasPermission("ultimateteams.admin.audit.rewards"))return;
        plugin.runAsync(task->{RewardDetail detail=null;try(var c=plugin.getCoreRepository().connection();var s=c.prepareStatement("SELECT id,team_id,prestige_level,reward_key,recipient_uuid,recipient_name,resolved_command,status,created_at,attempted_at,completed_at,error_message FROM coreteams_reward_jobs WHERE id=?")){s.setString(1,jobId);try(var r=s.executeQuery()){if(r.next())detail=new RewardDetail(r.getString(1),r.getInt(2),r.getInt(3),r.getString(4),r.getString(5),r.getString(6),r.getString(7),r.getString(8),r.getLong(9),nullableLong(r,10),nullableLong(r,11),r.getString(12));}}catch(Exception ex){plugin.getLogger().warning("Reward detail query failed: "+ex.getMessage());}RewardDetail found=detail;plugin.runSync(sync->{if(found==null){player.sendMessage(MineDown.parse("&cReward job no longer exists."));return;}Inventory inv=Bukkit.createInventory(new Holder(View.REWARD_DETAIL,returnTeam,returnPage,List.of(),AuditFilter.newest(45,0),List.of(),null,List.of(),jobId),54,MineDown.parse(plugin.getCoreConfig().guiTitle("reward-jobs.detail-title","&8Reward Job")));inv.setItem(22,item(Material.COMMAND_BLOCK,"&e"+found.status()+" • "+found.key(),"&7Job: "+found.id(),"&7Team ID: "+found.teamId()+" • Prestige P"+found.prestige(),"&7Recipient: "+found.recipientName()+" ("+found.recipientUuid()+")","&7Created: "+time.format(Instant.ofEpochMilli(found.createdAt())),"&7Attempted: "+formatTime(found.attemptedAt()),"&7Completed: "+formatTime(found.completedAt()),"&7Command: "+shorten(found.command()),"&cError: "+Objects.toString(found.error(),"—")));inv.setItem(plugin.getCoreConfig().guiInt("reward-jobs.retry.slot",30),item(plugin.getCoreConfig().guiMaterial("reward-jobs.retry.material",Material.REPEATER),plugin.getCoreConfig().guiTitle("reward-jobs.retry.name","&eRetry Reward"),"&cExecutes the captured external command"));inv.setItem(plugin.getCoreConfig().guiInt("reward-jobs.resolve.slot",32),item(plugin.getCoreConfig().guiMaterial("reward-jobs.resolve.material",Material.LIME_DYE),plugin.getCoreConfig().guiTitle("reward-jobs.resolve.name","&aMark Manually Resolved"),"&cNo command is dispatched"));nav(inv,0,false);player.openInventory(inv);});});
    }

    public void openAlerts(Player player,int teamId,int page){
        if(!player.hasPermission("ultimateteams.admin.audit.alerts"))return;
        String where=teamId==0?"":" WHERE team_id=?";
        openRows(player,View.ALERTS,teamId,page,plugin.getCoreConfig().guiTitle("alerts.title","&8Alerts / Suspicious"),plugin.getCoreConfig().guiMaterial("alerts.material",Material.REDSTONE_TORCH),"SELECT id,created_at,severity,team_id,player_uuid,alert_type,message,resolved_at FROM coreteams_alerts"+where+" ORDER BY created_at DESC LIMIT 45 OFFSET ?",teamId!=0,
                r->new TextRow("&c"+r.getString(3)+" • "+r.getString(6),List.of("&7Time: "+time.format(Instant.ofEpochMilli(r.getLong(2))),"&7Team: "+r.getInt(4),"&7Player: "+Objects.toString(r.getString(5),"—"),"&7"+shorten(r.getString(7)),"&7Resolved: "+(r.getObject(8)==null?"No":"Yes"),"&7Alert: "+r.getString(1))));
    }

    private void openSqlRows(Player player,View view,int teamId,int page,String title,Material material,String sql,RowMapper mapper){
        if(!player.hasPermission("ultimateteams.admin.audit.team"))return;
        openRows(player,view,teamId,page,title,material,sql,true,mapper);
    }

    private void openRows(Player player,View view,int teamId,int page,String title,Material material,String sql,boolean bindTeam,RowMapper mapper){
        plugin.runAsync(task->{List<TextRow> rows=new ArrayList<>();try(var c=plugin.getCoreRepository().connection();PreparedStatement s=c.prepareStatement(sql)){int index=1;if(bindTeam)s.setInt(index++,teamId);s.setInt(index,page*45);try(ResultSet r=s.executeQuery()){while(r.next())rows.add(mapper.map(r));}}catch(Exception ex){plugin.getLogger().warning("Investigation query failed: "+ex.getMessage());}
            plugin.runSync(sync->{Inventory inv=Bukkit.createInventory(new Holder(view,teamId,page,List.of()),54,MineDown.parse(title+" • Page "+(page+1)));for(int i=0;i<rows.size();i++){TextRow row=rows.get(i);inv.setItem(i,item(material,row.title(),row.lore().toArray(String[]::new)));}nav(inv,page,rows.size()==45);player.openInventory(inv);});});
    }

    private TeamSummary loadTeamSummary(int teamId){
        BigDecimal deposited=BigDecimal.ZERO,withdrawn=BigDecimal.ZERO,prestige=BigDecimal.ZERO;int objectives=0,major=0,alerts=0,recent=0;
        try(var c=plugin.getCoreRepository().connection()){
            try(var s=c.prepareStatement("SELECT COALESCE(SUM(CASE WHEN transaction_type='DEPOSIT' THEN amount ELSE 0 END),0),COALESCE(SUM(CASE WHEN transaction_type='WITHDRAW' THEN amount ELSE 0 END),0),COALESCE(SUM(CASE WHEN transaction_type='PRESTIGE_PAYMENT' THEN amount ELSE 0 END),0) FROM coreteams_bank_ledger WHERE team_id=?")){s.setInt(1,teamId);try(var r=s.executeQuery()){if(r.next()){deposited=r.getBigDecimal(1);withdrawn=r.getBigDecimal(2);prestige=r.getBigDecimal(3);}}}
            try(var s=c.prepareStatement("SELECT objective_id,completed_count FROM coreteams_objectives WHERE team_id=?")){s.setInt(1,teamId);try(var r=s.executeQuery()){while(r.next()){int count=r.getInt(2);objectives+=count;var def=plugin.getCoreConfig().objectives().get(r.getString(1));if(def!=null&&def.major())major+=count;}}}
            try(var s=c.prepareStatement("SELECT COUNT(*) FROM coreteams_alerts WHERE team_id=? AND resolved_at IS NULL")){s.setInt(1,teamId);try(var r=s.executeQuery()){if(r.next())alerts=r.getInt(1);}}
            try(var s=c.prepareStatement("SELECT COUNT(*) FROM coreteams_audit WHERE team_id=? AND created_at>=?")){s.setInt(1,teamId);s.setLong(2,System.currentTimeMillis()-7*86_400_000L);try(var r=s.executeQuery()){if(r.next())recent=r.getInt(1);}}
        }catch(SQLException ex){plugin.getLogger().warning("Could not load team investigation summary: "+ex.getMessage());}
        return new TeamSummary(nvl(deposited),nvl(withdrawn),nvl(prestige),objectives,major,alerts,recent);
    }

    private PlayerSummary loadPlayerSummary(UUID player){
        BigDecimal deposited=BigDecimal.ZERO,withdrawn=BigDecimal.ZERO;int history=0,audits=0;
        try(var c=plugin.getCoreRepository().connection()){
            try(var s=c.prepareStatement("SELECT COALESCE(SUM(CASE WHEN transaction_type='DEPOSIT' THEN amount ELSE 0 END),0),COALESCE(SUM(CASE WHEN transaction_type='WITHDRAW' THEN amount ELSE 0 END),0) FROM coreteams_bank_ledger WHERE actor_uuid=?")){s.setString(1,player.toString());try(var r=s.executeQuery()){if(r.next()){deposited=r.getBigDecimal(1);withdrawn=r.getBigDecimal(2);}}}
            try(var s=c.prepareStatement("SELECT COUNT(*) FROM coreteams_member_history WHERE player_uuid=?")){s.setString(1,player.toString());try(var r=s.executeQuery()){if(r.next())history=r.getInt(1);}}
            try(var s=c.prepareStatement("SELECT COUNT(*) FROM coreteams_audit WHERE actor_uuid=? OR target_uuid=?")){s.setString(1,player.toString());s.setString(2,player.toString());try(var r=s.executeQuery()){if(r.next())audits=r.getInt(1);}}
        }catch(SQLException ex){plugin.getLogger().warning("Could not load player investigation summary: "+ex.getMessage());}
        return new PlayerSummary(nvl(deposited),nvl(withdrawn),history,audits);
    }

    private FinancePage loadFinance(int teamId,int page){
        BigDecimal deposits=BigDecimal.ZERO,withdrawals=BigDecimal.ZERO,prestige=BigDecimal.ZERO,credits=BigDecimal.ZERO,debits=BigDecimal.ZERO,maxDeposit=BigDecimal.ZERO,maxWithdraw=BigDecimal.ZERO;List<TextRow> rows=new ArrayList<>();NumberFormat formatter=NumberFormat.getCurrencyInstance(Locale.US);
        try(var c=plugin.getCoreRepository().connection()){
            String sums="SELECT COALESCE(SUM(CASE WHEN transaction_type='DEPOSIT' THEN amount ELSE 0 END),0),COALESCE(SUM(CASE WHEN transaction_type='WITHDRAW' THEN amount ELSE 0 END),0),COALESCE(SUM(CASE WHEN transaction_type='PRESTIGE_PAYMENT' THEN amount ELSE 0 END),0),COALESCE(SUM(CASE WHEN transaction_type='ADMIN_CREDIT' THEN amount ELSE 0 END),0),COALESCE(SUM(CASE WHEN transaction_type='ADMIN_DEBIT' THEN amount ELSE 0 END),0),COALESCE(MAX(CASE WHEN transaction_type='DEPOSIT' THEN amount ELSE 0 END),0),COALESCE(MAX(CASE WHEN transaction_type='WITHDRAW' THEN amount ELSE 0 END),0) FROM coreteams_bank_ledger WHERE team_id=?";
            try(var s=c.prepareStatement(sums)){s.setInt(1,teamId);try(var r=s.executeQuery()){if(r.next()){deposits=r.getBigDecimal(1);withdrawals=r.getBigDecimal(2);prestige=r.getBigDecimal(3);credits=r.getBigDecimal(4);debits=r.getBigDecimal(5);maxDeposit=r.getBigDecimal(6);maxWithdraw=r.getBigDecimal(7);}}}
            try(var s=c.prepareStatement("SELECT transaction_type,actor_name,amount,balance_before,balance_after,reason,created_at,correlation_id FROM coreteams_bank_ledger WHERE team_id=? ORDER BY created_at DESC LIMIT 36 OFFSET ?")){
                s.setInt(1,teamId);s.setInt(2,page*36);
                try(var r=s.executeQuery()){
                    while(r.next())rows.add(new TextRow("&e"+r.getString(1)+" "+formatter.format(r.getBigDecimal(3)),List.of(
                            "&7Time: "+time.format(Instant.ofEpochMilli(r.getLong(7))),
                            "&7Actor: "+Objects.toString(r.getString(2),"System"),
                            "&7Balance: "+formatter.format(r.getBigDecimal(4))+" → "+formatter.format(r.getBigDecimal(5)),
                            "&7Reason: "+Objects.toString(r.getString(6),"—"),
                            "&7Correlation: "+r.getString(8))));
                }
            }
        }catch(SQLException ex){plugin.getLogger().warning("Could not load finance view: "+ex.getMessage());}
        return new FinancePage(nvl(deposits),nvl(withdrawals),nvl(prestige),nvl(credits),nvl(debits),nvl(maxDeposit),nvl(maxWithdraw),List.copyOf(rows));
    }

    private void nav(Inventory inv,int page,boolean hasNext){if(page>0)inv.setItem(navSlot("previous",45),item(plugin.getCoreConfig().guiMaterial("navigation.previous.material",Material.ARROW),plugin.getCoreConfig().guiTitle("navigation.previous.name","&ePrevious")));inv.setItem(navSlot("back",49),item(plugin.getCoreConfig().guiMaterial("navigation.back.material",Material.BARRIER),plugin.getCoreConfig().guiTitle("navigation.back.name","&cBack")));if(hasNext)inv.setItem(navSlot("next",53),item(plugin.getCoreConfig().guiMaterial("navigation.next.material",Material.ARROW),plugin.getCoreConfig().guiTitle("navigation.next.name","&eNext")));}
    private static BigDecimal nvl(BigDecimal value){return value==null?BigDecimal.ZERO:value;}
    private static String role(int weight){return switch(weight){case 3->"Leader";case 2->"Manager";default->"Member";};}
    private static String shorten(String value){if(value==null||value.isBlank())return "—";return value.length()>120?value.substring(0,117)+"...":value;}
    private static String duration(long opened,long closed){if(closed<=0)return "Open/unclean close";return Math.max(0,(closed-opened)/1000)+"s";}
    private String formatNullableTime(ResultSet r,int column)throws SQLException{long value=r.getLong(column);return r.wasNull()?"—":time.format(Instant.ofEpochMilli(value));}
    private static Long nullableLong(ResultSet result,int column)throws SQLException{long value=result.getLong(column);return result.wasNull()?null:value;}
    private String formatTime(Long value){return value==null?"—":time.format(Instant.ofEpochMilli(value));}

    @EventHandler
    public void click(InventoryClickEvent event){
        if(!(event.getWhoClicked() instanceof Player player)||!(event.getInventory().getHolder() instanceof Holder holder))return;
        event.setCancelled(true);int slot=event.getRawSlot();if(slot<0||slot>=event.getInventory().getSize())return;
        switch(holder.view){
            case PRESTIGE->{if(slot==plugin.getCoreConfig().guiInt("prestige-gui.upgrade.slot",33))plugin.getTeamStorageUtil().findTeam(holder.teamId).ifPresent(team->{if(team.getOwner().equals(player.getUniqueId()))openConfirm(player,team);else msg(player,"not-leader");});}
            case PRESTIGE_CONFIRM->{
                if(slot==15)player.closeInventory();
                else if(slot==11)plugin.getTeamStorageUtil().findTeam(holder.teamId).ifPresent(team->{player.closeInventory();plugin.runAsync(task->{Progress progress=plugin.getPrestigeService().progress(team);plugin.runSync(sync->{int eligible=plugin.getPrestigeService().eligibleMembers(team,progress);plugin.getPrestigeService().upgrade(team,player,eligible,result->{if(result.success()){plugin.getStorageAuditService().applyTier(team);plugin.getLeaderboardService().invalidate();player.sendMessage(MineDown.parse(plugin.getCoreConfig().prefix()+plugin.getCoreConfig().message("prestige-success").replace("%name%",plugin.getCoreConfig().level(result.toLevel()).name()).replace("%badge%",plugin.getCoreConfig().level(result.toLevel()).badge()).replace("%cost%",String.valueOf(plugin.getCoreConfig().level(result.toLevel()).cost()))));}else player.sendMessage(MineDown.parse("&cPrestige failed: "+result.code()+" "+String.join(", ",result.missing())));});});});});
            }
            case ADMIN_HOME->{
                String key=adminHomeKey(slot);if(key==null)break;
                if(key.equals("rewards")){openRewards(player,0,0);break;}if(key.equals("alerts")){openAlerts(player,0,0);break;}
                Category category=switch(key){case "teams"->Category.TEAM;case "players","membership"->Category.MEMBER;case "finance"->Category.BANK;case "prestige"->Category.PRESTIGE;case "storage"->Category.STORAGE;case "objectives"->Category.OBJECTIVE;case "admin"->Category.ADMIN;default->null;};
                Outcome outcome=key.equals("failed")?Outcome.FAILED:null;openAudit(player,new AuditFilter(null,null,category,null,outcome,null,0,45,0),0);
            }
            case AUDIT_LIST->{if(slot<plugin.getCoreConfig().auditPageSize()&&slot<holder.events.size())openEvent(player,holder.events.get(slot));else if(isNav(slot,"previous",45)&&holder.page>0)openAudit(player,holder.filter,holder.page-1);else if(isNav(slot,"next",53))openAudit(player,holder.filter,holder.page+1);else if(isNav(slot,"back",49))openAdminHome(player);}
            case EVENT_DETAIL->{
                if(holder.events.isEmpty())break;AuditEvent selected=holder.events.getFirst();
                if(slot==30&&selected.teamId()!=null)plugin.getTeamStorageUtil().findTeam(selected.teamId()).ifPresent(team->openTeamInspection(player,team));
                else if(slot==32){UUID id=selected.targetUuid()!=null?selected.targetUuid():selected.actorUuid();if(id!=null)openPlayerInspection(player,Bukkit.getOfflinePlayer(id));}
                else if(slot==40)openAudit(player,new AuditFilter(selected.teamId(),null,selected.category(),null,null,selected.action(),0,45,0),0);
                else if(isNav(slot,"back",49))openAdminHome(player);
            }
            case TEAM_INSPECT->plugin.getTeamStorageUtil().findTeam(holder.teamId).ifPresent(team->{String key=teamButtonKey(slot);if(key==null)return;switch(key){case "members"->openTeamMembers(player,team);case "finance"->openFinance(player,holder.teamId,0);case "prestige"->openPrestigeHistory(player,holder.teamId,0);case "storage"->openStorageActivity(player,holder.teamId,0);case "objectives"->openAudit(player,new AuditFilter(holder.teamId,null,Category.OBJECTIVE,null,null,null,0,45,0),0);case "rewards"->openRewards(player,holder.teamId,0);case "audit"->openAudit(player,new AuditFilter(holder.teamId,null,null,null,null,null,0,45,0),0);case "alerts"->openAlerts(player,holder.teamId,0);case "admin"->openAudit(player,new AuditFilter(holder.teamId,null,Category.ADMIN,null,null,null,0,45,0),0);default->{}}});
            case TEAM_MEMBERS->{if(slot<holder.playerIds.size())openPlayerInspection(player,Bukkit.getOfflinePlayer(holder.playerIds.get(slot)));else if(isNav(slot,"back",49))backToTeam(player,holder.teamId);}
            case PLAYER_INSPECT->{if(slot==29)openAudit(player,new AuditFilter(null,holder.playerId,null,null,null,null,0,45,0),0);else if(slot==31&&holder.teamId!=0)backToTeam(player,holder.teamId);else if(slot==33)openAudit(player,new AuditFilter(null,holder.playerId,null,Severity.WARN,null,null,0,45,0),0);else if(isNav(slot,"back",49))openAdminHome(player);}
            case FINANCE->{if(isNav(slot,"previous",45)&&holder.page>0)openFinance(player,holder.teamId,holder.page-1);else if(isNav(slot,"next",53))openFinance(player,holder.teamId,holder.page+1);else if(isNav(slot,"back",49))backToTeam(player,holder.teamId);}
            case PRESTIGE_HISTORY->{if(isNav(slot,"previous",45)&&holder.page>0)openPrestigeHistory(player,holder.teamId,holder.page-1);else if(isNav(slot,"next",53))openPrestigeHistory(player,holder.teamId,holder.page+1);else if(isNav(slot,"back",49))backToTeam(player,holder.teamId);}
            case STORAGE_ACTIVITY->{if(isNav(slot,"previous",45)&&holder.page>0)openStorageActivity(player,holder.teamId,holder.page-1);else if(isNav(slot,"next",53))openStorageActivity(player,holder.teamId,holder.page+1);else if(isNav(slot,"back",49))backToTeam(player,holder.teamId);}
            case REWARDS->{if(slot<holder.rowIds.size())openRewardDetail(player,holder.rowIds.get(slot),holder.teamId,holder.page);else if(isNav(slot,"previous",45)&&holder.page>0)openRewards(player,holder.teamId,holder.page-1);else if(isNav(slot,"next",53))openRewards(player,holder.teamId,holder.page+1);else if(isNav(slot,"back",49)){if(holder.teamId==0)openAdminHome(player);else backToTeam(player,holder.teamId);}}
            case REWARD_DETAIL->{if(slot==plugin.getCoreConfig().guiInt("reward-jobs.retry.slot",30)){String job=holder.subject;plugin.getAdminConfirmationService().request(player,"ultimateteams.admin.reward.retry","Retry external reward",job,"FAILED / UNKNOWN","PENDING then dispatch","May execute a third-party economy command",()->plugin.getPrestigeService().retryReward(player,job,ok->{player.sendMessage(MineDown.parse(ok?"&aReward retry dispatched.":"&cReward is not retryable."));openRewardDetail(player,job,holder.teamId,holder.page);}));}else if(slot==plugin.getCoreConfig().guiInt("reward-jobs.resolve.slot",32)){String job=holder.subject;plugin.getAdminConfirmationService().request(player,"ultimateteams.admin.reward.resolve","Resolve reward manually",job,"Unresolved","MANUALLY_RESOLVED","No command will be dispatched",()->plugin.getPrestigeService().resolveReward(player,job,ok->{player.sendMessage(MineDown.parse(ok?"&aReward resolved.":"&cReward is not resolvable."));openRewardDetail(player,job,holder.teamId,holder.page);}));}else if(isNav(slot,"back",49))openRewards(player,holder.teamId,holder.page);}
            case ALERTS->{if(isNav(slot,"previous",45)&&holder.page>0)openAlerts(player,holder.teamId,holder.page-1);else if(isNav(slot,"next",53))openAlerts(player,holder.teamId,holder.page+1);else if(isNav(slot,"back",49)){if(holder.teamId==0)openAdminHome(player);else backToTeam(player,holder.teamId);}}
            default->{}
        }
    }

    private void backToTeam(Player player,int teamId){plugin.getTeamStorageUtil().findTeam(teamId).ifPresentOrElse(team->openTeamInspection(player,team),()->openAdminHome(player));}
    private int navSlot(String key,int fallback){return plugin.getCoreConfig().guiInt("navigation."+key+".slot",fallback);}
    private boolean isNav(int slot,String key,int fallback){return slot==navSlot(key,fallback);}
    private String adminHomeKey(int slot){String[] keys={"global","teams","players","finance","prestige","membership","storage","objectives","rewards","alerts","failed","admin"};for(int i=0;i<keys.length;i++)if(slot==plugin.getCoreConfig().guiInt("admin-gui.home."+keys[i]+".slot",10+i+(i/7)*2))return keys[i];return null;}
    private String teamButtonKey(int slot){String[] keys={"members","finance","prestige","storage","objectives","rewards","audit","alerts","admin"};for(int i=0;i<keys.length;i++)if(slot==plugin.getCoreConfig().guiInt("team-inspection.buttons."+keys[i]+".slot",19+i))return keys[i];return null;}
    private ItemStack item(Material material,String name,String...lore){ItemStack item=new ItemStack(material);ItemMeta meta=item.getItemMeta();meta.displayName(MineDown.parse(name));List<Component> lines=new ArrayList<>();for(String line:lore)lines.add(MineDown.parse(line));meta.lore(lines);meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);item.setItemMeta(meta);return item;}
    private void msg(Player p,String key){p.sendMessage(MineDown.parse(plugin.getCoreConfig().prefix()+plugin.getCoreConfig().message(key)));}
    @FunctionalInterface private interface RowMapper{TextRow map(ResultSet result)throws SQLException;}
    private record TextRow(String title,List<String> lore){}
    private record TeamSummary(BigDecimal deposited,BigDecimal withdrawn,BigDecimal prestigeSpend,int objectives,int major,int alerts,int recentEvents){}
    private record PlayerSummary(BigDecimal deposited,BigDecimal withdrawn,int membershipEvents,int auditEvents){}
    private record FinancePage(BigDecimal deposited,BigDecimal withdrawn,BigDecimal prestige,BigDecimal adminCredits,BigDecimal adminDebits,BigDecimal largestDeposit,BigDecimal largestWithdrawal,List<TextRow> rows){}
    private record RewardDetail(String id,int teamId,int prestige,String key,String recipientUuid,String recipientName,String command,String status,long createdAt,Long attemptedAt,Long completedAt,String error){}
    private enum View{PRESTIGE,PRESTIGE_CONFIRM,ADMIN_HOME,AUDIT_LIST,EVENT_DETAIL,TEAM_INSPECT,TEAM_MEMBERS,PLAYER_INSPECT,FINANCE,PRESTIGE_HISTORY,STORAGE_ACTIVITY,REWARDS,REWARD_DETAIL,ALERTS,OBJECTIVES,LEADERBOARD}
    private static final class Holder implements InventoryHolder{
        final View view;final int teamId,page;final List<AuditEvent> events;final AuditFilter filter;final List<UUID> playerIds;final UUID playerId;final List<String> rowIds;final String subject;
        Holder(View view,int teamId,int page,List<AuditEvent> events){this(view,teamId,page,events,AuditFilter.newest(45,0),List.of(),null,List.of(),null);}
        Holder(View view,int teamId,int page,List<AuditEvent> events,AuditFilter filter){this(view,teamId,page,events,filter,List.of(),null,List.of(),null);}
        Holder(View view,int teamId,int page,List<AuditEvent> events,AuditFilter filter,List<UUID> playerIds,UUID playerId){this(view,teamId,page,events,filter,playerIds,playerId,List.of(),null);}
        Holder(View view,int teamId,int page,List<AuditEvent> events,AuditFilter filter,List<UUID> playerIds,UUID playerId,List<String> rowIds,String subject){this.view=view;this.teamId=teamId;this.page=page;this.events=events;this.filter=filter;this.playerIds=playerIds;this.playerId=playerId;this.rowIds=rowIds;this.subject=subject;}
        public Inventory getInventory(){return null;}
    }
}

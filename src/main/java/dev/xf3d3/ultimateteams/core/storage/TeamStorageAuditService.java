package dev.xf3d3.ultimateteams.core.storage;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.core.config.CoreConfigManager.StorageTier;
import dev.xf3d3.ultimateteams.core.model.CoreModels.*;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.models.TeamEnderChest;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

public final class TeamStorageAuditService {
    private final UltimateTeams plugin;private final Map<UUID,Session> sessions=new ConcurrentHashMap<>();
    public TeamStorageAuditService(UltimateTeams plugin){this.plugin=plugin;}
    public StorageTier tier(Team team){return plugin.getCoreConfig().storageTier(plugin.getPrestigeService().storageTier(plugin.getPrestigeService().progress(team)));}
    public boolean canOpen(Team team,int container){return container>0&&container<=tier(team).containers();}
    /** Expands storage after a Prestige upgrade; never shrinks or removes existing contents. */
    public void applyTier(Team team){StorageTier tier=tier(team);for(int i=1;i<=tier.containers();i++){int number=i;TeamEnderChest chest=team.getEnderChest(i).orElseGet(()->TeamEnderChest.builder().chestNumber(number).rows(tier.rowsPerContainer()).serializedContents("").build());if(chest.getRows()<tier.rowsPerContainer())chest.setRows(tier.rowsPerContainer());team.setEnderChest(chest);}}
    public void opened(Player player,Team team,int container,ItemStack[] contents){if(!plugin.getCoreConfig().storageAuditEnabled())return;String before=plugin.getCoreConfig().captureStorageSnapshots()?TeamEnderChest.serializeContents(contents):null,id=UUID.randomUUID().toString();CompletableFuture<Void> persisted=new CompletableFuture<>();sessions.put(player.getUniqueId(),new Session(id,cloneItems(contents),team.getId(),container,persisted));UUID playerId=player.getUniqueId();String playerName=player.getName();plugin.runAsync(task->{try{plugin.getCoreRepository().openStorageSession(id,team,playerId,playerName,container,before);plugin.getAuditService().log(Category.STORAGE,"STORAGE_OPENED",Outcome.SUCCESS,Severity.INFO,player,team,null,id,"{\"container\":"+container+"}",null,null);persisted.complete(null);}catch(SQLException ex){persisted.completeExceptionally(ex);plugin.log(Level.SEVERE,"Storage audit open failed",ex);}});}
    public void closed(Player player,Team team,int container,ItemStack[] contents){Session session=sessions.remove(player.getUniqueId());if(session==null)return;ItemStack[] after=cloneItems(contents);session.persisted.whenComplete((ignored,openError)->{if(openError!=null)return;plugin.runAsync(task->{try{Diff diff=diff(session.before,after);String summary=plugin.getGson().toJson(diff.materialDelta);String snapshot=plugin.getCoreConfig().captureStorageSnapshots()?TeamEnderChest.serializeContents(after):null;plugin.getCoreRepository().closeStorageSession(session.id,diff.changedSlots,summary,snapshot);plugin.getAuditService().log(Category.STORAGE,"STORAGE_CLOSED",Outcome.SUCCESS,Severity.INFO,player,team,null,session.id,"{\"container\":"+container+",\"changedSlots\":"+diff.changedSlots+",\"items\":"+summary+"}",null,null);}catch(SQLException ex){plugin.log(Level.SEVERE,"Storage audit close failed",ex);}});});}
    private static Diff diff(ItemStack[] before,ItemStack[] after){int max=Math.max(before.length,after.length),changed=0;Map<String,Integer> delta=new TreeMap<>();for(int i=0;i<max;i++){ItemStack b=i<before.length?before[i]:null,a=i<after.length?after[i]:null;if(!Objects.equals(b,a))changed++;if(b!=null)delta.merge(b.getType().name(),-b.getAmount(),Integer::sum);if(a!=null)delta.merge(a.getType().name(),a.getAmount(),Integer::sum);}delta.values().removeIf(v->v==0);return new Diff(changed,delta);}
    private static ItemStack[] cloneItems(ItemStack[] items){ItemStack[] copy=new ItemStack[items.length];for(int i=0;i<items.length;i++)copy[i]=items[i]==null?null:items[i].clone();return copy;}
    private record Session(String id,ItemStack[] before,int teamId,int container,CompletableFuture<Void> persisted){}private record Diff(int changedSlots,Map<String,Integer> materialDelta){}
}

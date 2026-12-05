package dev.xf3d3.ultimateteams.core.audit;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.core.model.CoreModels.Progress;
import dev.xf3d3.ultimateteams.models.Team;
import java.util.ArrayList;
import java.util.List;

public final class IntegrityService {
    private final UltimateTeams plugin;
    public IntegrityService(UltimateTeams plugin){this.plugin=plugin;}
    public List<String> check(Team team){List<String> issues=new ArrayList<>();try{Progress p=plugin.getPrestigeService().progress(team);if(!plugin.getCoreConfig().levels().containsKey(p.prestige()))issues.add("Prestige is outside configured range");if(p.bankBalance().signum()<0)issues.add("Negative bank balance");if(plugin.getCoreConfig().capacityEnabled()&&!p.grandfathered()&&p.bankBalance().compareTo(plugin.getPrestigeService().bankCapacity(p))>0)issues.add("Bank is over capacity without grandfathering");if(team.getMembers().isEmpty())issues.add("Team has no owner/members");else try{team.getOwner();}catch(Exception e){issues.add("Team owner state is invalid");}}catch(Exception e){issues.add("Progress data unavailable: "+e.getMessage());}return issues;}
}

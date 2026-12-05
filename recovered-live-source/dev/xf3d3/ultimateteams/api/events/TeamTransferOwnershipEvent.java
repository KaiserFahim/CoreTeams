/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.api.events;

import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.models.Team;
import java.util.UUID;
import lombok.Generated;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class TeamTransferOwnershipEvent
extends Event
implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private boolean isCancelled = false;
    private final UUID oldOwner;
    private final UUID newOwner;
    private final Team Team;

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    public TeamTransferOwnershipEvent(UUID oldOwner, UUID newOwner, Team Team2) {
        this.oldOwner = oldOwner;
        this.newOwner = newOwner;
        this.Team = Team2;
    }

    public boolean isCancelled() {
        return this.isCancelled;
    }

    public void setCancelled(boolean b) {
        this.isCancelled = b;
    }

    @NotNull
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    @Generated
    public UUID getOldOwner() {
        return this.oldOwner;
    }

    @Generated
    public UUID getNewOwner() {
        return this.newOwner;
    }

    @Generated
    public Team getTeam() {
        return this.Team;
    }
}


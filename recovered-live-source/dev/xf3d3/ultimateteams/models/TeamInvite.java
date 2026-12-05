/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.models;

import dev.xf3d3.ultimateteams.libraries.gson.annotations.Expose;
import dev.xf3d3.ultimateteams.libraries.gson.annotations.SerializedName;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.Nullable;
import java.util.UUID;
import lombok.Generated;

public class TeamInvite {
    @Expose
    @SerializedName(value="team_id")
    private int teamId;
    @Expose
    private UUID inviter;
    @Expose
    private UUID invitee;
    @Expose
    private long invitedAt;
    @Expose
    @Nullable
    private Boolean accepted;

    private TeamInvite() {
    }

    @Generated
    public TeamInvite(int teamId, UUID inviter, UUID invitee, long invitedAt, @Nullable Boolean accepted) {
        this.teamId = teamId;
        this.inviter = inviter;
        this.invitee = invitee;
        this.invitedAt = invitedAt;
        this.accepted = accepted;
    }

    @Generated
    public int getTeamId() {
        return this.teamId;
    }

    @Generated
    public UUID getInviter() {
        return this.inviter;
    }

    @Generated
    public UUID getInvitee() {
        return this.invitee;
    }

    @Generated
    public long getInvitedAt() {
        return this.invitedAt;
    }

    @Nullable
    @Generated
    public Boolean getAccepted() {
        return this.accepted;
    }

    @Generated
    public void setAccepted(@Nullable Boolean accepted) {
        this.accepted = accepted;
    }
}


/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.migrator.legacyModels;

import dev.xf3d3.ultimateteams.libraries.gson.annotations.Expose;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import org.bukkit.Bukkit;
import org.bukkit.Location;

public class LegacyTeamWarp {
    @Expose
    private String name;
    @Expose
    private String WarpWorld;
    @Expose
    private Double WarpX;
    @Expose
    private Double WarpY;
    @Expose
    private Double WarpZ;
    @Expose
    private Float WarpYaw;
    @Expose
    private Float WarpPitch;

    public LegacyTeamWarp(@NotNull String name, @NotNull String world, @NotNull Double x, @NotNull Double y, @NotNull Double z, @NotNull Float yaw, @NotNull Float pitch) {
        this.name = name;
        this.WarpWorld = world;
        this.WarpX = x;
        this.WarpY = y;
        this.WarpZ = z;
        this.WarpYaw = yaw;
        this.WarpPitch = pitch;
    }

    public String getName() {
        return this.name;
    }

    public String getWarpWorld() {
        return this.WarpWorld;
    }

    public double getWarpX() {
        return this.WarpX;
    }

    public double getWarpY() {
        return this.WarpY;
    }

    public double getWarpZ() {
        return this.WarpZ;
    }

    public float getWarpYaw() {
        return this.WarpYaw.floatValue();
    }

    public float getWarpPitch() {
        return this.WarpPitch.floatValue();
    }

    public Location getLocation() {
        return new Location(Bukkit.getWorld((String)this.WarpWorld), this.WarpX.doubleValue(), this.WarpY.doubleValue(), this.WarpZ.doubleValue(), this.WarpYaw.floatValue(), this.WarpPitch.floatValue());
    }
}


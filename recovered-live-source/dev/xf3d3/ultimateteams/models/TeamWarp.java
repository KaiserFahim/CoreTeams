/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.models;

import dev.xf3d3.ultimateteams.libraries.gson.annotations.Expose;
import dev.xf3d3.ultimateteams.libraries.gson.annotations.SerializedName;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.Nullable;
import lombok.Generated;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

public class TeamWarp {
    public static final String DEFAULT_NAME = "default";
    @Expose
    private String name;
    @Expose
    @Nullable
    private String server;
    @Expose
    @SerializedName(value="world")
    private String WarpWorld;
    @Expose
    @SerializedName(value="x")
    private double WarpX;
    @Expose
    @SerializedName(value="y")
    private double WarpY;
    @Expose
    @SerializedName(value="z")
    private double WarpZ;
    @Expose
    @SerializedName(value="yaw")
    private float WarpYaw;
    @Expose
    @SerializedName(value="pitch")
    private float WarpPitch;

    private TeamWarp(@NotNull String name, @NotNull Location location, @Nullable String server) {
        this.name = name;
        this.server = server;
        this.WarpWorld = location.getWorld().getName();
        this.WarpX = location.getX();
        this.WarpY = location.getY();
        this.WarpZ = location.getZ();
        this.WarpYaw = location.getYaw();
        this.WarpPitch = location.getPitch();
    }

    public static TeamWarp of(@NotNull String name, @NotNull Location location, @Nullable String server) {
        return new TeamWarp(name, location, server);
    }

    @Nullable
    public Location getLocation() {
        World world = Bukkit.getWorld((String)this.WarpWorld);
        if (world == null) {
            return null;
        }
        return new Location(world, this.WarpX, this.WarpY, this.WarpZ, this.WarpYaw, this.WarpPitch);
    }

    @Generated
    public String getName() {
        return this.name;
    }

    @Generated
    public void setName(String name) {
        this.name = name;
    }

    @Nullable
    @Generated
    public String getServer() {
        return this.server;
    }

    @Generated
    public void setServer(@Nullable String server) {
        this.server = server;
    }

    @Generated
    public String getWarpWorld() {
        return this.WarpWorld;
    }

    @Generated
    public void setWarpWorld(String WarpWorld) {
        this.WarpWorld = WarpWorld;
    }

    @Generated
    public double getWarpX() {
        return this.WarpX;
    }

    @Generated
    public void setWarpX(double WarpX) {
        this.WarpX = WarpX;
    }

    @Generated
    public double getWarpY() {
        return this.WarpY;
    }

    @Generated
    public void setWarpY(double WarpY) {
        this.WarpY = WarpY;
    }

    @Generated
    public double getWarpZ() {
        return this.WarpZ;
    }

    @Generated
    public void setWarpZ(double WarpZ) {
        this.WarpZ = WarpZ;
    }

    @Generated
    public float getWarpYaw() {
        return this.WarpYaw;
    }

    @Generated
    public void setWarpYaw(float WarpYaw) {
        this.WarpYaw = WarpYaw;
    }

    @Generated
    public float getWarpPitch() {
        return this.WarpPitch;
    }

    @Generated
    public void setWarpPitch(float WarpPitch) {
        this.WarpPitch = WarpPitch;
    }
}


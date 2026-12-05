/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.models;

import dev.xf3d3.ultimateteams.libraries.gson.annotations.Expose;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import lombok.Generated;

public class Position {
    @Expose
    private double x;
    @Expose
    private double y;
    @Expose
    private double z;
    @Expose
    private String world;
    @Expose
    private float yaw;
    @Expose
    private float pitch;

    protected Position(double x, double y, double z, @NotNull String world, float yaw, float pitch) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.world = world;
        this.yaw = yaw;
        this.pitch = pitch;
    }

    private Position() {
    }

    @NotNull
    public static Position at(double x, double y, double z, @NotNull String world, float yaw, float pitch) {
        return new Position(x, y, z, world, yaw, pitch);
    }

    @NotNull
    public static Position at(double x, double y, double z, @NotNull String world) {
        return new Position(x, y, z, world, 0.0f, 0.0f);
    }

    @Generated
    public double getX() {
        return this.x;
    }

    @Generated
    public void setX(double x) {
        this.x = x;
    }

    @Generated
    public double getY() {
        return this.y;
    }

    @Generated
    public void setY(double y) {
        this.y = y;
    }

    @Generated
    public double getZ() {
        return this.z;
    }

    @Generated
    public void setZ(double z) {
        this.z = z;
    }

    @Generated
    public String getWorld() {
        return this.world;
    }

    @Generated
    public void setWorld(String world) {
        this.world = world;
    }

    @Generated
    public float getYaw() {
        return this.yaw;
    }

    @Generated
    public void setYaw(float yaw) {
        this.yaw = yaw;
    }

    @Generated
    public float getPitch() {
        return this.pitch;
    }

    @Generated
    public void setPitch(float pitch) {
        this.pitch = pitch;
    }
}


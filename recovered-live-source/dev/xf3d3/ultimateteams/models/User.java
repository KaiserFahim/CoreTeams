/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.models;

import dev.xf3d3.ultimateteams.libraries.gson.annotations.Expose;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import java.util.UUID;

public class User
implements Comparable<User> {
    @Expose
    private UUID uuid;
    @Expose
    private String username;

    protected User(@NotNull UUID uuid, @NotNull String username) {
        this.uuid = uuid;
        this.username = username;
    }

    @NotNull
    public static User of(@NotNull UUID uuid, @NotNull String username) {
        return new User(uuid, username);
    }

    private User() {
    }

    @NotNull
    public UUID getUuid() {
        return this.uuid;
    }

    @NotNull
    public String getName() {
        return this.username;
    }

    @NotNull
    public String getUsername() {
        return this.getName();
    }

    public boolean equals(Object obj) {
        if (!(obj instanceof User)) {
            return false;
        }
        User user = (User)obj;
        return user.getUuid().equals(this.uuid);
    }

    @Override
    public int compareTo(@NotNull User o) {
        return this.username.compareTo(o.getUsername());
    }
}


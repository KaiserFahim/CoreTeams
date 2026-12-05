/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.database;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.libraries.intellij.lang.annotations.Language;
import dev.xf3d3.ultimateteams.libraries.jetbrains.annotations.NotNull;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.models.TeamPlayer;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Level;
import lombok.Generated;
import org.bukkit.entity.Player;

public abstract class Database {
    protected final UltimateTeams plugin;
    private boolean loaded;

    protected Database(@NotNull UltimateTeams plugin) {
        this.plugin = plugin;
    }

    @NotNull
    protected final String[] getSchema(@NotNull String schemaFileName) throws IOException {
        return this.format(new String(Objects.requireNonNull(this.plugin.getResource(schemaFileName)).readAllBytes(), StandardCharsets.UTF_8)).split(";");
    }

    @NotNull
    protected final String format(@NotNull @Language(value="SQL") String statement) {
        return statement.replaceAll("%team_table%", this.plugin.getSettings().getDatabase().getTableName(Table.TEAM_DATA)).replaceAll("%user_table%", this.plugin.getSettings().getDatabase().getTableName(Table.USER_DATA));
    }

    protected final void renameLegacyTables(@NotNull Connection connection) throws SQLException {
        for (Table table : Table.values()) {
            String legacy;
            String target = this.plugin.getSettings().getDatabase().getTableName(table);
            if (target.equalsIgnoreCase(legacy = table.getLegacyName()) || !Database.tableExists(connection, legacy) || Database.tableExists(connection, target)) continue;
            try (Statement statement = connection.createStatement();){
                statement.execute("ALTER TABLE " + legacy + " RENAME TO " + target);
            }
            this.plugin.log(Level.INFO, "Renamed database table " + legacy + " to " + target, new Throwable[0]);
        }
    }

    private static boolean tableExists(@NotNull Connection connection, @NotNull String name) throws SQLException {
        DatabaseMetaData metaData = connection.getMetaData();
        for (String candidate : new LinkedHashSet<String>(List.of(name, name.toLowerCase(Locale.ROOT), name.toUpperCase(Locale.ROOT)))) {
            ResultSet tables = metaData.getTables(connection.getCatalog(), null, candidate, new String[]{"TABLE"});
            try {
                while (tables.next()) {
                    if (!tables.getString("TABLE_NAME").equalsIgnoreCase(name)) continue;
                    boolean bl = true;
                    return bl;
                }
            }
            finally {
                if (tables == null) continue;
                tables.close();
            }
        }
        return false;
    }

    protected final void moveLegacyFile(@NotNull String legacyName, @NotNull String newName, String ... suffixes) {
        File folder = this.plugin.getDataFolder();
        if (new File(folder, newName).exists() || !new File(folder, legacyName).exists()) {
            return;
        }
        ArrayList<String> allSuffixes = new ArrayList<String>(List.of(""));
        allSuffixes.addAll(List.of(suffixes));
        try {
            for (String suffix : allSuffixes) {
                File source = new File(folder, legacyName + suffix);
                if (!source.exists()) continue;
                Files.move(source.toPath(), new File(folder, newName + suffix).toPath(), new CopyOption[0]);
            }
            this.plugin.log(Level.INFO, "Renamed database file " + legacyName + " to " + newName, new Throwable[0]);
        }
        catch (IOException e) {
            throw new IllegalStateException("Failed to rename database file " + legacyName + " to " + newName, e);
        }
    }

    public abstract void initialize();

    public abstract Connection getConnection() throws SQLException;

    public abstract List<Team> getAllTeams();

    public abstract void createPlayer(@NotNull TeamPlayer var1);

    public abstract void updatePlayer(@NotNull TeamPlayer var1);

    public abstract Optional<TeamPlayer> getPlayer(@NotNull UUID var1);

    public abstract Team createTeam(@NotNull String var1, @NotNull Player var2);

    public abstract Team createTeam(@NotNull Team var1);

    public abstract Optional<Team> getTeam(@NotNull Integer var1);

    public abstract void updateTeam(@NotNull Team var1);

    public abstract void deleteTeam(@NotNull Integer var1);

    public abstract void deleteAllTeams();

    public abstract void deleteAllUsers();

    public abstract void close();

    public boolean hasLoaded() {
        return this.loaded;
    }

    protected void setLoaded(boolean loaded) {
        this.loaded = loaded;
    }

    public static enum Table {
        USER_DATA("coreteams_users", "ultimateteams_users"),
        TEAM_DATA("coreteams_teams", "ultimateteams_teams");

        @NotNull
        private final String defaultName;
        @NotNull
        private final String legacyName;

        private Table(String defaultName, String legacyName) {
            this.defaultName = defaultName;
            this.legacyName = legacyName;
        }

        @NotNull
        public static Table match(@NotNull String placeholder) throws IllegalArgumentException {
            return Table.valueOf(placeholder.toUpperCase());
        }

        @NotNull
        public String getDefaultName() {
            return this.defaultName;
        }

        @NotNull
        public String getLegacyName() {
            return this.legacyName;
        }
    }

    public static enum Type {
        MYSQL("MySQL", "mysql"),
        MARIADB("MariaDB", "mariadb"),
        SQLITE("SQLite", "sqlite"),
        H2("H2", "h2"),
        POSTGRESQL("PostgreSQL", "postgresql");

        private final String displayName;
        private final String protocol;

        @Generated
        public String getDisplayName() {
            return this.displayName;
        }

        @Generated
        public String getProtocol() {
            return this.protocol;
        }

        @Generated
        private Type(String displayName, String protocol) {
            this.displayName = displayName;
            this.protocol = protocol;
        }
    }
}


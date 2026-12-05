package dev.xf3d3.ultimateteams.database;

import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.models.TeamPlayer;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.intellij.lang.annotations.Language;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.LinkedHashSet;
import java.util.UUID;
import java.util.logging.Level;


public abstract class Database {
	protected final UltimateTeams plugin;
	private boolean loaded;

	protected Database(@NotNull UltimateTeams plugin) {
		this.plugin = plugin;
	}

	@NotNull
	protected final String[] getSchema(@NotNull String schemaFileName) throws IOException {
		return format(
				new String(Objects.requireNonNull(plugin.getResource(schemaFileName)).readAllBytes(),
						StandardCharsets.UTF_8))
				.split(";");
	}



	@NotNull
	protected final String format(@NotNull @Language("SQL") String statement) {
		return statement
				.replaceAll("%team_table%", plugin.getSettings().getDatabase().getTableName(Table.TEAM_DATA))
				.replaceAll("%user_table%", plugin.getSettings().getDatabase().getTableName(Table.USER_DATA));
	}

	/**
	 * Renames tables still using the old UltimateTeams default names to the configured CoreTeams names,
	 * so existing data carries over. Does nothing if the old table is absent or the new one already exists.
	 */
	protected final void renameLegacyTables(@NotNull Connection connection) throws SQLException {
		for (Table table : Table.values()) {
			final String target = plugin.getSettings().getDatabase().getTableName(table);
			final String legacy = table.getLegacyName();
			if (target.equalsIgnoreCase(legacy) || !tableExists(connection, legacy) || tableExists(connection, target)) {
				continue;
			}

			try (Statement statement = connection.createStatement()) {
				statement.execute("ALTER TABLE " + legacy + " RENAME TO " + target);
			}
			plugin.log(Level.INFO, "Renamed database table " + legacy + " to " + target);
		}
	}

	private static boolean tableExists(@NotNull Connection connection, @NotNull String name) throws SQLException {
		final DatabaseMetaData metaData = connection.getMetaData();
		for (String candidate : new LinkedHashSet<>(List.of(name, name.toLowerCase(Locale.ROOT), name.toUpperCase(Locale.ROOT)))) {
			try (ResultSet tables = metaData.getTables(connection.getCatalog(), null, candidate, new String[]{"TABLE"})) {
				while (tables.next()) {
					if (tables.getString("TABLE_NAME").equalsIgnoreCase(name)) {
						return true;
					}
				}
			}
		}
		return false;
	}

	/**
	 * Moves a database file (and its sidecar files) from its old UltimateTeams name to the CoreTeams name,
	 * unless a file with the new name already exists.
	 */
	protected final void moveLegacyFile(@NotNull String legacyName, @NotNull String newName, @NotNull String... suffixes) {
		final File folder = plugin.getDataFolder();
		if (new File(folder, newName).exists() || !new File(folder, legacyName).exists()) {
			return;
		}

		final List<String> allSuffixes = new ArrayList<>(List.of(""));
		allSuffixes.addAll(List.of(suffixes));
		try {
			for (String suffix : allSuffixes) {
				final File source = new File(folder, legacyName + suffix);
				if (source.exists()) {
					Files.move(source.toPath(), new File(folder, newName + suffix).toPath());
				}
			}
			plugin.log(Level.INFO, "Renamed database file " + legacyName + " to " + newName);
		} catch (IOException e) {
			throw new IllegalStateException("Failed to rename database file " + legacyName + " to " + newName, e);
		}
	}

	public abstract void initialize();

	/**
	 * Opens a pooled connection for CoreTeams repositories. Callers must close it.
	 */
	public abstract Connection getConnection() throws SQLException;

	public abstract List<Team> getAllTeams();

	public abstract void createPlayer(@NotNull TeamPlayer teamplayer);

	public abstract void updatePlayer(@NotNull TeamPlayer teamplayer);

	public abstract Optional<TeamPlayer> getPlayer(@NotNull UUID uuid);

	public abstract Team createTeam(@NotNull String name, @NotNull Player creator);
	public abstract Team createTeam(@NotNull Team team);

	public abstract Optional<Team> getTeam(@NotNull Integer id);

	public abstract void updateTeam(@NotNull Team team);

	public abstract void deleteTeam(@NotNull Integer id);

	public abstract void deleteAllTeams();

	public abstract void deleteAllUsers();

	public abstract void close();

	/**
	 * Check if the database has been loaded
	 *
	 * @return {@code true} if the database has loaded successfully; {@code false} if it failed to initialize
	 */
	public boolean hasLoaded() {
		return loaded;
	}

	/**
	 * Set if the database has loaded
	 *
	 * @param loaded whether the database has loaded successfully
	 */
	protected void setLoaded(boolean loaded) {
		this.loaded = loaded;
	}

	@Getter
	@AllArgsConstructor
	public enum Type {
		MYSQL("MySQL", "mysql"),
		MARIADB("MariaDB", "mariadb"),
		SQLITE("SQLite", "sqlite"),
		H2("H2", "h2"),
		POSTGRESQL("PostgreSQL", "postgresql");

		private final String displayName;
		private final String protocol;
	}

	/**
	 * Represents the names of tables in the database
	 */
	public enum Table {
		USER_DATA("coreteams_users", "ultimateteams_users"),
		TEAM_DATA("coreteams_teams", "ultimateteams_teams");

		@NotNull
		private final String defaultName;

		/**
		 * The default name used before the CoreTeams rename
		 */
		@NotNull
		private final String legacyName;

		Table(@NotNull String defaultName, @NotNull String legacyName) {
			this.defaultName = defaultName;
			this.legacyName = legacyName;
		}

		@NotNull
		public static Database.Table match(@NotNull String placeholder) throws IllegalArgumentException {
			return Table.valueOf(placeholder.toUpperCase());
		}

		@NotNull
		public String getDefaultName() {
			return defaultName;
		}

		@NotNull
		public String getLegacyName() {
			return legacyName;
		}
	}
}

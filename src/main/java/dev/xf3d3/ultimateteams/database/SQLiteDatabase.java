package dev.xf3d3.ultimateteams.database;

import com.google.gson.JsonSyntaxException;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import dev.xf3d3.ultimateteams.UltimateTeams;
import dev.xf3d3.ultimateteams.models.Team;
import dev.xf3d3.ultimateteams.models.TeamPlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteConnection;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.UUID;
import java.util.logging.Level;

public class SQLiteDatabase extends Database {

    /**
     * The name of the database file
     */
    private static final String DATABASE_FILE_NAME  = "CoreTeamsData.db";

    /**
     * The name of the database file before the CoreTeams rename
     */
    private static final String LEGACY_DATABASE_FILE_NAME  = "UltimateTeamsData.db";

    /**
     * Path to the SQLite Database file
     */
    private final File databaseFile;

    /**
     * The HikariCP data source
     */
    private HikariDataSource dataSource;

    /**
     * The physical SQLite connection the schema was last verified on
     */
    private volatile SQLiteConnection lastInitializedConnection;

    public SQLiteDatabase(@NotNull UltimateTeams plugin) {
        super(plugin);
        this.databaseFile = new File(plugin.getDataFolder(), DATABASE_FILE_NAME);
    }

    /**
     * @return A {@link Connection} from the Hikari pool
     * @throws SQLException if the connection fails to be retrieved
     */
    @Override
    public Connection getConnection() throws SQLException {
        final Connection connection = dataSource.getConnection();
        try {
            ensureSchema(connection);
        } catch (SQLException | IOException | RuntimeException e) {
            connection.close();
            if (e instanceof SQLException sqlException) throw sqlException;
            throw new SQLException("Failed to verify SQLite database tables", e);
        }
        return connection;
    }

    /**
     * Hikari periodically replaces its physical connection. If the database file was deleted or swapped
     * while the server was running, the new connection opens an empty file, so (re)create the tables
     * whenever the underlying SQLite connection changes.
     */
    private void ensureSchema(@NotNull Connection connection) throws SQLException, IOException {
        final SQLiteConnection physical = connection.unwrap(SQLiteConnection.class);
        if (physical == lastInitializedConnection) {
            return;
        }

        renameLegacyTables(connection);
        try (Statement statement = connection.createStatement()) {
            for (String tableCreationStatement : getSchema("database/sqlite_schema.sql")) {
                if (!tableCreationStatement.isBlank()) {
                    statement.execute(tableCreationStatement);
                }
            }
        }
        if (plugin.getCoreRepository() != null) {
            plugin.getCoreRepository().ensureSchema(connection);
        }
        lastInitializedConnection = physical;
    }

    /**
     * Used to set up the HikariCP connection pool
     */
    private void setupHikari() {
        try {
            // Carry over the database file from before the CoreTeams rename
            moveLegacyFile(LEGACY_DATABASE_FILE_NAME, DATABASE_FILE_NAME, "-wal", "-shm");

            // Ensure that the database file exists
            if (databaseFile.createNewFile()) {
                plugin.log(Level.INFO, "Created the SQLite database file");
            }

            // Specify use of the JDBC SQLite driver
            Class.forName("org.sqlite.JDBC");

            // Set SQLite database properties
            SQLiteConfig sqliteConfig = new SQLiteConfig();
            sqliteConfig.enforceForeignKeys(true);
            sqliteConfig.setEncoding(SQLiteConfig.Encoding.UTF8);
            sqliteConfig.setJournalMode(SQLiteConfig.JournalMode.WAL);
            sqliteConfig.setSynchronous(SQLiteConfig.SynchronousMode.FULL);

            // Configure HikariCP
            HikariConfig hikariConfig = new HikariConfig();
            hikariConfig.setPoolName("CoreTeams-SQLitePool");
            hikariConfig.setDriverClassName("org.sqlite.JDBC");
            hikariConfig.setJdbcUrl("jdbc:sqlite:" + databaseFile.getAbsolutePath());

            // Pass the SQLite properties to Hikari
            Properties properties = sqliteConfig.toProperties();
            for (String key : properties.stringPropertyNames()) {
                hikariConfig.addDataSourceProperty(key, properties.getProperty(key));
            }

            hikariConfig.setMaximumPoolSize(1);
            hikariConfig.setConnectionTimeout(30000);

            // Establish the data source
            dataSource = new HikariDataSource(hikariConfig);

        } catch (IOException e) {
            plugin.log(Level.SEVERE, "An exception occurred creating the database file", e);
        } catch (ClassNotFoundException e) {
            plugin.log(Level.SEVERE, "Failed to load the necessary SQLite driver", e);
        }
    }

    public void initialize() {
        // Initialize the HikariCP data source
        this.setupHikari();

        // Create tables (getConnection() runs the schema on a fresh connection)
        try (Connection ignored = getConnection()) {
            setLoaded(true);
            plugin.getLogger().info("Database tables created");

        } catch (SQLException e) {
            setLoaded(false);
            throw new IllegalStateException("Failed to create SQLite database tables.", e);
        }
    }

    public List<Team> getAllTeams() {
        final List<Team> teams = new ArrayList<>();

        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(format("""
                    SELECT `id`, `data`
                    FROM `%team_table%`
                    """))) {

            final ResultSet resultSet = statement.executeQuery();
            while (resultSet.next()) {
                final String data = new String(resultSet.getBytes("data"), StandardCharsets.UTF_8);
                final Team team = plugin.getGson().fromJson(data, Team.class);

                if (team != null) {
                    team.setId(resultSet.getInt("id"));
                    teams.add(team);
                }
            }
        } catch (SQLException | JsonSyntaxException e) {
            plugin.log(Level.SEVERE, "Failed to fetch list of teams from table", e);
        }

        return teams;
    }

    public Optional<Team> getTeam(@NotNull Integer id) {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(format("""
                    SELECT *
                    FROM `%team_table%`
                    WHERE `id` = ?
                    """))) {

            statement.setInt(1, id);

            final ResultSet resultSet = statement.executeQuery();
            if (resultSet.next()) {
                final String data = new String(resultSet.getBytes("data"), StandardCharsets.UTF_8);
                final Team team = plugin.getGson().fromJson(data, Team.class);

                if (team != null) {
                    team.setId(resultSet.getInt("id"));
                    return Optional.of(team);
                }
            }
        } catch (SQLException | JsonSyntaxException e) {
            plugin.log(Level.SEVERE, "Failed to fetch team from table", e);
        }
        return Optional.empty();
    }

    public void createPlayer(@NotNull TeamPlayer teamplayer) {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(format("""
                    INSERT OR IGNORE INTO `%user_table%` (`uuid`, `username`, `isBedrock`, `bedrockUUID`, `preferences`)
                    VALUES (?, ?, ?, ?, ?)
                    """))) {

            statement.setString(1, String.valueOf(teamplayer.getJavaUUID()));
            statement.setString(2, teamplayer.getLastPlayerName());
            statement.setBoolean(3, teamplayer.isBedrockPlayer());
            statement.setString(4, teamplayer.getBedrockUUID());
            statement.setBytes(5, plugin.getGson().toJson(teamplayer.getPreferences()).getBytes(StandardCharsets.UTF_8));

            statement.executeUpdate();
        } catch (SQLException e) {
            plugin.log(Level.SEVERE, "Failed to create player in table", e);
        }
    }

    public void updatePlayer(@NotNull TeamPlayer teamplayer) {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(format("""
                    UPDATE `%user_table%`
                    SET `username` = ?, `isBedrock` = ?, `bedrockUUID` = ?, `preferences` = ?
                    WHERE `uuid` = ?
                    """))) {

            statement.setString(1, teamplayer.getLastPlayerName());
            statement.setBoolean(2, teamplayer.isBedrockPlayer());
            statement.setString(3, teamplayer.getBedrockUUID());
            statement.setBytes(4, plugin.getGson().toJson(teamplayer.getPreferences()).getBytes(StandardCharsets.UTF_8));
            statement.setString(5, String.valueOf(teamplayer.getJavaUUID()));

            statement.executeUpdate();
        } catch (SQLException e) {
            plugin.log(Level.SEVERE, "Failed to update player in table", e);
        }
    }

    public Optional<TeamPlayer> getPlayer(@NotNull UUID uuid) {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(format("""
                    SELECT *
                    FROM `%user_table%`
                    WHERE `uuid` = ?
                    """))) {
            statement.setString(1, String.valueOf(uuid));

            final ResultSet resultSet = statement.executeQuery();

            if (resultSet.next()) {
                final TeamPlayer teamPlayer = new TeamPlayer(
                        UUID.fromString(resultSet.getString("uuid")),
                        resultSet.getString("username"),
                        resultSet.getBoolean("isBedrock"),
                        resultSet.getString("bedrockUUID"),
                        plugin.getPreferencesFromJson(new String(resultSet.getBytes("preferences"), StandardCharsets.UTF_8))
                );

                return Optional.of(teamPlayer);
            }
        } catch (SQLException e) {
            plugin.log(Level.SEVERE, "Failed to get player from table", e);
        }
        return Optional.empty();
    }

    @Override
    public void deleteAllUsers() {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(format("""
                DELETE FROM `%user_table%`"""))) {
            statement.executeUpdate();
        } catch (SQLException e) {
            plugin.log(Level.SEVERE, "Failed to delete all users from table", e);
        }
    }

    public Team createTeam(@NotNull String name, @NotNull Player creator) {
        final Team team = Team.create(name, creator, plugin.getSettings().getTeam().getPvp().isDefaultAllowPvp(), plugin.getSettings().getTeam().getEchest().getRows());

        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(format("""
                    INSERT INTO `%team_table%` (`name`, `data`)
                    VALUES (?, ?)
                    """), Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, team.getName());
            statement.setBytes(2, plugin.getGson().toJson(team).getBytes(StandardCharsets.UTF_8));

            statement.executeUpdate();

            final ResultSet insertedRow = statement.getGeneratedKeys();
            if (insertedRow.next()) {
                team.setId(insertedRow.getInt(1));
            }
        } catch (SQLException | JsonSyntaxException e) {
            plugin.log(Level.SEVERE, "Failed to create team in table", e);
        }
        return team;
    }

    public Team createTeam(@NotNull Team team) {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(format("""
                    INSERT INTO `%team_table%` (`name`, `data`)
                    VALUES (?, ?)
                    """), Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, team.getName());
            statement.setBytes(2, plugin.getGson().toJson(team).getBytes(StandardCharsets.UTF_8));

            statement.executeUpdate();

            final ResultSet insertedRow = statement.getGeneratedKeys();
            if (insertedRow.next()) {
                team.setId(insertedRow.getInt(1));
            }
        } catch (SQLException | JsonSyntaxException e) {
            plugin.log(Level.SEVERE, "Failed to create migrated team in table", e);
        }
        return team;
    }

    public void updateTeam(@NotNull Team team) {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(format("""
                    UPDATE `%team_table%`
                    SET `name` = ?, `data` = ?
                    WHERE `id` = ?
                    """))) {

            statement.setString(1, team.getName());
            statement.setBytes(2, plugin.getGson().toJson(team).getBytes(StandardCharsets.UTF_8));
            statement.setInt(3, team.getId());

            statement.executeUpdate();
        } catch (SQLException | JsonSyntaxException e) {
            plugin.log(Level.SEVERE, "Failed to update team in table", e);
        }
    }

    public void deleteTeam(@NotNull Integer id) {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(format("""
                    DELETE FROM `%team_table%`
                    WHERE `id` = ?
                    """))) {

            statement.setInt(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            plugin.log(Level.SEVERE, "Failed to delete team in table", e);
        }
    }

    @Override
    public void deleteAllTeams() {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(format("""
                DELETE FROM %team_table%"""))) {

            statement.executeUpdate();
        } catch (SQLException e) {
            plugin.log(Level.SEVERE, "Failed to delete all teams from table", e);
        }
    }

    public void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            plugin.log(Level.INFO, "SQLite database connection pool closed.");
        }
    }
}

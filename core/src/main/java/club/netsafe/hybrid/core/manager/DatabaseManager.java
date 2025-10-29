package club.netsafe.hybrid.core.manager;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import club.netsafe.hybrid.core.HybridCore;

import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 10/09/25
 */

public final class DatabaseManager {

    private final HybridCore plugin;
    private HikariDataSource dataSource;

    public DatabaseManager(HybridCore plugin) {
        this.plugin = plugin;
        setupDataSource();
    }

    private void setupDataSource() {
        String databaseType = plugin.getConfigManager().getConfig().getString("DATABASE.TYPE").toUpperCase();
        HikariConfig config = new HikariConfig();

        switch (databaseType) {
            case "MYSQL":
            case "MARIADB":
                config.setDataSourceClassName("com.mysql.cj.jdbc.MysqlDataSource");
                config.addDataSourceProperty("serverName", plugin.getConfigManager().getConfig().getString("DATABASE.HOST"));
                config.addDataSourceProperty("port", plugin.getConfigManager().getConfig().getInt("DATABASE.PORT"));
                config.addDataSourceProperty("databaseName", plugin.getConfigManager().getConfig().getString("DATABASE.DATABASE"));
                config.setUsername(plugin.getConfigManager().getConfig().getString("DATABASE.USERNAME"));
                config.setPassword(plugin.getConfigManager().getConfig().getString("DATABASE.PASSWORD"));

                config.addDataSourceProperty("cachePrepStmts", "true");
                config.addDataSourceProperty("prepStmtCacheSize", "250");
                config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
                config.addDataSourceProperty("useServerPrepStmts", "true");
                config.addDataSourceProperty("useLocalSessionState", "true");
                config.addDataSourceProperty("rewriteBatchedStatements", "true");
                config.addDataSourceProperty("cacheResultSetMetadata", "true");
                config.addDataSourceProperty("cacheServerConfiguration", "true");
                config.addDataSourceProperty("elideSetAutoCommits", "true");
                config.addDataSourceProperty("maintainTimeStats", "false");

                config.setConnectionTestQuery("SELECT 1");
                config.setMaxLifetime(1800000);
                config.setIdleTimeout(600000);
                config.setMaximumPoolSize(10);
                config.setMinimumIdle(2);
                break;

            case "SQLITE":
                File dbFile = new File(plugin.getDataFolder(), plugin.getConfigManager().getConfig().getString("DATABASE.FILE"));
                if (!dbFile.exists()) {
                    try {
                        if (!dbFile.getParentFile().exists()) {
                            dbFile.getParentFile().mkdirs();
                        }
                        dbFile.createNewFile();
                    } catch (IOException e) {
                        plugin.getLogger().severe("Could not create SQLite database file: " + e.getMessage());
                        return;
                    }
                }

                config.setJdbcUrl("jdbc:sqlite:" + dbFile.getAbsolutePath());
                config.setDriverClassName("org.sqlite.JDBC");

                config.addDataSourceProperty("journal_mode", "WAL");
                config.addDataSourceProperty("synchronous", "NORMAL");
                config.addDataSourceProperty("cache_size", "10000");
                config.addDataSourceProperty("foreign_keys", "true");
                config.addDataSourceProperty("busy_timeout", "30000");

                config.setMaximumPoolSize(1);
                config.setMinimumIdle(1);
                config.setConnectionTestQuery("SELECT 1");
                config.setMaxLifetime(0);
                config.setIdleTimeout(0);
                break;

            default:
                plugin.getLogger().severe("Database type '" + databaseType + "' is not valid. Please use MySQL, MariaDB, or SQLite.");
                return;
        }

        config.setConnectionTimeout(30000);
        config.setValidationTimeout(5000);
        config.setLeakDetectionThreshold(60000);

        try {
            dataSource = new HikariDataSource(config);
            plugin.getLogger().info("Successfully connected to " + databaseType + " database!");
            DatabaseInitializer.initialize(this);
        } catch (Exception e) {
            plugin.getLogger().severe("Could not establish a database connection. Please check your configuration.");
            plugin.getLogger().severe("Database type: " + databaseType);
            if (databaseType.equals("SQLITE")) {
                plugin.getLogger().severe("Make sure the SQLite JDBC driver is included in your dependencies.");
            }
            e.printStackTrace();
        }
    }

    public Connection getConnection() throws SQLException {
        if (dataSource == null) {
            throw new SQLException("Unable to get a connection from the pool. The data source is not configured correctly.");
        }
        return dataSource.getConnection();
    }

    public boolean isConnected() {
        return dataSource != null && !dataSource.isClosed();
    }

    public boolean isFirstLogin(String uuid) {
        try (Connection connection = getConnection()) {
            String query = "SELECT COUNT(*) FROM hybrid_logins WHERE player_uuid = ?";
            try (java.sql.PreparedStatement statement = connection.prepareStatement(query)) {
                statement.setString(1, uuid);
                try (java.sql.ResultSet resultSet = statement.executeQuery()) {
                    if (resultSet.next()) {
                        return resultSet.getInt(1) == 0;
                    }
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("Error checking first login for UUID " + uuid + ": " + e.getMessage());
        }
        return false;
    }

    public void recordLogin(String uuid, String username) {
        try (Connection connection = getConnection()) {
            String databaseType = plugin.getConfigManager().getConfig().getString("DATABASE.TYPE").toUpperCase();
            long currentTime = System.currentTimeMillis();

            if (databaseType.equals("SQLITE")) {
                String query = "INSERT INTO hybrid_logins (player_uuid, username, first_login, last_login) VALUES (?, ?, ?, ?) " +
                              "ON CONFLICT(player_uuid) DO UPDATE SET username = excluded.username, last_login = excluded.last_login";
                try (java.sql.PreparedStatement statement = connection.prepareStatement(query)) {
                    statement.setString(1, uuid);
                    statement.setString(2, username);
                    statement.setLong(3, currentTime);
                    statement.setLong(4, currentTime);
                    statement.executeUpdate();
                }
            } else {
                String query = "INSERT INTO hybrid_logins (player_uuid, username, first_login, last_login) VALUES (?, ?, ?, ?) " +
                              "ON DUPLICATE KEY UPDATE username = VALUES(username), last_login = VALUES(last_login)";
                try (java.sql.PreparedStatement statement = connection.prepareStatement(query)) {
                    statement.setString(1, uuid);
                    statement.setString(2, username);
                    statement.setLong(3, currentTime);
                    statement.setLong(4, currentTime);
                    statement.executeUpdate();
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("Error recording login for UUID " + uuid + ": " + e.getMessage());
        }
    }

    public void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            plugin.getLogger().info("Closing database connection pool...");
            dataSource.close();
        }
    }
}
package club.netsafe.hybrid.core.manager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 10/09/25
 */

public class DatabaseInitializer {

    public static void initialize(DatabaseManager databaseManager) {
        createFriendsTable(databaseManager);
        createPlayerDataTale(databaseManager);
        createLoginsTable(databaseManager);
    }

    private static void createFriendsTable(DatabaseManager databaseManager) {
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "CREATE TABLE IF NOT EXISTS friends (" +
                             "player_uuid VARCHAR(36) NOT NULL, " +
                             "friend_uuid VARCHAR(36) NOT NULL, " +
                             "PRIMARY KEY (player_uuid, friend_uuid))" )) {
            statement.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    
    private static void createPlayerDataTale(DatabaseManager databaseManager) {
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "CREATE TABLE IF NOT EXISTS player_data (" +
                             "uuid VARCHAR(36) PRIMARY KEY NOT NULL, " +
                             "name VARCHAR(16) NOT NULL, " +
                             "last_online BIGINT, " +
                             "last_server VARCHAR(100))" )) {
            statement.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private static void createLoginsTable(DatabaseManager databaseManager) {
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "CREATE TABLE IF NOT EXISTS hybrid_logins (" +
                             "player_uuid VARCHAR(36) PRIMARY KEY NOT NULL, " +
                             "username VARCHAR(16) NOT NULL, " +
                             "first_login BIGINT NOT NULL, " +
                             "last_login BIGINT NOT NULL)" )) {
            statement.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
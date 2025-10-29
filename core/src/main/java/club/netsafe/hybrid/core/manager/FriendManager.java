package club.netsafe.hybrid.core.manager;

import club.netsafe.hybrid.core.HybridCore;
import club.netsafe.hybrid.core.objects.PlayerData;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import net.md_5.bungee.api.connection.ProxiedPlayer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 10/09/25
 */

public final class FriendManager {

    private final HybridCore plugin;
    private final ConcurrentHashMap<UUID, List<UUID>> friendsCache = new ConcurrentHashMap<>();
    private final Cache<UUID, List<UUID>> pendingRequests = CacheBuilder.newBuilder()
            .expireAfterWrite(10, TimeUnit.MINUTES)
            .build();
    private final Cache<UUID, PlayerData> playerDataCache = CacheBuilder.newBuilder()
            .expireAfterWrite(5, TimeUnit.MINUTES)
            .build();


    public FriendManager(HybridCore plugin) {
        this.plugin = plugin;
    }

    public void loadPlayer(ProxiedPlayer player) {
        UUID uuid = player.getUniqueId();
        CompletableFuture.runAsync(() -> {
            try (Connection connection = plugin.getDatabaseManager().getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "INSERT INTO player_data (uuid, name, last_online, last_server) VALUES (?, ?, ?, ?) " +
                                 "ON DUPLICATE KEY UPDATE name = ?, last_online = ?, last_server = ?")) {
                statement.setString(1, uuid.toString());
                statement.setString(2, player.getName());
                statement.setLong(3, System.currentTimeMillis());
                statement.setString(4, player.getServer().getInfo().getName());
                statement.setString(5, player.getName());
                statement.setLong(6, System.currentTimeMillis());
                statement.setString(7, player.getServer().getInfo().getName());
                statement.executeUpdate();
            } catch (SQLException e) {
                try (Connection connection = plugin.getDatabaseManager().getConnection();
                     PreparedStatement statement = connection.prepareStatement(
                             "INSERT OR REPLACE INTO player_data (uuid, name, last_online, last_server) VALUES (?, ?, ?, ?)")) {
                    statement.setString(1, uuid.toString());
                    statement.setString(2, player.getName());
                    statement.setLong(3, System.currentTimeMillis());
                    statement.setString(4, player.getServer().getInfo().getName());
                    statement.executeUpdate();
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
            }

            List<UUID> playerFriends = new ArrayList<>();
            try (Connection connection = plugin.getDatabaseManager().getConnection();
                 PreparedStatement statement = connection.prepareStatement("SELECT friend_uuid FROM friends WHERE player_uuid = ?")) {
                statement.setString(1, uuid.toString());
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        playerFriends.add(UUID.fromString(resultSet.getString("friend_uuid")));
                    }
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
            friendsCache.put(uuid, playerFriends);
        });
    }

    public void unloadPlayer(ProxiedPlayer player) {
        UUID uuid = player.getUniqueId();
        friendsCache.remove(uuid);
        CompletableFuture.runAsync(() -> {
            try (Connection connection = plugin.getDatabaseManager().getConnection();
                 PreparedStatement statement = connection.prepareStatement("UPDATE player_data SET last_online = ? WHERE uuid = ?")) {
                statement.setLong(1, System.currentTimeMillis());
                statement.setString(2, uuid.toString());
                statement.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        });
    }

    public CompletableFuture<PlayerData> getPlayerData(UUID uuid) {
        PlayerData cachedData = playerDataCache.getIfPresent(uuid);
        if (cachedData != null) {
            return CompletableFuture.completedFuture(cachedData);
        }
        return CompletableFuture.supplyAsync(() -> {
            try (Connection connection = plugin.getDatabaseManager().getConnection();
                 PreparedStatement statement = connection.prepareStatement("SELECT name, last_online, last_server FROM player_data WHERE uuid = ?")) {
                statement.setString(1, uuid.toString());
                try (ResultSet resultSet = statement.executeQuery()) {
                    if (resultSet.next()) {
                        String name = resultSet.getString("name");
                        long lastOnline = resultSet.getLong("last_online");
                        String lastServer = resultSet.getString("last_server");
                        PlayerData data = new PlayerData(uuid, name, lastOnline, lastServer);
                        playerDataCache.put(uuid, data);
                        return data;
                    }
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
            return null;
        });
    }


    public List<UUID> getFriends(UUID playerUuid) {
        return friendsCache.getOrDefault(playerUuid, new ArrayList<>());
    }

    public boolean areFriends(UUID playerUuid, UUID friendUuid) {
        return getFriends(playerUuid).contains(friendUuid);
    }

    public void sendFriendRequest(ProxiedPlayer sender, ProxiedPlayer receiver) {
        List<UUID> requests = pendingRequests.getIfPresent(receiver.getUniqueId());
        if (requests == null) {
            requests = new ArrayList<>();
        }
        if (!requests.contains(sender.getUniqueId())) {
            requests.add(sender.getUniqueId());
            pendingRequests.put(receiver.getUniqueId(), requests);
        }
    }

    public boolean hasPendingRequest(ProxiedPlayer receiver, ProxiedPlayer sender) {
        List<UUID> requests = pendingRequests.getIfPresent(receiver.getUniqueId());
        return requests != null && requests.contains(sender.getUniqueId());
    }

    public void acceptFriendRequest(ProxiedPlayer receiver, ProxiedPlayer sender) {
        List<UUID> requests = pendingRequests.getIfPresent(receiver.getUniqueId());
        if (requests != null) {
            requests.remove(sender.getUniqueId());
        }
        
        UUID receiverUuid = receiver.getUniqueId();
        UUID senderUuid = sender.getUniqueId();

        friendsCache.computeIfAbsent(receiverUuid, k -> new ArrayList<>()).add(senderUuid);
        friendsCache.computeIfAbsent(senderUuid, k -> new ArrayList<>()).add(receiverUuid);

        CompletableFuture.runAsync(() -> {
            try (Connection connection = plugin.getDatabaseManager().getConnection()) {
                connection.setAutoCommit(false);
                try (PreparedStatement stmt1 = connection.prepareStatement("INSERT INTO friends (player_uuid, friend_uuid) VALUES (?, ?)");
                     PreparedStatement stmt2 = connection.prepareStatement("INSERT INTO friends (player_uuid, friend_uuid) VALUES (?, ?)")) {

                    stmt1.setString(1, receiverUuid.toString());
                    stmt1.setString(2, senderUuid.toString());
                    stmt1.executeUpdate();

                    stmt2.setString(1, senderUuid.toString());
                    stmt2.setString(2, receiverUuid.toString());
                    stmt2.executeUpdate();
                    
                    connection.commit();
                } catch (SQLException e) {
                    connection.rollback();
                    e.printStackTrace();
                } finally {
                    connection.setAutoCommit(true);
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        });
    }

    public void denyFriendRequest(ProxiedPlayer receiver, ProxiedPlayer sender) {
        List<UUID> requests = pendingRequests.getIfPresent(receiver.getUniqueId());
        if (requests != null) {
            requests.remove(sender.getUniqueId());
        }
    }

    public void removeFriend(UUID removerUuid, UUID removedUuid) {
        friendsCache.getOrDefault(removerUuid, new ArrayList<>()).remove(removedUuid);
        friendsCache.getOrDefault(removedUuid, new ArrayList<>()).remove(removerUuid);

        CompletableFuture.runAsync(() -> {
            try (Connection connection = plugin.getDatabaseManager().getConnection()) {
                connection.setAutoCommit(false);
                try (PreparedStatement stmt1 = connection.prepareStatement("DELETE FROM friends WHERE player_uuid = ? AND friend_uuid = ?");
                     PreparedStatement stmt2 = connection.prepareStatement("DELETE FROM friends WHERE player_uuid = ? AND friend_uuid = ?")) {

                    stmt1.setString(1, removerUuid.toString());
                    stmt1.setString(2, removedUuid.toString());
                    stmt1.executeUpdate();

                    stmt2.setString(1, removedUuid.toString());
                    stmt2.setString(2, removerUuid.toString());
                    stmt2.executeUpdate();

                    connection.commit();
                } catch (SQLException e) {
                    connection.rollback();
                    e.printStackTrace();
                } finally {
                    connection.setAutoCommit(true);
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        });
    }
}
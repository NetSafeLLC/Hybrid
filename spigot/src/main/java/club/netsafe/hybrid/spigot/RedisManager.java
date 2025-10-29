package club.netsafe.hybrid.spigot;

import org.bukkit.configuration.file.FileConfiguration;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 20/09/25
 */

public class RedisManager {

    private final HybridSpigot plugin;
    private JedisPool jedisPool;
    private final String channel;

    public RedisManager(HybridSpigot plugin) {
        this.plugin = plugin;
        this.channel = plugin.getConfig().getString("REDIS.CHANNEL");
        connect();
    }

    private void connect() {
        FileConfiguration redisConfig = plugin.getConfig();
        String host = redisConfig.getString("REDIS.HOST");
        int port = redisConfig.getInt("REDIS.PORT");
        String password = redisConfig.getString("REDIS.PASSWORD");

        try {
            JedisPoolConfig poolConfig = new JedisPoolConfig();
            poolConfig.setMaxTotal(16);
            poolConfig.setMaxIdle(8);

            if (password != null && !password.isEmpty()) {
                jedisPool = new JedisPool(poolConfig, host, port, 2000, password);
            } else {
                jedisPool = new JedisPool(poolConfig, host, port, 2000);
            }
            plugin.getLogger().info("Successfully connected to Redis.");
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to connect to Redis: " + e.getMessage());
            jedisPool = null;
        }
    }

    public void publish(String message) {
        if (jedisPool == null || channel == null || channel.isEmpty()) {
            plugin.getLogger().warning("Redis not properly configured - skipping publish");
            return;
        }
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.publish(channel, message);
        } catch (Exception e) {
            plugin.getLogger().warning("Could not publish to Redis: " + e.getMessage());
        }
    }

    public String get(String key) {
        if (jedisPool == null) return null;
        try (Jedis jedis = jedisPool.getResource()) {
            return jedis.get(key);
        } catch (Exception e) {
            plugin.getLogger().warning("Could not read from Redis: " + e.getMessage());
            return null;
        }
    }

    public void del(String key) {
        if (jedisPool == null) return;
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.del(key);
        } catch (Exception e) {
            plugin.getLogger().warning("Could not delete from Redis: " + e.getMessage());
        }
    }

    public void close() {
        if (jedisPool != null && !jedisPool.isClosed()) {
            jedisPool.close();
        }
    }
}
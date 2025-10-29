package club.netsafe.hybrid.core.manager;

import club.netsafe.hybrid.core.HybridCore;
import club.netsafe.hybrid.core.objects.ServerStats;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import net.md_5.bungee.config.Configuration;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;
import redis.clients.jedis.JedisPubSub;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 10/09/25
 */

public class RedisManager {

    private final HybridCore plugin;
    private JedisPool jedisPool;

    public RedisManager(HybridCore plugin) {
        this.plugin = plugin;
        connect();
    }

    private void connect() {
        Configuration redisConfig = plugin.getConfigManager().getConfig().getSection("REDIS");
        String host = redisConfig.getString("HOST");
        int port = redisConfig.getInt("PORT");
        String password = redisConfig.getString("PASSWORD");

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

    public void startServerStatsSubscriber(ServerStatsManager statsManager) {
        if (jedisPool == null) return;
        String channel = plugin.getConfigManager().getConfig().getString("REDIS.CHANNEL");
        Gson gson = new Gson();

        new Thread(() -> {
            try (Jedis jedis = jedisPool.getResource()) {
                jedis.subscribe(new JedisPubSub() {
                    @Override
                    public void onMessage(String ch, String message) {
                        if (ch.equalsIgnoreCase(channel)) {
                            try {
                                ServerStats stats = gson.fromJson(message, ServerStats.class);
                                if (stats != null) {
                                    statsManager.updateStats(stats.getServerName(), stats);
                                }
                            } catch (JsonSyntaxException e) {
                                plugin.getLogger().warning("Received malformed JSON in Redis channel: " + message);
                            }
                        }
                    }
                }, channel);
            } catch (Exception e) {
                plugin.getLogger().severe("Redis subscription failed: " + e.getMessage());
            }
        }, "Hybrid-Stats-Subscriber").start();
    }

    public void setex(String key, long seconds, String value) {
        if (jedisPool == null) return;
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.setex(key, seconds, value);
        } catch (Exception e) {
            plugin.getLogger().warning("Could not write to Redis: " + e.getMessage());
        }
    }

    public String get(String key) {
        if (jedisPool == null) return null;
        try (Jedis jedis = jedisPool.getResource()) {
            return jedis.get(key);
        }
    }

    public void del(String key) {
        if (jedisPool == null) return;
        try (Jedis jedis = jedisPool.getResource()) {
            jedis.del(key);
        }
    }

    public void close() {
        if (jedisPool != null && !jedisPool.isClosed()) {
            jedisPool.close();
        }
    }
}
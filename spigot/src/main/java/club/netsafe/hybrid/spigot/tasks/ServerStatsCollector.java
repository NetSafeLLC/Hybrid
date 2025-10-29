package club.netsafe.hybrid.spigot.tasks;

import club.netsafe.hybrid.spigot.HybridSpigot;
import com.google.gson.Gson;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitRunnable;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 20/09/25
 */

public class ServerStatsCollector extends BukkitRunnable {

    private final HybridSpigot plugin;
    private final Gson gson = new Gson();
    private final String serverName;

    public ServerStatsCollector(HybridSpigot plugin) {
        this.plugin = plugin;
        this.serverName = plugin.getConfig().getString("SERVER_NAME");
    }

    @Override
    public void run() {
        if (plugin.getRedisManager() == null) {
            return;
        }

        Map<String, Object> stats = new HashMap<>();
        stats.put("serverName", serverName);
        stats.put("tps", getRecentTps());
        stats.put("usedMemory", (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024 * 1024));
        stats.put("maxMemory", Runtime.getRuntime().maxMemory() / (1024 * 1024));
        stats.put("plugins", getPluginList());

        String jsonStats = gson.toJson(stats);
        plugin.getRedisManager().publish(jsonStats);
    }

    private List<String> getPluginList() {
        return Arrays.stream(Bukkit.getPluginManager().getPlugins())
                .map(plugin -> plugin.getDescription().getName() + " v" + plugin.getDescription().getVersion())
                .collect(Collectors.toList());
    }

    private double getRecentTps() {
        try {
            Object tpsArray = Bukkit.class.getMethod("getTPS").invoke(null);
            return ((double[]) tpsArray)[0];
        } catch (Exception e) {
        }

        try {
            Object server = Bukkit.getServer();
            Field tpsField = server.getClass().getDeclaredField("recentTps");
            tpsField.setAccessible(true);
            double[] tps = (double[]) tpsField.get(server);
            return tps[0];
        } catch (Exception e) {
            return 20.0;
        }
    }
}
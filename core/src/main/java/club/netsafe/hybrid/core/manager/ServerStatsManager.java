package club.netsafe.hybrid.core.manager;

import club.netsafe.hybrid.core.objects.ServerStats;

import java.util.Collection;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 10/09/25
 */

public class ServerStatsManager {

    private final ConcurrentHashMap<String, ServerStats> statsCache = new ConcurrentHashMap<>();

    public void updateStats(String serverName, ServerStats stats) {
        statsCache.put(serverName.toLowerCase(), stats);
    }

    public ServerStats getStats(String serverName) {
        return statsCache.get(serverName.toLowerCase());
    }

    public Collection<ServerStats> getAllStats() {
        return statsCache.values();
    }
}
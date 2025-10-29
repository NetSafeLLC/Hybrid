package club.netsafe.hybrid.core.objects;

import java.util.List;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 10/09/25
 */

public class ServerStats {
    private final String serverName;
    private final double tps;
    private final long usedMemory;
    private final long maxMemory;
    private final List<String> plugins;
    private final long lastUpdate;

    public ServerStats(String serverName, double tps, long usedMemory, long maxMemory, List<String> plugins) {
        this.serverName = serverName;
        this.tps = tps;
        this.usedMemory = usedMemory;
        this.maxMemory = maxMemory;
        this.plugins = plugins;
        this.lastUpdate = System.currentTimeMillis();
    }

    public String getServerName() {
        return serverName;
    }

    public double getTps() {
        return tps;
    }

    public long getUsedMemory() {
        return usedMemory;
    }

    public long getMaxMemory() {
        return maxMemory;
    }

    public List<String> getPlugins() {
        return plugins;
    }

    public boolean isOnline() {
        return (System.currentTimeMillis() - lastUpdate) < 15000;
    }
}
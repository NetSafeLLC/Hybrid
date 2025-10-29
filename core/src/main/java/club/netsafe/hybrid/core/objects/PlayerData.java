package club.netsafe.hybrid.core.objects;

import java.util.UUID;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 10/09/25
 */

public class PlayerData {
    private final UUID uuid;
    private final String name;
    private final long lastOnline;
    private final String lastServer;

    public PlayerData(UUID uuid, String name, long lastOnline, String lastServer) {
        this.uuid = uuid;
        this.name = name;
        this.lastOnline = lastOnline;
        this.lastServer = lastServer;
    }

    public UUID getUuid() {
        return uuid;
    }

    public String getName() {
        return name;
    }

    public long getLastOnline() {
        return lastOnline;
    }

    public String getLastServer() {
        return lastServer;
    }
}
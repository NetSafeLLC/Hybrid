package club.netsafe.hybrid.core.listener;

import club.netsafe.hybrid.core.HybridCore;
import net.md_5.bungee.api.event.ServerConnectEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;

import java.util.UUID;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 10/09/25
 */

public class SecurityListener implements Listener {

    private final HybridCore plugin;

    public SecurityListener(HybridCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onServerConnect(ServerConnectEvent event) {
        if (event.getReason() == ServerConnectEvent.Reason.JOIN_PROXY) {
            String token = UUID.randomUUID().toString();
            String key = "hybrid:security:" + event.getPlayer().getUniqueId().toString();
            plugin.getRedisManager().setex(key, 10, token);
        }
    }
}
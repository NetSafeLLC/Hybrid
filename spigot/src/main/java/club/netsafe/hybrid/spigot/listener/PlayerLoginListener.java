package club.netsafe.hybrid.spigot.listener;

import club.netsafe.hybrid.spigot.HybridSpigot;
import org.bukkit.ChatColor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 20/09/25
 */

public class PlayerLoginListener implements Listener {

    private final HybridSpigot plugin;

    public PlayerLoginListener(HybridSpigot plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (!plugin.getConfig().getBoolean("SECURITY.ENABLED")) {
            return;
        }

        String key = "hybrid:security:" + event.getUniqueId().toString();
        String token = plugin.getRedisManager().get(key);

        if (token == null) {
            String kickMessage = ChatColor.translateAlternateColorCodes('&', 
                plugin.getConfig().getString("SECURITY.KICK_MESSAGE"));
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, kickMessage);
            return;
        }

        plugin.getRedisManager().del(key);
    }
}
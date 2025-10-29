package club.netsafe.hybrid.core.listener;

import club.netsafe.hybrid.core.HybridCore;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.event.PreLoginEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;

import java.util.List;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 10/09/25
 */

public class MaintenanceListener implements Listener {

    @EventHandler
    public void onPreLogin(PreLoginEvent event) {
        if (HybridCore.getInstance().getConfigManager().getConfig().getBoolean("MAINTENANCE.ENABLED")) {
            String playerName = event.getConnection().getName();
            List<String> whitelistedPlayers = HybridCore.getInstance().getConfigManager().getConfig().getStringList("MAINTENANCE.WHITELISTED_PLAYERS");

            if (!whitelistedPlayers.contains(playerName)) {
                event.setCancelled(true);
                List<String> messageList = HybridCore.getInstance().getConfigManager().getConfig().getStringList("MAINTENANCE.MESSAGE");
                String message = String.join("\n", messageList);
                event.setCancelReason(new TextComponent(message.replace("&", "§")));
            }
        }
    }
}
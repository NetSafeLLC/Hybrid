package club.netsafe.hybrid.core.listener;

import club.netsafe.hybrid.core.HybridCore;
import club.netsafe.hybrid.core.util.MessageUtils;
import net.md_5.bungee.api.ServerPing;
import net.md_5.bungee.api.event.ProxyPingEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 10/09/25
 */

public class ServerListListener implements Listener {

    private final HybridCore plugin;

    public ServerListListener(HybridCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onProxyPing(ProxyPingEvent event) {
        ServerPing ping = event.getResponse();
        if (plugin.getConfigManager().getConfig().getBoolean("MOTD.ENABLED")) {
            String line1 = plugin.getConfigManager().getConfig().getString("MOTD.LINE1");
            String line2 = plugin.getConfigManager().getConfig().getString("MOTD.LINE2");
            ping.setDescriptionComponent(new net.md_5.bungee.api.chat.TextComponent(MessageUtils.color(line1 + "\n" + line2)));
        }

        if (plugin.getConfigManager().getConfig().getBoolean("MAINTENANCE.ENABLED")) {
            ping.setVersion(new ServerPing.Protocol(MessageUtils.color(plugin.getConfigManager().getConfig().getString("MAINTENANCE.PROTOCOL_MESSAGE")), -1));
        }
    }
}
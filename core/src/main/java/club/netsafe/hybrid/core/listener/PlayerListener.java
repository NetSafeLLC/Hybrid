package club.netsafe.hybrid.core.listener;

import club.netsafe.hybrid.core.HybridCore;
import club.netsafe.hybrid.core.manager.ConfigManager;
import club.netsafe.hybrid.core.util.MessageUtils;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.config.ServerInfo;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.event.PlayerDisconnectEvent;
import net.md_5.bungee.api.event.PostLoginEvent;
import net.md_5.bungee.api.event.ServerSwitchEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 10/09/25
 */

public class PlayerListener implements Listener {

    private final HybridCore plugin;

    public PlayerListener(HybridCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPostLogin(PostLoginEvent event) {
        plugin.getFriendManager().loadPlayer(event.getPlayer());
    }

    @EventHandler
    public void onServerSwitch(ServerSwitchEvent event) {
        plugin.getFriendManager().loadPlayer(event.getPlayer());

        ProxiedPlayer player = event.getPlayer();
        ServerInfo currentServer = player.getServer().getInfo();
        ConfigManager configManager = plugin.getConfigManager();

        plugin.getFriendManager().getFriends(player.getUniqueId()).forEach(friendUuid -> {
            ProxiedPlayer friendPlayer = ProxyServer.getInstance().getPlayer(friendUuid);
            if (friendPlayer != null && friendPlayer.getServer().getInfo().equals(currentServer)) {
                String message = configManager.getMessage("COMMANDS.FRIEND.FRIEND_JOINED_YOUR_SERVER")
                                              .replace("%friend%", player.getName());
                MessageUtils.sendMessage(friendPlayer, message);
            }
        });
    }

    @EventHandler
    public void onPlayerDisconnect(PlayerDisconnectEvent event) {
        plugin.getFriendManager().unloadPlayer(event.getPlayer());

        if (plugin.getPartyManager() != null) {
            plugin.getPartyManager().removePartyChatMode(event.getPlayer().getUniqueId());
            plugin.getPartyManager().handlePlayerDisconnect(event.getPlayer());
        }
    }
}
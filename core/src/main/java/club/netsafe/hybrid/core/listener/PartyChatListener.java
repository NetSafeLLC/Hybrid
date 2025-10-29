package club.netsafe.hybrid.core.listener;

import club.netsafe.hybrid.core.HybridCore;
import club.netsafe.hybrid.core.manager.ConfigManager;
import club.netsafe.hybrid.core.manager.PartyManager;
import club.netsafe.hybrid.core.party.Party;
import club.netsafe.hybrid.core.util.MessageUtils;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.event.ChatEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;
import net.md_5.bungee.event.EventPriority;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 10/09/25
 */

public class PartyChatListener implements Listener {

    private final HybridCore plugin;

    public PartyChatListener(HybridCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(ChatEvent event) {
        if (event.isCommand() || !(event.getSender() instanceof ProxiedPlayer)) {
            return;
        }

        ProxiedPlayer player = (ProxiedPlayer) event.getSender();
        PartyManager partyManager = plugin.getPartyManager();
        ConfigManager configManager = plugin.getConfigManager();

        if (partyManager.isInPartyChatMode(player.getUniqueId())) {
            Party party = partyManager.getPlayerParty(player);
            if (party == null) {
                MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.NOT_IN_PARTY"));
                partyManager.removePartyChatMode(player.getUniqueId());
                return;
            }

            event.setCancelled(true);
            String message = event.getMessage();
            String formattedMessage = configManager.getMessage("COMMANDS.PARTY.CHAT_FORMAT")
                    .replace("%player%", player.getName())
                    .replace("%message%", message);
            party.broadcast(formattedMessage);
        }
    }
}
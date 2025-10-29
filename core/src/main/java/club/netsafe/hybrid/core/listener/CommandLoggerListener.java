package club.netsafe.hybrid.core.listener;

import club.netsafe.hybrid.core.HybridCore;
import club.netsafe.hybrid.core.manager.CommandLoggerManager;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.event.ChatEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;
import net.md_5.bungee.event.EventPriority;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 21/09/25
 */

public class CommandLoggerListener implements Listener {

    private final HybridCore plugin;

    public CommandLoggerListener(HybridCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(ChatEvent event) {
        if (event.isCancelled()) {
            return;
        }

        String message = event.getMessage();
        if (!message.startsWith("/")) {
            return;
        }

        CommandSender sender = (CommandSender) event.getSender();
        CommandLoggerManager loggerManager = plugin.getCommandLoggerManager();

        if (loggerManager == null || !loggerManager.isEnabled()) {
            return;
        }

        if (sender instanceof ProxiedPlayer) {
            ProxiedPlayer player = (ProxiedPlayer) sender;
            if (player.getServer() != null) {
                return;
            }
        }

        String[] parts = message.substring(1).split(" ");
        String command = parts[0];
        String[] args = new String[parts.length - 1];
        System.arraycopy(parts, 1, args, 0, args.length);

        loggerManager.logCommand(sender, command, args);
    }
}
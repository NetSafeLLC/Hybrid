package club.netsafe.hybrid.core.listener;

import club.netsafe.hybrid.core.HybridCore;
import club.netsafe.hybrid.core.manager.CommandLoggerManager;
import net.md_5.bungee.api.event.PluginMessageEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 21/09/25
 */

public class BungeeCordCommandLoggerListener implements Listener {

    private final HybridCore plugin;

    public BungeeCordCommandLoggerListener(HybridCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPluginMessage(PluginMessageEvent event) {
        if (!event.getTag().equals("BungeeCord")) {
            return;
        }

        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(event.getData()));
            String subchannel = in.readUTF();

            if (subchannel.equals("CommandLog")) {
                String playerName = in.readUTF();
                String uuid = in.readUTF();
                String serverName = in.readUTF();
                String command = in.readUTF();
                int argsLength = in.readInt();
                String[] args = new String[argsLength];
                for (int i = 0; i < argsLength; i++) {
                    args[i] = in.readUTF();
                }

                CommandLoggerManager loggerManager = plugin.getCommandLoggerManager();
                if (loggerManager != null) {
                    loggerManager.logCommandFromSpigot(playerName, uuid, serverName, command, args);
                }
            }
        } catch (IOException e) {
            plugin.getLogger().warning("Error processing command log message from Spigot: " + e.getMessage());
        }
    }
}
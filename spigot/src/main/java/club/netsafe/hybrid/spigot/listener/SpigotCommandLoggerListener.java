package club.netsafe.hybrid.spigot.listener;

import club.netsafe.hybrid.spigot.HybridSpigot;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.server.ServerCommandEvent;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 21/09/25
 */

public class SpigotCommandLoggerListener implements Listener {

    private final HybridSpigot plugin;

    public SpigotCommandLoggerListener(HybridSpigot plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        if (event.isCancelled()) {
            return;
        }

        if (!plugin.getConfig().getBoolean("COMMAND_LOGGER.ENABLED")) {
            return;
        }

        Player player = event.getPlayer();
        String message = event.getMessage();

        String[] parts = message.substring(1).split(" ");
        String command = parts[0];
        String[] args = new String[parts.length - 1];
        System.arraycopy(parts, 1, args, 0, args.length);

        sendCommandLogToBungee(player.getName(), player.getUniqueId().toString(), command, args);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onConsoleCommand(ServerCommandEvent event) {
        String command = event.getCommand();
        String[] parts = command.split(" ");
        String cmd = parts[0];
        String[] args = new String[parts.length - 1];
        System.arraycopy(parts, 1, args, 0, args.length);

        sendCommandLogToBungee("Console", "console", cmd, args);
    }

    private void sendCommandLogToBungee(String playerName, String uuid, String command, String[] args) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            DataOutputStream dos = new DataOutputStream(baos);

            dos.writeUTF("CommandLog");
            dos.writeUTF(playerName);
            dos.writeUTF(uuid);
            dos.writeUTF(getServerName());
            dos.writeUTF(command);
            dos.writeInt(args.length);
            for (String arg : args) {
                dos.writeUTF(arg);
            }

            if (!plugin.getServer().getOnlinePlayers().isEmpty()) {
                Player firstPlayer = plugin.getServer().getOnlinePlayers().iterator().next();
                firstPlayer.sendPluginMessage(plugin, "BungeeCord", baos.toByteArray());
            }

        } catch (IOException e) {
            plugin.getLogger().warning("Error sending command log to BungeeCord: " + e.getMessage());
        }
    }

    private String getServerName() {
        String serverName = plugin.getConfig().getString("SERVER_NAME");
        if (serverName == null || serverName.isEmpty()) {
            serverName = plugin.getServer().getServerName();
            if (serverName == null || serverName.isEmpty()) {
                serverName = "Spigot-" + plugin.getServer().getPort();
            }
        }
        return serverName;
    }
}
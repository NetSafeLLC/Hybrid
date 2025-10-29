package club.netsafe.hybrid.spigot.listener;

import club.netsafe.hybrid.spigot.HybridSpigot;
import club.netsafe.hybrid.spigot.manager.CaptchaMapManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 21/09/25
 */

public class CaptchaListener implements Listener, PluginMessageListener {

    private final HybridSpigot plugin;
    private final CaptchaMapManager mapManager;

    public CaptchaListener(HybridSpigot plugin) {
        this.plugin = plugin;
        this.mapManager = new CaptchaMapManager(plugin);
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        if (!channel.equals("BungeeCord")) {
            return;
        }

        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(message));
            String subchannel = in.readUTF();

            if (subchannel.equals("CaptchaPaper")) {
                String code = in.readUTF();
                mapManager.giveCaptchaMap(player, code);
            }
        } catch (IOException e) {
            plugin.getLogger().warning("Error processing plugin message: " + e.getMessage());
        }
    }

    @EventHandler
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();

        if (mapManager.hasCode(player)) {
            String playerCode = mapManager.getPlayerCode(player);
            String message = event.getMessage().trim();

            event.setCancelled(true);

            if (message.equalsIgnoreCase(playerCode)) {
                mapManager.removePlayerCode(player);
                player.getInventory().clear();
                player.sendMessage("§a§lCAPTCHA COMPLETADO! §7Verificación exitosa.");

                sendCaptchaResult(player, true);
            } else {
                player.sendMessage("§c§lCAPTCHA INCORRECTO! §7Intenta nuevamente.");
                player.sendMessage("§7El código correcto es: §a" + playerCode);
            }
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (mapManager.hasCode(player)) {
            mapManager.removePlayerCode(player);
        }
    }

    private void sendCaptchaResult(Player player, boolean success) {
        try {
            java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
            java.io.DataOutputStream dos = new java.io.DataOutputStream(baos);

            dos.writeUTF("Forward");
            dos.writeUTF("ALL");
            dos.writeUTF("CaptchaResult");

            java.io.ByteArrayOutputStream msgBytes = new java.io.ByteArrayOutputStream();
            java.io.DataOutputStream msgOut = new java.io.DataOutputStream(msgBytes);
            msgOut.writeUTF(player.getName());
            msgOut.writeBoolean(success);

            dos.writeShort(msgBytes.toByteArray().length);
            dos.write(msgBytes.toByteArray());

            player.sendPluginMessage(plugin, "BungeeCord", baos.toByteArray());
        } catch (IOException e) {
            plugin.getLogger().warning("Error sending captcha result: " + e.getMessage());
        }
    }

    public CaptchaMapManager getMapManager() {
        return mapManager;
    }
}
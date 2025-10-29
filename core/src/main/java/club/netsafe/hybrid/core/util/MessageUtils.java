package club.netsafe.hybrid.core.util;

import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.connection.ProxiedPlayer;

import java.util.List;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 10/09/25
 */

public class MessageUtils {

    public static String color(String text) {
        return text.replace("&", "§");
    }

    public static void sendMessage(CommandSender sender, String message) {
        if (message == null || message.isEmpty()) {
            return;
        }
        sender.sendMessage(new TextComponent(color(message)));
    }

    public static void sendMessage(CommandSender sender, List<String> messages) {
        for (String message : messages) {
            sendMessage(sender, message);
        }
    }

    public static void broadcast(String message) {
        for (ProxiedPlayer player : net.md_5.bungee.api.ProxyServer.getInstance().getPlayers()) {
            sendMessage(player, message);
        }
    }

    public static void broadcast(List<String> messages) {
        for (String message : messages) {
            broadcast(message);
        }
    }
}
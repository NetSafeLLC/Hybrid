package club.netsafe.hybrid.core.commands;

import club.netsafe.hybrid.core.HybridCore;
import club.netsafe.hybrid.core.manager.ConfigManager;
import club.netsafe.hybrid.core.manager.ModerationManager;
import club.netsafe.hybrid.core.util.MessageUtils;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Command;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 21/09/25
 */

public class HelpopCommand extends Command {

    private final HybridCore plugin;

    public HelpopCommand(HybridCore plugin) {
        super("helpop", null, "helpme", "staffhelp");
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        ConfigManager configManager = plugin.getConfigManager();

        if (!configManager.getConfig().getBoolean("HELPOP.ENABLED", true)) {
            return;
        }

        if (!(sender instanceof ProxiedPlayer)) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.PLAYER_ONLY"));
            return;
        }

        ProxiedPlayer player = (ProxiedPlayer) sender;
        ModerationManager moderationManager = plugin.getModerationManager();

        String permissionCheck = configManager.getConfig().getString("HELPOP.PERMISSION_CHECK");
        String permission = configManager.getConfig().getString("PERMISSIONS.HELPOP");

        if (!moderationManager.hasPermission(player, permission, permissionCheck)) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.NO_PERMISSION"));
            return;
        }

        if (args.length == 0) {
            MessageUtils.sendMessage(player, configManager.getMessageList("COMMANDS.HELPOP.HELP"));
            return;
        }

        if (!moderationManager.canUseHelpop(player)) {
            long remaining = moderationManager.getHelpopCooldownRemaining(player);
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.HELPOP.COOLDOWN")
                    .replace("%time%", String.valueOf(remaining)));
            return;
        }

        if (moderationManager.getStaffOnlineCount() == 0) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.HELPOP.NO_STAFF_ONLINE"));
            return;
        }

        String message = String.join(" ", args);
        String serverName = player.getServer() != null ? player.getServer().getInfo().getName() : "Unknown";

        moderationManager.setHelpopCooldown(player);

        MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.HELPOP.SENT")
                .replace("%message%", message));

        String staffPermission = configManager.getConfig().getString("HELPOP.STAFF_PERMISSION");
        String staffMessage = configManager.getMessage("COMMANDS.HELPOP.RECEIVED")
                .replace("%player%", player.getName())
                .replace("%server%", serverName)
                .replace("%message%", message);

        for (ProxiedPlayer staff : ProxyServer.getInstance().getPlayers()) {
            if (staff.hasPermission(staffPermission)) {
                MessageUtils.sendMessage(staff, staffMessage);
            }
        }

        if (configManager.getConfig().getBoolean("HELPOP.LOG_MESSAGES")) {
            plugin.getLogger().info("[HELPOP] " + player.getName() + " (" + serverName + "): " + message);
        }

        if (permissionCheck.equalsIgnoreCase("SPIGOT") && player.getServer() != null) {
            sendHelpopToSpigot(player, message);
        }
    }

    private void sendHelpopToSpigot(ProxiedPlayer player, String message) {
        try {
            java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
            java.io.DataOutputStream dos = new java.io.DataOutputStream(baos);
            dos.writeUTF("HelpopMessage");
            dos.writeUTF(player.getName());
            dos.writeUTF(message);
            player.getServer().getInfo().sendData("BungeeCord", baos.toByteArray());
        } catch (Exception e) {
            plugin.getLogger().warning("Error sending helpop to spigot: " + e.getMessage());
        }
    }
}
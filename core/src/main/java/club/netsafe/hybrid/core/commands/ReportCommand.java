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

public class ReportCommand extends Command {

    private final HybridCore plugin;

    public ReportCommand(HybridCore plugin) {
        super("report", null, "reportar");
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        ConfigManager configManager = plugin.getConfigManager();

        if (!configManager.getConfig().getBoolean("REPORT.ENABLED", true)) {
            return;
        }

        if (!(sender instanceof ProxiedPlayer)) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.PLAYER_ONLY"));
            return;
        }

        ProxiedPlayer player = (ProxiedPlayer) sender;
        ModerationManager moderationManager = plugin.getModerationManager();

        String permissionCheck = configManager.getConfig().getString("REPORT.PERMISSION_CHECK");
        String permission = configManager.getConfig().getString("PERMISSIONS.REPORT");

        if (!moderationManager.hasPermission(player, permission, permissionCheck)) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.NO_PERMISSION"));
            return;
        }

        if (args.length < 2) {
            MessageUtils.sendMessage(player, configManager.getMessageList("COMMANDS.REPORT.HELP"));
            return;
        }

        String targetName = args[0];
        String reason = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length));

        if (targetName.equalsIgnoreCase(player.getName())) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.REPORT.CANNOT_REPORT_SELF"));
            return;
        }

        if (!moderationManager.canUseReport(player)) {
            long remaining = moderationManager.getReportCooldownRemaining(player);
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.REPORT.COOLDOWN")
                    .replace("%time%", String.valueOf(remaining)));
            return;
        }

        ProxiedPlayer target = ProxyServer.getInstance().getPlayer(targetName);
        if (target == null) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.REPORT.PLAYER_NOT_FOUND"));
            return;
        }

        if (!moderationManager.canReportPlayer(player, targetName)) {
            if (configManager.getConfig().getBoolean("REPORT.ANTI_SPAM")) {
                int maxReports = configManager.getConfig().getInt("REPORT.MAX_REPORTS_PER_HOUR");
                MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.REPORT.SPAM_PROTECTION")
                        .replace("%max%", String.valueOf(maxReports)));
            } else {
                MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.REPORT.ALREADY_REPORTED"));
            }
            return;
        }

        if (moderationManager.getStaffOnlineCount() == 0) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.REPORT.NO_STAFF_ONLINE"));
            return;
        }

        String serverName = player.getServer() != null ? player.getServer().getInfo().getName() : "Unknown";
        String targetServer = target.getServer() != null ? target.getServer().getInfo().getName() : "Unknown";

        moderationManager.setReportCooldown(player);
        moderationManager.recordReport(player, targetName);

        MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.REPORT.SENT")
                .replace("%target%", target.getName())
                .replace("%reason%", reason));

        String staffPermission = configManager.getConfig().getString("REPORT.STAFF_PERMISSION");
        String staffMessage = configManager.getMessage("COMMANDS.REPORT.RECEIVED")
                .replace("%reporter%", player.getName())
                .replace("%target%", target.getName())
                .replace("%server%", targetServer)
                .replace("%reason%", reason);

        for (ProxiedPlayer staff : ProxyServer.getInstance().getPlayers()) {
            if (staff.hasPermission(staffPermission)) {
                MessageUtils.sendMessage(staff, staffMessage);
            }
        }

        if (configManager.getConfig().getBoolean("REPORT.LOG_REPORTS")) {
            plugin.getLogger().info("[REPORT] " + player.getName() + " (" + serverName + ") reported " +
                                  target.getName() + " (" + targetServer + "): " + reason);
        }

        if (permissionCheck.equalsIgnoreCase("SPIGOT") && player.getServer() != null) {
            sendReportToSpigot(player, target.getName(), reason);
        }
    }

    private void sendReportToSpigot(ProxiedPlayer reporter, String target, String reason) {
        try {
            java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
            java.io.DataOutputStream dos = new java.io.DataOutputStream(baos);
            dos.writeUTF("ReportMessage");
            dos.writeUTF(reporter.getName());
            dos.writeUTF(target);
            dos.writeUTF(reason);
            reporter.getServer().getInfo().sendData("BungeeCord", baos.toByteArray());
        } catch (Exception e) {
            plugin.getLogger().warning("Error sending report to spigot: " + e.getMessage());
        }
    }
}
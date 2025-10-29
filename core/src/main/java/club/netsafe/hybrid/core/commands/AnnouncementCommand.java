package club.netsafe.hybrid.core.commands;

import club.netsafe.hybrid.core.HybridCore;
import club.netsafe.hybrid.core.manager.AnnouncementManager;
import club.netsafe.hybrid.core.manager.ConfigManager;
import club.netsafe.hybrid.core.util.MessageUtils;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.plugin.Command;

import java.util.List;
import java.util.StringJoiner;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 21/09/25
 */

public class AnnouncementCommand extends Command {

    private final HybridCore plugin;

    public AnnouncementCommand(HybridCore plugin) {
        super("announcement", "hybrid.command.announcement", "announce", "announcements");
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        ConfigManager configManager = plugin.getConfigManager();
        AnnouncementManager announcementManager = plugin.getAnnouncementManager();

        if (args.length == 0) {
            MessageUtils.sendMessage(sender, configManager.getMessageList("COMMANDS.ANNOUNCEMENT.HELP"));
            return;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "reload":
                handleReload(sender, announcementManager, configManager);
                break;
            case "toggle":
                handleToggle(sender, announcementManager, configManager);
                break;
            case "status":
                handleStatus(sender, announcementManager, configManager);
                break;
            case "list":
                handleList(sender, announcementManager, configManager);
                break;
            case "send":
                handleSend(sender, args, announcementManager, configManager);
                break;
            case "broadcast":
                handleBroadcast(sender, args, announcementManager, configManager);
                break;
            case "help":
                MessageUtils.sendMessage(sender, configManager.getMessageList("COMMANDS.ANNOUNCEMENT.HELP"));
                break;
            default:
                MessageUtils.sendMessage(sender, configManager.getMessageList("COMMANDS.ANNOUNCEMENT.HELP"));
                break;
        }
    }

    private void handleReload(CommandSender sender, AnnouncementManager announcementManager, ConfigManager configManager) {
        announcementManager.reload();
        MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.ANNOUNCEMENT.RELOADED"));
    }

    private void handleToggle(CommandSender sender, AnnouncementManager announcementManager, ConfigManager configManager) {
        announcementManager.toggle();
        if (announcementManager.isEnabled()) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.ANNOUNCEMENT.ENABLED"));
        } else {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.ANNOUNCEMENT.DISABLED"));
        }
    }

    private void handleStatus(CommandSender sender, AnnouncementManager announcementManager, ConfigManager configManager) {
        String status = announcementManager.isEnabled() ?
            configManager.getMessage("COMMANDS.ANNOUNCEMENT.STATUS_ENABLED") :
            configManager.getMessage("COMMANDS.ANNOUNCEMENT.STATUS_DISABLED");

        String interval = String.valueOf(announcementManager.getCurrentInterval());
        String count = String.valueOf(announcementManager.getTotalAnnouncements());

        for (String line : configManager.getMessageList("COMMANDS.ANNOUNCEMENT.STATUS")) {
            String message = line
                    .replace("%status%", status)
                    .replace("%interval%", interval)
                    .replace("%count%", count);
            MessageUtils.sendMessage(sender, message);
        }
    }

    private void handleList(CommandSender sender, AnnouncementManager announcementManager, ConfigManager configManager) {
        int totalAnnouncements = announcementManager.getTotalAnnouncements();

        if (totalAnnouncements == 0) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.ANNOUNCEMENT.NO_ANNOUNCEMENTS"));
            return;
        }

        MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.ANNOUNCEMENT.LIST_HEADER"));

        for (int i = 1; i <= totalAnnouncements; i++) {
            List<String> announcementLines = configManager.getMessageList("ANNOUNCEMENTS.MESSAGES." + i);

            MessageUtils.sendMessage(sender, "&8&m------------------------");
            MessageUtils.sendMessage(sender, "&b&lAnuncio #" + i + ":");

            for (String line : announcementLines) {
                if (!line.trim().isEmpty()) {
                    MessageUtils.sendMessage(sender, "  " + line);
                }
            }
        }

        MessageUtils.sendMessage(sender, "&8&m------------------------");
    }

    private void handleSend(CommandSender sender, String[] args, AnnouncementManager announcementManager, ConfigManager configManager) {
        if (args.length < 2) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.ANNOUNCEMENT.SEND_USAGE"));
            return;
        }

        announcementManager.broadcastNextAnnouncement();
        MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.ANNOUNCEMENT.SENT"));
    }

    private void handleBroadcast(CommandSender sender, String[] args, AnnouncementManager announcementManager, ConfigManager configManager) {
        if (args.length < 2) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.ANNOUNCEMENT.BROADCAST_USAGE"));
            return;
        }

        StringJoiner message = new StringJoiner(" ");
        for (int i = 1; i < args.length; i++) {
            message.add(args[i]);
        }

        String customMessage = message.toString();
        announcementManager.broadcastCustomAnnouncement(customMessage);

        MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.ANNOUNCEMENT.BROADCASTED")
                .replace("%message%", message.toString()));
    }
}
package club.netsafe.hybrid.core.commands;

import club.netsafe.hybrid.core.HybridCore;
import club.netsafe.hybrid.core.manager.ConfigManager;
import club.netsafe.hybrid.core.util.MessageUtils;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.plugin.Command;

import java.util.List;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 10/09/25
 */

public class MaintenanceCommand extends Command {

    private final HybridCore plugin;

    public MaintenanceCommand(HybridCore plugin) {
        super("maintenance");
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        ConfigManager configManager = plugin.getConfigManager();
        if (!sender.hasPermission(configManager.getConfig().getString("PERMISSIONS.MAINTENANCE"))) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.NO_PERMISSION"));
            return;
        }

        if (args.length == 0) {
            MessageUtils.sendMessage(sender, configManager.getMessageList("COMMANDS.MAINTENANCE.USAGE"));
            return;
        }

        if (args[0].equalsIgnoreCase("on")) {
            String message = "Maintenance enabled";
            if (args.length > 1) {
                StringBuilder sb = new StringBuilder();
                for (int i = 1; i < args.length; i++) {
                    sb.append(args[i]).append(" ");
                }
                message = sb.toString().trim();
            }
            configManager.getConfig().set("MAINTENANCE.ENABLED", true);
            configManager.getConfig().set("MAINTENANCE.MESSAGE", message);
            configManager.saveConfig();
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.MAINTENANCE.ENABLED"));
        } else if (args[0].equalsIgnoreCase("off")) {
            configManager.getConfig().set("MAINTENANCE.ENABLED", false);
            configManager.saveConfig();
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.MAINTENANCE.DISABLED"));
        } else if (args[0].equalsIgnoreCase("add")) {
            if (args.length < 2) {
                MessageUtils.sendMessage(sender, configManager.getMessageList("COMMANDS.MAINTENANCE.USAGE"));
                return;
            }
            String playerName = args[1];
            List<String> whitelistedPlayers = configManager.getConfig().getStringList("MAINTENANCE.WHITELISTED_PLAYERS");
            if (whitelistedPlayers.stream().anyMatch(p -> p.equalsIgnoreCase(playerName))) {
                MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.MAINTENANCE.ALREADY_IN_WHITELIST"));
                return;
            }
            whitelistedPlayers.add(playerName);
            configManager.getConfig().set("MAINTENANCE.WHITELISTED_PLAYERS", whitelistedPlayers);
            configManager.saveConfig();
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.MAINTENANCE.PLAYER_ADDED"));
        } else if (args[0].equalsIgnoreCase("remove")) {
            if (args.length < 2) {
                MessageUtils.sendMessage(sender, configManager.getMessageList("COMMANDS.MAINTENANCE.USAGE"));
                return;
            }
            String playerName = args[1];
            List<String> whitelistedPlayers = configManager.getConfig().getStringList("MAINTENANCE.WHITELISTED_PLAYERS");
            if (whitelistedPlayers.stream().noneMatch(p -> p.equalsIgnoreCase(playerName))) {
                MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.MAINTENANCE.NOT_IN_WHITELIST"));
                return;
            }
            whitelistedPlayers.removeIf(p -> p.equalsIgnoreCase(playerName));
            configManager.getConfig().set("MAINTENANCE.WHITELISTED_PLAYERS", whitelistedPlayers);
            configManager.saveConfig();
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.MAINTENANCE.PLAYER_REMOVED"));
        } else {
            MessageUtils.sendMessage(sender, configManager.getMessageList("COMMANDS.MAINTENANCE.USAGE"));
        }
    }
}
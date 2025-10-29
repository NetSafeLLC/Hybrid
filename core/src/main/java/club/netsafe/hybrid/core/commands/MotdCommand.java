package club.netsafe.hybrid.core.commands;

import club.netsafe.hybrid.core.HybridCore;
import club.netsafe.hybrid.core.manager.ConfigManager;
import club.netsafe.hybrid.core.util.MessageUtils;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.plugin.Command;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 10/09/25
 */

public class MotdCommand extends Command {

    private final HybridCore plugin;

    public MotdCommand(HybridCore plugin) {
        super("motd");
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        ConfigManager configManager = plugin.getConfigManager();
        if (!sender.hasPermission(configManager.getConfig().getString("PERMISSIONS.MOTD_RELOAD"))) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.NO_PERMISSION"));
            return;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            configManager.reload();
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.MOTD.RELOADED"));
        } else {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.MOTD.USAGE"));
        }
    }
}

package club.netsafe.hybrid.core.commands;

import club.netsafe.hybrid.core.HybridCore;
import club.netsafe.hybrid.core.manager.ConfigManager;
import club.netsafe.hybrid.core.util.MessageUtils;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.config.ServerInfo;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Command;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 10/09/25
 */

public class SendCommand extends Command {

    private final HybridCore plugin;

    public SendCommand(HybridCore plugin) {
        super("send");
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        ConfigManager configManager = plugin.getConfigManager();
        if (!sender.hasPermission(configManager.getConfig().getString("PERMISSIONS.SEND"))) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.NO_PERMISSION"));
            return;
        }

        if (args.length != 2) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.SEND.USAGE"));
            return;
        }

        String playerName = args[0];
        String serverName = args[1];

        ProxiedPlayer targetPlayer = plugin.getProxy().getPlayer(playerName);
        if (targetPlayer == null) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.SEND.PLAYER_NOT_FOUND"));
            return;
        }

        ServerInfo targetServer = plugin.getProxy().getServerInfo(serverName);
        if (targetServer == null) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.SEND.SERVER_NOT_FOUND"));
            return;
        }

        targetPlayer.connect(targetServer);
        MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.SEND.SENDING"));
    }
}
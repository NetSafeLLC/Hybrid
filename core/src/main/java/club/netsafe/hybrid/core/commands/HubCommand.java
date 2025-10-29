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

public class HubCommand extends Command {

    private final HybridCore plugin;

    public HubCommand(HybridCore plugin) {
        super("hub");
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (!(sender instanceof ProxiedPlayer)) {
            MessageUtils.sendMessage(sender, plugin.getConfigManager().getMessage("COMMANDS.PLAYER_ONLY"));
            return;
        }

        ProxiedPlayer player = (ProxiedPlayer) sender;
        ConfigManager configManager = plugin.getConfigManager();

        String hubServerName = configManager.getConfig().getString("COMMANDS.HUB_SERVER");
        ServerInfo hubServer = plugin.getProxy().getServerInfo(hubServerName);

        if (hubServer == null) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.HUB.SERVER_NOT_FOUND"));
            return;
        }

        if (player.getServer().getInfo().equals(hubServer)) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.HUB.ALREADY_CONNECTED"));
            return;
        }

        MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.HUB.SENDING"));
        player.connect(hubServer);
    }
}
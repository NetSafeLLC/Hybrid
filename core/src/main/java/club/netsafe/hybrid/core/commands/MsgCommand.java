package club.netsafe.hybrid.core.commands;

import club.netsafe.hybrid.core.HybridCore;
import club.netsafe.hybrid.core.manager.ConfigManager;
import club.netsafe.hybrid.core.util.MessageUtils;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Command;

import java.util.StringJoiner;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 10/09/25
 */

public class MsgCommand extends Command {

    private final HybridCore plugin;

    public MsgCommand(HybridCore plugin) {
        super("msg", null, "tell", "w");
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

        if (args.length < 2) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.MSG.USAGE"));
            return;
        }

        ProxiedPlayer target = ProxyServer.getInstance().getPlayer(args[0]);
        if (target == null) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.MSG.PLAYER_NOT_FOUND"));
            return;
        }

        if (target.equals(player)) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.MSG.CANNOT_MESSAGE_SELF"));
            return;
        }

        StringJoiner message = new StringJoiner(" ");
        for (int i = 1; i < args.length; i++) {
            message.add(args[i]);
        }

        String messageStr = message.toString();
        MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.MSG.MESSAGE_SENT")
                .replace("%player%", target.getName())
                .replace("%message%", messageStr));
        MessageUtils.sendMessage(target, configManager.getMessage("COMMANDS.MSG.MESSAGE_RECEIVED")
                .replace("%player%", player.getName())
                .replace("%message%", messageStr));
    }
}
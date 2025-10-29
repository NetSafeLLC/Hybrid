package club.netsafe.hybrid.core.commands;

import club.netsafe.hybrid.core.HybridCore;
import club.netsafe.hybrid.core.manager.ConfigManager;
import club.netsafe.hybrid.core.manager.ServerStatsManager;
import club.netsafe.hybrid.core.objects.ServerStats;
import club.netsafe.hybrid.core.util.MessageUtils;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.plugin.Command;

import java.util.Collection;
import java.util.stream.Collectors;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 10/09/25
 */

public class ServerManagerCommand extends Command {

    private final HybridCore plugin;

    public ServerManagerCommand(HybridCore plugin) {
        super("servermanager", "hybrid.command.servermanager", "sm", "viewservers", "serverstatus");
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        ConfigManager configManager = plugin.getConfigManager();
        ServerStatsManager statsManager = plugin.getServerStatsManager();
        Collection<ServerStats> allStats = statsManager.getAllStats();

        if (allStats.isEmpty()) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.SERVER_MANAGER.NO_SERVERS"));
            return;
        }

        String serverListStr = allStats.stream()
                .map(stats -> formatServerStats(stats, configManager))
                .collect(Collectors.joining("\n"));

        for (String line : configManager.getMessageList("COMMANDS.SERVER_MANAGER.FORMAT")) {
            if (line.contains("%server_list%")) {
                if (!serverListStr.isEmpty()) {
                    sender.sendMessage(serverListStr);
                }
            } else {
                MessageUtils.sendMessage(sender, line);
            }
        }
    }

    private String formatServerStats(ServerStats stats, ConfigManager configManager) {
        String status = stats.isOnline() ? configManager.getMessage("COMMANDS.SERVER_MANAGER.STATUS_ONLINE") : configManager.getMessage("COMMANDS.SERVER_MANAGER.STATUS_OFFLINE");
        String tps = String.format("%.2f", stats.getTps());

        return configManager.getMessageList("COMMANDS.SERVER_MANAGER.SERVER_ENTRY_FORMAT").stream()
                .map(line -> line
                        .replace("%server_name%", stats.getServerName())
                        .replace("%status%", status)
                        .replace("%tps%", tps)
                        .replace("%ram_used%", String.valueOf(stats.getUsedMemory()))
                        .replace("%ram_max%", String.valueOf(stats.getMaxMemory()))
                        .replace("%plugin_count%", String.valueOf(stats.getPlugins().size())))
                .collect(Collectors.joining("\n"));
    }
}
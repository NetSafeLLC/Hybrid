package club.netsafe.hybrid.core.commands;

import club.netsafe.hybrid.core.HybridCore;
import club.netsafe.hybrid.core.manager.ConfigManager;
import club.netsafe.hybrid.core.manager.CommandLoggerManager;
import club.netsafe.hybrid.core.objects.CommandLogEntry;
import club.netsafe.hybrid.core.util.MessageUtils;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Command;

import java.util.List;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 21/09/25
 */

public class CommandLoggerCommand extends Command {

    private final HybridCore plugin;

    public CommandLoggerCommand(HybridCore plugin) {
        super("commandlogger", null, "cmdlogger", "cmdlog");
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        ConfigManager configManager = plugin.getConfigManager();

        if (!sender.hasPermission(configManager.getConfig().getString("PERMISSIONS.COMMAND_LOGGER"))) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.NO_PERMISSION"));
            return;
        }

        CommandLoggerManager loggerManager = plugin.getCommandLoggerManager();

        if (args.length == 0) {
            MessageUtils.sendMessage(sender, configManager.getMessageList("COMMANDS.COMMAND_LOGGER.HELP"));
            return;
        }

        switch (args[0].toLowerCase()) {
            case "status":
                showStatus(sender, configManager, loggerManager);
                break;

            case "toggle":
                toggleLogger(sender, configManager, loggerManager);
                break;

            case "reload":
                reloadLogger(sender, configManager, loggerManager);
                break;

            case "clear":
                clearLogs(sender, configManager, loggerManager);
                break;

            case "view":
                viewCommands(sender, configManager, loggerManager, args);
                break;

            default:
                MessageUtils.sendMessage(sender, configManager.getMessageList("COMMANDS.COMMAND_LOGGER.HELP"));
                break;
        }
    }

    private void showStatus(CommandSender sender, ConfigManager configManager, CommandLoggerManager loggerManager) {
        String status = loggerManager.isEnabled() ?
            configManager.getMessage("COMMANDS.COMMAND_LOGGER.STATUS_ENABLED") :
            configManager.getMessage("COMMANDS.COMMAND_LOGGER.STATUS_DISABLED");

        String console = configManager.getConfig().getBoolean("COMMAND_LOGGER.LOG_TO_CONSOLE") ?
            configManager.getMessage("COMMANDS.COMMAND_LOGGER.STATUS_ENABLED") :
            configManager.getMessage("COMMANDS.COMMAND_LOGGER.STATUS_DISABLED");

        String file = configManager.getConfig().getBoolean("COMMAND_LOGGER.LOG_TO_FILE") ?
            configManager.getMessage("COMMANDS.COMMAND_LOGGER.STATUS_ENABLED") :
            configManager.getMessage("COMMANDS.COMMAND_LOGGER.STATUS_DISABLED");

        String excluded = String.join(", ", loggerManager.getExcludedCommands());
        if (excluded.isEmpty()) {
            excluded = "Ninguno";
        }

        for (String line : configManager.getMessageList("COMMANDS.COMMAND_LOGGER.STATUS")) {
            String statusMessage = line
                    .replace("%status%", status)
                    .replace("%console%", console)
                    .replace("%file%", file)
                    .replace("%filename%", loggerManager.getLogFileName())
                    .replace("%excluded%", excluded)
                    .replace("%total%", String.valueOf(loggerManager.getCommandCount()));

            MessageUtils.sendMessage(sender, statusMessage);
        }
    }

    private void toggleLogger(CommandSender sender, ConfigManager configManager, CommandLoggerManager loggerManager) {
        boolean newStatus = !loggerManager.isEnabled();
        loggerManager.setEnabled(newStatus);

        String message = newStatus ?
            configManager.getMessage("COMMANDS.COMMAND_LOGGER.ENABLED") :
            configManager.getMessage("COMMANDS.COMMAND_LOGGER.DISABLED");

        MessageUtils.sendMessage(sender, message);
    }

    private void reloadLogger(CommandSender sender, ConfigManager configManager, CommandLoggerManager loggerManager) {
        configManager.load();
        loggerManager.reload();
        MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.COMMAND_LOGGER.RELOADED"));
    }

    private void clearLogs(CommandSender sender, ConfigManager configManager, CommandLoggerManager loggerManager) {
        int linesCleared = loggerManager.clearLogFile();

        if (linesCleared >= 0) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.COMMAND_LOGGER.CLEARED")
                    .replace("%lines%", String.valueOf(linesCleared)));
        } else {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.COMMAND_LOGGER.CLEAR_FAILED"));
        }
    }

    private void viewCommands(CommandSender sender, ConfigManager configManager, CommandLoggerManager loggerManager, String[] args) {
        String playerFilter = null;
        String timeFilter = null;
        String serverFilter = null;

        String currentServer = "all";
        if (sender instanceof ProxiedPlayer) {
            ProxiedPlayer player = (ProxiedPlayer) sender;
            currentServer = player.getServer() != null ? player.getServer().getInfo().getName() : "all";
        }

        for (int i = 1; i < args.length; i++) {
            String arg = args[i];

            if (arg.matches("\\d+[mhd]")) {
                timeFilter = arg;
            } else if (isServerName(arg)) {
                serverFilter = arg;
            } else {
                playerFilter = arg;
            }
        }

        if (serverFilter == null) {
            serverFilter = currentServer;
        }

        if (timeFilter != null && !timeFilter.matches("\\d+[mhd]")) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.COMMAND_LOGGER.INVALID_TIME_FORMAT"));
            MessageUtils.sendMessage(sender, configManager.getMessageList("COMMANDS.COMMAND_LOGGER.VIEW_EXAMPLES"));
            return;
        }

        List<CommandLogEntry> results = loggerManager.viewCommands(playerFilter, timeFilter, serverFilter, 50);

        if (results.isEmpty()) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.COMMAND_LOGGER.VIEW_NO_RESULTS"));
            return;
        }

        StringBuilder filters = new StringBuilder();
        if (playerFilter != null) filters.append("Jugador: ").append(playerFilter).append(" ");
        if (timeFilter != null) filters.append("Tiempo: ").append(timeFilter).append(" ");
        if (serverFilter != null && !serverFilter.equals("all")) filters.append("Servidor: ").append(serverFilter);
        if (filters.length() == 0) filters.append("Sin filtros");

        MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.COMMAND_LOGGER.VIEW_HEADER")
                .replace("%filters%", filters.toString().trim()));

        String timeFormat = "HH:mm:ss";
        for (CommandLogEntry entry : results) {
            String message = configManager.getMessage("COMMANDS.COMMAND_LOGGER.VIEW_ENTRY")
                    .replace("%time%", new java.text.SimpleDateFormat(timeFormat).format(entry.getTimestamp()))
                    .replace("%player%", entry.getPlayer())
                    .replace("%server%", entry.getServer())
                    .replace("%command%", entry.getCommand());

            MessageUtils.sendMessage(sender, message);
        }
    }

    private boolean isServerName(String arg) {
        if (arg.equals("all")) {
            return true;
        }

        return plugin.getProxy().getServerInfo(arg) != null;
    }
}
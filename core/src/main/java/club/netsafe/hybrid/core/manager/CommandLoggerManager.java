package club.netsafe.hybrid.core.manager;

import club.netsafe.hybrid.core.HybridCore;
import club.netsafe.hybrid.core.objects.CommandLogEntry;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.connection.ProxiedPlayer;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 21/09/25
 */

public class CommandLoggerManager {

    private final HybridCore plugin;
    private final AtomicLong commandCount;
    private File logFile;
    private boolean enabled;

    public CommandLoggerManager(HybridCore plugin) {
        this.plugin = plugin;
        this.commandCount = new AtomicLong(0);
        this.enabled = true;
        initializeLogFile();
    }

    private void initializeLogFile() {
        try {
            File dataFolder = plugin.getDataFolder();
            if (!dataFolder.exists()) {
                dataFolder.mkdirs();
            }

            String fileName = plugin.getConfigManager().getConfig().getString("COMMAND_LOGGER.FILE_NAME");
            logFile = new File(dataFolder, fileName);

            if (!logFile.exists()) {
                logFile.createNewFile();
            }
        } catch (IOException e) {
            plugin.getLogger().warning("Error initializing command log file: " + e.getMessage());
        }
    }

    public void logCommand(CommandSender sender, String command, String[] args) {
        if (!enabled || !plugin.getConfigManager().getConfig().getBoolean("COMMAND_LOGGER.ENABLED", true)) {
            return;
        }

        if (sender instanceof ProxiedPlayer) {
            ProxiedPlayer player = (ProxiedPlayer) sender;
            if (player.hasPermission("hybrid.commandlogger.bypass")) {
                return;
            }
        }

        List<String> excludedCommands = plugin.getConfigManager().getConfig().getStringList("COMMAND_LOGGER.EXCLUDE_COMMANDS");
        for (String excluded : excludedCommands) {
            if (command.toLowerCase().startsWith(excluded.toLowerCase())) {
                return;
            }
        }

        boolean logPlayerCommands = plugin.getConfigManager().getConfig().getBoolean("COMMAND_LOGGER.LOG_PLAYER_COMMANDS");
        boolean logConsoleCommands = plugin.getConfigManager().getConfig().getBoolean("COMMAND_LOGGER.LOG_CONSOLE_COMMANDS");

        if (sender instanceof ProxiedPlayer && !logPlayerCommands) {
            return;
        }
        if (!(sender instanceof ProxiedPlayer) && !logConsoleCommands) {
            return;
        }

        String logMessage = buildLogMessage(sender, command, args);

        if (plugin.getConfigManager().getConfig().getBoolean("COMMAND_LOGGER.LOG_TO_CONSOLE")) {
            plugin.getLogger().info("[COMMAND] " + logMessage);
        }

        if (plugin.getConfigManager().getConfig().getBoolean("COMMAND_LOGGER.LOG_TO_FILE")) {
            writeToFile(logMessage);
        }

        commandCount.incrementAndGet();
    }

    private String buildLogMessage(CommandSender sender, String command, String[] args) {
        StringBuilder message = new StringBuilder();

        String dateFormat = plugin.getConfigManager().getConfig().getString("COMMAND_LOGGER.DATE_FORMAT");
        SimpleDateFormat sdf = new SimpleDateFormat(dateFormat);
        message.append("[").append(sdf.format(new Date())).append("] ");

        if (sender instanceof ProxiedPlayer) {
            ProxiedPlayer player = (ProxiedPlayer) sender;
            message.append("Player: ").append(player.getName())
                   .append(" (").append(player.getUniqueId()).append(")");

            if (plugin.getConfigManager().getConfig().getBoolean("COMMAND_LOGGER.INCLUDE_SERVER_INFO")) {
                String serverName = player.getServer() != null ? player.getServer().getInfo().getName() : "Unknown";
                message.append(" on ").append(serverName);
            }
        } else {
            message.append("Console");
        }

        message.append(" executed: /").append(command);

        if (args.length > 0) {
            message.append(" ");
            if (plugin.getConfigManager().getConfig().getBoolean("COMMAND_LOGGER.FILTER_ARGUMENTS")) {
                message.append(filterArguments(args));
            } else {
                message.append(String.join(" ", args));
            }
        }

        return message.toString();
    }

    private String filterArguments(String[] args) {
        StringBuilder filtered = new StringBuilder();
        List<String> filteredArgs = plugin.getConfigManager().getConfig().getStringList("COMMAND_LOGGER.FILTERED_ARGS");

        for (int i = 0; i < args.length; i++) {
            if (i > 0) {
                filtered.append(" ");
            }

            boolean isFiltered = false;
            for (String filteredArg : filteredArgs) {
                if (args[i].toLowerCase().contains(filteredArg.toLowerCase())) {
                    filtered.append("***FILTERED***");
                    isFiltered = true;
                    break;
                }
            }

            if (!isFiltered) {
                filtered.append(args[i]);
            }
        }

        return filtered.toString();
    }

    private void writeToFile(String message) {
        try (FileWriter writer = new FileWriter(logFile, true);
             BufferedWriter bufferedWriter = new BufferedWriter(writer)) {
            bufferedWriter.write(message);
            bufferedWriter.newLine();
            bufferedWriter.flush();
        } catch (IOException e) {
            plugin.getLogger().warning("Error writing to command log file: " + e.getMessage());
        }
    }

    public boolean isEnabled() {
        return enabled && plugin.getConfigManager().getConfig().getBoolean("COMMAND_LOGGER.ENABLED");
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public long getCommandCount() {
        return commandCount.get();
    }

    public void reload() {
        initializeLogFile();
    }

    public int clearLogFile() {
        try {
            if (!logFile.exists()) {
                return 0;
            }

            Path path = Paths.get(logFile.getAbsolutePath());
            List<String> lines = Files.readAllLines(path);
            int lineCount = lines.size();

            Files.write(path, new byte[0]);

            return lineCount;
        } catch (IOException e) {
            plugin.getLogger().warning("Error clearing command log file: " + e.getMessage());
            return -1;
        }
    }

    public String getLogFileName() {
        return logFile != null ? logFile.getName() : "Unknown";
    }

    public List<String> getExcludedCommands() {
        return plugin.getConfigManager().getConfig().getStringList("COMMAND_LOGGER.EXCLUDE_COMMANDS");
    }

    public List<CommandLogEntry> viewCommands(String playerFilter, String timeFilter, String serverFilter, int maxResults) {
        try {
            if (!logFile.exists()) {
                return new ArrayList<>();
            }

            List<String> lines = Files.readAllLines(logFile.toPath());
            String dateFormat = plugin.getConfigManager().getConfig().getString("COMMAND_LOGGER.DATE_FORMAT", "yyyy-MM-dd HH:mm:ss");

            Date afterTime = parseTimeFilter(timeFilter);

            List<CommandLogEntry> entries = lines.stream()
                .map(line -> CommandLogEntry.parseFromLine(line, dateFormat))
                .filter(Objects::nonNull)
                .filter(entry -> entry.matchesFilters(playerFilter, serverFilter, afterTime))
                .sorted((a, b) -> b.getTimestamp().compareTo(a.getTimestamp()))
                .limit(maxResults)
                .collect(Collectors.toList());

            return entries;
        } catch (IOException e) {
            plugin.getLogger().warning("Error reading command log file: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    private Date parseTimeFilter(String timeFilter) {
        if (timeFilter == null || timeFilter.isEmpty()) {
            return null;
        }

        try {
            long currentTime = System.currentTimeMillis();
            long timeOffset = 0;

            if (timeFilter.endsWith("m")) {
                timeOffset = Long.parseLong(timeFilter.substring(0, timeFilter.length() - 1)) * 60 * 1000;
            } else if (timeFilter.endsWith("h")) {
                timeOffset = Long.parseLong(timeFilter.substring(0, timeFilter.length() - 1)) * 60 * 60 * 1000;
            } else if (timeFilter.endsWith("d")) {
                timeOffset = Long.parseLong(timeFilter.substring(0, timeFilter.length() - 1)) * 24 * 60 * 60 * 1000;
            } else {
                return null;
            }

            return new Date(currentTime - timeOffset);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public void logCommandFromSpigot(String playerName, String uuid, String serverName, String command, String[] args) {
        if (!enabled || !plugin.getConfigManager().getConfig().getBoolean("COMMAND_LOGGER.ENABLED")) {
            return;
        }

        List<String> excludedCommands = plugin.getConfigManager().getConfig().getStringList("COMMAND_LOGGER.EXCLUDE_COMMANDS");
        for (String excluded : excludedCommands) {
            if (command.toLowerCase().startsWith(excluded.toLowerCase())) {
                return;
            }
        }

        String logMessage = buildSpigotLogMessage(playerName, uuid, serverName, command, args);

        if (plugin.getConfigManager().getConfig().getBoolean("COMMAND_LOGGER.LOG_TO_CONSOLE")) {
            plugin.getLogger().info("[COMMAND] " + logMessage);
        }

        if (plugin.getConfigManager().getConfig().getBoolean("COMMAND_LOGGER.LOG_TO_FILE")) {
            writeToFile(logMessage);
        }

        commandCount.incrementAndGet();
    }

    private String buildSpigotLogMessage(String playerName, String uuid, String serverName, String command, String[] args) {
        StringBuilder message = new StringBuilder();

        String dateFormat = plugin.getConfigManager().getConfig().getString("COMMAND_LOGGER.DATE_FORMAT");
        SimpleDateFormat sdf = new SimpleDateFormat(dateFormat);
        message.append("[").append(sdf.format(new Date())).append("] ");

        message.append("Player: ").append(playerName)
               .append(" (").append(uuid).append(")");

        if (plugin.getConfigManager().getConfig().getBoolean("COMMAND_LOGGER.INCLUDE_SERVER_INFO")) {
            message.append(" on ").append(serverName);
        }

        message.append(" executed: /").append(command);

        if (args.length > 0) {
            message.append(" ");
            if (plugin.getConfigManager().getConfig().getBoolean("COMMAND_LOGGER.FILTER_ARGUMENTS")) {
                message.append(filterArguments(args));
            } else {
                message.append(String.join(" ", args));
            }
        }

        return message.toString();
    }

    public void stop() {
    }
}
package club.netsafe.hybrid.core.objects;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 21/09/25
 */

public class CommandLogEntry {

    private static final Pattern LOG_PATTERN = Pattern.compile(
        "\\[(.*?)\\] (Player: (.*?) \\((.*?)\\)(?: on (.*?))?|Console) executed: /(.*)"
    );

    private final Date timestamp;
    private final String player;
    private final String uuid;
    private final String server;
    private final String command;
    private final boolean isConsole;

    public CommandLogEntry(Date timestamp, String player, String uuid, String server, String command, boolean isConsole) {
        this.timestamp = timestamp;
        this.player = player;
        this.uuid = uuid;
        this.server = server;
        this.command = command;
        this.isConsole = isConsole;
    }

    public static CommandLogEntry parseFromLine(String line, String dateFormat) {
        Matcher matcher = LOG_PATTERN.matcher(line);
        if (!matcher.matches()) {
            return null;
        }

        try {
            SimpleDateFormat sdf = new SimpleDateFormat(dateFormat);
            Date timestamp = sdf.parse(matcher.group(1));

            boolean isConsole = matcher.group(2).equals("Console");
            String player = isConsole ? "Console" : matcher.group(3);
            String uuid = isConsole ? null : matcher.group(4);
            String server = isConsole ? "Console" : (matcher.group(5) != null ? matcher.group(5) : "Unknown");
            String command = matcher.group(6);

            return new CommandLogEntry(timestamp, player, uuid, server, command, isConsole);
        } catch (ParseException e) {
            return null;
        }
    }

    public boolean matchesFilters(String playerFilter, String serverFilter, Date afterTime) {
        if (afterTime != null && timestamp.before(afterTime)) {
            return false;
        }

        if (playerFilter != null && !playerFilter.equals("all")) {
            if (isConsole && !playerFilter.equalsIgnoreCase("console")) {
                return false;
            }
            if (!isConsole && !player.equalsIgnoreCase(playerFilter)) {
                return false;
            }
        }

        if (serverFilter != null && !serverFilter.equals("all")) {
            if (!server.equalsIgnoreCase(serverFilter)) {
                return false;
            }
        }

        return true;
    }

    public String formatForDisplay(String timeFormat) {
        SimpleDateFormat sdf = new SimpleDateFormat(timeFormat);
        return String.format("[%s] %s (%s) ejecutó: /%s",
            sdf.format(timestamp),
            player,
            server,
            command
        );
    }

    public Date getTimestamp() { return timestamp; }
    public String getPlayer() { return player; }
    public String getUuid() { return uuid; }
    public String getServer() { return server; }
    public String getCommand() { return command; }
    public boolean isConsole() { return isConsole; }
}
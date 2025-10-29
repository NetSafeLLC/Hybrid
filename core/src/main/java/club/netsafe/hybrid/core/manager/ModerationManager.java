package club.netsafe.hybrid.core.manager;

import club.netsafe.hybrid.core.HybridCore;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.connection.ProxiedPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 21/09/25
 */

public class ModerationManager {

    private final HybridCore plugin;
    private final Map<UUID, Long> helpopCooldowns;
    private final Map<UUID, Long> reportCooldowns;
    private final Map<UUID, Integer> reportCounts;
    private final Map<String, Long> recentReports;

    public ModerationManager(HybridCore plugin) {
        this.plugin = plugin;
        this.helpopCooldowns = new ConcurrentHashMap<>();
        this.reportCooldowns = new ConcurrentHashMap<>();
        this.reportCounts = new ConcurrentHashMap<>();
        this.recentReports = new ConcurrentHashMap<>();

        startCleanupTask();
    }

    private void startCleanupTask() {
        ProxyServer.getInstance().getScheduler().schedule(plugin, () -> {
            cleanupExpiredData();
        }, 5, 5, TimeUnit.MINUTES);
    }

    private void cleanupExpiredData() {
        long currentTime = System.currentTimeMillis();

        helpopCooldowns.entrySet().removeIf(entry ->
            currentTime - entry.getValue() > getHelpopCooldown() * 1000L);
        reportCooldowns.entrySet().removeIf(entry ->
            currentTime - entry.getValue() > getReportCooldown() * 1000L);

        reportCounts.entrySet().removeIf(entry ->
            currentTime - entry.getValue() > TimeUnit.HOURS.toMillis(1));

        recentReports.entrySet().removeIf(entry ->
            currentTime - entry.getValue() > TimeUnit.MINUTES.toMillis(30));
    }

    public boolean canUseHelpop(ProxiedPlayer player) {
        if (!plugin.getConfigManager().getConfig().getBoolean("HELPOP.ENABLED")) {
            return false;
        }

        UUID uuid = player.getUniqueId();
        if (!helpopCooldowns.containsKey(uuid)) {
            return true;
        }

        long lastUse = helpopCooldowns.get(uuid);
        long cooldown = getHelpopCooldown() * 1000L;
        return System.currentTimeMillis() - lastUse >= cooldown;
    }

    public boolean canUseReport(ProxiedPlayer player) {
        if (!plugin.getConfigManager().getConfig().getBoolean("REPORT.ENABLED")) {
            return false;
        }

        UUID uuid = player.getUniqueId();
        if (!reportCooldowns.containsKey(uuid)) {
            return true;
        }

        long lastUse = reportCooldowns.get(uuid);
        long cooldown = getReportCooldown() * 1000L;
        return System.currentTimeMillis() - lastUse >= cooldown;
    }

    public boolean canReportPlayer(ProxiedPlayer reporter, String target) {
        if (plugin.getConfigManager().getConfig().getBoolean("REPORT.ANTI_SPAM", true)) {
            int maxReports = plugin.getConfigManager().getConfig().getInt("REPORT.MAX_REPORTS_PER_HOUR");
            int currentReports = reportCounts.getOrDefault(reporter.getUniqueId(), 0);

            if (currentReports >= maxReports) {
                return false;
            }
        }

        String key = reporter.getUniqueId() + ":" + target.toLowerCase();
        if (recentReports.containsKey(key)) {
            long lastReport = recentReports.get(key);
            return System.currentTimeMillis() - lastReport >= TimeUnit.MINUTES.toMillis(30);
        }

        return true;
    }

    public void setHelpopCooldown(ProxiedPlayer player) {
        helpopCooldowns.put(player.getUniqueId(), System.currentTimeMillis());
    }

    public void setReportCooldown(ProxiedPlayer player) {
        reportCooldowns.put(player.getUniqueId(), System.currentTimeMillis());
    }

    public void recordReport(ProxiedPlayer reporter, String target) {
        UUID uuid = reporter.getUniqueId();

        reportCounts.put(uuid, reportCounts.getOrDefault(uuid, 0) + 1);

        String key = uuid + ":" + target.toLowerCase();
        recentReports.put(key, System.currentTimeMillis());
    }

    public long getHelpopCooldownRemaining(ProxiedPlayer player) {
        UUID uuid = player.getUniqueId();
        if (!helpopCooldowns.containsKey(uuid)) {
            return 0;
        }

        long lastUse = helpopCooldowns.get(uuid);
        long cooldown = getHelpopCooldown() * 1000L;
        long remaining = cooldown - (System.currentTimeMillis() - lastUse);
        return Math.max(0, remaining / 1000);
    }

    public long getReportCooldownRemaining(ProxiedPlayer player) {
        UUID uuid = player.getUniqueId();
        if (!reportCooldowns.containsKey(uuid)) {
            return 0;
        }

        long lastUse = reportCooldowns.get(uuid);
        long cooldown = getReportCooldown() * 1000L;
        long remaining = cooldown - (System.currentTimeMillis() - lastUse);
        return Math.max(0, remaining / 1000);
    }

    private int getHelpopCooldown() {
        return plugin.getConfigManager().getConfig().getInt("HELPOP.COOLDOWN_SECONDS");
    }

    private int getReportCooldown() {
        return plugin.getConfigManager().getConfig().getInt("REPORT.COOLDOWN_SECONDS");
    }

    public boolean hasPermission(ProxiedPlayer player, String permission, String checkType) {
        if (checkType.equalsIgnoreCase("BUNGEE")) {
            return player.hasPermission(permission);
        } else if (checkType.equalsIgnoreCase("SPIGOT")) {
            return true;
        }
        return false;
    }

    public int getStaffOnlineCount() {
        String staffPermission = plugin.getConfigManager().getConfig().getString("HELPOP.STAFF_PERMISSION");
        return (int) ProxyServer.getInstance().getPlayers().stream()
            .filter(p -> p.hasPermission(staffPermission))
            .count();
    }

    public void stop() {
        helpopCooldowns.clear();
        reportCooldowns.clear();
        reportCounts.clear();
        recentReports.clear();
    }
}
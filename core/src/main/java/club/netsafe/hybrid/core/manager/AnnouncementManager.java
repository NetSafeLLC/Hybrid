package club.netsafe.hybrid.core.manager;

import club.netsafe.hybrid.core.HybridCore;
import club.netsafe.hybrid.core.util.MessageUtils;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.scheduler.ScheduledTask;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 21/09/25
 */

public class AnnouncementManager {

    private final HybridCore plugin;
    private ScheduledTask announcementTask;
    private int currentAnnouncementIndex = 0;
    private boolean enabled = true;

    public AnnouncementManager(HybridCore plugin) {
        this.plugin = plugin;
        startAnnouncementTask();
    }

    public void startAnnouncementTask() {
        if (announcementTask != null) {
            announcementTask.cancel();
        }

        if (!enabled) {
            return;
        }

        int intervalSeconds = plugin.getConfigManager().getConfig().getInt("ANNOUNCEMENTS.INTERVAL_SECONDS");

        announcementTask = ProxyServer.getInstance().getScheduler().schedule(plugin, () -> {
            if (enabled) {
                broadcastNextAnnouncement();
            }
        }, intervalSeconds, intervalSeconds, TimeUnit.SECONDS);
    }

    public void broadcastNextAnnouncement() {
        int totalAnnouncements = getTotalAnnouncements();

        if (totalAnnouncements == 0) {
            return;
        }

        if (currentAnnouncementIndex >= totalAnnouncements) {
            currentAnnouncementIndex = 0;
        }

        currentAnnouncementIndex++;

        List<String> announcementLines = plugin.getConfigManager()
                .getMessageList("ANNOUNCEMENTS.MESSAGES." + currentAnnouncementIndex);

        if (announcementLines.isEmpty()) {
            return;
        }

        for (ProxiedPlayer player : ProxyServer.getInstance().getPlayers()) {
            for (String line : announcementLines) {
                String processedLine = replaceAnnouncementPlaceholders(line);
                MessageUtils.sendMessage(player, processedLine);
            }
        }

        if (plugin.getConfigManager().getConfig().getBoolean("ANNOUNCEMENTS.LOG_TO_CONSOLE")) {
            plugin.getLogger().info("Announcement " + currentAnnouncementIndex + " sent to " +
                    ProxyServer.getInstance().getOnlineCount() + " players");
        }
    }

    private String replaceAnnouncementPlaceholders(String message) {
        String prefix = plugin.getConfigManager().getMessage("ANNOUNCEMENTS.PREFIX");

        return message
                .replace("%prefix%", prefix)
                .replace("%online%", String.valueOf(ProxyServer.getInstance().getOnlineCount()))
                .replace("%max%", String.valueOf(ProxyServer.getInstance().getConfig().getPlayerLimit()))
                .replace("%server_count%", String.valueOf(ProxyServer.getInstance().getServers().size()));
    }

    public void broadcastCustomAnnouncement(String message) {
        String formattedMessage = replaceAnnouncementPlaceholders(message);

        for (ProxiedPlayer player : ProxyServer.getInstance().getPlayers()) {
            MessageUtils.sendMessage(player, formattedMessage);
        }
    }

    public void reload() {
        plugin.getConfigManager().load();
        enabled = plugin.getConfigManager().getConfig().getBoolean("ANNOUNCEMENTS.ENABLED", true);
        startAnnouncementTask();
    }

    public void toggle() {
        enabled = !enabled;
        if (enabled) {
            startAnnouncementTask();
        } else {
            if (announcementTask != null) {
                announcementTask.cancel();
                announcementTask = null;
            }
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (enabled) {
            startAnnouncementTask();
        } else {
            if (announcementTask != null) {
                announcementTask.cancel();
                announcementTask = null;
            }
        }
    }

    public int getCurrentInterval() {
        return plugin.getConfigManager().getConfig().getInt("ANNOUNCEMENTS.INTERVAL_SECONDS");
    }

    public List<String> getAnnouncements() {
        return plugin.getConfigManager().getMessageList("ANNOUNCEMENTS.MESSAGES");
    }

    public int getTotalAnnouncements() {
        int count = 0;
        for (int i = 1; i <= 100; i++) {
            List<String> announcement = plugin.getConfigManager()
                    .getMessageList("ANNOUNCEMENTS.MESSAGES." + i);
            if (!announcement.isEmpty()) {
                count++;
            } else {
                break;
            }
        }
        return count;
    }

    public void stop() {
        if (announcementTask != null) {
            announcementTask.cancel();
            announcementTask = null;
        }
    }
}
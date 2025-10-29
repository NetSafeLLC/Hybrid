package club.netsafe.hybrid.spigot;

import club.netsafe.hybrid.spigot.listener.CaptchaListener;
import club.netsafe.hybrid.spigot.listener.PlayerLoginListener;
import club.netsafe.hybrid.spigot.listener.SpigotCommandLoggerListener;
import club.netsafe.hybrid.spigot.tasks.ServerStatsCollector;
import club.netsafe.hybrid.spigot.util.MessageUtils;
import org.bukkit.plugin.java.JavaPlugin;
import org.bstats.bukkit.Metrics;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 20/09/25
 */

public class HybridSpigot extends JavaPlugin {

    private RedisManager redisManager;
    private CaptchaListener captchaListener;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        boolean securityEnabled = getConfig().getBoolean("SECURITY.ENABLED");
        boolean serverManagerEnabled = getConfig().getBoolean("SERVER_MANAGER.ENABLED");

        if (securityEnabled || serverManagerEnabled) {
            redisManager = new RedisManager(this);

            if (serverManagerEnabled) {
                long updateTicks = getConfig().getLong("UPDATE_SECONDS") * 20;
                new ServerStatsCollector(this).runTaskTimerAsynchronously(this, 100, updateTicks);
            }
        }

        captchaListener = new CaptchaListener(this);

        getServer().getPluginManager().registerEvents(new PlayerLoginListener(this), this);
        getServer().getPluginManager().registerEvents(captchaListener, this);
        getServer().getPluginManager().registerEvents(new SpigotCommandLoggerListener(this), this);

        getServer().getMessenger().registerOutgoingPluginChannel(this, "BungeeCord");
        getServer().getMessenger().registerIncomingPluginChannel(this, "BungeeCord", captchaListener);

        new Metrics(this, 27361);

        getLogger().info("");
        getLogger().info(MessageUtils.color("&b██╗  ██╗██╗   ██╗██████╗ ██████╗ ██╗██████╗ "));
        getLogger().info(MessageUtils.color("&b██║  ██║╚██╗ ██╔╝██╔══██╗██╔══██╗██║██╔══██╗"));
        getLogger().info(MessageUtils.color("&b███████║ ╚████╔╝ ██████╔╝██████╔╝██║██║  ██║"));
        getLogger().info(MessageUtils.color("&b██╔══██║  ╚██╔╝  ██╔══██╗██╔══██╗██║██║  ██║"));
        getLogger().info(MessageUtils.color("&b██║  ██║   ██║   ██████╔╝██║  ██║██║██████╔╝"));
        getLogger().info(MessageUtils.color("&b╚═╝  ╚═╝   ╚═╝   ╚═════╝ ╚═╝  ╚═╝╚═╝╚═════╝ "));
        getLogger().info("");
        getLogger().info(MessageUtils.color("&bHybridCore Spigot &7v1.0.0 &asuccessfully loaded!"));
        getLogger().info(MessageUtils.color("&7Made with &c❤ &7by &bNetSafe LLC &7- &ediscord.netsafe.club"));
        getLogger().info("");
    }

    @Override
    public void onDisable() {
        if (redisManager != null) {
            redisManager.close();
        }
        getLogger().info("HybridCore spigot version disconnected, goodbye.");
    }

    public RedisManager getRedisManager() {
        return redisManager;
    }
}
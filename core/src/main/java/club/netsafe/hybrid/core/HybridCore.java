package club.netsafe.hybrid.core;

import club.netsafe.hybrid.core.commands.*;
import club.netsafe.hybrid.core.listener.BungeeCordCommandLoggerListener;
import club.netsafe.hybrid.core.listener.CaptchaListener;
import club.netsafe.hybrid.core.listener.CommandLoggerListener;
import club.netsafe.hybrid.core.listener.MaintenanceListener;
import club.netsafe.hybrid.core.listener.PartyChatListener;
import club.netsafe.hybrid.core.listener.PlayerListener;
import club.netsafe.hybrid.core.listener.SecurityListener;
import club.netsafe.hybrid.core.listener.ServerListListener;
import club.netsafe.hybrid.core.manager.*;
import club.netsafe.hybrid.core.util.MessageUtils;
import net.md_5.bungee.api.plugin.Plugin;
import net.md_5.bungee.config.Configuration;
import org.bstats.bungeecord.Metrics;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 10/09/25
 */

public class HybridCore extends Plugin {

    private static HybridCore instance;
    private ConfigManager configManager;
    private DatabaseManager databaseManager;
    private RedisManager redisManager;
    private PartyManager partyManager;
    private FriendManager friendManager;
    private ServerStatsManager serverStatsManager;
    private AnnouncementManager announcementManager;
    private CaptchaManager captchaManager;
    private ModerationManager moderationManager;
    private CommandLoggerManager commandLoggerManager;

    @Override
    public void onEnable() {
        instance = this;

        configManager = new ConfigManager(getDataFolder());
        configManager.load();
        Configuration modules = configManager.getConfig().getSection("MODULES");

        if (modules.getBoolean("FRIENDS") || modules.getBoolean("PARTIES")) {
            databaseManager = new DatabaseManager(this);
        }

        if (modules.getBoolean("SERVER_MANAGER") || modules.getBoolean("SECURITY")) {
            redisManager = new RedisManager(this);
        }

        if (modules.getBoolean("FRIENDS")) {
            friendManager = new FriendManager(this);
            getProxy().getPluginManager().registerCommand(this, new FriendCommand(this));
            getProxy().getPluginManager().registerListener(this, new PlayerListener(this));
            getLogger().info("Friends module enabled.");
        }

        if (modules.getBoolean("PARTIES")) {
            partyManager = new PartyManager(this);
            getProxy().getPluginManager().registerCommand(this, new PartyCommand(this));
            getProxy().getPluginManager().registerListener(this, new PartyChatListener(this));
            getLogger().info("Parties module enabled.");
        }

        if (modules.getBoolean("MAINTENANCE")) {
            getProxy().getPluginManager().registerCommand(this, new MaintenanceCommand(this));
            getProxy().getPluginManager().registerListener(this, new MaintenanceListener());
            getLogger().info("Maintenance module enabled.");
        }

        if (modules.getBoolean("MOTD")) {
            getProxy().getPluginManager().registerCommand(this, new MotdCommand(this));
            getProxy().getPluginManager().registerListener(this, new ServerListListener(this));
            getLogger().info("MOTD module enabled.");
        }

        if (modules.getBoolean("HUB_COMMAND")) {
            getProxy().getPluginManager().registerCommand(this, new HubCommand(this));
            getLogger().info("Hub Command enabled.");
        }

        if (modules.getBoolean("SEND_COMMAND")) {
            getProxy().getPluginManager().registerCommand(this, new SendCommand(this));
            getLogger().info("Send Command enabled.");
        }

        if (modules.getBoolean("MSG_COMMAND")) {
            getProxy().getPluginManager().registerCommand(this, new MsgCommand(this));
            getLogger().info("Message Command enabled.");
        }

        if (modules.getBoolean("SERVER_MANAGER")) {
            serverStatsManager = new ServerStatsManager();
            redisManager.startServerStatsSubscriber(serverStatsManager);
            getProxy().getPluginManager().registerCommand(this, new ServerManagerCommand(this));
            getLogger().info("Server Manager module enabled.");
        }

        if (modules.getBoolean("SECURITY")) {
            getProxy().getPluginManager().registerListener(this, new SecurityListener(this));
            getLogger().info("Security module enabled.");
        }

        if (modules.getBoolean("ANNOUNCEMENTS")) {
            announcementManager = new AnnouncementManager(this);
            getProxy().getPluginManager().registerCommand(this, new AnnouncementCommand(this));
            getLogger().info("Announcements module enabled.");
        }

        if (modules.getBoolean("CAPTCHA")) {
            captchaManager = new CaptchaManager(this);
            getProxy().getPluginManager().registerCommand(this, new CaptchaCommand(this));
            getProxy().getPluginManager().registerListener(this, new CaptchaListener(this));
            getLogger().info("Captcha module enabled.");
        }

        if (modules.getBoolean("MODERATION")) {
            moderationManager = new ModerationManager(this);
            getProxy().getPluginManager().registerCommand(this, new HelpopCommand(this));
            getProxy().getPluginManager().registerCommand(this, new ReportCommand(this));
            getLogger().info("Moderation module enabled.");
        }

        if (modules.getBoolean("COMMAND_LOGGER")) {
            commandLoggerManager = new CommandLoggerManager(this);
            getProxy().getPluginManager().registerCommand(this, new CommandLoggerCommand(this));
            getProxy().getPluginManager().registerListener(this, new CommandLoggerListener(this));
            getProxy().getPluginManager().registerListener(this, new BungeeCordCommandLoggerListener(this));
            getLogger().info("Command Logger module enabled.");
        }

        new Metrics(this, 27360);

        getLogger().info("");
        getLogger().info(MessageUtils.color("&b██╗  ██╗██╗   ██╗██████╗ ██████╗ ██╗██████╗ "));
        getLogger().info(MessageUtils.color("&b██║  ██║╚██╗ ██╔╝██╔══██╗██╔══██╗██║██╔══██╗"));
        getLogger().info(MessageUtils.color("&b███████║ ╚████╔╝ ██████╔╝██████╔╝██║██║  ██║"));
        getLogger().info(MessageUtils.color("&b██╔══██║  ╚██╔╝  ██╔══██╗██╔══██╗██║██║  ██║"));
        getLogger().info(MessageUtils.color("&b██║  ██║   ██║   ██████╔╝██║  ██║██║██████╔╝"));
        getLogger().info(MessageUtils.color("&b╚═╝  ╚═╝   ╚═╝   ╚═════╝ ╚═╝  ╚═╝╚═╝╚═════╝ "));
        getLogger().info("");
        getLogger().info(MessageUtils.color("&bHybridCore BungeeCord &7v1.0.0 &asuccessfully loaded!"));
        getLogger().info(MessageUtils.color("&7Made with &c❤ &7by &bNetSafe LLC &7- &ediscord.netsafe.club"));
        getLogger().info("");
    }

    @Override
    public void onDisable() {
        if (databaseManager != null) {
            databaseManager.close();
        }
        if (redisManager != null) {
            redisManager.close();
        }
        if (announcementManager != null) {
            announcementManager.stop();
        }
        if (captchaManager != null) {
            captchaManager.stop();
        }
        if (moderationManager != null) {
            moderationManager.stop();
        }
        if (commandLoggerManager != null) {
            commandLoggerManager.stop();
        }
        getLogger().info("HybridCore disconnected, goodbye.");
    }

    public static HybridCore getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public RedisManager getRedisManager() {
        return redisManager;
    }

    public PartyManager getPartyManager() {
        return partyManager;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public FriendManager getFriendManager() {
        return friendManager;
    }

    public ServerStatsManager getServerStatsManager() {
        return serverStatsManager;
    }

    public AnnouncementManager getAnnouncementManager() {
        return announcementManager;
    }

    public CaptchaManager getCaptchaManager() {
        return captchaManager;
    }

    public ModerationManager getModerationManager() {
        return moderationManager;
    }

    public CommandLoggerManager getCommandLoggerManager() {
        return commandLoggerManager;
    }
}
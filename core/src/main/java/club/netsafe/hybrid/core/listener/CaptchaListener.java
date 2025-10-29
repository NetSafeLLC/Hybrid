package club.netsafe.hybrid.core.listener;

import club.netsafe.hybrid.core.HybridCore;
import club.netsafe.hybrid.core.manager.CaptchaManager;
import club.netsafe.hybrid.core.manager.ConfigManager;
import club.netsafe.hybrid.core.objects.CaptchaSession;
import club.netsafe.hybrid.core.util.MessageUtils;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.event.ChatEvent;
import net.md_5.bungee.api.event.PlayerDisconnectEvent;
import net.md_5.bungee.api.event.PostLoginEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;
import net.md_5.bungee.event.EventPriority;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 21/09/25
 */

public class CaptchaListener implements Listener {

    private final HybridCore plugin;

    public CaptchaListener(HybridCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerJoin(PostLoginEvent event) {
        ProxiedPlayer player = event.getPlayer();
        ConfigManager configManager = plugin.getConfigManager();
        CaptchaManager captchaManager = plugin.getCaptchaManager();

        String uuid = player.getUniqueId().toString();
        String username = player.getName();

        boolean isFirstLogin = plugin.getDatabaseManager().isFirstLogin(uuid);

        plugin.getProxy().getScheduler().runAsync(plugin, () -> {
            plugin.getDatabaseManager().recordLogin(uuid, username);
        });

        String triggerMode = configManager.getConfig().getString("CAPTCHA.TRIGGER");

        boolean shouldTrigger = false;

        switch (triggerMode.toUpperCase()) {
            case "ALWAYS":
                shouldTrigger = true;
                break;
            case "FIRST_JOIN":
                shouldTrigger = isFirstLogin;
                break;
            case "PERMISSION":
                shouldTrigger = player.hasPermission("hybrid.captcha.required");
                break;
            default:
                shouldTrigger = false;
                break;
        }

        if (shouldTrigger && !player.hasPermission("hybrid.captcha.bypass")) {
            plugin.getProxy().getScheduler().schedule(plugin, () -> {
                if (player.isConnected()) {
                    captchaManager.startCaptcha(player);
                }
            }, 2, java.util.concurrent.TimeUnit.SECONDS);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onChat(ChatEvent event) {
        if (!(event.getSender() instanceof ProxiedPlayer)) {
            return;
        }

        ProxiedPlayer player = (ProxiedPlayer) event.getSender();
        CaptchaManager captchaManager = plugin.getCaptchaManager();

        if (captchaManager.hasPendingCaptcha(player)) {
            CaptchaSession session = captchaManager.getSession(player);

            event.setCancelled(true);

            String message = event.getMessage();

            if (message.startsWith("/")) {
                if (!message.toLowerCase().startsWith("/captcha")) {
                    ConfigManager configManager = plugin.getConfigManager();
                    MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.CAPTCHA.BLOCKED_COMMAND"));
                    return;
                }
            } else {
                if (session.getType() == CaptchaSession.CaptchaType.TITLE ||
                    session.getType() == CaptchaSession.CaptchaType.PAPER) {

                    captchaManager.validateCaptcha(player, message.trim());
                } else if (session.getType() == CaptchaSession.CaptchaType.GUI) {
                    try {
                        int position = Integer.parseInt(message.trim()) - 1;
                        if (position >= 0 && position <= 8) {
                            captchaManager.validateCaptcha(player, String.valueOf(position));
                        } else {
                            ConfigManager configManager = plugin.getConfigManager();
                            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.CAPTCHA.INVALID_POSITION"));
                        }
                    } catch (NumberFormatException e) {
                        ConfigManager configManager = plugin.getConfigManager();
                        MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.CAPTCHA.INVALID_NUMBER"));
                    }
                }
            }
        }
    }

    @EventHandler
    public void onPlayerDisconnect(PlayerDisconnectEvent event) {
        ProxiedPlayer player = event.getPlayer();
        CaptchaManager captchaManager = plugin.getCaptchaManager();

        if (captchaManager.hasPendingCaptcha(player)) {
            captchaManager.removeCaptcha(player);
        }
    }
}
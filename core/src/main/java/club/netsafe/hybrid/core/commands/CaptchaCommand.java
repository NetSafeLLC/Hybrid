package club.netsafe.hybrid.core.commands;

import club.netsafe.hybrid.core.HybridCore;
import club.netsafe.hybrid.core.manager.CaptchaManager;
import club.netsafe.hybrid.core.manager.ConfigManager;
import club.netsafe.hybrid.core.objects.CaptchaSession;
import club.netsafe.hybrid.core.util.MessageUtils;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Command;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 21/09/25
 */

public class CaptchaCommand extends Command {

    private final HybridCore plugin;

    public CaptchaCommand(HybridCore plugin) {
        super("captcha", "hybrid.command.captcha");
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        ConfigManager configManager = plugin.getConfigManager();
        CaptchaManager captchaManager = plugin.getCaptchaManager();

        if (args.length == 0) {
            MessageUtils.sendMessage(sender, configManager.getMessageList("COMMANDS.CAPTCHA.HELP"));
            return;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "start":
                handleStart(sender, args, captchaManager, configManager);
                break;
            case "check":
                handleCheck(sender, args, captchaManager, configManager);
                break;
            case "remove":
                handleRemove(sender, args, captchaManager, configManager);
                break;
            case "status":
                handleStatus(sender, captchaManager, configManager);
                break;
            case "test":
                handleTest(sender, captchaManager, configManager);
                break;
            case "help":
                MessageUtils.sendMessage(sender, configManager.getMessageList("COMMANDS.CAPTCHA.HELP"));
                break;
            default:
                if (sender instanceof ProxiedPlayer) {
                    handleCaptchaResponse((ProxiedPlayer) sender, args[0], captchaManager, configManager);
                } else {
                    MessageUtils.sendMessage(sender, configManager.getMessageList("COMMANDS.CAPTCHA.HELP"));
                }
                break;
        }
    }

    private void handleStart(CommandSender sender, String[] args, CaptchaManager captchaManager, ConfigManager configManager) {
        if (args.length < 2) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.CAPTCHA.START_USAGE"));
            return;
        }

        ProxiedPlayer target = ProxyServer.getInstance().getPlayer(args[1]);
        if (target == null) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.CAPTCHA.PLAYER_NOT_FOUND"));
            return;
        }

        if (captchaManager.hasPendingCaptcha(target)) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.CAPTCHA.ALREADY_HAS_CAPTCHA")
                    .replace("%player%", target.getName()));
            return;
        }

        captchaManager.startCaptcha(target);
        MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.CAPTCHA.STARTED")
                .replace("%player%", target.getName()));
    }

    private void handleCheck(CommandSender sender, String[] args, CaptchaManager captchaManager, ConfigManager configManager) {
        if (args.length < 2) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.CAPTCHA.CHECK_USAGE"));
            return;
        }

        ProxiedPlayer target = ProxyServer.getInstance().getPlayer(args[1]);
        if (target == null) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.CAPTCHA.PLAYER_NOT_FOUND"));
            return;
        }

        CaptchaSession session = captchaManager.getSession(target);
        if (session == null) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.CAPTCHA.NO_PENDING_CAPTCHA")
                    .replace("%player%", target.getName()));
            return;
        }

        String status = session.isCompleted() ?
            configManager.getMessage("COMMANDS.CAPTCHA.STATUS_COMPLETED") :
            configManager.getMessage("COMMANDS.CAPTCHA.STATUS_PENDING");

        for (String line : configManager.getMessageList("COMMANDS.CAPTCHA.CHECK_INFO")) {
            String message = line
                    .replace("%player%", target.getName())
                    .replace("%type%", session.getType().toString())
                    .replace("%status%", status)
                    .replace("%remaining%", String.valueOf(session.getRemainingSeconds()));
            MessageUtils.sendMessage(sender, message);
        }
    }

    private void handleRemove(CommandSender sender, String[] args, CaptchaManager captchaManager, ConfigManager configManager) {
        if (args.length < 2) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.CAPTCHA.REMOVE_USAGE"));
            return;
        }

        ProxiedPlayer target = ProxyServer.getInstance().getPlayer(args[1]);
        if (target == null) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.CAPTCHA.PLAYER_NOT_FOUND"));
            return;
        }

        if (!captchaManager.hasPendingCaptcha(target)) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.CAPTCHA.NO_PENDING_CAPTCHA")
                    .replace("%player%", target.getName()));
            return;
        }

        captchaManager.removeCaptcha(target);
        MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.CAPTCHA.REMOVED")
                .replace("%player%", target.getName()));
    }

    private void handleStatus(CommandSender sender, CaptchaManager captchaManager, ConfigManager configManager) {
        String mode = plugin.getConfigManager().getConfig().getString("CAPTCHA.MODE", "GUI");
        int timeout = plugin.getConfigManager().getConfig().getInt("CAPTCHA.TIMEOUT_SECONDS", 60);
        int activeSessions = captchaManager.getActiveSessions();

        for (String line : configManager.getMessageList("COMMANDS.CAPTCHA.STATUS")) {
            String message = line
                    .replace("%mode%", mode)
                    .replace("%timeout%", String.valueOf(timeout))
                    .replace("%active_sessions%", String.valueOf(activeSessions));
            MessageUtils.sendMessage(sender, message);
        }
    }

    private void handleTest(CommandSender sender, CaptchaManager captchaManager, ConfigManager configManager) {
        if (!(sender instanceof ProxiedPlayer)) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.PLAYER_ONLY"));
            return;
        }

        ProxiedPlayer player = (ProxiedPlayer) sender;

        if (captchaManager.hasPendingCaptcha(player)) {
            MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.CAPTCHA.ALREADY_HAS_CAPTCHA")
                    .replace("%player%", player.getName()));
            return;
        }

        captchaManager.startCaptcha(player);
        MessageUtils.sendMessage(sender, configManager.getMessage("COMMANDS.CAPTCHA.TEST_STARTED"));
    }

    private void handleCaptchaResponse(ProxiedPlayer player, String response, CaptchaManager captchaManager, ConfigManager configManager) {
        if (!captchaManager.hasPendingCaptcha(player)) {
            return;
        }

        boolean success = captchaManager.validateCaptcha(player, response);
        if (!success) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.CAPTCHA.INCORRECT"));
        }
    }
}
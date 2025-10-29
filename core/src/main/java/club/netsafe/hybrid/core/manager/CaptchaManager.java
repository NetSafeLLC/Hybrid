package club.netsafe.hybrid.core.manager;

import club.netsafe.hybrid.core.HybridCore;
import club.netsafe.hybrid.core.objects.CaptchaSession;
import club.netsafe.hybrid.core.util.MessageUtils;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.Title;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.scheduler.ScheduledTask;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 21/09/25
 */

public class CaptchaManager {

    private final HybridCore plugin;
    private final Map<UUID, CaptchaSession> activeSessions;
    private final Map<UUID, ScheduledTask> titleTasks;
    private final Random random;
    private ScheduledTask cleanupTask;

    public CaptchaManager(HybridCore plugin) {
        this.plugin = plugin;
        this.activeSessions = new HashMap<>();
        this.titleTasks = new HashMap<>();
        this.random = new Random();
        startCleanupTask();
    }

    private void startCleanupTask() {
        cleanupTask = ProxyServer.getInstance().getScheduler().schedule(plugin, () -> {
            cleanExpiredSessions();
        }, 30, 30, TimeUnit.SECONDS);
    }

    public void startCaptcha(ProxiedPlayer player) {
        if (activeSessions.containsKey(player.getUniqueId())) {
            return;
        }

        String modeConfig = plugin.getConfigManager().getConfig().getString("CAPTCHA.MODE");
        CaptchaSession.CaptchaType mode;

        try {
            mode = CaptchaSession.CaptchaType.valueOf(modeConfig.toUpperCase());
        } catch (IllegalArgumentException e) {
            mode = CaptchaSession.CaptchaType.GUI;
        }

        long timeoutMillis = plugin.getConfigManager().getConfig().getLong("CAPTCHA.TIMEOUT_SECONDS") * 1000;
        String correctAnswer = generateCaptchaAnswer(mode);

        CaptchaSession session = new CaptchaSession(player, mode, correctAnswer, timeoutMillis);
        activeSessions.put(player.getUniqueId(), session);

        presentCaptcha(session);
    }

    private String generateCaptchaAnswer(CaptchaSession.CaptchaType type) {
        switch (type) {
            case GUI:
                return String.valueOf(random.nextInt(9));
            case TITLE:
            case PAPER:
                return generateRandomCode();
            default:
                return "0";
        }
    }

    private String generateRandomCode() {
        StringBuilder code = new StringBuilder();
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        int length = plugin.getConfigManager().getConfig().getInt("CAPTCHA.CODE_LENGTH");

        for (int i = 0; i < length; i++) {
            code.append(chars.charAt(random.nextInt(chars.length())));
        }
        return code.toString();
    }

    private void presentCaptcha(CaptchaSession session) {
        ProxiedPlayer player = session.getPlayer();
        ConfigManager configManager = plugin.getConfigManager();

        switch (session.getType()) {
            case GUI:
                presentGuiCaptcha(session);
                break;
            case TITLE:
                presentTitleCaptcha(session);
                break;
            case PAPER:
                presentPaperCaptcha(session);
                break;
        }

        ProxyServer.getInstance().getScheduler().schedule(plugin, () -> {
            if (activeSessions.containsKey(player.getUniqueId()) && !session.isCompleted()) {
                handleCaptchaTimeout(session);
            }
        }, session.getTimeoutMillis(), TimeUnit.MILLISECONDS);
    }

    private void presentGuiCaptcha(CaptchaSession session) {
        ProxiedPlayer player = session.getPlayer();
        ConfigManager configManager = plugin.getConfigManager();

        MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.CAPTCHA.GUI_INSTRUCTIONS"));


        String message = configManager.getMessage("COMMANDS.CAPTCHA.GUI_GRID_HEADER");
        MessageUtils.sendMessage(player, message);

        int correctPosition = Integer.parseInt(session.getCorrectAnswer());
        for (int row = 0; row < 3; row++) {
            StringBuilder gridRow = new StringBuilder("§8[");
            for (int col = 0; col < 3; col++) {
                int position = row * 3 + col;
                if (position == correctPosition) {
                    gridRow.append("§a■§8");
                } else {
                    gridRow.append("§c■§8");
                }
                if (col < 2) gridRow.append(" ");
            }
            gridRow.append("]");
            MessageUtils.sendMessage(player, gridRow.toString());
        }

        MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.CAPTCHA.GUI_INSTRUCTIONS_BOTTOM")
                .replace("%position%", String.valueOf(correctPosition + 1)));
    }

    private void presentTitleCaptcha(CaptchaSession session) {
        ProxiedPlayer player = session.getPlayer();
        ConfigManager configManager = plugin.getConfigManager();

        String code = session.getCorrectAnswer();

        sendCaptchaTitle(player, configManager, code);

        MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.CAPTCHA.TITLE_INSTRUCTIONS")
                .replace("%code%", code));

        ScheduledTask titleTask = ProxyServer.getInstance().getScheduler().schedule(plugin, () -> {
            CaptchaSession currentSession = activeSessions.get(player.getUniqueId());
            if (currentSession != null && !currentSession.isCompleted() && !currentSession.isExpired()) {
                sendCaptchaTitle(player, configManager, code);
            } else {
                ScheduledTask task = titleTasks.remove(player.getUniqueId());
                if (task != null) {
                    task.cancel();
                }
            }
        }, 4, 4, TimeUnit.SECONDS);

        titleTasks.put(player.getUniqueId(), titleTask);
    }

    private void sendCaptchaTitle(ProxiedPlayer player, ConfigManager configManager, String code) {
        Title title = ProxyServer.getInstance().createTitle();
        title.title(new TextComponent(MessageUtils.color(configManager.getMessage("COMMANDS.CAPTCHA.TITLE_MAIN"))));
        title.subTitle(new TextComponent(MessageUtils.color(configManager.getMessage("COMMANDS.CAPTCHA.TITLE_CODE").replace("%code%", code))));
        title.fadeIn(10);
        title.stay(100);
        title.fadeOut(10);
        player.sendTitle(title);
    }

    private void presentPaperCaptcha(CaptchaSession session) {
        ProxiedPlayer player = session.getPlayer();
        ConfigManager configManager = plugin.getConfigManager();

        String code = session.getCorrectAnswer();

        presentTitleCaptcha(session);
    }

    public boolean validateCaptcha(ProxiedPlayer player, String input) {
        CaptchaSession session = activeSessions.get(player.getUniqueId());
        if (session == null || session.isCompleted() || session.isExpired()) {
            return false;
        }

        boolean correct = session.getCorrectAnswer().equalsIgnoreCase(input);

        if (correct) {
            session.setCompleted(true);
            activeSessions.remove(player.getUniqueId());
            cancelTitleTask(player.getUniqueId());
            handleCaptchaSuccess(session);
            return true;
        } else {
            handleCaptchaFailure(session);
            return false;
        }
    }

    private void handleCaptchaSuccess(CaptchaSession session) {
        ProxiedPlayer player = session.getPlayer();
        ConfigManager configManager = plugin.getConfigManager();

        MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.CAPTCHA.SUCCESS"));

        if (configManager.getConfig().getBoolean("CAPTCHA.LOG_RESULTS")) {
            plugin.getLogger().info("Player " + player.getName() + " completed CAPTCHA successfully (" + session.getType() + ")");
        }
    }

    private void handleCaptchaFailure(CaptchaSession session) {
        ProxiedPlayer player = session.getPlayer();
        ConfigManager configManager = plugin.getConfigManager();

        activeSessions.remove(player.getUniqueId());
        cancelTitleTask(player.getUniqueId());

        String failureAction = configManager.getConfig().getString("CAPTCHA.FAILURE_ACTION");
        executeAction(player, failureAction, "FAILURE", session);

        if (configManager.getConfig().getBoolean("CAPTCHA.LOG_RESULTS", true)) {
            plugin.getLogger().info("Player " + player.getName() + " failed CAPTCHA (" + session.getType() + ")");
        }
    }

    private void handleCaptchaTimeout(CaptchaSession session) {
        ProxiedPlayer player = session.getPlayer();
        ConfigManager configManager = plugin.getConfigManager();

        activeSessions.remove(player.getUniqueId());
        cancelTitleTask(player.getUniqueId());

        String timeoutAction = configManager.getConfig().getString("CAPTCHA.TIMEOUT_ACTION");
        executeAction(player, timeoutAction, "TIMEOUT", session);

        if (configManager.getConfig().getBoolean("CAPTCHA.LOG_RESULTS")) {
            plugin.getLogger().info("Player " + player.getName() + " timed out on CAPTCHA (" + session.getType() + ")");
        }
    }

    public boolean hasPendingCaptcha(ProxiedPlayer player) {
        CaptchaSession session = activeSessions.get(player.getUniqueId());
        return session != null && !session.isCompleted() && !session.isExpired();
    }

    public CaptchaSession getSession(ProxiedPlayer player) {
        return activeSessions.get(player.getUniqueId());
    }

    private void cleanExpiredSessions() {
        activeSessions.entrySet().removeIf(entry -> {
            CaptchaSession session = entry.getValue();
            if (session.isExpired() && !session.isCompleted()) {
                handleCaptchaTimeout(session);
                return true;
            }
            return false;
        });
    }

    public void removeCaptcha(ProxiedPlayer player) {
        activeSessions.remove(player.getUniqueId());
        cancelTitleTask(player.getUniqueId());
    }

    public void stop() {
        if (cleanupTask != null) {
            cleanupTask.cancel();
        }

        titleTasks.values().forEach(ScheduledTask::cancel);
        titleTasks.clear();

        activeSessions.clear();
    }

    public int getActiveSessions() {
        return activeSessions.size();
    }

    private void cancelTitleTask(UUID playerUUID) {
        ScheduledTask task = titleTasks.remove(playerUUID);
        if (task != null) {
            task.cancel();
        }
    }

    private void executeAction(ProxiedPlayer player, String action, String type, CaptchaSession session) {
        ConfigManager configManager = plugin.getConfigManager();

        switch (action.toUpperCase()) {
            case "KICK":
                String reason = configManager.getMessage("COMMANDS.CAPTCHA." + type + "_REASON");
                player.disconnect(MessageUtils.color(reason));
                break;

            case "BUNGEE_COMMAND":
                String bungeeCommand = configManager.getConfig().getString("CAPTCHA." + type + "_COMMAND", "");
                if (!bungeeCommand.isEmpty()) {
                    String command = bungeeCommand.replace("%player%", player.getName());
                    ProxyServer.getInstance().getPluginManager().dispatchCommand(ProxyServer.getInstance().getConsole(), command);
                }
                break;

            case "SPIGOT_COMMAND":
                String spigotCommand = configManager.getConfig().getString("CAPTCHA." + type + "_COMMAND", "");
                if (!spigotCommand.isEmpty() && player.getServer() != null) {
                    String command = spigotCommand.replace("%player%", player.getName());
                    player.getServer().getInfo().sendData("BungeeCord", createCommandData(command));
                }
                break;

            default:
                String defaultReason = configManager.getMessage("COMMANDS.CAPTCHA." + type + "_REASON");
                player.disconnect(MessageUtils.color(defaultReason));
                break;
        }
    }


    private byte[] createCommandData(String command) {
        try {
            java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
            java.io.DataOutputStream dos = new java.io.DataOutputStream(baos);
            dos.writeUTF("ExecuteCommand");
            dos.writeUTF(command);
            return baos.toByteArray();
        } catch (Exception e) {
            plugin.getLogger().warning("Error creating command data: " + e.getMessage());
            return new byte[0];
        }
    }
}
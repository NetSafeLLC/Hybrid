package club.netsafe.hybrid.core.objects;

import net.md_5.bungee.api.connection.ProxiedPlayer;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 21/09/25
 */

public class CaptchaSession {

    public enum CaptchaType {
        GUI, TITLE, PAPER
    }

    private final ProxiedPlayer player;
    private final CaptchaType type;
    private final String correctAnswer;
    private final long startTime;
    private final long timeoutMillis;
    private boolean completed;

    public CaptchaSession(ProxiedPlayer player, CaptchaType type, String correctAnswer, long timeoutMillis) {
        this.player = player;
        this.type = type;
        this.correctAnswer = correctAnswer;
        this.startTime = System.currentTimeMillis();
        this.timeoutMillis = timeoutMillis;
        this.completed = false;
    }

    public ProxiedPlayer getPlayer() {
        return player;
    }

    public CaptchaType getType() {
        return type;
    }

    public String getCorrectAnswer() {
        return correctAnswer;
    }

    public long getStartTime() {
        return startTime;
    }

    public long getTimeoutMillis() {
        return timeoutMillis;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }

    public boolean isExpired() {
        return System.currentTimeMillis() > (startTime + timeoutMillis);
    }

    public long getRemainingTime() {
        long remaining = (startTime + timeoutMillis) - System.currentTimeMillis();
        return Math.max(0, remaining);
    }

    public int getRemainingSeconds() {
        return (int) (getRemainingTime() / 1000);
    }
}
package club.netsafe.hybrid.core.commands;

import club.netsafe.hybrid.core.HybridCore;
import club.netsafe.hybrid.core.manager.ConfigManager;
import club.netsafe.hybrid.core.manager.FriendManager;
import club.netsafe.hybrid.core.util.MessageUtils;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Command;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 10/09/25
 */

public class FriendCommand extends Command {

    private final HybridCore plugin;

    public FriendCommand(HybridCore plugin) {
        super("friend", null, "friends", "f");
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (!(sender instanceof ProxiedPlayer)) {
            MessageUtils.sendMessage(sender, plugin.getConfigManager().getMessage("COMMANDS.PLAYER_ONLY"));
            return;
        }

        ProxiedPlayer player = (ProxiedPlayer) sender;

        if (args.length == 0) {
            MessageUtils.sendMessage(player, plugin.getConfigManager().getMessageList("COMMANDS.FRIEND.HELP"));
            return;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "add":
                handleAdd(player, args);
                break;
            case "remove":
                handleRemove(player, args);
                break;
            case "accept":
                handleAccept(player, args);
                break;
            case "deny":
                handleDeny(player, args);
                break;
            case "list":
                handleList(player);
                break;
            case "jump":
                handleJump(player, args);
                break;
            default:
                MessageUtils.sendMessage(player, plugin.getConfigManager().getMessageList("COMMANDS.FRIEND.HELP"));
                break;
        }
    }

    private void handleAdd(ProxiedPlayer player, String[] args) {
        ConfigManager configManager = plugin.getConfigManager();
        if (args.length < 2) {
            MessageUtils.sendMessage(player, configManager.getMessageList("COMMANDS.FRIEND.HELP"));
            return;
        }

        ProxiedPlayer target = ProxyServer.getInstance().getPlayer(args[1]);
        if (target == null || target.equals(player)) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.FRIEND.PLAYER_NOT_FOUND"));
            return;
        }

        FriendManager friendManager = plugin.getFriendManager();
        if (friendManager.areFriends(player.getUniqueId(), target.getUniqueId())) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.FRIEND.ALREADY_FRIENDS"));
            return;
        }

        if (friendManager.hasPendingRequest(target, player)) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.FRIEND.ALREADY_SENT_REQUEST"));
            return;
        }

        friendManager.sendFriendRequest(player, target);
        MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.FRIEND.REQUEST_SENT").replace("%player%", target.getName()));
        MessageUtils.sendMessage(target, configManager.getMessage("COMMANDS.FRIEND.REQUEST_RECEIVED").replace("%player%", player.getName()));
    }

    private void handleRemove(ProxiedPlayer player, String[] args) {
        ConfigManager configManager = plugin.getConfigManager();
        if (args.length < 2) {
            MessageUtils.sendMessage(player, configManager.getMessageList("COMMANDS.FRIEND.HELP"));
            return;
        }

        String targetName = args[1];
        FriendManager friendManager = plugin.getFriendManager();

        friendManager.getFriends(player.getUniqueId()).stream()
                .map(friendManager::getPlayerData)
                .map(CompletableFuture::join)
                .filter(playerData -> playerData != null && playerData.getName().equalsIgnoreCase(targetName))
                .findFirst()
                .ifPresent(playerData -> {
                    friendManager.removeFriend(player.getUniqueId(), playerData.getUuid());
                    MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.FRIEND.REMOVED").replace("%player%", playerData.getName()));
                    ProxiedPlayer targetOnline = ProxyServer.getInstance().getPlayer(playerData.getUuid());
                    if (targetOnline != null) {
                        MessageUtils.sendMessage(targetOnline, configManager.getMessage("COMMANDS.FRIEND.REMOVED_FROM").replace("%player%", player.getName()));
                    }
                });
    }

    private void handleAccept(ProxiedPlayer player, String[] args) {
        ConfigManager configManager = plugin.getConfigManager();
        if (args.length < 2) {
            MessageUtils.sendMessage(player, configManager.getMessageList("COMMANDS.FRIEND.HELP"));
            return;
        }

        ProxiedPlayer target = ProxyServer.getInstance().getPlayer(args[1]);
        if (target == null) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.FRIEND.PLAYER_NOT_FOUND"));
            return;
        }

        FriendManager friendManager = plugin.getFriendManager();
        if (!friendManager.hasPendingRequest(player, target)) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.FRIEND.NO_PENDING_REQUEST"));
            return;
        }

        friendManager.acceptFriendRequest(player, target);
        MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.FRIEND.REQUEST_ACCEPTED").replace("%player%", target.getName()));
        MessageUtils.sendMessage(target, configManager.getMessage("COMMANDS.FRIEND.REQUEST_ACCEPTED_BY").replace("%player%", player.getName()));
    }

    private void handleDeny(ProxiedPlayer player, String[] args) {
        ConfigManager configManager = plugin.getConfigManager();
        if (args.length < 2) {
            MessageUtils.sendMessage(player, configManager.getMessageList("COMMANDS.FRIEND.HELP"));
            return;
        }

        ProxiedPlayer target = ProxyServer.getInstance().getPlayer(args[1]);
        if (target == null) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.FRIEND.PLAYER_NOT_FOUND"));
            return;
        }

        FriendManager friendManager = plugin.getFriendManager();
        if (!friendManager.hasPendingRequest(player, target)) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.FRIEND.NO_PENDING_REQUEST"));
            return;
        }

        friendManager.denyFriendRequest(player, target);
        MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.FRIEND.REQUEST_DENIED").replace("%player%", target.getName()));
        MessageUtils.sendMessage(target, configManager.getMessage("COMMANDS.FRIEND.REQUEST_DENIED_BY").replace("%player%", player.getName()));
    }

    private void handleList(ProxiedPlayer player) {
        ConfigManager configManager = plugin.getConfigManager();
        FriendManager friendManager = plugin.getFriendManager();
        List<UUID> friends = friendManager.getFriends(player.getUniqueId());

        if (friends.isEmpty()) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.FRIEND.NO_FRIENDS"));
            return;
        }

        List<CompletableFuture<String>> friendFutures = new ArrayList<>();
        for (UUID friendUuid : friends) {
            friendFutures.add(formatFriend(friendUuid, friendManager, configManager));
        }

        CompletableFuture.allOf(friendFutures.toArray(new CompletableFuture[0])).thenRun(() -> {
            String friendListStr = friendFutures.stream()
                    .map(CompletableFuture::join)
                    .collect(Collectors.joining("\n"));

            long onlineCount = friends.stream().filter(uuid -> ProxyServer.getInstance().getPlayer(uuid) != null).count();

            List<String> format = configManager.getMessageList("COMMANDS.FRIEND.LIST_FORMAT");
            for (String line : format) {
                if (line.contains("%friends_list%")) {
                    if (!friendListStr.isEmpty()) {
                        player.sendMessage(friendListStr);
                    }
                } else {
                    MessageUtils.sendMessage(player, line
                            .replace("%online%", String.valueOf(onlineCount))
                            .replace("%total%", String.valueOf(friends.size())));
                }
            }
        });
    }

    private CompletableFuture<String> formatFriend(UUID friendUuid, FriendManager friendManager, ConfigManager configManager) {
        ProxiedPlayer friendOnline = ProxyServer.getInstance().getPlayer(friendUuid);
        if (friendOnline != null) {
            String serverName = friendOnline.getServer() != null ? friendOnline.getServer().getInfo().getName() : "N/A";
            return CompletableFuture.completedFuture(configManager.getMessage("COMMANDS.FRIEND.LIST_ENTRY_ONLINE")
                    .replace("%player%", friendOnline.getName())
                    .replace("%server%", serverName));
        } else {
            return friendManager.getPlayerData(friendUuid).thenApply(playerData -> {
                if (playerData != null) {
                    return configManager.getMessage("COMMANDS.FRIEND.LIST_ENTRY_OFFLINE")
                            .replace("%player%", playerData.getName());
                } else {
                    return "";
                }
            });
        }
    }

    private void handleJump(ProxiedPlayer player, String[] args) {
        ConfigManager configManager = plugin.getConfigManager();
        if (args.length < 2) {
            MessageUtils.sendMessage(player, configManager.getMessageList("COMMANDS.FRIEND.HELP"));
            return;
        }

        ProxiedPlayer target = ProxyServer.getInstance().getPlayer(args[1]);
        if (target == null) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.FRIEND.PLAYER_NOT_FOUND"));
            return;
        }

        if (!plugin.getFriendManager().areFriends(player.getUniqueId(), target.getUniqueId())) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.FRIEND.NOT_FRIENDS"));
            return;
        }

        MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.FRIEND.JUMP_SUCCESS").replace("%player%", target.getName()));
        player.connect(target.getServer().getInfo());
    }
}
package club.netsafe.hybrid.core.commands;

import club.netsafe.hybrid.core.HybridCore;
import club.netsafe.hybrid.core.manager.ConfigManager;
import club.netsafe.hybrid.core.manager.PartyManager;
import club.netsafe.hybrid.core.party.Party;
import club.netsafe.hybrid.core.util.MessageUtils;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Command;

import java.util.List;
import java.util.StringJoiner;

public class PartyCommand extends Command {

    private final HybridCore plugin;

    public PartyCommand(HybridCore plugin) {
        super("party", null, "p");
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (!(sender instanceof ProxiedPlayer)) {
            MessageUtils.sendMessage(sender, plugin.getConfigManager().getMessage("COMMANDS.PLAYER_ONLY"));
            return;
        }

        ProxiedPlayer player = (ProxiedPlayer) sender;
        PartyManager partyManager = plugin.getPartyManager();
        ConfigManager configManager = plugin.getConfigManager();
        Party party = partyManager.getPlayerParty(player);

        if (args.length == 0) {
            MessageUtils.sendMessage(player, configManager.getMessageList("COMMANDS.PARTY.HELP"));
            return;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "create":
                handleCreate(player, party, partyManager, configManager);
                break;
            case "invite":
                handleInvite(player, args, party, partyManager, configManager);
                break;
            case "accept":
                handleAccept(player, args, party, partyManager, configManager);
                break;
            case "deny":
                handleDeny(player, args, party, partyManager, configManager);
                break;
            case "kick":
                handleKick(player, args, party, partyManager, configManager);
                break;
            case "leave":
                handleLeave(player, party, partyManager, configManager);
                break;
            case "disband":
                handleDisband(player, party, partyManager, configManager);
                break;
            case "promote":
                handlePromote(player, args, party, configManager);
                break;
            case "info":
                handleInfo(player, party, configManager);
                break;
            case "list":
                handleList(player, partyManager, configManager);
                break;
            case "toggle":
                handleToggle(player, party, configManager);
                break;
            case "chat":
                if (args.length == 1) {
                    handleToggleChat(player, party, configManager);
                } else {
                    handleSingleMessageChat(player, args, party, configManager);
                }
                break;
            case "join":
                handleJoin(player, args, partyManager, configManager);
                break;
            case "help":
                MessageUtils.sendMessage(player, configManager.getMessageList("COMMANDS.PARTY.HELP"));
                break;
            default:
                if (ProxyServer.getInstance().getPlayer(args[0]) != null) {
                    handleInvite(player, new String[]{"invite", args[0]}, party, partyManager, configManager);
                } else {
                    MessageUtils.sendMessage(player, configManager.getMessageList("COMMANDS.PARTY.HELP"));
                }
                break;
        }
    }

    private void handleCreate(ProxiedPlayer player, Party party, PartyManager partyManager, ConfigManager configManager) {
        if (party != null) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.ALREADY_IN_PARTY"));
            return;
        }

        Party newParty = partyManager.createParty(player);
        MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.CREATED"));
    }

    private void handleInfo(ProxiedPlayer player, Party party, ConfigManager configManager) {
        if (party == null) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.NOT_IN_PARTY"));
            return;
        }

        String leaderName = party.getLeader().getName();
        StringJoiner memberNames = new StringJoiner(", ");
        party.getMembers().stream().map(CommandSender::getName).forEach(memberNames::add);

        for (String line : configManager.getMessageList("COMMANDS.PARTY.INFO")) {
            MessageUtils.sendMessage(player, line.replace("%leader%", leaderName)
                    .replace("%count%", String.valueOf(party.getMembers().size()))
                    .replace("%members%", memberNames.toString()));
        }
    }

    private void handleList(ProxiedPlayer player, PartyManager partyManager, ConfigManager configManager) {
        List<Party> publicParties = partyManager.getPublicParties();
        if (publicParties.isEmpty()) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.NO_PUBLIC_PARTIES"));
            return;
        }

        MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.PUBLIC_PARTIES_HEADER"));
        for (Party party : publicParties) {
            TextComponent message = new TextComponent(MessageUtils.color(
                    configManager.getMessage("COMMANDS.PARTY.PUBLIC_PARTIES_ENTRY")
                            .replace("%leader%", party.getLeader().getName())
                            .replace("%count%", String.valueOf(party.getMembers().size()))
                            .replace("%max%", "N/A")
            ));
            message.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/party join " + party.getLeader().getName()));
            player.sendMessage(message);
        }
    }

    private void handleToggle(ProxiedPlayer player, Party party, ConfigManager configManager) {
        if (party == null) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.NOT_IN_PARTY"));
            return;
        }
        if (!party.getLeader().equals(player)) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.NOT_LEADER"));
            return;
        }

        party.setPublic(!party.isPublic());
        if (party.isPublic()) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.TOGGLED_PUBLIC"));
        } else {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.TOGGLED_PRIVATE"));
        }
    }

    private void handleToggleChat(ProxiedPlayer player, Party party, ConfigManager configManager) {
        if (party == null) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.NOT_IN_PARTY"));
            return;
        }

        PartyManager partyManager = plugin.getPartyManager();
        boolean isInChatMode = partyManager.isInPartyChatMode(player.getUniqueId());
        partyManager.setPartyChatMode(player.getUniqueId(), !isInChatMode);

        if (!isInChatMode) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.CHAT_ENABLED"));
        } else {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.CHAT_DISABLED"));
        }
    }

    private void handleSingleMessageChat(ProxiedPlayer player, String[] args, Party party, ConfigManager configManager) {
        if (party == null) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.NOT_IN_PARTY"));
            return;
        }
        if (args.length < 2) {
            MessageUtils.sendMessage(player, configManager.getMessageList("COMMANDS.PARTY.HELP"));
            return;
        }
        StringJoiner message = new StringJoiner(" ");
        for (int i = 1; i < args.length; i++) {
            message.add(args[i]);
        }
        String formattedMessage = configManager.getMessage("COMMANDS.PARTY.CHAT_FORMAT")
                .replace("%player%", player.getName())
                .replace("%message%", message.toString());
        party.broadcast(formattedMessage);
    }

    private void handleJoin(ProxiedPlayer player, String[] args, PartyManager partyManager, ConfigManager configManager) {
        if (partyManager.getPlayerParty(player) != null) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.ALREADY_IN_PARTY"));
            return;
        }
        if (args.length < 2) {
            MessageUtils.sendMessage(player, configManager.getMessageList("COMMANDS.PARTY.HELP"));
            return;
        }

        ProxiedPlayer targetLeader = ProxyServer.getInstance().getPlayer(args[1]);
        if (targetLeader == null) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.PLAYER_NOT_FOUND"));
            return;
        }

        Party publicParty = partyManager.getPlayerParty(targetLeader);
        if (publicParty == null || !publicParty.isPublic()) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.NO_PUBLIC_PARTIES"));
            return;
        }

        partyManager.addPlayerToParty(publicParty, player);
        publicParty.broadcast(configManager.getMessage("COMMANDS.PARTY.PLAYER_JOINED").replace("%player%", player.getName()));
        MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.JOINED").replace("%leader%", publicParty.getLeader().getName()));
    }

    private void handleInvite(ProxiedPlayer player, String[] args, Party party, PartyManager partyManager, ConfigManager configManager) {
        if (args.length < 2) {
            MessageUtils.sendMessage(player, configManager.getMessageList("COMMANDS.PARTY.HELP"));
            return;
        }

        ProxiedPlayer target = ProxyServer.getInstance().getPlayer(args[1]);
        if (target == null || target.equals(player)) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.PLAYER_NOT_FOUND"));
            return;
        }

        if (party == null) {
            party = partyManager.createParty(player);
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.CREATED_AND_INVITED").replace("%player%", target.getName()));
        } else {
            if (!party.getLeader().equals(player)) {
                MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.NOT_LEADER"));
                return;
            }
            if (party.isMember(target)) {
                MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.PLAYER_ALREADY_IN_PARTY"));
                return;
            }
            if (party.isInvited(target)) {
                MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.PLAYER_ALREADY_INVITED"));
                return;
            }
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.INVITE_SENT").replace("%player%", target.getName()));
        }

        partyManager.invitePlayerToParty(party, target);
        MessageUtils.sendMessage(target, configManager.getMessage("COMMANDS.PARTY.INVITE_RECEIVED").replace("%player%", player.getName()));
    }

    private void handleAccept(ProxiedPlayer player, String[] args, Party party, PartyManager partyManager, ConfigManager configManager) {
        if (party != null) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.ALREADY_IN_PARTY"));
            return;
        }
        if (args.length < 2) {
            MessageUtils.sendMessage(player, configManager.getMessageList("COMMANDS.PARTY.HELP"));
            return;
        }

        Party invitedParty = partyManager.getPendingInvitation(player);
        if (invitedParty == null || !invitedParty.getLeader().getName().equalsIgnoreCase(args[1])) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.NO_PENDING_INVITATION"));
            return;
        }

        partyManager.removePlayerInvitation(player);
        partyManager.addPlayerToParty(invitedParty, player);
        invitedParty.broadcast(configManager.getMessage("COMMANDS.PARTY.PLAYER_JOINED").replace("%player%", player.getName()));
    }
    
    private void handleDeny(ProxiedPlayer player, String[] args, Party party, PartyManager partyManager, ConfigManager configManager) {
        if (party != null) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.ALREADY_IN_PARTY"));
            return;
        }
        if (args.length < 2) {
            MessageUtils.sendMessage(player, configManager.getMessageList("COMMANDS.PARTY.HELP"));
            return;
        }

        Party invitedParty = partyManager.getPendingInvitation(player);
        if (invitedParty == null || !invitedParty.getLeader().getName().equalsIgnoreCase(args[1])) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.NO_PENDING_INVITATION"));
            return;
        }

        partyManager.removePlayerInvitation(player);
        MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.INVITATION_DENIED").replace("%leader%", invitedParty.getLeader().getName()));
        MessageUtils.sendMessage(invitedParty.getLeader(), configManager.getMessage("COMMANDS.PARTY.INVITATION_DENIED_LEADER").replace("%player%", player.getName()));
    }

    private void handleKick(ProxiedPlayer player, String[] args, Party party, PartyManager partyManager, ConfigManager configManager) {
        if (party == null) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.NOT_IN_PARTY"));
            return;
        }
        if (!party.getLeader().equals(player)) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.NOT_LEADER"));
            return;
        }
        if (args.length < 2) {
            MessageUtils.sendMessage(player, configManager.getMessageList("COMMANDS.PARTY.HELP"));
            return;
        }

        ProxiedPlayer target = ProxyServer.getInstance().getPlayer(args[1]);
        if (target == null || !party.isMember(target)) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.PLAYER_NOT_IN_PARTY"));
            return;
        }
        if (player.equals(target)) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.CANNOT_KICK_LEADER"));
            return;
        }

        partyManager.removePlayerFromParty(party, target);
        party.broadcast(configManager.getMessage("COMMANDS.PARTY.PLAYER_KICKED_BROADCAST").replace("%player%", target.getName()));
        MessageUtils.sendMessage(target, configManager.getMessage("COMMANDS.PARTY.KICKED"));
    }

    private void handleLeave(ProxiedPlayer player, Party party, PartyManager partyManager, ConfigManager configManager) {
        if (party == null) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.NOT_IN_PARTY"));
            return;
        }
        if (party.getLeader().equals(player)) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.LEADER_CANNOT_LEAVE"));
            return;
        }

        partyManager.removePlayerFromParty(party, player);
        party.broadcast(configManager.getMessage("COMMANDS.PARTY.PLAYER_LEFT").replace("%player%", player.getName()));
        MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.LEFT"));
    }

    private void handleDisband(ProxiedPlayer player, Party party, PartyManager partyManager, ConfigManager configManager) {
        if (party == null) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.NOT_IN_PARTY"));
            return;
        }
        if (!party.getLeader().equals(player)) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.NOT_LEADER"));
            return;
        }

        party.broadcast(configManager.getMessage("COMMANDS.PARTY.DISBANDED"));
        partyManager.disbandParty(party);
    }

    private void handlePromote(ProxiedPlayer player, String[] args, Party party, ConfigManager configManager) {
        if (party == null) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.NOT_IN_PARTY"));
            return;
        }
        if (!party.getLeader().equals(player)) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.NOT_LEADER"));
            return;
        }
        if (args.length < 2) {
            MessageUtils.sendMessage(player, configManager.getMessageList("COMMANDS.PARTY.HELP"));
            return;
        }

        ProxiedPlayer target = ProxyServer.getInstance().getPlayer(args[1]);
        if (target == null || !party.isMember(target) || player.equals(target)) {
            MessageUtils.sendMessage(player, configManager.getMessage("COMMANDS.PARTY.PLAYER_NOT_IN_PARTY"));
            return;
        }

        party.setLeader(target);
        party.broadcast(configManager.getMessage("COMMANDS.PARTY.PROMOTED").replace("%player%", target.getName()));
    }
}

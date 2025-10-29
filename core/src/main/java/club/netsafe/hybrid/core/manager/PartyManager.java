package club.netsafe.hybrid.core.manager;

import club.netsafe.hybrid.core.HybridCore;
import club.netsafe.hybrid.core.party.Party;
import net.md_5.bungee.api.connection.ProxiedPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class PartyManager {

    private final Map<UUID, Party> parties;
    private final Map<UUID, Party> playerParties;
    private final Map<UUID, Party> pendingInvitations;
    private final Set<UUID> partyChatModePlayers = ConcurrentHashMap.newKeySet();
    private final HybridCore plugin;

    public PartyManager(HybridCore plugin) {
        this.plugin = plugin;
        this.parties = new HashMap<>();
        this.playerParties = new HashMap<>();
        this.pendingInvitations = new HashMap<>();
    }

    public Party createParty(ProxiedPlayer leader) {
        Party party = new Party(leader);
        parties.put(party.getPartyId(), party);
        playerParties.put(leader.getUniqueId(), party);
        return party;
    }

    public void disbandParty(Party party) {
        parties.remove(party.getPartyId());
        for (ProxiedPlayer member : party.getMembers()) {
            playerParties.remove(member.getUniqueId());
            removePartyChatMode(member.getUniqueId());
        }
        pendingInvitations.entrySet().removeIf(entry -> entry.getValue().equals(party));
    }

    public Party getParty(UUID partyId) {
        return parties.get(partyId);
    }

    public List<Party> getPublicParties() {
        return parties.values().stream()
                .filter(Party::isPublic)
                .collect(Collectors.toList());
    }

    public Party getPlayerParty(ProxiedPlayer player) {
        return playerParties.get(player.getUniqueId());
    }

    public void addPlayerToParty(Party party, ProxiedPlayer player) {
        party.addMember(player);
        playerParties.put(player.getUniqueId(), party);
    }

    public void removePlayerFromParty(Party party, ProxiedPlayer player) {
        party.removeMember(player);
        playerParties.remove(player.getUniqueId());
        removePartyChatMode(player.getUniqueId());
    }

    public void invitePlayerToParty(Party party, ProxiedPlayer player) {
        party.addInvitedPlayer(player);
        pendingInvitations.put(player.getUniqueId(), party);
    }

    public void removePlayerInvitation(ProxiedPlayer player) {
        pendingInvitations.remove(player.getUniqueId());
    }

    public Party getPendingInvitation(ProxiedPlayer player) {
        return pendingInvitations.get(player.getUniqueId());
    }

    public void setPartyChatMode(UUID playerUuid, boolean enabled) {
        if (enabled) {
            partyChatModePlayers.add(playerUuid);
        } else {
            partyChatModePlayers.remove(playerUuid);
        }
    }

    public boolean isInPartyChatMode(UUID playerUuid) {
        return partyChatModePlayers.contains(playerUuid);
    }

    public void removePartyChatMode(UUID playerUuid) {
        partyChatModePlayers.remove(playerUuid);
    }

    public void handlePlayerDisconnect(ProxiedPlayer player) {
        Party party = getPlayerParty(player);
        if (party != null) {
            if (party.getLeader().equals(player)) {
                disbandParty(party);
            } else {
                removePlayerFromParty(party, player);
                String message = plugin.getConfigManager().getMessage("COMMANDS.PARTY.PLAYER_DISCONNECTED")
                        .replace("%player%", player.getName());
                party.broadcast(message);
            }
        }

        removePlayerInvitation(player);
    }
}

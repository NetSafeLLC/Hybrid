package club.netsafe.hybrid.core.party;

import club.netsafe.hybrid.core.util.MessageUtils;
import net.md_5.bungee.api.connection.ProxiedPlayer;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 10/09/25
 */

public class Party {

    private final UUID partyId;
    private ProxiedPlayer leader;
    private final Set<ProxiedPlayer> members;
    private final Set<ProxiedPlayer> invitedPlayers;
    private boolean isPublic;

    public Party(ProxiedPlayer leader) {
        this.partyId = UUID.randomUUID();
        this.leader = leader;
        this.members = new HashSet<>();
        this.invitedPlayers = new HashSet<>();
        this.members.add(leader);
        this.isPublic = false;
    }

    public UUID getPartyId() {
        return partyId;
    }

    public ProxiedPlayer getLeader() {
        return leader;
    }

    public void setLeader(ProxiedPlayer leader) {
        this.leader = leader;
    }

    public Set<ProxiedPlayer> getMembers() {
        return members;
    }

    public void addMember(ProxiedPlayer player) {
        this.members.add(player);
    }

    public void removeMember(ProxiedPlayer player) {
        this.members.remove(player);
    }

    public void addInvitedPlayer(ProxiedPlayer player) {
        this.invitedPlayers.add(player);
    }

    public void removeInvitedPlayer(ProxiedPlayer player) {
        this.invitedPlayers.remove(player);
    }

    public boolean isMember(ProxiedPlayer player) {
        return members.contains(player);
    }

    public boolean isInvited(ProxiedPlayer player) {
        return invitedPlayers.contains(player);
    }

    public void broadcast(String message) {
        for (ProxiedPlayer member : members) {
            MessageUtils.sendMessage(member, message);
        }
    }

    public boolean isPublic() {
        return isPublic;
    }

    public void setPublic(boolean aPublic) {
        isPublic = aPublic;
    }
}
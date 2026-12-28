package remote;

import java.io.Serializable;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;
import messages.CovidMessage;

/** COMMON FILE: the methods one peer can call on another through RMI. */
public interface ParticipantRemote extends Remote {

    /** Name under which every peer binds itself in its OWN registry. */
    String BINDING = "CNDS";

    /** Identity of this peer. */
    PeerInfo getInfo() throws RemoteException;

    /** Join step 1: ask this peer to reserve the newcomer's name. */
    JoinReply reserveName(PeerInfo newcomer) throws RemoteException;

    /** Cancel a reservation when the join fails. */
    void cancelReservation(String peerId) throws RemoteException;

    /**
     * Join step 2: add the newcomer to the peer list.
     * Returns how many messages this peer had sent before adding it.
     */
    int addPeer(PeerInfo newcomer) throws RemoteException;

    /** A peer is leaving the group. */
    void removePeer(String peerId) throws RemoteException;

    /** Deliver a notification to this peer. */
    void receiveMessage(CovidMessage message) throws RemoteException;

    /** Everything needed to identify and call a peer. */
    class PeerInfo implements Serializable {
        private static final long serialVersionUID = 1L;
        public final String id;
        public final String name;
        public final ParticipantRemote stub;

        public PeerInfo(String id, String name, ParticipantRemote stub) {
            this.id = id;
            this.name = name;
            this.stub = stub;
        }
    }

    /** Answer to reserveName. */
    class JoinReply implements Serializable {
        private static final long serialVersionUID = 1L;
        public final boolean accepted;
        public final List<PeerInfo> knownPeers; // members and peers still joining

        public JoinReply(boolean accepted, List<PeerInfo> knownPeers) {
            this.accepted = accepted;
            this.knownPeers = knownPeers;
        }
    }
}

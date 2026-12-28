package network;

import java.rmi.NoSuchObjectException;
import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.*;
import messages.CovidMessage;
import remote.ParticipantRemote;

/**
 * A peer in CNDS. It both offers remote methods and calls them on others.
 * Each peer runs its own RMI registry, so there is no central server.
 */
public class Participant implements ParticipantRemote {

    /** Plug-in point for the causal ordering module. */
    public interface OrderingHandler {
        /** Called once after joining: messages already sent by each peer. */
        void start(Map<String, Integer> baseline);
        /** Clock entries (delivered counts) to attach to an outgoing message. */
        Map<String, Integer> snapshot();
        /** A message arrived from the network. */
        void receive(CovidMessage message);
        void peerLeft(String peerId);
    }

    private final String id = UUID.randomUUID().toString();
    private final String name;
    private final OrderingHandler ordering;

    // The fields below are guarded by "lock". Never make a remote call while holding it.
    private final Object lock = new Object();
    private final Map<String, PeerInfo> peers = new HashMap<>();   // members, excluding me
    private final Map<String, PeerInfo> pending = new HashMap<>(); // names reserved by joiners
    private final List<CovidMessage> early = new ArrayList<>();    // arrived while I was joining
    private int sentCount = 0;
    private boolean joined = false;
    private boolean founder = false;

    private Registry registry;
    private PeerInfo self;

    public Participant(String name, OrderingHandler ordering) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Name must not be empty");
        }
        this.name = name.trim();
        this.ordering = ordering;
    }

    // ---------------- joining and leaving ----------------

    /** The first participant creates the group. */
    public void createGroup(String myHost, int myPort) throws RemoteException {
        startRmi(myHost, myPort);
        synchronized (lock) {
            ordering.start(new HashMap<>());
            founder = true;
            joined = true;
        }
    }

    /** Join by contacting ANY current member. */
    public void join(String myHost, int myPort, String contactHost, int contactPort)
            throws Exception {
        startRmi(myHost, myPort);
        Map<String, PeerInfo> found = new LinkedHashMap<>();
        try {
            Registry other = LocateRegistry.getRegistry(contactHost, contactPort);
            ParticipantRemote contact = (ParticipantRemote) other.lookup(BINDING);
            PeerInfo first = contact.getInfo();
            found.put(first.id, first);
            reserveEverywhere(found);
        } catch (Exception e) {
            for (PeerInfo p : found.values()) {
                try { p.stub.cancelReservation(id); } catch (RemoteException ignored) { }
            }
            stopRmi();
            throw e;
        }

        Map<String, Integer> baseline = new HashMap<>();
        for (PeerInfo p : found.values()) {
            synchronized (lock) { peers.put(p.id, p); }
            try {
                baseline.put(p.id, p.stub.addPeer(self));
            } catch (RemoteException e) {
                drop(p.id);
            }
        }

        synchronized (lock) {
            ordering.start(baseline);
            early.forEach(ordering::receive);
            early.clear();
            joined = true;
        }
    }

    /** Ask every peer, including ones discovered on the way, to reserve my name. */
    private void reserveEverywhere(Map<String, PeerInfo> found) throws RemoteException {
        Deque<PeerInfo> toAsk = new ArrayDeque<>(found.values());
        while (!toAsk.isEmpty()) {
            PeerInfo peer = toAsk.remove();
            JoinReply reply;
            try {
                reply = peer.stub.reserveName(self);
            } catch (RemoteException e) {
                found.remove(peer.id); // it left or crashed
                continue;
            }
            if (!reply.accepted) {
                throw new IllegalStateException("The name '" + name + "' is already taken");
            }
            for (PeerInfo p : reply.knownPeers) {
                if (!p.id.equals(id) && !found.containsKey(p.id)) {
                    found.put(p.id, p);
                    toAsk.add(p);
                }
            }
        }
        if (found.isEmpty()) {
            throw new RemoteException("No member could be reached");
        }
    }

    /** Leave the group. The first participant is not allowed to leave. */
    public void leave() {
        List<PeerInfo> targets;
        synchronized (lock) {
            if (founder) {
                throw new IllegalStateException("The first participant cannot leave");
            }
            if (!joined) return;
            joined = false;
            targets = new ArrayList<>(peers.values());
            peers.clear();
        }
        for (PeerInfo p : targets) {
            try { p.stub.removePeer(id); } catch (RemoteException ignored) { }
        }
        stopRmi();
    }

    // ---------------- messaging ----------------

    /** Send a notification to all other participants. */
    public void broadcast(String content) {
        CovidMessage message;
        List<PeerInfo> targets;
        synchronized (lock) {
            if (!joined) throw new IllegalStateException("Not in a group");
            Map<String, Integer> clock = new HashMap<>(ordering.snapshot());
            clock.put(id, ++sentCount);
            message = new CovidMessage(id, name, content, clock);
            targets = new ArrayList<>(peers.values());
        }
        for (PeerInfo p : targets) {
            try {
                p.stub.receiveMessage(message);
            } catch (RemoteException e) {
                System.out.println(p.name + " is unreachable, removing it");
                drop(p.id);
            }
        }
    }

    /** Names of all current members, including me. */
    public List<String> getPeerNames() {
        List<String> names = new ArrayList<>();
        names.add(name);
        synchronized (lock) {
            for (PeerInfo p : peers.values()) names.add(p.name);
        }
        Collections.sort(names);
        return names;
    }

    // ---------------- remote methods ----------------

    @Override
    public PeerInfo getInfo() {
        return self;
    }

    @Override
    public JoinReply reserveName(PeerInfo newcomer) {
        removeDeadHolder(newcomer.name);
        synchronized (lock) {
            List<PeerInfo> known = new ArrayList<>(peers.values());
            known.addAll(pending.values());
            known.add(self);
            for (PeerInfo p : known) {
                if (p.name.equalsIgnoreCase(newcomer.name)) {
                    return new JoinReply(false, new ArrayList<>());
                }
            }
            pending.put(newcomer.id, newcomer);
            return new JoinReply(true, known);
        }
    }

    @Override
    public void cancelReservation(String peerId) {
        synchronized (lock) { pending.remove(peerId); }
    }

    @Override
    public int addPeer(PeerInfo newcomer) {
        int count;
        synchronized (lock) {
            pending.remove(newcomer.id);
            peers.put(newcomer.id, newcomer);
            count = sentCount;
        }
        System.out.println(newcomer.name + " joined the group");
        return count;
    }

    @Override
    public void removePeer(String peerId) {
        drop(peerId);
    }

    @Override
    public void receiveMessage(CovidMessage message) {
        synchronized (lock) {
            if (joined) ordering.receive(message);
            else early.add(message);
        }
    }

    // ---------------- helpers ----------------

    private void drop(String peerId) {
        PeerInfo gone;
        synchronized (lock) {
            pending.remove(peerId);
            gone = peers.remove(peerId);
            if (gone != null) ordering.peerLeft(peerId);
        }
        if (gone != null) System.out.println(gone.name + " left the group");
    }

    /** A crashed peer must not keep its name forever. */
    private void removeDeadHolder(String wanted) {
        List<PeerInfo> holders = new ArrayList<>();
        synchronized (lock) {
            holders.addAll(peers.values());
            holders.addAll(pending.values());
        }
        for (PeerInfo p : holders) {
            if (p.name.equalsIgnoreCase(wanted)) {
                try { p.stub.getInfo(); } catch (RemoteException e) { drop(p.id); }
            }
        }
    }

    private void startRmi(String myHost, int myPort) throws RemoteException {
        // The address other computers use to call me
        System.setProperty("java.rmi.server.hostname", myHost);
        System.setProperty("sun.rmi.transport.tcp.responseTimeout", "5000");
        registry = LocateRegistry.createRegistry(myPort);
        ParticipantRemote stub =
                (ParticipantRemote) UnicastRemoteObject.exportObject(this, myPort);
        self = new PeerInfo(id, name, stub);
        registry.rebind(BINDING, stub);
    }

    private void stopRmi() {
        try {
            registry.unbind(BINDING);
            UnicastRemoteObject.unexportObject(this, true);
            UnicastRemoteObject.unexportObject(registry, true);
        } catch (NoSuchObjectException | NotBoundException ignored) {
        } catch (RemoteException e) {
            System.out.println("Error while closing RMI: " + e.getMessage());
        }
    }

    // ---------------- console test ----------------

    public static void main(String[] args) throws Exception {
        if (args.length != 3 && args.length != 5) {
            System.out.println("Usage: <name> <myIP> <myPort> [memberIP memberPort]");
            return;
        }
        // Temporary handler with NO causal ordering; replace with the real module.
        OrderingHandler simple = new OrderingHandler() {
            public void start(Map<String, Integer> baseline) { }
            public Map<String, Integer> snapshot() { return new HashMap<>(); }
            public void receive(CovidMessage m) { System.out.println(m); }
            public void peerLeft(String peerId) { }
        };

        Participant me = new Participant(args[0], simple);
        int port = Integer.parseInt(args[2]);
        try {
            if (args.length == 3) me.createGroup(args[1], port);
            else me.join(args[1], port, args[3], Integer.parseInt(args[4]));
        } catch (Exception e) {
            System.out.println("Could not start: " + e.getMessage());
            System.exit(1);
        }
        System.out.println("Ready. Commands: list, send <text>, leave");

        Scanner in = new Scanner(System.in);
        while (in.hasNextLine()) {
            String line = in.nextLine().trim();
            if (line.equals("list")) {
                System.out.println(me.getPeerNames());
            } else if (line.startsWith("send ")) {
                me.broadcast(line.substring(5));
            } else if (line.equals("leave")) {
                try {
                    me.leave();
                    break;
                } catch (IllegalStateException e) {
                    System.out.println(e.getMessage());
                }
            }
        }
        System.exit(0);
    }
}
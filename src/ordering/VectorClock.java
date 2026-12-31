package ordering;

import java.util.*;
import java.util.function.Consumer;
import messages.CovidMessage;
import network.Participant;

/**
 * Causal ordering: a message is delivered only after every message its sender
 * had delivered (or sent) before sending it. Clock keys are participant ids.
 *
 * Usage:
 *   VectorClock clock = new VectorClock(message -> showOnScreen(message));
 *   Participant me = new Participant(name, clock);
 *   me.createGroup(...) or me.join(...);
 *   clock.setSelfId(me.getInfo().id);   // before the first broadcast
 *
 * The delivery callback runs while Participant holds its lock: it must return
 * quickly and must not call broadcast(). A Swing GUI should use invokeLater.
 */
public class VectorClock implements Participant.OrderingHandler {

    private final Consumer<CovidMessage> deliver;
    private final Map<String, Integer> delivered = new HashMap<>(); // id -> messages delivered
    private final Set<String> departed = new HashSet<>();
    private final List<CovidMessage> waiting = new ArrayList<>();   // in arrival order
    private String selfId;

    public VectorClock(Consumer<CovidMessage> deliver) {
        this.deliver = deliver;
    }

    /** My own id: others' clocks count my messages, which I never "receive". */
    public synchronized void setSelfId(String id) {
        selfId = id;
        drain();
    }

    @Override
    public synchronized void start(Map<String, Integer> baseline) {
        // departed is kept: join() can report a dead peer before calling start()
        delivered.putAll(baseline);
    }

    @Override
    public synchronized Map<String, Integer> snapshot() {
        if (selfId == null) throw new IllegalStateException("Call setSelfId after joining");
        Map<String, Integer> copy = new HashMap<>(delivered);
        // Omitted so that later joiners never wait for a peer they cannot hear from
        copy.keySet().removeAll(departed);
        return copy;
    }

    @Override
    public synchronized void receive(CovidMessage message) {
        if (number(message) <= count(message.getSenderId())) return; // duplicate
        waiting.add(message);
        drain();
    }

    @Override
    public synchronized void peerLeft(String peerId) {
        departed.add(peerId);
        drain(); // messages may be waiting for something that will never arrive
    }

    /** Deliver everything that is ready, rescanning because each delivery can unblock more. */
    private void drain() {
        for (int i = 0; i < waiting.size(); i++) {
            CovidMessage m = waiting.get(i);
            if (number(m) <= count(m.getSenderId())) {
                waiting.remove(i--); // second copy of a message that was held
                continue;
            }
            if (ready(m)) {
                waiting.remove(i);
                delivered.merge(m.getSenderId(), number(m), Math::max);
                deliver.accept(m);
                i = -1;
            }
        }
    }

    private boolean ready(CovidMessage m) {
        String sender = m.getSenderId();
        // Next in order from this sender. A departed sender cannot fill a gap any more.
        boolean gap = number(m) != count(sender) + 1;
        if (gap && (!departed.contains(sender) || holds(sender, number(m) - 1))) return false;

        for (Map.Entry<String, Integer> e : m.getVectorClock().entrySet()) {
            String id = e.getKey();
            if (id.equals(sender) || id.equals(selfId) || e.getValue() <= count(id)) continue;
            // A departed peer's message is still worth waiting for only if it is here
            // Known limit: an id unknown to a joiner (peer crashed during the join) blocks;
            // fixing it needs Participant to report members as they are added.
            if (!departed.contains(id) || holds(id, e.getValue())) return false;
        }
        return true;
    }

    /** Is a message from this sender, numbered at most max, still waiting? */
    private boolean holds(String senderId, int max) {
        return waiting.stream()
                .anyMatch(w -> w.getSenderId().equals(senderId) && number(w) <= max);
    }

    private int count(String id) {
        return delivered.getOrDefault(id, 0);
    }

    private static int number(CovidMessage m) {
        return m.getVectorClock().get(m.getSenderId());
    }

    // ---------------- self-check ----------------

    public static void main(String[] args) {
        List<String> out = new ArrayList<>();
        Consumer<CovidMessage> log = m -> out.add(m.getContent());
        VectorClock c;

        // reply before its cause, same sender out of order, duplicate
        c = node(log, out);
        c.receive(msg("B", "reply", "A", 1, "B", 1));
        c.receive(msg("A", "a2", "A", 2));
        expect(out);
        c.receive(msg("A", "a1", "A", 1));
        expect(out, "a1", "reply", "a2");
        c.receive(msg("A", "a1", "A", 1));
        expect(out, "a1", "reply", "a2");

        // a second copy of a held message is not delivered again
        c = node(log, out);
        c.receive(msg("A", "a2", "A", 2));
        c.receive(msg("A", "a2", "A", 2));
        c.receive(msg("A", "a1", "A", 1));
        c.peerLeft("A");
        expect(out, "a1", "a2");

        // reply to my own message
        c = node(log, out);
        c.receive(msg("B", "to-me", "me", 1, "B", 1));
        expect(out, "to-me");

        // late joiner: earlier messages count as already delivered
        c = node(log, out);
        c.start(Map.of("A", 5));
        c.receive(msg("A", "a6", "A", 6));
        expect(out, "a6");

        // a peer that left stops blocking, and leaves the snapshot
        c = node(log, out);
        c.receive(msg("A", "a1", "A", 1));
        c.receive(msg("B", "b1", "X", 3, "B", 1));
        expect(out, "a1");
        c.peerLeft("X");
        expect(out, "a1", "b1");
        c.peerLeft("A");
        if (c.snapshot().containsKey("A")) throw new AssertionError("departed peer in snapshot");

        // left before start()
        c = node(log, out);
        c.peerLeft("X");
        c.start(Map.of());
        c.receive(msg("B", "b1", "X", 3, "B", 1));
        expect(out, "b1");

        // departed sender's held message still goes before the reply to it
        c = node(log, out);
        c.receive(msg("B", "reply", "X", 1, "Z", 1, "B", 1));
        c.receive(msg("X", "x1", "X", 1, "Z", 1));
        c.peerLeft("X");
        c.receive(msg("Z", "z1", "Z", 1));
        expect(out, "z1", "x1", "reply");

        System.out.println("VectorClock: all checks passed");
    }

    private static VectorClock node(Consumer<CovidMessage> log, List<String> out) {
        out.clear();
        VectorClock c = new VectorClock(log);
        c.setSelfId("me");
        return c;
    }

    private static CovidMessage msg(String sender, String text, Object... clock) {
        Map<String, Integer> map = new HashMap<>();
        for (int i = 0; i < clock.length; i += 2) map.put((String) clock[i], (Integer) clock[i + 1]);
        return new CovidMessage(sender, sender, text, map);
    }

    private static void expect(List<String> out, String... wanted) {
        if (!out.equals(List.of(wanted))) {
            throw new AssertionError("expected " + List.of(wanted) + " but got " + out);
        }
    }
}

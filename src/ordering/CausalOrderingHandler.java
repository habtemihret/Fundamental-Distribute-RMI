package ordering;

import java.util.*;
import java.util.function.Consumer;
import messages.CovidMessage;

/**
 * Causal ordering: a message is delivered only after every message its sender
 * had delivered (or sent) before sending it. Use one instance per join.
 *
 * The delivery callback runs while Participant holds its lock: it must return
 * quickly and must not call broadcast(). A Swing GUI should use invokeLater.
 */
public class CausalOrderingHandler implements OrderingHandler {

    private final Consumer<CovidMessage> deliver;
    private final VectorClock delivered = new VectorClock();
    private final Set<String> members = new HashSet<>();  // others still in the group; never me
    private final Set<String> departed = new HashSet<>();
    private final Set<String> received = new HashSet<>(); // sender:number, to drop copies
    private final List<CovidMessage> waiting = new ArrayList<>(); // in arrival order

    public CausalOrderingHandler(Consumer<CovidMessage> deliver) {
        this.deliver = deliver;
    }

    @Override
    public synchronized void start(Map<String, Integer> baseline) {
        // Earlier state is kept: peers can join or leave while I am still joining
        baseline.forEach((id, count) -> {
            delivered.advance(id, count);
            if (!departed.contains(id)) members.add(id);
        });
        drain();
    }

    @Override
    public synchronized Map<String, Integer> snapshot() {
        return delivered.copy();
    }

    @Override
    public synchronized void receive(CovidMessage message) {
        // Not "number <= delivered": the baseline can already count a message
        // that was sent to me while I was still joining
        if (!received.add(message.getSenderId() + ":" + number(message))) return;
        waiting.add(message);
        drain();
    }

    @Override
    public synchronized void peerJoined(String peerId) {
        if (!departed.contains(peerId)) members.add(peerId);
    }

    @Override
    public synchronized void peerLeft(String peerId) {
        members.remove(peerId);
        departed.add(peerId);
        drain(); // messages may be waiting for something that will never arrive
    }

    /** Deliver everything that is ready, rescanning because each delivery can unblock more. */
    private void drain() {
        for (int i = 0; i < waiting.size(); i++) {
            CovidMessage m = waiting.get(i);
            if (ready(m)) {
                waiting.remove(i);
                delivered.advance(m.getSenderId(), number(m));
                deliver.accept(m);
                i = -1;
            }
        }
    }

    private boolean ready(CovidMessage m) {
        String sender = m.getSenderId();
        // Next in order from this sender. A departed sender cannot fill a gap any more.
        boolean gap = number(m) > delivered.get(sender) + 1;
        if (gap && (!departed.contains(sender) || holds(sender, number(m) - 1))) return false;

        for (Map.Entry<String, Integer> e : m.getVectorClock().entrySet()) {
            String id = e.getKey();
            if (id.equals(sender) || e.getValue() <= delivered.get(id)) continue;
            // Wait for members. For anyone else (me, or a peer that left) wait
            // only if the message needed is already here.
            if (members.contains(id) || holds(id, e.getValue())) return false;
        }
        return true;
    }

    /** Is a message from this sender, numbered at most max, still waiting? */
    private boolean holds(String senderId, int max) {
        return waiting.stream()
                .anyMatch(w -> w.getSenderId().equals(senderId) && number(w) <= max);
    }

    private static int number(CovidMessage m) {
        return m.getVectorClock().get(m.getSenderId());
    }

    // ---------------- self-check ----------------

    private static final List<String> out = new ArrayList<>();

    public static void main(String[] args) {
        // reply before its cause, same sender out of order, duplicate
        CausalOrderingHandler c = node("A", "B");
        c.receive(msg("B", "reply", "A", 1, "B", 1));
        c.receive(msg("A", "a2", "A", 2));
        expect();
        c.receive(msg("A", "a1", "A", 1));
        expect("a1", "reply", "a2");
        c.receive(msg("A", "a1", "A", 1));
        expect("a1", "reply", "a2");

        // a second copy of a held message is not delivered again
        c = node("A");
        c.receive(msg("A", "a2", "A", 2));
        c.receive(msg("A", "a2", "A", 2));
        c.receive(msg("A", "a1", "A", 1));
        c.peerLeft("A");
        expect("a1", "a2");

        // entries for me or for an unknown peer do not block
        c = node("B");
        c.receive(msg("B", "b1", "me", 1, "gone", 4, "B", 1));
        expect("b1");

        // late joiner: earlier messages count as already delivered
        c = node();
        c.start(Collections.singletonMap("A", 5));
        c.receive(msg("A", "a6", "A", 6));
        expect("a6");

        // sent to me while I was joining, though the baseline already counts it
        c = node();
        c.start(Collections.singletonMap("G", 1));
        c.receive(msg("G", "g1", "G", 1));
        expect("g1");
        c.receive(msg("G", "g1", "G", 1));
        expect("g1");

        // a peer that joined later is waited for
        c = node("B");
        c.peerJoined("N");
        c.receive(msg("B", "b1", "N", 1, "B", 1));
        expect();
        c.receive(msg("N", "n1", "N", 1));
        expect("n1", "b1");

        // a peer that left stops blocking
        c = node("B", "X");
        c.receive(msg("B", "b1", "X", 3, "B", 1));
        expect();
        c.peerLeft("X");
        expect("b1");

        // joined and left before start()
        c = node();
        c.peerJoined("N");
        c.peerLeft("X");
        Map<String, Integer> both = new HashMap<>();
        both.put("X", 0);
        both.put("B", 0);
        c.start(both);
        c.receive(msg("B", "b1", "X", 3, "B", 1));
        expect("b1");
        c.receive(msg("B", "b2", "N", 1, "B", 2));
        expect("b1");

        // departed sender's held message still goes before the reply to it
        c = node("B", "X", "Z");
        c.receive(msg("B", "reply", "X", 1, "Z", 1, "B", 1));
        c.receive(msg("X", "x1", "X", 1, "Z", 1));
        c.peerLeft("X");
        c.receive(msg("Z", "z1", "Z", 1));
        expect("z1", "x1", "reply");

        System.out.println("CausalOrderingHandler: all checks passed");
    }

    private static CausalOrderingHandler node(String... peers) {
        out.clear();
        CausalOrderingHandler c = new CausalOrderingHandler(m -> out.add(m.getContent()));
        for (String p : peers) c.peerJoined(p);
        return c;
    }

    private static CovidMessage msg(String sender, String text, Object... clock) {
        Map<String, Integer> map = new HashMap<>();
        for (int i = 0; i < clock.length; i += 2) map.put((String) clock[i], (Integer) clock[i + 1]);
        return new CovidMessage(sender, sender, text, map);
    }

    private static void expect(String... wanted) {
        if (!out.equals(Arrays.asList(wanted))) {
            throw new AssertionError("expected " + Arrays.asList(wanted) + " but got " + out);
        }
    }
}

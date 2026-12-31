package ordering;

import java.util.HashMap;
import java.util.Map;

/**
 * How many messages from each participant (keyed by peer id) have been delivered.
 * Not thread-safe: CausalOrderingHandler guards it.
 */
public class VectorClock {

    private final Map<String, Integer> counts = new HashMap<>();

    /** A missing count is 0. */
    public int get(String id) {
        return counts.getOrDefault(id, 0);
    }

    /** Raise a count. It never goes down. */
    public void advance(String id, int number) {
        counts.merge(id, number, Math::max);
    }

    /** A copy to attach to an outgoing message. */
    public Map<String, Integer> copy() {
        return new HashMap<>(counts);
    }
}

package ordering;

import java.util.function.Consumer;
import messages.CovidMessage;

/**
 * The name Participant.main uses. It has the causal ordering of
 * CausalOrderingHandler, so callers of either class behave the same.
 */
public class SimpleOrderingHandler extends CausalOrderingHandler {

    public SimpleOrderingHandler(Consumer<CovidMessage> deliver) {
        super(deliver);
    }
}

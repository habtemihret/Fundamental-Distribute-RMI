package ordering;

import java.util.Map;
import messages.CovidMessage;

/** Decides when a received notification is shown. Participant calls these methods. */
public interface OrderingHandler {

    /** Called once after creating or joining: messages already sent by each peer, by peer id. */
    void start(Map<String, Integer> baseline);

    /** Delivered counts to attach to an outgoing message. */
    Map<String, Integer> snapshot();

    /** A message arrived from the network. */
    void receive(CovidMessage message);

    void peerJoined(String peerId);

    void peerLeft(String peerId);
}

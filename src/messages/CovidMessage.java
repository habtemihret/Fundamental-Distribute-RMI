package messages;

import java.io.Serializable;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** COMMON FILE: the notification exchanged between peers. It cannot be changed after creation. */
public class CovidMessage implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String senderId;    // unique for every join, key of the vector clock
    private final String senderName;  // name shown to users
    private final String content;     // e.g. "I am infected (fever, cough)"
    private final long timestamp;     // for display only, NOT for ordering
    private final HashMap<String, Integer> vectorClock;

    public CovidMessage(String senderId, String senderName, String content,
                        Map<String, Integer> vectorClock) {
        this.senderId = senderId;
        this.senderName = senderName;
        this.content = content;
        this.timestamp = System.currentTimeMillis();
        this.vectorClock = new HashMap<>(vectorClock);
    }

    public String getSenderId()   { return senderId; }
    public String getSenderName() { return senderName; }
    public String getContent()    { return content; }
    public long getTimestamp()    { return timestamp; }
    public Map<String, Integer> getVectorClock() {
        return Collections.unmodifiableMap(vectorClock);
    }

    @Override
    public String toString() {
        return "[" + senderName + "] " + content;
    }
}

package gui;

import java.awt.Color;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Immutable representation of an entry in the CNDS live event stream and history.
 */
public class EventItem {

    public enum Category {
        SYSTEM("SYSTEM"),
        PEER("PEER"),
        MESSAGE("NOTIFICATION"),
        ALERT("COVID ALERT"),
        EXPOSURE("EXPOSURE");

        private final String label;

        Category(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    private final Category category;
    private final String title;
    private final String description;
    private final long timestampMillis;
    private final Color accent;
    private final String vectorClockSummary;

    public EventItem(Category category, String title, String description,
                     long timestampMillis, Color accent, String vectorClockSummary) {
        this.category = category;
        this.title = title;
        this.description = description;
        this.timestampMillis = timestampMillis;
        this.accent = accent;
        this.vectorClockSummary = vectorClockSummary;
    }

    public Category getCategory() {
        return category;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public long getTimestampMillis() {
        return timestampMillis;
    }

    public String getFormattedTime() {
        return new SimpleDateFormat("HH:mm:ss").format(new Date(timestampMillis));
    }

    public Color getAccent() {
        return accent;
    }

    public String getVectorClockSummary() {
        return vectorClockSummary;
    }
}

package gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Notification & Event History view with category filter buttons.
 */
public class HistoryPanel extends UITheme.GlassPanel {

    private final List<EventItem> allEvents = new ArrayList<>();
    private EventItem.Category activeFilter = null; // null = ALL

    private final JPanel listPanel = new JPanel();
    private final JScrollPane scrollPane;
    private final JLabel countLabel = UITheme.label("0 events recorded", 16, UITheme.TEXT_SECONDARY, false);

    private final UITheme.RoundedButton allBtn = filterBtn("All", UITheme.TEAL);
    private final UITheme.RoundedButton alertsBtn = filterBtn("COVID Alerts", UITheme.CORAL);
    private final UITheme.RoundedButton msgBtn = filterBtn("Notifications", UITheme.MINT);
    private final UITheme.RoundedButton sysBtn = filterBtn("System & Peers", UITheme.AMBER);

    public HistoryPanel() {
        super(UITheme.RADIUS_LG);
        setLayout(new BorderLayout(0, 18));
        setBorder(new EmptyBorder(24, 26, 22, 26));

        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(UITheme.label("Notification & Event History", 34, UITheme.TEXT_PRIMARY, true));
        titles.add(Box.createVerticalStrut(4));
        titles.add(countLabel);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        filters.setOpaque(false);
        allBtn.addActionListener(e -> setFilter(null));
        alertsBtn.addActionListener(e -> setFilter(EventItem.Category.ALERT));
        msgBtn.addActionListener(e -> setFilter(EventItem.Category.MESSAGE));
        sysBtn.addActionListener(e -> setFilter(EventItem.Category.SYSTEM));
        filters.add(allBtn);
        filters.add(alertsBtn);
        filters.add(msgBtn);
        filters.add(sysBtn);

        header.add(titles, BorderLayout.WEST);
        header.add(filters, BorderLayout.EAST);

        listPanel.setOpaque(false);
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));

        scrollPane = new JScrollPane(listPanel);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        UITheme.GlassPanel container = new UITheme.GlassPanel(
                UITheme.RADIUS_MD,
                new Color(14, 22, 38, 225),
                new Color(10, 16, 28, 235),
                UITheme.BORDER_SUBTLE
        );
        container.setLayout(new BorderLayout());
        container.setBorder(new EmptyBorder(16, 16, 16, 16));
        container.add(scrollPane, BorderLayout.CENTER);

        add(header, BorderLayout.NORTH);
        add(container, BorderLayout.CENTER);
        updateFilterButtons();
    }

    private static UITheme.RoundedButton filterBtn(String text, Color accent) {
        UITheme.RoundedButton b = new UITheme.RoundedButton(text, new Color(30, 41, 59), UITheme.TEXT_SECONDARY);
        b.setFont(UITheme.font(16, true));
        b.setBorder(new EmptyBorder(9, 16, 9, 16));
        return b;
    }

    private void setFilter(EventItem.Category category) {
        this.activeFilter = category;
        updateFilterButtons();
        rebuildList();
    }

    private void updateFilterButtons() {
        styleFilter(allBtn, activeFilter == null, UITheme.TEAL);
        styleFilter(alertsBtn, activeFilter == EventItem.Category.ALERT, UITheme.CORAL);
        styleFilter(msgBtn, activeFilter == EventItem.Category.MESSAGE, UITheme.MINT);
        styleFilter(sysBtn, activeFilter == EventItem.Category.SYSTEM, UITheme.AMBER);
    }

    private void styleFilter(UITheme.RoundedButton btn, boolean active, Color accent) {
        if (active) {
            btn.setColors(accent, UITheme.BG);
        } else {
            btn.setColors(new Color(30, 41, 59), UITheme.TEXT_SECONDARY);
        }
    }

    public void addEvent(EventItem item) {
        allEvents.add(item);
        rebuildList();
    }

    private void rebuildList() {
        listPanel.removeAll();
        int shown = 0;
        for (int i = allEvents.size() - 1; i >= 0; i--) {
            EventItem item = allEvents.get(i);
            boolean match = activeFilter == null
                    || item.getCategory() == activeFilter
                    || (activeFilter == EventItem.Category.SYSTEM
                        && (item.getCategory() == EventItem.Category.PEER
                            || item.getCategory() == EventItem.Category.EXPOSURE));
            if (match) {
                listPanel.add(new EventCard(item));
                listPanel.add(Box.createVerticalStrut(10));
                shown++;
            }
        }
        countLabel.setText(shown + " of " + allEvents.size() + " event(s) shown (newest first)");
        listPanel.revalidate();
        listPanel.repaint();
    }
}

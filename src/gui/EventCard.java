package gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Glassmorphic card presenting a single distributed notification or system event.
 */
public class EventCard extends UITheme.GlassPanel {

    public EventCard(EventItem item) {
        super(
                UITheme.RADIUS_MD,
                new Color(20, 30, 50, 225),
                new Color(14, 21, 36, 235),
                UITheme.withAlpha(item.getAccent(), 75)
        );
        setLayout(new BorderLayout(16, 0));
        setBorder(new EmptyBorder(18, 20, 18, 20));
        setAlignmentX(Component.LEFT_ALIGNMENT);

        // Left colored accent bar
        JPanel accentBar = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(item.getAccent());
                g2.fill(new RoundRectangle2D.Float(0, 2, 5, getHeight() - 4, 5, 5));
                g2.dispose();
            }
        };
        accentBar.setOpaque(false);
        accentBar.setPreferredSize(new Dimension(6, 48));

        // Center content
        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        JPanel topRow = new JPanel(new BorderLayout(12, 0));
        topRow.setOpaque(false);
        topRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel title = UITheme.label(item.getTitle(), 18, UITheme.TEXT_PRIMARY, true);
        JLabel timeLabel = UITheme.label(item.getFormattedTime(), 15, UITheme.TEXT_SECONDARY, false);
        topRow.add(title, BorderLayout.WEST);
        topRow.add(timeLabel, BorderLayout.EAST);

        JTextArea desc = new JTextArea(item.getDescription());
        desc.setFont(UITheme.font(17, false));
        desc.setForeground(UITheme.TEXT_PRIMARY);
        desc.setOpaque(false);
        desc.setEditable(false);
        desc.setLineWrap(true);
        desc.setWrapStyleWord(true);
        desc.setBorder(new EmptyBorder(8, 0, 0, 0));
        desc.setAlignmentX(Component.LEFT_ALIGNMENT);

        center.add(topRow);
        center.add(desc);

        if (item.getVectorClockSummary() != null && !item.getVectorClockSummary().isEmpty()) {
            JLabel clockLabel = UITheme.label(
                    "Causal Clock: " + item.getVectorClockSummary(),
                    14,
                    UITheme.TEAL,
                    false
            );
            clockLabel.setFont(UITheme.monoFont(14));
            clockLabel.setBorder(new EmptyBorder(8, 0, 0, 0));
            clockLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            center.add(clockLabel);
        }

        // Right category badge
        UITheme.StatusBadge badge = new UITheme.StatusBadge(item.getCategory().getLabel(), item.getAccent());
        badge.setFont(UITheme.font(14, true));
        badge.setBorder(new EmptyBorder(6, 13, 6, 13));

        JPanel badgeWrapper = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        badgeWrapper.setOpaque(false);
        badgeWrapper.add(badge);

        add(accentBar, BorderLayout.WEST);
        add(center, BorderLayout.CENTER);
        add(badgeWrapper, BorderLayout.EAST);
    }

    @Override
    public Dimension getMaximumSize() {
        Dimension pref = getPreferredSize();
        return new Dimension(Integer.MAX_VALUE, pref.height);
    }
}

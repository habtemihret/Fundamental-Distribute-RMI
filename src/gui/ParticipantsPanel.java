package gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Participants sidebar (280px wide) displaying connected peers from
 * Participant.getPeerNames(), search filtering, and local node identity.
 */
public class ParticipantsPanel extends UITheme.GlassPanel {

    private final DefaultListModel<String> listModel = new DefaultListModel<>();
    private final UITheme.StatusBadge countBadge = new UITheme.StatusBadge("0", UITheme.TEAL);
    private final UITheme.ModernTextField searchField = new UITheme.ModernTextField("Search participants...");
    private final JLabel identityNameLabel = UITheme.label("Not connected", 18, UITheme.TEXT_PRIMARY, true);
    private final JLabel identityRoleLabel = UITheme.label("Create or join a group", 15, UITheme.TEXT_SECONDARY, false);

    private List<String> allParticipants = Collections.emptyList();
    private String localName = null;
    private boolean isFounder = false;

    public ParticipantsPanel() {
        super(UITheme.RADIUS_LG);
        setPreferredSize(new Dimension(340, 0));
        setLayout(new BorderLayout(0, 18));
        setBorder(new EmptyBorder(24, 20, 22, 20));

        // Top header + search
        JPanel headerRow = new JPanel(new BorderLayout(8, 0));
        headerRow.setOpaque(false);
        headerRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel heading = UITheme.label("Participants", 22, UITheme.TEXT_PRIMARY, true);
        headerRow.add(heading, BorderLayout.WEST);
        headerRow.add(countBadge, BorderLayout.EAST);

        JLabel sub = UITheme.label("Connected RMI peers", 16, UITheme.TEXT_SECONDARY, false);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel searchRow = new JPanel(new BorderLayout(8, 0));
        searchRow.setOpaque(false);
        searchRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        searchField.setPreferredSize(new Dimension(260, 50));
        searchField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { applyFilter(); }
            @Override
            public void removeUpdate(DocumentEvent e) { applyFilter(); }
            @Override
            public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });
        searchRow.add(searchField, BorderLayout.CENTER);

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(headerRow);
        top.add(Box.createVerticalStrut(4));
        top.add(sub);
        top.add(Box.createVerticalStrut(16));
        top.add(searchRow);

        // Participant list
        JList<String> list = new JList<>(listModel);
        list.setOpaque(false);
        list.setBackground(new Color(0, 0, 0, 0));
        list.setCellRenderer(new ParticipantCellRenderer());
        list.setFixedCellHeight(68);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JScrollPane scroll = new JScrollPane(list);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(BorderFactory.createEmptyBorder());

        // Local node identity footer
        UITheme.GlassPanel identityCard = new UITheme.GlassPanel(
                UITheme.RADIUS_MD,
                new Color(4, 47, 46, 170),
                new Color(15, 23, 42, 220),
                UITheme.withAlpha(UITheme.TEAL, 85)
        );
        identityCard.setLayout(new BoxLayout(identityCard, BoxLayout.Y_AXIS));
        identityCard.setBorder(new EmptyBorder(12, 14, 12, 14));

        JLabel localTitle = UITheme.label("LOCAL NODE IDENTITY", 14, UITheme.TEAL, true);
        identityCard.add(localTitle);
        identityCard.add(Box.createVerticalStrut(6));
        identityCard.add(identityNameLabel);
        identityCard.add(Box.createVerticalStrut(3));
        identityCard.add(identityRoleLabel);

        add(top, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(identityCard, BorderLayout.SOUTH);
    }

    public void updateParticipants(List<String> peerNames, String localName, boolean isFounder, String endpoint) {
        this.allParticipants = peerNames == null ? Collections.emptyList() : new ArrayList<>(peerNames);
        this.localName = localName;
        this.isFounder = isFounder;

        countBadge.setStatus(String.valueOf(this.allParticipants.size()),
                this.allParticipants.isEmpty() ? UITheme.AMBER : UITheme.TEAL);

        if (localName == null || localName.isEmpty()) {
            identityNameLabel.setText("Not connected");
            identityRoleLabel.setText("Create or join a group");
        } else {
            identityNameLabel.setText(localName);
            String role = isFounder ? "Founder" : "Member";
            identityRoleLabel.setText(role + (endpoint != null ? " • " + endpoint : ""));
        }
        applyFilter();
    }

    private void applyFilter() {
        String query = searchField.getText().trim().toLowerCase();
        listModel.clear();
        for (String name : allParticipants) {
            if (query.isEmpty() || name.toLowerCase().contains(query)) {
                listModel.addElement(name);
            }
        }
    }

    private class ParticipantCellRenderer extends JPanel implements ListCellRenderer<String> {
        private final JLabel nameLabel = UITheme.label("", 18, UITheme.TEXT_PRIMARY, true);
        private final JLabel roleLabel = UITheme.label("", 15, UITheme.TEXT_SECONDARY, false);
        private final AvatarDot avatar = new AvatarDot();
        private boolean selected = false;
        private boolean isMe = false;

        ParticipantCellRenderer() {
            setOpaque(false);
            setLayout(new BorderLayout(12, 0));
            setBorder(new EmptyBorder(8, 10, 8, 10));

            JPanel text = new JPanel();
            text.setOpaque(false);
            text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
            text.add(nameLabel);
            text.add(Box.createVerticalStrut(2));
            text.add(roleLabel);

            add(avatar, BorderLayout.WEST);
            add(text, BorderLayout.CENTER);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends String> list, String value,
                                                      int index, boolean isSelected, boolean cellHasFocus) {
            this.selected = isSelected;
            this.isMe = localName != null && localName.equals(value);
            nameLabel.setText(value);
            if (isMe) {
                roleLabel.setText(isFounder ? "You (Founder)" : "You (Local Node)");
                roleLabel.setForeground(UITheme.TEAL);
            } else {
                roleLabel.setText("Connected Peer");
                roleLabel.setForeground(UITheme.MINT);
            }
            avatar.setData(value, isMe ? UITheme.TEAL : UITheme.MINT);
            return this;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (selected) {
                g.setColor(UITheme.withAlpha(UITheme.TEAL, 40));
                g.fill(new RoundRectangle2D.Float(0, 2, getWidth(), getHeight() - 4, 14, 14));
                g.setColor(UITheme.withAlpha(UITheme.TEAL, 120));
                g.draw(new RoundRectangle2D.Float(0.5f, 2.5f, getWidth() - 1f, getHeight() - 5f, 14, 14));
            } else {
                g.setColor(new Color(255, 255, 255, 10));
                g.fill(new RoundRectangle2D.Float(0, 2, getWidth(), getHeight() - 4, 14, 14));
            }
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private static class AvatarDot extends JPanel {
        private String letter = "?";
        private Color color = UITheme.TEAL;

        AvatarDot() {
            setOpaque(false);
            setPreferredSize(new Dimension(44, 44));
        }

        void setData(String name, Color color) {
            this.letter = (name != null && !name.isEmpty())
                    ? name.substring(0, 1).toUpperCase()
                    : "?";
            this.color = color;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int s = 42;
            int y = (getHeight() - s) / 2;
            g.setColor(UITheme.withAlpha(color, 38));
            g.fill(new Ellipse2D.Float(0, y, s, s));
            g.setColor(UITheme.withAlpha(color, 150));
            g.draw(new Ellipse2D.Float(0.5f, y + 0.5f, s - 1f, s - 1f));

            g.setFont(UITheme.font(17, true));
            g.setColor(color);
            FontMetrics fm = g.getFontMetrics();
            int tx = (s - fm.stringWidth(letter)) / 2;
            int ty = y + (s - fm.getHeight()) / 2 + fm.getAscent();
            g.drawString(letter, tx, ty);
            g.dispose();
        }
    }
}

package gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Left navigation rail (~72px wide) with custom logo, working section
 * buttons, active indicator, and local node status indicator.
 */
public class NavigationPanel extends UITheme.GlassPanel {

    public enum Section {
        OVERVIEW("Overview", UITheme.IconType.OVERVIEW),
        TOPOLOGY("Network Topology", UITheme.IconType.TOPOLOGY),
        HISTORY("Notification & Event History", UITheme.IconType.HISTORY),
        SETTINGS("Node Settings", UITheme.IconType.SETTINGS);

        private final String label;
        private final UITheme.IconType iconType;

        Section(String label, UITheme.IconType iconType) {
            this.label = label;
            this.iconType = iconType;
        }

        public String getLabel() {
            return label;
        }

        public UITheme.IconType getIconType() {
            return iconType;
        }
    }

    private final Map<Section, NavButton> buttons = new EnumMap<>(Section.class);
    private Section activeSection = Section.OVERVIEW;
    private final NodeStatusDot nodeStatusDot = new NodeStatusDot();

    public NavigationPanel(Consumer<Section> onSelect) {
        super(UITheme.RADIUS_LG);
        setPreferredSize(new Dimension(88, 0));
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(new EmptyBorder(22, 12, 22, 12));

        // Custom-painted CNDS logo emblem
        JPanel logo = new JPanel() {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int s = 54;
                int x = (getWidth() - s) / 2;
                int y = (getHeight() - s) / 2;
                GradientPaint gp = new GradientPaint(
                        x, y, UITheme.TEAL,
                        x + s, y + s, UITheme.DEEP_TEAL
                );
                g.setPaint(gp);
                g.fill(new RoundRectangle2D.Float(x, y, s, s, 16, 16));
                g.setColor(new Color(255, 255, 255, 50));
                g.draw(new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, s - 1f, s - 1f, 16, 16));

                UITheme.VectorIcon icon = new UITheme.VectorIcon(UITheme.IconType.SHIELD_CHECK, 30, UITheme.TEXT_PRIMARY);
                icon.paintIcon(this, g, x + 12, y + 12);
                g.dispose();
            }
        };
        logo.setOpaque(false);
        logo.setPreferredSize(new Dimension(62, 62));
        logo.setMaximumSize(new Dimension(62, 62));
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        logo.setToolTipText("CNDS — COVID Notification Distributed System");

        add(logo);
        add(Box.createVerticalStrut(36));

        for (Section s : Section.values()) {
            NavButton btn = new NavButton(s);
            btn.addActionListener(e -> {
                setActiveSection(s);
                onSelect.accept(s);
            });
            buttons.put(s, btn);
            add(btn);
            add(Box.createVerticalStrut(12));
        }

        add(Box.createVerticalGlue());

        nodeStatusDot.setAlignmentX(Component.CENTER_ALIGNMENT);
        nodeStatusDot.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        nodeStatusDot.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                setActiveSection(Section.SETTINGS);
                onSelect.accept(Section.SETTINGS);
            }
        });
        add(nodeStatusDot);

        setActiveSection(Section.OVERVIEW);
        setNodeConnected(false, false);
    }

    public void setActiveSection(Section section) {
        this.activeSection = section;
        for (Map.Entry<Section, NavButton> entry : buttons.entrySet()) {
            entry.getValue().setActive(entry.getKey() == section);
        }
    }

    public void setNodeConnected(boolean connected, boolean founder) {
        if (!connected) {
            nodeStatusDot.setStatus(UITheme.AMBER, "Local Node: Disconnected (Click for Settings)");
        } else if (founder) {
            nodeStatusDot.setStatus(UITheme.MINT, "Local Node: Connected as Founder");
        } else {
            nodeStatusDot.setStatus(UITheme.TEAL, "Local Node: Connected as Member");
        }
    }

    private static class NavButton extends JButton {
        private final UITheme.VectorIcon icon;
        private boolean active = false;
        private boolean hovered = false;

        NavButton(Section section) {
            this.icon = new UITheme.VectorIcon(section.getIconType(), 28, UITheme.TEXT_SECONDARY);
            setIcon(icon);
            setToolTipText(section.getLabel());
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setAlignmentX(Component.CENTER_ALIGNMENT);
            setPreferredSize(new Dimension(62, 62));
            setMaximumSize(new Dimension(62, 62));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        void setActive(boolean active) {
            this.active = active;
            icon.setColor(active ? UITheme.TEAL : UITheme.TEXT_SECONDARY);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (active) {
                g.setColor(UITheme.withAlpha(UITheme.TEAL, 36));
                g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 14, 14));
                g.setColor(UITheme.withAlpha(UITheme.TEAL, 120));
                g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, 14, 14));
                // Left active pill
                g.setColor(UITheme.TEAL);
                g.fill(new RoundRectangle2D.Float(2, 14, 3, getHeight() - 28, 3, 3));
            } else if (hovered) {
                g.setColor(new Color(255, 255, 255, 16));
                g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 14, 14));
            }
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private static class NodeStatusDot extends JPanel {
        private Color color = UITheme.AMBER;

        NodeStatusDot() {
            setOpaque(false);
            setPreferredSize(new Dimension(44, 44));
            setMaximumSize(new Dimension(44, 44));
        }

        void setStatus(Color color, String tooltip) {
            this.color = color;
            setToolTipText(tooltip);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int cx = getWidth() / 2;
            int cy = getHeight() / 2;
            g.setColor(UITheme.withAlpha(color, 35));
            g.fill(new Ellipse2D.Float(cx - 12, cy - 12, 24, 24));
            g.setColor(color);
            g.fill(new Ellipse2D.Float(cx - 5, cy - 5, 10, 10));
            g.dispose();
        }
    }
}

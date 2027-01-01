package gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Network Topology view: custom-painted peer-to-peer mesh visualization
 * driven by actual Participant.getPeerNames() data.
 */
public class TopologyPanel extends UITheme.GlassPanel {

    private List<String> peers = Collections.emptyList();
    private String localName = null;
    private boolean isFounder = false;
    private String endpoint = "";

    private final JLabel summaryLabel = UITheme.label("Not connected to a group", 17, UITheme.TEXT_SECONDARY, false);
    private final TopologyCanvas canvas = new TopologyCanvas();

    public TopologyPanel() {
        super(UITheme.RADIUS_LG);
        setLayout(new BorderLayout(0, 18));
        setBorder(new EmptyBorder(24, 26, 22, 26));

        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setOpaque(false);

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(UITheme.label("Network Topology", 34, UITheme.TEXT_PRIMARY, true));
        titles.add(Box.createVerticalStrut(4));
        titles.add(summaryLabel);

        header.add(titles, BorderLayout.WEST);

        UITheme.GlassPanel canvasCard = new UITheme.GlassPanel(
                UITheme.RADIUS_MD,
                new Color(12, 19, 34, 230),
                new Color(9, 14, 24, 240),
                UITheme.BORDER_SUBTLE
        );
        canvasCard.setLayout(new BorderLayout());
        canvasCard.setBorder(new EmptyBorder(12, 12, 12, 12));
        canvasCard.add(canvas, BorderLayout.CENTER);

        add(header, BorderLayout.NORTH);
        add(canvasCard, BorderLayout.CENTER);
    }

    public void updateTopology(List<String> peerNames, String localName, boolean isFounder, String endpoint) {
        this.peers = peerNames == null ? Collections.emptyList() : new ArrayList<>(peerNames);
        this.localName = localName;
        this.isFounder = isFounder;
        this.endpoint = endpoint != null ? endpoint : "";

        if (localName == null || peers.isEmpty()) {
            summaryLabel.setText("Disconnected — create or join a group in Overview to inspect the peer mesh.");
        } else {
            summaryLabel.setText("Full-mesh RMI topology • " + peers.size()
                    + " active node(s) • Local: " + localName + " (" + this.endpoint + ")");
        }
        canvas.repaint();
    }

    private class TopologyCanvas extends JPanel {
        TopologyCanvas() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int cx = w / 2;
            int cy = h / 2;

            if (localName == null || peers.isEmpty()) {
                g.setFont(UITheme.font(16, false));
                g.setColor(UITheme.TEXT_SECONDARY);
                String msg = "No active RMI group";
                FontMetrics fm = g.getFontMetrics();
                g.drawString(msg, cx - fm.stringWidth(msg) / 2, cy);
                g.dispose();
                return;
            }

            List<String> remotes = new ArrayList<>();
            for (String p : peers) {
                if (!p.equals(localName)) remotes.add(p);
            }

            int count = remotes.size();
            double radius = Math.min(w, h) * 0.32;
            List<Point> points = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                double angle = -Math.PI / 2 + (2 * Math.PI * i / Math.max(1, count));
                int px = (int) (cx + Math.cos(angle) * radius);
                int py = (int) (cy + Math.sin(angle) * radius);
                points.add(new Point(px, py));
            }

            // Mesh links between all peers
            g.setStroke(new BasicStroke(1.2f));
            g.setColor(UITheme.withAlpha(UITheme.TEAL, 45));
            for (int i = 0; i < points.size(); i++) {
                for (int j = i + 1; j < points.size(); j++) {
                    g.draw(new Line2D.Float(points.get(i).x, points.get(i).y, points.get(j).x, points.get(j).y));
                }
            }

            // Links from local node to all remote peers
            g.setStroke(new BasicStroke(2.0f));
            g.setColor(UITheme.withAlpha(UITheme.TEAL, 145));
            for (Point pt : points) {
                g.draw(new Line2D.Float(cx, cy, pt.x, pt.y));
            }

            // Draw remote nodes
            for (int i = 0; i < remotes.size(); i++) {
                drawNode(g, points.get(i).x, points.get(i).y, remotes.get(i), "Peer", UITheme.MINT, 34);
            }

            // Draw local node at center
            drawNode(g, cx, cy, localName, isFounder ? "Local • Founder" : "Local • Member", UITheme.TEAL, 42);
            g.dispose();
        }

        private void drawNode(Graphics2D g, int x, int y, String name, String role, Color color, int r) {
            g.setColor(UITheme.withAlpha(color, 30));
            g.fill(new Ellipse2D.Float(x - r - 8, y - r - 8, (r + 8) * 2, (r + 8) * 2));

            g.setColor(UITheme.MIDNIGHT);
            g.fill(new Ellipse2D.Float(x - r, y - r, r * 2, r * 2));

            g.setStroke(new BasicStroke(2f));
            g.setColor(color);
            g.draw(new Ellipse2D.Float(x - r, y - r, r * 2, r * 2));

            String initial = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
            g.setFont(UITheme.font(20, true));
            FontMetrics fm = g.getFontMetrics();
            g.setColor(UITheme.TEXT_PRIMARY);
            g.drawString(initial, x - fm.stringWidth(initial) / 2, y + fm.getAscent() / 2 - 2);

            g.setFont(UITheme.font(17, true));
            fm = g.getFontMetrics();
            g.drawString(name, x - fm.stringWidth(name) / 2, y + r + 24);

            g.setFont(UITheme.font(15, false));
            fm = g.getFontMetrics();
            g.setColor(UITheme.TEXT_SECONDARY);
            g.drawString(role, x - fm.stringWidth(role) / 2, y + r + 44);
        }
    }
}

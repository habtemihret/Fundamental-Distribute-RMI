package gui;

import covid.InfectionDetector;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;

/**
 * Right-hand Exposure Inspector panel (305px wide) with animated scanner ring,
 * InfectionDetector integration button, actual Result.report display, and
 * educational simulation disclaimer.
 */
public class ExposurePanel extends UITheme.GlassPanel {

    private final ScannerVisual scanner = new ScannerVisual();
    private final UITheme.StatusBadge resultBadge = new UITheme.StatusBadge("NOT CHECKED", UITheme.TEXT_SECONDARY);
    private final UITheme.RoundedButton checkButton = new UITheme.RoundedButton(
            "Run Infection Check", UITheme.TEAL, UITheme.BG
    );
    private final JTextArea reportArea = new JTextArea();

    public ExposurePanel(Runnable onRunCheck) {
        super(UITheme.RADIUS_LG);
        setPreferredSize(new Dimension(360, 0));
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(new EmptyBorder(24, 22, 22, 22));

        JLabel heading = UITheme.label("Exposure Inspector", 22, UITheme.TEXT_PRIMARY, true);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = UITheme.label("Simulated heuristic assessment", 16, UITheme.TEXT_SECONDARY, false);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        scanner.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel statusTitle = UITheme.label("ASSESSMENT RESULT", 15, UITheme.TEXT_SECONDARY, true);
        statusTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        resultBadge.setAlignmentX(Component.CENTER_ALIGNMENT);

        checkButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        checkButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        checkButton.setPreferredSize(new Dimension(310, 56));
        checkButton.setEnabled(false);
        checkButton.addActionListener(e -> onRunCheck.run());

        // Report card
        UITheme.GlassPanel reportBox = new UITheme.GlassPanel(
                UITheme.RADIUS_MD,
                new Color(11, 18, 32, 220),
                new Color(11, 18, 32, 240),
                UITheme.BORDER_SUBTLE
        );
        reportBox.setLayout(new BorderLayout());
        reportBox.setBorder(new EmptyBorder(12, 12, 12, 12));
        reportBox.setAlignmentX(Component.CENTER_ALIGNMENT);

        reportArea.setFont(UITheme.font(17, false));
        reportArea.setForeground(UITheme.TEXT_PRIMARY);
        reportArea.setOpaque(false);
        reportArea.setEditable(false);
        reportArea.setLineWrap(true);
        reportArea.setWrapStyleWord(true);
        reportArea.setText("Connect to a group and run an exposure check to inspect simulated health data and heuristic scores.");

        JScrollPane reportScroll = new JScrollPane(reportArea);
        reportScroll.setOpaque(false);
        reportScroll.getViewport().setOpaque(false);
        reportScroll.setBorder(BorderFactory.createEmptyBorder());
        reportBox.add(reportScroll, BorderLayout.CENTER);

        // Educational disclaimer
        JLabel disclaimer = new JLabel(
                "<html><div style='text-align:center;'>"
                + "Educational heuristic simulation only — not a medical diagnosis."
                + "</div></html>",
                SwingConstants.CENTER
        );
        disclaimer.setFont(UITheme.font(15, false));
        disclaimer.setForeground(UITheme.AMBER);
        disclaimer.setAlignmentX(Component.CENTER_ALIGNMENT);

        add(heading);
        add(Box.createVerticalStrut(4));
        add(subtitle);
        add(Box.createVerticalStrut(20));
        add(scanner);
        add(Box.createVerticalStrut(16));
        add(statusTitle);
        add(Box.createVerticalStrut(8));
        add(resultBadge);
        add(Box.createVerticalStrut(18));
        add(checkButton);
        add(Box.createVerticalStrut(18));
        add(reportBox);
        add(Box.createVerticalStrut(14));
        add(disclaimer);
    }

    public void setConnected(boolean connected) {
        checkButton.setEnabled(connected);
        if (!connected) {
            setIdleState();
        }
    }

    public void setScanningState() {
        checkButton.setEnabled(false);
        checkButton.setText("Scanning...");
        resultBadge.setStatus("CHECKING...", UITheme.AMBER);
        scanner.setState(UITheme.AMBER, true);
        reportArea.setText("Generating simulated health metrics and evaluating exposure heuristic...");
    }

    public void setResult(InfectionDetector.Result result) {
        checkButton.setEnabled(true);
        checkButton.setText("Run Infection Check");
        scanner.setState(result.potentiallyInfected ? UITheme.CORAL : UITheme.MINT, false);
        if (result.potentiallyInfected) {
            resultBadge.setStatus("POTENTIALLY INFECTED", UITheme.CORAL);
        } else {
            resultBadge.setStatus("NOT INFECTED", UITheme.MINT);
        }
        reportArea.setText(result.report);
        reportArea.setCaretPosition(0);
    }

    public void setErrorState(String message) {
        checkButton.setEnabled(true);
        checkButton.setText("Run Infection Check");
        resultBadge.setStatus("CHECK FAILED", UITheme.AMBER);
        scanner.setState(UITheme.AMBER, false);
        reportArea.setText("Could not complete check: " + message);
    }

    public void setIdleState() {
        checkButton.setText("Run Infection Check");
        resultBadge.setStatus("NOT CHECKED", UITheme.TEXT_SECONDARY);
        scanner.setState(UITheme.TEAL, false);
        reportArea.setText("Connect to a group and run an exposure check to inspect simulated health data and heuristic scores.");
    }

    private static class ScannerVisual extends JPanel {
        private Color ringColor = UITheme.TEAL;
        private boolean scanning = false;
        private double angle = 0;
        private final Timer timer;

        ScannerVisual() {
            setOpaque(false);
            setPreferredSize(new Dimension(180, 180));
            setMaximumSize(new Dimension(180, 180));
            timer = new Timer(30, e -> {
                angle = (angle + 8) % 360;
                repaint();
            });
        }

        void setState(Color color, boolean scanning) {
            this.ringColor = color;
            this.scanning = scanning;
            if (scanning) {
                if (!timer.isRunning()) timer.start();
            } else {
                timer.stop();
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int size = 164;
            int x = (getWidth() - size) / 2;
            int y = (getHeight() - size) / 2;

            g.setColor(UITheme.withAlpha(ringColor, 26));
            g.fill(new Ellipse2D.Double(x, y, size, size));

            g.setStroke(new BasicStroke(1.6f));
            g.setColor(UITheme.withAlpha(ringColor, 75));
            g.draw(new Ellipse2D.Double(x + 8, y + 8, size - 16, size - 16));

            g.setColor(UITheme.withAlpha(ringColor, 130));
            g.draw(new Ellipse2D.Double(x + 26, y + 26, size - 52, size - 52));

            if (scanning) {
                g.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(ringColor);
                g.draw(new Arc2D.Double(x + 8, y + 8, size - 16, size - 16, angle, 95, Arc2D.OPEN));
            }

            g.setColor(ringColor);
            g.fill(new Ellipse2D.Double(getWidth() / 2.0 - 7, getHeight() / 2.0 - 7, 14, 14));
            g.dispose();
        }
    }
}

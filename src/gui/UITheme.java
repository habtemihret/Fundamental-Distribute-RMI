package gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.*;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Clinical Luxury Glassmorphism design tokens, typography, custom-painted
 * glass panels, buttons, badges, and vector icons.
 */
public final class UITheme {

    private UITheme() {}

    // Core palette
    public static final Color BG              = new Color(9, 13, 22);       // #090D16
    public static final Color MIDNIGHT        = new Color(15, 23, 42);      // #0F172A
    public static final Color DEEP_TEAL       = new Color(4, 47, 46);       // #042F2E
    public static final Color TEAL            = new Color(20, 184, 166);    // #14B8A6
    public static final Color TEAL_DARK       = new Color(13, 148, 136);
    public static final Color MINT            = new Color(52, 211, 153);    // #34D399
    public static final Color AMBER           = new Color(245, 158, 11);    // #F59E0B
    public static final Color CORAL           = new Color(244, 63, 94);     // #F43F5E
    public static final Color TEXT_PRIMARY    = new Color(240, 245, 250);   // #F0F5FA
    public static final Color TEXT_SECONDARY  = new Color(186, 198, 214);   // #BAC6D6 - high-contrast secondary
    public static final Color TEXT_MUTED      = new Color(148, 163, 184);   // #94A3B8 - subtle metadata
    public static final Color SURFACE         = new Color(15, 23, 42, 225);
    public static final Color SURFACE_ELEV    = new Color(22, 33, 56, 230);
    public static final Color INPUT_BG        = new Color(11, 18, 32);
    public static final Color BORDER_SUBTLE   = new Color(148, 163, 184, 42);
    public static final Color BORDER_BRIGHT   = new Color(255, 255, 255, 28);

    public static final int RADIUS_LG = 20;
    public static final int RADIUS_MD = 14;

    private static final String FONT_FAMILY = resolveFontFamily();

    private static String resolveFontFamily() {
        String[] available = GraphicsEnvironment
                .getLocalGraphicsEnvironment()
                .getAvailableFontFamilyNames();
        Set<String> set = new HashSet<>(Arrays.asList(available));
        for (String candidate : new String[]{"Inter", "Liberation Sans", "DejaVu Sans"}) {
            if (set.contains(candidate)) {
                return candidate;
            }
        }
        return Font.SANS_SERIF;
    }

    public static Font font(int size, boolean bold) {
        return new Font(FONT_FAMILY, bold ? Font.BOLD : Font.PLAIN, size);
    }

    public static Font monoFont(int size) {
        return new Font(Font.MONOSPACED, Font.PLAIN, size);
    }

    public static JLabel label(String text, int size, Color color, boolean bold) {
        JLabel l = new JLabel(text);
        l.setFont(font(size, bold));
        l.setForeground(color);
        return l;
    }

    public static Color withAlpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, alpha)));
    }

    // ==================================================
    // GLASS PANEL
    // ==================================================

    public static class GlassPanel extends JPanel {
        private final int radius;
        private final Color topColor;
        private final Color bottomColor;
        private Color borderColor;

        public GlassPanel() {
            this(RADIUS_LG, new Color(22, 33, 56, 225), new Color(13, 20, 36, 235), BORDER_SUBTLE);
        }

        public GlassPanel(int radius) {
            this(radius, new Color(22, 33, 56, 225), new Color(13, 20, 36, 235), BORDER_SUBTLE);
        }

        public GlassPanel(int radius, Color topColor, Color bottomColor, Color borderColor) {
            this.radius = radius;
            this.topColor = topColor;
            this.bottomColor = bottomColor;
            this.borderColor = borderColor;
            setOpaque(false);
        }

        public void setBorderColor(Color borderColor) {
            this.borderColor = borderColor;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            if (w > 1 && h > 1) {
                GradientPaint gp = new GradientPaint(0, 0, topColor, 0, h, bottomColor);
                g.setPaint(gp);
                g.fill(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, radius, radius));

                // Top specular highlight for glass depth
                g.setColor(new Color(255, 255, 255, 18));
                g.drawLine(radius / 2, 1, w - radius / 2, 1);

                g.setColor(borderColor);
                g.setStroke(new BasicStroke(1f));
                g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, radius, radius));
            }
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    // ==================================================
    // ROUNDED BUTTON WITH HOVER / ACTIVE / DISABLED
    // ==================================================

    public static class RoundedButton extends JButton {
        private Color baseColor;
        private Color hoverColor;
        private Color textColor;
        private final int radius;
        private boolean hovered = false;
        private boolean pressed = false;

        public RoundedButton(String text, Color baseColor, Color textColor) {
            this(text, baseColor, textColor, RADIUS_MD);
        }

        public RoundedButton(String text, Color baseColor, Color textColor, int radius) {
            super(text);
            this.baseColor = baseColor;
            this.hoverColor = brighten(baseColor, 0.14f);
            this.textColor = textColor;
            this.radius = radius;

            setFont(font(17, true));
            setForeground(textColor);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(12, 22, 12, 22));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    pressed = false;
                    repaint();
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    pressed = true;
                    repaint();
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    pressed = false;
                    repaint();
                }
            });
        }

        public void setColors(Color baseColor, Color textColor) {
            this.baseColor = baseColor;
            this.hoverColor = brighten(baseColor, 0.14f);
            this.textColor = textColor;
            setForeground(textColor);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Color fill;
            if (!isEnabled()) {
                fill = new Color(30, 41, 59);
            } else if (pressed) {
                fill = darken(baseColor, 0.12f);
            } else if (hovered) {
                fill = hoverColor;
            } else {
                fill = baseColor;
            }

            g.setColor(fill);
            g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), radius, radius));

            if (isEnabled()) {
                g.setColor(new Color(255, 255, 255, hovered ? 55 : 25));
                g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, radius, radius));
            }
            g.dispose();

            setForeground(isEnabled() ? textColor : TEXT_SECONDARY);
            super.paintComponent(graphics);
        }

        private static Color brighten(Color c, float fraction) {
            int r = Math.min(255, (int) (c.getRed() + (255 - c.getRed()) * fraction));
            int g = Math.min(255, (int) (c.getGreen() + (255 - c.getGreen()) * fraction));
            int b = Math.min(255, (int) (c.getBlue() + (255 - c.getBlue()) * fraction));
            return new Color(r, g, b, c.getAlpha());
        }

        private static Color darken(Color c, float fraction) {
            int r = Math.max(0, (int) (c.getRed() * (1 - fraction)));
            int g = Math.max(0, (int) (c.getGreen() * (1 - fraction)));
            int b = Math.max(0, (int) (c.getBlue() * (1 - fraction)));
            return new Color(r, g, b, c.getAlpha());
        }
    }

    // ==================================================
    // STATUS BADGE
    // ==================================================

    public static class StatusBadge extends JLabel {
        private Color accent;

        public StatusBadge(String text, Color accent) {
            super(text, SwingConstants.CENTER);
            this.accent = accent;
            setFont(font(14, true));
            setForeground(accent);
            setBorder(new EmptyBorder(8, 16, 8, 16));
            setOpaque(false);
        }

        public void setStatus(String text, Color accent) {
            setText(text);
            this.accent = accent;
            setForeground(accent);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g.setColor(withAlpha(accent, 28));
            g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 14, 14));

            g.setColor(withAlpha(accent, 110));
            g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, 14, 14));

            g.dispose();
            super.paintComponent(graphics);
        }
    }

    // ==================================================
    // MODERN TEXT FIELD WITH PLACEHOLDER
    // ==================================================

    public static class ModernTextField extends JTextField {
        private final String placeholder;

        public ModernTextField(String placeholder) {
            this(placeholder, "");
        }

        public ModernTextField(String placeholder, String initialText) {
            super(initialText);
            this.placeholder = placeholder;
            setFont(font(17, false));
            setForeground(TEXT_PRIMARY);
            setCaretColor(TEAL);
            setOpaque(false);
            setBorder(new EmptyBorder(12, 16, 12, 16));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g.setColor(INPUT_BG);
            g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), RADIUS_MD, RADIUS_MD));

            g.setColor(hasFocus() ? withAlpha(TEAL, 180) : BORDER_SUBTLE);
            g.setStroke(new BasicStroke(hasFocus() ? 1.5f : 1f));
            g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, RADIUS_MD, RADIUS_MD));

            g.dispose();
            super.paintComponent(graphics);

            if (getText().isEmpty() && placeholder != null && !placeholder.isEmpty()) {
                Graphics2D gp = (Graphics2D) graphics.create();
                gp.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                gp.setFont(getFont());
                gp.setColor(withAlpha(TEXT_MUTED, 210));
                FontMetrics fm = gp.getFontMetrics();
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                gp.drawString(placeholder, getInsets().left, y);
                gp.dispose();
            }
        }
    }

    // ==================================================
    // CUSTOM VECTOR ICONS (NO EMOJIS)
    // ==================================================

    public enum IconType {
        OVERVIEW,
        TOPOLOGY,
        HISTORY,
        SETTINGS,
        SEARCH,
        SEND,
        SHIELD_CHECK
    }

    public static class VectorIcon implements Icon {
        private final IconType type;
        private final int size;
        private Color color;

        public VectorIcon(IconType type, int size, Color color) {
            this.type = type;
            this.size = size;
            this.color = color;
        }

        public void setColor(Color color) {
            this.color = color;
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component c, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.translate(x, y);
            g.setColor(color);
            g.setStroke(new BasicStroke(Math.max(1.6f, size / 12f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            float s = size;
            switch (type) {
                case OVERVIEW:
                    // 4-tile grid
                    float gap = s * 0.14f;
                    float box = (s - gap * 3) / 2f;
                    g.draw(new RoundRectangle2D.Float(gap, gap, box, box, 3, 3));
                    g.draw(new RoundRectangle2D.Float(gap * 2 + box, gap, box, box, 3, 3));
                    g.draw(new RoundRectangle2D.Float(gap, gap * 2 + box, box, box, 3, 3));
                    g.draw(new RoundRectangle2D.Float(gap * 2 + box, gap * 2 + box, box, box, 3, 3));
                    break;
                case TOPOLOGY:
                    // Connected nodes triangle
                    float r = s * 0.13f;
                    float cx = s * 0.5f, ty = s * 0.22f;
                    float lx = s * 0.22f, by = s * 0.76f;
                    float rx = s * 0.78f;
                    g.draw(new Line2D.Float(cx, ty + r, lx, by - r));
                    g.draw(new Line2D.Float(cx, ty + r, rx, by - r));
                    g.draw(new Line2D.Float(lx + r, by, rx - r, by));
                    g.draw(new Ellipse2D.Float(cx - r, ty - r, r * 2, r * 2));
                    g.draw(new Ellipse2D.Float(lx - r, by - r, r * 2, r * 2));
                    g.draw(new Ellipse2D.Float(rx - r, by - r, r * 2, r * 2));
                    break;
                case HISTORY:
                    // Clock / event log circle with hands
                    float pad = s * 0.15f;
                    g.draw(new Ellipse2D.Float(pad, pad, s - pad * 2, s - pad * 2));
                    g.draw(new Line2D.Float(s * 0.5f, s * 0.30f, s * 0.5f, s * 0.52f));
                    g.draw(new Line2D.Float(s * 0.5f, s * 0.52f, s * 0.68f, s * 0.60f));
                    break;
                case SETTINGS:
                    // Sliders / config lines
                    for (int row = 0; row < 3; row++) {
                        float ry = s * (0.26f + row * 0.24f);
                        g.draw(new Line2D.Float(s * 0.16f, ry, s * 0.84f, ry));
                        float kx = s * (row == 1 ? 0.65f : 0.35f);
                        g.setColor(MIDNIGHT);
                        g.fill(new Ellipse2D.Float(kx - s * 0.08f, ry - s * 0.08f, s * 0.16f, s * 0.16f));
                        g.setColor(color);
                        g.draw(new Ellipse2D.Float(kx - s * 0.08f, ry - s * 0.08f, s * 0.16f, s * 0.16f));
                    }
                    break;
                case SEARCH:
                    float cr = s * 0.28f;
                    g.draw(new Ellipse2D.Float(s * 0.16f, s * 0.16f, cr * 2, cr * 2));
                    g.draw(new Line2D.Float(s * 0.62f, s * 0.62f, s * 0.84f, s * 0.84f));
                    break;
                case SEND:
                    Path2D send = new Path2D.Float();
                    send.moveTo(s * 0.15f, s * 0.50f);
                    send.lineTo(s * 0.85f, s * 0.20f);
                    send.lineTo(s * 0.62f, s * 0.84f);
                    send.lineTo(s * 0.46f, s * 0.56f);
                    send.closePath();
                    g.draw(send);
                    break;
                case SHIELD_CHECK:
                    Path2D shield = new Path2D.Float();
                    shield.moveTo(s * 0.50f, s * 0.12f);
                    shield.lineTo(s * 0.82f, s * 0.26f);
                    shield.lineTo(s * 0.80f, s * 0.56f);
                    shield.quadTo(s * 0.72f, s * 0.78f, s * 0.50f, s * 0.88f);
                    shield.quadTo(s * 0.28f, s * 0.78f, s * 0.20f, s * 0.56f);
                    shield.lineTo(s * 0.18f, s * 0.26f);
                    shield.closePath();
                    g.draw(shield);
                    g.draw(new Line2D.Float(s * 0.36f, s * 0.50f, s * 0.47f, s * 0.62f));
                    g.draw(new Line2D.Float(s * 0.47f, s * 0.62f, s * 0.66f, s * 0.39f));
                    break;
            }
            g.dispose();
        }
    }
}

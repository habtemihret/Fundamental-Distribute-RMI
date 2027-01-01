package gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Node Settings & Session Diagnostics view.
 */
public class SettingsPanel extends UITheme.GlassPanel {

    private final JLabel nameValue = UITheme.label("—", 18, UITheme.TEXT_PRIMARY, true);
    private final JLabel roleValue = UITheme.label("Disconnected", 18, UITheme.TEXT_SECONDARY, true);
    private final JLabel endpointValue = UITheme.label("—", 18, UITheme.TEXT_PRIMARY, false);
    private final JLabel orderingValue = UITheme.label("CausalOrderingHandler (VectorClock)", 18, UITheme.TEAL, true);
    private final JLabel rmiBindingValue = UITheme.label("CNDS", 18, UITheme.TEXT_PRIMARY, false);
    private final UITheme.RoundedButton leaveButton = new UITheme.RoundedButton(
            "Leave Distributed Group", UITheme.CORAL, UITheme.TEXT_PRIMARY
    );

    public SettingsPanel(Runnable onLeave) {
        super(UITheme.RADIUS_LG);
        setLayout(new BorderLayout(0, 20));
        setBorder(new EmptyBorder(24, 26, 22, 26));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(UITheme.label("Node Settings & Session Info", 34, UITheme.TEXT_PRIMARY, true));
        titles.add(Box.createVerticalStrut(4));
        titles.add(UITheme.label("Local RMI configuration and distributed ordering parameters", 17, UITheme.TEXT_SECONDARY, false));

        UITheme.GlassPanel card = new UITheme.GlassPanel(
                UITheme.RADIUS_MD,
                new Color(17, 26, 46, 225),
                new Color(12, 19, 34, 235),
                UITheme.BORDER_SUBTLE
        );
        card.setLayout(new GridBagLayout());
        card.setBorder(new EmptyBorder(22, 22, 22, 22));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 8, 10, 16);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        addRow(card, gbc, 0, "Participant Identity", nameValue);
        addRow(card, gbc, 1, "Group Role", roleValue);
        addRow(card, gbc, 2, "Local RMI Endpoint", endpointValue);
        addRow(card, gbc, 3, "RMI Registry Binding", rmiBindingValue);
        addRow(card, gbc, 4, "Message Ordering", orderingValue);

        gbc.gridx = 0;
        gbc.gridy = 5;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(22, 8, 4, 8);
        leaveButton.setEnabled(false);
        leaveButton.addActionListener(e -> onLeave.run());
        card.add(leaveButton, gbc);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(card, BorderLayout.NORTH);

        add(titles, BorderLayout.NORTH);
        add(wrapper, BorderLayout.CENTER);
    }

    private void addRow(JPanel parent, GridBagConstraints gbc, int row, String label, JLabel value) {
        gbc.gridy = row;
        gbc.gridx = 0;
        gbc.weightx = 0.35;
        parent.add(UITheme.label(label, 17, UITheme.TEXT_SECONDARY, true), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.65;
        parent.add(value, gbc);
    }

    public void updateSession(boolean connected, String name, boolean isFounder, String endpoint) {
        if (!connected) {
            nameValue.setText("—");
            roleValue.setText("Disconnected");
            roleValue.setForeground(UITheme.AMBER);
            endpointValue.setText("—");
            leaveButton.setEnabled(false);
            leaveButton.setText("Leave Distributed Group");
        } else {
            nameValue.setText(name);
            roleValue.setText(isFounder ? "Group Founder (cannot leave)" : "Group Member");
            roleValue.setForeground(isFounder ? UITheme.TEAL : UITheme.MINT);
            endpointValue.setText(endpoint);
            leaveButton.setEnabled(!isFounder);
            leaveButton.setText(isFounder ? "Founder Cannot Leave" : "Leave Distributed Group");
        }
    }
}

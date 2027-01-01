package gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.function.Consumer;

/**
 * Main Dashboard (Overview) containing the header, Create/Join group setup,
 * 3 telemetry metric cards, broadcast notification composer, and live event stream.
 */
public class DashboardPanel extends UITheme.GlassPanel {

    public interface ConnectionListener {
        void onCreateGroup(String name, String myHost, int myPort);
        void onJoinGroup(String name, String myHost, int myPort, String contactHost, int contactPort);
        void onLeaveGroup();
    }

    private final ConnectionListener connectionListener;
    private final Consumer<String> broadcastListener;

    // Header
    private final JLabel identityLabel = UITheme.label("Not connected", 17, UITheme.TEXT_SECONDARY, false);
    private final UITheme.StatusBadge connectionBadge = new UITheme.StatusBadge("DISCONNECTED", UITheme.AMBER);
    private final UITheme.RoundedButton leaveButton = new UITheme.RoundedButton(
            "Leave Group", new Color(51, 65, 85), UITheme.TEXT_PRIMARY
    );

    // Connection setup card
    private final UITheme.GlassPanel setupCard = new UITheme.GlassPanel(
            UITheme.RADIUS_MD,
            new Color(17, 26, 46, 235),
            new Color(12, 19, 34, 240),
            UITheme.withAlpha(UITheme.TEAL, 70)
    );
    private final UITheme.RoundedButton createModeBtn = new UITheme.RoundedButton("Create Group", UITheme.TEAL, UITheme.BG);
    private final UITheme.RoundedButton joinModeBtn = new UITheme.RoundedButton("Join Group", new Color(30, 41, 59), UITheme.TEXT_SECONDARY);
    private final UITheme.ModernTextField nameField = new UITheme.ModernTextField("Participant name (e.g. Alice)");
    private final UITheme.ModernTextField myHostField = new UITheme.ModernTextField("My Host / IP", "127.0.0.1");
    private final UITheme.ModernTextField myPortField = new UITheme.ModernTextField("My Port", "1099");
    private final UITheme.ModernTextField contactHostField = new UITheme.ModernTextField("Contact IP", "127.0.0.1");
    private final UITheme.ModernTextField contactPortField = new UITheme.ModernTextField("Contact Port", "1099");
    private final JPanel contactFieldsRow = new JPanel(new GridLayout(1, 2, 10, 0));
    private final UITheme.RoundedButton connectActionBtn = new UITheme.RoundedButton("Create Group", UITheme.TEAL, UITheme.BG);
    private final JLabel setupErrorLabel = UITheme.label("", 15, UITheme.CORAL, true);

    private boolean joinMode = false;

    // Metric cards
    private final JLabel activeNodesValue = UITheme.label("0", 36, UITheme.TEAL, true);
    private final JLabel activeNodesDetail = UITheme.label("Waiting for connection", 15, UITheme.TEXT_SECONDARY, false);
    private final JLabel messagesValue = UITheme.label("0", 36, UITheme.MINT, true);
    private final JLabel messagesDetail = UITheme.label("No notifications yet", 15, UITheme.TEXT_SECONDARY, false);
    private final JLabel exposureValue = UITheme.label("Unknown", 28, UITheme.AMBER, true);
    private final JLabel exposureDetail = UITheme.label("Awaiting simulated check", 15, UITheme.TEXT_SECONDARY, false);

    // Broadcast composer
    private final UITheme.ModernTextField messageField = new UITheme.ModernTextField(
            "Broadcast a notification to all connected peers..."
    );
    private final UITheme.RoundedButton sendButton = new UITheme.RoundedButton(
            "Broadcast", UITheme.TEAL, UITheme.BG
    );
    private final JLabel broadcastFeedback = UITheme.label("", 15, UITheme.TEXT_SECONDARY, false);

    // Live event stream
    private final JPanel eventListPanel = new JPanel();
    private final JScrollPane eventScroll;

    public DashboardPanel(ConnectionListener connectionListener, Consumer<String> broadcastListener) {
        super(UITheme.RADIUS_LG);
        this.connectionListener = connectionListener;
        this.broadcastListener = broadcastListener;

        setLayout(new BorderLayout(0, 18));
        setBorder(new EmptyBorder(24, 26, 22, 26));

        // Top section: Header + Setup + Metrics
        JPanel topStack = new JPanel();
        topStack.setOpaque(false);
        topStack.setLayout(new BoxLayout(topStack, BoxLayout.Y_AXIS));

        topStack.add(buildHeader());
        topStack.add(Box.createVerticalStrut(16));
        topStack.add(buildSetupCard());
        topStack.add(Box.createVerticalStrut(16));
        topStack.add(buildMetricsRow());

        // Center section: Event Stream + Broadcast Composer
        UITheme.GlassPanel streamCard = new UITheme.GlassPanel(
                UITheme.RADIUS_MD,
                new Color(14, 22, 38, 225),
                new Color(10, 16, 28, 235),
                UITheme.BORDER_SUBTLE
        );
        streamCard.setLayout(new BorderLayout(0, 14));
        streamCard.setBorder(new EmptyBorder(18, 18, 18, 18));

        JPanel streamHeader = new JPanel(new BorderLayout());
        streamHeader.setOpaque(false);
        streamHeader.add(UITheme.label("Live Event Stream", 22, UITheme.TEXT_PRIMARY, true), BorderLayout.WEST);
        streamHeader.add(UITheme.label("Causal-ordered notifications & network events", 15, UITheme.TEXT_SECONDARY, false), BorderLayout.EAST);

        eventListPanel.setOpaque(false);
        eventListPanel.setLayout(new BoxLayout(eventListPanel, BoxLayout.Y_AXIS));

        eventScroll = new JScrollPane(eventListPanel);
        eventScroll.setOpaque(false);
        eventScroll.getViewport().setOpaque(false);
        eventScroll.setBorder(BorderFactory.createEmptyBorder());
        eventScroll.getVerticalScrollBar().setUnitIncrement(16);

        streamCard.add(streamHeader, BorderLayout.NORTH);
        streamCard.add(eventScroll, BorderLayout.CENTER);
        streamCard.add(buildBroadcastComposer(), BorderLayout.SOUTH);

        add(topStack, BorderLayout.NORTH);
        add(streamCard, BorderLayout.CENTER);

        setJoinMode(false);
        setDisconnectedState();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        header.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(UITheme.label("CNDS Command Overview", 34, UITheme.TEXT_PRIMARY, true));
        titles.add(Box.createVerticalStrut(4));
        titles.add(identityLabel);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        controls.setOpaque(false);
        leaveButton.setEnabled(false);
        leaveButton.addActionListener(e -> connectionListener.onLeaveGroup());
        controls.add(connectionBadge);
        controls.add(leaveButton);

        header.add(titles, BorderLayout.WEST);
        header.add(controls, BorderLayout.EAST);
        return header;
    }

    private JPanel buildSetupCard() {
        setupCard.setLayout(new BoxLayout(setupCard, BoxLayout.Y_AXIS));
        setupCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        setupCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Mode switcher row
        JPanel modeRow = new JPanel(new BorderLayout(12, 0));
        modeRow.setOpaque(false);
        modeRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel modeButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        modeButtons.setOpaque(false);
        createModeBtn.setFont(UITheme.font(16, true));
        joinModeBtn.setFont(UITheme.font(16, true));
        createModeBtn.addActionListener(e -> setJoinMode(false));
        joinModeBtn.addActionListener(e -> setJoinMode(true));
        modeButtons.add(createModeBtn);
        modeButtons.add(joinModeBtn);

        modeRow.add(modeButtons, BorderLayout.WEST);
        modeRow.add(UITheme.label("RMI Peer-to-Peer Session Setup", 15, UITheme.TEXT_SECONDARY, false), BorderLayout.EAST);

        // Local fields row
        JPanel localRow = new JPanel(new GridLayout(1, 3, 10, 0));
        localRow.setOpaque(false);
        localRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        localRow.add(labeledField("Participant Name", nameField));
        localRow.add(labeledField("My Host / IP", myHostField));
        localRow.add(labeledField("My RMI Port", myPortField));

        // Contact fields row (only visible in Join mode)
        contactFieldsRow.setOpaque(false);
        contactFieldsRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        contactFieldsRow.add(labeledField("Existing Member IP", contactHostField));
        contactFieldsRow.add(labeledField("Existing Member Port", contactPortField));

        // Bottom action row
        JPanel actionRow = new JPanel(new BorderLayout(12, 0));
        actionRow.setOpaque(false);
        actionRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        setupErrorLabel.setVisible(false);
        connectActionBtn.addActionListener(e -> submitConnection());
        actionRow.add(setupErrorLabel, BorderLayout.CENTER);
        actionRow.add(connectActionBtn, BorderLayout.EAST);

        setupCard.add(modeRow);
        setupCard.add(Box.createVerticalStrut(12));
        setupCard.add(localRow);
        setupCard.add(Box.createVerticalStrut(10));
        setupCard.add(contactFieldsRow);
        setupCard.add(Box.createVerticalStrut(12));
        setupCard.add(actionRow);

        return setupCard;
    }

    private JPanel labeledField(String labelText, JTextField field) {
        JPanel p = new JPanel(new BorderLayout(0, 5));
        p.setOpaque(false);
        p.add(UITheme.label(labelText, 15, UITheme.TEXT_SECONDARY, true), BorderLayout.NORTH);
        field.setPreferredSize(new Dimension(140, 48));
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    private JPanel buildMetricsRow() {
        JPanel row = new JPanel(new GridLayout(1, 3, 14, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        row.add(metricCard("ACTIVE PARTICIPANTS", activeNodesValue, activeNodesDetail, UITheme.TEAL));
        row.add(metricCard("NOTIFICATIONS RECEIVED", messagesValue, messagesDetail, UITheme.MINT));
        row.add(metricCard("SIMULATED EXPOSURE", exposureValue, exposureDetail, UITheme.AMBER));
        return row;
    }

    private JPanel metricCard(String heading, JLabel valueLabel, JLabel detailLabel, Color accent) {
        UITheme.GlassPanel card = new UITheme.GlassPanel(
                UITheme.RADIUS_MD,
                new Color(20, 30, 50, 215),
                new Color(14, 21, 36, 230),
                UITheme.withAlpha(accent, 65)
        );
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));
        card.add(UITheme.label(heading, 15, UITheme.TEXT_SECONDARY, true));
        card.add(Box.createVerticalStrut(10));
        card.add(valueLabel);
        card.add(Box.createVerticalStrut(6));
        card.add(detailLabel);
        return card;
    }

    private JPanel buildBroadcastComposer() {
        JPanel composer = new JPanel(new BorderLayout(0, 6));
        composer.setOpaque(false);

        JPanel inputRow = new JPanel(new BorderLayout(10, 0));
        inputRow.setOpaque(false);
        messageField.setPreferredSize(new Dimension(220, 52));
        messageField.addActionListener(e -> submitBroadcast());

        sendButton.setIcon(new UITheme.VectorIcon(UITheme.IconType.SEND, 20, UITheme.BG));
        sendButton.setPreferredSize(new Dimension(160, 52));
        sendButton.addActionListener(e -> submitBroadcast());

        inputRow.add(messageField, BorderLayout.CENTER);
        inputRow.add(sendButton, BorderLayout.EAST);

        broadcastFeedback.setVisible(false);
        composer.add(inputRow, BorderLayout.CENTER);
        composer.add(broadcastFeedback, BorderLayout.SOUTH);
        return composer;
    }

    private void setJoinMode(boolean join) {
        this.joinMode = join;
        contactFieldsRow.setVisible(join);
        if (join) {
            joinModeBtn.setColors(UITheme.TEAL, UITheme.BG);
            createModeBtn.setColors(new Color(30, 41, 59), UITheme.TEXT_SECONDARY);
            connectActionBtn.setText("Join Group");
            if (myPortField.getText().trim().equals("1099")) {
                myPortField.setText("1100");
            }
        } else {
            createModeBtn.setColors(UITheme.TEAL, UITheme.BG);
            joinModeBtn.setColors(new Color(30, 41, 59), UITheme.TEXT_SECONDARY);
            connectActionBtn.setText("Create Group");
            if (myPortField.getText().trim().equals("1100")) {
                myPortField.setText("1099");
            }
        }
        setupErrorLabel.setVisible(false);
        revalidate();
        repaint();
    }

    private void submitConnection() {
        setupErrorLabel.setVisible(false);
        String name = nameField.getText().trim();
        String myHost = myHostField.getText().trim();
        String myPortText = myPortField.getText().trim();

        if (name.isEmpty()) {
            showSetupError("Please enter a participant name.");
            return;
        }
        if (myHost.isEmpty()) {
            showSetupError("Please enter your host or IP address.");
            return;
        }
        int myPort = parsePort(myPortText, "My RMI Port");
        if (myPort < 0) return;

        if (!joinMode) {
            connectionListener.onCreateGroup(name, myHost, myPort);
        } else {
            String contactHost = contactHostField.getText().trim();
            String contactPortText = contactPortField.getText().trim();
            if (contactHost.isEmpty()) {
                showSetupError("Please enter the existing member's IP.");
                return;
            }
            int contactPort = parsePort(contactPortText, "Existing Member Port");
            if (contactPort < 0) return;
            connectionListener.onJoinGroup(name, myHost, myPort, contactHost, contactPort);
        }
    }

    private int parsePort(String text, String fieldName) {
        try {
            int p = Integer.parseInt(text);
            if (p < 1 || p > 65535) {
                showSetupError(fieldName + " must be between 1 and 65535.");
                return -1;
            }
            return p;
        } catch (NumberFormatException ex) {
            showSetupError(fieldName + " must be a valid port number.");
            return -1;
        }
    }

    private void submitBroadcast() {
        String text = messageField.getText().trim();
        if (text.isEmpty()) {
            setBroadcastFeedback("Enter a message before broadcasting.", UITheme.AMBER);
            return;
        }
        broadcastFeedback.setVisible(false);
        broadcastListener.accept(text);
    }

    public void clearMessageInput() {
        messageField.setText("");
    }

    public void setBroadcastBusy(boolean busy) {
        sendButton.setEnabled(!busy);
        messageField.setEnabled(!busy);
    }

    public void setBroadcastFeedback(String text, Color color) {
        broadcastFeedback.setText(text);
        broadcastFeedback.setForeground(color);
        broadcastFeedback.setVisible(text != null && !text.isEmpty());
    }

    public void showSetupError(String message) {
        setupErrorLabel.setText(message);
        setupErrorLabel.setVisible(true);
    }

    public void setConnectingState(String message) {
        setupErrorLabel.setVisible(false);
        connectActionBtn.setEnabled(false);
        connectActionBtn.setText(message);
        connectionBadge.setStatus("CONNECTING...", UITheme.AMBER);
    }

    public void setConnectedState(String participantName, boolean isFounder, String endpoint) {
        setupCard.setVisible(false);
        connectActionBtn.setEnabled(true);
        connectActionBtn.setText(joinMode ? "Join Group" : "Create Group");
        identityLabel.setText("Node: " + participantName + "  •  " + endpoint
                + (isFounder ? "  •  Founder" : "  •  Member"));
        connectionBadge.setStatus(isFounder ? "CONNECTED (FOUNDER)" : "CONNECTED (MEMBER)", UITheme.MINT);

        leaveButton.setEnabled(!isFounder);
        leaveButton.setToolTipText(isFounder
                ? "Group founder cannot leave the group"
                : "Leave the distributed group");

        messageField.setEnabled(true);
        sendButton.setEnabled(true);
        revalidate();
        repaint();
    }

    public void setDisconnectedState() {
        setupCard.setVisible(true);
        connectActionBtn.setEnabled(true);
        connectActionBtn.setText(joinMode ? "Join Group" : "Create Group");
        identityLabel.setText("Not connected to any distributed group");
        connectionBadge.setStatus("DISCONNECTED", UITheme.AMBER);
        leaveButton.setEnabled(false);
        messageField.setEnabled(false);
        sendButton.setEnabled(false);
        updateParticipantMetric(0);
        revalidate();
        repaint();
    }

    public void updateParticipantMetric(int count) {
        activeNodesValue.setText(String.valueOf(count));
        if (count == 0) {
            activeNodesDetail.setText("Waiting for connection");
        } else if (count == 1) {
            activeNodesDetail.setText("1 node active (you)");
        } else {
            activeNodesDetail.setText(count + " peers synchronized");
        }
    }

    public void updateMessageMetric(int receivedCount, int alertCount) {
        messagesValue.setText(String.valueOf(receivedCount));
        if (receivedCount == 0) {
            messagesDetail.setText("No notifications yet");
        } else if (alertCount > 0) {
            messagesDetail.setText(alertCount + " COVID alert(s) received");
        } else {
            messagesDetail.setText("Causal order verified");
        }
    }

    public void updateExposureMetric(boolean checked, boolean potentiallyInfected) {
        if (!checked) {
            exposureValue.setText("Unknown");
            exposureValue.setForeground(UITheme.AMBER);
            exposureDetail.setText("Awaiting simulated check");
        } else if (potentiallyInfected) {
            exposureValue.setText("At Risk");
            exposureValue.setForeground(UITheme.CORAL);
            exposureDetail.setText("Simulated heuristic alert");
        } else {
            exposureValue.setText("Clear");
            exposureValue.setForeground(UITheme.MINT);
            exposureDetail.setText("Simulated heuristic clear");
        }
    }

    public void appendEvent(EventItem item) {
        eventListPanel.add(new EventCard(item));
        eventListPanel.add(Box.createVerticalStrut(10));
        eventListPanel.revalidate();
        eventListPanel.repaint();
        SwingUtilities.invokeLater(() -> {
            JScrollBar bar = eventScroll.getVerticalScrollBar();
            bar.setValue(bar.getMaximum());
        });
    }
}

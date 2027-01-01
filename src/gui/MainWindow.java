package gui;

import covid.InfectionDetector;
import messages.CovidMessage;
import network.Participant;
import ordering.CausalOrderingHandler;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.*;
import java.util.List;

/**
 * Main application frame for the COVID Notification Distributed System (CNDS).
 * Integrates the 4-section Glassmorphism UI with Participant, CausalOrderingHandler,
 * and InfectionDetector using SwingWorker for all network operations.
 */
public class MainWindow extends JFrame implements DashboardPanel.ConnectionListener {

    private final NavigationPanel navigationPanel;
    private final ParticipantsPanel participantsPanel;
    private final DashboardPanel dashboardPanel;
    private final TopologyPanel topologyPanel;
    private final HistoryPanel historyPanel;
    private final ExposurePanel exposurePanel;
    private final SettingsPanel settingsPanel;

    private final CardLayout centerCards = new CardLayout();
    private final JPanel centerHost = new JPanel(centerCards);

    // Backend state (accessed on EDT except inside SwingWorker background tasks)
    private Participant participant;
    private InfectionDetector detector;
    private String localName;
    private String localEndpoint;
    private boolean leaving = false;

    private final Set<String> knownPeers = new LinkedHashSet<>();
    private int receivedMessageCount = 0;
    private int receivedAlertCount = 0;

    public MainWindow() {
        setTitle("CNDS — COVID Notification Distributed System");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(1280, 820));
        setSize(1660, 980);
        setLocationRelativeTo(null);

        navigationPanel = new NavigationPanel(this::switchSection);
        participantsPanel = new ParticipantsPanel();
        dashboardPanel = new DashboardPanel(this, this::onBroadcast);
        topologyPanel = new TopologyPanel();
        historyPanel = new HistoryPanel();
        exposurePanel = new ExposurePanel(this::onRunInfectionCheck);
        settingsPanel = new SettingsPanel(this::onLeaveGroup);

        centerHost.setOpaque(false);
        centerHost.add(dashboardPanel, NavigationPanel.Section.OVERVIEW.name());
        centerHost.add(topologyPanel, NavigationPanel.Section.TOPOLOGY.name());
        centerHost.add(historyPanel, NavigationPanel.Section.HISTORY.name());
        centerHost.add(settingsPanel, NavigationPanel.Section.SETTINGS.name());

        JPanel root = new AmbientBackgroundPanel();
        root.setLayout(new BorderLayout(14, 0));
        root.setBorder(new EmptyBorder(16, 16, 16, 16));

        JPanel leftGroup = new JPanel(new BorderLayout(14, 0));
        leftGroup.setOpaque(false);
        leftGroup.add(navigationPanel, BorderLayout.WEST);
        leftGroup.add(participantsPanel, BorderLayout.CENTER);

        root.add(leftGroup, BorderLayout.WEST);
        root.add(centerHost, BorderLayout.CENTER);
        root.add(exposurePanel, BorderLayout.EAST);

        setContentPane(root);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                handleWindowClosing();
            }
        });

        recordEvent(
                EventItem.Category.SYSTEM,
                "System Initialized",
                "CNDS desktop command workspace is ready. Create a new group or join an existing RMI peer.",
                System.currentTimeMillis(),
                UITheme.TEAL,
                null
        );
    }

    private void switchSection(NavigationPanel.Section section) {
        centerCards.show(centerHost, section.name());
    }

    // ==================================================
    // BACKEND INTEGRATION: CREATE / JOIN / LEAVE
    // ==================================================

    @Override
    public void onCreateGroup(String name, String myHost, int myPort) {
        dashboardPanel.setConnectingState("Creating Group...");
        String endpoint = myHost + ":" + myPort;

        new SwingWorker<Participant, Void>() {
            @Override
            protected Participant doInBackground() throws Exception {
                CausalOrderingHandler ordering = new CausalOrderingHandler(
                        msg -> SwingUtilities.invokeLater(() -> onMessageDelivered(msg))
                );
                Participant p = new Participant(name, ordering);
                p.setPeerListener(() -> SwingUtilities.invokeLater(MainWindow.this::refreshPeers));
                p.createGroup(myHost, myPort);
                return p;
            }

            @Override
            protected void done() {
                try {
                    Participant created = get();
                    onConnected(created, name, endpoint, true);
                    recordEvent(
                            EventItem.Category.SYSTEM,
                            "Group Created",
                            "Started new RMI group as founder '" + name + "' on " + endpoint + ".",
                            System.currentTimeMillis(),
                            UITheme.MINT,
                            null
                    );
                } catch (Exception ex) {
                    String msg = extractErrorMessage(ex);
                    dashboardPanel.setDisconnectedState();
                    dashboardPanel.showSetupError("Create failed: " + msg);
                    recordEvent(
                            EventItem.Category.SYSTEM,
                            "Group Creation Failed",
                            msg,
                            System.currentTimeMillis(),
                            UITheme.CORAL,
                            null
                    );
                }
            }
        }.execute();
    }

    @Override
    public void onJoinGroup(String name, String myHost, int myPort, String contactHost, int contactPort) {
        dashboardPanel.setConnectingState("Joining Group...");
        String endpoint = myHost + ":" + myPort;

        new SwingWorker<Participant, Void>() {
            @Override
            protected Participant doInBackground() throws Exception {
                CausalOrderingHandler ordering = new CausalOrderingHandler(
                        msg -> SwingUtilities.invokeLater(() -> onMessageDelivered(msg))
                );
                Participant p = new Participant(name, ordering);
                p.setPeerListener(() -> SwingUtilities.invokeLater(MainWindow.this::refreshPeers));
                p.join(myHost, myPort, contactHost, contactPort);
                return p;
            }

            @Override
            protected void done() {
                try {
                    Participant joined = get();
                    onConnected(joined, name, endpoint, false);
                    recordEvent(
                            EventItem.Category.SYSTEM,
                            "Joined Distributed Group",
                            "Connected as '" + name + "' via " + contactHost + ":" + contactPort + ".",
                            System.currentTimeMillis(),
                            UITheme.MINT,
                            null
                    );
                } catch (Exception ex) {
                    String msg = extractErrorMessage(ex);
                    dashboardPanel.setDisconnectedState();
                    dashboardPanel.showSetupError("Join failed: " + msg);
                    recordEvent(
                            EventItem.Category.SYSTEM,
                            "Join Failed",
                            msg,
                            System.currentTimeMillis(),
                            UITheme.CORAL,
                            null
                    );
                }
            }
        }.execute();
    }

    @Override
    public void onLeaveGroup() {
        if (participant == null || leaving) return;
        if (participant.isFounder()) {
            dashboardPanel.setBroadcastFeedback("Group founder cannot leave the group.", UITheme.AMBER);
            return;
        }
        leaving = true;
        final Participant target = participant;

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                target.leave();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    onDisconnected();
                    recordEvent(
                            EventItem.Category.SYSTEM,
                            "Left Group",
                            "Disconnected from the distributed group and released local RMI resources.",
                            System.currentTimeMillis(),
                            UITheme.AMBER,
                            null
                    );
                } catch (Exception ex) {
                    recordEvent(
                            EventItem.Category.SYSTEM,
                            "Leave Error",
                            extractErrorMessage(ex),
                            System.currentTimeMillis(),
                            UITheme.CORAL,
                            null
                    );
                } finally {
                    leaving = false;
                }
            }
        }.execute();
    }

    private void onConnected(Participant p, String name, String endpoint, boolean isFounder) {
        this.participant = p;
        this.detector = new InfectionDetector();
        this.localName = name;
        this.localEndpoint = endpoint;
        this.receivedMessageCount = 0;
        this.receivedAlertCount = 0;

        knownPeers.clear();
        List<String> initialPeers = p.getPeerNames();
        knownPeers.addAll(initialPeers);

        navigationPanel.setNodeConnected(true, isFounder);
        dashboardPanel.setConnectedState(name, isFounder, endpoint);
        dashboardPanel.updateMessageMetric(0, 0);
        dashboardPanel.updateExposureMetric(false, false);
        exposurePanel.setConnected(true);
        settingsPanel.updateSession(true, name, isFounder, endpoint);

        updatePeerViews(initialPeers);
    }

    private void onDisconnected() {
        this.participant = null;
        this.detector = null;
        this.localName = null;
        this.localEndpoint = null;
        knownPeers.clear();

        navigationPanel.setNodeConnected(false, false);
        dashboardPanel.setDisconnectedState();
        participantsPanel.updateParticipants(Collections.emptyList(), null, false, null);
        topologyPanel.updateTopology(Collections.emptyList(), null, false, null);
        exposurePanel.setConnected(false);
        settingsPanel.updateSession(false, null, false, null);
    }

    private void refreshPeers() {
        if (participant == null) return;
        List<String> current = participant.getPeerNames();
        Set<String> currentSet = new LinkedHashSet<>(current);

        for (String name : currentSet) {
            if (!knownPeers.contains(name)) {
                recordEvent(
                        EventItem.Category.PEER,
                        "Participant Joined",
                        name + " joined the distributed group.",
                        System.currentTimeMillis(),
                        UITheme.MINT,
                        null
                );
            }
        }
        for (String old : knownPeers) {
            if (!currentSet.contains(old)) {
                recordEvent(
                        EventItem.Category.PEER,
                        "Participant Left",
                        old + " left the distributed group.",
                        System.currentTimeMillis(),
                        UITheme.AMBER,
                        null
                );
            }
        }
        knownPeers.clear();
        knownPeers.addAll(currentSet);
        updatePeerViews(current);
    }

    private void updatePeerViews(List<String> peers) {
        boolean founder = participant != null && participant.isFounder();
        participantsPanel.updateParticipants(peers, localName, founder, localEndpoint);
        topologyPanel.updateTopology(peers, localName, founder, localEndpoint);
        dashboardPanel.updateParticipantMetric(peers.size());
    }

    // ==================================================
    // BACKEND INTEGRATION: BROADCAST & CAUSAL DELIVERY
    // ==================================================

    private void onBroadcast(String content) {
        if (participant == null) {
            dashboardPanel.setBroadcastFeedback("Connect to a group before broadcasting.", UITheme.AMBER);
            return;
        }
        final Participant target = participant;
        dashboardPanel.setBroadcastBusy(true);

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                target.broadcast(content);
                return null;
            }

            @Override
            protected void done() {
                dashboardPanel.setBroadcastBusy(false);
                try {
                    get();
                    dashboardPanel.clearMessageInput();
                    dashboardPanel.setBroadcastFeedback("Notification sent to peers.", UITheme.MINT);
                    boolean isAlert = content.startsWith("COVID ALERT:");
                    recordEvent(
                            isAlert ? EventItem.Category.ALERT : EventItem.Category.MESSAGE,
                            "Sent by " + localName + " (You)",
                            content,
                            System.currentTimeMillis(),
                            isAlert ? UITheme.CORAL : UITheme.TEAL,
                            null
                    );
                } catch (Exception ex) {
                    dashboardPanel.setBroadcastFeedback("Broadcast failed: " + extractErrorMessage(ex), UITheme.CORAL);
                }
            }
        }.execute();
    }

    private void onMessageDelivered(CovidMessage msg) {
        receivedMessageCount++;
        boolean isAlert = msg.getContent() != null && msg.getContent().startsWith("COVID ALERT:");
        if (isAlert) {
            receivedAlertCount++;
        }
        dashboardPanel.updateMessageMetric(receivedMessageCount, receivedAlertCount);

        recordEvent(
                isAlert ? EventItem.Category.ALERT : EventItem.Category.MESSAGE,
                (isAlert ? "COVID Alert from " : "Message from ") + msg.getSenderName(),
                msg.getContent(),
                msg.getTimestamp(),
                isAlert ? UITheme.CORAL : UITheme.MINT,
                msg.getVectorClock().toString()
        );
    }

    // ==================================================
    // BACKEND INTEGRATION: INFECTION DETECTOR
    // ==================================================

    private void onRunInfectionCheck() {
        if (participant == null || detector == null) {
            exposurePanel.setErrorState("Connect to a group first.");
            return;
        }
        final Participant target = participant;
        final InfectionDetector activeDetector = detector;
        exposurePanel.setScanningState();

        new SwingWorker<InfectionDetector.Result, Void>() {
            @Override
            protected InfectionDetector.Result doInBackground() {
                return activeDetector.checkAndNotify(target);
            }

            @Override
            protected void done() {
                try {
                    InfectionDetector.Result result = get();
                    exposurePanel.setResult(result);
                    dashboardPanel.updateExposureMetric(true, result.potentiallyInfected);
                    recordEvent(
                            EventItem.Category.EXPOSURE,
                            result.potentiallyInfected
                                    ? "Simulated Exposure: Potentially Infected"
                                    : "Simulated Exposure: Not Infected",
                            result.report,
                            System.currentTimeMillis(),
                            result.potentiallyInfected ? UITheme.CORAL : UITheme.MINT,
                            null
                    );
                } catch (Exception ex) {
                    String err = extractErrorMessage(ex);
                    exposurePanel.setErrorState(err);
                    recordEvent(
                            EventItem.Category.EXPOSURE,
                            "Exposure Check Failed",
                            err,
                            System.currentTimeMillis(),
                            UITheme.AMBER,
                            null
                    );
                }
            }
        }.execute();
    }

    // ==================================================
    // HELPERS
    // ==================================================

    private void recordEvent(EventItem.Category category, String title, String description,
                             long timestamp, Color accent, String clockSummary) {
        EventItem item = new EventItem(category, title, description, timestamp, accent, clockSummary);
        dashboardPanel.appendEvent(item);
        historyPanel.addEvent(item);
    }

    private void handleWindowClosing() {
        if (participant != null && !participant.isFounder() && !leaving) {
            leaving = true;
            try {
                participant.leave();
            } catch (Exception ignored) {
            }
        }
        dispose();
        System.exit(0);
    }

    private static String extractErrorMessage(Exception ex) {
        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
        String msg = cause.getMessage();
        if (msg == null || msg.trim().isEmpty()) {
            return cause.getClass().getSimpleName();
        }
        if (msg.contains("Port already in use") || msg.contains("Address already in use")) {
            return "The selected RMI port is already in use.";
        }
        if (msg.contains("Connection refused")) {
            return "Connection refused — check that the contact host and port are reachable.";
        }
        return msg;
    }

    private static class AmbientBackgroundPanel extends JPanel {
        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();

            g.setColor(UITheme.BG);
            g.fillRect(0, 0, w, h);

            // Subtle ambient teal glow in top-left and deep-teal glow in bottom-right
            RadialGradientPaint topGlow = new RadialGradientPaint(
                    new Point(w / 5, h / 6),
                    Math.max(w, h) * 0.55f,
                    new float[]{0f, 1f},
                    new Color[]{UITheme.withAlpha(UITheme.DEEP_TEAL, 95), UITheme.withAlpha(UITheme.BG, 0)}
            );
            g.setPaint(topGlow);
            g.fillRect(0, 0, w, h);

            RadialGradientPaint bottomGlow = new RadialGradientPaint(
                    new Point((int) (w * 0.85), (int) (h * 0.85)),
                    Math.max(w, h) * 0.45f,
                    new float[]{0f, 1f},
                    new Color[]{UITheme.withAlpha(UITheme.TEAL, 24), UITheme.withAlpha(UITheme.BG, 0)}
            );
            g.setPaint(bottomGlow);
            g.fillRect(0, 0, w, h);

            g.dispose();
        }
    }

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        SwingUtilities.invokeLater(() -> {
            MainWindow window = new MainWindow();
            window.setVisible(true);
        });
    }
}

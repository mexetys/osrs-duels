package com.gimvisualiser;

import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.PluginPanel;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.Date;

public class GimVisualiserPanel extends PluginPanel implements SyncService.SyncStatusListener
{
    private final GimVisualiserPlugin plugin;
    private final GimVisualiserConfig config;

    private final JLabel statusLabel;
    private final JLabel lastSyncLabel;
    private final JLabel errorLabel;
    private final JButton syncButton;
    private final JPanel statusIndicator;

    private static final Color STATUS_CONNECTED = new Color(0, 200, 83);
    private static final Color STATUS_SYNCING = new Color(255, 193, 7);
    private static final Color STATUS_DISCONNECTED = new Color(158, 158, 158);
    private static final Color STATUS_ERROR = new Color(244, 67, 54);

    private static final SimpleDateFormat TIME_FORMAT = new SimpleDateFormat("HH:mm:ss");

    public GimVisualiserPanel(GimVisualiserPlugin plugin, GimVisualiserConfig config)
    {
        this.plugin = plugin;
        this.config = config;

        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(10, 10, 10, 10));
        setBackground(ColorScheme.DARK_GRAY_COLOR);

        // Header
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);

        JLabel titleLabel = new JLabel("GIM Visualiser");
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 16f));
        headerPanel.add(titleLabel, BorderLayout.WEST);

        add(headerPanel, BorderLayout.NORTH);

        // Status section
        JPanel statusPanel = new JPanel();
        statusPanel.setLayout(new BoxLayout(statusPanel, BoxLayout.Y_AXIS));
        statusPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);
        statusPanel.setBorder(new EmptyBorder(20, 0, 20, 0));

        // Status indicator row
        JPanel statusRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        statusRow.setBackground(ColorScheme.DARK_GRAY_COLOR);
        statusRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        statusIndicator = new JPanel();
        statusIndicator.setPreferredSize(new Dimension(12, 12));
        statusIndicator.setBackground(STATUS_DISCONNECTED);
        statusRow.add(statusIndicator);

        statusLabel = new JLabel("Disconnected");
        statusLabel.setForeground(Color.WHITE);
        statusRow.add(statusLabel);

        statusPanel.add(statusRow);
        statusPanel.add(Box.createVerticalStrut(10));

        // Last sync row
        JPanel lastSyncRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        lastSyncRow.setBackground(ColorScheme.DARK_GRAY_COLOR);
        lastSyncRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lastSyncTitleLabel = new JLabel("Last sync: ");
        lastSyncTitleLabel.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
        lastSyncRow.add(lastSyncTitleLabel);

        lastSyncLabel = new JLabel("Never");
        lastSyncLabel.setForeground(Color.WHITE);
        lastSyncRow.add(lastSyncLabel);

        statusPanel.add(lastSyncRow);
        statusPanel.add(Box.createVerticalStrut(10));

        // Error label
        errorLabel = new JLabel("");
        errorLabel.setForeground(STATUS_ERROR);
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        errorLabel.setVisible(false);
        statusPanel.add(errorLabel);

        add(statusPanel, BorderLayout.CENTER);

        // Sync button
        JPanel buttonPanel = new JPanel(new BorderLayout());
        buttonPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);
        buttonPanel.setBorder(new EmptyBorder(10, 0, 0, 0));

        syncButton = new JButton("Sync Now");
        syncButton.setFocusPainted(false);
        syncButton.addActionListener(e -> {
            syncButton.setEnabled(false);
            syncButton.setText("Syncing...");
            plugin.forceSync();

            // Re-enable after a short delay
            Timer timer = new Timer(2000, evt -> {
                syncButton.setEnabled(true);
                syncButton.setText("Sync Now");
            });
            timer.setRepeats(false);
            timer.start();
        });
        buttonPanel.add(syncButton, BorderLayout.CENTER);

        add(buttonPanel, BorderLayout.SOUTH);

        // Configuration info
        JPanel configPanel = new JPanel();
        configPanel.setLayout(new BoxLayout(configPanel, BoxLayout.Y_AXIS));
        configPanel.setBackground(ColorScheme.DARKER_GRAY_COLOR);
        configPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JLabel configTitle = new JLabel("Configuration");
        configTitle.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
        configTitle.setFont(configTitle.getFont().deriveFont(Font.BOLD));
        configTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        configPanel.add(configTitle);
        configPanel.add(Box.createVerticalStrut(5));

        String apiKeyStatus = config.apiSyncKey().isEmpty() ? "Not set" : "Configured";
        JLabel apiKeyLabel = new JLabel("API Key: " + apiKeyStatus);
        apiKeyLabel.setForeground(config.apiSyncKey().isEmpty() ? STATUS_ERROR : STATUS_CONNECTED);
        apiKeyLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        configPanel.add(apiKeyLabel);

        JLabel syncEnabledLabel = new JLabel("Sync: " + (config.syncEnabled() ? "Enabled" : "Disabled"));
        syncEnabledLabel.setForeground(config.syncEnabled() ? STATUS_CONNECTED : STATUS_DISCONNECTED);
        syncEnabledLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        configPanel.add(syncEnabledLabel);

        // Insert config panel before button panel
        JPanel centerWrapper = new JPanel(new BorderLayout());
        centerWrapper.setBackground(ColorScheme.DARK_GRAY_COLOR);
        centerWrapper.add(statusPanel, BorderLayout.NORTH);
        centerWrapper.add(configPanel, BorderLayout.CENTER);

        remove(statusPanel);
        add(centerWrapper, BorderLayout.CENTER);
    }

    @Override
    public void onStatusChange(SyncService.SyncStatus status, long lastSyncTime, String error)
    {
        SwingUtilities.invokeLater(() -> {
            switch (status)
            {
                case CONNECTED:
                    statusIndicator.setBackground(STATUS_CONNECTED);
                    statusLabel.setText("Connected");
                    errorLabel.setVisible(false);
                    break;
                case SYNCING:
                    statusIndicator.setBackground(STATUS_SYNCING);
                    statusLabel.setText("Syncing...");
                    break;
                case DISCONNECTED:
                    statusIndicator.setBackground(STATUS_DISCONNECTED);
                    statusLabel.setText("Disconnected");
                    break;
                case ERROR:
                    statusIndicator.setBackground(STATUS_ERROR);
                    statusLabel.setText("Error");
                    if (error != null)
                    {
                        errorLabel.setText("<html><body style='width: 150px'>" + error + "</body></html>");
                        errorLabel.setVisible(true);
                    }
                    break;
            }

            if (lastSyncTime > 0)
            {
                lastSyncLabel.setText(TIME_FORMAT.format(new Date(lastSyncTime)));
            }
        });
    }
}

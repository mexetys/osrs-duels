package com.playerstatssync;

import com.playerstatssync.models.SyncPayload;
import com.google.gson.Gson;
import com.google.inject.Provides;
import net.runelite.api.Client;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.util.ImageUtil;
import okhttp3.OkHttpClient;

import javax.inject.Inject;
import javax.swing.SwingUtilities;
import java.awt.image.BufferedImage;
import java.util.concurrent.ScheduledExecutorService;

@PluginDescriptor(
    name = "Player Stats Sync",
    description = "Syncs your player stats to a web dashboard",
    tags = {"sync", "skills", "stats", "dashboard"}
)
public class PlayerStatsSyncPlugin extends Plugin
{
    private static final Logger log = LoggerFactory.getLogger(PlayerStatsSyncPlugin.class);

    @Inject
    private Client client;

    @Inject
    private ClientThread clientThread;

    @Inject
    private PlayerStatsSyncConfig config;

    @Inject
    private ClientToolbar clientToolbar;

    @Inject
    private OkHttpClient okHttpClient;

    @Inject
    private Gson gson;

    @Inject
    private ScheduledExecutorService executor;

    private DataCollector dataCollector;
    private SyncService syncService;
    private PlayerStatsSyncPanel panel;
    private NavigationButton navButton;

    private volatile boolean periodicSyncStarted = false;

    @Override
    protected void startUp() throws Exception
    {
        log.info("Player Stats Sync starting up");

        dataCollector = new DataCollector(client);
        syncService = new SyncService(config, gson, okHttpClient, executor);

        panel = new PlayerStatsSyncPanel(this, config);
        syncService.setStatusListener(panel);

        BufferedImage icon;
        try
        {
            icon = ImageUtil.loadImageResource(getClass(), "/com/playerstatssync/icon.png");
        }
        catch (Exception e)
        {
            log.debug("Could not load icon, using default");
            icon = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        }

        navButton = NavigationButton.builder()
            .tooltip("Player Stats Sync")
            .icon(icon)
            .priority(10)
            .panel(panel)
            .build();

        clientToolbar.addNavigation(navButton);
    }

    @Override
    protected void shutDown() throws Exception
    {
        log.info("Player Stats Sync shutting down");

        clientToolbar.removeNavigation(navButton);
        syncService.shutdown();
        periodicSyncStarted = false;
    }

    @Subscribe
    public void onConfigChanged(ConfigChanged event)
    {
        if (!"playerstatssync".equals(event.getGroup()))
        {
            return;
        }

        if ("syncIntervalSeconds".equals(event.getKey()) && periodicSyncStarted)
        {
            log.info("Sync interval changed, restarting periodic sync");
            syncService.startPeriodicSync(this::doPeriodicSync);
        }

        SwingUtilities.invokeLater(() -> panel.refreshConfigLabels());
    }

    @Subscribe
    public void onGameStateChanged(GameStateChanged event)
    {
        if (event.getGameState() == GameState.LOGGED_IN)
        {
            if (!periodicSyncStarted)
            {
                clientThread.invokeLater(() -> {
                    if (dataCollector.hasData())
                    {
                        log.info("Logged in, starting periodic sync");
                        periodicSyncStarted = true;
                        syncService.startPeriodicSync(this::doPeriodicSync);
                    }
                });
            }
        }
        else if (event.getGameState() == GameState.LOGIN_SCREEN)
        {
            periodicSyncStarted = false;
            syncService.stopPeriodicSync();
        }
    }

    private void doPeriodicSync()
    {
        clientThread.invokeLater(() -> {
            if (dataCollector.hasData())
            {
                SyncPayload payload = dataCollector.collectFullPayload();
                if (payload != null)
                {
                    syncService.forceSync(payload);
                }
            }
        });
    }

    public void forceSync()
    {
        if (config.apiSyncKey().isEmpty())
        {
            log.warn("Cannot sync - no API key configured");
            return;
        }

        clientThread.invokeLater(() -> {
            if (!dataCollector.hasData())
            {
                log.warn("Cannot sync - no player data available");
                return;
            }

            SyncPayload payload = dataCollector.collectFullPayload();
            if (payload != null)
            {
                syncService.forceSync(payload);
            }
        });
    }

    @Provides
    PlayerStatsSyncConfig provideConfig(ConfigManager configManager)
    {
        return configManager.getConfig(PlayerStatsSyncConfig.class);
    }
}

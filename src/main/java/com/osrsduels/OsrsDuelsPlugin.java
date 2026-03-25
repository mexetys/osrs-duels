package com.osrsduels;

import com.osrsduels.models.SyncPayload;
import com.google.gson.Gson;
import com.google.inject.Provides;
import net.runelite.api.Client;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.runelite.api.GameState;
import net.runelite.api.InventoryID;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.WidgetClosed;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.widgets.InterfaceID;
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
import java.awt.image.BufferedImage;
import java.util.concurrent.ScheduledExecutorService;

@PluginDescriptor(
    name = "OSRS Duels",
    description = "Syncs player data to the OSRS Duels web dashboard",
    tags = {"osrs", "duels", "sync", "bank", "skills"}
)
public class OsrsDuelsPlugin extends Plugin
{
    private static final Logger log = LoggerFactory.getLogger(OsrsDuelsPlugin.class);

    @Inject
    private Client client;

    @Inject
    private ClientThread clientThread;

    @Inject
    private OsrsDuelsConfig config;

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
    private OsrsDuelsPanel panel;
    private NavigationButton navButton;

    private volatile boolean bankOpen = false;
    private volatile boolean periodicSyncStarted = false;

    @Override
    protected void startUp() throws Exception
    {
        log.info("OSRS Duels starting up");

        dataCollector = new DataCollector(client);
        syncService = new SyncService(config, gson, okHttpClient, executor);

        panel = new OsrsDuelsPanel(this, config);
        syncService.setStatusListener(panel);

        BufferedImage icon;
        try
        {
            icon = ImageUtil.loadImageResource(getClass(), "/com/osrsduels/icon.png");
        }
        catch (Exception e)
        {
            log.debug("Could not load icon, using default");
            icon = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        }

        navButton = NavigationButton.builder()
            .tooltip("OSRS Duels")
            .icon(icon)
            .priority(10)
            .panel(panel)
            .build();

        clientToolbar.addNavigation(navButton);
    }

    @Override
    protected void shutDown() throws Exception
    {
        log.info("OSRS Duels shutting down");

        clientToolbar.removeNavigation(navButton);
        syncService.shutdown();
        dataCollector.clearCache();
        bankOpen = false;
        periodicSyncStarted = false;
    }

    @Subscribe
    public void onConfigChanged(ConfigChanged event)
    {
        if (!"osrsduels".equals(event.getGroup()))
        {
            return;
        }

        if ("syncIntervalSeconds".equals(event.getKey()) && periodicSyncStarted)
        {
            log.info("Sync interval changed, restarting periodic sync");
            syncService.startPeriodicSync(this::doPeriodicSync);
        }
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
            dataCollector.clearCache();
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

    @Subscribe
    public void onItemContainerChanged(ItemContainerChanged event)
    {
        int containerId = event.getContainerId();

        if (containerId == InventoryID.BANK.getId())
        {
            if (bankOpen)
            {
                dataCollector.updateBank();
            }
        }
        else if (containerId == DataCollector.LOOTING_BAG_CONTAINER_ID)
        {
            dataCollector.updateLootingBag();
        }
    }

    @Subscribe
    public void onWidgetLoaded(WidgetLoaded event)
    {
        if (event.getGroupId() == InterfaceID.BANK)
        {
            bankOpen = true;
            dataCollector.updateBank();
        }
    }

    @Subscribe
    public void onWidgetClosed(WidgetClosed event)
    {
        if (event.getGroupId() == InterfaceID.BANK)
        {
            bankOpen = false;
        }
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
    OsrsDuelsConfig provideConfig(ConfigManager configManager)
    {
        return configManager.getConfig(OsrsDuelsConfig.class);
    }
}

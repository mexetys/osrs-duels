package com.gimvisualiser;

import com.gimvisualiser.models.SyncPayload;
import com.google.gson.Gson;
import com.google.inject.Provides;
import net.runelite.api.Client;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.runelite.api.GameState;
import net.runelite.api.InventoryID;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.StatChanged;
import net.runelite.api.events.WidgetClosed;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.widgets.InterfaceID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.util.ImageUtil;
import okhttp3.OkHttpClient;

import javax.inject.Inject;
import java.awt.image.BufferedImage;

@PluginDescriptor(
    name = "GIM Visualiser",
    description = "Syncs Group Ironman player data to a web dashboard",
    tags = {"gim", "group", "ironman", "sync", "visualiser"}
)
public class GimVisualiserPlugin extends Plugin
{
    private static final Logger log = LoggerFactory.getLogger(GimVisualiserPlugin.class);
    private static final int LOOTING_BAG_CONTAINER_ID = 516;

    @Inject
    private Client client;

    @Inject
    private ClientThread clientThread;

    @Inject
    private GimVisualiserConfig config;

    @Inject
    private ClientToolbar clientToolbar;

    @Inject
    private OkHttpClient okHttpClient;

    @Inject
    private Gson gson;

    private DataCollector dataCollector;
    private SyncService syncService;
    private GimVisualiserPanel panel;
    private NavigationButton navButton;

    private boolean bankOpen = false;

    @Override
    protected void startUp() throws Exception
    {
        log.info("GIM Visualiser starting up");

        dataCollector = new DataCollector(client);
        syncService = new SyncService(config, gson, okHttpClient);

        panel = new GimVisualiserPanel(this, config);
        syncService.setStatusListener(panel);

        BufferedImage icon;
        try
        {
            icon = ImageUtil.loadImageResource(getClass(), "/com/gimvisualiser/icon.png");
        }
        catch (Exception e)
        {
            log.debug("Could not load icon, using default");
            icon = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        }

        navButton = NavigationButton.builder()
            .tooltip("GIM Visualiser")
            .icon(icon)
            .priority(10)
            .panel(panel)
            .build();

        clientToolbar.addNavigation(navButton);
    }

    @Override
    protected void shutDown() throws Exception
    {
        log.info("GIM Visualiser shutting down");

        clientToolbar.removeNavigation(navButton);
        syncService.shutdown();
        dataCollector.clearCache();
    }

    @Subscribe
    public void onGameStateChanged(GameStateChanged event)
    {
        if (event.getGameState() == GameState.LOGGED_IN)
        {
            // Slight delay to ensure player data is available
            clientThread.invokeLater(() -> {
                if (dataCollector.hasData())
                {
                    log.debug("Logged in, scheduling initial sync");
                    scheduleSync();
                }
            });
        }
        else if (event.getGameState() == GameState.LOGIN_SCREEN)
        {
            dataCollector.clearCache();
        }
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
        else if (containerId == InventoryID.INVENTORY.getId())
        {
            scheduleSync();
        }
        else if (containerId == InventoryID.EQUIPMENT.getId())
        {
            scheduleSync();
        }
        else if (containerId == LOOTING_BAG_CONTAINER_ID)
        {
            dataCollector.updateLootingBag(containerId);
            scheduleSync();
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
        else if (event.getGroupId() == InterfaceID.COLLECTION_LOG)
        {
            // Collection log opened - would need additional logic to extract items
            // This is a placeholder for collection log integration
            log.debug("Collection log opened");
        }
    }

    @Subscribe
    public void onWidgetClosed(WidgetClosed event)
    {
        if (event.getGroupId() == InterfaceID.BANK)
        {
            bankOpen = false;
            scheduleSync();
        }
    }

    @Subscribe
    public void onStatChanged(StatChanged event)
    {
        scheduleSync();
    }

    private void scheduleSync()
    {
        if (!config.syncEnabled() || !dataCollector.hasData())
        {
            return;
        }

        SyncPayload payload = dataCollector.collectFullPayload();
        if (payload != null)
        {
            syncService.scheduleSync(payload);
        }
    }

    public void forceSync()
    {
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
    }

    public SyncService.SyncStatus getSyncStatus()
    {
        return syncService.getStatus();
    }

    public long getLastSyncTime()
    {
        return syncService.getLastSyncTime();
    }

    public String getLastError()
    {
        return syncService.getLastError();
    }

    @Provides
    GimVisualiserConfig provideConfig(ConfigManager configManager)
    {
        return configManager.getConfig(GimVisualiserConfig.class);
    }
}

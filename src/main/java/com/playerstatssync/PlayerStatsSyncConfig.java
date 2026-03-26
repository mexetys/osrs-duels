package com.playerstatssync;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;

@ConfigGroup("playerstatssync")
public interface PlayerStatsSyncConfig extends Config
{
    @ConfigItem(
        keyName = "apiSyncKey",
        name = "API Sync Key",
        description = "The API key used to authenticate with the server",
        position = 1,
        secret = true
    )
    default String apiSyncKey()
    {
        return "";
    }

    @ConfigItem(
        keyName = "apiBaseUrl",
        name = "API Base URL",
        description = "The base URL of the API server",
        position = 2
    )
    default String apiBaseUrl()
    {
        return "http://localhost:8080";
    }

    @ConfigItem(
        keyName = "syncEnabled",
        name = "Enable Sync",
        description = "Enable or disable automatic data syncing",
        position = 3
    )
    default boolean syncEnabled()
    {
        return true;
    }

    @Range(min = 60, max = 3600)
    @ConfigItem(
        keyName = "syncIntervalSeconds",
        name = "Sync Interval (seconds)",
        description = "How often to automatically sync data to the server (60-3600 seconds)",
        position = 4
    )
    default int syncIntervalSeconds()
    {
        return 60;
    }
}

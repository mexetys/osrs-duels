package com.osrsduels;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;

@ConfigGroup("osrsduels")
public interface OsrsDuelsConfig extends Config
{
    @ConfigItem(
        keyName = "apiSyncKey",
        name = "API Sync Key",
        description = "The API key used to authenticate with the OSRS Duels server",
        position = 1,
        secret = true
    )
    default String apiSyncKey()
    {
        return "";
    }

    @ConfigItem(
        keyName = "syncEnabled",
        name = "Enable Sync",
        description = "Enable or disable automatic data syncing",
        position = 2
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
        position = 3
    )
    default int syncIntervalSeconds()
    {
        return 60;
    }
}

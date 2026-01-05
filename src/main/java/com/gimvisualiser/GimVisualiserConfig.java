package com.gimvisualiser;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("gimvisualiser")
public interface GimVisualiserConfig extends Config
{
    @ConfigItem(
        keyName = "apiSyncKey",
        name = "API Sync Key",
        description = "The API key used to authenticate with the GIM Visualiser webapp",
        position = 1
    )
    default String apiSyncKey()
    {
        return "";
    }

    @ConfigItem(
        keyName = "apiBaseUrl",
        name = "API Base URL",
        description = "The base URL of the GIM Visualiser webapp API",
        position = 2
    )
    default String apiBaseUrl()
    {
        return "http://localhost:3000";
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
}

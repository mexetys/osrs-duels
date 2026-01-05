package com.gimvisualiser;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

@SuppressWarnings("ALL")
public class GimVisualiserPluginTest
{
    public static void main(String[] args) throws Exception
    {
        // Enable assertions programmatically isn't possible, so we pass -ea via VM options
        // Or use the workaround below
        ExternalPluginManager.loadBuiltin(GimVisualiserPlugin.class);
        RuneLite.main(args);
    }
}

package com.osrsduels;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

@SuppressWarnings("ALL")
public class OsrsDuelsPluginTest
{
    public static void main(String[] args) throws Exception
    {
        ExternalPluginManager.loadBuiltin(OsrsDuelsPlugin.class);
        RuneLite.main(args);
    }
}

package com.playerstatssync;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

@SuppressWarnings("ALL")
public class PlayerStatsSyncPluginTest
{
    public static void main(String[] args) throws Exception
    {
        ExternalPluginManager.loadBuiltin(PlayerStatsSyncPlugin.class);
        RuneLite.main(args);
    }
}

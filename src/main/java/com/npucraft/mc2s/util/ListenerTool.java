package com.npucraft.mc2s.util;

import org.bukkit.Bukkit;
import org.bukkit.event.Listener;
import org.bukkit.plugin.PluginManager;

import com.npucraft.mc2s.MC2S;

public class ListenerTool {
    private static PluginManager pluginManager = Bukkit.getPluginManager();
    private static MC2S plugin = MC2S.instance;

    public static void registerListener(Listener listener) {
        pluginManager.registerEvents(listener, plugin);
    }
}

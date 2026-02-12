package com.npucraft.mc2s.util;

import org.bukkit.entity.Player;

public class MessageTool {
    public static void sendPluginMessage(Player player, String msg) {
        player.sendMessage(String.format("§e[MC2S] %s", msg));
    }
}

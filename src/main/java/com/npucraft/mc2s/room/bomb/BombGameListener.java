package com.npucraft.mc2s.room.bomb;

import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerVelocityEvent;

import com.npucraft.mc2s.room.bomb.BombRoom.RoundStage;

public class BombGameListener implements Listener {
    
    private BombRoom room;

    public BombGameListener(BombRoom room) {
        this.room = room;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onMoving(PlayerVelocityEvent event) {
        if (room.roundStage != RoundStage.Buying) return;
        Player player = event.getPlayer();
        World world = player.getWorld();
        if (world != room.getWorld()) return;
        if (room.getSpectators().contains(player)) return;
        event.setCancelled(true); 
    }

    

    
}

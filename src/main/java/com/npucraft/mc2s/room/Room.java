package com.npucraft.mc2s.room;

import java.util.List;

import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.checkerframework.checker.units.qual.radians;

import com.npucraft.mc2s.MC2S;
import com.npucraft.mc2s.util.LoggerTool;
import com.npucraft.mc2s.util.MessageTool;

public abstract class Room {
    protected String name;
    protected RoomType type;
    protected World world;
    protected Location lobby;
    protected GameStage stage;
    protected List<Player> Players;
    protected List<Player> Spectators;

    public Room(String name, RoomType type, World world, Location lobby) 
    {
        this.name = name;
        this.type = type;
        this.world = world;
        this.lobby = lobby;
        this.stage = GameStage.Waiting;
        world.setPVP(false);

        world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
        world.setGameRule(GameRule.DO_MOB_SPAWNING, false);
        world.setGameRule(GameRule.DO_WEATHER_CYCLE, false);
        world.setGameRule(GameRule.KEEP_INVENTORY, false);
        world.setGameRule(GameRule.DO_IMMEDIATE_RESPAWN, true);
        world.setGameRule(GameRule.SHOW_DEATH_MESSAGES, false);
        world.setGameRule(GameRule.NATURAL_REGENERATION, true);

        world.setTime(12000);
        world.setDifficulty(Difficulty.PEACEFUL);
        world.setClearWeatherDuration(888);
    }

    public boolean hasPlayer(Player player) {
        return Players.contains(player);
    }

    public void start() {
        if (stage == GameStage.Waiting) {
            stage = GameStage.Running;
            world.setPVP(true);
            world.setGameRule(GameRule.NATURAL_REGENERATION, false);

            Players.forEach(p -> {
                p.setGameMode(GameMode.SURVIVAL);
            });

            Spectators.forEach(p -> {
                p.setGameMode(GameMode.SPECTATOR);
            });

            gameStart();
            LoggerTool.roomLog(name, "game start");
        }
        else {
            LoggerTool.roomLog(name, "game has been started");
        }
    }

    public void stop() {
        if (stage == GameStage.Running) {
            stage = GameStage.Waiting;
            world.setPVP(false);
            world.setGameRule(GameRule.NATURAL_REGENERATION, false);
            world.getPlayers().forEach(p -> {
                p.setGameMode(GameMode.SURVIVAL);
                p.teleport(lobby);
            });
            gameStop();
            LoggerTool.roomLog(name, "game stop");
        }
        else {
            LoggerTool.roomLog(name, "game has been stopped");
        }
    }

    public abstract void gameStart();
    public abstract void gameStop();

    public World getWorld() {return this.world;}
    public List<Player> getSpectators() {return this.Spectators;}
}

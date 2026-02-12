package com.npucraft.mc2s.room.bomb;

import java.net.http.WebSocket.Listener;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Random;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;

import com.npucraft.mc2s.MC2S;
import com.npucraft.mc2s.room.Room;
import com.npucraft.mc2s.room.RoomType;
import com.npucraft.mc2s.util.ListenerTool;
import com.npucraft.mc2s.util.MessageTool;

public class BombRoom extends Room {
    private Scoreboard scoreboard;
    private final static Random random = new Random();

    public enum Duty {
        T, CT
    }

    public enum Team {
        RED, BLUE
    }

    public enum RoundStage {
        Waiting, Buying, Fighting
    }

    private int roundTime;
    private int remainTime;

    private HashMap<Duty, List<Location>> DutySpawn;
    private HashMap<Team, List<Player>> Team2Player;
    private HashMap<Team, Duty> TeamDuty;
    private HashMap<Team, org.bukkit.scoreboard.Team> sTeam;

    public RoundStage roundStage;
    boolean bombPlanted;

    private BombGameListener bombGameListener;

    public BombRoom(String name, RoomType type, World world, Location lobby, List<Location> TSpawn,
            List<Location> CTSpawn, int roundTime) {
        super(name, type, world, lobby);
        DutySpawn = new HashMap<>();
        Team2Player = new HashMap<>();
        TeamDuty = new HashMap<>();
        sTeam = new HashMap<>();
        DutySpawn.put(Duty.CT, CTSpawn);
        DutySpawn.put(Duty.T, TSpawn);
        roundStage = RoundStage.Waiting;

        this.roundTime = roundTime;

        bombGameListener = new BombGameListener(this);
        ListenerTool.registerListener(bombGameListener);

    }

    @Override
    public void gameStart() {
        scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();
        for (Team team : Team.values()) {
            sTeam.put(team, scoreboard.registerNewTeam(team.toString()));
            sTeam.get(team).setColor(ChatColor.getByChar(team.toString()));
            sTeam.get(team).setAllowFriendlyFire(false);
        }

        int i = random.nextInt(1);
        TeamDuty.put(Team.RED, Duty.values()[i]);
        TeamDuty.put(Team.BLUE, Duty.values()[1 - i]);

    }

    @Override
    public void gameStop() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'gameStop'");
    }

    public void RoundStart() {
        roundStage = RoundStage.Buying;
        bombPlanted = false;

        for (Team team: Team.values()) {
            List<Location> available = new ArrayList<Location>(DutySpawn.get(TeamDuty.get(team)));
            Team2Player.get(team).forEach(p -> {
                p.setGameMode(GameMode.SURVIVAL);
                int ran = random.nextInt(available.size());
                p.teleport(available.get(ran));
                available.remove(ran);
            });
        }

        this.Players.forEach(p -> {
            MessageTool.sendPluginMessage(p, "当前为购买阶段，你有15秒的时间购买武器、道具");
            MessageTool.sendPluginMessage(p, "使用/buy打开购买菜单");
            p.sendTitle("购买阶段", "使用/buy打开购买菜单", 10, 12 * 20 - 70, 60);
        });

        for (int i = 1; i <= 3; i++) {
            Bukkit.getScheduler().scheduleSyncDelayedTask(MC2S.instance, () -> {
                this.Players.forEach(p -> {
                    p.sendTitle(String.format("%d", i), "", 1, 17, 2);
                    p.playSound(p, Sound.BLOCK_NOTE_BLOCK_HARP, 1, 16 - 2*i);
                });
            }, (15 - i) * 20);
        }
        Bukkit.getScheduler().scheduleSyncDelayedTask(MC2S.instance, () -> {
            roundStage = RoundStage.Fighting;
            remainTime = roundTime;
            Bukkit.getScheduler().runTaskTimer(MC2S.instance, () -> {
                remainTime -= 1;
                if (roundTime <= 0) {
                    
                }
            }, 20, 20);
        }, 15 * 20);


    }

    public void plantBomb() {
        if (!bombPlanted && roundStage == RoundStage.Fighting) {
            bombPlanted = true;
            
        }
    }

}

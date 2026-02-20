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
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Scoreboard;
import org.checkerframework.checker.units.qual.t;

import com.npucraft.mc2s.MC2S;
import com.npucraft.mc2s.room.GameStage;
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
    protected HashMap<Team, List<Player>> Team2Player;
    protected HashMap<Team, Duty> TeamDuty;
    private HashMap<Team, org.bukkit.scoreboard.Team> sTeam;
    private HashMap<Team, Integer> winNumber;

    public int roundCount;
    public RoundStage roundStage;
    boolean bombPlanted;

    private BukkitTask timerTask;

    private BombGameListener bombGameListener;

    public BombRoom(String name, RoomType type, World world, Location lobby, List<Location> TSpawn,
            List<Location> CTSpawn, int roundTime) {
        super(name, type, world, lobby);
        DutySpawn = new HashMap<>();
        Team2Player = new HashMap<>();
        TeamDuty = new HashMap<>();
        sTeam = new HashMap<>();
        winNumber = new HashMap<>();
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

        winNumber.clear();
        winNumber.put(Team.RED, 0);
        winNumber.put(Team.BLUE, 0);

        roundCount = 0;
        roundStart();
    }

    @Override
    public void gameStop() {
        bombPlanted = false;
        roundStage = RoundStage.Waiting;
        if (!timerTask.isCancelled()) {
            timerTask.cancel();
        }
    }

    public void roundStart() {
        roundCount++;
        roundStage = RoundStage.Buying;
        bombPlanted = false;
        // 传送至队伍出生点
        for (Team team : Team.values()) {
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
        // 回合开始前倒计时
        for (int i = 1; i <= 3; i++) {
            Bukkit.getScheduler().scheduleSyncDelayedTask(MC2S.instance, () -> {
                this.Players.forEach(p -> {
                    p.sendTitle(String.format("%d", i), "", 1, 17, 2);
                    p.playSound(p, Sound.BLOCK_NOTE_BLOCK_HARP, 1, 16 - 2 * i);
                });
            }, (15 - i) * 20);
        }

        // 回合计时器
        Bukkit.getScheduler().scheduleSyncDelayedTask(MC2S.instance, () -> {
            roundStage = RoundStage.Fighting;
            remainTime = roundTime;
            timerTask = Bukkit.getScheduler().runTaskTimer(MC2S.instance, () -> {
                remainTime -= 1;
                if (roundTime <= 0 && !bombPlanted) {
                    win(Duty.CT);
                    timerTask.cancel();
                }
            }, 20, 20);
        }, 15 * 20);
    }

    public void win(Duty duty) {
        for (Team team : Team.values()) {
            if (TeamDuty.get(team) == duty) {
                winNumber.compute(team, (k, v) -> v + 1);

                Players.forEach(p -> {
                    MessageTool.sendPluginMessage(p, String.format("本回合%s获胜", duty.toString()));
                });
                Spectators.forEach(p -> {
                    MessageTool.sendPluginMessage(p, String.format("本回合%s获胜", duty.toString()));
                });

                if (roundCount <= 30) {

                    if (winNumber.get(team) >= 16) {
                        Players.forEach(p -> {
                            MessageTool.sendPluginMessage(p, String.format("本局Team %s获胜", team.toString()));
                        });
                        Spectators.forEach(p -> {
                            MessageTool.sendPluginMessage(p, String.format("本局Team %s获胜", team.toString()));
                        });
                        stop();
                        return;
                    }

                    Bukkit.getScheduler().runTaskLater(MC2S.instance, () -> {
                        if (roundCount == 15) {
                            world.getPlayers().forEach(p -> {
                                MessageTool.sendPluginMessage(p, "攻防交换");
                            });

                            // swap
                            Duty swap = TeamDuty.get(Team.RED);
                            TeamDuty.replace(Team.RED, TeamDuty.get(Team.BLUE));
                            TeamDuty.replace(Team.BLUE, swap);
                        }
                        roundStart();
                    }, 3 * 20);
                } else {
                    if (winNumber.get(team) - (roundCount / 6) * 6 >= 4) {
                        Players.forEach(p -> {
                            MessageTool.sendPluginMessage(p, String.format("本局Team %s获胜", team.toString()));
                        });
                        Spectators.forEach(p -> {
                            MessageTool.sendPluginMessage(p, String.format("本局Team %s获胜", team.toString()));
                        });
                        stop();
                        return;
                    }

                    Bukkit.getScheduler().runTaskLater(MC2S.instance, () -> {
                        if (roundCount % 3 == 0) {
                            // swap
                            Duty swap = TeamDuty.get(Team.RED);
                            TeamDuty.replace(Team.RED, TeamDuty.get(Team.BLUE));
                            TeamDuty.replace(Team.BLUE, swap);
                        }
                        roundStart();
                    }, 3 * 20);

                }

            }
        }
    }

    public void plantBomb() {
        if (!bombPlanted && roundStage == RoundStage.Fighting) {
            bombPlanted = true;
            timerTask.cancel();
            world.getPlayers().forEach(p -> {
                MessageTool.sendPluginMessage(p, "炸弹已被安放");
            });
        }
    }

    

}

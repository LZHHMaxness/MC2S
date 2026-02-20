package com.npucraft.mc2s.room.bomb;

import java.util.List;
import java.util.regex.MatchResult;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.KeyedBossBar;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Damageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.TNTPrimeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerVelocityEvent;
import org.bukkit.scheduler.BukkitTask;
import org.checkerframework.checker.units.qual.t;

import com.npucraft.mc2s.MC2S;
import com.npucraft.mc2s.room.GameStage;
import com.npucraft.mc2s.room.bomb.BombRoom.Duty;
import com.npucraft.mc2s.room.bomb.BombRoom.RoundStage;
import com.npucraft.mc2s.room.bomb.BombRoom.Team;
import com.npucraft.mc2s.util.MessageTool;

public class BombGameListener implements Listener {

    private BombRoom room;
    private Player bombPlanter;
    private boolean planting;
    private int plantTickCost = 120;
    private int remainPlantTick;
    private BukkitTask plantingTask;
    private final static NamespacedKey bossBarKey = new NamespacedKey(MC2S.instance, "BombBossBarKey");
    private KeyedBossBar keyedBossBar;
    private TNTPrimed tnt;
    private int tntTime = 800;
    private BukkitTask freshTask;

    public BombGameListener(BombRoom room) {
        this.room = room;
        planting = false;
        keyedBossBar = Bukkit.getBossBar(bossBarKey);
        keyedBossBar.removeAll();
        keyedBossBar.setColor(BarColor.PINK);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onMoving(PlayerVelocityEvent event) {
        if (room.roundStage != RoundStage.Buying)
            return;
        Player player = event.getPlayer();
        World world = player.getWorld();
        if (world != room.getWorld())
            return;
        if (room.getSpectators().contains(player))
            return;
        event.setCancelled(true);
    }

    @EventHandler
    public void onPlantingBomb(PlayerInteractEvent event) {
        if (room.roundStage != RoundStage.Fighting)
            return;
        if (event.getMaterial() != Material.TNT)
            return;
        if (planting)
            return;
        bombPlanter = event.getPlayer();
        World world = bombPlanter.getWorld();
        if (world != room.getWorld())
            return;
        // TODO:检测安装位置是否合法
        planting = true;

        MessageTool.sendPluginMessage(bombPlanter, "开始安放TNT，移动将打断安放进程");
        remainPlantTick = plantTickCost;

        keyedBossBar.setProgress(1.0);
        keyedBossBar.setTitle("TNT安放中，请勿移动或切换武器");
        keyedBossBar.setColor(BarColor.PINK);
        keyedBossBar.addPlayer(bombPlanter);

        plantingTask = Bukkit.getScheduler().runTaskTimer(MC2S.instance, () -> {
            remainPlantTick--;
            keyedBossBar.setProgress(remainPlantTick / (double) plantTickCost);

            if (planting && remainPlantTick <= 0) {
                planting = false;
                tnt = world.createEntity(bombPlanter.getLocation(), TNTPrimed.class);
                tnt.setSource(bombPlanter);
                tnt.setFuseTicks(tntTime);
                tnt.setYield(0.0f);
                tnt.setIsIncendiary(false);

                bombPlanter.getInventory().remove(Material.TNT);

                keyedBossBar.removeAll();
                keyedBossBar.setTitle("TNT已安放");
                world.getPlayers().forEach(p -> {
                    keyedBossBar.addPlayer(p);
                });

                room.plantBomb();

                freshTask = Bukkit.getScheduler().runTaskTimer(MC2S.instance, () -> {
                    if (tnt.isDead()) {
                        keyedBossBar.removeAll();
                        freshTask.cancel();
                    }
                    int tntFuseTicks = tnt.getFireTicks();
                    keyedBossBar.setProgress(tntFuseTicks / (double) tntTime);
                    if (tntFuseTicks <= 200) {
                        keyedBossBar.setColor(BarColor.RED);
                    }
                }, 1, 1);

                plantingTask.cancel();
            }
        }, 1, 1);
    }

    private void cancelPlanting() {
        if (!plantingTask.isCancelled()) {
            keyedBossBar.removeAll();
            planting = false;
            plantingTask.cancel();
        }
    }

    @EventHandler
    public void onMovingInPlanting(PlayerVelocityEvent event) {
        Player p = event.getPlayer();
        if (planting && p == bombPlanter) {
            cancelPlanting();
        }
    }

    @EventHandler
    public void onItemHeld(PlayerItemHeldEvent event) {
        Player p = event.getPlayer();
        if (planting && p == bombPlanter && event.getNewSlot() != 6) {
            cancelPlanting();
        }
    }

    @EventHandler
    public void onTNTExplode(EntityExplodeEvent event) {
        Entity entity = event.getEntity();
        if (entity.getWorld() != room.getWorld()) {
            return;
        }
        if (entity instanceof TNTPrimed) {
            entity.getNearbyEntities(10, 10, 10).forEach(p -> {
                if (p instanceof Player player) {
                    player.damage(666);
                }
            });
        }
    }

    // 仅T可捡起TNT
    @EventHandler
    public void onPickUpTNT(EntityPickupItemEvent event) {
        LivingEntity livingEntity = event.getEntity();
        World world = livingEntity.getWorld();
        if (world != room.getWorld())
            return;
        if (event.getItem().getItemStack().getType() != Material.TNT)
            return;
        if (room.stage != GameStage.Running) {
            return;
        }
        if (livingEntity instanceof Player player) {
            if (room.hasPlayer(player)) {
                for (Team team : Team.values()) {
                    if (room.TeamDuty.get(team) == Duty.T) {
                        if (!room.Team2Player.get(team).contains(player)) {
                            event.setCancelled(true);
                        }
                    }
                }
            }
        }
    }

    // 刀、剪刀不可掉落
    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        World world = player.getWorld();
        if (world != room.getWorld()) {
            return;
        }
        if (room.stage != GameStage.Running) {
            return;
        }
        if (room.hasPlayer(player)) {
            Material material = event.getItemDrop().getItemStack().getType();
            if (material == Material.DIAMOND_SWORD && material == Material.SHEARS) {
                event.setCancelled(true);
            }
        }
    }

    // CT方拆弹
    @EventHandler
    public void onInteractTNT(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        World world = player.getWorld();
        if (world != room.getWorld()) {
            return;
        }
        if (room.stage != GameStage.Running) {
            return;
        }
        if (event.getRightClicked() instanceof TNTPrimed tnt) {
            if (planting) {
                
            }
        }
    }

}

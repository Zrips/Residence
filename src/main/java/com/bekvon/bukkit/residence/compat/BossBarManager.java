package com.bekvon.bukkit.residence.compat;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Bukkit;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

import com.bekvon.bukkit.residence.Residence;
import com.bekvon.bukkit.residence.compat.Schedulers.CMIScheduler;

public final class BossBarManager implements Listener {

    private static final BossBarManager INSTANCE = new BossBarManager();
    private final Map<UUID, Map<String, BossBarInfo>> activeBars = new ConcurrentHashMap<>();

    private BossBarManager() {
    }

    public static BossBarManager getInstance() {
        return INSTANCE;
    }

    public BossBarInfo getBossBar(Player player, String name) {
        if (player == null || name == null)
            return null;
        Map<String, BossBarInfo> bars = activeBars.get(player.getUniqueId());
        return bars == null ? null : bars.get(name);
    }

    public void addBossBar(Player player, BossBarInfo info) {
        if (player == null || !player.isOnline() || info == null)
            return;
        Plugin plugin = Residence.getInstance();
        Runnable apply = () -> addBossBarInternal(player, info, plugin);
        if (plugin != null && plugin.isEnabled()) {
            CMIScheduler.runAtEntity(plugin, player, apply);
        } else {
            apply.run();
        }
    }

    private void addBossBarInternal(Player player, BossBarInfo info, Plugin plugin) {
        if (!player.isOnline())
            return;
        String barName = info.getNameOfBar();
        Map<String, BossBarInfo> bars = activeBars.computeIfAbsent(player.getUniqueId(), k -> new ConcurrentHashMap<>());
        BossBarInfo old = bars.get(barName);
        if (old != null && old != info) {
            old.remove();
        }
        BossBar bar = info.getBukkitBar();
        if (bar == null) {
            bar = Bukkit.createBossBar(info.getTitleOfBar(), info.getColor(), info.getStyle());
            info.attachBukkitBar(bar);
        } else {
            bar.setTitle(info.getTitleOfBar());
            bar.setColor(info.getColor());
            bar.setStyle(info.getStyle());
        }
        bar.setProgress(info.getPercentage());
        if (!bar.getPlayers().contains(player)) {
            bar.addPlayer(player);
        }
        bar.setVisible(true);
        bars.put(barName, info);

        if (plugin != null && plugin.isEnabled()) {
            if (info.getAdjustPerc() != 0.0) {
                final int period = Math.max(1, info.getAutoIntervalTicks());
                info.setAutoTask(CMIScheduler.scheduleSyncRepeatingTask(plugin, () -> {
                    CMIScheduler.runAtEntity(plugin, player, () -> {
                        if (!player.isOnline()) {
                            removeBossBar(player, info);
                            return;
                        }
                        info.updateCycle();
                        info.setPercentage(info.getPercentage() + info.getAdjustPerc());
                    });
                }, period, period));
            }
            if (info.getKeepForTicks() > 0) {
                info.setExpiryTask(CMIScheduler.runTaskLater(plugin, () ->
                        CMIScheduler.runAtEntity(plugin, player, () -> removeBossBar(player, info)), info.getKeepForTicks()));
            }
        }
    }

    public void removeBossBar(Player player, String name) {
        if (player == null || name == null)
            return;
        Map<String, BossBarInfo> bars = activeBars.get(player.getUniqueId());
        if (bars == null)
            return;
        BossBarInfo info = bars.remove(name);
        if (info != null) {
            info.remove();
        }
        if (bars.isEmpty()) {
            activeBars.remove(player.getUniqueId());
        }
    }

    public void removeBossBar(Player player, BossBarInfo info) {
        if (info == null)
            return;
        if (player != null) {
            Map<String, BossBarInfo> bars = activeBars.get(player.getUniqueId());
            if (bars != null && bars.remove(info.getNameOfBar(), info)) {
                info.remove();
                if (bars.isEmpty()) {
                    activeBars.remove(player.getUniqueId());
                }
            }
        } else {
            info.remove();
        }
    }

    public void clearAll() {
        for (Map<String, BossBarInfo> map : activeBars.values()) {
            for (BossBarInfo info : map.values()) {
                info.remove();
            }
        }
        activeBars.clear();
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Map<String, BossBarInfo> bars = activeBars.remove(event.getPlayer().getUniqueId());
        if (bars != null) {
            for (BossBarInfo info : bars.values()) {
                info.remove();
            }
        }
    }
}

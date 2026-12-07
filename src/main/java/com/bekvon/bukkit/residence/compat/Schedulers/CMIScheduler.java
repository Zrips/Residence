package com.bekvon.bukkit.residence.compat.Schedulers;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

public final class CMIScheduler {

    private CMIScheduler() {
    }

    public static CMITask runTask(Plugin plugin, Runnable runnable) {
        if (plugin == null || !plugin.isEnabled()) {
            CMITask t = new CMITask((io.papermc.paper.threadedregions.scheduler.ScheduledTask) null);
            t.setCompletion(CompletableFuture.completedFuture(null));
            return t;
        }
        CompletableFuture<Void> future = new CompletableFuture<>();
        Runnable wrapped = () -> {
            try {
                runnable.run();
                future.complete(null);
            } catch (Throwable ex) {
                future.completeExceptionally(ex);
            }
        };
        CMITask t;
        try {
            t = new CMITask(Bukkit.getGlobalRegionScheduler().run(plugin, task -> wrapped.run()));
        } catch (Throwable ignored) {
            t = new CMITask(Bukkit.getScheduler().runTask(plugin, wrapped));
        }
        t.setCompletion(future);
        return t;
    }

    public static CMITask runTaskLater(Plugin plugin, Runnable runnable, long delayTicks) {
        if (plugin == null || !plugin.isEnabled()) {
            return new CMITask((io.papermc.paper.threadedregions.scheduler.ScheduledTask) null);
        }
        long delay = Math.max(1L, delayTicks);
        try {
            return new CMITask(Bukkit.getGlobalRegionScheduler().runDelayed(plugin, task -> runnable.run(), delay));
        } catch (Throwable ignored) {
            return new CMITask(Bukkit.getScheduler().runTaskLater(plugin, runnable, delay));
        }
    }

    public static CMITask scheduleSyncRepeatingTask(Plugin plugin, Runnable runnable, long delayTicks, long periodTicks) {
        if (plugin == null || !plugin.isEnabled()) {
            return new CMITask((io.papermc.paper.threadedregions.scheduler.ScheduledTask) null);
        }
        long delay = Math.max(1L, delayTicks);
        long period = Math.max(1L, periodTicks);
        try {
            return new CMITask(Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, task -> runnable.run(), delay, period));
        } catch (Throwable ignored) {
            return new CMITask(Bukkit.getScheduler().runTaskTimer(plugin, runnable, delay, period));
        }
    }

    public static CompletableFuture<Void> runTaskAsynchronously(Plugin plugin, Runnable runnable) {
        CompletableFuture<Void> future = new CompletableFuture<>();
        if (plugin == null || !plugin.isEnabled()) {
            future.complete(null);
            return future;
        }
        Runnable wrapped = () -> {
            try {
                runnable.run();
                future.complete(null);
            } catch (Throwable t) {
                future.completeExceptionally(t);
            }
        };
        try {
            Bukkit.getAsyncScheduler().runNow(plugin, task -> wrapped.run());
        } catch (Throwable ignored) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, wrapped);
        }
        return future;
    }

    public static CMITask runLaterAsync(Plugin plugin, Runnable runnable, long delayTicks) {
        if (plugin == null || !plugin.isEnabled()) {
            return new CMITask((io.papermc.paper.threadedregions.scheduler.ScheduledTask) null);
        }
        long delayMs = Math.max(1L, delayTicks * 50L);
        try {
            return new CMITask(Bukkit.getAsyncScheduler().runDelayed(plugin, task -> runnable.run(), delayMs, TimeUnit.MILLISECONDS));
        } catch (Throwable ignored) {
            return new CMITask(Bukkit.getScheduler().runTaskLaterAsynchronously(plugin, runnable, Math.max(1L, delayTicks)));
        }
    }

    public static CMITask runTimerAsync(Plugin plugin, Runnable runnable, long delayTicks, long periodTicks) {
        if (plugin == null || !plugin.isEnabled()) {
            return new CMITask((io.papermc.paper.threadedregions.scheduler.ScheduledTask) null);
        }
        long delayMs = Math.max(1L, delayTicks * 50L);
        long periodMs = Math.max(50L, periodTicks * 50L);
        try {
            return new CMITask(Bukkit.getAsyncScheduler().runAtFixedRate(plugin, task -> runnable.run(), delayMs, periodMs, TimeUnit.MILLISECONDS));
        } catch (Throwable ignored) {
            return new CMITask(Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, runnable, Math.max(1L, delayTicks), Math.max(1L, periodTicks)));
        }
    }

    public static CompletableFuture<Void> runAtLocation(Plugin plugin, Location loc, Runnable runnable) {
        if (loc == null || loc.getWorld() == null) {
            CompletableFuture<Void> f = new CompletableFuture<>();
            f.complete(null);
            return f;
        }
        return runAtLocation(plugin, loc.getWorld(), loc.getBlockX() >> 4, loc.getBlockZ() >> 4, runnable);
    }

    public static CompletableFuture<Void> runAtLocation(Plugin plugin, World world, int chunkX, int chunkZ, Runnable runnable) {
        CompletableFuture<Void> future = new CompletableFuture<>();
        if (plugin == null || !plugin.isEnabled() || world == null) {
            future.complete(null);
            return future;
        }
        Runnable wrapped = () -> {
            try {
                runnable.run();
                future.complete(null);
            } catch (Throwable t) {
                future.completeExceptionally(t);
            }
        };
        try {
            Bukkit.getRegionScheduler().execute(plugin, world, chunkX, chunkZ, wrapped);
        } catch (Throwable ignored) {
            Bukkit.getScheduler().runTask(plugin, wrapped);
        }
        return future;
    }

    public static CMITask runAtLocationLater(Plugin plugin, Location loc, Runnable runnable, long delayTicks) {
        if (plugin == null || !plugin.isEnabled() || loc == null || loc.getWorld() == null) {
            return new CMITask((io.papermc.paper.threadedregions.scheduler.ScheduledTask) null);
        }
        long delay = Math.max(1L, delayTicks);
        try {
            return new CMITask(Bukkit.getRegionScheduler().runDelayed(plugin, loc, task -> runnable.run(), delay));
        } catch (Throwable ignored) {
            return new CMITask(Bukkit.getScheduler().runTaskLater(plugin, runnable, delay));
        }
    }

    public static CompletableFuture<CMITaskResult> runAtEntity(Plugin plugin, Entity entity, Runnable runnable) {
        CompletableFuture<CMITaskResult> future = new CompletableFuture<>();
        if (plugin == null || !plugin.isEnabled() || entity == null) {
            future.complete(CMITaskResult.FAIL);
            return future;
        }
        Runnable wrapped = () -> {
            try {
                runnable.run();
                future.complete(CMITaskResult.SUCCESS);
            } catch (Throwable t) {
                future.complete(CMITaskResult.FAIL);
            }
        };
        try {
            boolean scheduled = entity.getScheduler().execute(plugin, wrapped, () -> future.complete(CMITaskResult.CANCELLED), 0L);
            if (!scheduled) {
                future.complete(CMITaskResult.CANCELLED);
            }
        } catch (Throwable ignored) {
            Bukkit.getScheduler().runTask(plugin, wrapped);
        }
        return future;
    }
}

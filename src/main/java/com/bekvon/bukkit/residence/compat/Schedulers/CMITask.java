package com.bekvon.bukkit.residence.compat.Schedulers;

import java.util.concurrent.CompletableFuture;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.scheduler.BukkitTask;

public class CMITask {
    private final ScheduledTask scheduledTask;
    private final BukkitTask bukkitTask;
    private CompletableFuture<Void> completion;

    public CMITask(ScheduledTask scheduledTask) {
        this.scheduledTask = scheduledTask;
        this.bukkitTask = null;
    }

    public CMITask(BukkitTask bukkitTask) {
        this.scheduledTask = null;
        this.bukkitTask = bukkitTask;
    }

    void setCompletion(CompletableFuture<Void> completion) {
        this.completion = completion;
    }

    public void join() {
        if (completion != null) {
            completion.join();
        }
    }

    public void cancel() {
        try {
            if (scheduledTask != null) {
                scheduledTask.cancel();
            } else if (bukkitTask != null) {
                bukkitTask.cancel();
            }
        } catch (Throwable ignored) {
        }
        if (completion != null && !completion.isDone()) {
            completion.cancel(false);
        }
    }

    public boolean isCancelled() {
        if (scheduledTask != null)
            return scheduledTask.isCancelled();
        if (bukkitTask != null)
            return bukkitTask.isCancelled();
        return true;
    }
}

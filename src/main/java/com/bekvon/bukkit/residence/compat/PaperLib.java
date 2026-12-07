package com.bekvon.bukkit.residence.compat;

import java.util.concurrent.CompletableFuture;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;

import com.bekvon.bukkit.residence.Residence;
import com.bekvon.bukkit.residence.compat.Schedulers.CMIScheduler;

public final class PaperLib {
    private PaperLib() {
    }

    public static CompletableFuture<CMIChunkSnapShot> getSnapshot(Location loc, boolean generate, boolean biomeData) {
        if (loc == null || loc.getWorld() == null) {
            return CompletableFuture.completedFuture(null);
        }
        int cx = loc.getBlockX() >> 4;
        int cz = loc.getBlockZ() >> 4;
        CompletableFuture<Chunk> chunkFuture;
        try {
            chunkFuture = loc.getWorld().getChunkAtAsync(cx, cz, generate);
        } catch (NoSuchMethodError | UnsupportedOperationException err) {
            CompletableFuture<CMIChunkSnapShot> fallback = new CompletableFuture<>();
            Runnable syncLoad = () -> {
                try {
                    CMIChunkSnapShot snap = new CMIChunkSnapShot(loc.getWorld());
                    if (generate || loc.getWorld().isChunkLoaded(cx, cz)) {
                        Chunk chunk = loc.getWorld().getChunkAt(cx, cz);
                        snap.setSnapshot(chunk.getChunkSnapshot(true, biomeData, false));
                    }
                    fallback.complete(snap);
                } catch (Throwable t) {
                    fallback.completeExceptionally(t);
                }
            };
            if (Bukkit.isPrimaryThread() || Residence.getInstance() == null || !Residence.getInstance().isEnabled()) {
                syncLoad.run();
            } else {
                CMIScheduler.runAtLocation(Residence.getInstance(), loc, syncLoad);
            }
            return fallback;
        }
        return chunkFuture.thenCompose(chunk -> {
            CompletableFuture<CMIChunkSnapShot> out = new CompletableFuture<>();
            Runnable capture = () -> {
                try {
                    CMIChunkSnapShot snap = new CMIChunkSnapShot(loc.getWorld());
                    if (chunk != null) {
                        snap.setSnapshot(chunk.getChunkSnapshot(true, biomeData, false));
                    }
                    out.complete(snap);
                } catch (Throwable t) {
                    out.completeExceptionally(t);
                }
            };
            Residence plugin = Residence.getInstance();
            if (plugin != null && plugin.isEnabled()) {
                CMIScheduler.runAtLocation(plugin, loc, capture);
            } else {
                capture.run();
            }
            return out;
        });
    }
}

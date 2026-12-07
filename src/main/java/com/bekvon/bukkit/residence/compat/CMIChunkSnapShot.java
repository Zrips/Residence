package com.bekvon.bukkit.residence.compat;

import org.bukkit.ChunkSnapshot;
import org.bukkit.Material;
import org.bukkit.World;

public class CMIChunkSnapShot {
    private final World world;
    private ChunkSnapshot snapshot;

    public CMIChunkSnapShot(World world) {
        this.world = world;
    }

    public World getWorld() {
        return world;
    }

    public ChunkSnapshot getSnapshot() {
        return snapshot;
    }

    public void setSnapshot(ChunkSnapshot snapshot) {
        this.snapshot = snapshot;
    }

    public Material getBlockType(int x, int y, int z) {
        if (snapshot == null)
            return Material.AIR;
        return snapshot.getBlockType(x & 15, y, z & 15);
    }

    public int getHighestBlockYAt(int x, int z) {
        if (snapshot == null)
            return 0;
        return snapshot.getHighestBlockYAt(x & 15, z & 15);
    }
}

package com.bekvon.bukkit.residence.compat;

import org.bukkit.Bukkit;
import org.bukkit.World;

public class CMIWorld {

    private final World world;

    public CMIWorld(World world) {
        this.world = world;
    }

    public World getWorld() {
        return world;
    }

    public java.util.UUID getUUID() {
        return world != null ? world.getUID() : null;
    }

    public static int getMinHeight(CMIWorld world) {
        return getMinHeight(world != null ? world.getWorld() : null);
    }

    public static int getMaxHeight(CMIWorld world) {
        return getMaxHeight(world != null ? world.getWorld() : null);
    }

    public static int getMinHeight(World world) {
        return world != null ? world.getMinHeight() : -64;
    }

    public static int getMaxHeight(World world) {
        return world != null ? world.getMaxHeight() : 320;
    }

    public static World getWorld(String name) {
        if (name == null || name.isEmpty())
            return null;
        World exact = Bukkit.getWorld(name);
        if (exact != null)
            return exact;
        for (World w : Bukkit.getWorlds()) {
            if (w.getName().equalsIgnoreCase(name))
                return w;
        }
        return null;
    }
}

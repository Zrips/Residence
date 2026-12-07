package com.bekvon.bukkit.residence.compat;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.util.Vector;

public class CMIBlockWorldArea {
    private World world;
    private String worldName;
    protected CMIVectorInt3D highPoints;
    protected CMIVectorInt3D lowPoints;

    public CMIBlockWorldArea() {
    }

    public CMIBlockWorldArea(Location startLoc, Location endLoc) {
        if (startLoc != null) {
            this.world = startLoc.getWorld();
            this.worldName = world != null ? world.getName() : null;
        }
        if (startLoc != null && endLoc != null) {
            setBounds(startLoc.getBlockX(), startLoc.getBlockY(), startLoc.getBlockZ(),
                    endLoc.getBlockX(), endLoc.getBlockY(), endLoc.getBlockZ());
        }
    }

    public CMIBlockWorldArea(World world, Vector startLoc, Vector endLoc) {
        this.world = world;
        this.worldName = world != null ? world.getName() : null;
        if (startLoc != null && endLoc != null) {
            setBounds(startLoc.getBlockX(), startLoc.getBlockY(), startLoc.getBlockZ(),
                    endLoc.getBlockX(), endLoc.getBlockY(), endLoc.getBlockZ());
        }
    }

    public CMIBlockWorldArea(World world, CMIVectorInt3D startLoc, CMIVectorInt3D endLoc) {
        this.world = world;
        this.worldName = world != null ? world.getName() : null;
        if (startLoc != null && endLoc != null) {
            setBounds(startLoc.getX(), startLoc.getY(), startLoc.getZ(),
                    endLoc.getX(), endLoc.getY(), endLoc.getZ());
        }
    }

    public CMIBlockWorldArea(CMIVectorInt3D startLoc, CMIVectorInt3D endLoc) {
        if (startLoc != null && endLoc != null) {
            setBounds(startLoc.getX(), startLoc.getY(), startLoc.getZ(),
                    endLoc.getX(), endLoc.getY(), endLoc.getZ());
        }
    }

    private void setBounds(int x1, int y1, int z1, int x2, int y2, int z2) {
        this.lowPoints = new CMIVectorInt3D(Math.min(x1, x2), Math.min(y1, y2), Math.min(z1, z2));
        this.highPoints = new CMIVectorInt3D(Math.max(x1, x2), Math.max(y1, y2), Math.max(z1, z2));
    }

    private World getBukkitWorld() {
        if (world == null && worldName != null) {
            world = Bukkit.getWorld(worldName);
        }
        return world;
    }

    public CMIWorld getWorld() {
        return new CMIWorld(getBukkitWorld());
    }

    public String getWorldName() {
        if (worldName == null && world != null) {
            worldName = world.getName();
        }
        return worldName;
    }

    public CMIVectorInt3D getLowVector() {
        return lowPoints;
    }

    public CMIVectorInt3D getHighVector() {
        return highPoints;
    }

    public CMIVectorInt3D getLowPoint() {
        return lowPoints;
    }

    public CMIVectorInt3D getHighPoint() {
        return highPoints;
    }

    public Location getLowLocation() {
        return lowPoints == null ? null : new Location(getBukkitWorld(), lowPoints.getX(), lowPoints.getY(), lowPoints.getZ());
    }

    public Location getHighLocation() {
        return highPoints == null ? null : new Location(getBukkitWorld(), highPoints.getX(), highPoints.getY(), highPoints.getZ());
    }

    public void setLowLocation(Location loc) {
        if (loc != null) {
            this.world = loc.getWorld();
            this.worldName = world != null ? world.getName() : this.worldName;
            this.lowPoints = new CMIVectorInt3D(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
            if (this.highPoints != null)
                setBounds(this.lowPoints.getX(), this.lowPoints.getY(), this.lowPoints.getZ(),
                        this.highPoints.getX(), this.highPoints.getY(), this.highPoints.getZ());
        }
    }

    public void setHighLocation(Location loc) {
        if (loc != null) {
            this.world = loc.getWorld();
            this.worldName = world != null ? world.getName() : this.worldName;
            this.highPoints = new CMIVectorInt3D(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
            if (this.lowPoints != null)
                setBounds(this.lowPoints.getX(), this.lowPoints.getY(), this.lowPoints.getZ(),
                        this.highPoints.getX(), this.highPoints.getY(), this.highPoints.getZ());
        }
    }

    public int getXSize() {
        return highPoints.getX() - lowPoints.getX() + 1;
    }

    public int getYSize() {
        return highPoints.getY() - lowPoints.getY() + 1;
    }

    public int getZSize() {
        return highPoints.getZ() - lowPoints.getZ() + 1;
    }

    public long getSize() {
        return (long) getXSize() * (long) getYSize() * (long) getZSize();
    }

    public boolean containsBlock(int x, int y, int z) {
        if (lowPoints == null || highPoints == null)
            return false;
        return x >= lowPoints.getX() && x <= highPoints.getX()
                && y >= lowPoints.getY() && y <= highPoints.getY()
                && z >= lowPoints.getZ() && z <= highPoints.getZ();
    }

    public boolean containsLoc(Location loc) {
        if (loc == null)
            return false;
        if (loc.getWorld() != null && getWorldName() != null && !loc.getWorld().getName().equalsIgnoreCase(getWorldName()))
            return false;
        return containsBlock(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
    }

    public boolean containsLoc(Vector vec) {
        return vec != null && containsBlock(vec.getBlockX(), vec.getBlockY(), vec.getBlockZ());
    }

    public boolean containsLoc(CMIVectorInt3D vec) {
        return vec != null && containsBlock(vec.getX(), vec.getY(), vec.getZ());
    }

    public boolean isAreaWithinArea(CMIBlockWorldArea other) {
        if (other == null || lowPoints == null || highPoints == null || other.lowPoints == null || other.highPoints == null)
            return false;
        return lowPoints.getX() >= other.lowPoints.getX()
                && highPoints.getX() <= other.highPoints.getX()
                && lowPoints.getY() >= other.lowPoints.getY()
                && highPoints.getY() <= other.highPoints.getY()
                && lowPoints.getZ() >= other.lowPoints.getZ()
                && highPoints.getZ() <= other.highPoints.getZ();
    }

    @Override
    public CMIBlockWorldArea clone() {
        return new CMIBlockWorldArea(getBukkitWorld(), lowPoints != null ? lowPoints.clone() : null, highPoints != null ? highPoints.clone() : null);
    }
}

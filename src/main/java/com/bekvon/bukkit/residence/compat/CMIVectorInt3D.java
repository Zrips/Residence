package com.bekvon.bukkit.residence.compat;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.util.Vector;

public class CMIVectorInt3D {
    private int x;
    private int y;
    private int z;

    public CMIVectorInt3D() {
    }

    public CMIVectorInt3D(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public CMIVectorInt3D(double x, double y, double z) {
        this.x = (int) Math.floor(x);
        this.y = (int) Math.floor(y);
        this.z = (int) Math.floor(z);
    }

    public CMIVectorInt3D(Vector vec) {
        if (vec != null) {
            this.x = vec.getBlockX();
            this.y = vec.getBlockY();
            this.z = vec.getBlockZ();
        }
    }

    public CMIVectorInt3D(Location loc) {
        if (loc != null) {
            this.x = loc.getBlockX();
            this.y = loc.getBlockY();
            this.z = loc.getBlockZ();
        }
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getZ() {
        return z;
    }

    public int getBlockX() {
        return x;
    }

    public int getBlockY() {
        return y;
    }

    public int getBlockZ() {
        return z;
    }

    public CMIVectorInt3D setX(int x) {
        this.x = x;
        return this;
    }

    public CMIVectorInt3D setY(int y) {
        this.y = y;
        return this;
    }

    public CMIVectorInt3D setZ(int z) {
        this.z = z;
        return this;
    }

    public CMIVectorInt3D add(CMIVectorInt3D other) {
        if (other != null) {
            this.x += other.x;
            this.y += other.y;
            this.z += other.z;
        }
        return this;
    }

    public Location toLocation(World world) {
        return new Location(world, x, y, z);
    }

    public Vector toVector() {
        return new Vector(x, y, z);
    }

    @Override
    public CMIVectorInt3D clone() {
        return new CMIVectorInt3D(x, y, z);
    }
}

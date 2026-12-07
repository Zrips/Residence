package com.bekvon.bukkit.residence.compat;

public class CMIVector3D {
    private double x;
    private double y;
    private double z;

    public CMIVector3D() {
    }

    public CMIVector3D(org.bukkit.util.Vector vec) {
        if (vec != null) {
            this.x = vec.getX();
            this.y = vec.getY();
            this.z = vec.getZ();
        }
    }

    public CMIVector3D(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getZ() {
        return z;
    }

    public CMIVector3D setX(double x) {
        this.x = x;
        return this;
    }

    public CMIVector3D setY(double y) {
        this.y = y;
        return this;
    }

    public CMIVector3D setZ(double z) {
        this.z = z;
        return this;
    }

    @Override
    public CMIVector3D clone() {
        return new CMIVector3D(x, y, z);
    }
}

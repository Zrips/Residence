package com.bekvon.bukkit.residence.compat;

import org.bukkit.Location;
import org.bukkit.util.Vector;

public class CMIBlockArea {
    protected CMIVectorInt3D highPoints;
    protected CMIVectorInt3D lowPoints;

    public CMIBlockArea(CMIVectorInt3D startLoc, CMIVectorInt3D endLoc) {
        if (startLoc != null && endLoc != null) {
            setBounds(startLoc.getX(), startLoc.getY(), startLoc.getZ(),
                    endLoc.getX(), endLoc.getY(), endLoc.getZ());
        }
    }

    public CMIBlockArea(Vector startLoc, Vector endLoc) {
        if (startLoc != null && endLoc != null) {
            setBounds(startLoc.getBlockX(), startLoc.getBlockY(), startLoc.getBlockZ(),
                    endLoc.getBlockX(), endLoc.getBlockY(), endLoc.getBlockZ());
        }
    }

    public CMIBlockArea(Location startLoc, Location endLoc) {
        if (startLoc != null && endLoc != null) {
            setBounds(startLoc.getBlockX(), startLoc.getBlockY(), startLoc.getBlockZ(),
                    endLoc.getBlockX(), endLoc.getBlockY(), endLoc.getBlockZ());
        }
    }

    private void setBounds(int x1, int y1, int z1, int x2, int y2, int z2) {
        this.lowPoints = new CMIVectorInt3D(Math.min(x1, x2), Math.min(y1, y2), Math.min(z1, z2));
        this.highPoints = new CMIVectorInt3D(Math.max(x1, x2), Math.max(y1, y2), Math.max(z1, z2));
    }

    public CMIVectorInt3D getLowPoint() {
        return lowPoints;
    }

    public CMIVectorInt3D getHighPoint() {
        return highPoints;
    }
}

package com.bekvon.bukkit.residence.compat;

public final class CMINumber {
    private CMINumber() {
    }

    public static int abs(int value) {
        return Math.abs(value);
    }

    public static long abs(long value) {
        return Math.abs(value);
    }

    public static double abs(double value) {
        return Math.abs(value);
    }

    public static int clamp(int value, int min) {
        return Math.max(min, value);
    }

    public static long clamp(long value, long min) {
        return Math.max(min, value);
    }

    public static double clamp(double value, double min) {
        return Math.max(min, value);
    }

    public static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public static long clamp(long value, long min, long max) {
        return Math.max(min, Math.min(max, value));
    }

    public static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}

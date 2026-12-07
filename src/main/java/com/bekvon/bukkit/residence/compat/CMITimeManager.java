package com.bekvon.bukkit.residence.compat;

public final class CMITimeManager {
    private CMITimeManager() {
    }

    public static String to24hourShort(long millis) {
        if (millis <= 0L)
            return "00:00:00";
        long totalSeconds = millis / 1000L;
        long hours = totalSeconds / 3600L;
        long minutes = (totalSeconds % 3600L) / 60L;
        long seconds = totalSeconds % 60L;
        return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }
}

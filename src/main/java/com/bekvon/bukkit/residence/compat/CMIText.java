package com.bekvon.bukkit.residence.compat;

public final class CMIText {
    private CMIText() {
    }

    public static String firstToUpperCase(String input) {
        if (input == null || input.isEmpty())
            return input;
        String lower = input.toLowerCase();
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }
}

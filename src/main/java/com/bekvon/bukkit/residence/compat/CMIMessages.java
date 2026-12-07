package com.bekvon.bukkit.residence.compat;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class CMIMessages {
    private CMIMessages() {
    }

    public static void sendMessage(CommandSender sender, String message) {
        if (sender == null || message == null)
            return;
        sender.sendMessage(CMIChatColor.translate(message));
    }

    public static void sendMessage(Player player, String message) {
        if (player == null || message == null)
            return;
        player.sendMessage(CMIChatColor.translate(message));
    }

    public static void consoleMessage(String message) {
        if (message == null)
            return;
        CommandSender console = Bukkit.getServer() != null ? Bukkit.getConsoleSender() : null;
        if (console != null) {
            console.sendMessage(CMIChatColor.translate(message));
        } else {
            System.out.println(CMIChatColor.stripColor(message));
        }
    }
}

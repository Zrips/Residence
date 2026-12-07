package com.bekvon.bukkit.residence.compat;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

public final class CMIActionBar {
    private CMIActionBar() {
    }

    public static void send(Player player, String message) {
        if (player == null || message == null)
            return;
        player.sendActionBar(LegacyComponentSerializer.legacySection().deserialize(CMIChatColor.translate(message)));
    }
}

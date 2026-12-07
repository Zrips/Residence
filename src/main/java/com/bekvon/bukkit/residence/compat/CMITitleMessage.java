package com.bekvon.bukkit.residence.compat;

import java.time.Duration;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;

public final class CMITitleMessage {
    private CMITitleMessage() {
    }

    public static void send(Player player, String title, String subtitle) {
        send(player, title, subtitle, 10, 70, 20);
    }

    public static void send(Player player, String title, String subtitle, int fadeInTicks, int stayTicks, int fadeOutTicks) {
        if (player == null)
            return;
        Component titleComp = title == null || title.isEmpty()
                ? Component.empty()
                : LegacyComponentSerializer.legacySection().deserialize(CMIChatColor.translate(title));
        Component subComp = subtitle == null || subtitle.isEmpty()
                ? Component.empty()
                : LegacyComponentSerializer.legacySection().deserialize(CMIChatColor.translate(subtitle));
        Title.Times times = Title.Times.times(
                Duration.ofMillis(Math.max(0, fadeInTicks) * 50L),
                Duration.ofMillis(Math.max(0, stayTicks) * 50L),
                Duration.ofMillis(Math.max(0, fadeOutTicks) * 50L));
        player.showTitle(Title.title(titleComp, subComp, times));
    }
}

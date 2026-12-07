package com.bekvon.bukkit.residence.compat;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

public class RawMessage {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();

    private static final class Segment {
        String text = "";
        String hover = null;
        String command = null;
        RawMessageCommand rawCommand = null;
        String suggestion = null;
        String url = null;
    }

    private final List<Segment> segments = new ArrayList<>();
    private Segment current = null;

    public RawMessage addText(String text) {
        Segment seg = new Segment();
        seg.text = text == null ? "" : CMIChatColor.translate(text);
        segments.add(seg);
        current = seg;
        return this;
    }

    private Segment ensureCurrent() {
        if (current == null) {
            addText("");
        }
        return current;
    }

    public RawMessage addHover(String hoverText) {
        if (hoverText != null) {
            ensureCurrent().hover = CMIChatColor.translate(hoverText);
        }
        return this;
    }

    public RawMessage addHover(List<String> lines) {
        if (lines != null && !lines.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < lines.size(); i++) {
                if (i > 0) sb.append('\n');
                sb.append(lines.get(i));
            }
            addHover(sb.toString());
        }
        return this;
    }

    public RawMessage addCommand(String command) {
        if (command != null && !command.isEmpty()) {
            ensureCurrent().command = command.startsWith("/") ? command : "/" + command;
        }
        return this;
    }

    public RawMessage addCommand(RawMessageCommand command) {
        if (command != null) {
            Segment seg = ensureCurrent();
            seg.rawCommand = command;
            seg.command = command.registerAndGetCommand();
        }
        return this;
    }

    public RawMessage addSuggestion(String suggestion) {
        if (suggestion != null) {
            ensureCurrent().suggestion = suggestion;
        }
        return this;
    }

    public RawMessage addUrl(String url) {
        if (url != null) {
            ensureCurrent().url = url;
        }
        return this;
    }

    public RawMessage clear() {
        segments.clear();
        current = null;
        return this;
    }

    public int getFinalLenght() {
        int len = 0;
        for (Segment s : segments) {
            len += CMIChatColor.stripColor(s.text).length();
        }
        return len;
    }

    public Component build() {
        Component root = Component.empty();
        for (Segment seg : segments) {
            Component comp = LEGACY.deserialize(seg.text);
            if (seg.hover != null && !seg.hover.isEmpty()) {
                comp = comp.hoverEvent(HoverEvent.showText(LEGACY.deserialize(seg.hover)));
            }
            if (seg.command != null) {
                comp = comp.clickEvent(ClickEvent.runCommand(seg.command));
            } else if (seg.suggestion != null) {
                comp = comp.clickEvent(ClickEvent.suggestCommand(seg.suggestion));
            } else if (seg.url != null) {
                comp = comp.clickEvent(ClickEvent.openUrl(seg.url));
            }
            root = root.append(comp);
        }
        return root;
    }

    public void show(CommandSender sender) {
        if (sender == null)
            return;
        if (sender instanceof Player) {
            Player player = (Player) sender;
            for (Segment seg : segments) {
                if (seg.rawCommand != null) {
                    seg.rawCommand.bindRecipient(player.getUniqueId());
                }
            }
            player.sendMessage(build());
            return;
        }
        StringBuilder plain = new StringBuilder();
        for (Segment seg : segments) {
            plain.append(seg.text);
        }
        sender.sendMessage(plain.toString());
    }
}

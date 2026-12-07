package com.bekvon.bukkit.residence.compat;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.ServerCommandEvent;

public abstract class RawMessageCommand {

    public static final String COMMAND_PREFIX = "/resrawcmd ";
    private static final long TTL_MS = 10 * 60 * 1000L;
    private static final Map<String, Entry> REGISTRY = new ConcurrentHashMap<>();

    private final String id = UUID.randomUUID().toString().replace("-", "");
    private boolean keep = false;

    private static final class Entry {
        final RawMessageCommand cmd;
        final long expiresAt;
        volatile UUID recipientUuid;

        Entry(RawMessageCommand cmd, long expiresAt) {
            this.cmd = cmd;
            this.expiresAt = expiresAt;
        }
    }

    public abstract void run(CommandSender sender);

    public RawMessageCommand setKeep(boolean keep) {
        this.keep = keep;
        return this;
    }

    public boolean isKeep() {
        return keep;
    }

    public String getId() {
        return id;
    }

    public String registerAndGetCommand() {
        cleanupExpired();
        REGISTRY.put(id, new Entry(this, System.currentTimeMillis() + TTL_MS));
        return COMMAND_PREFIX + id;
    }

    public void bindRecipient(UUID playerUuid) {
        if (playerUuid == null)
            return;
        Entry entry = REGISTRY.get(id);
        if (entry != null) {
            entry.recipientUuid = playerUuid;
        }
    }

    public static void clearAll() {
        REGISTRY.clear();
    }

    private static void cleanupExpired() {
        if (REGISTRY.size() < 256)
            return;
        long now = System.currentTimeMillis();
        REGISTRY.entrySet().removeIf(e -> e.getValue().expiresAt < now);
    }

    public static boolean dispatch(CommandSender sender, String rawMessage) {
        if (rawMessage == null || !rawMessage.startsWith(COMMAND_PREFIX))
            return false;
        String token = rawMessage.substring(COMMAND_PREFIX.length()).trim();
        Entry entry = REGISTRY.get(token);
        if (entry == null)
            return true;
        if (System.currentTimeMillis() > entry.expiresAt) {
            REGISTRY.remove(token, entry);
            return true;
        }
        if (entry.recipientUuid != null) {
            if (!(sender instanceof Player) || !entry.recipientUuid.equals(((Player) sender).getUniqueId())) {
                return true;
            }
        }
        if (!entry.cmd.isKeep() && !REGISTRY.remove(token, entry)) {
            return true;
        }
        entry.cmd.run(sender);
        return true;
    }

    public static final class CommandListener implements Listener {
        @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
        public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
            if (dispatch(event.getPlayer(), event.getMessage())) {
                event.setCancelled(true);
            }
        }

        @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
        public void onServerCommand(ServerCommandEvent event) {
            String cmd = event.getCommand();
            if (cmd != null && cmd.startsWith("resrawcmd ")) {
                if (dispatch(event.getSender(), "/" + cmd)) {
                    event.setCancelled(true);
                }
            }
        }

        @EventHandler
        public void onPlayerQuit(PlayerQuitEvent event) {
            UUID uuid = event.getPlayer().getUniqueId();
            REGISTRY.entrySet().removeIf(e -> uuid.equals(e.getValue().recipientUuid));
            cleanupExpired();
        }
    }
}

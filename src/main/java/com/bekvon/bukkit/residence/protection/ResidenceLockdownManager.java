package com.bekvon.bukkit.residence.protection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import com.bekvon.bukkit.residence.Residence;
import com.bekvon.bukkit.residence.compat.Schedulers.CMIScheduler;
import com.bekvon.bukkit.residence.containers.Flags;
import com.bekvon.bukkit.residence.gui.ResidenceToolkitGui;
import com.bekvon.bukkit.residence.protection.FlagPermissions.FlagState;

/**
 * 領地緊急鎖定／休假模式管理器：鎖定時保存原有區域旗標，解鎖時精準還原。
 */
public final class ResidenceLockdownManager {

    private static final List<Flags> LOCKDOWN_FLAGS = Arrays.asList(
            Flags.build, Flags.destroy, Flags.place,
            Flags.container, Flags.use, Flags.move, Flags.tp,
            Flags.hopper_in, Flags.hopper_out, Flags.dispense, Flags.piston);

    public static final class LockdownRecord {
        private final String resName;
        private final String lockedBy;
        private final String reason;
        private final long lockedAtMs;
        private final Map<String, Boolean> previousAreaFlags;

        public LockdownRecord(String resName, String lockedBy, String reason, long lockedAtMs,
                Map<String, Boolean> previousAreaFlags) {
            this.resName = resName;
            this.lockedBy = lockedBy;
            this.reason = reason;
            this.lockedAtMs = lockedAtMs;
            this.previousAreaFlags = previousAreaFlags;
        }

        public String getResName() { return resName; }
        public String getLockedBy() { return lockedBy; }
        public String getReason() { return reason; }
        public long getLockedAtMs() { return lockedAtMs; }
        public Map<String, Boolean> getPreviousAreaFlags() { return previousAreaFlags; }
    }

    private final Residence plugin;
    private final Map<String, LockdownRecord> locked = new ConcurrentHashMap<>();

    public ResidenceLockdownManager(Residence plugin) {
        this.plugin = plugin;
    }

    public boolean isLocked(String resName) {
        if (resName == null)
            return false;
        return locked.containsKey(resName.toLowerCase(Locale.ROOT));
    }

    public LockdownRecord getRecord(String resName) {
        if (resName == null)
            return null;
        return locked.get(resName.toLowerCase(Locale.ROOT));
    }

    public List<LockdownRecord> getLockedResidences() {
        return new ArrayList<>(locked.values());
    }

    public boolean lock(ClaimedResidence res, CommandSender actor, String reason, boolean kickVisitors) {
        if (res == null || res.getPermissions() == null)
            return false;
        String key = res.getName().toLowerCase(Locale.ROOT);
        if (locked.containsKey(key))
            return false;

        ResidencePermissions perms = res.getPermissions();
        Map<String, Boolean> snapshot = new LinkedHashMap<>(perms.getFlags());
        String actorName = actor != null ? actor.getName() : "Console";
        String effectiveReason = (reason == null || reason.trim().isEmpty()) ? "管理員緊急鎖定" : reason.trim();

        Player actorPlayer = actor instanceof Player ? (Player) actor : null;
        for (Flags f : LOCKDOWN_FLAGS) {
            applyAreaFlag(perms, actorPlayer, f.toString(), FlagState.FALSE, true);
        }

        LockdownRecord record = new LockdownRecord(res.getName(), actorName, effectiveReason, System.currentTimeMillis(), snapshot);
        locked.put(key, record);

        if (kickVisitors && Bukkit.getServer() != null) {
            for (Player visitor : ResidenceToolkitGui.getPlayersInsideResidence(res)) {
                if (visitor.equals(actorPlayer) || res.isOwner(visitor)
                        || (plugin != null && plugin.getPermissionManager().isResidenceAdmin(visitor))) {
                    continue;
                }
                if (plugin != null && plugin.isEnabled()) {
                    CMIScheduler.runAtEntity(plugin, visitor, () -> {
                        if (visitor.isOnline() && res.containsLoc(visitor.getLocation())) {
                            res.kickFromResidence(visitor);
                        }
                    });
                }
            }
        }

        if (plugin != null && plugin.getDiscordManager() != null) {
            Map<String, String> fields = new LinkedHashMap<>();
            fields.put("領地名稱", res.getName());
            fields.put("執行者", actorName);
            fields.put("原因", effectiveReason);
            plugin.getDiscordManager().sendAdminAlert("🔒 領地已緊急鎖定",
                    "領地 **" + res.getName() + "** 已被鎖定。", fields);
            if (res.getOwnerUUID() != null) {
                plugin.getDiscordManager().sendPlayerDmAsync(res.getOwnerUUID(), "🔒 你的領地已被鎖定",
                        "領地 **" + res.getName() + "** 目前處於鎖定狀態（原因：" + effectiveReason + "）。",
                        new java.awt.Color(0xE74C3C), fields);
            }
        }
        return true;
    }

    public boolean unlock(ClaimedResidence res, CommandSender actor) {
        if (res == null || res.getPermissions() == null)
            return false;
        String key = res.getName().toLowerCase(Locale.ROOT);
        LockdownRecord record = locked.remove(key);
        if (record == null)
            return false;

        ResidencePermissions perms = res.getPermissions();
        Player actorPlayer = actor instanceof Player ? (Player) actor : null;
        for (Flags f : LOCKDOWN_FLAGS) {
            String flagName = f.toString();
            Boolean prev = record.previousAreaFlags.get(flagName);
            if (prev == null) {
                applyAreaFlag(perms, actorPlayer, flagName, FlagState.NEITHER, true);
            } else {
                applyAreaFlag(perms, actorPlayer, flagName, prev ? FlagState.TRUE : FlagState.FALSE, true);
            }
        }

        if (plugin != null && plugin.getDiscordManager() != null) {
            Map<String, String> fields = new LinkedHashMap<>();
            fields.put("領地名稱", res.getName());
            fields.put("執行者", actor != null ? actor.getName() : "Console");
            plugin.getDiscordManager().sendAdminAlert("🔓 領地已解除鎖定",
                    "領地 **" + res.getName() + "** 已恢復原有權限設定。", fields);
        }
        return true;
    }

    public void clearAll() {
        locked.clear();
    }

    private static void applyAreaFlag(ResidencePermissions perms, Player actor, String flag, FlagState state, boolean resadmin) {
        if (Residence.getInstance() != null) {
            perms.setFlag(actor, flag, state, resadmin, false);
            return;
        }
        if (state == FlagState.NEITHER) {
            perms.cuboidFlags.remove(flag);
        } else {
            perms.cuboidFlags.put(flag, state == FlagState.TRUE);
        }
    }
}

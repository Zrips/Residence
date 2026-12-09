package com.bekvon.bukkit.residence.protection;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import com.bekvon.bukkit.residence.event.ResidenceFlagChangeEvent;
import com.bekvon.bukkit.residence.event.ResidenceFlagEvent.FlagType;
import com.bekvon.bukkit.residence.protection.FlagPermissions.FlagState;

/**
 * 領地旗標快照與差異比對管理器：支援 /res flagundo 復原與 /res flagdiff 雙領地旗標比對。
 */
public final class FlagSnapshotManager implements Listener {

    private static final int MAX_HISTORY_PER_RES = 10;
    private static final ThreadLocal<Boolean> SUPPRESS_RECORDING = ThreadLocal.withInitial(() -> false);

    public static final class FlagDiffEntry {
        private final String flagName;
        private final Boolean valueA;
        private final Boolean valueB;

        public FlagDiffEntry(String flagName, Boolean valueA, Boolean valueB) {
            this.flagName = flagName;
            this.valueA = valueA;
            this.valueB = valueB;
        }

        public String getFlagName() { return flagName; }
        public Boolean getValueA() { return valueA; }
        public Boolean getValueB() { return valueB; }
    }

    private final Map<String, Deque<Map<String, Boolean>>> history = new ConcurrentHashMap<>();

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onFlagChange(ResidenceFlagChangeEvent event) {
        if (Boolean.TRUE.equals(SUPPRESS_RECORDING.get()))
            return;
        if (event.getFlagType() != FlagType.RESIDENCE)
            return;
        ClaimedResidence res = event.getResidence();
        if (res == null || res.getPermissions() == null)
            return;
        recordSnapshot(res);
    }

    public void recordSnapshot(ClaimedResidence res) {
        if (res == null || res.getPermissions() == null)
            return;
        String key = res.getName().toLowerCase(Locale.ROOT);
        Deque<Map<String, Boolean>> stack = history.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (stack) {
            if (stack.size() >= MAX_HISTORY_PER_RES) {
                stack.removeFirst();
            }
            stack.addLast(new LinkedHashMap<>(res.getPermissions().getFlags()));
        }
    }

    public int getSnapshotCount(String resName) {
        if (resName == null)
            return 0;
        Deque<Map<String, Boolean>> stack = history.get(resName.toLowerCase(Locale.ROOT));
        if (stack == null)
            return 0;
        synchronized (stack) {
            return stack.size();
        }
    }

    public boolean undoLastChange(ClaimedResidence res, CommandSender actor, boolean resadmin) {
        if (res == null || res.getPermissions() == null)
            return false;
        String key = res.getName().toLowerCase(Locale.ROOT);
        Deque<Map<String, Boolean>> stack = history.get(key);
        if (stack == null)
            return false;

        Map<String, Boolean> prev;
        synchronized (stack) {
            prev = stack.pollLast();
        }
        if (prev == null)
            return false;

        ResidencePermissions perms = res.getPermissions();
        Player actorPlayer = actor instanceof Player ? (Player) actor : null;
        Set<String> allKeys = new TreeSet<>(perms.getFlags().keySet());
        allKeys.addAll(prev.keySet());

        SUPPRESS_RECORDING.set(true);
        try {
            for (String flag : allKeys) {
                Boolean oldVal = prev.get(flag);
                FlagState targetState = oldVal == null ? FlagState.NEITHER : (oldVal ? FlagState.TRUE : FlagState.FALSE);
                if (com.bekvon.bukkit.residence.Residence.getInstance() != null) {
                    perms.setFlag(actorPlayer, flag, targetState, resadmin, false);
                } else if (targetState == FlagState.NEITHER) {
                    perms.cuboidFlags.remove(flag);
                } else {
                    perms.cuboidFlags.put(flag, targetState == FlagState.TRUE);
                }
            }
        } finally {
            SUPPRESS_RECORDING.remove();
        }
        return true;
    }

    public static List<FlagDiffEntry> computeDiff(ClaimedResidence a, ClaimedResidence b) {
        if (a == null || b == null || a.getPermissions() == null || b.getPermissions() == null)
            return Collections.emptyList();
        Map<String, Boolean> mapA = a.getPermissions().getFlags();
        Map<String, Boolean> mapB = b.getPermissions().getFlags();
        Set<String> keys = new TreeSet<>(mapA.keySet());
        keys.addAll(mapB.keySet());

        List<FlagDiffEntry> diffs = new ArrayList<>();
        for (String k : keys) {
            Boolean va = mapA.get(k);
            Boolean vb = mapB.get(k);
            if (!java.util.Objects.equals(va, vb)) {
                diffs.add(new FlagDiffEntry(k, va, vb));
            }
        }
        return diffs;
    }

    public void clearAll() {
        history.clear();
    }
}

package com.bekvon.bukkit.residence;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.bekvon.bukkit.residence.containers.Flags;
import com.bekvon.bukkit.residence.protection.ChunkResidenceGrid;
import com.bekvon.bukkit.residence.protection.ClaimedResidence;
import com.bekvon.bukkit.residence.protection.ResidenceDiagnostics;
import com.bekvon.bukkit.residence.protection.ResidenceDiagnostics.DiagnosticItem;
import com.bekvon.bukkit.residence.protection.ResidenceDiagnostics.Severity;
import com.bekvon.bukkit.residence.protection.ResidenceManager;
import com.bekvon.bukkit.residence.protection.ResidencePermissions;
import com.bekvon.bukkit.residence.utils.PlayerLocationChecker;
import com.bekvon.bukkit.residence.utils.ResidenceHudManager;
import com.bekvon.bukkit.residence.utils.ResidenceHudManager.HudMode;

class ToolkitFeaturesTest {

    @Test
    void diagnosticsDetectsGriefDisasterAutomationAndShopConflicts() throws Exception {
        ClaimedResidence res = allocateWithPerms();
        ResidencePermissions perms = res.getPermissions();
        perms.cuboidFlags.put(Flags.build.toString(), true);
        perms.cuboidFlags.put(Flags.tnt.toString(), true);
        perms.cuboidFlags.put(Flags.hopper_in.toString(), false);
        perms.cuboidFlags.put(Flags.hopper_cross_in.toString(), false);
        perms.cuboidFlags.put(Flags.shop.toString(), true);
        perms.cuboidFlags.put(Flags.tp.toString(), false);
        perms.cuboidFlags.put(Flags.pvp.toString(), true);

        List<DiagnosticItem> items = ResidenceDiagnostics.analyze(res);
        assertTrue(items.stream().anyMatch(i -> i.getId().equals("public-build") && i.getSeverity() == Severity.CRITICAL));
        assertTrue(items.stream().anyMatch(i -> i.getId().equals("tnt-open") && i.getSeverity() == Severity.CRITICAL));
        assertTrue(items.stream().anyMatch(i -> i.getId().equals("auto-blocked-hopper-in") && i.getSeverity() == Severity.WARN && i.isBulkSafe()));
        assertTrue(items.stream().anyMatch(i -> i.getId().equals("auto-blocked-hopper-cross-in") && i.getSeverity() == Severity.WARN && !i.isBulkSafe()));
        assertTrue(items.stream().anyMatch(i -> i.getId().equals("shop-tp-conflict") && i.getSeverity() == Severity.WARN));
        assertTrue(items.stream().anyMatch(i -> i.getId().equals("shop-pvp-conflict") && i.getSeverity() == Severity.CRITICAL));
    }

    @Test
    void diagnosticsReportsHealthyWhenSafe() throws Exception {
        ClaimedResidence res = allocateWithPerms();
        ResidencePermissions perms = res.getPermissions();
        perms.cuboidFlags.put(Flags.build.toString(), false);
        perms.cuboidFlags.put(Flags.tnt.toString(), false);
        perms.cuboidFlags.put(Flags.creeper.toString(), false);
        perms.cuboidFlags.put(Flags.hopper_in.toString(), true);

        List<DiagnosticItem> items = ResidenceDiagnostics.analyze(res);
        assertEquals(1, items.size());
        assertEquals(Severity.OK, items.get(0).getSeverity());
        assertFalse(items.get(0).isFixable());
    }

    @Test
    void chunkGridCountAndEightDirectionCompassWork() {
        Map<ResidenceManager.ChunkRef, List<ClaimedResidence>> map = new HashMap<>();
        ClaimedResidence dummy = allocateDummy(ClaimedResidence.class);
        map.put(new ResidenceManager.ChunkRef(0, 0), Arrays.asList(dummy));
        map.put(new ResidenceManager.ChunkRef(3, -2), Arrays.asList(dummy));
        ChunkResidenceGrid grid = ChunkResidenceGrid.fromChunkMap(map);
        assertEquals(2, grid.getChunkCount());

        assertEquals("→", ResidenceManager.resolveDirection(20, 0)[0]);
        assertEquals("↓", ResidenceManager.resolveDirection(0, 20)[0]);
        assertEquals("←", ResidenceManager.resolveDirection(-20, 0)[0]);
        assertEquals("↑", ResidenceManager.resolveDirection(0, -20)[0]);
        assertEquals("↗", ResidenceManager.resolveDirection(20, -20)[0]);
    }

    @Test
    void hudModeCyclingAndFormattingWork() {
        assertEquals(HudMode.ACTIONBAR, HudMode.OFF.next());
        assertEquals(HudMode.BOSSBAR, HudMode.ACTIONBAR.next());
        assertEquals(HudMode.OFF, HudMode.BOSSBAR.next());

        String wild = ResidenceHudManager.formatHudText(null, null);
        assertTrue(wild.contains("荒野"));

        String line = ResidenceHudManager.formatHudLine("主城 &7› &e商店街", "Steve", true, true, true, false);
        assertTrue(line.contains("主城"));
        assertTrue(line.contains("★領主"));
        assertTrue(line.contains("✔建築"));
        assertTrue(line.contains("🛡PvP關"));
    }

    @Test
    void playerLocationCheckerStopIsIdempotent() {
        PlayerLocationChecker checker = new PlayerLocationChecker();
        checker.stop();
        checker.stop();
    }

    private static ClaimedResidence allocateWithPerms() throws Exception {
        ClaimedResidence res = allocateDummy(ClaimedResidence.class);
        ResidencePermissions perms = allocateDummy(ResidencePermissions.class);
        Field cuboidField = com.bekvon.bukkit.residence.protection.FlagPermissions.class.getDeclaredField("cuboidFlags");
        cuboidField.setAccessible(true);
        cuboidField.set(perms, new java.util.concurrent.ConcurrentHashMap<String, Boolean>());

        Field resPermsField = ClaimedResidence.class.getDeclaredField("perms");
        resPermsField.setAccessible(true);
        resPermsField.set(res, perms);
        return res;
    }

    private static <T> T allocateDummy(Class<T> clazz) {
        try {
            Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
            Field f = unsafeClass.getDeclaredField("theUnsafe");
            f.setAccessible(true);
            Object unsafe = f.get(null);
            return clazz.cast(unsafeClass.getMethod("allocateInstance", Class.class).invoke(unsafe, clazz));
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }
}

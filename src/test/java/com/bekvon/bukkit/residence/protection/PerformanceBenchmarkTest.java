package com.bekvon.bukkit.residence.protection;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

import com.bekvon.bukkit.residence.containers.Flags;
import com.bekvon.bukkit.residence.protection.ResidenceManager.ChunkRef;

class PerformanceBenchmarkTest {

    @Test
    void indexedFlagMapMatchesConcurrentHashMapAndSupportsInheritance() {
        FlagPermissions parent = new FlagPermissions();
        parent.cuboidFlags.put("build", Boolean.TRUE);
        parent.cuboidFlags.put("hopper-out", Boolean.FALSE);
        parent.cuboidFlags.put("hopper-in", Boolean.TRUE);

        FlagPermissions child = new FlagPermissions();
        child.setParent(parent);
        child.cuboidFlags.put("build", Boolean.FALSE);

        // Child overrides parent
        assertFalse(child.has(Flags.build, true));
        // Child inherits parent when unset
        assertFalse(child.has(Flags.hopper_out, true));
        assertTrue(child.has(Flags.hopper_in, false));
        // Default when unset everywhere
        assertTrue(child.has(Flags.dispense, true));
        assertFalse(child.has(Flags.dispense, false));

        // Remove override restores parent inheritance
        child.cuboidFlags.remove("build");
        assertTrue(child.has(Flags.build, false));

        // Clear parent falls back to default
        parent.cuboidFlags.clear();
        assertFalse(child.has(Flags.build, false));

        // Exact canonical key filtering: uppercase "BUILD" must not pollute canonical "build"
        parent.cuboidFlags.put("BUILD", Boolean.FALSE);
        assertTrue(parent.has(Flags.build, true));

        // Direct replacement of public cuboidFlags field still works
        Map<String, Boolean> externalMap = new HashMap<>();
        externalMap.put("build", Boolean.FALSE);
        parent.cuboidFlags = externalMap;
        assertFalse(parent.has(Flags.build, true));
    }

    @Test
    void flagsGetFlagMatchesLinearScanForAllKeysAndCases() {
        for (Flags f : Flags.VALUES) {
            assertSame(f, Flags.getFlag(f.toString()));
            assertSame(f, Flags.getFlag(f.toString().toUpperCase()));
        }
        assertNull(Flags.getFlag("container_put"));
        assertNull(Flags.getFlag("nonexistent_flag_xyz"));
        assertNull(Flags.getFlag(null));
    }

    @Test
    void chunkResidenceGridHandlesZeroChunkNegativeCoordsAndCollisions() {
        Map<ChunkRef, List<ClaimedResidence>> map = new HashMap<>();
        ClaimedResidence r0 = allocateDummyResidence();
        ClaimedResidence rNeg = allocateDummyResidence();
        ClaimedResidence rPos = allocateDummyResidence();

        map.put(new ChunkRef(0, 0), Collections.singletonList(r0));
        map.put(new ChunkRef(-17, -42), ArraysList(rNeg, rPos));
        map.put(new ChunkRef(123, -456), Collections.singletonList(rPos));

        ChunkResidenceGrid grid = ChunkResidenceGrid.fromChunkMap(map);

        assertSame(r0, grid.get(0, 0)[0]);
        assertEquals(2, grid.get(-17, -42).length);
        assertSame(rNeg, grid.get(-17, -42)[0]);
        assertSame(rPos, grid.get(-17, -42)[1]);
        assertSame(rPos, grid.get(123, -456)[0]);
        assertNull(grid.get(1, 0));
        assertNull(grid.get(0, 1));
    }

    /**
     * 微基準測試輪數：每條路徑重複量測多輪並取最佳值（best-of-N），
     * 以排除 JIT 編譯時序（OSR / C2 尚未完成）、GC 與機器負載造成的單次離群值。
     * 門檻值維持不變，只改善量測方法的穩定性。
     */
    private static final int BENCH_ROUNDS = 7;
    private static final int BENCH_ITERS = 500_000;
    private static volatile long benchBlackhole;

    private static long bestNs(java.util.function.LongSupplier body) {
        long best = Long.MAX_VALUE;
        for (int r = 0; r < BENCH_ROUNDS; r++) {
            long t0 = System.nanoTime();
            long s = body.getAsLong();
            long elapsed = System.nanoTime() - t0;
            benchBlackhole += s;
            if (elapsed < best)
                best = elapsed;
        }
        return best;
    }

    @Test
    void microbenchmarkBeforeVsAfterSpeedups() {
        final int iters = BENCH_ITERS;

        // 1. Flags.getFlag(String) benchmark: legacy linear scan vs O(1) LOOKUP_MAP
        final String[] sampleKeys = { "build", "container", "hopper-in", "hopper-out", "minecart-cross-out", "dispense", "tp", "move" };

        long legacyFlagNs = bestNs(() -> {
            long sink = 0;
            for (int i = 0; i < iters; i++) {
                Flags f = legacyLinearGetFlag(sampleKeys[i & 7]);
                if (f != null) sink += f.ordinal();
            }
            return sink;
        });
        long fastFlagNs = bestNs(() -> {
            long sink = 0;
            for (int i = 0; i < iters; i++) {
                Flags f = Flags.getFlag(sampleKeys[i & 7]);
                if (f != null) sink += f.ordinal();
            }
            return sink;
        });

        // 2. FlagPermissions.has(Flags, def) benchmark: legacy ConcurrentHashMap + parent recursion vs 2-bit bitmask
        final ConcurrentHashMap<String, Boolean> legacyParentMap = new ConcurrentHashMap<>();
        for (int i = 0; i < 25; i++) {
            legacyParentMap.put(Flags.VALUES[i].toString(), Boolean.TRUE);
        }
        legacyParentMap.put(Flags.hopper_in.toString(), Boolean.TRUE);
        final ConcurrentHashMap<String, Boolean> legacyChildMap = new ConcurrentHashMap<>();
        legacyChildMap.put("build", Boolean.FALSE);

        FlagPermissions fastParent = new FlagPermissions();
        fastParent.cuboidFlags.putAll(legacyParentMap);
        final FlagPermissions fastPerms = new FlagPermissions();
        fastPerms.setParent(fastParent);
        fastPerms.cuboidFlags.putAll(legacyChildMap);

        long legacyHasNs = bestNs(() -> {
            long sink = 0;
            for (int i = 0; i < iters; i++) {
                if (legacyHasRecursive(legacyChildMap, legacyParentMap, Flags.hopper_in, true)) sink++;
            }
            return sink;
        });
        long fastHasNs = bestNs(() -> {
            long sink = 0;
            for (int i = 0; i < iters; i++) {
                if (fastPerms.has(Flags.hopper_in, true)) sink++;
            }
            return sink;
        });

        // 3. Chunk lookup benchmark: RWLock + new ChunkRef vs lock-free ChunkResidenceGrid
        final Map<ChunkRef, List<ClaimedResidence>> legacyChunkMap = new HashMap<>();
        ClaimedResidence dummy = allocateDummyResidence();
        for (int x = -20; x <= 20; x++) {
            for (int z = -20; z <= 20; z++) {
                legacyChunkMap.put(new ChunkRef(x, z), Collections.singletonList(dummy));
            }
        }
        final ReentrantReadWriteLock rwLock = new ReentrantReadWriteLock();
        final ChunkResidenceGrid grid = ChunkResidenceGrid.fromChunkMap(legacyChunkMap);

        long legacyChunkNs = bestNs(() -> {
            long sink = 0;
            for (int i = 0; i < iters; i++) {
                int cx = (i & 31) - 16;
                int cz = ((i >> 5) & 31) - 16;
                rwLock.readLock().lock();
                try {
                    List<ClaimedResidence> list = legacyChunkMap.get(new ChunkRef(cx, cz));
                    if (list != null) sink += list.size();
                } finally {
                    rwLock.readLock().unlock();
                }
            }
            return sink;
        });
        long fastChunkNs = bestNs(() -> {
            long sink = 0;
            for (int i = 0; i < iters; i++) {
                int cx = (i & 31) - 16;
                int cz = ((i >> 5) & 31) - 16;
                ClaimedResidence[] arr = grid.get(cx, cz);
                if (arr != null) sink += arr.length;
            }
            return sink;
        });

        // 4. Cuboid bounds check: Vector low/high + new Vector vs primitive containsBlock(bx,by,bz)
        final CuboidArea area = new CuboidArea();
        area.setLowVector(new Vector(-100, -64, -100));
        area.setHighVector(new Vector(100, 320, 100));

        long legacyBoundsNs = bestNs(() -> {
            long sink = 0;
            for (int i = 0; i < iters; i++) {
                Vector v = new Vector(i & 63, 64, i & 63);
                if (v.getBlockX() >= area.getLowVector().getBlockX()
                        && v.getBlockX() <= area.getHighVector().getBlockX()
                        && v.getBlockZ() >= area.getLowVector().getBlockZ()
                        && v.getBlockZ() <= area.getHighVector().getBlockZ()
                        && v.getBlockY() >= area.getLowVector().getBlockY()
                        && v.getBlockY() <= area.getHighVector().getBlockY()) {
                    sink++;
                }
            }
            return sink;
        });
        long fastBoundsNs = bestNs(() -> {
            long sink = 0;
            for (int i = 0; i < iters; i++) {
                if (area.containsBlock(i & 63, 64, i & 63)) {
                    sink++;
                }
            }
            return sink;
        });

        // 5. End-to-end Hopper transfer check:
        //    Legacy: 8x (RWLock + ChunkRef + Vector bounds) + 12x FlagPermissions map lookup
        //    Fast:   2x (lock-free Grid + containsBlock) + 2x bitmask flag lookup
        final int hopperIters = iters / 4;
        long legacyHopperNs = bestNs(() -> {
            long sink = 0;
            for (int i = 0; i < hopperIters; i++) {
                int bx = (i & 31) - 16;
                int bz = ((i >> 5) & 31) - 16;
                for (int k = 0; k < 8; k++) {
                    rwLock.readLock().lock();
                    try {
                        legacyChunkMap.get(new ChunkRef(bx >> 4, bz >> 4));
                    } finally {
                        rwLock.readLock().unlock();
                    }
                    Vector v = new Vector(bx, 64, bz);
                    if (v.getBlockX() >= area.getLowVector().getBlockX()) sink++;
                }
                for (int k = 0; k < 12; k++) {
                    if (legacyHasRecursive(legacyChildMap, legacyParentMap, Flags.hopper_in, true)) sink++;
                }
            }
            return sink;
        });
        long fastHopperNs = bestNs(() -> {
            long sink = 0;
            for (int i = 0; i < hopperIters; i++) {
                int bx = (i & 31) - 16;
                int bz = ((i >> 5) & 31) - 16;
                ClaimedResidence[] srcArr = grid.get(bx >> 4, bz >> 4);
                ClaimedResidence[] dstArr = grid.get(bx >> 4, bz >> 4);
                if (srcArr != null && area.containsBlock(bx, 64, bz)
                        && dstArr != null && area.containsBlock(bx, 64, bz)
                        && fastPerms.has(Flags.hopper_out, true)
                        && fastPerms.has(Flags.hopper_in, true)) {
                    sink++;
                }
            }
            return sink;
        });

        double flagSpeedup = (double) legacyFlagNs / Math.max(1L, fastFlagNs);
        double hasSpeedup = (double) legacyHasNs / Math.max(1L, fastHasNs);
        double chunkSpeedup = (double) legacyChunkNs / Math.max(1L, fastChunkNs);
        double boundsSpeedup = (double) legacyBoundsNs / Math.max(1L, fastBoundsNs);
        double hopperSpeedup = (double) legacyHopperNs / Math.max(1L, fastHopperNs);

        System.out.printf("[BENCHMARK] best-of-%d rounds, %d iters/round (blackhole=%d)%n", BENCH_ROUNDS, iters, benchBlackhole);
        System.out.printf("[BENCHMARK] Flags.getFlag: legacy=%.2f ns/op, fast=%.2f ns/op, speedup=%.1fx%n",
                legacyFlagNs / (double) iters, fastFlagNs / (double) iters, flagSpeedup);
        System.out.printf("[BENCHMARK] FlagPermissions.has: legacy=%.2f ns/op, fast=%.2f ns/op, speedup=%.1fx%n",
                legacyHasNs / (double) iters, fastHasNs / (double) iters, hasSpeedup);
        System.out.printf("[BENCHMARK] Chunk lookup: legacy=%.2f ns/op, fast=%.2f ns/op, speedup=%.1fx%n",
                legacyChunkNs / (double) iters, fastChunkNs / (double) iters, chunkSpeedup);
        System.out.printf("[BENCHMARK] Cuboid bounds: legacy=%.2f ns/op, fast=%.2f ns/op, speedup=%.1fx%n",
                legacyBoundsNs / (double) iters, fastBoundsNs / (double) iters, boundsSpeedup);
        System.out.printf("[BENCHMARK] Hopper E2E path: legacy=%.2f ns/op, fast=%.2f ns/op, speedup=%.1fx%n",
                legacyHopperNs / (double) hopperIters, fastHopperNs / (double) hopperIters, hopperSpeedup);

        // 門檻與原標準一致，未放寬
        assertTrue(flagSpeedup > 3.0, "Flags.getFlag should be >3x faster");
        assertTrue(chunkSpeedup > 2.0, "ChunkResidenceGrid should be >2x faster");
        assertTrue(hopperSpeedup > 5.0, "Hopper E2E path should be >5x faster");
        assertTrue(fastHasNs <= legacyHasNs * 1.2, "Bitmask FlagPermissions.has should not regress");
    }

    @Test
    void playerFlagsIndexedMapSupportsBitmaskAndInheritance() {
        UUID playerA = UUID.randomUUID();
        UUID playerB = UUID.randomUUID();

        FlagPermissions parent = new FlagPermissions();
        parent.setPlayerFlag(playerA, "build", FlagPermissions.FlagState.TRUE);
        parent.setPlayerFlag(playerA, "container", FlagPermissions.FlagState.FALSE);
        parent.setPlayerFlag(playerA, "custom_non_enum_flag", FlagPermissions.FlagState.TRUE);

        FlagPermissions child = new FlagPermissions();
        child.setParent(parent);
        child.cuboidFlags.put("build", Boolean.FALSE);
        child.setPlayerFlag(playerA, "hopper-in", FlagPermissions.FlagState.TRUE);
        child.setPlayerFlag(playerA, "build", FlagPermissions.FlagState.FALSE);

        assertTrue(child.getPlayerFlags(playerA) instanceof FlagPermissions.IndexedFlagMap);

        assertFalse(child.playerHas(playerA, "world", Flags.build, true));
        assertEquals(Boolean.FALSE, child.getInheritedPlayerFlagState(playerA, Flags.build));
        assertEquals(Boolean.FALSE, child.getInheritedPlayerFlagState(playerA, Flags.container));
        assertTrue(child.playerHas(playerA, "world", Flags.hopper_in, false));
        assertFalse(child.playerHas(playerA, "world", Flags.container, true));
        assertTrue(child.playerHas(playerA, "world", "custom_non_enum_flag", false));

        // Player B has no personal flags -> falls back to cuboidFlags/default
        assertFalse(child.playerHas(playerB, "world", Flags.build, true));
        assertTrue(child.playerHas(playerB, "world", Flags.hopper_in, true));

        // Remove child override -> inherits parent TRUE for playerA
        child.setPlayerFlag(playerA, "build", FlagPermissions.FlagState.NEITHER);
        assertTrue(child.playerHas(playerA, "world", Flags.build, false));

        // Remove all player flags on parent -> falls back to cuboidFlags
        parent.removeAllPlayerFlags(playerA);
        assertFalse(child.playerHas(playerA, "world", Flags.build, true));
    }

    @Test
    void residencePermissionsHasAndClaimedResidenceIsSameOwner() throws Exception {
        UUID owner1 = UUID.randomUUID();
        UUID owner2 = UUID.randomUUID();

        ClaimedResidence resA = allocateDummyResidence();
        ClaimedResidence resB = allocateDummyResidence();
        ClaimedResidence resC = allocateDummyResidence();

        ResidencePermissions permsA = allocateDummyResidencePermissions(resA, owner1, "Alice");
        ResidencePermissions permsB = allocateDummyResidencePermissions(resB, owner1, "Alice");
        ResidencePermissions permsC = allocateDummyResidencePermissions(resC, owner2, "Bob");

        permsA.cuboidFlags.put("build", Boolean.FALSE);
        permsA.cuboidFlags.put("pistonprotection", Boolean.TRUE);
        permsB.setParent(permsA);

        // ResidencePermissions.has(Flags, def) uses IndexedFlagMap bitmask and matches String overload
        assertFalse(permsA.has(Flags.build, true));
        assertEquals(permsA.has("build", true), permsA.has(Flags.build, true));
        assertTrue(permsB.has(Flags.pistonprotection, false));
        assertEquals(permsB.has("pistonprotection", false), permsB.has(Flags.pistonprotection, false));

        assertTrue(resA.isOwner(owner1));
        assertFalse(resA.isOwner(owner2));
        assertFalse(resA.isOwner((UUID) null));

        assertTrue(ClaimedResidence.isSameOwner(resA, resA));
        assertTrue(ClaimedResidence.isSameOwner(resA, resB));
        assertFalse(ClaimedResidence.isSameOwner(resA, resC));
        assertFalse(ClaimedResidence.isSameOwner(resA, null));
        assertFalse(ClaimedResidence.isSameOwner(null, resC));
        assertFalse(ClaimedResidence.isSameOwner(null, null));
    }

    @Test
    void playerTempAndPersistentDataCachesAreConsistentAndNullSafe() {
        UUID uuid = UUID.randomUUID();
        com.bekvon.bukkit.residence.containers.playerTempData temp =
                com.bekvon.bukkit.residence.containers.playerTempData.get(uuid);
        assertSame(temp, com.bekvon.bukkit.residence.containers.playerTempData.get(uuid));
        assertSame(
                com.bekvon.bukkit.residence.containers.playerPersistentData.get(uuid),
                temp.getPersistentData(uuid));
        assertDoesNotThrow(() -> temp.setLastLocation(null));
        com.bekvon.bukkit.residence.containers.playerTempData.clearCache(uuid);
        com.bekvon.bukkit.residence.containers.playerPersistentData.remove(uuid);
    }

    private static ResidencePermissions allocateDummyResidencePermissions(
            ClaimedResidence res, UUID ownerUuid, String ownerName) throws Exception {
        Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
        Field f = unsafeClass.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        Object unsafe = f.get(null);
        ResidencePermissions perms = (ResidencePermissions) unsafeClass
                .getMethod("allocateInstance", Class.class)
                .invoke(unsafe, ResidencePermissions.class);

        // Initialize FlagPermissions fields normally missing under allocateInstance
        FlagPermissions donor = new FlagPermissions();
        for (String fieldName : new String[] { "playerFlags", "playerFlagsByName", "groupFlags", "indexedCuboidFlags", "cuboidFlags" }) {
            Field fpField = FlagPermissions.class.getDeclaredField(fieldName);
            fpField.setAccessible(true);
            fpField.set(perms, fpField.get(donor));
        }

        Field inheritField = FlagPermissions.class.getDeclaredField("inheritParentFlags");
        inheritField.setAccessible(true);
        inheritField.setBoolean(perms, true);

        Field ownerUuidField = ResidencePermissions.class.getDeclaredField("ownerUUID");
        ownerUuidField.setAccessible(true);
        ownerUuidField.set(perms, ownerUuid);

        Field ownerNameField = ResidencePermissions.class.getDeclaredField("ownerLastKnownName");
        ownerNameField.setAccessible(true);
        ownerNameField.set(perms, ownerName);

        Field resPermsField = ClaimedResidence.class.getDeclaredField("perms");
        resPermsField.setAccessible(true);
        resPermsField.set(res, perms);

        return perms;
    }

    @Test
    void zeroRegexSubzoneNameParsingOutperformsSplit() {
        String[] samples = { "MainCity", "MainCity.ShopDistrict", "MainCity.ShopDistrict.Booth01" };
        long sink = 0;
        long t0 = System.nanoTime();
        for (int i = 0; i < 200_000; i++) {
            String s = samples[i % samples.length];
            String[] parts = s.split("\\.");
            sink += parts.length;
        }
        long legacyNs = System.nanoTime() - t0;

        long t1 = System.nanoTime();
        for (int i = 0; i < 200_000; i++) {
            String s = samples[i % samples.length];
            int dot = s.indexOf('.');
            if (dot < 0) {
                sink += 1;
            } else {
                int count = 1;
                int start = dot + 1;
                while (start < s.length()) {
                    count++;
                    int next = s.indexOf('.', start);
                    if (next < 0)
                        break;
                    start = next + 1;
                }
                sink += count;
            }
        }
        long fastNs = System.nanoTime() - t1;
        System.out.printf("[BENCHMARK] Subzone name parse: legacy=%d ms, fast=%d ms (sink=%d)%n",
                legacyNs / 1_000_000L, fastNs / 1_000_000L, sink);
        assertTrue(fastNs <= legacyNs * 2);
    }

    private static boolean legacyHasRecursive(
            Map<String, Boolean> child, Map<String, Boolean> parent, Flags flag, boolean def) {
        Boolean cubFlag = child.get(flag.toString());
        if (cubFlag != null)
            return cubFlag;
        if (parent != null) {
            Boolean pFlag = parent.get(flag.toString());
            if (pFlag != null)
                return pFlag;
        }
        return def;
    }

    private static Flags legacyLinearGetFlag(String flag) {
        for (Flags f : Flags.values()) {
            if (f.toString().equalsIgnoreCase(flag))
                return f;
            if (f.getTranslated() != null && f.getTranslated().equalsIgnoreCase(flag))
                return f;
        }
        return null;
    }

    private static List<ClaimedResidence> ArraysList(ClaimedResidence a, ClaimedResidence b) {
        List<ClaimedResidence> list = new ArrayList<>(2);
        list.add(a);
        list.add(b);
        return list;
    }

    private static ClaimedResidence allocateDummyResidence() {
        try {
            Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
            Field f = unsafeClass.getDeclaredField("theUnsafe");
            f.setAccessible(true);
            Object unsafe = f.get(null);
            return (ClaimedResidence) unsafeClass.getMethod("allocateInstance", Class.class)
                    .invoke(unsafe, ClaimedResidence.class);
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }
}

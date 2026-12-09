package com.bekvon.bukkit.residence.utils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Animals;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Minecart;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Villager;

import com.bekvon.bukkit.residence.Residence;
import com.bekvon.bukkit.residence.compat.Schedulers.CMIScheduler;
import com.bekvon.bukkit.residence.protection.ClaimedResidence;

/**
 * 領地效能與負載熱點掃描器（只掃描已載入區塊，絕不強制載入未載入區塊；完全相容 Folia 區域排程）。
 */
public final class ResidenceLagScanner {

    public enum Severity {
        CRITICAL("嚴重熱點", "&c"),
        WARN("中等負載", "&e"),
        NORMAL("正常", "&a");

        private final String label;
        private final String color;

        Severity(String label, String color) {
            this.label = label;
            this.color = color;
        }

        public String getLabel() {
            return label;
        }

        public String getColor() {
            return color;
        }
    }

    public static final class ResidenceHeatEntry {
        private final String resName;
        private final String owner;
        private final String world;
        private final int hoppers;
        private final int containers;
        private final int furnaces;
        private final int dispensers;
        private final int spawners;
        private final int otherTiles;
        private final int villagers;
        private final int animals;
        private final int monsters;
        private final int droppedItems;
        private final int minecarts;
        private final int framesAndStands;
        private final int otherEntities;
        private final int heatScore;
        private final Severity severity;

        public ResidenceHeatEntry(String resName, String owner, String world,
                int hoppers, int containers, int furnaces, int dispensers, int spawners, int otherTiles,
                int villagers, int animals, int monsters, int droppedItems, int minecarts,
                int framesAndStands, int otherEntities, int heatScore, Severity severity) {
            this.resName = resName;
            this.owner = owner;
            this.world = world;
            this.hoppers = hoppers;
            this.containers = containers;
            this.furnaces = furnaces;
            this.dispensers = dispensers;
            this.spawners = spawners;
            this.otherTiles = otherTiles;
            this.villagers = villagers;
            this.animals = animals;
            this.monsters = monsters;
            this.droppedItems = droppedItems;
            this.minecarts = minecarts;
            this.framesAndStands = framesAndStands;
            this.otherEntities = otherEntities;
            this.heatScore = heatScore;
            this.severity = severity;
        }

        public String getResName() { return resName; }
        public String getOwner() { return owner; }
        public String getWorld() { return world; }
        public int getHoppers() { return hoppers; }
        public int getContainers() { return containers; }
        public int getFurnaces() { return furnaces; }
        public int getDispensers() { return dispensers; }
        public int getSpawners() { return spawners; }
        public int getOtherTiles() { return otherTiles; }
        public int getTotalTiles() { return hoppers + containers + furnaces + dispensers + spawners + otherTiles; }
        public int getVillagers() { return villagers; }
        public int getAnimals() { return animals; }
        public int getMonsters() { return monsters; }
        public int getDroppedItems() { return droppedItems; }
        public int getMinecarts() { return minecarts; }
        public int getFramesAndStands() { return framesAndStands; }
        public int getOtherEntities() { return otherEntities; }
        public int getTotalEntities() { return villagers + animals + monsters + droppedItems + minecarts + framesAndStands + otherEntities; }
        public int getHeatScore() { return heatScore; }
        public Severity getSeverity() { return severity; }
    }

    public static final class LagReport {
        private final long scannedAtMs;
        private final long scanDurationMs;
        private final double tps1m;
        private final double tps5m;
        private final double tps15m;
        private final double mspt;
        private final int loadedChunks;
        private final long usedMemoryMb;
        private final long maxMemoryMb;
        private final List<ResidenceHeatEntry> entries;

        public LagReport(long scannedAtMs, long scanDurationMs, double tps1m, double tps5m, double tps15m,
                double mspt, int loadedChunks, long usedMemoryMb, long maxMemoryMb, List<ResidenceHeatEntry> entries) {
            this.scannedAtMs = scannedAtMs;
            this.scanDurationMs = scanDurationMs;
            this.tps1m = tps1m;
            this.tps5m = tps5m;
            this.tps15m = tps15m;
            this.mspt = mspt;
            this.loadedChunks = loadedChunks;
            this.usedMemoryMb = usedMemoryMb;
            this.maxMemoryMb = maxMemoryMb;
            this.entries = entries;
        }

        public long getScannedAtMs() { return scannedAtMs; }
        public long getScanDurationMs() { return scanDurationMs; }
        public double getTps1m() { return tps1m; }
        public double getTps5m() { return tps5m; }
        public double getTps15m() { return tps15m; }
        public double getMspt() { return mspt; }
        public int getLoadedChunks() { return loadedChunks; }
        public long getUsedMemoryMb() { return usedMemoryMb; }
        public long getMaxMemoryMb() { return maxMemoryMb; }
        public List<ResidenceHeatEntry> getEntries() { return entries; }
    }

    private static final class Accumulator {
        final String resName;
        final String owner;
        final String world;
        final AtomicInteger hoppers = new AtomicInteger();
        final AtomicInteger containers = new AtomicInteger();
        final AtomicInteger furnaces = new AtomicInteger();
        final AtomicInteger dispensers = new AtomicInteger();
        final AtomicInteger spawners = new AtomicInteger();
        final AtomicInteger otherTiles = new AtomicInteger();
        final AtomicInteger villagers = new AtomicInteger();
        final AtomicInteger animals = new AtomicInteger();
        final AtomicInteger monsters = new AtomicInteger();
        final AtomicInteger droppedItems = new AtomicInteger();
        final AtomicInteger minecarts = new AtomicInteger();
        final AtomicInteger framesAndStands = new AtomicInteger();
        final AtomicInteger otherEntities = new AtomicInteger();

        Accumulator(ClaimedResidence res) {
            this.resName = res.getName();
            this.owner = String.valueOf(res.getOwner());
            this.world = String.valueOf(res.getWorld());
        }
    }

    private ResidenceLagScanner() {
    }

    public static int computeHeatScore(int hoppers, int containers, int furnaces, int dispensers, int spawners,
            int villagers, int animals, int monsters, int droppedItems, int minecarts, int framesAndStands) {
        return hoppers * 4
                + containers * 1
                + furnaces * 2
                + dispensers * 2
                + spawners * 8
                + villagers * 6
                + animals * 2
                + monsters * 2
                + droppedItems * 1
                + minecarts * 5
                + framesAndStands * 1;
    }

    public static Severity classifySeverity(int score, int warnThreshold, int criticalThreshold) {
        if (score >= criticalThreshold)
            return Severity.CRITICAL;
        if (score >= warnThreshold)
            return Severity.WARN;
        return Severity.NORMAL;
    }

    public static CompletableFuture<LagReport> scanLoadedChunksAsync(Residence plugin, String worldFilter) {
        long startNs = System.nanoTime();
        Map<String, Accumulator> accMap = new ConcurrentHashMap<>();
        List<CompletableFuture<Void>> chunkFutures = new ArrayList<>();
        AtomicInteger chunkCount = new AtomicInteger(0);

        for (World world : Bukkit.getWorlds()) {
            if (worldFilter != null && !worldFilter.isEmpty() && !world.getName().equalsIgnoreCase(worldFilter))
                continue;
            Chunk[] loaded = world.getLoadedChunks();
            for (Chunk chunk : loaded) {
                if (chunk == null)
                    continue;
                chunkCount.incrementAndGet();
                boolean ownedHere = false;
                try {
                    ownedHere = Bukkit.isOwnedByCurrentRegion(world, chunk.getX(), chunk.getZ());
                } catch (Throwable ignored) {
                    ownedHere = Bukkit.isPrimaryThread();
                }
                if (ownedHere || Bukkit.isPrimaryThread()) {
                    inspectChunk(plugin, world.getName(), chunk, accMap);
                } else {
                    chunkFutures.add(CMIScheduler.runAtLocation(plugin, world, chunk.getX(), chunk.getZ(),
                            () -> inspectChunk(plugin, world.getName(), chunk, accMap)));
                }
            }
        }

        CompletableFuture<Void> allDone = chunkFutures.isEmpty()
                ? CompletableFuture.completedFuture(null)
                : CompletableFuture.allOf(chunkFutures.toArray(new CompletableFuture[0]));

        return allDone.thenApply(ignored -> {
            int warn = plugin != null && plugin.getConfigManager() != null ? plugin.getConfigManager().getLagScannerWarnScore() : 50;
            int crit = plugin != null && plugin.getConfigManager() != null ? plugin.getConfigManager().getLagScannerCriticalScore() : 120;

            List<ResidenceHeatEntry> entries = new ArrayList<>(accMap.size());
            for (Accumulator acc : accMap.values()) {
                int h = acc.hoppers.get();
                int c = acc.containers.get();
                int f = acc.furnaces.get();
                int d = acc.dispensers.get();
                int s = acc.spawners.get();
                int ot = acc.otherTiles.get();
                int v = acc.villagers.get();
                int a = acc.animals.get();
                int m = acc.monsters.get();
                int di = acc.droppedItems.get();
                int mc = acc.minecarts.get();
                int fs = acc.framesAndStands.get();
                int oe = acc.otherEntities.get();
                int score = computeHeatScore(h, c, f, d, s, v, a, m, di, mc, fs);
                if (score <= 0 && ot + oe <= 0)
                    continue;
                entries.add(new ResidenceHeatEntry(acc.resName, acc.owner, acc.world,
                        h, c, f, d, s, ot, v, a, m, di, mc, fs, oe, score, classifySeverity(score, warn, crit)));
            }
            entries.sort(Comparator.comparingInt(ResidenceHeatEntry::getHeatScore).reversed());

            double[] tps = new double[] { 20.0, 20.0, 20.0 };
            double mspt = 0.0;
            try {
                tps = Bukkit.getTPS();
                mspt = Bukkit.getAverageTickTime();
            } catch (Throwable err) {
            }
            Runtime rt = Runtime.getRuntime();
            long usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L);
            long maxMb = rt.maxMemory() / (1024L * 1024L);
            long durationMs = Math.max(1L, (System.nanoTime() - startNs) / 1_000_000L);

            return new LagReport(System.currentTimeMillis(), durationMs,
                    tps.length > 0 ? Math.min(20.0, tps[0]) : 20.0,
                    tps.length > 1 ? Math.min(20.0, tps[1]) : 20.0,
                    tps.length > 2 ? Math.min(20.0, tps[2]) : 20.0,
                    mspt, chunkCount.get(), usedMb, maxMb, entries);
        });
    }

    private static void inspectChunk(Residence plugin, String worldName, Chunk chunk, Map<String, Accumulator> accMap) {
        BlockState[] tiles;
        try {
            tiles = chunk.getTileEntities(false);
        } catch (Throwable t) {
            tiles = chunk.getTileEntities();
        }
        for (BlockState tile : tiles) {
            if (tile == null)
                continue;
            ClaimedResidence res = plugin.getResidenceManager().getByLoc(worldName, tile.getX(), tile.getY(), tile.getZ());
            if (res == null)
                continue;
            Accumulator acc = accMap.computeIfAbsent(res.getName(), k -> new Accumulator(res));
            Material mat = tile.getType();
            if (mat == Material.HOPPER) {
                acc.hoppers.incrementAndGet();
            } else if (mat == Material.CHEST || mat == Material.TRAPPED_CHEST || mat == Material.BARREL
                    || mat == Material.SHULKER_BOX || mat.name().endsWith("_SHULKER_BOX")
                    || mat == Material.COPPER_CHEST || mat.name().endsWith("_COPPER_CHEST")) {
                acc.containers.incrementAndGet();
            } else if (mat == Material.FURNACE || mat == Material.BLAST_FURNACE || mat == Material.SMOKER) {
                acc.furnaces.incrementAndGet();
            } else if (mat == Material.DISPENSER || mat == Material.DROPPER || mat == Material.CRAFTER) {
                acc.dispensers.incrementAndGet();
            } else if (mat == Material.SPAWNER || mat == Material.TRIAL_SPAWNER) {
                acc.spawners.incrementAndGet();
            } else {
                acc.otherTiles.incrementAndGet();
            }
        }

        for (Entity ent : chunk.getEntities()) {
            if (ent == null || ent instanceof org.bukkit.entity.Player)
                continue;
            Location loc = ent.getLocation();
            ClaimedResidence res = plugin.getResidenceManager().getByLoc(worldName, loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
            if (res == null)
                continue;
            Accumulator acc = accMap.computeIfAbsent(res.getName(), k -> new Accumulator(res));
            if (ent instanceof Villager) {
                acc.villagers.incrementAndGet();
            } else if (ent instanceof Animals) {
                acc.animals.incrementAndGet();
            } else if (ent instanceof Monster) {
                acc.monsters.incrementAndGet();
            } else if (ent instanceof Item) {
                acc.droppedItems.incrementAndGet();
            } else if (ent instanceof Minecart) {
                acc.minecarts.incrementAndGet();
            } else if (ent instanceof ItemFrame || ent instanceof ArmorStand) {
                acc.framesAndStands.incrementAndGet();
            } else {
                acc.otherEntities.incrementAndGet();
            }
        }
    }

    public static CompletableFuture<Integer> clearDroppedItemsInResidence(Residence plugin, ClaimedResidence res) {
        if (plugin == null || res == null || res.getWorld() == null) {
            return CompletableFuture.completedFuture(0);
        }
        World world = Bukkit.getWorld(res.getWorld());
        if (world == null) {
            return CompletableFuture.completedFuture(0);
        }
        AtomicInteger removed = new AtomicInteger(0);
        List<CompletableFuture<Void>> futures = new ArrayList<>();
        for (Entity ent : world.getEntitiesByClass(Item.class)) {
            if (ent == null)
                continue;
            CompletableFuture<Void> f = new CompletableFuture<>();
            futures.add(f);
            CMIScheduler.runAtEntity(plugin, ent, () -> {
                try {
                    if (ent.isValid() && res.containsLoc(ent.getLocation())) {
                        ent.remove();
                        removed.incrementAndGet();
                    }
                } finally {
                    f.complete(null);
                }
            });
        }
        if (futures.isEmpty()) {
            return CompletableFuture.completedFuture(0);
        }
        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).thenApply(v -> removed.get());
    }
}

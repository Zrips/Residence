package com.bekvon.bukkit.residence.crossserver;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import com.bekvon.bukkit.residence.Residence;
import com.bekvon.bukkit.residence.containers.Flags;
import com.bekvon.bukkit.residence.containers.ResidencePlayer;
import com.bekvon.bukkit.residence.containers.lm;
import com.bekvon.bukkit.residence.gui.ResidenceGuiMetaManager;
import com.bekvon.bukkit.residence.gui.ResidenceGuiMetadata;
import com.bekvon.bukkit.residence.protection.ClaimedResidence;
import com.bekvon.bukkit.residence.protection.CuboidArea;
import com.bekvon.bukkit.residence.protection.FlagPermissions.FlagCombo;
import com.bekvon.bukkit.residence.protection.PlayerManager;
import com.bekvon.bukkit.residence.storage.CleanupReclaimManager;
import com.bekvon.bukkit.residence.storage.CleanupReclaimManager.ReclaimEntry;
import com.bekvon.bukkit.residence.storage.DatabaseStorageManager;
import com.bekvon.bukkit.residence.storage.DatabaseStorageManager.PendingTeleport;
import com.bekvon.bukkit.residence.storage.DatabaseStorageManager.PlayerActivityRecord;
import com.bekvon.bukkit.residence.storage.DatabaseStorageManager.ReservationResult;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import com.bekvon.bukkit.residence.compat.CMIChatColor;

public class CrossServerManager {

    private final Residence plugin;
    private volatile Map<String, RemoteResidenceEntry> remoteCache = Collections.emptyMap();
    private final ConcurrentHashMap<UUID, Long> cachedPlayerLastSeen = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, String> cachedPlayerNames = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, UUID> cachedUuidByLowerName = new ConcurrentHashMap<>();
    private ScheduledTask syncTask = null;
    private String registeredChannel = null;

    public CrossServerManager(Residence plugin) {
        this.plugin = plugin;
    }

    public boolean isEnabled() {
        return plugin.getConfigManager().isCrossServerEnabled()
                && plugin.getDatabaseStorageManager() != null
                && plugin.getDatabaseStorageManager().isInitialized();
    }

    public String getServerName() {
        return plugin.getStorageServerName();
    }

    public void start() {
        stop();
        if (!isEnabled())
            return;

        String channel = plugin.getConfigManager().getCrossServerChannel();
        if (registeredChannel == null) {
            try {
                Bukkit.getMessenger().registerOutgoingPluginChannel(plugin, channel);
                registeredChannel = channel;
            } catch (Throwable ex) {
                plugin.getLogger().log(Level.WARNING, "Failed to register outgoing plugin channel " + channel, ex);
            }
        }

        Bukkit.getAsyncScheduler().runNow(plugin, task -> {
            if (plugin.getGuiMetaManager() != null)
                plugin.getGuiMetaManager().refreshFromDatabaseNow();
            refreshPlayerActivityCacheNow();
            syncLocalIndexNow();
            refreshRemoteCacheNow();
        });

        // 訂閱共用 Redis 即時事件（Redis 未啟用或斷線時由下方輪詢自動承接）
        RedisSyncBus bus = plugin.getRedisSyncBus();
        if (bus != null) {
            bus.addListener((topic, payload) -> {
                if (RedisSyncBus.TOPIC_RESIDENCE_INDEX.equals(topic) && isEnabled()) {
                    Bukkit.getAsyncScheduler().runNow(plugin, t -> {
                        refreshPlayerActivityCacheNow();
                        refreshRemoteCacheNow();
                    });
                } else if (RedisSyncBus.TOPIC_CLEANUP_RECLAIM.equals(topic) && isEnabled()) {
                    Bukkit.getAsyncScheduler().runNow(plugin, t -> refreshPlayerActivityCacheNow());
                }
            });
        }

        int intervalSeconds = Math.max(5, plugin.getConfigManager().getCrossServerSyncInterval());
        syncTask = Bukkit.getAsyncScheduler().runAtFixedRate(plugin, task -> {
            if (plugin.getGuiMetaManager() != null)
                plugin.getGuiMetaManager().refreshFromDatabaseNow();
            if (plugin.getPlayerLimitManager() != null)
                plugin.getPlayerLimitManager().refreshAllFromDatabaseNow();
            if (plugin.getCleanupReclaimManager() != null) {
                plugin.getCleanupReclaimManager().refreshCacheFromDatabaseNow();
                plugin.getCleanupReclaimManager().reconcileCrossServerReturnsNow();
            }
            refreshPlayerActivityCacheNow();
            syncLocalIndexNow();
            refreshRemoteCacheNow();
        }, intervalSeconds, intervalSeconds, TimeUnit.SECONDS);
    }

    public void stop() {
        if (syncTask != null) {
            syncTask.cancel();
            syncTask = null;
        }
        if (registeredChannel != null) {
            try {
                Bukkit.getMessenger().unregisterOutgoingPluginChannel(plugin, registeredChannel);
            } catch (Throwable ignored) {
            }
            registeredChannel = null;
        }
    }

    public void triggerAsyncSync() {
        if (!isEnabled())
            return;
        Bukkit.getAsyncScheduler().runNow(plugin, task -> {
            syncLocalIndexNow();
            refreshRemoteCacheNow();
        });
    }

    public void refreshAsyncThen(Runnable mainThreadCallback) {
        if (!isEnabled()) {
            DatabaseStorageManager db = plugin.getDatabaseStorageManager();
            if (db != null && db.isInitialized()) {
                Bukkit.getAsyncScheduler().runNow(plugin, task -> {
                    refreshPlayerActivityCacheNow();
                    if (plugin.getCleanupReclaimManager() != null)
                        plugin.getCleanupReclaimManager().refreshCacheFromDatabaseNow();
                    if (mainThreadCallback != null)
                        Bukkit.getGlobalRegionScheduler().execute(plugin, mainThreadCallback);
                });
                return;
            }
            if (mainThreadCallback != null)
                mainThreadCallback.run();
            return;
        }
        Bukkit.getAsyncScheduler().runNow(plugin, task -> {
            if (plugin.getGuiMetaManager() != null)
                plugin.getGuiMetaManager().refreshFromDatabaseNow();
            if (plugin.getCleanupReclaimManager() != null)
                plugin.getCleanupReclaimManager().refreshCacheFromDatabaseNow();
            refreshPlayerActivityCacheNow();
            syncLocalIndexNow();
            refreshRemoteCacheNow();
            if (mainThreadCallback != null) {
                Bukkit.getGlobalRegionScheduler().execute(plugin, mainThreadCallback);
            }
        });
    }

    public List<RemoteResidenceEntry> buildLocalEntriesSnapshot() {
        String srv = getServerName();
        ResidenceGuiMetaManager metaMgr = plugin.getGuiMetaManager();
        List<RemoteResidenceEntry> list = new ArrayList<>();
        Collection<ClaimedResidence> snapshot = new ArrayList<>(plugin.getResidenceManager().getResidences().values());
        for (ClaimedResidence res : snapshot) {
            if (res == null || !res.isTopArea())
                continue;
            list.add(toEntry(res, srv, metaMgr));
            for (ClaimedResidence sub : com.bekvon.bukkit.residence.protection.SharedAccessPolicy.collectAllSubzonesRecursive(res)) {
                if (!com.bekvon.bukkit.residence.protection.SharedAccessPolicy.collectSharedPlayerUuids(sub).isEmpty()) {
                    list.add(toEntry(sub, srv, metaMgr));
                }
            }
        }
        return list;
    }

    public List<RemoteResidenceEntry> buildLocalTopLevelEntriesSnapshot() {
        String srv = getServerName();
        ResidenceGuiMetaManager metaMgr = plugin.getGuiMetaManager();
        List<RemoteResidenceEntry> list = new ArrayList<>();
        Collection<ClaimedResidence> snapshot = new ArrayList<>(plugin.getResidenceManager().getResidences().values());
        for (ClaimedResidence res : snapshot) {
            if (res == null || !res.isTopArea())
                continue;
            list.add(toEntry(res, srv, metaMgr));
        }
        return list;
    }

    public static RemoteResidenceEntry toEntry(ClaimedResidence res, String serverName, ResidenceGuiMetaManager metaMgr) {
        CuboidArea main = res.getMainArea();
        Location tp = main != null ? res.getTeleportLocation(null, false) : null;
        double x = 0, y = 64, z = 0;
        float yaw = 0, pitch = 0;
        if (tp != null) {
            x = tp.getX();
            y = tp.getY();
            z = tp.getZ();
            yaw = tp.getYaw();
            pitch = tp.getPitch();
        } else if (main != null) {
            x = (main.getLowVector().getBlockX() + main.getHighVector().getBlockX()) / 2.0;
            y = main.getHighVector().getBlockY();
            z = (main.getLowVector().getBlockZ() + main.getHighVector().getBlockZ()) / 2.0;
        }
        boolean hidden = res.getPermissions().has(Flags.hidden, FlagCombo.OnlyTrue);
        boolean tpPublic = res.getPermissions().has(Flags.tp, FlagCombo.TrueOrNone);
        ResidenceGuiMetadata meta = metaMgr != null ? metaMgr.getMetadata(serverName, res.getName()) : new ResidenceGuiMetadata();
        int likes = metaMgr != null ? metaMgr.getLikes(serverName, res.getName()) : 0;

        return new RemoteResidenceEntry(
                serverName,
                res.getName().toLowerCase(),
                res.getName(),
                res.getUniqueId(),
                res.getWorldName(),
                res.getOwnerUUID(),
                res.getOwner(),
                x, y, z, yaw, pitch,
                hidden,
                tpPublic,
                meta.isListed(),
                meta.getAlias(),
                meta.getDescription(),
                meta.getIcon(),
                likes,
                res.getCreateTime(),
                true,
                com.bekvon.bukkit.residence.protection.SharedAccessPolicy.collectSharedPlayerUuids(res));
    }

    public synchronized void syncLocalIndexNow() {
        DatabaseStorageManager db = plugin.getDatabaseStorageManager();
        if (db == null || !db.isInitialized())
            return;
        try {
            db.syncLocalServerIndex(getServerName(), buildLocalEntriesSnapshot());
            RedisSyncBus bus = plugin.getRedisSyncBus();
            if (bus != null && bus.isEnabled()) {
                bus.publish(RedisSyncBus.TOPIC_RESIDENCE_INDEX, getServerName());
            }
        } catch (SQLException ex) {
            plugin.getLogger().log(Level.WARNING, "Failed to sync local residence index to database", ex);
        }
    }

    public synchronized void refreshRemoteCacheNow() {
        DatabaseStorageManager db = plugin.getDatabaseStorageManager();
        if (db == null || !db.isInitialized())
            return;
        try {
            ResidenceGuiMetaManager metaMgr = plugin.getGuiMetaManager();
            if (metaMgr != null) {
                metaMgr.refreshFromDatabaseNow();
            }
            List<RemoteResidenceEntry> all = db.fetchAllIndexedResidences(getServerName());
            Map<String, RemoteResidenceEntry> nextRemote = new LinkedHashMap<>();
            for (RemoteResidenceEntry entry : all) {
                if (!entry.isLocal()) {
                    RemoteResidenceEntry effective = entry;
                    if (metaMgr != null) {
                        ResidenceGuiMetadata liveMeta = metaMgr.hasMetadata(entry.getServerName(), entry.getResName())
                                ? metaMgr.getMetadata(entry.getServerName(), entry.getResName())
                                : null;
                        int liveLikes = metaMgr.getLikes(entry.getServerName(), entry.getResName());
                        if (liveMeta != null || liveLikes != entry.getLikes()) {
                            effective = new RemoteResidenceEntry(
                                    entry.getServerName(), entry.getResKey(), entry.getResName(), entry.getResUuid(),
                                    entry.getWorldName(), entry.getOwnerUuid(), entry.getOwnerName(),
                                    entry.getTpX(), entry.getTpY(), entry.getTpZ(), entry.getTpYaw(), entry.getTpPitch(),
                                    entry.isHidden(), entry.isTpPublic(),
                                    liveMeta != null ? liveMeta.isListed() : entry.isListed(),
                                    liveMeta != null ? liveMeta.getAlias() : entry.getAlias(),
                                    liveMeta != null ? liveMeta.getDescription() : entry.getDescription(),
                                    liveMeta != null ? liveMeta.getIcon() : entry.getIcon(),
                                    liveLikes,
                                    entry.getCreateTime(),
                                    false,
                                    entry.getSharedUuids());
                        }
                    }
                    nextRemote.put(effective.getQualifiedKey(), effective);
                }
            }
            remoteCache = Collections.unmodifiableMap(nextRemote);
        } catch (SQLException ex) {
            plugin.getLogger().log(Level.WARNING, "Failed to refresh remote residence cache", ex);
        }
    }

    public List<RemoteResidenceEntry> getRemoteResidences() {
        List<RemoteResidenceEntry> result = new ArrayList<>();
        for (RemoteResidenceEntry entry : remoteCache.values()) {
            if (!entry.isSubzone()) {
                result.add(entry);
            }
        }
        return result;
    }

    public List<RemoteResidenceEntry> getRemoteResidencesByOwner(UUID ownerUuid) {
        if (ownerUuid == null)
            return Collections.emptyList();
        CleanupReclaimManager reclaimMgr = plugin.getCleanupReclaimManager();
        List<RemoteResidenceEntry> result = new ArrayList<>();
        for (RemoteResidenceEntry entry : remoteCache.values()) {
            if (entry.isSubzone()) {
                continue;
            }
            if (ownerUuid.equals(entry.getOwnerUuid())) {
                result.add(entry);
                continue;
            }
            if (reclaimMgr != null && reclaimMgr.isArchivedHolder(entry.getOwnerName())) {
                ReclaimEntry archived = reclaimMgr.getArchivedEntry(entry.getServerName(), entry.getResName(), entry.getResUuid());
                if (archived != null && ownerUuid.equals(archived.getOriginalOwnerUuid())) {
                    result.add(entry);
                }
            }
        }
        return result;
    }

    public List<RemoteResidenceEntry> getRemoteArchivedResidences() {
        CleanupReclaimManager reclaimMgr = plugin.getCleanupReclaimManager();
        if (reclaimMgr == null)
            return Collections.emptyList();
        List<RemoteResidenceEntry> result = new ArrayList<>();
        for (RemoteResidenceEntry entry : remoteCache.values()) {
            if (!entry.isSubzone() && reclaimMgr.isArchivedHolder(entry.getOwnerName())) {
                result.add(entry);
            }
        }
        return result;
    }

    public List<RemoteResidenceEntry> getAllResidencesUnified() {
        List<RemoteResidenceEntry> all = new ArrayList<>(buildLocalTopLevelEntriesSnapshot());
        if (isEnabled()) {
            for (RemoteResidenceEntry entry : remoteCache.values()) {
                if (!entry.isSubzone()) {
                    all.add(entry);
                }
            }
        }
        return all;
    }

    public List<RemoteResidenceEntry> getSharedSubzonesUnified(UUID viewerUuid) {
        return getSharedSubzonesUnified(viewerUuid, isEnabled());
    }

    public List<RemoteResidenceEntry> getSharedSubzonesUnified(UUID viewerUuid, boolean includeRemote) {
        if (viewerUuid == null)
            return Collections.emptyList();
        String srv = getServerName();
        ResidenceGuiMetaManager metaMgr = plugin.getGuiMetaManager();
        List<RemoteResidenceEntry> result = new ArrayList<>();
        Collection<ClaimedResidence> snapshot = new ArrayList<>(plugin.getResidenceManager().getResidences().values());
        for (ClaimedResidence res : snapshot) {
            if (res == null || !res.isTopArea())
                continue;
            for (ClaimedResidence sub : com.bekvon.bukkit.residence.protection.SharedAccessPolicy.collectAllSubzonesRecursive(res)) {
                if (sub.getOwnerUUID() != null && sub.getOwnerUUID().equals(viewerUuid))
                    continue;
                if (com.bekvon.bukkit.residence.protection.SharedAccessPolicy.collectSharedPlayerUuids(sub).contains(viewerUuid)) {
                    result.add(toEntry(sub, srv, metaMgr));
                }
            }
        }
        if (includeRemote && isEnabled()) {
            for (RemoteResidenceEntry entry : remoteCache.values()) {
                if (entry.isSubzone() && !entry.isOwner(viewerUuid) && entry.isSharedWith(viewerUuid)) {
                    result.add(entry);
                }
            }
        }
        return result;
    }

    public Set<String> getAvailableServers() {
        Set<String> servers = new LinkedHashSet<>();
        servers.add(getServerName());
        for (RemoteResidenceEntry entry : remoteCache.values()) {
            servers.add(entry.getServerName());
        }
        return servers;
    }

    public boolean usesGlobalQuota() {
        return isEnabled() && plugin.getConfigManager().isCrossServerGlobalLimit();
    }

    public boolean reserveResidence(UUID owner, String key, int limit, Player player) {
        return reserveResidenceWithPrevious(owner, key, limit, player, lm.Residence_TooMany).isReserved();
    }

    public ReservationResult reserveResidenceWithPrevious(UUID owner, String key, int limit, Player player, lm limitMessage) {
        try {
            ReservationResult result = plugin.getDatabaseStorageManager().reserveResidenceWithPrevious(owner, getServerName(), key, limit);
            if (result.isReserved())
                return result;
            if (player != null) {
                (limitMessage != null ? limitMessage : lm.Residence_TooMany).sendMessage(player);
            }
        } catch (SQLException ex) {
            plugin.getLogger().log(Level.WARNING, "Could not reserve a global residence slot", ex);
            if (player != null) {
                player.sendMessage(CMIChatColor.RED + "The network residence limit could not be checked.");
            }
        }
        return new ReservationResult(false, null);
    }

    public void restoreResidenceReservation(UUID owner, String key) {
        DatabaseStorageManager db = plugin.getDatabaseStorageManager();
        if (db == null || !db.isInitialized() || owner == null || key == null)
            return;
        try {
            db.restoreResidenceReservation(getServerName(), key, owner);
        } catch (SQLException ex) {
            plugin.getLogger().log(Level.WARNING, "Could not restore a global residence slot", ex);
        }
    }

    public void releaseResidenceReservation(UUID owner, String key) {
        DatabaseStorageManager db = plugin.getDatabaseStorageManager();
        if (db == null || !db.isInitialized() || key == null)
            return;
        try {
            db.releaseResidenceReservation(getServerName(), key, owner);
        } catch (SQLException ex) {
            plugin.getLogger().log(Level.WARNING, "Could not release a global residence slot", ex);
        }
    }

    public void renameResidenceReservation(String oldKey, String newKey) {
        DatabaseStorageManager db = plugin.getDatabaseStorageManager();
        if (db == null || !db.isInitialized() || oldKey == null || newKey == null)
            return;
        try {
            db.renameResidenceReservation(getServerName(), oldKey, newKey);
        } catch (SQLException ex) {
            plugin.getLogger().log(Level.WARNING, "Could not rename a global residence slot", ex);
        }
    }

    public int getRemoteResidenceCount(UUID ownerUuid) {
        if (!isEnabled() || !plugin.getConfigManager().isCrossServerGlobalLimit() || ownerUuid == null)
            return 0;
        int cached = 0;
        for (RemoteResidenceEntry entry : remoteCache.values()) {
            if (!entry.isSubzone() && ownerUuid.equals(entry.getOwnerUuid()))
                cached++;
        }
        return cached;
    }

    public String findRemoteConflictServer(String resName) {
        if (!isEnabled() || resName == null || resName.trim().isEmpty() || resName.contains("."))
            return null;
        String lower = resName.trim().toLowerCase(Locale.ROOT);
        for (RemoteResidenceEntry entry : remoteCache.values()) {
            if (!entry.isSubzone() && entry.getResKey().equals(lower)) {
                return entry.getServerName();
            }
        }
        DatabaseStorageManager db = plugin.getDatabaseStorageManager();
        if (db != null && db.isInitialized()) {
            try {
                return db.findConflictingServerForName(lower, getServerName());
            } catch (SQLException ex) {
                plugin.getLogger().log(Level.WARNING, "Failed to check cross-server residence name uniqueness for " + resName, ex);
            }
        }
        return null;
    }

    public List<RemoteResidenceEntry> findRemoteMatches(String query) {
        if (query == null || query.trim().isEmpty())
            return Collections.emptyList();
        String trimmed = query.trim();
        List<RemoteResidenceEntry> matches = new ArrayList<>();
        int colon = trimmed.indexOf(':');
        if (colon > 0 && colon < trimmed.length() - 1) {
            String targetServer = trimmed.substring(0, colon);
            String targetRes = trimmed.substring(colon + 1);
            RemoteResidenceEntry exact = remoteCache.get(targetServer.toLowerCase() + ":" + targetRes.toLowerCase());
            if (exact != null) {
                matches.add(exact);
                return matches;
            }
            String lowerRes = targetRes.toLowerCase();
            for (RemoteResidenceEntry entry : remoteCache.values()) {
                if (!entry.getResKey().equals(lowerRes))
                    continue;
                String plainDisplay = CMIChatColor.stripColor(CMIChatColor.translate(getServerDisplayName(entry.getServerName())));
                if (plainDisplay != null && plainDisplay.equalsIgnoreCase(targetServer)) {
                    matches.add(entry);
                }
            }
            return matches;
        }
        String lower = trimmed.toLowerCase();
        for (RemoteResidenceEntry entry : remoteCache.values()) {
            if (entry.getResKey().equals(lower))
                matches.add(entry);
        }
        return matches;
    }

    public String getServerDisplayName(String serverName) {
        return plugin.getConfigManager().getCrossServerDisplayName(serverName);
    }

    public boolean tryCrossServerTeleport(Player player, String targetQuery, boolean resadmin) {
        if (!isEnabled() || player == null || targetQuery == null)
            return false;

        List<RemoteResidenceEntry> matches = findRemoteMatches(targetQuery);
        if (targetQuery.indexOf(':') < 0 && !resadmin)
            matches.removeIf(entry -> entry.isHidden()
                    && !entry.isOwner(player.getUniqueId())
                    && !entry.isSharedWith(player.getUniqueId()));
        if (matches.isEmpty())
            return false;

        if (matches.size() > 1) {
            StringBuilder sb = new StringBuilder();
            for (RemoteResidenceEntry e : matches) {
                if (sb.length() > 0)
                    sb.append(", ");
                sb.append(e.getQualifiedName());
            }
            lm.Residence_CrossServerAmbiguous.sendMessage(player, targetQuery, sb.toString());
            return true;
        }

        teleportToRemoteEntry(player, matches.get(0), resadmin);
        return true;
    }

    public void teleportToRemoteEntry(Player player, RemoteResidenceEntry entry, boolean resadmin) {
        if (player == null || entry == null)
            return;

        if (entry.isLocal()) {
            ClaimedResidence local = plugin.getResidenceManager().getByName(entry.getResName());
            if (local == null) {
                lm.Invalid_Residence.sendMessage(player);
                return;
            }
            player.performCommand((resadmin ? "resadmin" : "res") + " tp " + local.getName());
            return;
        }

        if (!isEnabled()) {
            lm.Invalid_Residence.sendMessage(player);
            return;
        }

        DatabaseStorageManager db = plugin.getDatabaseStorageManager();
        long ttl = plugin.getConfigManager().getCrossServerTeleportTimeout() * 1000L;
        UUID playerUuid = player.getUniqueId();

        player.sendMessage(CMIChatColor.translate("&aConnecting to server &6" + getServerDisplayName(entry.getServerName())
                + "&a -> residence &e" + entry.getResName() + "&a..."));

        Bukkit.getAsyncScheduler().runNow(plugin, task -> {
            try {
                db.savePendingTeleport(playerUuid, entry.getServerName(), entry.getResName(), resadmin, ttl);
            } catch (SQLException ex) {
                plugin.getLogger().log(Level.WARNING, "Failed to record cross-server teleport for " + player.getName(), ex);
                player.getScheduler().run(plugin, t -> player.sendMessage(CMIChatColor.RED + "Cross-server teleport failed due to database error."), null);
                return;
            }

            player.getScheduler().run(plugin, t -> {
                if (player.isOnline())
                    sendProxyConnect(player, entry.getServerName());
            }, null);
        });
    }

    public void updateCachedPlayerActivity(UUID uuid, String name, long lastSeen) {
        if (uuid == null || PlayerManager.isTempUUID(uuid))
            return;
        if (lastSeen > 0L) {
            cachedPlayerLastSeen.merge(uuid, lastSeen, Math::max);
        }
        if (name != null && !name.trim().isEmpty()) {
            String trimmed = name.trim();
            cachedPlayerNames.put(uuid, trimmed);
            cachedUuidByLowerName.put(trimmed.toLowerCase(Locale.ROOT), uuid);
        }
    }

    public void updateCachedPlayerActivitiesBatch(Map<UUID, Long> lastSeenMap, Map<UUID, String> namesMap) {
        if (lastSeenMap != null) {
            for (Map.Entry<UUID, Long> entry : lastSeenMap.entrySet()) {
                UUID uuid = entry.getKey();
                long ts = entry.getValue() == null ? 0L : entry.getValue();
                String name = namesMap == null ? null : namesMap.get(uuid);
                updateCachedPlayerActivity(uuid, name, ts);
            }
        }
        if (namesMap != null) {
            for (Map.Entry<UUID, String> entry : namesMap.entrySet()) {
                if (lastSeenMap == null || !lastSeenMap.containsKey(entry.getKey())) {
                    updateCachedPlayerActivity(entry.getKey(), entry.getValue(), 0L);
                }
            }
        }
    }

    public void refreshPlayerActivityCacheNow() {
        DatabaseStorageManager db = plugin.getDatabaseStorageManager();
        if (db == null || !db.isInitialized())
            return;
        try {
            List<PlayerActivityRecord> records = db.loadAllPlayerActivities();
            for (PlayerActivityRecord rec : records) {
                updateCachedPlayerActivity(rec.getPlayerUuid(), rec.getPlayerName(), rec.getLastSeen());
            }
        } catch (SQLException ex) {
            plugin.getLogger().log(Level.WARNING, "Failed to refresh player activity cache from database", ex);
        }
    }

    public long resolveEffectiveLastSeen(UUID uuid) {
        if (uuid == null || uuid.equals(plugin.getServerUUID()) || PlayerManager.isTempUUID(uuid))
            return 0L;
        Player online = Bukkit.getPlayer(uuid);
        if (online != null && online.isOnline())
            return System.currentTimeMillis();
        long best = cachedPlayerLastSeen.getOrDefault(uuid, 0L);
        ResidencePlayer rp = plugin.getPlayerManager().getResidencePlayer(uuid);
        if (rp != null && rp.getData() != null) {
            best = Math.max(best, rp.getData().getLastSeen());
        }
        return best;
    }

    public boolean isPlayerOnlineLocal(UUID uuid) {
        if (uuid == null)
            return false;
        Player online = Bukkit.getPlayer(uuid);
        return online != null && online.isOnline();
    }

    public String formatLastSeenValue(UUID uuid, boolean includeTime) {
        if (uuid == null || uuid.equals(plugin.getServerUUID()) || PlayerManager.isTempUUID(uuid)) {
            return lm.Residence_LastSeenUnknown.getMessage();
        }
        if (isPlayerOnlineLocal(uuid)) {
            return lm.Residence_LastSeenOnline.getMessage();
        }
        long ts = resolveEffectiveLastSeen(uuid);
        if (ts <= 0L) {
            return lm.Residence_LastSeenUnknown.getMessage();
        }
        String pattern = includeTime ? "yyyy-MM-dd HH:mm" : "yyyy-MM-dd";
        String dateStr = new SimpleDateFormat(pattern).format(new Date(ts));
        long days = Math.max(0L, (System.currentTimeMillis() - ts) / 86_400_000L);
        if (days == 0L) {
            return lm.Residence_LastSeenToday.getMessage(dateStr);
        }
        return lm.Residence_LastSeenDaysAgo.getMessage(dateStr, days);
    }

    public String getCachedPlayerName(UUID uuid) {
        if (uuid == null)
            return null;
        return cachedPlayerNames.get(uuid);
    }

    public UUID getCachedPlayerUuidByName(String name) {
        if (name == null || name.trim().isEmpty())
            return null;
        return cachedUuidByLowerName.get(name.trim().toLowerCase(Locale.ROOT));
    }

    public void recordPlayerActivityAsync(Player player) {
        if (player == null)
            return;
        UUID uuid = player.getUniqueId();
        String name = player.getName();
        long now = System.currentTimeMillis();
        updateCachedPlayerActivity(uuid, name, now);
        DatabaseStorageManager db = plugin.getDatabaseStorageManager();
        if (db == null || !db.isInitialized())
            return;
        String server = plugin.getStorageServerName();
        if (!plugin.isEnabled()) {
            try {
                db.upsertPlayerActivity(uuid, name, now, server);
            } catch (SQLException ex) {
                plugin.getLogger().log(Level.WARNING, "Failed to update player activity for " + name, ex);
            }
            return;
        }
        Bukkit.getAsyncScheduler().runNow(plugin, task -> {
            try {
                db.upsertPlayerActivity(uuid, name, now, server);
            } catch (SQLException ex) {
                plugin.getLogger().log(Level.WARNING, "Failed to update player activity for " + name, ex);
            }
        });
    }

    public void flushOnlinePlayerActivityNow() {
        Map<UUID, Long> lastSeenMap = new java.util.HashMap<>();
        Map<UUID, String> namesMap = new java.util.HashMap<>();
        long now = System.currentTimeMillis();
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online == null || online.getUniqueId() == null)
                continue;
            lastSeenMap.put(online.getUniqueId(), now);
            namesMap.put(online.getUniqueId(), online.getName());
        }
        if (lastSeenMap.isEmpty())
            return;
        updateCachedPlayerActivitiesBatch(lastSeenMap, namesMap);
        DatabaseStorageManager db = plugin.getDatabaseStorageManager();
        if (db == null || !db.isInitialized())
            return;
        try {
            db.upsertPlayerActivitiesBatch(lastSeenMap, namesMap, plugin.getStorageServerName());
        } catch (SQLException ex) {
            plugin.getLogger().log(Level.WARNING, "Failed to flush online player activity on disable", ex);
        }
    }

    public void seedLocalPlayerActivityNow() {
        Map<UUID, Long> lastSeenMap = new java.util.HashMap<>();
        Map<UUID, String> namesMap = new java.util.HashMap<>();
        long now = System.currentTimeMillis();
        for (org.bukkit.OfflinePlayer off : Bukkit.getOfflinePlayers()) {
            if (off == null || off.getUniqueId() == null)
                continue;
            long ts = off.isOnline() ? now : off.getLastPlayed();
            if (ts > 0L) {
                lastSeenMap.put(off.getUniqueId(), ts);
            }
            if (off.getName() != null) {
                namesMap.put(off.getUniqueId(), off.getName());
            }
        }
        updateCachedPlayerActivitiesBatch(lastSeenMap, namesMap);
        DatabaseStorageManager db = plugin.getDatabaseStorageManager();
        if (db == null || !db.isInitialized())
            return;
        if (!lastSeenMap.isEmpty()) {
            try {
                db.upsertPlayerActivitiesBatch(lastSeenMap, namesMap, plugin.getStorageServerName());
            } catch (SQLException ex) {
                plugin.getLogger().log(Level.WARNING, "Failed to seed local player activity into database", ex);
            }
        }
        refreshPlayerActivityCacheNow();
    }

    public void seedLocalPlayerActivityAsync() {
        Bukkit.getAsyncScheduler().runNow(plugin, task -> seedLocalPlayerActivityNow());
    }

    public void handlePlayerJoinArrival(Player player) {
        if (!isEnabled() || player == null)
            return;
        DatabaseStorageManager db = plugin.getDatabaseStorageManager();
        UUID uuid = player.getUniqueId();
        String server = getServerName();

        Bukkit.getAsyncScheduler().runNow(plugin, task -> {
            PendingTeleport pending;
            try {
                pending = db.consumePendingTeleport(uuid, server);
            } catch (SQLException ex) {
                plugin.getLogger().log(Level.WARNING, "Failed to check pending cross-server teleport for " + player.getName(), ex);
                return;
            }
            if (pending == null)
                return;

            player.getScheduler().runDelayed(plugin, t -> {
                if (!player.isOnline())
                    return;
                boolean destAdmin = plugin.getPermissionManager().isResidenceAdmin(player);
                String command = pending.isBypassPermission() && destAdmin ? "resadmin" : "res";
                player.performCommand(command + " tp " + pending.getResidenceName());
            }, null, 5L);
        });
    }

    private void sendProxyConnect(Player player, String targetServer) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(baos);
            out.writeUTF("Connect");
            out.writeUTF(targetServer);
            player.sendPluginMessage(plugin, plugin.getConfigManager().getCrossServerChannel(), baos.toByteArray());
        } catch (IOException ex) {
            plugin.getLogger().log(Level.WARNING, "Failed to send proxy Connect message for " + player.getName(), ex);
        }
    }
}

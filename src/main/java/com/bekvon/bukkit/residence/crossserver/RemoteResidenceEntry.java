package com.bekvon.bukkit.residence.crossserver;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

public final class RemoteResidenceEntry {

    private final String serverName;
    private final String resKey;
    private final String resName;
    private final UUID resUuid;
    private final String worldName;
    private final UUID ownerUuid;
    private final String ownerName;
    private final double tpX;
    private final double tpY;
    private final double tpZ;
    private final float tpYaw;
    private final float tpPitch;
    private final boolean hidden;
    private final boolean tpPublic;
    private final boolean listed;
    private final String alias;
    private final String description;
    private final String icon;
    private final int likes;
    private final long createTime;
    private final boolean local;
    private final Set<UUID> sharedUuids;

    public RemoteResidenceEntry(
            String serverName,
            String resKey,
            String resName,
            UUID resUuid,
            String worldName,
            UUID ownerUuid,
            String ownerName,
            double tpX,
            double tpY,
            double tpZ,
            float tpYaw,
            float tpPitch,
            boolean hidden,
            boolean tpPublic,
            boolean listed,
            String alias,
            String description,
            String icon,
            int likes,
            long createTime,
            boolean local) {
        this(serverName, resKey, resName, resUuid, worldName, ownerUuid, ownerName,
                tpX, tpY, tpZ, tpYaw, tpPitch, hidden, tpPublic, listed,
                alias, description, icon, likes, createTime, local, Collections.emptySet());
    }

    public RemoteResidenceEntry(
            String serverName,
            String resKey,
            String resName,
            UUID resUuid,
            String worldName,
            UUID ownerUuid,
            String ownerName,
            double tpX,
            double tpY,
            double tpZ,
            float tpYaw,
            float tpPitch,
            boolean hidden,
            boolean tpPublic,
            boolean listed,
            String alias,
            String description,
            String icon,
            int likes,
            long createTime,
            boolean local,
            Set<UUID> sharedUuids) {
        this.serverName = serverName == null ? "default" : serverName;
        this.resKey = resKey == null ? "" : resKey.toLowerCase();
        this.resName = resName == null ? "" : resName;
        this.resUuid = resUuid;
        this.worldName = worldName == null ? "" : worldName;
        this.ownerUuid = ownerUuid;
        this.ownerName = ownerName == null ? "Unknown" : ownerName;
        this.tpX = tpX;
        this.tpY = tpY;
        this.tpZ = tpZ;
        this.tpYaw = tpYaw;
        this.tpPitch = tpPitch;
        this.hidden = hidden;
        this.tpPublic = tpPublic;
        this.listed = listed;
        this.alias = alias;
        this.description = description;
        this.icon = icon;
        this.likes = likes;
        this.createTime = createTime;
        this.local = local;
        this.sharedUuids = (sharedUuids == null || sharedUuids.isEmpty())
                ? Collections.emptySet()
                : Collections.unmodifiableSet(new LinkedHashSet<>(sharedUuids));
    }

    public String getServerName() {
        return serverName;
    }

    public String getResKey() {
        return resKey;
    }

    public String getResName() {
        return resName;
    }

    public boolean isSubzone() {
        return resKey.indexOf('.') >= 0;
    }

    public String getQualifiedKey() {
        return serverName.toLowerCase() + ":" + resKey;
    }

    public String getQualifiedName() {
        return serverName + ":" + resName;
    }

    public UUID getResUuid() {
        return resUuid;
    }

    public String getWorldName() {
        return worldName;
    }

    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public double getTpX() {
        return tpX;
    }

    public double getTpY() {
        return tpY;
    }

    public double getTpZ() {
        return tpZ;
    }

    public float getTpYaw() {
        return tpYaw;
    }

    public float getTpPitch() {
        return tpPitch;
    }

    public boolean isHidden() {
        return hidden;
    }

    public boolean isTpPublic() {
        return tpPublic;
    }

    public boolean isListed() {
        return listed;
    }

    public String getAlias() {
        return alias;
    }

    public String getDisplayName() {
        return (alias != null && !alias.trim().isEmpty()) ? alias : resName;
    }

    public String getDescription() {
        return description;
    }

    public String getIcon() {
        return icon;
    }

    public int getLikes() {
        return likes;
    }

    public Set<UUID> getSharedUuids() {
        return sharedUuids;
    }

    public boolean isSharedWith(UUID playerUuid) {
        return playerUuid != null && sharedUuids.contains(playerUuid);
    }

    public boolean canViewerTeleport(UUID viewerUuid, boolean resadmin) {
        if (resadmin || tpPublic) {
            return true;
        }
        if (viewerUuid == null) {
            return false;
        }
        return (ownerUuid != null && ownerUuid.equals(viewerUuid)) || sharedUuids.contains(viewerUuid);
    }

    public String serializeSharedUuids() {
        if (sharedUuids.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(sharedUuids.size() * 37);
        for (UUID u : sharedUuids) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(u.toString());
        }
        return sb.toString();
    }

    public static Set<UUID> parseSharedUuids(String csv) {
        if (csv == null || csv.trim().isEmpty()) {
            return Collections.emptySet();
        }
        Set<UUID> out = new LinkedHashSet<>();
        for (String token : csv.split(",")) {
            String trimmed = token.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            try {
                out.add(UUID.fromString(trimmed));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return out.isEmpty() ? Collections.emptySet() : Collections.unmodifiableSet(out);
    }

    public long getCreateTime() {
        return createTime;
    }

    public boolean isLocal() {
        return local;
    }

    public boolean isOwner(UUID playerUuid) {
        return playerUuid != null && ownerUuid != null && ownerUuid.equals(playerUuid);
    }
}

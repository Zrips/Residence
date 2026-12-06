package com.bekvon.bukkit.residence.protection;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.bekvon.bukkit.residence.containers.Flags;

/**
 * 領地「授權給我（Shared With Me）」與成員角色分類的純邏輯判斷器。
 *
 * 授權判定規則：
 * 1. 該玩家在領地上至少有一項正向個人旗標（{@code true}）；
 * 2. 未被明確封鎖移動或傳送（{@code move != false} 且 {@code tp != false}）；
 * 3. 對該領地同時具備有效的 {@code move} 與 {@code tp} 權限（確保玩家真的能進得去也能傳送）。
 *
 * 藉此將「朋友授權領地」與「黑名單封鎖領地（tp:false / move:false）」徹底區分開來。
 */
public final class SharedAccessPolicy {

    public enum MemberRole {
        ADMIN,
        TRUSTED,
        BUILDER,
        NEIGHBOR,
        VISITOR,
        BLOCKED,
        CUSTOM
    }

    private SharedAccessPolicy() {
    }

    /**
     * 判斷某組領地旗標 + 個人旗標是否構成「有效授權給該玩家（可顯示於『授權給我』且允許檢視／收藏 hidden 領地）」。
     */
    public static boolean isSharedAccessible(Map<String, Boolean> residenceFlags, Map<String, Boolean> playerFlags) {
        if (playerFlags == null || playerFlags.isEmpty()) {
            return false;
        }
        boolean hasPositiveFlag = false;
        for (Boolean v : playerFlags.values()) {
            if (Boolean.TRUE.equals(v)) {
                hasPositiveFlag = true;
                break;
            }
        }
        if (!hasPositiveFlag) {
            return false;
        }

        Boolean pMove = lookupFlag(playerFlags, Flags.move.toString());
        Boolean pTp = lookupFlag(playerFlags, Flags.tp.toString());
        if (Boolean.FALSE.equals(pMove) || Boolean.FALSE.equals(pTp)) {
            return false;
        }

        boolean effectiveMove = resolveEffectiveFlag(residenceFlags, pMove, Flags.move.toString(), true);
        boolean effectiveTp = resolveEffectiveFlag(residenceFlags, pTp, Flags.tp.toString(), true);
        return effectiveMove && effectiveTp;
    }

    /**
     * 判斷該玩家是否被視為「受限／黑名單」。
     */
    public static boolean isBlockedMember(Map<String, Boolean> playerFlags) {
        if (playerFlags == null || playerFlags.isEmpty()) {
            return false;
        }
        Boolean pMove = lookupFlag(playerFlags, Flags.move.toString());
        Boolean pTp = lookupFlag(playerFlags, Flags.tp.toString());
        if (Boolean.FALSE.equals(pMove) || Boolean.FALSE.equals(pTp)) {
            return true;
        }
        boolean hasTrue = false;
        boolean hasFalse = false;
        for (Boolean v : playerFlags.values()) {
            if (Boolean.TRUE.equals(v)) {
                hasTrue = true;
            } else if (Boolean.FALSE.equals(v)) {
                hasFalse = true;
            }
        }
        return !hasTrue && hasFalse;
    }

    /**
     * 依據個人旗標組合自動分類成員角色，供成員管理 GUI 顯示標籤與分頁篩選。
     */
    public static MemberRole classifyMemberRole(Map<String, Boolean> residenceFlags, Map<String, Boolean> playerFlags) {
        if (isBlockedMember(playerFlags)) {
            return MemberRole.BLOCKED;
        }
        if (playerFlags == null || playerFlags.isEmpty()) {
            return MemberRole.CUSTOM;
        }
        if (Boolean.TRUE.equals(lookupFlag(playerFlags, Flags.admin.toString()))) {
            return MemberRole.ADMIN;
        }
        boolean build = Boolean.TRUE.equals(lookupFlag(playerFlags, Flags.build.toString()));
        boolean container = Boolean.TRUE.equals(lookupFlag(playerFlags, Flags.container.toString()));
        boolean use = Boolean.TRUE.equals(lookupFlag(playerFlags, Flags.use.toString()));
        boolean tp = resolveEffectiveFlag(residenceFlags, lookupFlag(playerFlags, Flags.tp.toString()), Flags.tp.toString(), true);
        if (build && container && use && tp) {
            return MemberRole.TRUSTED;
        }
        boolean place = Boolean.TRUE.equals(lookupFlag(playerFlags, Flags.place.toString()));
        boolean destroy = Boolean.TRUE.equals(lookupFlag(playerFlags, Flags.destroy.toString()));
        if (build || place || destroy) {
            return MemberRole.BUILDER;
        }
        if (Boolean.TRUE.equals(lookupFlag(playerFlags, Flags.neighbor.toString()))) {
            return MemberRole.NEIGHBOR;
        }
        if (isSharedAccessible(residenceFlags, playerFlags)) {
            return MemberRole.VISITOR;
        }
        return MemberRole.CUSTOM;
    }

    /**
     * 沿父領地鏈解析並合併有效的領地預設旗標（子領地覆寫父領地），供「授權給我」判定子領地繼承後的 {@code move} / {@code tp}。
     */
    public static Map<String, Boolean> resolveEffectiveResidenceFlags(ClaimedResidence res) {
        if (res == null) {
            return Collections.emptyMap();
        }
        List<ClaimedResidence> chain = new ArrayList<>();
        Set<ClaimedResidence> visited = new HashSet<>();
        ClaimedResidence cur = res;
        while (cur != null && visited.add(cur)) {
            chain.add(cur);
            cur = cur.getParent();
        }
        Map<String, Boolean> merged = new HashMap<>();
        for (int i = chain.size() - 1; i >= 0; i--) {
            ResidencePermissions perms = chain.get(i).getPermissions();
            if (perms != null && perms.getFlags() != null) {
                merged.putAll(new HashMap<>(perms.getFlags()));
            }
        }
        return merged;
    }

    public static Map<String, Boolean> resolveEffectivePlayerFlags(ClaimedResidence res, UUID playerUuid) {
        if (res == null || playerUuid == null) {
            return Collections.emptyMap();
        }
        List<ClaimedResidence> chain = new ArrayList<>();
        Set<ClaimedResidence> visited = new HashSet<>();
        ClaimedResidence cur = res;
        while (cur != null && visited.add(cur)) {
            chain.add(cur);
            cur = cur.getParent();
        }
        Map<String, Boolean> merged = new HashMap<>();
        for (int i = chain.size() - 1; i >= 0; i--) {
            ResidencePermissions perms = chain.get(i).getPermissions();
            if (perms == null)
                continue;
            Map<String, Boolean> pFlags = perms.getPlayerFlags(playerUuid);
            if (pFlags != null && !pFlags.isEmpty()) {
                merged.putAll(new HashMap<>(pFlags));
            }
        }
        return merged;
    }

    /**
     * 遞迴蒐集一塊領地底下所有層級的子領地（含巢狀子領地）。
     */
    public static List<ClaimedResidence> collectAllSubzonesRecursive(ClaimedResidence res) {
        if (res == null) {
            return Collections.emptyList();
        }
        List<ClaimedResidence> out = new ArrayList<>();
        Deque<ClaimedResidence> queue = new ArrayDeque<>();
        Set<ClaimedResidence> visited = new HashSet<>();
        visited.add(res);
        List<ClaimedResidence> direct = res.getSubzones();
        if (direct != null) {
            for (ClaimedResidence sub : direct) {
                if (sub != null && visited.add(sub)) {
                    queue.add(sub);
                }
            }
        }
        while (!queue.isEmpty()) {
            ClaimedResidence cur = queue.poll();
            out.add(cur);
            List<ClaimedResidence> children = cur.getSubzones();
            if (children != null) {
                for (ClaimedResidence child : children) {
                    if (child != null && visited.add(child)) {
                        queue.add(child);
                    }
                }
            }
        }
        return out;
    }

    /**
     * 蒐集一塊領地（含子領地）上所有符合「授權給我」條件的非擁有者玩家 UUID（供本服與跨服索引同步）。
     */
    public static Set<UUID> collectSharedPlayerUuids(ClaimedResidence res) {
        if (res == null || res.getPermissions() == null) {
            return Collections.emptySet();
        }
        ResidencePermissions perms = res.getPermissions();
        Map<String, Boolean> resFlags = resolveEffectiveResidenceFlags(res);
        Map<UUID, Map<String, Boolean>> rawPlayerFlags = perms.getPlayerFlags();
        if (rawPlayerFlags == null || rawPlayerFlags.isEmpty()) {
            return Collections.emptySet();
        }
        Map<UUID, Map<String, Boolean>> allPlayerFlags = new HashMap<>(rawPlayerFlags);
        UUID ownerUuid = res.getOwnerUUID();
        Set<UUID> out = new LinkedHashSet<>();
        for (Map.Entry<UUID, Map<String, Boolean>> entry : allPlayerFlags.entrySet()) {
            UUID uuid = entry.getKey();
            Map<String, Boolean> directFlags = entry.getValue();
            if (uuid == null || directFlags == null || directFlags.isEmpty()) {
                continue;
            }
            if (ownerUuid != null && ownerUuid.equals(uuid)) {
                continue;
            }
            Map<String, Boolean> effectivePFlags = res.getParent() == null
                    ? new HashMap<>(directFlags)
                    : resolveEffectivePlayerFlags(res, uuid);
            if (isSharedAccessible(resFlags, effectivePFlags)) {
                out.add(uuid);
            }
        }
        return out.isEmpty() ? Collections.emptySet() : Collections.unmodifiableSet(out);
    }

    private static Boolean lookupFlag(Map<String, Boolean> flags, String key) {
        if (flags == null || key == null) {
            return null;
        }
        Boolean direct = flags.get(key);
        if (direct != null) {
            return direct;
        }
        return flags.get(key.toLowerCase(Locale.ROOT));
    }

    private static boolean resolveEffectiveFlag(Map<String, Boolean> residenceFlags, Boolean playerOverride, String key, boolean defaultWhenUnset) {
        if (playerOverride != null) {
            return playerOverride;
        }
        Boolean resVal = lookupFlag(residenceFlags, key);
        if (resVal != null) {
            return resVal;
        }
        return defaultWhenUnset;
    }
}

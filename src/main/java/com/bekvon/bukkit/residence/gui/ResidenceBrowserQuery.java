package com.bekvon.bukkit.residence.gui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import java.util.function.ToLongFunction;

import com.bekvon.bukkit.residence.crossserver.RemoteResidenceEntry;
import com.bekvon.bukkit.residence.gui.ResidenceListGui.FilterMode;
import com.bekvon.bukkit.residence.gui.ResidenceListGui.SortMode;

/**
 * 領地瀏覽清單的純篩選、搜尋與排序核心（無 Bukkit 依賴，便於單元與 E2E 測試驗證）。
 *
 * 關鍵規則：
 * 1. {@link FilterMode#ALL} 預設啟用 {@code tpOnly = true}（只顯示檢視者可傳送的領地，管理員或手動關閉開關可看全部）。
 * 2. {@link FilterMode#SHARED} 顯示「授權給檢視者（含對方設為 hidden 的領地）」且非本人擁有的領地。
 * 3. {@link FilterMode#PINNED} 顯示已收藏領地；若該領地為 hidden 且檢視者已不再是擁有者／管理員／被授權者，會自動隱藏。
 * 4. 關鍵字搜尋同時比對領地代號、別名、擁有者名稱與描述（不分大小寫）。
 */
public final class ResidenceBrowserQuery {

    private ResidenceBrowserQuery() {
    }

    public static boolean matchesKeyword(RemoteResidenceEntry entry, String query) {
        if (query == null || query.trim().isEmpty()) {
            return true;
        }
        if (entry == null) {
            return false;
        }
        String needle = query.trim().toLowerCase(Locale.ROOT);
        if (entry.getResName() != null && entry.getResName().toLowerCase(Locale.ROOT).contains(needle)) {
            return true;
        }
        if (entry.getAlias() != null && entry.getAlias().toLowerCase(Locale.ROOT).contains(needle)) {
            return true;
        }
        if (entry.getOwnerName() != null && entry.getOwnerName().toLowerCase(Locale.ROOT).contains(needle)) {
            return true;
        }
        return entry.getDescription() != null && entry.getDescription().toLowerCase(Locale.ROOT).contains(needle);
    }

    public static List<RemoteResidenceEntry> filterAndSort(
            List<RemoteResidenceEntry> raw,
            UUID viewerUuid,
            FilterMode filter,
            SortMode sort,
            String serverFilter,
            UUID ownerFilter,
            boolean archivedHolderOnly,
            boolean tpOnly,
            String searchQuery,
            boolean resadmin,
            boolean showHiddenToOwner,
            Predicate<RemoteResidenceEntry> isPinnedFn,
            Predicate<RemoteResidenceEntry> isArchivedHolderFn,
            Function<RemoteResidenceEntry, UUID> archivedOriginalOwnerUuidFn,
            ToIntFunction<RemoteResidenceEntry> likesFn,
            ToLongFunction<RemoteResidenceEntry> ownerLastSeenFn) {

        List<RemoteResidenceEntry> filtered = new ArrayList<>();
        if (raw != null) {
            for (RemoteResidenceEntry entry : raw) {
                if (entry == null) {
                    continue;
                }
                if (serverFilter != null && !serverFilter.equalsIgnoreCase(entry.getServerName())) {
                    continue;
                }
                if (!matchesKeyword(entry, searchQuery)) {
                    continue;
                }

                boolean isOwner = viewerUuid != null && entry.isOwner(viewerUuid);
                boolean isShared = viewerUuid != null && !isOwner && entry.isSharedWith(viewerUuid);
                boolean isPinned = isPinnedFn != null && isPinnedFn.test(entry);
                boolean isEntryArchived = isArchivedHolderFn != null && isArchivedHolderFn.test(entry);

                if (archivedHolderOnly) {
                    if (!isEntryArchived) {
                        continue;
                    }
                    if (!resadmin && (entry.isHidden() || !entry.isListed())) {
                        continue;
                    }
                    filtered.add(entry);
                    continue;
                }

                if (ownerFilter != null) {
                    boolean matchesOwner = entry.isOwner(ownerFilter);
                    boolean matchesArchivedOrig = false;
                    if (!matchesOwner && isEntryArchived && archivedOriginalOwnerUuidFn != null) {
                        UUID orig = archivedOriginalOwnerUuidFn.apply(entry);
                        matchesArchivedOrig = ownerFilter.equals(orig);
                    }
                    if (!matchesOwner && !matchesArchivedOrig) {
                        continue;
                    }
                    boolean viewerIsTarget = viewerUuid != null && viewerUuid.equals(ownerFilter);
                    if (!resadmin && !isOwner && !viewerIsTarget && !isShared && (entry.isHidden() || !entry.isListed())) {
                        continue;
                    }
                    filtered.add(entry);
                    continue;
                }

                FilterMode effectiveFilter = filter == null ? FilterMode.ALL : filter;
                switch (effectiveFilter) {
                case MINE:
                    if (!isOwner) {
                        if (isEntryArchived && archivedOriginalOwnerUuidFn != null && viewerUuid != null) {
                            UUID orig = archivedOriginalOwnerUuidFn.apply(entry);
                            if (!viewerUuid.equals(orig)) {
                                continue;
                            }
                        } else {
                            continue;
                        }
                    }
                    break;
                case SHARED:
                    if (!isShared) {
                        continue;
                    }
                    break;
                case PINNED:
                    if (!isPinned) {
                        continue;
                    }
                    // 若為 hidden 領地，僅允許擁有者、管理員或「目前仍具有效授權」的朋友看見；一旦權限撤銷立即隱藏
                    if (!resadmin && !isOwner && !isShared && (entry.isHidden() || !entry.isListed())) {
                        continue;
                    }
                    break;
                case ALL:
                default:
                    if (!resadmin && (!entry.isListed() || entry.isHidden())) {
                        if (!(isOwner && showHiddenToOwner)) {
                            continue;
                        }
                    }
                    if (tpOnly && !entry.canViewerTeleport(viewerUuid, resadmin)) {
                        continue;
                    }
                    break;
                }
                filtered.add(entry);
            }
        }

        SortMode effectiveSort = sort == null ? SortMode.DEFAULT : sort;
        Comparator<RemoteResidenceEntry> comparator;
        switch (effectiveSort) {
        case LIKES:
            comparator = Comparator.<RemoteResidenceEntry>comparingInt(e -> likesFn != null ? likesFn.applyAsInt(e) : e.getLikes()).reversed()
                    .thenComparing(RemoteResidenceEntry::getResName, String.CASE_INSENSITIVE_ORDER);
            break;
        case NAME:
            comparator = Comparator.comparing(RemoteResidenceEntry::getResName, String.CASE_INSENSITIVE_ORDER);
            break;
        case NEWEST:
            comparator = Comparator.comparingLong(RemoteResidenceEntry::getCreateTime).reversed()
                    .thenComparing(RemoteResidenceEntry::getResName, String.CASE_INSENSITIVE_ORDER);
            break;
        case ACTIVE:
            comparator = Comparator.<RemoteResidenceEntry>comparingLong(e -> ownerLastSeenFn != null ? ownerLastSeenFn.applyAsLong(e) : 0L).reversed()
                    .thenComparing(Comparator.comparingLong(RemoteResidenceEntry::getCreateTime).reversed())
                    .thenComparing(RemoteResidenceEntry::getResName, String.CASE_INSENSITIVE_ORDER);
            break;
        case DEFAULT:
        default:
            comparator = Comparator.<RemoteResidenceEntry>comparingInt(e -> (isPinnedFn != null && isPinnedFn.test(e)) ? 0 : 1)
                    .thenComparing(Comparator.<RemoteResidenceEntry>comparingInt(e -> likesFn != null ? likesFn.applyAsInt(e) : e.getLikes()).reversed())
                    .thenComparing(RemoteResidenceEntry::getResName, String.CASE_INSENSITIVE_ORDER);
            break;
        }
        filtered.sort(comparator);
        return filtered;
    }
}

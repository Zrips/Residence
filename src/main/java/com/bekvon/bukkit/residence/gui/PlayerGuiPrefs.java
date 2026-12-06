package com.bekvon.bukkit.residence.gui;

import java.util.Locale;

import com.bekvon.bukkit.residence.gui.ResidenceListGui.SortMode;

/**
 * 玩家個人 GUI 偏好設定（跨重開／跨分流保留）。
 */
public final class PlayerGuiPrefs {

    private final boolean tpOnly;
    private final SortMode sortMode;
    private final FlagCategory flagCategory;
    private final long updatedAt;

    public PlayerGuiPrefs(boolean tpOnly, SortMode sortMode, FlagCategory flagCategory) {
        this(tpOnly, sortMode, flagCategory, System.currentTimeMillis());
    }

    public PlayerGuiPrefs(boolean tpOnly, SortMode sortMode, FlagCategory flagCategory, long updatedAt) {
        this.tpOnly = tpOnly;
        this.sortMode = sortMode == null ? SortMode.DEFAULT : sortMode;
        this.flagCategory = flagCategory == null ? FlagCategory.CORE : flagCategory;
        this.updatedAt = updatedAt;
    }

    public static PlayerGuiPrefs defaults() {
        return new PlayerGuiPrefs(true, SortMode.DEFAULT, FlagCategory.CORE, 0L);
    }

    public boolean isTpOnly() {
        return tpOnly;
    }

    public SortMode getSortMode() {
        return sortMode;
    }

    public FlagCategory getFlagCategory() {
        return flagCategory;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public PlayerGuiPrefs withBrowserPrefs(boolean tpOnly, SortMode sortMode) {
        return new PlayerGuiPrefs(tpOnly, sortMode, this.flagCategory, System.currentTimeMillis());
    }

    public PlayerGuiPrefs withFlagCategory(FlagCategory flagCategory) {
        return new PlayerGuiPrefs(this.tpOnly, this.sortMode, flagCategory, System.currentTimeMillis());
    }

    public static SortMode parseSortMode(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return SortMode.DEFAULT;
        }
        try {
            return SortMode.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return SortMode.DEFAULT;
        }
    }

    public static FlagCategory parseFlagCategory(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return FlagCategory.CORE;
        }
        try {
            return FlagCategory.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return FlagCategory.CORE;
        }
    }
}

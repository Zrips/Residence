package com.bekvon.bukkit.residence.gui;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import com.bekvon.bukkit.residence.containers.Flags;
import com.bekvon.bukkit.residence.containers.lm;

import com.bekvon.bukkit.residence.compat.CMIMaterial;

/**
 * 領地權限旗標分類與搜尋比對工具，供 /res set、/res pset 與管理員批量旗標選擇器共用。
 */
public enum FlagCategory {
    CORE(CMIMaterial.NETHER_STAR, lm.Gui_Flags_Cat_Core),
    BUILDING(CMIMaterial.BRICKS, lm.Gui_Flags_Cat_Building),
    MOBS(CMIMaterial.IRON_SWORD, lm.Gui_Flags_Cat_Mobs),
    ENVIRONMENT(CMIMaterial.REDSTONE, lm.Gui_Flags_Cat_Environment),
    ADMIN(CMIMaterial.COMMAND_BLOCK, lm.Gui_Flags_Cat_Admin),
    MODIFIED(CMIMaterial.WRITABLE_BOOK, lm.Gui_Flags_Cat_Modified),
    ALL(CMIMaterial.CHEST, lm.Gui_Flags_Cat_All);

    private static final Set<String> CORE_FLAGS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "build", "destroy", "place", "container", "container-put", "container-take",
            "use", "door", "button", "lever", "pressure", "tp", "move",
            "harvest", "trade", "pvp", "hidden", "neighbor", "shop", "admin",
            "animalkilling", "mobkilling", "riding", "leash", "shear", "itemdrop", "itempickup"
    )));

    private static final Set<String> ADMIN_FLAGS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "admin", "hidden", "subzone", "neighbor", "nocleanup", "shop", "command",
            "coords", "chat", "title", "visualizer", "keepinv", "keepexp", "nodurability",
            "safezone", "bank", "backup", "nomobs", "overridepvp", "respawn"
    )));

    private static final Set<String> MOBS_FLAGS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "animals", "canimals", "nanimals", "sanimals", "monsters", "cmonsters", "nmonsters", "smonsters",
            "animalkilling", "mobkilling", "mobexpdrop", "mobitemdrop", "mobgriefing", "animalgriefing",
            "animal-spawn-egg", "monster-spawn-egg", "villager-convert", "trial-spawner", "phantomspawn",
            "witherspawn", "witherdamage", "witherdestruction", "creeper", "explode", "tnt", "windexplode",
            "damage", "pvp", "friendlyfire", "raid", "riding", "leash", "shear", "breed", "egg", "hook",
            "shoot", "potionthrowing", "push", "snowball", "trample", "golemopenchest", "nametag", "trade"
    )));

    private static final Set<String> ENVIRONMENT_FLAGS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "flow", "waterflow", "lavaflow", "flowinprotection", "firespread", "ignite", "burn",
            "piston", "pistonprotection", "diode", "grow", "dryup", "iceform", "icemelt", "snowtrail",
            "spread", "skulk", "decay", "fallinprotection", "hotfloor", "falling",
            "day", "night", "sun", "rain", "glow", "healing", "feed", "fly", "nofly",
            "jump2", "jump3", "wspeed1", "wspeed2", "minecartsuction", "riptide", "lunge"
    )));

    private final CMIMaterial icon;
    private final lm titleKey;

    FlagCategory(CMIMaterial icon, lm titleKey) {
        this.icon = icon;
        this.titleKey = titleKey;
    }

    public CMIMaterial getIcon() {
        return icon;
    }

    public lm getTitleKey() {
        return titleKey;
    }

    public String getDisplayName() {
        return titleKey.getMessage();
    }

    /**
     * 取得指定旗標的所屬功能分類（不包含 CORE / MODIFIED / ALL 虛擬檢視）。
     */
    public static FlagCategory primaryCategoryOf(String flagKey) {
        if (flagKey == null) {
            return BUILDING;
        }
        String lower = flagKey.toLowerCase(Locale.ROOT);
        if (ADMIN_FLAGS.contains(lower)) {
            return ADMIN;
        }
        if (MOBS_FLAGS.contains(lower)) {
            return MOBS;
        }
        if (ENVIRONMENT_FLAGS.contains(lower)) {
            return ENVIRONMENT;
        }
        return BUILDING;
    }

    public static boolean matchesCategory(FlagCategory category, String flagKey, boolean isModified) {
        if (category == null || category == ALL) {
            return true;
        }
        if (category == MODIFIED) {
            return isModified;
        }
        if (flagKey == null) {
            return false;
        }
        String lower = flagKey.toLowerCase(Locale.ROOT);
        if (category == CORE) {
            return CORE_FLAGS.contains(lower);
        }
        return primaryCategoryOf(lower) == category;
    }

    /**
     * 同時比對英文旗標代號、翻譯名稱（例如繁中「箱子」「門」）與說明文字。
     */
    public static boolean matchesSearch(String flagKey, String translatedName, String description, String query) {
        if (query == null || query.trim().isEmpty()) {
            return true;
        }
        String needle = query.trim().toLowerCase(Locale.ROOT);
        if (flagKey != null && flagKey.toLowerCase(Locale.ROOT).contains(needle)) {
            return true;
        }
        if (translatedName != null && translatedName.toLowerCase(Locale.ROOT).contains(needle)) {
            return true;
        }
        return description != null && description.toLowerCase(Locale.ROOT).contains(needle);
    }

    public static boolean matchesSearch(Flags flag, String flagKey, String query) {
        String translated = null;
        String desc = null;
        if (flag != null) {
            try {
                translated = flag.getName();
            } catch (Throwable ignored) {
            }
            desc = flag.getDesc();
        }
        return matchesSearch(flagKey, translated, desc, query);
    }
}

package com.bekvon.bukkit.residence.compat;

import org.bukkit.Bukkit;

public enum Version {
    v1_7_10(10710),
    v1_7_R4(10710),
    v1_8_0(10800),
    v1_9_0(10900),
    v1_9_R1(10900),
    v1_10_0(11000),
    v1_11_2(11102),
    v1_12_0(11200),
    v1_12_R1(11200),
    v1_13_0(11300),
    v1_13_R1(11300),
    v1_13_R2(11302),
    v1_14_0(11400),
    v1_14_R1(11400),
    v1_15_0(11500),
    v1_16_0(11600),
    v1_16_5(11605),
    v1_17_0(11700),
    v1_18_2(11802),
    v1_19_0(11900),
    v1_19_3(11903),
    v1_19_4(11904),
    v1_20_0(12000),
    v1_20_2(12002),
    v1_20_4(12004),
    v1_20_5(12005),
    v1_20_R4(12005),
    v1_21_0(12100),
    v1_21_8(12108),
    v1_21_9(12109),
    v26_1_2(260102),
    v26_2_0(260200),
    v26_3_0(260300);

    public enum Platform {
        FOLIA, PAPER, SPIGOT, CRAFTBUKKIT
    }

    private final int value;
    private static final Version CURRENT;
    private static final Platform PLATFORM;
    private static final boolean TEST_SERVER;

    static {
        boolean isTest = false;
        Platform plat = Platform.PAPER;
        Version detected = v26_2_0;
        try {
            if (Bukkit.getServer() == null) {
                isTest = true;
            } else {
                String name = Bukkit.getServer().getName();
                if (hasClass("io.papermc.paper.threadedregions.RegionizedServer")) {
                    plat = Platform.FOLIA;
                } else if (hasClass("io.papermc.paper.configuration.Configuration")
                        || hasClass("com.destroystokyo.paper.PaperConfig")
                        || (name != null && (name.equalsIgnoreCase("Paper") || name.equalsIgnoreCase("Leaf") || name.equalsIgnoreCase("Purpur")))) {
                    plat = Platform.PAPER;
                } else if (hasClass("org.spigotmc.SpigotConfig")) {
                    plat = Platform.SPIGOT;
                } else {
                    plat = Platform.CRAFTBUKKIT;
                }
                detected = parseBukkitVersion(Bukkit.getBukkitVersion());
            }
        } catch (Throwable ignored) {
            isTest = true;
        }
        TEST_SERVER = isTest;
        PLATFORM = plat;
        CURRENT = detected;
    }

    Version(int value) {
        this.value = value;
    }

    private static boolean hasClass(String name) {
        try {
            Class.forName(name);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    static Version parseBukkitVersion(String raw) {
        if (raw == null || raw.isEmpty())
            return v26_2_0;
        String core = raw.split("-", 2)[0];
        String[] parts = core.split("\\.");
        try {
            int major = parts.length > 0 ? Integer.parseInt(parts[0]) : 26;
            int minor = parts.length > 1 ? Integer.parseInt(parts[1]) : 2;
            int patch = parts.length > 2 ? Integer.parseInt(parts[2]) : 0;
            int code = major >= 20 ? (major * 10000 + minor * 100 + patch) : (major * 10000 + minor * 100 + patch);
            Version best = v1_8_0;
            for (Version v : values()) {
                if (v.value <= code && v.value >= best.value) {
                    best = v;
                }
            }
            return best;
        } catch (NumberFormatException ex) {
            return v26_2_0;
        }
    }

    public int getValue() {
        return value;
    }

    public static Version getCurrent() {
        return CURRENT;
    }

    public static Platform getPlatform() {
        return PLATFORM;
    }

    public static boolean isPaperBranch() {
        return PLATFORM == Platform.PAPER || PLATFORM == Platform.FOLIA;
    }

    public static boolean isFolia() {
        return PLATFORM == Platform.FOLIA;
    }

    public static boolean isSpigot() {
        return PLATFORM == Platform.SPIGOT;
    }

    public static boolean isTestServer() {
        return TEST_SERVER;
    }

    public static boolean isCurrentEqualOrHigher(Version v) {
        return CURRENT.value >= v.value;
    }

    public static boolean isCurrentHigher(Version v) {
        return CURRENT.value > v.value;
    }

    public static boolean isCurrentLower(Version v) {
        return CURRENT.value < v.value;
    }

    public static boolean isCurrentEqualOrLower(Version v) {
        return CURRENT.value <= v.value;
    }

    public static boolean isCurrentEqual(Version v) {
        return CURRENT.value == v.value;
    }
}

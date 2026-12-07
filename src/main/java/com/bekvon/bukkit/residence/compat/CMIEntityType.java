package com.bekvon.bukkit.residence.compat;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;

public enum CMIEntityType {
    ALLAY,
    ARMADILLO,
    AXOLOTL,
    BEE,
    BREEZE_WIND_CHARGE,
    CAMEL,
    CAMEL_HUSK,
    CAT,
    CHICKEN,
    COPPER_GOLEM,
    COW,
    CREEPER,
    DONKEY,
    ENDER_CRYSTAL("END_CRYSTAL"),
    ENDER_DRAGON,
    ENDER_PEARL,
    EXPERIENCE_BOTTLE,
    FIREBALL,
    FIREWORK_ROCKET,
    FOX,
    FROG,
    GHAST,
    GOAT,
    HAPPY_GHAST,
    HOGLIN,
    HORSE,
    LINGERING_POTION,
    LLAMA,
    MOOSHROOM,
    MULE,
    NAUTILUS,
    OCELOT,
    PANDA,
    PARROT,
    PHANTOM,
    PIG,
    RABBIT,
    SHEEP,
    SHULKER,
    SKELETON_HORSE,
    SLIME,
    SMALL_FIREBALL,
    SNIFFER,
    SPLASH_POTION,
    STRIDER,
    TNT,
    TNT_MINECART,
    TRADER_LLAMA,
    TURTLE,
    WIND_CHARGE,
    WITHER,
    WITHER_SKULL,
    WOLF,
    ZOMBIE_HORSE,
    ZOMBIE_NAUTILUS,
    UNKNOWN;

    private static final EnumMap<EntityType, CMIEntityType> BY_BUKKIT = new EnumMap<>(EntityType.class);
    private static final Map<String, CMIEntityType> BY_NAME = new HashMap<>();

    static {
        for (CMIEntityType ct : values()) {
            BY_NAME.put(ct.name(), ct);
            for (EntityType et : EntityType.values()) {
                if (et.name().equals(ct.bukkitName)) {
                    BY_BUKKIT.put(et, ct);
                }
            }
        }
    }

    private final String bukkitName;

    CMIEntityType() {
        this.bukkitName = name();
    }

    CMIEntityType(String bukkitName) {
        this.bukkitName = bukkitName;
    }

    public static CMIEntityType get(Entity entity) {
        return entity == null ? null : get(entity.getType());
    }

    public static CMIEntityType get(EntityType type) {
        if (type == null)
            return null;
        CMIEntityType hit = BY_BUKKIT.get(type);
        if (hit != null)
            return hit;
        return BY_NAME.get(type.name());
    }
}

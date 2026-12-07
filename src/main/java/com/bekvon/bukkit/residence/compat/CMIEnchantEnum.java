package com.bekvon.bukkit.residence.compat;

import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.enchantments.Enchantment;

public enum CMIEnchantEnum {
    LUCK_OF_THE_SEA("luck_of_the_sea"),
    UNBREAKING("unbreaking");

    private final String key;

    CMIEnchantEnum(String key) {
        this.key = key;
    }

    @SuppressWarnings("deprecation")
    public Enchantment getEnchantment() {
        try {
            Enchantment e = Registry.ENCHANTMENT.get(NamespacedKey.minecraft(key));
            if (e != null)
                return e;
        } catch (Throwable ignored) {
        }
        return Enchantment.getByKey(NamespacedKey.minecraft(key));
    }
}

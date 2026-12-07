package com.bekvon.bukkit.residence.compat;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

public class CMIItemStack {

    private final ItemStack itemStack;

    public CMIItemStack(Material mat) {
        this.itemStack = new ItemStack(mat == null ? Material.STONE : mat);
    }

    public CMIItemStack(CMIMaterial mat) {
        this.itemStack = mat != null ? mat.newItemStack() : new ItemStack(Material.STONE);
    }

    public CMIItemStack(ItemStack itemStack) {
        this.itemStack = itemStack == null ? new ItemStack(Material.AIR) : itemStack;
    }

    public ItemStack getItemStack() {
        return itemStack;
    }

    public Material getType() {
        return itemStack.getType();
    }

    public CMIMaterial getCMIType() {
        return CMIMaterial.get(itemStack.getType());
    }

    public String getRealName() {
        return itemStack.getType().name();
    }

    public static ItemStack getItemInMainHand(Player player) {
        if (player == null)
            return null;
        return player.getInventory().getItemInMainHand();
    }

    public static ItemStack getItemInOffHand(Player player) {
        if (player == null)
            return null;
        return player.getInventory().getItemInOffHand();
    }

    public static CMIItemStack deserialize(String input) {
        return deserialize(input, null);
    }

    public static CMIItemStack deserialize(String input, CMIAsyncHead asyncHead) {
        if (input == null || input.trim().isEmpty()) {
            return new CMIItemStack(Material.STONE);
        }
        String trimmed = input.trim();
        if (trimmed.toLowerCase().startsWith("head:") || trimmed.toLowerCase().startsWith("player_head:")) {
            String owner = trimmed.substring(trimmed.indexOf(':') + 1).trim();
            ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
            if (!owner.isEmpty() && Bukkit.getServer() != null && skull.getItemMeta() instanceof SkullMeta) {
                SkullMeta meta = (SkullMeta) skull.getItemMeta();
                try {
                    meta.setOwningPlayer(Bukkit.getOfflinePlayer(owner));
                    skull.setItemMeta(meta);
                } catch (Throwable ignored) {
                }
            }
            return new CMIItemStack(skull);
        }

        String[] parts = trimmed.split("[:;]", 3);
        Material mat = Material.matchMaterial(parts[0].trim().toUpperCase().replace(' ', '_'));
        if (mat == null) {
            CMIMaterial cm = CMIMaterial.get(parts[0]);
            mat = cm.getMaterial();
        }
        if (mat == null || mat == Material.AIR || !mat.isItem()) {
            mat = Material.STONE;
        }
        int amount = 1;
        if (parts.length > 1) {
            try {
                int parsed = Integer.parseInt(parts[1].trim());
                if (parsed > 0 && parsed <= 64) {
                    amount = parsed;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return new CMIItemStack(new ItemStack(mat, amount));
    }
}

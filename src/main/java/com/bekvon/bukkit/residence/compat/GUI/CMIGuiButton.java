package com.bekvon.bukkit.residence.compat.GUI;

import java.util.Arrays;
import java.util.List;

import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import com.bekvon.bukkit.residence.compat.CMIChatColor;
import com.bekvon.bukkit.residence.compat.CMIMaterial;
import com.bekvon.bukkit.residence.compat.GUI.GUIManager.GUIClickType;

public class CMIGuiButton {

    private int slot;
    private ItemStack item;
    private CMIGui gui;

    public CMIGuiButton(int slot, ItemStack item) {
        this.slot = slot;
        this.item = item;
    }

    public CMIGuiButton(int slot, CMIMaterial mat) {
        this.slot = slot;
        this.item = mat != null ? mat.newItemStack() : CMIMaterial.STONE.newItemStack();
    }

    public int getSlot() {
        return slot;
    }

    public void setSlot(int slot) {
        this.slot = slot;
    }

    public ItemStack getItem() {
        return item;
    }

    public void setItem(ItemStack item) {
        this.item = item;
    }

    public void setItem(CMIMaterial mat) {
        this.item = mat != null ? mat.newItemStack() : CMIMaterial.STONE.newItemStack();
    }

    public CMIGuiButton setName(String name) {
        if (item == null || name == null)
            return this;
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(CMIChatColor.translate(name));
            item.setItemMeta(meta);
        }
        return this;
    }

    public CMIGuiButton addLore(List<String> lore) {
        if (item == null || lore == null)
            return this;
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            List<String> existing = meta.getLore();
            if (existing == null)
                existing = new java.util.ArrayList<>();
            for (String line : lore) {
                existing.add(CMIChatColor.translate(line));
            }
            meta.setLore(existing);
            item.setItemMeta(meta);
        }
        return this;
    }

    public CMIGuiButton addLore(String... lines) {
        if (lines != null) {
            addLore(Arrays.asList(lines));
        }
        return this;
    }

    public CMIGuiButton hideItemFlags() {
        if (item == null)
            return this;
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.addItemFlags(ItemFlag.values());
            item.setItemMeta(meta);
        }
        return this;
    }

    public void setGui(CMIGui gui) {
        this.gui = gui;
    }

    public void update() {
        if (gui != null) {
            gui.updateButton(this);
        }
    }

    public void updateLooks() {
    }

    public void click(GUIClickType type) {
    }
}

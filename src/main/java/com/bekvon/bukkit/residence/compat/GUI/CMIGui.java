package com.bekvon.bukkit.residence.compat.GUI;

import java.util.HashMap;
import java.util.Map;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import com.bekvon.bukkit.residence.compat.CMIChatColor;
import com.bekvon.bukkit.residence.compat.PageInfo;
import com.bekvon.bukkit.residence.compat.GUI.GUIManager.GUIClickType;
import com.bekvon.bukkit.residence.compat.GUI.GUIManager.GUIRows;

public class CMIGui implements InventoryHolder {

    private final Player player;
    private String title = "";
    private GUIRows invSize = GUIRows.r6;
    private final Map<Integer, CMIGuiButton> buttons = new HashMap<>();
    private Inventory inventory;
    private ItemStack fillerItem;

    public CMIGui(Player player) {
        this.player = player;
    }

    public Player getPlayer() {
        return player;
    }

    public void setTitle(String title) {
        this.title = title == null ? "" : CMIChatColor.translate(title);
    }

    public String getTitle() {
        return title;
    }

    public void setInvSize(GUIRows rows) {
        if (rows != null) {
            this.invSize = rows;
        }
    }

    public void setInvSize(int rows) {
        int clamped = Math.max(1, Math.min(6, rows));
        this.invSize = GUIRows.values()[clamped - 1];
    }

    public GUIRows getInvSize() {
        return invSize;
    }

    public void addButton(CMIGuiButton button) {
        if (button != null && button.getSlot() >= 0 && button.getSlot() < invSize.getFields()) {
            button.setGui(this);
            button.updateLooks();
            buttons.put(button.getSlot(), button);
            if (inventory != null) {
                inventory.setItem(button.getSlot(), button.getItem());
            }
        }
    }

    public void updateButton(CMIGuiButton button) {
        if (button != null && inventory != null && button.getSlot() >= 0 && button.getSlot() < inventory.getSize()) {
            inventory.setItem(button.getSlot(), button.getItem());
        }
    }

    public CMIGuiButton getButton(int slot) {
        return buttons.get(slot);
    }

    public void fillEmptyButtons() {
        if (fillerItem == null) {
            fillerItem = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
            ItemMeta meta = fillerItem.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(" ");
                fillerItem.setItemMeta(meta);
            }
        }
        int size = invSize.getFields();
        for (int i = 0; i < size; i++) {
            if (!buttons.containsKey(i)) {
                buttons.put(i, new CMIGuiButton(i, fillerItem.clone()));
            }
        }
    }

    public void addPagination(PageInfo pi) {
        if (pi == null || pi.getTotalPages() <= 1)
            return;
        int size = invSize.getFields();
        int prevSlot = size - 9;
        if (buttons.containsKey(prevSlot) && !buttons.containsKey(prevSlot + 1)) {
            prevSlot = prevSlot + 1;
        }
        int nextSlot = size - 1;
        if (pi.getCurrentPage() > 1 && !buttons.containsKey(prevSlot)) {
            ItemStack prev = new ItemStack(Material.ARROW);
            ItemMeta meta = prev.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(CMIChatColor.translate("&e« &6上一頁 &7(" + (pi.getCurrentPage() - 1) + "/" + pi.getTotalPages() + ")"));
                prev.setItemMeta(meta);
            }
            addButton(new CMIGuiButton(prevSlot, prev) {
                @Override
                public void click(GUIClickType type) {
                    pageChange(pi.getCurrentPage() - 1);
                }
            });
        }
        if (pi.getCurrentPage() < pi.getTotalPages() && !buttons.containsKey(nextSlot)) {
            ItemStack next = new ItemStack(Material.ARROW);
            ItemMeta meta = next.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(CMIChatColor.translate("&6下一頁 &e» &7(" + (pi.getCurrentPage() + 1) + "/" + pi.getTotalPages() + ")"));
                next.setItemMeta(meta);
            }
            addButton(new CMIGuiButton(nextSlot, next) {
                @Override
                public void click(GUIClickType type) {
                    pageChange(pi.getCurrentPage() + 1);
                }
            });
        }
    }

    public void pageChange(int newPage) {
    }

    public void open() {
        if (player == null || !player.isOnline())
            return;
        Inventory inv = Bukkit.createInventory(this, invSize.getFields(), title);
        for (Map.Entry<Integer, CMIGuiButton> e : buttons.entrySet()) {
            int slot = e.getKey();
            if (slot >= 0 && slot < inv.getSize()) {
                inv.setItem(slot, e.getValue().getItem());
            }
        }
        this.inventory = inv;
        player.openInventory(inv);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}

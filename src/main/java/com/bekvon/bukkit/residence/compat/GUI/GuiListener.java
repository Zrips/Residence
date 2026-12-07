package com.bekvon.bukkit.residence.compat.GUI;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;

import com.bekvon.bukkit.residence.Residence;
import com.bekvon.bukkit.residence.compat.GUI.GUIManager.GUIClickType;
import com.bekvon.bukkit.residence.compat.Schedulers.CMIScheduler;

public class GuiListener implements Listener {

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onInventoryClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof CMIGui))
            return;
        if (event.isCancelled())
            return;
        event.setCancelled(true);
        if (event.getClickedInventory() == null || event.getClickedInventory() != top)
            return;
        GUIClickType clickType = GUIClickType.fromBukkit(event.getClick());
        if (clickType == null)
            return;
        CMIGui gui = (CMIGui) top.getHolder();
        CMIGuiButton button = gui.getButton(event.getRawSlot());
        if (button != null) {
            Residence plugin = Residence.getInstance();
            if (plugin != null && plugin.isEnabled()) {
                CMIScheduler.runAtEntity(plugin, event.getWhoClicked(), () -> button.click(clickType));
            } else {
                button.click(clickType);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onInventoryDrag(InventoryDragEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (top.getHolder() instanceof CMIGui) {
            event.setCancelled(true);
        }
    }
}

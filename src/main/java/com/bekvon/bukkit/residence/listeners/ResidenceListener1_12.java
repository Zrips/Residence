package com.bekvon.bukkit.residence.listeners;

import java.util.Map;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;

import com.bekvon.bukkit.residence.Residence;
import com.bekvon.bukkit.residence.containers.Flags;
import com.bekvon.bukkit.residence.containers.ResAdmin;
import com.bekvon.bukkit.residence.permissions.PermissionManager.ResPerm;
import com.bekvon.bukkit.residence.protection.AutomationTransferPolicy;
import com.bekvon.bukkit.residence.protection.ClaimedResidence;
import com.bekvon.bukkit.residence.protection.FlagPermissions;
import com.bekvon.bukkit.residence.protection.FlagPermissions.FlagCombo;

import com.bekvon.bukkit.residence.compat.CMIMaterial;

public class ResidenceListener1_12 implements Listener {

    private Residence plugin;

    public ResidenceListener1_12(Residence plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onEntityPickupItemEvent(EntityPickupItemEvent event) {

        if (FlagPermissions.shouldIgnoreCheck(Flags.itempickup, event.getItem())) {
            return;
        }
        Entity entity = event.getEntity();
        if (entity.hasMetadata("NPC"))
            return;

        if (entity instanceof Player) {
            Player player = (Player) entity;
            Location itemLoc = event.getItem().getLocation();
            ClaimedResidence res = ClaimedResidence.getByLoc(itemLoc);
            Boolean explicit = null;
            boolean effective;
            if (res != null) {
                explicit = res.getPermissions().getInheritedPlayerFlagState(player.getUniqueId(), Flags.itempickup);
                effective = res.getPermissions().playerHas(player, Flags.itempickup, true);
            } else {
                effective = FlagPermissions.has(itemLoc, player, Flags.itempickup, true);
            }
            if (AutomationTransferPolicy.isPlayerItemActionAllowed(
                    ResAdmin.isResAdmin(player),
                    ResPerm.bypass_itempickup.hasPermission(player, 10000L),
                    res != null,
                    res != null && res.isOwner(player),
                    explicit,
                    effective)) {
                return;
            }
        } else {
            if (FlagPermissions.has(event.getItem().getLocation(), Flags.itempickup, true)) {
                return;
            }
        }

        event.setCancelled(true);

    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPlayerItemDamageEvent(PlayerItemDamageEvent event) {

        Player player = event.getPlayer();

        if (FlagPermissions.shouldIgnoreCheck(Flags.nodurability, player)) {
            return;
        }
        if (FlagPermissions.has(player.getLocation(), Flags.nodurability, FlagCombo.FalseOrNone))
            return;

        // https://github.com/Zrips/Residence/issues/359
        // not sure if we need to keep this check line
        if (CMIMaterial.get(event.getItem()) == CMIMaterial.TRIDENT)
            return;

        event.setCancelled(true);

    }
}

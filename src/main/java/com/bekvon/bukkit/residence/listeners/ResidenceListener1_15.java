package com.bekvon.bukkit.residence.listeners;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Beehive;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

import com.bekvon.bukkit.residence.Residence;
import com.bekvon.bukkit.residence.compat.CMIMaterial;
import com.bekvon.bukkit.residence.containers.Flags;
import com.bekvon.bukkit.residence.protection.FlagPermissions;

public class ResidenceListener1_15 implements Listener {

    private Residence plugin;

    public ResidenceListener1_15(Residence plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPlayerInteractBeeHive(PlayerInteractEvent event) {

        Block block = event.getClickedBlock();
        if (block == null)
            return;

        if (FlagPermissions.shouldIgnoreCheck(Flags.build, block)) {
            return;
        }
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK)
            return;

        Material mat = block.getType();

        if (mat != Material.BEE_NEST && mat != Material.BEEHIVE)
            return;

        Flags flag = null;

        CMIMaterial heldItem = CMIMaterial.get(event.getItem());

        if (heldItem == CMIMaterial.GLASS_BOTTLE) {
            flag = Flags.honey;
        } else if (heldItem == CMIMaterial.SHEARS) {
            flag = Flags.honeycomb;
        }

        if (flag == null)
            return;

        if (block.getBlockData() instanceof Beehive) {
            Beehive hive = (Beehive) block.getBlockData();
            if (hive.getHoneyLevel() < hive.getMaximumHoneyLevel()) {
                return;
            }
        }

        Player player = event.getPlayer();

        if (FlagPermissions.shouldDenyAndNotify(player, block, flag, Flags.build)) {
            event.setCancelled(true);
        }
    }
}

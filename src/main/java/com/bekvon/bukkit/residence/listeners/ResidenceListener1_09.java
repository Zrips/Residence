package com.bekvon.bukkit.residence.listeners;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CauldronLevelChangeEvent;
import org.bukkit.event.entity.AreaEffectCloudApplyEvent;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.entity.LingeringPotionSplashEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;
import org.bukkit.projectiles.BlockProjectileSource;
import org.bukkit.projectiles.ProjectileSource;

import com.bekvon.bukkit.residence.Residence;
import com.bekvon.bukkit.residence.containers.Flags;
import com.bekvon.bukkit.residence.containers.lm;
import com.bekvon.bukkit.residence.event.ResidenceChangedEvent;
import com.bekvon.bukkit.residence.protection.ClaimedResidence;
import com.bekvon.bukkit.residence.protection.FlagPermissions;
import com.bekvon.bukkit.residence.protection.FlagPermissions.FlagCombo;
import com.bekvon.bukkit.residence.utils.Teleporting;
import com.bekvon.bukkit.residence.utils.PotionUtils;

import net.Zrips.CMILib.Items.CMIMaterial;
import net.Zrips.CMILib.Version.Version;
import net.Zrips.CMILib.Version.Schedulers.CMIScheduler;

public class ResidenceListener1_09 implements Listener {

    private final Residence plugin;

    public ResidenceListener1_09(Residence plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void EntityToggleGlideEvent(EntityToggleGlideEvent event) {

        Entity entity = event.getEntity();

        if (FlagPermissions.shouldIgnoreCheck(Flags.elytra, entity)) {
            return;
        }
        if (!(entity instanceof Player))
            return;

        Player player = (Player) entity;

        if (FlagPermissions.shouldDenyAndNotify(player, player, Flags.elytra, null)) {
            event.setCancelled(true);
            player.getScheduler().run(plugin, task -> {
                // Need to enable before disabling to prevent client side bug
                player.setGliding(true);
                player.setGliding(false);
            }, null);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onResidenceChange(ResidenceChangedEvent event) {
        // Disabling listener if flag disabled globally
        if (!Flags.elytra.isGlobalyEnabled())
            return;

        Player player = event.getPlayer();
        if (player == null)
            return;

        if (!player.isGliding())
            return;

        ClaimedResidence newRes = event.getTo();
        if (newRes == null)
            return;

        if (newRes.getPermissions().playerHas(player, Flags.elytra, FlagCombo.TrueOrNone))
            return;

        player.setGliding(false);

        player.getScheduler().run(plugin, task -> {

            Location loc = ResidencePlayerListener.getSafeLocation(player.getLocation());
            if (loc == null) {
                // get defined land location in case no safe landing spot are found
                loc = plugin.getConfigManager().getFlyLandLocation();
                if (loc == null) {
                    // get main world spawn location in case valid location is not found
                    loc = Bukkit.getWorlds().get(0).getSpawnLocation();
                }
            }
            if (loc != null) {
                lm.Flag_Deny.sendMessage(player, Flags.elytra);
                player.closeInventory();
                Teleporting.teleport(player, loc);
            }
        }, null);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onLingeringPotionSplash(LingeringPotionSplashEvent event) {
        // Legacy version compatibility:
        // getEntity() signature: 1.14+ -> ThrownPotion, 1.9-1.13.2 -> LingeringPotion.
        Projectile potion = ((ProjectileHitEvent) event).getEntity();

        if (plugin.isDisabledWorldListener(potion)) {
            return;
        }
        ProjectileSource shooter = potion.getShooter();

        if (shooter instanceof Player) {
            if (!Flags.potionthrowing.isGlobalyEnabled()) {
                return;
            }
            Player shooterPlayer = (Player) shooter;
            if (FlagPermissions.shouldDenyAndNotify(shooterPlayer, potion, Flags.potionthrowing)) {
                event.setCancelled(true);
            }
            return;
        }
        // Now handling LingeringPotion thrown by non-player entities
        // (e.g., dispensers, ominous item spawner)
        if (!Flags.build.isGlobalyEnabled()) {
            return;
        }
        ClaimedResidence potionHitRes = ClaimedResidence.getByLoc(potion.getLocation());
        // There is no Residence at the hit location; skip the check
        if (potionHitRes == null) {
            return;
        }
        ClaimedResidence shooterRes = null;

        if (shooter instanceof BlockProjectileSource) {
            shooterRes = ClaimedResidence.getByBlock(((BlockProjectileSource) shooter).getBlock());

        } else if (shooter instanceof Entity) {
            shooterRes = ClaimedResidence.getByLoc(((Entity) shooter).getLocation());

        }
        // Non-player shooter and hit location in same Residence or same owner; skip check
        if (ClaimedResidence.isSameOwner(shooterRes, potionHitRes)) {
            return;
        }
        // Prevent effect clouds from being spawned into a Residence from outside
        if (potionHitRes.getPermissions().has(Flags.build, FlagCombo.OnlyFalse)) {
            event.setCancelled(true);
        }
    }

    @SuppressWarnings("removal")
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onAreaEffectCloudApply(AreaEffectCloudApplyEvent event) {

        AreaEffectCloud cloud = event.getEntity();

        if (plugin.isDisabledWorldListener(cloud)) {
            return;
        }
        ProjectileSource attacker = cloud.getSource();
        Location attackerLoc = null;

        if (Version.isCurrentEqualOrHigher(Version.v1_21_0) && attacker instanceof org.bukkit.entity.OminousItemSpawner) {
            attackerLoc = ((Entity) attacker).getLocation();

        }/* else if (attacker instanceof BlockProjectileSource) {
            attackerLoc = ((BlockProjectileSource) attacker).getBlock().getLocation();
            // Temporarily comment out this section. It exempts AreaEffectClouds spawned by dispensers
            // inside a Residence from the effect application check.
            // Reason: SPIGOT-6340 (https://hub.spigotmc.org/jira/browse/SPIGOT-6340)
        }*/

        // Now handling effect clouds spawned by ominous item spawner
        if (attackerLoc != null) {
            if (!Flags.build.isGlobalyEnabled()) {
                return;
            }
            ClaimedResidence attackerRes = ClaimedResidence.getByLoc(attackerLoc);

            event.getAffectedEntities().removeIf(victim -> {
                ClaimedResidence victimRes = ClaimedResidence.getByLoc(victim.getLocation());
                // There is no Residence at the hit location; skip the check
                if (victimRes == null) {
                    return false;
                }
                // Non-player shooter and hit location in same Residence or same owner; skip check
                if (ClaimedResidence.isSameOwner(attackerRes, victimRes)) {
                    return false;
                }
                // Prevent clouds generated by external blocks from taking effect inside the Residence
                return victimRes.getPermissions().has(Flags.build, FlagCombo.OnlyFalse);
            });
            return;
        }

        // Now handling AreaEffectClouds spawned by player throws or unknown sources
        boolean isHealingCloud = false;
        boolean isDamageCloud = false;
        boolean isHarmfulCloud = false;

        PotionType potionType = null;
        // Start - Get AreaEffectCloud effect type
        if (Version.isCurrentEqualOrHigher(Version.v1_20_2)) {
            potionType = cloud.getBasePotionType();
            if (potionType != null) {
                for (PotionEffect effect : potionType.getPotionEffects()) {
                    PotionEffectType type = effect.getType();
                    if (PotionUtils.isHealingEffect(type)) {
                        isHealingCloud = true;
                    } else if (PotionUtils.isDamageEffect(type)) {
                        isDamageCloud = true;
                    } else if (PotionUtils.isHarmfulEffect(type)) {
                        isHarmfulCloud = true;
                    }
                }
            }
        } else {
            org.bukkit.potion.PotionData data = cloud.getBasePotionData();
            if (data != null) {
                potionType = data.getType();
            }
            if (potionType != null) {
                @SuppressWarnings("deprecation")
                PotionEffectType type = potionType.getEffectType();
                if (type != null) {
                    if (PotionUtils.isHealingEffect(type)) {
                        isHealingCloud = true;
                    } else if (PotionUtils.isDamageEffect(type)) {
                        isDamageCloud = true;
                    } else if (PotionUtils.isHarmfulEffect(type)) {
                        isHarmfulCloud = true;
                    }
                }
            }
        }
        if (cloud.hasCustomEffects()) {
            for (PotionEffect effect : cloud.getCustomEffects()) {
                PotionEffectType type = effect.getType();
                if (PotionUtils.isHealingEffect(type)) {
                    isHealingCloud = true;
                } else if (PotionUtils.isDamageEffect(type)) {
                    isDamageCloud = true;
                } else if (PotionUtils.isHarmfulEffect(type)) {
                    isHarmfulCloud = true;
                }
            }
        }
        if (!isHealingCloud && !isDamageCloud && !isHarmfulCloud) {
            return;
        }
        // End - Get AreaEffectCloud effect type
        Player attackerPlayer = (attacker instanceof Player)
                ? (Player) attacker
                : null;
        ClaimedResidence attackerRes = (attackerPlayer != null)
                ? ClaimedResidence.getByLoc(attackerPlayer.getLocation())
                : null;

        if (isHealingCloud && (Flags.mobkilling.isGlobalyEnabled() || Flags.animalkilling.isGlobalyEnabled())) {
            // Healing effect damages undead mobs and undead mounts
            event.getAffectedEntities().removeIf(victim -> PotionUtils.shouldDenyHealingEffect(victim, attackerPlayer));
        }
        if (isDamageCloud) {
            event.getAffectedEntities().removeIf(victim -> PotionUtils.shouldDenyDamageEffect(victim, attackerPlayer, attackerRes));
        }
        if (isHarmfulCloud) {
            event.getAffectedEntities().removeIf(victim -> PotionUtils.shouldDenyHarmfulEffect(victim, attackerPlayer, attackerRes));
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPlayerEatChorusFruit(PlayerItemConsumeEvent event) {

        Player player = event.getPlayer();

        if (FlagPermissions.shouldIgnoreCheck(Flags.chorustp, player)) {
            return;
        }
        if (CMIMaterial.get(event.getItem()) != CMIMaterial.CHORUS_FRUIT) {
            return;
        }
        if (FlagPermissions.shouldDenyAndNotify(player, Flags.chorustp)) {
            event.setCancelled(true);
        }
    }

    // Bucket, glass_bottle, potion, pattern banners & dyed shulker_boxes change cauldron level
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCauldronLevelChange(CauldronLevelChangeEvent event) {

        Entity entity = event.getEntity();
        if (entity == null) {
            return;
        }
        if (FlagPermissions.shouldIgnoreCheck(Flags.build, entity)) {
            return;
        }
        if (!(entity instanceof Player)) {
            return;
        }
        Player player = (Player) entity;

        if (FlagPermissions.shouldDenyAndNotify(player, event.getBlock(), Flags.build, null)) {
            event.setCancelled(true);
        }
    }

    // Supported 1.9+
    public static Material getHeldMaterial(PlayerInteractEntityEvent event) {
        return event.getHand() == EquipmentSlot.OFF_HAND
                ? event.getPlayer().getInventory().getItemInOffHand().getType()
                : event.getPlayer().getInventory().getItemInMainHand().getType();
    }
}

package com.bekvon.bukkit.residence.listeners;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Snowman;
import org.bukkit.entity.minecart.HopperMinecart;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.block.BlockFormEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockIgniteEvent.IgniteCause;
import org.bukkit.event.block.BlockMultiPlaceEvent;
import org.bukkit.event.block.BlockPhysicsEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.event.block.EntityBlockFormEvent;
import org.bukkit.event.block.LeavesDecayEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.PortalCreateEvent;
import org.bukkit.event.world.StructureGrowEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import com.bekvon.bukkit.residence.ConfigManager;
import com.bekvon.bukkit.residence.Residence;
import com.bekvon.bukkit.residence.commands.auto;
import com.bekvon.bukkit.residence.containers.ResidenceBlockData;
import com.bekvon.bukkit.residence.containers.Flags;
import com.bekvon.bukkit.residence.containers.ResAdmin;
import com.bekvon.bukkit.residence.containers.ResidencePlayer;
import com.bekvon.bukkit.residence.containers.lm;
import com.bekvon.bukkit.residence.permissions.PermissionManager.ResPerm;
import com.bekvon.bukkit.residence.protection.ClaimedResidence;
import com.bekvon.bukkit.residence.protection.FlagPermissions;
import com.bekvon.bukkit.residence.protection.FlagPermissions.FlagCombo;
import com.bekvon.bukkit.residence.utils.Utils;

import net.Zrips.CMILib.ActionBar.CMIActionBar;
import net.Zrips.CMILib.Container.CMIVectorInt3D;
import net.Zrips.CMILib.Items.CMIMC;
import net.Zrips.CMILib.Items.CMIMaterial;
import net.Zrips.CMILib.Version.Version;

import org.jspecify.annotations.Nullable;

public class ResidenceBlockListener implements Listener {

    private final List<UUID> MessageInformed = new ArrayList<>();

    private final Residence plugin;

    public ResidenceBlockListener(Residence residence) {
        this.plugin = residence;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onAnvilInventoryClick(InventoryClickEvent e) {
        // Paper 1.16.5+ uses AnvilDamagedEvent
        if (Version.isCurrentEqualOrHigher(Version.v1_16_5) && Version.isPaperBranch()) {
            return;
        }
        // Disabling listener if flag disabled globally
        if (!Flags.anvilbreak.isGlobalyEnabled())
            return;
        Inventory inv = e.getInventory();
        try {
            if (inv == null || inv.getType() != InventoryType.ANVIL || e.getInventory().getLocation() == null)
                return;
        } catch (Exception | NoSuchMethodError ex) {
            return;
        }
        Block b = e.getInventory().getLocation().getBlock();
        if (b == null || !CMIMaterial.isAnvil(b.getType()))
            return;

        ClaimedResidence res = plugin.getResidenceManager().getByLoc(e.getInventory().getLocation());
        if (res == null)
            return;

        // Fix anvil only when item is picked up
        if (e.getRawSlot() != 2)
            return;
        if (e.getCurrentItem() == null || e.getCurrentItem().getType() == Material.AIR)
            return;
        if (!res.getPermissions().has(Flags.anvilbreak, FlagCombo.OnlyFalse))
            return;

        if (Version.isCurrentLower(Version.v1_13_0)) {
            try {
                b.getClass().getMethod("setData", byte.class).invoke(b, (byte) 1);
            } catch (Throwable e1) {
                e1.printStackTrace();
            }
        } else {
            ResidenceBlockData.updateAnvilFacing(b);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPlantGrow(BlockGrowEvent event) {

        Block block = event.getBlock();

        if (FlagPermissions.shouldIgnoreCheck(Flags.grow, block)) {
            return;
        }
        FlagPermissions perms = FlagPermissions.getPerms(block.getLocation());
        if (!perms.has(Flags.grow, true)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBlockSpread(BlockSpreadEvent event) {

        Block block = event.getBlock();

        if (plugin.isDisabledWorldListener(block)) {
            return;
        }
        Block source = event.getSource();
        CMIMaterial type = CMIMaterial.get(source.getType());

        if (Flags.grow.isGlobalyEnabled() && (type == CMIMaterial.VINE || type.name().contains("_VINES"))) {
            if (FlagPermissions.has(block.getLocation(), Flags.grow, FlagCombo.OnlyFalse)) {
                event.setCancelled(true);
                return;
            }

        } else if (Flags.skulk.isGlobalyEnabled() && type == CMIMaterial.SCULK_CATALYST) {
            if (FlagPermissions.has(block.getLocation(), Flags.skulk, FlagCombo.OnlyFalse)) {
                event.setCancelled(true);
                return;
            }

        } else if (Flags.spread.isGlobalyEnabled()) {
            if (FlagPermissions.has(block.getLocation(), Flags.spread, FlagCombo.OnlyFalse)) {
                event.setCancelled(true);
                return;
            }

        }
        // Prevent griefers from introducing vines, sculk blocks, etc. from outside into Residences
        if (Flags.place.isGlobalyEnabled() && type != CMIMaterial.GRASS_BLOCK && type != CMIMaterial.MYCELIUM) {
            ClaimedResidence sourceRes = ClaimedResidence.getByLoc(source.getLocation());
            if (shouldDenySpread(event.getNewState(), sourceRes, null)) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onLeaveDecay(LeavesDecayEvent event) {

        Block block = event.getBlock();

        if (FlagPermissions.shouldIgnoreCheck(Flags.decay, block)) {
            return;
        }
        FlagPermissions perms = FlagPermissions.getPerms(block.getLocation());
        if (!perms.has(Flags.decay, true)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onTreeGrow(StructureGrowEvent event) {

        if (plugin.isDisabledWorldListener(event.getWorld())) {
            return;
        }
        if (Flags.glow.isGlobalyEnabled()) {
            if (FlagPermissions.has(event.getLocation(), Flags.grow, FlagCombo.OnlyFalse)) {
                event.setCancelled(true);
                return;
            }
        }
        // Prevent griefers from placing tree-related blocks from outside into Residences
        if (Flags.place.isGlobalyEnabled()) {
            Player player = event.getPlayer();
            if (player != null && (player.hasMetadata("NPC") || ResAdmin.isResAdmin(player))) {
                return;
            }
            if (handlePlantGrowCrossResidence(event.getBlocks(), event.getLocation(), player)) {
                event.setCancelled(true);
            }
        }
    }

    public static boolean handlePlantGrowCrossResidence(@NotNull List<BlockState> spreadList, @NotNull Location sourceLoc, @Nullable Player player) {

        if (player != null) {
            if (ResPerm.bypass_build.hasPermission(player, 10000L)) {
                return false;
            }
            // cancel the event if the player lacks build permission at the source location
            if (FlagPermissions.shouldDenyAndNotify(player, sourceLoc, Flags.place, Flags.build)) {
                return true;
            }
        }
        // player has build permission at the source location, or event is not player-triggered
        // check build permission for spread blocks
        ClaimedResidence sourceRes = ClaimedResidence.getByLoc(sourceLoc);
        spreadList.removeIf(spread -> shouldDenySpread(spread, sourceRes, player));
        return false;
    }

    public static boolean shouldDenySpread(@NotNull BlockState spread, @Nullable ClaimedResidence sourceRes, @Nullable Player player) {

        ClaimedResidence spreadRes = ClaimedResidence.getByLoc(spread.getLocation());
        // spread-block not in Res, skip check
        if (spreadRes == null) {
            return false;
        }
        // source & spread-block in same Res, or have same Res owner, skip check
        if (sourceRes != null && (sourceRes == spreadRes || sourceRes.isOwner(spreadRes.getOwner()))) {
            return false;
        }
        FlagPermissions perms = spreadRes.getPermissions();
        // source & spread-block not in same Res, not same Res owner
        if (player != null) {
            return !perms.playerHas(player, Flags.place, perms.playerHas(player, Flags.build, true));
        } else {
            return !perms.has(Flags.place, perms.has(Flags.build, true));
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {

        if (!Flags.destroy.isGlobalyEnabled()) {
            return;
        }
        if (!canBreakBlock(event.getPlayer(), event.getBlock(), true)) {
            event.setCancelled(true);
        }
    }

    public static boolean canBreakBlock(@NotNull Player player, @NotNull Block block, boolean inform) {
        // disabling event on world
        if (Residence.getInstance().isDisabledWorldListener(block)) {
            return true;
        }
        if (ResAdmin.isResAdmin(player)) {
            return true;
        }
        ClaimedResidence res = ClaimedResidence.getByLoc(block.getLocation());

        if (res != null && Residence.getInstance().getConfigManager().enabledRentSystem()
                && Residence.getInstance().getConfigManager().preventRentModify() && res.isRented()) {
            if (inform) {
                lm.Rent_ModifyDeny.sendMessage(player);
            }
            return false;
        }

        FlagPermissions perms = FlagPermissions.getResOrWorldPerms(res, player);

        boolean canBreak = perms.playerHas(player, Flags.destroy, perms.playerHas(player, Flags.build, true));
        // Residence raid active (not vanilla raid)
        if (res != null && ConfigManager.RaidEnabled && res.getRaid().isUnderRaid()) {
            if ((ConfigManager.RaidAttackerBlockBreak && res.getRaid().isAttacker(player.getUniqueId()))
                    || (ConfigManager.RaidDefenderBlockBreak && res.getRaid().isDefender(player.getUniqueId()))) {
                canBreak = true;
            }
        }
        if (canBreak) {
            return true;
        }
        Material mat = block.getType();

        if (Residence.getInstance().getItemManager().isIgnored(player, mat, block.getWorld())) {
            return true;
        }
        if (res != null && res.getItemIgnoreList().isListed(mat)) {
            return true;
        }
        if (ResPerm.bypass_destroy.hasPermission(player, 10000L)) {
            // With destroy bypass, breaking chests still requires container permission
            if (Utils.isContainer(mat) && !perms.playerHas(player, Flags.container, true)) {
                if (inform) {
                    lm.Flag_Deny.sendMessage(player, Flags.container);
                }
                return false;
            }
            return true;
        }
        if (inform) {
            lm.Flag_Deny.sendMessage(player, Flags.destroy);
        }
        return false;
    }

    public static boolean canBreakBlock(@NotNull Player player, @NotNull Location loc, boolean inform) {
        return canBreakBlock(player, loc.getBlock(), inform);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onEntityBlockForm(EntityBlockFormEvent event) {

        Block block = event.getBlock();

        if (plugin.isDisabledWorldListener(block)) {
            return;
        }
        Entity entity = event.getEntity();
        Player player = null;
        Flags mainFlag = null;
        Flags subFlag = null;

        if (Flags.place.isGlobalyEnabled() && entity instanceof Player) {
            player = (Player) entity;
            mainFlag = Flags.place;
            subFlag = Flags.build;

        } else if (Flags.snowtrail.isGlobalyEnabled() && entity instanceof Snowman) {
            mainFlag = Flags.snowtrail;

        } else if (Flags.animalgriefing.isGlobalyEnabled() && Utils.isAnimal(entity)) {
            mainFlag = Flags.animalgriefing;
            subFlag = Flags.build;

        } else if (Flags.mobgriefing.isGlobalyEnabled() && Utils.isMonster(entity)) {
            mainFlag = Flags.mobgriefing;
            subFlag = Flags.build;

        } else if (Flags.place.isGlobalyEnabled()) {
            mainFlag = Flags.place;
            subFlag = Flags.build;

        }

        if (mainFlag == null) {
            return;
        }
        if (player != null) {
            if (FlagPermissions.shouldDenyAndNotify(player, block, mainFlag, subFlag)) {
                event.setCancelled(true);
            }

        } else {

            ClaimedResidence targetRes = ClaimedResidence.getByLoc(block.getLocation());
            FlagPermissions perms = FlagPermissions.getResOrWorldPerms(targetRes, block);
            boolean result = (subFlag == null) || perms.has(subFlag, true);

            if (!perms.has(mainFlag, result)) {
                event.setCancelled(true);

                // If snowtrail is allowed, check external snow golem trails
            } else if (mainFlag == Flags.snowtrail && ResidenceEntityListener.shouldCheckOrigin(targetRes, perms)) {
                Location origin = Utils.getSpawnLocation(entity);
                boolean hasOrigin = origin != null;
                ClaimedResidence originRes = hasOrigin ? ClaimedResidence.getByLoc(origin) : null;

                if (ResidenceEntityListener.shouldDenyExternalOrigin(targetRes, perms, originRes, hasOrigin, Flags.place, Flags.build)) {
                    event.setCancelled(true);
                }
            }

        }
    }

    private boolean isNotIceOrSnow(Material material) {
        switch (CMIMaterial.get(material)) {
        case FROSTED_ICE:
        case ICE:
        case SNOW:
            return false;
        default:
            return true;
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onIceForm(BlockFormEvent event) {

        Block block = event.getBlock();

        if (FlagPermissions.shouldIgnoreCheck(Flags.iceform, block)) {
            return;
        }
        // SnowGolem already has SnowTrail Flag
        if (event instanceof EntityBlockFormEvent
                && ((EntityBlockFormEvent) event).getEntity() instanceof Snowman) {
            return;
        }
        if (isNotIceOrSnow(event.getNewState().getType())) {
            return;
        }
        FlagPermissions perms = FlagPermissions.getPerms(block.getLocation());
        if (!perms.has(Flags.iceform, true)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onIceMelt(BlockFadeEvent event) {

        Block block = event.getBlock();

        if (FlagPermissions.shouldIgnoreCheck(Flags.icemelt, block)) {
            return;
        }
        if (isNotIceOrSnow(block.getType())) {
            return;
        }
        FlagPermissions perms = FlagPermissions.getPerms(block.getLocation());
        if (!perms.has(Flags.icemelt, true)) {
            event.setCancelled(true);
        }
    }

    private void handleNotifyNewPlayers(Player player) {
        if (!plugin.getConfigManager().ShowNoobMessage())
            return;

        if (plugin.getPlayerManager().getResidenceCount(player.getUniqueId()) != 0)
            return;

        if (MessageInformed.contains(player.getUniqueId()))
            return;

        if (!ResPerm.newguyresidence.hasPermission(player))
            return;

        lm.General_NewPlayerInfo.sendMessage(player);

        MessageInformed.add(player.getUniqueId());
    }

    private void handleNewPlayerChestPlaceCreateRes(Player player, Block block) {
        if (!plugin.getConfigManager().isNewPlayerUse())
            return;

        ResidencePlayer rp = ResidencePlayer.get(player);

        if (rp.getResAmount() > 0 || rp.getData().ownedResidence())
            return;

        Location loc = block.getLocation();

        plugin.getSelectionManager().placeLoc1(player, new Location(loc.getWorld(), loc.getBlockX() - 1, loc.getBlockY() - 1, loc.getBlockZ() - 1), true);
        plugin.getSelectionManager().placeLoc2(player, new Location(loc.getWorld(), loc.getBlockX() + 1, loc.getBlockY() + 1, loc.getBlockZ() + 1), true);

        CMIVectorInt3D max = new CMIVectorInt3D(plugin.getConfigManager().getNewPlayerRangeX() * 2,
                plugin.getConfigManager().getNewPlayerRangeY() * 2,
                plugin.getConfigManager().getNewPlayerRangeZ() * 2);

        auto.optimizedResize(player, plugin.getSelectionManager().getSelectionCuboid(player), !plugin.getConfigManager().isNewPlayerFree(), max);

        boolean created = plugin.getResidenceManager().addResidence(player, player.getName(), plugin.getSelectionManager().getPlayerLoc1(player),
                plugin.getSelectionManager().getPlayerLoc2(player), plugin.getConfigManager().isNewPlayerFree());
        if (created) {
            rp.getData().ownedResidence(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChestPlace(BlockPlaceEvent event) {
        // BlockMultiPlaceEvent uses separate check logic
        if (event instanceof BlockMultiPlaceEvent) {
            return;
        }
        Block block = event.getBlock();

        if (plugin.isDisabledWorldListener(block)) {
            return;
        }
        if (!CMIMaterial.get(block.getType()).containsCriteria(CMIMC.CHEST)) {
            return;
        }
        Player player = event.getPlayer();

        if (player.hasMetadata("NPC") || ResAdmin.isResAdmin(player)) {
            return;
        }
        handleNotifyNewPlayers(player);
        handleNewPlayerChestPlaceCreateRes(player, block);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBlockMultiPlace(BlockMultiPlaceEvent event) {
        if (!Flags.place.isGlobalyEnabled()) {
            return;
        }
        CMIMaterial mat = CMIMaterial.get(event.getBlockPlaced().getType());
        // Avoid upstream dupe bug(https://github.com/PaperMC/Paper/issues/13586)
        if (mat == CMIMaterial.BEDROCK || mat == CMIMaterial.END_PORTAL_FRAME) {
            return;
        }
        // Multi-block placements: for safety, explicitly specify which types enter the check
        if (!mat.containsCriteria(CMIMC.BED) && !mat.containsCriteria(CMIMC.DOOR) && !mat.containsCriteria(CMIMC.DOUBLEPLANT)) {
            return;
        }
        Player player = event.getPlayer();
        for (BlockState one : event.getReplacedBlockStates()) {
            if (!canPlaceBlock(player, one.getBlock(), true)) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        // BlockMultiPlaceEvent uses separate check logic
        if (event instanceof BlockMultiPlaceEvent) {
            return;
        }
        if (!Flags.place.isGlobalyEnabled()) {
            return;
        }
        Block block = event.getBlock();

        if (canPlaceBlock(event.getPlayer(), block, true)) {
            return;
        }
        event.setCancelled(true);
        // Powder snow placement issue: https://github.com/Zrips/Residence/issues/784
        // Paper 1.18.2+ already fixed this: https://github.com/PaperMC/Paper/pull/6751
        if (Version.isCurrentEqualOrHigher(Version.v1_17_0)
                && !(Version.isPaperBranch() && Version.isCurrentEqualOrHigher(Version.v1_18_2))) {
            ResidenceListener1_17.handlePowderSnow(block);
        }
    }

    public static boolean canPlaceBlock(@NotNull Player player, @NotNull Block block, boolean informPlayer) {
        // disabling event on world
        if (Residence.getInstance().isDisabledWorldListener(block)) {
            return true;
        }
        if (ResAdmin.isResAdmin(player)) {
            return true;
        }
        ClaimedResidence res = ClaimedResidence.getByLoc(block.getLocation());
        CMIMaterial cmat = null;
        Material mat = block.getType();

        if (res != null) {
            if (Residence.getInstance().getConfigManager().enabledRentSystem()
                    && Residence.getInstance().getConfigManager().preventRentModify()
                    && Residence.getInstance().getRentManager().isRented(res)) {
                if (informPlayer) {
                    lm.Rent_ModifyDeny.sendMessage(player);
                }
                return false;
            }
            cmat = CMIMaterial.get(mat);
            // Residence item blacklist
            if (!cmat.isNone() && !res.getItemBlacklist().isAllowed(mat)) {
                if (informPlayer) {
                    lm.General_ItemBlacklisted.sendMessage(player);
                }
                return false;
            }
        }
        FlagPermissions perms = FlagPermissions.getResOrWorldPerms(res, player);

        boolean canPlace = perms.playerHas(player, Flags.place, perms.playerHas(player, Flags.build, true));
        // Residence raid active (not vanilla raid)
        if (res != null && ConfigManager.RaidEnabled && res.getRaid().isUnderRaid()) {
            if ((ConfigManager.RaidAttackerBlockPlace && res.getRaid().isAttacker(player.getUniqueId()))
                    || (ConfigManager.RaidDefenderBlockPlace && res.getRaid().isDefender(player.getUniqueId()))) {
                canPlace = true;
            }
        }
        if (canPlace || Residence.getInstance().getItemManager().isIgnored(player, mat, block.getWorld())
                || ResPerm.bypass_build.hasPermission(player, 10000L)) {

            if (cmat == null) {
                cmat = CMIMaterial.get(mat);
            }
            // Prevent chest placement that merges chests across Residence boundaries
            if (cmat.containsCriteria(CMIMC.CHEST)) {
                return canPlaceChest(player, block, mat, res);
            }
            return true;
        }
        if (informPlayer) {
            lm.Flag_Deny.sendMessage(player, Flags.place);
        }
        return false;
    }

    private static final BlockFace[] CHEST_FACES = {
            BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST
    };

    private static boolean canPlaceChest(Player player, Block block, Material chestType, ClaimedResidence res) {
        for (BlockFace blockFace : CHEST_FACES) {
            Block faceBlock = block.getRelative(blockFace);
            if (faceBlock.getType() != chestType) {
                continue;
            }
            ClaimedResidence faceRes = ClaimedResidence.getByLoc(faceBlock.getLocation());
            if (faceRes != null && faceRes != res && !faceRes.isOwner(player) && !faceRes.isTrusted(player)) {
                CMIActionBar.send(player, lm.General_CantPlaceChest.getMessage());
                return false;
            }
        }
        return true;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBlockPistonRetract(BlockPistonRetractEvent event) {

        Block piston = event.getBlock();

        if (FlagPermissions.shouldIgnoreCheck(Flags.piston, piston)) {
            return;
        }
        ClaimedResidence pistonRes = ClaimedResidence.getByLoc(piston.getLocation());
        FlagPermissions perms = FlagPermissions.getResOrWorldPerms(pistonRes, piston);

        if (!perms.has(Flags.piston, true)) {
            event.setCancelled(true);
            return;
        }

        // Disabling listener if flag disabled globally
        if (!Flags.pistonprotection.isGlobalyEnabled())
            return;

        if (!event.isSticky())
            return;

        List<Block> blocks = Utils.getPistonRetractBlocks(event);

        for (Block block : blocks) {
            ClaimedResidence blockRes = ClaimedResidence.getByLoc(block.getLocation());
            if (blockRes == null) {
                continue;
            }
            if (pistonRes != null && (pistonRes == blockRes || pistonRes.isOwner(blockRes.getOwner()))) {
                continue;
            }
            if (blockRes.getPermissions().has(Flags.pistonprotection, FlagCombo.OnlyTrue)) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBlockPistonExtend(BlockPistonExtendEvent event) {

        Block piston = event.getBlock();

        if (FlagPermissions.shouldIgnoreCheck(Flags.piston, piston)) {
            return;
        }
        ClaimedResidence pistonRes = ClaimedResidence.getByLoc(piston.getLocation());
        FlagPermissions perms = FlagPermissions.getResOrWorldPerms(pistonRes, piston);

        if (!perms.has(Flags.piston, true)) {
            event.setCancelled(true);
            return;
        }

        // Disabling listener if flag disabled globally
        if (!Flags.pistonprotection.isGlobalyEnabled())
            return;

        List<Block> blocks = event.getBlocks();
        if (blocks.isEmpty()) {
            return;
        }

        int minX = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxZ = Integer.MIN_VALUE;

        BlockFace dir = event.getDirection();
        int dirX = dir.getModX();
        int dirY = dir.getModY();
        int dirZ = dir.getModZ();

        for (Block block : blocks) {
            int targetX = block.getX() + dirX;
            int targetY = block.getY() + dirY;
            int targetZ = block.getZ() + dirZ;
            minX = Math.min(minX, targetX);
            maxX = Math.max(maxX, targetX);
            minY = Math.min(minY, targetY);
            maxY = Math.max(maxY, targetY);
            minZ = Math.min(minZ, targetZ);
            maxZ = Math.max(maxZ, targetZ);
        }

        World world = piston.getWorld();
        // Both ends (min/max corners) are inside pistonRes, skip checks
        if (pistonRes != null
                && pistonRes.containsLoc(new Location(world, minX, minY, minZ))
                && pistonRes.containsLoc(new Location(world, maxX, maxY, maxZ))) {
            return;
        }
        // Farthest block first, matching the piston's push order
        for (int i = blocks.size() - 1; i >= 0; i--) {
            Block block = blocks.get(i);
            Location targetLoc = new Location(world,
                    block.getX() + dirX,
                    block.getY() + dirY,
                    block.getZ() + dirZ);

            ClaimedResidence targetRes = ClaimedResidence.getByLoc(targetLoc);
            if (targetRes == null) {
                continue;
            }
            if (pistonRes != null && (pistonRes == targetRes || pistonRes.isOwner(targetRes.getOwner()))) {
                continue;
            }
            if (targetRes.getPermissions().has(Flags.pistonprotection, FlagCombo.OnlyTrue)) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBlockFromTo(BlockFromToEvent event) {

        Block block = event.getBlock();
        // disabling event on world
        if (plugin.isDisabledWorldListener(block)) {
            return;
        }
        Block toBlock = event.getToBlock();

        ClaimedResidence targetRes = ClaimedResidence.getByLoc(toBlock.getLocation());
        FlagPermissions perms = FlagPermissions.getResOrWorldPerms(targetRes, toBlock);

        if (targetRes != null && perms.has(Flags.flowinprotection, FlagCombo.TrueOrNone)) {

            ClaimedResidence sourceRes = ClaimedResidence.getByLoc(block.getLocation());

            if (sourceRes == null || (sourceRes != targetRes && !sourceRes.isOwner(targetRes.getOwner()))) {
                event.setCancelled(true);
                return;
            }
        }

        if (perms.has(Flags.flow, FlagCombo.OnlyFalse)) {
            event.setCancelled(true);
            return;
        }

        Material mat = block.getType();
        Flags flag;

        if (mat == Material.LAVA) {
            flag = Flags.lavaflow;
        } else if (mat == Material.WATER) {
            flag = Flags.waterflow;
        } else {
            return;
        }
        if (!perms.has(flag, perms.has(Flags.flow, true))) {
            event.setCancelled(true);
            return;
        }
        if (targetRes == null) {
            ConfigManager cfg = plugin.getConfigManager();

            boolean shouldDenyFlow = (cfg.isNoLava() && mat == Material.LAVA) || (cfg.isNoWater() && mat == Material.WATER);

            if (!shouldDenyFlow) {
                return;
            }
            if (toBlock.getY() < cfg.getFlowLevel()) {
                return;
            }
            if (!cfg.getNoFlowWorlds().contains(toBlock.getWorld().getName())) {
                return;
            }
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onLandDryFade(BlockFadeEvent event) {

        Block block = event.getBlock();

        if (FlagPermissions.shouldIgnoreCheck(Flags.dryup, block)) {
            return;
        }
        // Moved to separate class
        if (Version.isCurrentEqualOrHigher(Version.v1_13_0)) {
            if (ResidenceListener1_13.shouldCancelFarmLandChange(block)) {
                event.setCancelled(true);
            }
            return;
        }
        CMIMaterial mat = CMIMaterial.get(block.getType());
        if (!mat.equals(CMIMaterial.FARMLAND))
            return;

        FlagPermissions perms = FlagPermissions.getPerms(event.getNewState().getLocation());
        if (!perms.has(Flags.dryup, true)) {
            try {
                byte value = (byte) block.getClass().getMethod("getData").invoke(block);
                if (value < (byte) 2)
                    block.getClass().getMethod("setData", byte.class).invoke(block, (byte) 7);
            } catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException | NoSuchMethodException | SecurityException e1) {
                e1.printStackTrace();
            }
            event.setCancelled(true);
            return;
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onLandDryPhysics(BlockPhysicsEvent event) {

        Block block = event.getBlock();

        if (FlagPermissions.shouldIgnoreCheck(Flags.dryup, block)) {
            return;
        }
        // Moved to separate class
        if (Version.isCurrentEqualOrHigher(Version.v1_13_0)) {
            if (ResidenceListener1_13.shouldCancelFarmLandChange(block)) {
                event.setCancelled(true);
            }
            return;
        }
        if (!block.getWorld().isChunkLoaded((int) Math.floor(block.getLocation().getX()) >> 4, ((int) Math.floor(block.getLocation().getZ()) >> 4))) {
            return;
        }
        CMIMaterial mat = CMIMaterial.get(block.getType());
        if (!mat.equals(CMIMaterial.FARMLAND))
            return;

        FlagPermissions perms = FlagPermissions.getPerms(block.getLocation());
        if (perms.has(Flags.dryup, FlagCombo.OnlyFalse)) {
            try {
                byte value = (byte) block.getClass().getMethod("getData").invoke(block);
                if (value < (byte) 2)
                    block.getClass().getMethod("setData", byte.class).invoke(block, (byte) 7);
            } catch (Throwable e1) {
                e1.printStackTrace();
            }
            event.setCancelled(true);
            return;
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDispense(BlockDispenseEvent event) {

        Block block = event.getBlock();

        if (FlagPermissions.shouldIgnoreCheck(Flags.place, block)) {
            return;
        }
        if (CMIMaterial.get(block.getType()) != CMIMaterial.DISPENSER)
            return;

        @SuppressWarnings("removal")
        BlockFace blockFace = Version.isCurrentEqualOrHigher(Version.v1_13_0)
                ? ResidenceBlockData.getDispenserFace(block)
                : (((org.bukkit.material.Dispenser) block.getState().getData()).getFacing());

        Block target = block.getRelative(blockFace);
        ClaimedResidence targetRes = ClaimedResidence.getByLoc(target.getLocation());

        if (targetRes == null) {
            ConfigManager cfg = plugin.getConfigManager();
            CMIMaterial mat = CMIMaterial.get(event.getItem());

            boolean shouldDeny = (cfg.isNoLavaPlace() && mat == CMIMaterial.LAVA_BUCKET)
                    || (cfg.isNoWaterPlace() && (mat == CMIMaterial.WATER_BUCKET || mat.containsCriteria(CMIMC.BUCKETANIMAL)));

            if (!shouldDeny) {
                return;
            }
            if (target.getY() < cfg.getPlaceLevel()) {
                return;
            }
            if (!cfg.getNoPlaceWorlds().contains(target.getWorld().getName())) {
                return;
            }
            event.setCancelled(true);
            return;
        }
        ClaimedResidence sourceRes = ClaimedResidence.getByLoc(block.getLocation());
        // source & target in Same Res, or have Same Res owner
        if (sourceRes != null && (sourceRes == targetRes || sourceRes.isOwner(targetRes.getOwner()))) {
            return;
        }
        FlagPermissions perms = targetRes.getPermissions();
        if (perms.has(Flags.place, perms.has(Flags.build, true))) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBlockBurn(BlockBurnEvent event) {

        if (FlagPermissions.shouldIgnoreCheck(Flags.firespread, event.getBlock())) {
            return;
        }
        FlagPermissions perms = FlagPermissions.getPerms(event.getBlock().getLocation());
        if (!perms.has(Flags.firespread, true))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onNetherPortalCreate(PortalCreateEvent event) {

        World world = event.getWorld();

        if (FlagPermissions.shouldIgnoreCheck(Flags.place, world)) {
            return;
        }
        if (!event.getReason().toString().equals("NETHER_PAIR"))
            return;

        Player player = null;
        // Crude attempt to get player object. Older versions will create exception of
        // missing method
        try {
            if (event.getEntity() instanceof Player)
                player = (Player) event.getEntity();
        } catch (Throwable e) {
        }
        if (player != null && (player.hasMetadata("NPC") || ResAdmin.isResAdmin(player))) {
            return;
        }
        ArrayList<Vector> corners = getNetherPortalCorners(event);

        for (Vector one : corners) {
            Location loc = new Location(world, one.getX(), one.getY(), one.getZ());
            FlagPermissions perms = FlagPermissions.getPerms(loc);

            boolean canPlace;
            if (player != null) {
                canPlace = perms.playerHas(player, Flags.place, perms.playerHas(player, Flags.build, true));
            } else {
                canPlace = perms.has(Flags.place, perms.has(Flags.build, true));
            }

            if (!canPlace) {
                if (player != null) {
                    lm.Invalid_PortalDestination.sendMessage(player);
                }
                event.setCancelled(true);
                return;
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static ArrayList<Vector> getNetherPortalCorners(PortalCreateEvent e) {
        ArrayList<Vector> locs = new ArrayList<Vector>();

        List<?> list = new ArrayList<>();
        boolean isModern = Version.isCurrentEqualOrHigher(Version.v1_14_0);
        try {
            list = isModern
                    ? (ArrayList<BlockState>) e.getClass().getMethod("getBlocks").invoke(e)
                    : (ArrayList<Block>) e.getClass().getMethod("getBlocks").invoke(e);
        } catch (Exception e1) {
            e1.printStackTrace();
        }
        if (list.isEmpty()) {
            return locs;
        }

        int minX = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxZ = Integer.MIN_VALUE;

        for (Object target : list) {
            Location one = isModern
                    ? ((BlockState) target).getLocation()
                    : ((Block) target).getLocation();

            int targetX = one.getBlockX();
            int targetY = one.getBlockY();
            int targetZ = one.getBlockZ();
            minX = Math.min(minX, targetX);
            maxX = Math.max(maxX, targetX);
            minY = Math.min(minY, targetY);
            maxY = Math.max(maxY, targetY);
            minZ = Math.min(minZ, targetZ);
            maxZ = Math.max(maxZ, targetZ);
        }

        int height = Math.abs(maxY - minY);

        // If height is 1 then its not a nether portal
        if (height < 2)
            return locs;

        locs.add(new Vector(minX, minY, minZ));
        locs.add(new Vector(maxX, maxY, maxZ));

        return locs;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBlockIgnite(BlockIgniteEvent event) {

        Block block = event.getBlock();
        // disabling event on world
        if (plugin.isDisabledWorldListener(block)) {
            return;
        }
        Flags flag = null;
        Player player = null;
        IgniteCause cause = event.getCause();

        if (Flags.firespread.isGlobalyEnabled() && (cause == IgniteCause.LAVA || cause == IgniteCause.SPREAD)) {
            flag = Flags.firespread;

        } else if (Flags.ignite.isGlobalyEnabled()) {
            flag = Flags.ignite;
            player = Utils.getPlayerSource(event.getIgnitingEntity());

        }

        if (flag == null) {
            return;
        }
        if (player != null) {
            if (FlagPermissions.shouldDenyAndNotify(player, block, flag, null)) {
                event.setCancelled(true);
            }
        } else {
            if (FlagPermissions.has(block.getLocation(), flag, FlagCombo.OnlyFalse)) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteractTNT(PlayerInteractEvent event) {

        Block block = event.getClickedBlock();
        if (block == null)
            return;

        if (FlagPermissions.shouldIgnoreCheck(Flags.ignite, block)) {
            return;
        }
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK)
            return;

        if (!CMIMaterial.get(block.getType()).equals(CMIMaterial.TNT))
            return;

        CMIMaterial held = CMIMaterial.get(event.getItem());
        if (held != CMIMaterial.FLINT_AND_STEEL && held != CMIMaterial.FIRE_CHARGE) {
            return;
        }
        Player player = event.getPlayer();

        if (FlagPermissions.shouldDenyAndNotify(player, block, Flags.ignite, null)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onHopperMoveItem(InventoryMoveItemEvent event) {
        // Prevent trolls from pushing derailed hopper minecarts into the Residence to steal items from containers
        if (Flags.minecartsuction.isGlobalyEnabled()) {
            InventoryHolder holder = Utils.getHolderNoSnapshot(event.getInitiator());
            if (holder instanceof HopperMinecart) {
                Location loc = ((HopperMinecart) holder).getLocation();
                if (!CMIMaterial.get(loc.getBlock().getType()).containsCriteria(CMIMC.RAIL)
                        && FlagPermissions.has(loc, Flags.minecartsuction, FlagCombo.OnlyFalse)) {
                    event.setCancelled(true);
                    return;
                }
            }
        }
        // Protect containers at the edge of the Residence area from theft
        if (!Flags.container.isGlobalyEnabled() || !plugin.getConfigManager().getHopperCrossResidenceCheck()) {
            return;
        }
        Location sourceLoc = null;
        Location destLoc = null;

        if (Version.isCurrentEqualOrHigher(Version.v1_9_0)) {
            sourceLoc = event.getSource().getLocation();
            destLoc = event.getDestination().getLocation();

            // Legacy versions do not support Inventory.getLocation() directly
        } else {
            InventoryHolder sourceHolder = event.getSource().getHolder();
            if (sourceHolder instanceof BlockState) {
                sourceLoc = ((BlockState) sourceHolder).getLocation();
            } else if (sourceHolder instanceof Entity) {
                sourceLoc = ((Entity) sourceHolder).getLocation();
            }

            InventoryHolder destHolder = event.getDestination().getHolder();
            if (destHolder instanceof BlockState) {
                destLoc = ((BlockState) destHolder).getLocation();
            } else if (destHolder instanceof Entity) {
                destLoc = ((Entity) destHolder).getLocation();
            }
        }
        ClaimedResidence sourceRes = ClaimedResidence.getByLoc(sourceLoc);
        ClaimedResidence destRes = ClaimedResidence.getByLoc(destLoc);
        // Source and Dest not in Res
        if (sourceRes == null && destRes == null) {
            return;
        }
        // Source and Dest in Res
        if (sourceRes != null && destRes != null) {
            // in Same Res, or have Same Res owner
            if (sourceRes == destRes || sourceRes.isOwner(destRes.getOwner())) {
                return;
            }
            // Not in Same Res and not Same Res owner; hopper can be Source or Dest
            if (sourceRes.getPermissions().has(Flags.container, true)
                    && destRes.getPermissions().has(Flags.container, true)) {
                return;
            }
            // Source in Res, Dest definitely not in Res
        } else if (sourceRes != null) {
            if (sourceRes.getPermissions().has(Flags.container, true)) {
                return;
            }
            // Dest definitely in Res, Source definitely not in Res
        } else {
            if (destRes.getPermissions().has(Flags.container, true)) {
                return;
            }
        }
        event.setCancelled(true);
    }
}

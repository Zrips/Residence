package com.bekvon.bukkit.residence.protection;

import java.util.UUID;

/**
 * Pure policy evaluator for hopper, hopper-minecart, dispenser/dropper/crafter,
 * and player itempickup/itemdrop checks.
 */
public final class AutomationTransferPolicy {

    private AutomationTransferPolicy() {
    }

    public static boolean isSameResidenceOrOwner(ClaimedResidence a, ClaimedResidence b) {
        if (a == null || b == null) {
            return false;
        }
        if (a == b) {
            return true;
        }
        UUID ownerA = a.getOwnerUUID();
        UUID ownerB = b.getOwnerUUID();
        if (ownerA != null && ownerB != null) {
            return ownerA.equals(ownerB);
        }
        String nameA = a.getOwner();
        String nameB = b.getOwner();
        return nameA != null && nameB != null && nameA.equalsIgnoreCase(nameB);
    }

    public static boolean isMoveTransferAllowed(
            boolean sourceIsMinecart,
            boolean destIsMinecart,
            boolean initIsMinecart,
            boolean initIsDispenserLike,
            boolean sourceIsHopper,
            boolean destIsHopper,
            boolean sameResOrOwner,
            boolean crossCheckEnabled,
            boolean sourceInRes,
            boolean destInRes,
            boolean sourceDispenseAllowed,
            boolean sourceHopperOutAllowed,
            boolean destHopperInAllowed,
            boolean sourceMinecartOutAllowed,
            boolean sourceMinecartInAllowed,
            boolean destMinecartInAllowed,
            boolean sourceDispenseCrossAllowed,
            boolean destDispenseCrossAllowed,
            boolean sourceHopperCrossOutAllowed,
            boolean destHopperCrossInAllowed,
            boolean sourceMinecartCrossOutAllowed,
            boolean destMinecartCrossInAllowed) {

        if (initIsDispenserLike) {
            if (!sourceDispenseAllowed) {
                return false;
            }
            if (destIsHopper && !destHopperInAllowed) {
                return false;
            }
            if (destIsMinecart && !destMinecartInAllowed) {
                return false;
            }
        } else if (sourceIsMinecart || destIsMinecart || initIsMinecart) {
            if (sourceIsMinecart && !sourceMinecartOutAllowed) {
                return false;
            }
            if (destIsMinecart && !destMinecartInAllowed) {
                return false;
            }
            if (initIsMinecart && !sourceMinecartInAllowed) {
                return false;
            }
            if (sourceIsHopper && !sourceHopperOutAllowed) {
                return false;
            }
            if (destIsHopper && !destHopperInAllowed) {
                return false;
            }
        } else {
            if (!sourceHopperOutAllowed || !destHopperInAllowed) {
                return false;
            }
        }

        if (crossCheckEnabled && !sameResOrOwner && (sourceInRes || destInRes)) {
            if (initIsDispenserLike) {
                if (sourceInRes && !sourceDispenseCrossAllowed) {
                    return false;
                }
                if (destInRes && !destDispenseCrossAllowed) {
                    return false;
                }
            } else if (sourceIsMinecart || destIsMinecart || initIsMinecart) {
                if (sourceInRes && !sourceMinecartCrossOutAllowed) {
                    return false;
                }
                if (destInRes && !destMinecartCrossInAllowed) {
                    return false;
                }
            } else {
                if (sourceInRes && !sourceHopperCrossOutAllowed) {
                    return false;
                }
                if (destInRes && !destHopperCrossInAllowed) {
                    return false;
                }
            }
        }

        return true;
    }

    public static boolean isGroundPickupAllowed(
            boolean sameResOrOwner,
            boolean crossCheckEnabled,
            boolean itemInRes,
            boolean invInRes,
            boolean itemLocalPickupAllowed,
            boolean invLocalPickupAllowed,
            boolean itemCrossOutAllowed,
            boolean invCrossInAllowed) {
        if (!itemLocalPickupAllowed || !invLocalPickupAllowed) {
            return false;
        }
        if (crossCheckEnabled && !sameResOrOwner && (itemInRes || invInRes)) {
            if (itemInRes && !itemCrossOutAllowed) {
                return false;
            }
            if (invInRes && !invCrossInAllowed) {
                return false;
            }
        }
        return true;
    }

    public static boolean shouldCheckSecondDispenseBlock(
            boolean isDropperOrCrafter,
            boolean targetIsContainer,
            boolean targetIsSolid) {
        if (isDropperOrCrafter && targetIsContainer) {
            return false;
        }
        return !targetIsSolid;
    }

    public static boolean isCrossDispenseAllowed(
            boolean sameResOrOwner,
            boolean sourceInRes,
            boolean targetInRes,
            boolean sourceDispenseCrossAllowed,
            boolean targetDispenseCrossAllowed) {
        if (sameResOrOwner || (!sourceInRes && !targetInRes)) {
            return true;
        }
        if (sourceInRes && !sourceDispenseCrossAllowed) {
            return false;
        }
        if (targetInRes && !targetDispenseCrossAllowed) {
            return false;
        }
        return true;
    }

    public static boolean isPlayerItemActionAllowed(
            boolean resAdmin,
            boolean hasBypassPerm,
            boolean inResidence,
            boolean isOwner,
            Boolean explicitPersonalFlag,
            boolean effectiveFlag) {
        if (resAdmin || hasBypassPerm) {
            return true;
        }
        if (inResidence && isOwner) {
            return !Boolean.FALSE.equals(explicitPersonalFlag);
        }
        return effectiveFlag;
    }
}

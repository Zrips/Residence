package com.bekvon.bukkit.residence.protection;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.util.Arrays;
import java.util.List;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import com.bekvon.bukkit.residence.containers.Flags;
import com.bekvon.bukkit.residence.containers.Flags.FlagMode;
import com.bekvon.bukkit.residence.gui.FlagCategory;

class AutomationTransferPolicyTest {

    private static final List<String> TWELVE_FLAGS = Arrays.asList(
            "hopper-pickup",
            "hopper-in",
            "hopper-out",
            "hopper-cross-in",
            "hopper-cross-out",
            "minecart-pickup",
            "minecart-in",
            "minecart-out",
            "minecart-cross-in",
            "minecart-cross-out",
            "dispense",
            "dispense-cross");

    @Test
    void allTwelveAutomationFlagsRegisteredInEnumGuiAndYaml() {
        File flagsFile = new File("src/main/resources/flags.yml");
        File twFile = new File("src/main/resources/Language/ChineseTW.yml");
        assertTrue(flagsFile.isFile(), "flags.yml must exist");
        assertTrue(twFile.isFile(), "ChineseTW.yml must exist");

        YamlConfiguration flagsYml = YamlConfiguration.loadConfiguration(flagsFile);
        YamlConfiguration twYml = YamlConfiguration.loadConfiguration(twFile);

        for (String key : TWELVE_FLAGS) {
            Flags flag = Flags.getFlag(key);
            assertNotNull(flag, "Flags enum should contain " + key);
            assertEquals(FlagMode.Residence, flag.getFlagMode(), "Flag should be Residence-scoped: " + key);
            assertEquals(FlagCategory.BUILDING, FlagCategory.primaryCategoryOf(key));

            assertTrue(flagsYml.contains("Global.FlagPermission." + key), "Missing Global.FlagPermission." + key);
            assertTrue(flagsYml.contains("Global.FlagGui." + key), "Missing Global.FlagGui." + key);

            String helpBase = "CommandHelp.SubCommands.res.SubCommands.flags.SubCommands." + key;
            assertTrue(twYml.contains(helpBase + ".Translated"), "Missing ChineseTW Translated for " + key);
            assertTrue(twYml.contains(helpBase + ".Description"), "Missing ChineseTW Description for " + key);
            assertTrue(twYml.contains(helpBase + ".Info"), "Missing ChineseTW Info for " + key);
        }

        // Unset automation & cross-border flags default to allow (true) so existing residences do not break
        FlagPermissions emptyPerms = new FlagPermissions();
        for (String key : TWELVE_FLAGS) {
            Flags flag = Flags.getFlag(key);
            assertTrue(emptyPerms.has(flag, true), "Unset " + key + " should default to allow");
        }
        assertFalse(flagsYml.contains("Global.ResidenceDefault.hopper-cross-in"));
        assertFalse(flagsYml.contains("Global.ResidenceDefault.hopper-cross-out"));
        assertFalse(flagsYml.contains("Global.ResidenceDefault.minecart-cross-in"));
        assertFalse(flagsYml.contains("Global.ResidenceDefault.minecart-cross-out"));
        assertFalse(flagsYml.contains("Global.ResidenceDefault.dispense-cross"));

        // Creator / Rented / Trusted defaults include itemdrop & itempickup
        assertTrue(flagsYml.getBoolean("Global.CreatorDefault.itemdrop"));
        assertTrue(flagsYml.getBoolean("Global.CreatorDefault.itempickup"));
        assertTrue(flagsYml.getBoolean("Global.RentedDefault.itemdrop"));
        assertTrue(flagsYml.getBoolean("Global.RentedDefault.itempickup"));
        List<String> trustedGroup = flagsYml.getStringList("Global.GroupedFlags.trusted");
        assertTrue(trustedGroup.contains("itemdrop"));
        assertTrue(trustedGroup.contains("itempickup"));
    }

    @Test
    void hopperLocalAndCrossBorderPolicy() {
        // Same residence: hopper-out=false blocks even when cross=false
        assertFalse(AutomationTransferPolicy.isMoveTransferAllowed(
                false, false, false, false, true, true,
                true, true, true, true,
                true, false, true, true, true, true,
                false, false, false, false, false, false));

        // Same residence: hopper-in=false blocks
        assertFalse(AutomationTransferPolicy.isMoveTransferAllowed(
                false, false, false, false, true, true,
                true, true, true, true,
                true, true, false, true, true, true,
                false, false, false, false, false, false));

        // Same owner across two subzones: allowed even with cross flags false
        assertTrue(AutomationTransferPolicy.isMoveTransferAllowed(
                false, false, false, false, true, true,
                true, true, true, true,
                true, true, true, true, true, true,
                false, false, false, false, false, false));

        // Different owners A -> B: requires BOTH A's hopper-cross-out AND B's hopper-cross-in
        assertFalse(AutomationTransferPolicy.isMoveTransferAllowed(
                false, false, false, false, true, true,
                false, true, true, true,
                true, true, true, true, true, true,
                false, false, true, false, false, false));
        assertFalse(AutomationTransferPolicy.isMoveTransferAllowed(
                false, false, false, false, true, true,
                false, true, true, true,
                true, true, true, true, true, true,
                false, false, false, true, false, false));
        assertTrue(AutomationTransferPolicy.isMoveTransferAllowed(
                false, false, false, false, true, true,
                false, true, true, true,
                true, true, true, true, true, true,
                false, false, true, true, false, false));

        // Wilderness -> Residence B: only checks B's hopper-cross-in
        assertTrue(AutomationTransferPolicy.isMoveTransferAllowed(
                false, false, false, false, true, true,
                false, true, false, true,
                true, true, true, true, true, true,
                false, false, false, true, false, false));

        // Residence A -> Wilderness: only checks A's hopper-cross-out
        assertTrue(AutomationTransferPolicy.isMoveTransferAllowed(
                false, false, false, false, true, true,
                false, true, true, false,
                true, true, true, true, true, true,
                false, false, true, false, false, false));
    }

    @Test
    void minecartLocalCrossAndPickupPolicy() {
        // Minecart pulling from container in same residence checks minecart-in
        assertFalse(AutomationTransferPolicy.isMoveTransferAllowed(
                false, true, true, false, false, false,
                true, true, true, true,
                true, true, true, true, false, false,
                false, false, false, false, false, false));

        // Cross-border minecart A -> B requires minecart-cross-out (A) and minecart-cross-in (B)
        assertFalse(AutomationTransferPolicy.isMoveTransferAllowed(
                true, false, true, false, false, true,
                false, true, true, true,
                true, true, true, true, true, true,
                false, false, false, false, true, false));
        assertTrue(AutomationTransferPolicy.isMoveTransferAllowed(
                true, false, true, false, false, true,
                false, true, true, true,
                true, true, true, true, true, true,
                false, false, false, false, true, true));

        // Ground pickup: decoupled from player itempickup, respects local + cross flags
        assertFalse(AutomationTransferPolicy.isGroundPickupAllowed(
                true, true, true, true,
                false, true, false, false));
        assertFalse(AutomationTransferPolicy.isGroundPickupAllowed(
                false, true, true, true,
                true, true, true, false));
        assertTrue(AutomationTransferPolicy.isGroundPickupAllowed(
                false, true, true, true,
                true, true, true, true));
    }

    @Test
    void dispenserAndSecondBlockTargetPolicy() {
        // Dropper/Crafter facing an adjacent container never touches block 2 across border
        assertFalse(AutomationTransferPolicy.shouldCheckSecondDispenseBlock(true, true, true));
        assertFalse(AutomationTransferPolicy.shouldCheckSecondDispenseBlock(true, true, false));
        // Solid target blocks ejected items from reaching block 2
        assertFalse(AutomationTransferPolicy.shouldCheckSecondDispenseBlock(false, false, true));
        // Open air in front allows checking block 2
        assertTrue(AutomationTransferPolicy.shouldCheckSecondDispenseBlock(false, false, false));

        // Cross dispense requires same owner OR dispense-cross on both residence sides
        assertTrue(AutomationTransferPolicy.isCrossDispenseAllowed(true, true, true, false, false));
        assertFalse(AutomationTransferPolicy.isCrossDispenseAllowed(false, true, true, true, false));
        assertTrue(AutomationTransferPolicy.isCrossDispenseAllowed(false, true, true, true, true));
    }

    @Test
    void playerItemPickupAndDropPolicy() {
        // Owner can pickup/drop even if residence flag is false, unless explicit personal false
        assertTrue(AutomationTransferPolicy.isPlayerItemActionAllowed(false, false, true, true, null, false));
        assertFalse(AutomationTransferPolicy.isPlayerItemActionAllowed(false, false, true, true, Boolean.FALSE, false));
        // Visitor is denied when effective flag is false, allowed when resadmin or bypass
        assertFalse(AutomationTransferPolicy.isPlayerItemActionAllowed(false, false, true, false, null, false));
        assertTrue(AutomationTransferPolicy.isPlayerItemActionAllowed(true, false, true, false, null, false));
        assertTrue(AutomationTransferPolicy.isPlayerItemActionAllowed(false, true, true, false, null, false));
        // Wilderness respects world flag
        assertFalse(AutomationTransferPolicy.isPlayerItemActionAllowed(false, false, false, false, null, false));
        assertTrue(AutomationTransferPolicy.isPlayerItemActionAllowed(false, false, false, false, null, true));
    }
}

package com.bekvon.bukkit.residence.compat;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import org.bukkit.Color;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CompatLayerTest {

    @Test
    void cmiChatColorTranslateDeColorizeStripAndRgb() {
        String colored = CMIChatColor.translate("&aHello &#112233World");
        assertTrue(colored.contains("\u00A7aHello "));
        assertTrue(colored.contains("\u00A7x\u00A71\u00A71\u00A72\u00A72\u00A73\u00A73World"));
        assertEquals("Hello World", CMIChatColor.stripColor(colored));

        String de = CMIChatColor.deColorize(colored);
        assertEquals("&aHello {#112233}World", de);

        CMIChatColor c = CMIChatColor.getColor("#FF8040");
        assertNotNull(c);
        assertEquals(255, c.getRed());
        assertEquals(128, c.getGreen());
        assertEquals(64, c.getBlue());
        assertEquals(255, c.getAlpha());

        CMIChatColor rgba = CMIChatColor.getColor("{#FF000040}");
        assertNotNull(rgba);
        assertEquals(255, rgba.getRed());
        assertEquals(0, rgba.getGreen());
        assertEquals(0, rgba.getBlue());
        assertEquals(64, rgba.getAlpha());

        CMIChatColor bare = CMIChatColor.getColor("112233");
        assertNotNull(bare);
        assertEquals(17, bare.getRed());
        assertEquals(34, bare.getGreen());
        assertEquals(51, bare.getBlue());

        assertNotNull(CMIChatColor.getColor("#GGGGGG"));
    }

    @Test
    void cmiMaterialNonOakVariantsAndCriteriaWork() {
        CMIMaterial spruceDoor = CMIMaterial.get(Material.SPRUCE_DOOR);
        assertNotEquals(CMIMaterial.NONE, spruceDoor);
        assertEquals(Material.SPRUCE_DOOR, spruceDoor.getMaterial());
        assertTrue(spruceDoor.containsCriteria(CMIMC.DOOR));

        CMIMaterial redShulker = CMIMaterial.get(Material.RED_SHULKER_BOX);
        assertNotEquals(CMIMaterial.NONE, redShulker);
        assertTrue(redShulker.containsCriteria(CMIMC.SHULKERBOX));

        CMIMaterial cherrySapling = CMIMaterial.get(Material.CHERRY_SAPLING);
        assertNotEquals(CMIMaterial.NONE, cherrySapling);
        assertTrue(cherrySapling.isSapling());
        assertTrue(cherrySapling.containsCriteria(CMIMC.SAPLING));

        assertTrue(CMIMaterial.isValidItem(Material.DIAMOND_SWORD));
        assertFalse(CMIMaterial.isValidItem(Material.AIR));
        assertTrue(CMIMaterial.isAir(null));
        assertTrue(CMIMaterial.isAir(Material.CAVE_AIR));

        assertEquals(CMIMaterial.BARREL, CMIMaterial.get("minecraft:barrel"));
        assertEquals(CMIMaterial.CHEST, CMIMaterial.get(54));
        assertTrue(CMIMaterial.COPPER_CHEST.containsCriteria(CMIMC.CHEST));
    }

    @Test
    void configReaderDotJoiningAndRoundtrip(@TempDir Path tempDir) throws Exception {
        File cfgFile = tempDir.resolve("test.yml").toFile();
        ConfigReader reader = new ConfigReader(cfgFile);
        reader.setFullPath("Global");
        assertEquals(42, reader.get("MaxRes", 42));
        assertEquals("hello", reader.getString("Greeting", "hello"));
        reader.setFullPath("Global.");
        assertTrue(reader.get("Enabled", true));
        reader.save();

        ConfigReader reloaded = new ConfigReader(cfgFile);
        assertEquals(42, reloaded.getC().getInt("Global.MaxRes"));
        assertEquals("hello", reloaded.getC().getString("Global.Greeting"));
        assertTrue(reloaded.getC().getBoolean("Global.Enabled"));

        File brokenFile = tempDir.resolve("broken.yml").toFile();
        java.nio.file.Files.write(brokenFile.toPath(), "Global:\n  bad: [unclosed\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        assertThrows(Exception.class, () -> new ConfigReader(brokenFile));
    }

    @Test
    void pageInfoAndUtilitiesBehaveAsExpected() {
        PageInfo pi = new PageInfo(10, 25, 2);
        assertEquals(3, pi.getTotalPages());
        assertEquals(2, pi.getCurrentPage());
        assertEquals(10, pi.getStart());
        assertEquals(19, pi.getEnd());
        assertTrue(pi.isPageOk());
        assertTrue(pi.isInRange(10));
        assertFalse(pi.isInRange(20));

        PageInfo loopPi = new PageInfo(10, 45, 1);
        int rendered = 0;
        for (int i = 0; i < 45; i++) {
            if (loopPi.isContinue())
                continue;
            if (loopPi.isBreak())
                break;
            rendered++;
        }
        assertEquals(10, rendered);

        int helpCount = 0;
        for (int i = loopPi.getStart(); i <= loopPi.getEnd(); i++) {
            helpCount++;
        }
        assertEquals(10, helpCount);

        assertEquals(5, CMINumber.clamp(2, 5));
        assertEquals(10L, CMINumber.clamp(10L, 5L));
        assertEquals(0.5, CMINumber.clamp(0.2, 0.5), 1e-9);
        assertEquals(7, CMINumber.clamp(9, 1, 7));

        assertEquals("Hello", CMIText.firstToUpperCase("hello"));
        List<String> lower = new java.util.ArrayList<>(Arrays.asList("Alpha", "BETA"));
        CMIList.toLowerCase(lower);
        assertEquals(Arrays.asList("alpha", "beta"), lower);

        String formatted = CMITimeManager.to24hourShort(61_000L);
        assertNotNull(formatted);
        assertFalse(formatted.isEmpty());

        CMIEffect eff = CMIEffect.deserialize("FLAME");
        assertNotNull(eff);
        eff.setColorFrom(Color.RED);
        assertEquals(Color.RED, eff.getColor());

        assertTrue(Version.v1_21_8.getValue() >= Version.v1_20_0.getValue());
        assertNotNull(Version.parseBukkitVersion("26.3-R0.1-SNAPSHOT"));
    }
}

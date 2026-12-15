package com.bekvon.bukkit.residence.gui;

import java.util.HashMap;
import java.util.Map;

import com.bekvon.bukkit.residence.containers.Flags;
import com.bekvon.bukkit.residence.containers.lm;

import net.Zrips.CMILib.Items.CMIMaterial;

public enum FlagCategory {
    General(CMIMaterial.BRICKS, lm.Gui_Category_General,
        Flags.admin, Flags.build, Flags.destroy, Flags.place, Flags.use, Flags.container,
        Flags.move, Flags.tp, Flags.subzone, Flags.chat, Flags.bank, Flags.command,
        Flags.backup),
    Workstations(CMIMaterial.CRAFTING_TABLE, lm.Gui_Category_Workstations,
        Flags.table, Flags.anvil, Flags.enchant, Flags.brew, Flags.beacon, Flags.bed,
        Flags.anchor, Flags.cartography, Flags.fletching, Flags.grindstone, Flags.loom, Flags.smithing,
        Flags.stonecutter),
    Redstone(CMIMaterial.REDSTONE, lm.Gui_Category_Redstone,
        Flags.button, Flags.lever, Flags.pressure, Flags.door, Flags.diode, Flags.note,
        Flags.piston, Flags.pistonprotection, Flags.golemopenchest, Flags.minecartsuction, Flags.commandblock),
    Blocks(CMIMaterial.WHEAT, lm.Gui_Category_Blocks,
        Flags.harvest, Flags.trample, Flags.honey, Flags.honeycomb, Flags.flowerpot, Flags.cake,
        Flags.brush, Flags.copper, Flags.egg),
    Items(CMIMaterial.ENDER_PEARL, lm.Gui_Category_Items,
        Flags.itemdrop, Flags.itempickup, Flags.nodurability, Flags.ignite, Flags.shoot, Flags.fireball,
        Flags.windexplode, Flags.potionthrowing, Flags.enderpearl, Flags.chorustp, Flags.elytra, Flags.riptide,
        Flags.lunge, Flags.goathorn),
    Entities(CMIMaterial.LEAD, lm.Gui_Category_Entities,
        Flags.animalfeeding, Flags.animalkilling, Flags.mobkilling, Flags.riding, Flags.leash, Flags.hook,
        Flags.nametag, Flags.shear, Flags.dye, Flags.trade, Flags.push),
    Vehicles(CMIMaterial.MINECART, lm.Gui_Category_Vehicles,
        Flags.vehicleplacing, Flags.vehicledestroy, Flags.boarding),
    Spawning(CMIMaterial.SPAWNER, lm.Gui_Category_Spawning,
        Flags.animals, Flags.nanimals, Flags.sanimals, Flags.canimals, Flags.monsters, Flags.nmonsters,
        Flags.smonsters, Flags.cmonsters, Flags.nomobs, Flags.phantomspawn, Flags.witherspawn, Flags.raid,
        Flags.mobitemdrop, Flags.mobexpdrop),
    Combat(CMIMaterial.BOW, lm.Gui_Category_Combat,
        Flags.pvp, Flags.friendlyfire, Flags.damage, Flags.falldamage, Flags.hotfloor, Flags.witherdamage,
        Flags.burn, Flags.snowball),
    Explosions(CMIMaterial.TNT, lm.Gui_Category_Explosions,
        Flags.explode, Flags.tnt, Flags.creeper, Flags.animalgriefing, Flags.mobgriefing, Flags.dragongrief,
        Flags.witherdestruction),
    Players(CMIMaterial.GOLDEN_APPLE, lm.Gui_Category_Players,
        Flags.fly, Flags.nofly, Flags.feed, Flags.healing, Flags.safezone, Flags.wspeed1,
        Flags.wspeed2, Flags.jump2, Flags.jump3, Flags.glow, Flags.keepinv, Flags.keepexp,
        Flags.respawn),
    Environment(CMIMaterial.WATER_BUCKET, lm.Gui_Category_Environment,
        Flags.flow, Flags.waterflow, Flags.lavaflow, Flags.flowinprotection, Flags.fallinprotection, Flags.firespread,
        Flags.grow, Flags.spread, Flags.decay, Flags.dryup, Flags.coraldryup, Flags.iceform,
        Flags.icemelt, Flags.snowtrail, Flags.copperoxidation, Flags.skulk, Flags.anvilbreak),
    Display(CMIMaterial.CLOCK, lm.Gui_Category_Display,
        Flags.day, Flags.night, Flags.sun, Flags.rain, Flags.title, Flags.visualizer,
        Flags.hidden, Flags.coords, Flags.shop),
    Other(CMIMaterial.PAPER, lm.Gui_Category_Other);

    private static final Map<String, FlagCategory> byFlag = new HashMap<String, FlagCategory>();

    static {
        for (FlagCategory category : values()) {
            for (Flags flag : category.flags) {
                byFlag.put(flag.name(), category);
            }
        }
    }

    private CMIMaterial icon;
    private lm name;
    private Flags[] flags;

    private FlagCategory(CMIMaterial icon, lm name, Flags... flags) {
        this.icon = icon;
        this.name = name;
        this.flags = flags;
    }

    public CMIMaterial getIcon() {
        return icon;
    }

    public String getName() {
        return name.getMessage();
    }

    public static FlagCategory getByFlag(String flag) {
        return byFlag.getOrDefault(flag.toLowerCase(), Other);
    }
}

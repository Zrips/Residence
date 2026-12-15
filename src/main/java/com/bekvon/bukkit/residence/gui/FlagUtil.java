package com.bekvon.bukkit.residence.gui;

import java.util.Map.Entry;
import java.util.Set;
import java.util.UUID;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.bekvon.bukkit.residence.Residence;
import com.bekvon.bukkit.residence.containers.ResidencePlayer;
import com.bekvon.bukkit.residence.containers.lm;
import com.bekvon.bukkit.residence.protection.ClaimedResidence;

import net.Zrips.CMILib.Container.PageInfo;
import net.Zrips.CMILib.FileHandler.ConfigReader;
import net.Zrips.CMILib.GUI.CMIGui;
import net.Zrips.CMILib.GUI.CMIGuiButton;
import net.Zrips.CMILib.GUI.GUIManager.GUIClickType;
import net.Zrips.CMILib.GUI.GUIManager.GUIRows;
import net.Zrips.CMILib.Items.CMIAsyncHead;
import net.Zrips.CMILib.Items.CMIItemStack;
import net.Zrips.CMILib.Items.CMIMaterial;
import net.Zrips.CMILib.Logs.CMIDebug;
import net.Zrips.CMILib.Version.Schedulers.CMIScheduler;

public class FlagUtil {

    private static final int[] CATEGORY_SLOTS = { 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34 };
    private static final int BACK_SLOT = 49;

    private FlagData flagData = new FlagData();
    private Residence plugin;

    public FlagUtil(Residence plugin) {
        this.plugin = plugin;
    }

    public void load() {
        flagData = new FlagData();
        ConfigReader c = null;
        try {
            c = new ConfigReader(Residence.getInstance(), "flags.yml");
        } catch (Exception e1) {
            e1.printStackTrace();
        }

        if (c != null) {
            if (!c.getC().isConfigurationSection("Global.FlagPermission"))
                return;

            Set<String> allFlags = c.getC().getConfigurationSection("Global.FlagPermission").getKeys(false);

            for (String oneFlag : allFlags) {
                if (!c.getC().contains("Global.FlagGui." + oneFlag))
                    continue;
                String value = c.get("Global.FlagGui." + oneFlag, "WHITE_WOOL");
                value = value.replace("-", ":");

                CMIAsyncHead ahead = new CMIAsyncHead() {
                    @Override
                    public void afterAsyncUpdate(ItemStack item) {
                        CMIScheduler.runTask(plugin, () -> flagData.addFlagButton(oneFlag.toLowerCase(), item));
                    }
                };

                CMIItemStack i = CMIItemStack.deserialize(value, ahead);

                if (i == null || i.getType() == null)
                    i = new CMIItemStack(CMIMaterial.STONE);

                ItemStack item = i.getItemStack();
                flagData.addFlagButton(oneFlag.toLowerCase(), item);
            }
        }
    }

    public void openPsetFlagGui(Player player, UUID targetPlayer, ClaimedResidence res, boolean resadmin, int page) {
        if (player == null || !player.isOnline())
            return;

        setFlagInfo flag = new setFlagInfo(res, player, targetPlayer, resadmin);
        flag.recalculate();

        PageInfo pi = new PageInfo(45, flag.getButtons().size(), page);
        openUI(flag, pi, player, lm.Gui_Pset_Title.getMessage(res.getName(), ResidencePlayer.getName(targetPlayer)));
        return;
    }

    public void openPsetFlagCategoryGui(Player player, UUID targetPlayer, ClaimedResidence res, boolean resadmin) {
        if (player == null || !player.isOnline())
            return;

        openCategoryUI(new setFlagInfo(res, player, targetPlayer, resadmin), player, lm.Gui_Pset_Title.getMessage(res.getName(), ResidencePlayer.getName(targetPlayer)));
    }

    public void openSetFlagCategoryGui(Player player, ClaimedResidence res, boolean resadmin) {
        if (player == null || !player.isOnline())
            return;

        openCategoryUI(new setFlagInfo(res, player, resadmin), player, lm.Gui_Set_Title.getMessage(res.getName()));
    }

    private void openCategoryUI(setFlagInfo flag, Player player, String title) {

        flag.setCategory(null);
        flag.recalculate();

        CMIGui gui = new CMIGui(player);
        gui.setTitle(title);
        gui.setInvSize(GUIRows.r6);

        int i = 0;
        for (Entry<FlagCategory, Integer> one : flag.getCategories().entrySet()) {
            FlagCategory category = one.getKey();
            CMIGuiButton button = new CMIGuiButton(CATEGORY_SLOTS[i++], category.getIcon()) {
                @Override
                public void click(GUIClickType type) {
                    flag.setCategory(category);
                    flag.recalculate();
                    openUI(flag, new PageInfo(45, flag.getButtons().size(), 1), player, title);
                }
            };
            button.setName(lm.Gui_Flag_NameColor.getMessage() + category.getName());
            button.addLore(lm.Gui_CategoryFlags.getMessage(one.getValue()));
            gui.addButton(button);
        }

        gui.fillEmptyButtons();
        gui.open();
    }

    private void openUI(setFlagInfo flag, PageInfo pi, Player player, String title) {

        CMIGui gui = new CMIGui(player) {
            @Override
            public void pageChange(int page) {
                openUI(flag, new PageInfo(45, flag.getButtons().size(), page), player, title);
            }
        };
        gui.setTitle(flag.getCategory() == null ? title : title + " - " + flag.getCategory().getName());
        gui.setInvSize(GUIRows.r6);

        for (CMIGuiButton one : flag.getButtons()) {
            if (pi.isContinue())
                continue;
            if (pi.isBreak())
                break;
            gui.addButton(one);
        }

        if (flag.getCategory() != null) {
            CMIGuiButton back = new CMIGuiButton(BACK_SLOT, CMIMaterial.ARROW) {
                @Override
                public void click(GUIClickType type) {
                    openCategoryUI(flag, player, title);
                }
            };
            back.setName(lm.Gui_Back.getMessage());
            gui.addButton(back);
            gui.setPageMiddleButtons(BACK_SLOT + 1);
        }
        gui.addPagination(pi);

        gui.fillEmptyButtons();
        gui.open();

    }

    public void openSetFlagGui(Player player, ClaimedResidence res, boolean resadmin, int page) {
        if (player == null || !player.isOnline())
            return;
        setFlagInfo flag = new setFlagInfo(res, player, resadmin);
        flag.recalculate();
        PageInfo pi = new PageInfo(45, flag.getButtons().size(), page);
        openUI(flag, pi, player, lm.Gui_Set_Title.getMessage(res.getName()));
    }

    public FlagData getFlagData() {
        return flagData;
    }
}

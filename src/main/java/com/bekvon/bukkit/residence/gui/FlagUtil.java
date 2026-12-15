package com.bekvon.bukkit.residence.gui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntConsumer;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.bekvon.bukkit.residence.Residence;
import com.bekvon.bukkit.residence.containers.ResidencePlayer;
import com.bekvon.bukkit.residence.containers.lm;
import com.bekvon.bukkit.residence.protection.ClaimedResidence;

import net.Zrips.CMILib.CMILib;
import net.Zrips.CMILib.Container.PageInfo;
import net.Zrips.CMILib.FileHandler.ConfigReader;
import net.Zrips.CMILib.GUI.CMIGui;
import net.Zrips.CMILib.GUI.CMIGuiButton;
import net.Zrips.CMILib.GUI.GUIManager.GUIClickType;
import net.Zrips.CMILib.GUI.GUIManager.InvType;
import net.Zrips.CMILib.Items.CMIAsyncHead;
import net.Zrips.CMILib.Items.CMIItemStack;
import net.Zrips.CMILib.Items.CMIMaterial;
import net.Zrips.CMILib.Logs.CMIDebug;
import net.Zrips.CMILib.Version.Schedulers.CMIScheduler;

public class FlagUtil {

    private static final Integer[] CATEGORY_SLOTS = { 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34 };
    private static final String CATEGORIES_PAGE = "Categories";
    private static final String FLAGS_PAGE = "Flags";
    private static final int HIDDEN_SLOT = 100;

    private FlagData flagData = new FlagData();
    private volatile GuiLayout layout;
    private Residence plugin;

    public FlagUtil(Residence plugin) {
        this.plugin = plugin;
    }

    public void load() {
        loadLayout();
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

    public void loadLayout() {
        layout = new GuiLayout(plugin);
    }

    public GuiLayout getLayout() {
        return layout;
    }

    public void openPsetFlagGui(Player player, UUID targetPlayer, ClaimedResidence res, boolean resadmin, int page) {
        if (player == null || !player.isOnline())
            return;

        setFlagInfo flag = new setFlagInfo(res, player, targetPlayer, resadmin);
        flag.recalculate();

        openUI(flag, page, player, lm.Gui_Pset_Title.getMessage(res.getName(), ResidencePlayer.getName(targetPlayer)));
        return;
    }

    public void openPsetFlagCategoryGui(Player player, UUID targetPlayer, ClaimedResidence res, boolean resadmin) {
        if (player == null || !player.isOnline())
            return;

        openCategoryUI(new setFlagInfo(res, player, targetPlayer, resadmin), 1, player, lm.Gui_Pset_Title.getMessage(res.getName(), ResidencePlayer.getName(targetPlayer)));
    }

    public void openSetFlagCategoryGui(Player player, ClaimedResidence res, boolean resadmin) {
        if (player == null || !player.isOnline())
            return;

        openCategoryUI(new setFlagInfo(res, player, resadmin), 1, player, lm.Gui_Set_Title.getMessage(res.getName()));
    }

    private void openCategoryUI(setFlagInfo flag, int page, Player player, String title) {

        flag.setCategory(null);
        flag.recalculate();

        Map<String, CMIGuiButton> buttons = new LinkedHashMap<String, CMIGuiButton>();
        for (Entry<FlagCategory, Integer> one : flag.getCategories().entrySet()) {
            FlagCategory category = one.getKey();
            CMIGuiButton button = new CMIGuiButton(category.getIcon()) {
                @Override
                public void click(GUIClickType type) {
                    flag.setCategory(category);
                    flag.recalculate();
                    openUI(flag, 1, player, title);
                }
            };
            button.setName(lm.Gui_Flag_NameColor.getMessage() + category.getName());
            button.addLore(lm.Gui_CategoryFlags.getMessage(one.getValue()));
            button.setItem(layout.apply(flag.getType(), button.getItem(),
                    GuiLayout.variables("name", category.getName(), "count", one.getValue(), "residence", flag.getResidence().getName(), "player", flag.getTargetName()),
                    CATEGORIES_PAGE + ".Buttons." + category.name(), CATEGORIES_PAGE + ".Default"));
            button.hideItemFlags();
            buttons.put(category.name(), button);
        }

        openPage(flag, CATEGORIES_PAGE, buttons, page, player, title, CATEGORY_SLOTS, null, newPage -> openCategoryUI(flag, newPage, player, title));
    }

    private void openUI(setFlagInfo flag, int page, Player player, String title) {

        FlagCategory category = flag.getCategory();
        CMIGuiButton back = null;
        if (category != null) {
            back = new CMIGuiButton(CMIMaterial.ARROW) {
                @Override
                public void click(GUIClickType type) {
                    openCategoryUI(flag, 1, player, title);
                }
            };
            back.setName(lm.Gui_Back.getMessage());
        }

        openPage(flag, FLAGS_PAGE, flag.getFlagButtons(), page, player, category == null ? title : title + " - " + category.getName(), null, back,
                newPage -> openUI(flag, newPage, player, title));
    }

    private void openPage(setFlagInfo flag, String pageName, Map<String, CMIGuiButton> buttons, int currentPage, Player player, String title, Integer[] defaultSlots,
            CMIGuiButton back, IntConsumer pageChange) {

        GuiLayout layout = this.layout;
        String type = flag.getType();
        int rows = layout.getRows(type, pageName);
        int size = rows * 9;
        int lastRow = size - 9;

        List<Integer> previousSlots = getButtonSlots(layout, type, pageName + ".PreviousPage", size, lastRow);
        List<Integer> nextSlots = getButtonSlots(layout, type, pageName + ".NextPage", size, lastRow + 8);
        List<Integer> infoSlots = getButtonSlots(layout, type, pageName + ".PageInfo", size, back == null ? lastRow + 4 : lastRow + 5);
        List<Integer> backSlots = back == null ? new ArrayList<Integer>() : getButtonSlots(layout, type, pageName + ".Back", size, lastRow + 4);

        Map<Integer, String> decorations = new LinkedHashMap<Integer, String>();
        for (String one : layout.getKeys(type, pageName + ".Decorations")) {
            String path = pageName + ".Decorations." + one;
            if (!layout.isEnabled(type, path))
                continue;
            for (Integer slot : layout.getSlots(type, path + ".Slots", size)) {
                decorations.putIfAbsent(slot, path);
            }
        }

        Set<Integer> reserved = new HashSet<Integer>(decorations.keySet());
        reserved.addAll(previousSlots);
        reserved.addAll(nextSlots);
        reserved.addAll(infoSlots);
        reserved.addAll(backSlots);

        Integer[] slots = defaultSlots == null ? range(Math.max(9, lastRow)) : defaultSlots;
        List<Integer> freeSlots = layout.getSlots(type, pageName + ".Slots", size, slots);
        freeSlots.removeAll(reserved);
        if (freeSlots.isEmpty())
            freeSlots.addAll(Arrays.asList(range(size)));

        List<Map<Integer, CMIGuiButton>> pages = arrange(layout, type, pageName, buttons, freeSlots, size);
        int page = Math.max(1, Math.min(currentPage, pages.size()));

        Map<String, Object> variables = GuiLayout.variables("title", title, "residence", flag.getResidence().getName(), "player", flag.getTargetName(),
                "category", flag.getCategory() == null ? "" : flag.getCategory().getName(), "page", page, "pages", pages.size(), "total", buttons.size());

        CMIGui gui = new CMIGui(player) {
            @Override
            public void pageChange(int newPage) {
                pageChange.accept(newPage);
            }
        };
        gui.setTitle(layout.getTitle(type, pageName, title, variables));
        gui.setInvSize(rows);
        gui.addLock(InvType.Gui);

        PageInfo pi = new PageInfo(freeSlots.size(), buttons.size(), page);
        pi.setTotalPages(pages.size());
        gui.setPagePrevButtons(orHidden(previousSlots));
        gui.setPageNextButtons(orHidden(nextSlots));
        gui.setPageMiddleButtons(orHidden(infoSlots));
        gui.addPagination(pi);
        gui.removeButton(HIDDEN_SLOT);

        styleButtons(gui, layout, type, previousSlots, variables, pageName + ".PreviousPage");
        styleButtons(gui, layout, type, nextSlots, variables, pageName + ".NextPage");
        styleButtons(gui, layout, type, infoSlots, variables, pageName + ".PageInfo");

        for (Integer slot : backSlots) {
            CMIGuiButton button = new CMIGuiButton(slot, layout.apply(type, back.getItem(), variables, pageName + ".Back")) {
                @Override
                public void click(GUIClickType clickType) {
                    back.click(clickType);
                }
            };
            gui.removeButton(slot);
            gui.addButton(button);
        }

        for (Entry<Integer, CMIGuiButton> one : pages.get(page - 1).entrySet()) {
            gui.removeButton(one.getKey());
            gui.addButton(one.getValue());
        }

        ItemStack filler = CMILib.getInstance().getConfigManager().getGUIEmptyField().getItemStack();

        for (Entry<Integer, String> one : decorations.entrySet()) {
            if (gui.getButton(one.getKey()) == null)
                gui.addButton(new CMIGuiButton(one.getKey(), layout.apply(type, filler, variables, one.getValue())));
        }

        if (layout.isEnabled(type, pageName + ".Background")) {
            ItemStack background = layout.apply(type, filler, variables, pageName + ".Background");
            for (Integer slot : layout.getSlots(type, pageName + ".Background.Slots", size, range(size))) {
                if (gui.getButton(slot) == null)
                    gui.addEmptyButton(background, slot);
            }
        }

        gui.open();
    }

    private static List<Map<Integer, CMIGuiButton>> arrange(GuiLayout layout, String type, String pageName, Map<String, CMIGuiButton> buttons, List<Integer> freeSlots, int size) {
        List<Map<Integer, CMIGuiButton>> pages = new ArrayList<Map<Integer, CMIGuiButton>>();
        pages.add(new HashMap<Integer, CMIGuiButton>());

        List<CMIGuiButton> unplaced = new ArrayList<CMIGuiButton>();
        for (Entry<String, CMIGuiButton> one : buttons.entrySet()) {
            String path = pageName + ".Buttons." + one.getKey();
            List<Integer> slots = layout.getSlots(type, path + ".Slot", size);
            int page = Math.min(layout.getPage(type, path), buttons.size());
            while (!slots.isEmpty() && pages.size() < page) {
                pages.add(new HashMap<Integer, CMIGuiButton>());
            }
            if (slots.isEmpty() || pages.get(page - 1).putIfAbsent(slots.get(0), one.getValue()) != null)
                unplaced.add(one.getValue());
        }

        int page = 0;
        int index = 0;
        for (CMIGuiButton one : unplaced) {
            while (pages.get(page).containsKey(freeSlots.get(index))) {
                index++;
                if (index >= freeSlots.size()) {
                    index = 0;
                    page++;
                    if (page >= pages.size())
                        pages.add(new HashMap<Integer, CMIGuiButton>());
                }
            }
            pages.get(page).put(freeSlots.get(index), one);
        }

        if (!buttons.isEmpty())
            pages.removeIf(Map::isEmpty);

        for (Map<Integer, CMIGuiButton> map : pages) {
            for (Entry<Integer, CMIGuiButton> one : map.entrySet()) {
                one.getValue().setSlot(one.getKey());
            }
        }
        return pages;
    }

    private static List<Integer> getButtonSlots(GuiLayout layout, String type, String path, int size, int defaultSlot) {
        return layout.isEnabled(type, path) ? layout.getSlots(type, path + ".Slot", size, defaultSlot) : new ArrayList<Integer>();
    }

    private static Set<Integer> orHidden(List<Integer> slots) {
        return new HashSet<Integer>(slots.isEmpty() ? Arrays.asList(HIDDEN_SLOT) : slots);
    }

    private static void styleButtons(CMIGui gui, GuiLayout layout, String type, List<Integer> slots, Map<String, Object> variables, String path) {
        for (Integer slot : slots) {
            CMIGuiButton button = gui.getButton(slot);
            if (button != null)
                button.setItem(layout.apply(type, button.getItem(), variables, path));
        }
    }

    private static Integer[] range(int size) {
        Integer[] slots = new Integer[size];
        for (int i = 0; i < size; i++) {
            slots[i] = i;
        }
        return slots;
    }

    public void openSetFlagGui(Player player, ClaimedResidence res, boolean resadmin, int page) {
        if (player == null || !player.isOnline())
            return;
        setFlagInfo flag = new setFlagInfo(res, player, resadmin);
        flag.recalculate();
        openUI(flag, page, player, lm.Gui_Set_Title.getMessage(res.getName()));
    }

    public FlagData getFlagData() {
        return flagData;
    }
}

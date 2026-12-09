package com.bekvon.bukkit.residence.gui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.bekvon.bukkit.residence.Residence;
import com.bekvon.bukkit.residence.containers.Flags;
import com.bekvon.bukkit.residence.containers.ResidencePlayer;
import com.bekvon.bukkit.residence.containers.lm;
import com.bekvon.bukkit.residence.protection.ClaimedResidence;
import com.bekvon.bukkit.residence.protection.FlagPermissions;
import com.bekvon.bukkit.residence.protection.FlagPermissions.FlagState;
import com.bekvon.bukkit.residence.protection.ResidencePermissions;

import com.bekvon.bukkit.residence.compat.CMIChatColor;
import com.bekvon.bukkit.residence.compat.PageInfo;
import com.bekvon.bukkit.residence.compat.CMIEnchantEnum;
import com.bekvon.bukkit.residence.compat.ConfigReader;
import com.bekvon.bukkit.residence.compat.GUI.CMIGui;
import com.bekvon.bukkit.residence.compat.GUI.CMIGuiButton;
import com.bekvon.bukkit.residence.compat.GUI.GUIManager.GUIClickType;
import com.bekvon.bukkit.residence.compat.GUI.GUIManager.GUIRows;
import com.bekvon.bukkit.residence.compat.CMIAsyncHead;
import com.bekvon.bukkit.residence.compat.CMIItemStack;
import com.bekvon.bukkit.residence.compat.CMIMaterial;
import com.bekvon.bukkit.residence.compat.Schedulers.CMIScheduler;

public class FlagUtil implements Listener {

    private static final class PendingSearch {
        final String resName;
        final UUID targetPlayer;
        final boolean resadmin;
        final FlagCategory returnCategory;
        final Runnable backAction;

        PendingSearch(String resName, UUID targetPlayer, boolean resadmin, FlagCategory returnCategory, Runnable backAction) {
            this.resName = resName;
            this.targetPlayer = targetPlayer;
            this.resadmin = resadmin;
            this.returnCategory = returnCategory;
            this.backAction = backAction;
        }
    }

    private FlagData flagData = new FlagData();
    private final Residence plugin;
    private final AtomicBoolean listenerRegistered = new AtomicBoolean(false);
    private final Map<UUID, PendingSearch> pendingSearches = new ConcurrentHashMap<>();

    public FlagUtil(Residence plugin) {
        this.plugin = plugin;
    }

    private void ensureListenerRegistered() {
        if (listenerRegistered.compareAndSet(false, true)) {
            Bukkit.getPluginManager().registerEvents(this, plugin);
        }
    }

    public void load() {
        ensureListenerRegistered();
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

    public void openSetFlagGui(Player player, ClaimedResidence res, boolean resadmin, int page) {
        FlagCategory savedCat = (player != null && plugin.getGuiMetaManager() != null)
                ? plugin.getGuiMetaManager().getPlayerPrefs(player.getUniqueId()).getFlagCategory()
                : FlagCategory.CORE;
        openSetFlagGui(player, res, resadmin, savedCat, null, page, null);
    }

    public void openSetFlagGui(Player player, ClaimedResidence res, boolean resadmin, FlagCategory category, String searchQuery, int page, Runnable backAction) {
        if (player == null || !player.isOnline() || res == null)
            return;
        ensureListenerRegistered();
        if (!resadmin && !res.getPermissions().hasResidencePermission(player, false)) {
            lm.General_NoPermission.sendMessage(player);
            return;
        }
        FlagCategory effectiveCat = category == null ? FlagCategory.CORE : category;
        setFlagInfo flag = new setFlagInfo(res, player, null, resadmin, effectiveCat, searchQuery);
        flag.recalculate();
        int maxPages = Math.max(1, (flag.getButtons().size() + 35) / 36);
        int safePage = Math.max(1, Math.min(page, maxPages));
        PageInfo pi = new PageInfo(36, flag.getButtons().size(), safePage);
        String baseTitle = lm.Gui_Set_Title.getMessage(res.getName());
        openUI(flag, pi, player, baseTitle, backAction);
    }

    public void openPsetFlagGui(Player player, UUID targetPlayer, ClaimedResidence res, boolean resadmin, int page) {
        FlagCategory savedCat = (player != null && plugin.getGuiMetaManager() != null)
                ? plugin.getGuiMetaManager().getPlayerPrefs(player.getUniqueId()).getFlagCategory()
                : FlagCategory.CORE;
        openPsetFlagGui(player, targetPlayer, res, resadmin, savedCat, null, page, null);
    }

    public void openPsetFlagGui(Player player, UUID targetPlayer, ClaimedResidence res, boolean resadmin, FlagCategory category, String searchQuery, int page, Runnable backAction) {
        if (player == null || !player.isOnline() || res == null)
            return;
        ensureListenerRegistered();
        if (!resadmin && !res.getPermissions().hasResidencePermission(player, false)) {
            lm.General_NoPermission.sendMessage(player);
            return;
        }
        FlagCategory effectiveCat = category == null ? FlagCategory.CORE : category;
        setFlagInfo flag = new setFlagInfo(res, player, targetPlayer, resadmin, effectiveCat, searchQuery);
        flag.recalculate();
        int maxPages = Math.max(1, (flag.getButtons().size() + 35) / 36);
        int safePage = Math.max(1, Math.min(page, maxPages));
        PageInfo pi = new PageInfo(36, flag.getButtons().size(), safePage);
        String targetName = resolvePlayerDisplayName(targetPlayer);
        String baseTitle = lm.Gui_Pset_Title.getMessage(res.getName(), targetName);
        openUI(flag, pi, player, baseTitle, backAction);
    }

    private void openUI(setFlagInfo flag, PageInfo pi, Player player, String baseTitle, Runnable backAction) {
        ClaimedResidence res = flag.getResidence();
        UUID targetPlayer = flag.getTargetPlayer();
        boolean resadmin = flag.isAdmin();
        FlagCategory activeCat = flag.getCategory();
        String searchQuery = flag.getSearchQuery();

        flag.setOnRefreshRequired(() -> {
            if (targetPlayer == null) {
                openSetFlagGui(player, res, resadmin, activeCat, searchQuery, pi.getCurrentPage(), backAction);
            } else {
                openPsetFlagGui(player, targetPlayer, res, resadmin, activeCat, searchQuery, pi.getCurrentPage(), backAction);
            }
        });
        String titleSuffix = (searchQuery != null && !searchQuery.isEmpty())
                ? " &8[&b" + searchQuery + "&8]"
                : " &8[" + activeCat.getDisplayName() + "&8]";
        String fullTitle = CMIChatColor.translate(baseTitle + titleSuffix);

        CMIGui gui = new CMIGui(player) {
            @Override
            public void pageChange(int newPage) {
                if (targetPlayer == null) {
                    openSetFlagGui(player, res, resadmin, activeCat, searchQuery, newPage, backAction);
                } else {
                    openPsetFlagGui(player, targetPlayer, res, resadmin, activeCat, searchQuery, newPage, backAction);
                }
            }
        };
        gui.setTitle(fullTitle);
        gui.setInvSize(GUIRows.r6);

        // Row 1 (Slots 0..6): Category Tabs
        FlagCategory[] tabs = FlagCategory.values();
        for (int idx = 0; idx < tabs.length && idx <= 6; idx++) {
            final FlagCategory tab = tabs[idx];
            boolean selected = (tab == activeCat);
            List<String> tabLore = new ArrayList<>();
            tabLore.add(selected ? lm.Gui_Flags_Tab_Selected.getMessage() : lm.Gui_Flags_Tab_Click.getMessage());
            ItemStack icon = buildControlItem(
                    tab.getIcon(),
                    (selected ? "&a▶ " : "&e") + tab.getDisplayName(),
                    tabLore,
                    selected);
            gui.addButton(new CMIGuiButton(idx, icon) {
                @Override
                public void click(GUIClickType type) {
                    if (plugin.getGuiMetaManager() != null) {
                        plugin.getGuiMetaManager().updateFlagCategory(player.getUniqueId(), tab);
                    }
                    if (targetPlayer == null) {
                        openSetFlagGui(player, res, resadmin, tab, searchQuery, 1, backAction);
                    } else {
                        openPsetFlagGui(player, targetPlayer, res, resadmin, tab, searchQuery, 1, backAction);
                    }
                }
            });
        }

        // Slot 7: Keyword Search (Chinese / English / Description)
        List<String> searchLore = new ArrayList<>();
        if (searchQuery != null && !searchQuery.isEmpty()) {
            searchLore.add(lm.Gui_Flags_Search_Current.getMessage(searchQuery));
        }
        searchLore.addAll(lm.Gui_Flags_Search_Lore.getMessageList());
        gui.addButton(new CMIGuiButton(7, buildControlItem(
                CMIMaterial.COMPASS,
                lm.Gui_Flags_Search_Name.getMessage(),
                searchLore,
                searchQuery != null && !searchQuery.isEmpty())) {
            @Override
            public void click(GUIClickType type) {
                if (type == GUIClickType.Right) {
                    if (targetPlayer == null) {
                        openSetFlagGui(player, res, resadmin, activeCat, null, 1, backAction);
                    } else {
                        openPsetFlagGui(player, targetPlayer, res, resadmin, activeCat, null, 1, backAction);
                    }
                    return;
                }
                player.closeInventory();
                pendingSearches.put(player.getUniqueId(), new PendingSearch(res.getName(), targetPlayer, resadmin, activeCat, backAction));
                lm.Gui_Flags_Search_Prompt.sendMessage(player);
            }
        });

        // Slot 8: Quick Presets Menu
        gui.addButton(new CMIGuiButton(8, buildControlItem(
                CMIMaterial.NETHER_STAR,
                lm.Gui_Flags_Preset_BtnName.getMessage(),
                lm.Gui_Flags_Preset_BtnLore.getMessageList(),
                false)) {
            @Override
            public void click(GUIClickType type) {
                Runnable reopenFlags = () -> {
                    ClaimedResidence live = plugin.getResidenceManager().getByName(res.getName());
                    if (live == null) {
                        player.closeInventory();
                        return;
                    }
                    if (targetPlayer == null) {
                        openSetFlagGui(player, live, resadmin, activeCat, searchQuery, 1, backAction);
                    } else {
                        openPsetFlagGui(player, targetPlayer, live, resadmin, activeCat, searchQuery, 1, backAction);
                    }
                };
                if (targetPlayer == null) {
                    openResidencePresetGui(player, res, resadmin, reopenFlags);
                } else {
                    openPlayerPresetGui(player, res, targetPlayer, resadmin, reopenFlags);
                }
            }
        });

        // Rows 2..5 (Slots 9..44): Flag Buttons
        if (flag.getButtons().isEmpty()) {
            gui.addButton(new CMIGuiButton(22, buildControlItem(
                    CMIMaterial.BARRIER,
                    lm.Gui_Flags_Empty_Name.getMessage(),
                    lm.Gui_Flags_Empty_Lore.getMessageList(),
                    false)));
        } else {
            for (CMIGuiButton one : flag.getButtons()) {
                if (pi.isContinue())
                    continue;
                if (pi.isBreak())
                    break;
                gui.addButton(one);
            }
        }

        // Row 6: Optional Back button + Pagination (add Back first so Previous shifts to slot 46)
        if (backAction != null) {
            gui.addButton(new CMIGuiButton(45, buildControlItem(
                    CMIMaterial.ARROW,
                    lm.Gui_Button_Back_Name.getMessage(),
                    null,
                    false)) {
                @Override
                public void click(GUIClickType type) {
                    backAction.run();
                }
            });
        }
        gui.addPagination(pi);

        gui.fillEmptyButtons();
        gui.open();
    }

    /**
     * 領地整體權限（/res set）一鍵預設組選擇器。
     */
    public void openResidencePresetGui(Player player, ClaimedResidence res, boolean resadmin, Runnable backAction) {
        boolean effAdmin = resadmin && (com.bekvon.bukkit.residence.containers.ResAdmin.isResAdmin(player)
                || plugin.getPermissionManager().isResidenceAdmin(player));
        if (player != null && !effAdmin && !player.hasPermission("residence.command.preset")) {
            lm.General_NoPermission.sendMessage(player);
            return;
        }
        CMIGui gui = buildResidencePresetGui(player, res, effAdmin, backAction);
        if (gui != null) {
            gui.open();
        }
    }

    public CMIGui buildResidencePresetGui(Player player, ClaimedResidence res, boolean resadmin, Runnable backAction) {
        if (player == null || res == null)
            return null;

        CMIGui gui = new CMIGui(player);
        gui.setTitle(CMIChatColor.translate(lm.Gui_Flags_Preset_ResTitle.getMessage(res.getName())));
        gui.setInvSize(GUIRows.r4);

        addPresetBtn(gui, 10, CMIMaterial.OAK_DOOR, lm.Gui_Flags_Preset_ResPublicName.getMessage(),
                lm.Gui_Flags_Preset_ResPublicLore.getMessageList(), player, res, "public", resadmin, backAction);
        addPresetBtn(gui, 11, CMIMaterial.IRON_DOOR, lm.Gui_Flags_Preset_ResPrivateName.getMessage(),
                lm.Gui_Flags_Preset_ResPrivateLore.getMessageList(), player, res, "private", resadmin, backAction);
        addPresetBtn(gui, 12, CMIMaterial.EMERALD, lm.Gui_Flags_Preset_ResShopName.getMessage(),
                lm.Gui_Flags_Preset_ResShopLore.getMessageList(), player, res, "shop", resadmin, backAction);
        addPresetBtn(gui, 13, CMIMaterial.HOPPER, "&a⚙ 生電／紅石農場",
                Arrays.asList("&7開啟漏斗/礦車/投擲器傳輸與紅石", "&7維持防破壞與防苦力怕"), player, res, "farm", resadmin, backAction);
        addPresetBtn(gui, 14, CMIMaterial.SHIELD, "&b🛡 公會共享基地",
                Arrays.asList("&7關閉 PvP 與爆炸蔓延", "&7開啟開門/按鈕/傳送，搭配成員權限"), player, res, "guild", resadmin, backAction);
        addPresetBtn(gui, 15, CMIMaterial.IRON_SWORD, "&c⚔ PvP 競技場",
                Arrays.asList("&7開啟 PvP 與傷敵互動，保持地形防破壞", "&7適合對戰活動與練習場"), player, res, "arena", resadmin, backAction);
        addPresetBtn(gui, 16, CMIMaterial.ITEM_FRAME, "&e🏛 展示博物館",
                Arrays.asList("&7開放參觀傳送，嚴格鎖定容器/踩踏/火焰/爆炸", "&7適合展示館與打卡建築"), player, res, "museum", resadmin, backAction);
        addPresetBtn(gui, 22, CMIMaterial.MILK_BUCKET, lm.Gui_Flags_Preset_ResResetName.getMessage(),
                lm.Gui_Flags_Preset_ResResetLore.getMessageList(), player, res, "reset", resadmin, backAction);

        gui.addButton(new CMIGuiButton(31, buildControlItem(
                CMIMaterial.ARROW,
                lm.Gui_Button_Back_Name.getMessage(),
                null,
                false)) {
            @Override
            public void click(GUIClickType type) {
                if (backAction != null)
                    backAction.run();
                else
                    player.closeInventory();
            }
        });

        gui.fillEmptyButtons();
        return gui;
    }

    private void addPresetBtn(CMIGui gui, int slot, CMIMaterial mat, String name, List<String> lore,
            Player player, ClaimedResidence res, String key, boolean resadmin, Runnable backAction) {
        final String resName = res.getName();
        gui.addButton(new CMIGuiButton(slot, buildControlItem(mat, name, lore, false)) {
            @Override
            public void click(GUIClickType type) {
                boolean effAdmin = resadmin && (com.bekvon.bukkit.residence.containers.ResAdmin.isResAdmin(player)
                        || plugin.getPermissionManager().isResidenceAdmin(player));
                ClaimedResidence live = plugin.getResidenceManager().getByName(resName);
                if (live == null) {
                    lm.Invalid_Residence.sendMessage(player);
                    player.closeInventory();
                    return;
                }
                applyResidencePreset(player, live, key, effAdmin);
                if (backAction != null)
                    backAction.run();
            }
        });
    }

    /**
     * 成員個人權限（/res pset）一鍵角色模板選擇器。
     */
    public void openPlayerPresetGui(Player player, ClaimedResidence res, UUID targetUuid, boolean resadmin, Runnable backAction) {
        if (player == null || !player.isOnline() || res == null || targetUuid == null)
            return;

        String targetName = resolvePlayerDisplayName(targetUuid);
        CMIGui gui = new CMIGui(player);
        gui.setTitle(CMIChatColor.translate(lm.Gui_Flags_Preset_PlayerTitle.getMessage(targetName)));
        gui.setInvSize(GUIRows.r3);

        // Slot 10: 信任好友 (trusted)
        gui.addButton(new CMIGuiButton(10, buildControlItem(
                CMIMaterial.EMERALD,
                lm.Gui_Members_Preset_TrustedName.getMessage(),
                lm.Gui_Members_Preset_TrustedLore.getMessageList(),
                false)) {
            @Override
            public void click(GUIClickType type) {
                applyPlayerPreset(player, res, targetUuid, "trusted", resadmin);
                if (backAction != null)
                    backAction.run();
            }
        });

        // Slot 11: 參觀訪客 (visitor)
        gui.addButton(new CMIGuiButton(11, buildControlItem(
                CMIMaterial.ENDER_EYE,
                lm.Gui_Members_Preset_VisitorName.getMessage(),
                lm.Gui_Members_Preset_VisitorLore.getMessageList(),
                false)) {
            @Override
            public void click(GUIClickType type) {
                applyPlayerPreset(player, res, targetUuid, "visitor", resadmin);
                if (backAction != null)
                    backAction.run();
            }
        });

        // Slot 12: 領地協管 (admin)
        gui.addButton(new CMIGuiButton(12, buildControlItem(
                CMIMaterial.GOLDEN_HELMET,
                lm.Gui_Members_Preset_AdminName.getMessage(),
                lm.Gui_Members_Preset_AdminLore.getMessageList(),
                false)) {
            @Override
            public void click(GUIClickType type) {
                applyPlayerPreset(player, res, targetUuid, "admin", resadmin);
                if (backAction != null)
                    backAction.run();
            }
        });

        // Slot 14: 貼鄰好友 (neighbor)
        gui.addButton(new CMIGuiButton(14, buildControlItem(
                CMIMaterial.OAK_FENCE_GATE,
                lm.Gui_Members_Preset_NeighborName.getMessage(),
                lm.Gui_Members_Preset_NeighborLore.getMessageList(),
                false)) {
            @Override
            public void click(GUIClickType type) {
                applyPlayerPreset(player, res, targetUuid, "neighbor", resadmin);
                if (backAction != null)
                    backAction.run();
            }
        });

        // Slot 15: 黑名單封鎖 (blocked)
        gui.addButton(new CMIGuiButton(15, buildControlItem(
                CMIMaterial.BARRIER,
                lm.Gui_Members_Preset_BlockedName.getMessage(),
                lm.Gui_Members_Preset_BlockedLore.getMessageList(),
                false)) {
            @Override
            public void click(GUIClickType type) {
                applyPlayerPreset(player, res, targetUuid, "blocked", resadmin);
                if (backAction != null)
                    backAction.run();
            }
        });

        // Slot 16: 清空個人權限 (clear)
        gui.addButton(new CMIGuiButton(16, buildControlItem(
                CMIMaterial.MILK_BUCKET,
                lm.Gui_Members_Preset_ClearName.getMessage(),
                lm.Gui_Members_Preset_ClearLore.getMessageList(),
                false)) {
            @Override
            public void click(GUIClickType type) {
                applyPlayerPreset(player, res, targetUuid, "clear", resadmin);
                if (backAction != null)
                    backAction.run();
            }
        });

        // Slot 22: Back
        gui.addButton(new CMIGuiButton(22, buildControlItem(
                CMIMaterial.ARROW,
                lm.Gui_Button_Back_Name.getMessage(),
                null,
                false)) {
            @Override
            public void click(GUIClickType type) {
                if (backAction != null)
                    backAction.run();
                else
                    player.closeInventory();
            }
        });

        gui.fillEmptyButtons();
        gui.open();
    }

    public boolean applyResidencePreset(Player actor, ClaimedResidence res, String presetKey, boolean resadmin) {
        if (actor == null || res == null || presetKey == null)
            return false;
        ResidencePermissions perms = res.getPermissions();
        if (!resadmin && !perms.hasResidencePermission(actor, false)) {
            lm.General_NoPermission.sendMessage(actor);
            return false;
        }
        switch (presetKey.toLowerCase()) {
        case "public": {
            boolean ok = perms.setFlag(actor, Flags.tp.toString(), FlagState.TRUE, resadmin, false)
                    & perms.setFlag(actor, Flags.move.toString(), FlagState.TRUE, resadmin, false)
                    & perms.setFlag(actor, Flags.use.toString(), FlagState.TRUE, resadmin, false)
                    & perms.setFlag(actor, Flags.door.toString(), FlagState.TRUE, resadmin, false);
            notifyPresetResult(actor, lm.Gui_Flags_Preset_ResPublicName.getMessage(), res.getName(), ok);
            return ok;
        }
        case "private": {
            boolean ok = perms.setFlag(actor, Flags.tp.toString(), FlagState.FALSE, resadmin, false)
                    & perms.setFlag(actor, Flags.build.toString(), FlagState.FALSE, resadmin, false)
                    & perms.setFlag(actor, Flags.container.toString(), FlagState.FALSE, resadmin, false)
                    & perms.setFlag(actor, Flags.use.toString(), FlagState.FALSE, resadmin, false);
            notifyPresetResult(actor, lm.Gui_Flags_Preset_ResPrivateName.getMessage(), res.getName(), ok);
            return ok;
        }
        case "shop": {
            boolean ok = perms.setFlag(actor, Flags.tp.toString(), FlagState.TRUE, resadmin, false)
                    & perms.setFlag(actor, Flags.move.toString(), FlagState.TRUE, resadmin, false)
                    & perms.setFlag(actor, Flags.use.toString(), FlagState.TRUE, resadmin, false)
                    & perms.setFlag(actor, Flags.trade.toString(), FlagState.TRUE, resadmin, false)
                    & perms.setFlag(actor, Flags.shop.toString(), FlagState.TRUE, resadmin, false)
                    & perms.setFlag(actor, Flags.pvp.toString(), FlagState.FALSE, resadmin, false);
            notifyPresetResult(actor, lm.Gui_Flags_Preset_ResShopName.getMessage(), res.getName(), ok);
            return ok;
        }
        case "farm": {
            boolean ok = perms.setFlag(actor, Flags.build.toString(), FlagState.FALSE, resadmin, false)
                    & perms.setFlag(actor, Flags.container.toString(), FlagState.FALSE, resadmin, false)
                    & perms.setFlag(actor, Flags.hopper_pickup.toString(), FlagState.TRUE, resadmin, false)
                    & perms.setFlag(actor, Flags.hopper_in.toString(), FlagState.TRUE, resadmin, false)
                    & perms.setFlag(actor, Flags.hopper_out.toString(), FlagState.TRUE, resadmin, false)
                    & perms.setFlag(actor, Flags.hopper_cross_in.toString(), FlagState.TRUE, resadmin, false)
                    & perms.setFlag(actor, Flags.hopper_cross_out.toString(), FlagState.TRUE, resadmin, false)
                    & perms.setFlag(actor, Flags.minecart_pickup.toString(), FlagState.TRUE, resadmin, false)
                    & perms.setFlag(actor, Flags.minecart_in.toString(), FlagState.TRUE, resadmin, false)
                    & perms.setFlag(actor, Flags.minecart_out.toString(), FlagState.TRUE, resadmin, false)
                    & perms.setFlag(actor, Flags.dispense.toString(), FlagState.TRUE, resadmin, false)
                    & perms.setFlag(actor, Flags.piston.toString(), FlagState.TRUE, resadmin, false)
                    & perms.setFlag(actor, Flags.creeper.toString(), FlagState.FALSE, resadmin, false);
            notifyPresetResult(actor, "生電／紅石農場", res.getName(), ok);
            return ok;
        }
        case "guild": {
            boolean ok = perms.setFlag(actor, Flags.tp.toString(), FlagState.TRUE, resadmin, false)
                    & perms.setFlag(actor, Flags.move.toString(), FlagState.TRUE, resadmin, false)
                    & perms.setFlag(actor, Flags.door.toString(), FlagState.TRUE, resadmin, false)
                    & perms.setFlag(actor, Flags.button.toString(), FlagState.TRUE, resadmin, false)
                    & perms.setFlag(actor, Flags.pvp.toString(), FlagState.FALSE, resadmin, false)
                    & perms.setFlag(actor, Flags.tnt.toString(), FlagState.FALSE, resadmin, false)
                    & perms.setFlag(actor, Flags.creeper.toString(), FlagState.FALSE, resadmin, false)
                    & perms.setFlag(actor, Flags.firespread.toString(), FlagState.FALSE, resadmin, false);
            notifyPresetResult(actor, "公會共享基地", res.getName(), ok);
            return ok;
        }
        case "arena": {
            boolean ok = perms.setFlag(actor, Flags.tp.toString(), FlagState.TRUE, resadmin, false)
                    & perms.setFlag(actor, Flags.move.toString(), FlagState.TRUE, resadmin, false)
                    & perms.setFlag(actor, Flags.pvp.toString(), FlagState.TRUE, resadmin, false)
                    & perms.setFlag(actor, Flags.build.toString(), FlagState.FALSE, resadmin, false)
                    & perms.setFlag(actor, Flags.destroy.toString(), FlagState.FALSE, resadmin, false)
                    & perms.setFlag(actor, Flags.tnt.toString(), FlagState.FALSE, resadmin, false)
                    & perms.setFlag(actor, Flags.creeper.toString(), FlagState.FALSE, resadmin, false);
            notifyPresetResult(actor, "PvP 競技場", res.getName(), ok);
            return ok;
        }
        case "museum": {
            boolean ok = perms.setFlag(actor, Flags.tp.toString(), FlagState.TRUE, resadmin, false)
                    & perms.setFlag(actor, Flags.move.toString(), FlagState.TRUE, resadmin, false)
                    & perms.setFlag(actor, Flags.build.toString(), FlagState.FALSE, resadmin, false)
                    & perms.setFlag(actor, Flags.container.toString(), FlagState.FALSE, resadmin, false)
                    & perms.setFlag(actor, Flags.trample.toString(), FlagState.FALSE, resadmin, false)
                    & perms.setFlag(actor, Flags.firespread.toString(), FlagState.FALSE, resadmin, false)
                    & perms.setFlag(actor, Flags.explode.toString(), FlagState.FALSE, resadmin, false)
                    & perms.setFlag(actor, Flags.pvp.toString(), FlagState.FALSE, resadmin, false);
            notifyPresetResult(actor, "展示博物館", res.getName(), ok);
            return ok;
        }
        case "reset":
            if (!resadmin && res.getRaid().isRaidInitialized()) {
                lm.Raid_noFlagChange.sendMessage(actor);
                return false;
            }
            com.bekvon.bukkit.residence.event.ResidenceFlagChangeEvent resetEvent = new com.bekvon.bukkit.residence.event.ResidenceFlagChangeEvent(
                    res, actor, "ALL", com.bekvon.bukkit.residence.event.ResidenceFlagChangeEvent.FlagType.RESIDENCE, FlagState.NEITHER, null);
            Bukkit.getPluginManager().callEvent(resetEvent);
            if (resetEvent.isCancelled()) {
                return false;
            }
            perms.applyDefaultFlags(actor, resadmin);
            return true;
        default:
            return false;
        }
    }

    private void notifyPresetResult(Player actor, String presetDisplay, String resName, boolean allSucceeded) {
        if (allSucceeded) {
            lm.Gui_Flags_Preset_Applied.sendMessage(actor, presetDisplay, resName);
        } else {
            actor.sendMessage(CMIChatColor.translate("&e[模板] 已套用部分「" + presetDisplay + "」設定至 &6" + resName + " &e（部分旗標因權限或防護規則而略過）"));
        }
    }

    public boolean applyPlayerPreset(Player actor, ClaimedResidence res, UUID targetUuid, String presetKey, boolean resadmin) {
        if (actor == null || res == null || targetUuid == null || presetKey == null)
            return false;
        ResidencePermissions perms = res.getPermissions();
        if (!resadmin && !perms.hasResidencePermission(actor, false)) {
            lm.General_NoPermission.sendMessage(actor);
            return false;
        }
        String targetName = resolvePlayerDisplayName(targetUuid);
        switch (presetKey.toLowerCase()) {
        case "trusted":
            perms.removeAllPlayerFlags(actor, targetUuid, resadmin);
            applyTrustedGroup(actor, perms, targetUuid, resadmin);
            lm.Gui_Members_Preset_Applied.sendMessage(actor, lm.Gui_Members_Preset_TrustedName.getMessage(), targetName, res.getName());
            return true;
        case "visitor":
            perms.removeAllPlayerFlags(actor, targetUuid, resadmin);
            perms.setPlayerFlag(actor, targetUuid, Flags.move.toString(), FlagState.TRUE, resadmin, false);
            perms.setPlayerFlag(actor, targetUuid, Flags.tp.toString(), FlagState.TRUE, resadmin, false);
            perms.setPlayerFlag(actor, targetUuid, Flags.use.toString(), FlagState.TRUE, resadmin, false);
            perms.setPlayerFlag(actor, targetUuid, Flags.door.toString(), FlagState.TRUE, resadmin, false);
            lm.Gui_Members_Preset_Applied.sendMessage(actor, lm.Gui_Members_Preset_VisitorName.getMessage(), targetName, res.getName());
            return true;
        case "admin":
            perms.removeAllPlayerFlags(actor, targetUuid, resadmin);
            applyTrustedGroup(actor, perms, targetUuid, resadmin);
            perms.setPlayerFlag(actor, targetUuid, Flags.admin.toString(), FlagState.TRUE, resadmin, false);
            lm.Gui_Members_Preset_Applied.sendMessage(actor, lm.Gui_Members_Preset_AdminName.getMessage(), targetName, res.getName());
            return true;
        case "neighbor":
            perms.setPlayerFlag(actor, targetUuid, Flags.neighbor.toString(), FlagState.TRUE, resadmin, false);
            lm.Gui_Members_Preset_Applied.sendMessage(actor, lm.Gui_Members_Preset_NeighborName.getMessage(), targetName, res.getName());
            return true;
        case "blocked":
            perms.removeAllPlayerFlags(actor, targetUuid, resadmin);
            perms.setPlayerFlag(actor, targetUuid, Flags.move.toString(), FlagState.FALSE, resadmin, false);
            perms.setPlayerFlag(actor, targetUuid, Flags.tp.toString(), FlagState.FALSE, resadmin, false);
            perms.setPlayerFlag(actor, targetUuid, Flags.build.toString(), FlagState.FALSE, resadmin, false);
            perms.setPlayerFlag(actor, targetUuid, Flags.container.toString(), FlagState.FALSE, resadmin, false);
            perms.setPlayerFlag(actor, targetUuid, Flags.use.toString(), FlagState.FALSE, resadmin, false);
            lm.Gui_Members_Preset_Applied.sendMessage(actor, lm.Gui_Members_Preset_BlockedName.getMessage(), targetName, res.getName());
            return true;
        case "clear":
            perms.removeAllPlayerFlags(actor, targetUuid, resadmin);
            return true;
        default:
            return false;
        }
    }

    private void applyTrustedGroup(Player actor, ResidencePermissions perms, UUID targetUuid, boolean resadmin) {
        Map<String, FlagState> trustedFlags = FlagPermissions.getValidFlagGroups().get("trusted");
        if (trustedFlags != null && !trustedFlags.isEmpty()) {
            for (Map.Entry<String, FlagState> entry : trustedFlags.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    perms.setPlayerFlag(actor, targetUuid, entry.getKey(), entry.getValue(), resadmin, false);
                }
            }
        } else {
            for (String f : Arrays.asList("build", "destroy", "container", "use", "move", "tp", "harvest", "trade")) {
                perms.setPlayerFlag(actor, targetUuid, f, FlagState.TRUE, resadmin, false);
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChatSearch(AsyncChatEvent event) {
        Player player = event.getPlayer();
        PendingSearch pending = pendingSearches.remove(player.getUniqueId());
        if (pending == null)
            return;
        event.setCancelled(true);
        String msg = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();
        String query;
        if (msg.equalsIgnoreCase("cancel") || msg.equals("取消")) {
            query = null;
        } else if (msg.equalsIgnoreCase("clear") || msg.equals("清除")) {
            query = null;
        } else {
            query = msg;
        }
        FlagCategory nextCat = (query != null && !query.isEmpty()) ? FlagCategory.ALL : pending.returnCategory;
        player.getScheduler().run(plugin, task -> {
            if (!player.isOnline())
                return;
            ClaimedResidence live = plugin.getResidenceManager().getByName(pending.resName);
            if (live == null) {
                lm.Invalid_Residence.sendMessage(player);
                return;
            }
            if (pending.targetPlayer == null) {
                openSetFlagGui(player, live, pending.resadmin, nextCat, query, 1, pending.backAction);
            } else {
                openPsetFlagGui(player, pending.targetPlayer, live, pending.resadmin, nextCat, query, 1, pending.backAction);
            }
        }, null);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        pendingSearches.remove(event.getPlayer().getUniqueId());
    }

    private static String resolvePlayerDisplayName(UUID targetPlayer) {
        if (targetPlayer == null)
            return "Unknown";
        String targetName = ResidencePlayer.getName(targetPlayer);
        if (targetName == null || targetName.isEmpty()) {
            OfflinePlayer off = Bukkit.getOfflinePlayer(targetPlayer);
            targetName = off != null && off.getName() != null ? off.getName() : targetPlayer.toString().substring(0, 8);
        }
        return targetName;
    }

    private static ItemStack buildControlItem(CMIMaterial material, String displayName, List<String> lore, boolean glow) {
        ItemStack stack = (material == null ? CMIMaterial.STONE : material).newItemStack();
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            if (displayName != null) {
                meta.setDisplayName(CMIChatColor.translate(displayName));
            }
            if (lore != null && !lore.isEmpty()) {
                List<String> colored = new ArrayList<>(lore.size());
                for (String line : lore) {
                    colored.add(CMIChatColor.translate(line));
                }
                meta.setLore(colored);
            }
            if (glow) {
                meta.addEnchant(CMIEnchantEnum.LUCK_OF_THE_SEA.getEnchantment(), 1, true);
            }
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public FlagData getFlagData() {
        return flagData;
    }
}

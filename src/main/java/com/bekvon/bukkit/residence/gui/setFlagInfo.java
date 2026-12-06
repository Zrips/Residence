package com.bekvon.bukkit.residence.gui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import com.google.common.collect.HashMultimap;

import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;

import com.bekvon.bukkit.residence.Residence;
import com.bekvon.bukkit.residence.containers.Flags;
import com.bekvon.bukkit.residence.containers.lm;
import com.bekvon.bukkit.residence.protection.ClaimedResidence;
import com.bekvon.bukkit.residence.protection.FlagPermissions;
import com.bekvon.bukkit.residence.protection.FlagPermissions.FlagCombo;
import com.bekvon.bukkit.residence.protection.FlagPermissions.FlagState;
import com.bekvon.bukkit.residence.protection.ResidencePermissions;

import net.Zrips.CMILib.Colors.CMIChatColor;
import net.Zrips.CMILib.Container.CMIText;
import net.Zrips.CMILib.Enchants.CMIEnchantEnum;
import net.Zrips.CMILib.GUI.CMIGuiButton;
import net.Zrips.CMILib.GUI.GUIManager.GUIClickType;
import net.Zrips.CMILib.Version.Version;

public class setFlagInfo {

    private ClaimedResidence residence;
    private Player player;
    private UUID targetPlayer = null;
    private LinkedHashMap<Flags, List<String>> description = new LinkedHashMap<Flags, List<String>>();
    private List<CMIGuiButton> buttons = new ArrayList<CMIGuiButton>();
    private boolean admin = false;
    private FlagCategory category = FlagCategory.CORE;
    private String searchQuery = null;
    private Runnable onRefreshRequired = null;

    public setFlagInfo(ClaimedResidence residence, Player player, boolean admin) {
        this(residence, player, null, admin, FlagCategory.CORE, null);
    }

    public setFlagInfo(ClaimedResidence residence, Player player, UUID targetPlayer, boolean admin) {
        this(residence, player, targetPlayer, admin, FlagCategory.CORE, null);
    }

    public setFlagInfo(ClaimedResidence residence, Player player, UUID targetPlayer, boolean admin, FlagCategory category, String searchQuery) {
        this.residence = residence;
        this.player = player;
        this.targetPlayer = targetPlayer;
        this.admin = admin;
        this.category = category == null ? FlagCategory.CORE : category;
        this.searchQuery = (searchQuery == null || searchQuery.trim().isEmpty()) ? null : searchQuery.trim();
        fillFlagDescriptions();
    }

    public FlagCategory getCategory() {
        return category;
    }

    public void setCategory(FlagCategory category) {
        this.category = category == null ? FlagCategory.CORE : category;
    }

    public String getSearchQuery() {
        return searchQuery;
    }

    public void setSearchQuery(String searchQuery) {
        this.searchQuery = (searchQuery == null || searchQuery.trim().isEmpty()) ? null : searchQuery.trim();
    }

    public void setOnRefreshRequired(Runnable onRefreshRequired) {
        this.onRefreshRequired = onRefreshRequired;
    }

    public UUID getTargetPlayer() {
        return targetPlayer;
    }

    public void setAdmin(boolean state) {
        this.admin = state;
    }

    public boolean isAdmin() {
        return this.admin;
    }

    public ClaimedResidence getResidence() {
        return this.residence;
    }

    public Player getPlayer() {
        return this.player;
    }

    private void fillFlagDescriptions() {
        for (Flags flag : Flags.values()) {
            List<String> lore = new ArrayList<String>();
            int i = 0;
            String sentence = "";

            for (String oneWord : flag.getDesc().split(" ")) {
                sentence += oneWord + " ";
                if (i > 4) {
                    lore.add(ChatColor.YELLOW + sentence);
                    sentence = "";
                    i = 0;
                }
                i++;
            }
            lore.add(ChatColor.YELLOW + sentence);
            description.put(flag, lore);
        }
    }

    public void recalculate() {
        if (targetPlayer == null)
            recalculateResidence();
        else
            recalculatePlayer();
    }

    private void recalculateResidence() {
        buttons.clear();

        List<String> flags = residence.getPermissions().getPossibleFlags(player, true, this.admin);

        Map<String, Boolean> resFlags = new HashMap<String, Boolean>();
        Map<String, Object> TempPermMap = new LinkedHashMap<String, Object>();

        Map<String, Boolean> globalFlags = Residence.getInstance().getPermissionManager().getAllFlags().getFlags();

        for (Entry<String, Boolean> one : residence.getPermissions().getFlags().entrySet()) {
            if (flags.contains(one.getKey())) {
                resFlags.put(one.getKey(), one.getValue());
            }
        }

        for (Entry<String, Boolean> one : globalFlags.entrySet()) {
            String fname = one.getKey();

            Flags flag = Flags.getFlag(fname);

            if (flag != null && !flag.isGlobalyEnabled())
                continue;

            if (!flags.contains(one.getKey())) {
                continue;
            }

            if (resFlags.containsKey(one.getKey()))
                TempPermMap.put(one.getKey(), resFlags.get(one.getKey()) ? FlagState.TRUE : FlagState.FALSE);
            else
                TempPermMap.put(one.getKey(), FlagState.NEITHER);
        }

        if (targetPlayer == null)
            TempPermMap.remove("admin");

        TempPermMap = Residence.getInstance().getSortingManager().sortByKeyASC(TempPermMap);

//	FlagData flagData = Residence.getInstance().getFlagUtilManager().getFlagData();

        LinkedHashMap<String, Object> permMap = new LinkedHashMap<String, Object>();
        for (Entry<String, Object> one : TempPermMap.entrySet()) {
            permMap.put(one.getKey(), one.getValue());
        }

        String cmdPrefix = admin ? "resadmin" : "res";

        int i = 0;
        for (Entry<String, Object> one : permMap.entrySet()) {
            String key = one.getKey();
            Flags flagEnum = Flags.getFlag(key);
            boolean modified = resFlags.containsKey(key);
            if (!FlagCategory.matchesCategory(this.category, key, modified))
                continue;
            if (!FlagCategory.matchesSearch(flagEnum, key, this.searchQuery))
                continue;

            int slot = 9 + (i % 36);

            CMIGuiButton button = new CMIGuiButton(slot, updateLook(key)) {
                @Override
                public void click(GUIClickType type) {
                    if (!admin && !com.bekvon.bukkit.residence.permissions.PermissionManager.ResPerm.command_$1.hasPermission(player, "set")) {
                        lm.General_NoPermission.sendMessage(player);
                        return;
                    }
                    FlagState targetState = FlagState.TRUE;
                    switch (type) {
                    case Left:
                        break;
                    case Right:
                        targetState = FlagState.FALSE;
                        break;
                    case RightShift:
                    case LeftShift:
                    case MiddleMouse:
                        targetState = FlagState.NEITHER;
                        break;
                    default:
                        break;
                    }

                    boolean changed = residence.getPermissions().setFlag(player, key, targetState, admin, false);
                    if (changed && Residence.getInstance().getConfigManager().isConsoleLogsShowFlagChanges())
                        lm.consoleMessage(player.getName() + " issued server command: /" + cmdPrefix + " set " + residence.getName() + " " + key + " " + targetState.getName());
                    if (changed && category == FlagCategory.MODIFIED && targetState == FlagState.NEITHER && onRefreshRequired != null) {
                        onRefreshRequired.run();
                        return;
                    }
                    updateLooks();
                }

                @Override
                public void updateLooks() {
                    this.setItem(updateLook(key));
                    hideItemFlags();
                    this.update();
                }
            };
            button.hideItemFlags();
            buttons.add(button);
            i++;
        }

    }

    private void recalculatePlayer() {
        Map<String, Boolean> globalFlags = Residence.getInstance().getPermissionManager().getAllFlags().getFlags();

        List<String> flags = residence.getPermissions().getPossibleFlags(player, false, this.admin);

        Map<String, Boolean> resFlags = new HashMap<String, Boolean>();

        for (Entry<String, Boolean> one : residence.getPermissions().getFlags().entrySet()) {
            if (flags.contains(one.getKey()))
                resFlags.put(one.getKey(), one.getValue());
        }

        if (targetPlayer != null) {

            Set<String> possibleResPFlags = FlagPermissions.getAllPossibleFlags();
            Map<String, Boolean> temp = new HashMap<String, Boolean>();
            for (String one : possibleResPFlags) {
                if (globalFlags.containsKey(one))
                    temp.put(one, globalFlags.get(one));
            }
            globalFlags = temp;

            Map<String, Boolean> pFlags = residence.getPermissions().getPlayerFlags(targetPlayer);

            if (pFlags != null)
                for (Entry<String, Boolean> one : pFlags.entrySet()) {
                    resFlags.put(one.getKey(), one.getValue());
                }
        }

        LinkedHashMap<String, Object> TempPermMap = new LinkedHashMap<String, Object>();

        for (Entry<String, Boolean> one : globalFlags.entrySet()) {
            if (!flags.contains(one.getKey()))
                continue;

            Flags flag = Flags.getFlag(one.getKey());
            if (flag != null && !flag.isGlobalyEnabled())
                continue;

            if (resFlags.containsKey(one.getKey()))
                TempPermMap.put(one.getKey(), resFlags.get(one.getKey()) ? FlagState.TRUE : FlagState.FALSE);
            else
                TempPermMap.put(one.getKey(), FlagState.NEITHER);
        }

        TempPermMap = (LinkedHashMap<String, Object>) Residence.getInstance().getSortingManager().sortByKeyASC(TempPermMap);

        LinkedHashMap<String, Object> permMap = new LinkedHashMap<String, Object>();
        for (Entry<String, Object> one : TempPermMap.entrySet()) {
            permMap.put(one.getKey(), one.getValue());
        }

        buttons.clear();
        Map<String, Boolean> explicitPlayerFlags = targetPlayer != null ? residence.getPermissions().getPlayerFlags(targetPlayer) : null;
        String targetPlayerName = targetPlayer == null ? "" : " " + targetPlayer;
        String cmdPrefix = admin ? "resadmin" : "res";

        int i = 0;
        for (Entry<String, Object> one : permMap.entrySet()) {
            String key = one.getKey();
            Flags flagEnum = Flags.getFlag(key);
            boolean modified = explicitPlayerFlags != null && explicitPlayerFlags.containsKey(key);
            if (!FlagCategory.matchesCategory(this.category, key, modified))
                continue;
            if (!FlagCategory.matchesSearch(flagEnum, key, this.searchQuery))
                continue;

            int slot = 9 + (i % 36);

            CMIGuiButton button = new CMIGuiButton(slot, updateLook(key)) {
                @Override
                public void click(GUIClickType type) {
                    if (!admin && !com.bekvon.bukkit.residence.permissions.PermissionManager.ResPerm.command_$1.hasPermission(player, "pset")) {
                        lm.General_NoPermission.sendMessage(player);
                        return;
                    }
                    FlagState targetState = FlagState.TRUE;
                    switch (type) {
                    case Left:
                        break;
                    case Right:
                        targetState = FlagState.FALSE;
                        break;
                    case RightShift:
                    case LeftShift:
                    case MiddleMouse:
                        targetState = FlagState.NEITHER;
                        break;
                    default:
                        break;
                    }

                    boolean changed = residence.getPermissions().setPlayerFlag(player, targetPlayer, key, targetState, admin, false);
                    if (changed && Residence.getInstance().getConfigManager().isConsoleLogsShowFlagChanges())
                        lm.consoleMessage(player.getName() + " issued server command: /" + cmdPrefix + " pset " + residence.getName() + targetPlayerName + " " + key + " " + targetState.getName());
                    if (changed && category == FlagCategory.MODIFIED && targetState == FlagState.NEITHER && onRefreshRequired != null) {
                        onRefreshRequired.run();
                        return;
                    }
                    updateLooks();
                }

                @Override
                public void updateLooks() {
                    this.setItem(updateLook(key));
                    hideItemFlags();
                    this.update();
                }

            };
            i++;

            button.hideItemFlags();
            buttons.add(button);
        }

    }

    private ItemStack updateLook(String flagName) {

        Boolean have = null;
        ResidencePermissions fp = this.residence.getPermissions();

        Flags flag = Flags.getFlag(flagName);
        if (flag == null || flag == Flags.container_put || flag == Flags.container_take) {
            Map<String, Boolean> flags = targetPlayer == null ? fp.getFlags() : fp.getPlayerFlags(targetPlayer);
            have = flags == null ? null : flags.get(flagName);
        } else if (this.targetPlayer != null) {
            if (fp.playerHas(targetPlayer, flagName, FlagCombo.OnlyTrue))
                have = true;
            else if (fp.playerHas(targetPlayer, flagName, FlagCombo.OnlyFalse))
                have = false;
        } else {
            if (fp.has(flagName, FlagCombo.OnlyTrue))
                have = true;
            else if (fp.has(flagName, FlagCombo.OnlyFalse))
                have = false;
        }

        FlagState state = FlagState.NEITHER;
        if (have == null) {

        } else if (have)
            state = FlagState.TRUE;
        else
            state = FlagState.FALSE;

        ItemStack miscInfo = Residence.getInstance().getConfigManager().getGuiBottonStates(state).clone();

        FlagData flagData = Residence.getInstance().getFlagUtilManager().getFlagData();

        if (flagData.contains(flagName))
            miscInfo = flagData.getItem(flagName).clone();

        if (state == FlagState.TRUE) {
            ItemMeta im = miscInfo.getItemMeta();
            if (im != null) {
                im.addEnchant(CMIEnchantEnum.LUCK_OF_THE_SEA.getEnchantment(), 1, true);
                miscInfo.setItemMeta(im);
            }
        } else
            miscInfo.removeEnchantment(CMIEnchantEnum.LUCK_OF_THE_SEA.getEnchantment());

        if (flag != null)
            flagName = flag.getName();
        if (flagName == null)
            flagName = "Unknown";

        ItemMeta MiscInfoMeta = miscInfo.getItemMeta();

        // Can it be null?
        if (MiscInfoMeta == null)
            return miscInfo;
        ConfigurationSection customLocale = flag == null ? Residence.getInstance().getLocaleManager().getFlagLocale(flagName) : null;
        String translated = customLocale == null ? null : customLocale.getString("Translated");
        if (translated != null)
            MiscInfoMeta.setDisplayName(lm.Gui_Flag_NameColor.getMessage() + CMIChatColor.translate(translated));
        else if (flag != null || !flagData.contains(flagName) || !MiscInfoMeta.hasDisplayName())
            MiscInfoMeta.setDisplayName(lm.Gui_Flag_NameColor.getMessage() + CMIText.firstToUpperCase(flagName));

        List<String> lore = new ArrayList<String>();
        String variable = "";
        switch (state) {
        case FALSE:
            variable = lm.General_False.getMessage();
            break;
        case TRUE:
            variable = lm.General_True.getMessage();
            break;
        case NEITHER:
            variable = lm.General_Removed.getMessage();
            break;
        }
        lore.add(lm.General_FlagState.getMessage(variable));

        if (description.containsKey(flag)) {
            lore.addAll(description.get(flag));
        } else {
            String details = customLocale == null ? null : customLocale.getString("Description");
            if (details != null)
                lore.add(CMIChatColor.translate("&e" + details));
            else if (flagData.contains(flagName) && MiscInfoMeta.hasLore())
                lore.addAll(MiscInfoMeta.getLore());
        }
        lore.addAll(lm.Gui_Actions.getMessageList());
        MiscInfoMeta.setLore(lore);
        if (Version.isCurrentEqualOrHigher(Version.v1_20_R4))
            MiscInfoMeta.setAttributeModifiers(HashMultimap.<Attribute, AttributeModifier>create());
        miscInfo.setItemMeta(MiscInfoMeta);

        return miscInfo;
    }

    public List<CMIGuiButton> getButtons() {
        return buttons;
    }
}

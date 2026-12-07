package com.bekvon.bukkit.residence.commands;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import com.bekvon.bukkit.residence.LocaleManager;
import com.bekvon.bukkit.residence.Residence;
import com.bekvon.bukkit.residence.containers.CommandAnnotation;
import com.bekvon.bukkit.residence.containers.TargetInfo;
import com.bekvon.bukkit.residence.containers.cmd;
import com.bekvon.bukkit.residence.containers.lm;
import com.bekvon.bukkit.residence.crossserver.RemoteResidenceEntry;
import com.bekvon.bukkit.residence.gui.ResidenceListGui.FilterMode;
import com.bekvon.bukkit.residence.gui.ResidenceListGui.SortMode;
import com.bekvon.bukkit.residence.permissions.PermissionManager.ResPerm;

import com.bekvon.bukkit.residence.compat.CMIWorld;
import com.bekvon.bukkit.residence.compat.PageInfo;
import com.bekvon.bukkit.residence.compat.ConfigReader;
import com.bekvon.bukkit.residence.compat.RawMessage;

public class list implements cmd {

    @Override
    @CommandAnnotation(simple = true, priority = 300)
    public Boolean perform(Residence plugin, CommandSender sender, String[] args, boolean resadmin) {

        boolean forceText = false;
        boolean forceGui = false;
        boolean forceBatch = false;
        boolean sharedMode = false;
        boolean subzonesOnly = false;
        List<String> filteredArgs = new ArrayList<>();
        for (String arg : args) {
            if (arg.equalsIgnoreCase("text")) {
                forceText = true;
                continue;
            }
            if (arg.equalsIgnoreCase("gui")) {
                forceGui = true;
                continue;
            }
            if (arg.equalsIgnoreCase("batch")) {
                forceBatch = true;
                continue;
            }
            if (arg.equalsIgnoreCase("shared") || arg.equalsIgnoreCase("trusted") || arg.equalsIgnoreCase("friends")) {
                sharedMode = true;
                continue;
            }
            if (sharedMode && (arg.equalsIgnoreCase("subzones") || arg.equalsIgnoreCase("subzone"))) {
                subzonesOnly = true;
                continue;
            }
            filteredArgs.add(arg);
        }

        if (sharedMode) {
            if (!(sender instanceof Player)) {
                return false;
            }
            Player player = (Player) sender;
            boolean guiEnabled = plugin.getConfigManager().isResidenceGuiEnabled();
            if (!forceText && guiEnabled && (forceGui || plugin.getConfigManager().isResidenceGuiOpenOnListCommand())) {
                plugin.getResidenceListGui().openBrowserWithPrefs(player, FilterMode.SHARED, null, resadmin, 1);
                return true;
            }
            int sharedPage = 1;
            if (!filteredArgs.isEmpty()) {
                try {
                    sharedPage = Math.max(1, Integer.parseInt(filteredArgs.get(0)));
                } catch (NumberFormatException ignored) {
                }
            }
            listSharedResidencesText(plugin, player, sharedPage, subzonesOnly, resadmin);
            return true;
        }

        if (forceBatch && sender instanceof Player) {
            Player player = (Player) sender;
            if (!plugin.getConfigManager().isResidenceGuiEnabled()) {
                lm.Gui_Disabled.sendMessage(player);
                return true;
            }
            plugin.getResidenceListGui().openBatchBrowser(player, FilterMode.ALL, SortMode.DEFAULT, null, resadmin, 1);
            return true;
        }

        if (sender instanceof Player && !forceText) {
            Player player = (Player) sender;
            boolean guiEnabled = plugin.getConfigManager().isResidenceGuiEnabled();
            if (forceGui && !guiEnabled) {
                lm.Gui_Disabled.sendMessage(player);
                return true;
            }
            if (guiEnabled && (forceGui || plugin.getConfigManager().isResidenceGuiOpenOnListCommand())) {
                if (filteredArgs.isEmpty()) {
                    plugin.getResidenceListGui().openBrowserWithPrefs(player, FilterMode.MINE, null, resadmin, 1);
                    return true;
                }
                if (filteredArgs.size() == 1) {
                    String single = filteredArgs.get(0);
                    try {
                        int guiPage = Math.max(1, Integer.parseInt(single));
                        plugin.getResidenceListGui().openBrowserWithPrefs(player, FilterMode.MINE, null, resadmin, guiPage);
                        return true;
                    } catch (NumberFormatException ignored) {
                    }
                    TargetInfo targetInfo = new TargetInfo();
                    targetInfo.defaultIfNotValid(single);
                    if (targetInfo.isValid()) {
                        if (!targetInfo.isSame(sender) && !ResPerm.command_$1_others.hasPermission(sender, this.getClass().getSimpleName())) {
                            lm.General_NoCmdPermission.sendMessage(sender);
                            return true;
                        }
                        if (targetInfo.isArchivedHolderTarget()) {
                            plugin.getResidenceListGui().openBrowserForArchivedHolder(
                                    player, targetInfo.getTargetName(), resadmin, 1);
                        } else if (targetInfo.isSame(sender)) {
                            plugin.getResidenceListGui().openBrowserWithPrefs(player, FilterMode.MINE, null, resadmin, 1);
                        } else {
                            String resolvedName = targetInfo.getTargetName() != null ? targetInfo.getTargetName() : single;
                            plugin.getResidenceListGui().openBrowserForOwner(player, targetInfo.getUniqueId(),
                                    resolvedName, resadmin, 1);
                        }
                        return true;
                    }
                }
                if (forceGui) {
                    plugin.getResidenceListGui().openBrowserWithPrefs(player, FilterMode.MINE, null, resadmin, 1);
                    return true;
                }
            }
        }

        int page = 1;
        World world = null;

        TargetInfo info = new TargetInfo();

        for (String arg : filteredArgs) {

            if (!info.isValid()) {
                info.defaultIfNotValid(arg);
                if (info.isValid()) {
                    continue;
                }
            }

            try {
                page = Integer.parseInt(arg);
                if (page < 1)
                    page = 1;
                continue;
            } catch (Exception ex) {
            }

            if (world == null) {
                World tempW = CMIWorld.getWorld(arg);
                if (tempW != null && tempW.getName().equalsIgnoreCase(arg)) {
                    world = tempW;
                    continue;
                }
            }
        }

        info.defaultIfNotValid(sender);

        if (!info.isValid()) {
            lm.Invalid_Player.sendMessage(sender);
            return false;
        }

        if (!info.isSame(sender) && !ResPerm.command_$1_others.hasPermission(sender, this.getClass().getSimpleName())) {
            lm.General_NoCmdPermission.sendMessage(sender);
            return true;
        }

        if (info.isArchivedHolderTarget()) {
            plugin.getResidenceManager().listArchivedResidences(sender, info.getTargetName(), page, resadmin, world);
        } else {
            plugin.getResidenceManager().listResidences(sender, info.getUniqueId(), page, false, false, resadmin, world);
        }

        if (sender instanceof Player && info.isSame(sender)) {
            String cmdPrefix = resadmin ? "resadmin" : "res";
            RawMessage shortcut = new RawMessage();
            shortcut.addText(lm.Residence_ListSharedShortcut.getMessage())
                    .addCommand(cmdPrefix + " list shared text");
            if (plugin.getConfigManager().isResidenceGuiEnabled()) {
                shortcut.addText(" " + lm.Residence_SharedList_OpenGui.getMessage())
                        .addCommand("res gui shared");
            }
            shortcut.show(sender);
        }

        return true;
    }

    private static void listSharedResidencesText(Residence plugin, Player player, int page, boolean subzonesOnly, boolean resadmin) {
        String cmdPrefix = resadmin ? "resadmin" : "res";
        boolean crossEnabled = plugin.getCrossServerManager() != null && plugin.getCrossServerManager().isEnabled();

        if (subzonesOnly) {
            List<RemoteResidenceEntry> subzones = new ArrayList<>(plugin.getResidenceListGui().collectSharedSubzoneEntries(
                    player, SortMode.DEFAULT, null, null, resadmin));
            subzones.sort((a, b) -> Integer.compare(a.isLocal() ? 0 : 1, b.isLocal() ? 0 : 1));
            if (subzones.isEmpty()) {
                lm.Residence_SharedList_SubzonesEmpty.sendMessage(player);
            } else {
                PageInfo pi = new PageInfo(10, subzones.size(), page);
                lm.Residence_SharedList_SubzonesHeader.sendMessage(player, subzones.size(), pi.getCurrentPage(), Math.max(1, pi.getTotalPages()));
                for (RemoteResidenceEntry entry : subzones) {
                    if (pi.isContinue())
                        continue;
                    if (pi.isBreak())
                        break;
                    String srvLabel = crossEnabled
                            ? "&6[" + plugin.getCrossServerManager().getServerDisplayName(entry.getServerName()) + "&6] "
                            : "";
                    String tpCmd = cmdPrefix + " tp " + (entry.isLocal() ? entry.getResName() : entry.getQualifiedName());
                    RawMessage rm = new RawMessage();
                    rm.addText(lm.Residence_SharedList_Line.getMessage(
                            entry.getDisplayName(),
                            entry.getOwnerName(),
                            srvLabel + entry.getWorldName()))
                            .addCommand(tpCmd);
                    rm.show(player);
                }
                pi.autoPagination(player, cmdPrefix + " list shared subzones text");
            }
            RawMessage back = new RawMessage();
            back.addText(lm.Residence_SharedList_BackMainBtn.getMessage()).addCommand(cmdPrefix + " list shared text");
            if (plugin.getConfigManager().isResidenceGuiEnabled()) {
                back.addText(" " + lm.Residence_SharedList_OpenGui.getMessage()).addCommand("res gui shared");
            }
            back.show(player);
            return;
        }

        List<RemoteResidenceEntry> shared = new ArrayList<>(plugin.getResidenceListGui().collectFilteredEntries(
                player, FilterMode.SHARED, SortMode.DEFAULT, null, null, false, false, null, resadmin));
        shared.sort((a, b) -> Integer.compare(a.isLocal() ? 0 : 1, b.isLocal() ? 0 : 1));
        List<RemoteResidenceEntry> subzones = plugin.getResidenceListGui().collectSharedSubzoneEntries(
                player, SortMode.DEFAULT, null, null, resadmin);

        if (shared.isEmpty() && subzones.isEmpty()) {
            lm.Residence_SharedList_Empty.sendMessage(player);
            return;
        }

        if (!subzones.isEmpty()) {
            RawMessage subBtn = new RawMessage();
            subBtn.addText(lm.Residence_SharedList_SubzonesBtn.getMessage(subzones.size()))
                    .addCommand(cmdPrefix + " list shared subzones text");
            subBtn.show(player);
        }

        if (!shared.isEmpty()) {
            PageInfo pi = new PageInfo(10, shared.size(), page);
            lm.Residence_SharedList_Header.sendMessage(player, shared.size(), pi.getCurrentPage(), Math.max(1, pi.getTotalPages()));
            for (RemoteResidenceEntry entry : shared) {
                if (pi.isContinue())
                    continue;
                if (pi.isBreak())
                    break;
                String srvLabel = crossEnabled
                        ? "&6[" + plugin.getCrossServerManager().getServerDisplayName(entry.getServerName()) + "&6] "
                        : "";
                String tpCmd = cmdPrefix + " tp " + (entry.isLocal() ? entry.getResName() : entry.getQualifiedName());
                RawMessage rm = new RawMessage();
                rm.addText(lm.Residence_SharedList_Line.getMessage(
                        entry.getDisplayName(),
                        entry.getOwnerName(),
                        srvLabel + entry.getWorldName()))
                        .addCommand(tpCmd);
                rm.show(player);
            }
            pi.autoPagination(player, cmdPrefix + " list shared text");
        }

        if (plugin.getConfigManager().isResidenceGuiEnabled()) {
            RawMessage openGui = new RawMessage();
            openGui.addText(lm.Residence_SharedList_OpenGui.getMessage()).addCommand("res gui shared");
            openGui.show(player);
        }
    }

    @Override
    public void getLocale() {
        ConfigReader c = Residence.getInstance().getLocaleManager().getLocaleConfig();
        c.get("Description", "List Residences");
        c.get("Info", Arrays.asList("&eUsage: &6/res list [text|gui|batch|shared] <player> <page> <worldName>",
                "Opens the Residence GUI (or uses classic chat text with 'text').",
                "Use 'shared' to view residences where friends granted you access (including hidden ones).",
                "Admins can use 'batch' (or right-click Refresh in GUI) to batch-edit /res set flags."));
        LocaleManager.addTabCompleteMain(this, "text%%gui%%batch%%shared%%[playername]", "[worldname]");
    }
}

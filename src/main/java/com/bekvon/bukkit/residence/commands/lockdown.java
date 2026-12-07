package com.bekvon.bukkit.residence.commands;

import java.util.Arrays;
import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import com.bekvon.bukkit.residence.LocaleManager;
import com.bekvon.bukkit.residence.Residence;
import com.bekvon.bukkit.residence.compat.CMIChatColor;
import com.bekvon.bukkit.residence.compat.ConfigReader;
import com.bekvon.bukkit.residence.containers.CommandAnnotation;
import com.bekvon.bukkit.residence.containers.cmd;
import com.bekvon.bukkit.residence.containers.lm;
import com.bekvon.bukkit.residence.protection.ClaimedResidence;
import com.bekvon.bukkit.residence.protection.ResidenceLockdownManager.LockdownRecord;

public class lockdown implements cmd {

    @Override
    @CommandAnnotation(simple = false, priority = 985)
    public Boolean perform(Residence plugin, CommandSender sender, String[] args, boolean resadmin) {
        boolean isAdmin = resadmin || plugin.getPermissionManager().isResidenceAdmin(sender);

        if (args.length > 0 && "list".equalsIgnoreCase(args[0])) {
            if (!isAdmin) {
                lm.General_AdminOnly.sendMessage(sender);
                return true;
            }
            if (sender instanceof Player) {
                plugin.getAdminToolsGui().openLockdownListGui((Player) sender, 1);
                return true;
            }
            List<LockdownRecord> list = plugin.getLockdownManager().getLockedResidences();
            sender.sendMessage(CMIChatColor.translate("&c[緊急鎖定清單] 共 " + list.size() + " 筆："));
            for (LockdownRecord rec : list) {
                sender.sendMessage(CMIChatColor.translate("&c- &6" + rec.getResName() + " &7(" + rec.getLockedBy() + ": " + rec.getReason() + ")"));
            }
            return true;
        }

        ClaimedResidence res = null;
        int reasonStartIdx = 0;
        if (args.length > 0) {
            ClaimedResidence candidate = plugin.getResidenceManager().getByName(args[0]);
            if (candidate != null) {
                res = candidate;
                reasonStartIdx = 1;
            }
        }
        if (res == null && sender instanceof Player) {
            res = plugin.getResidenceManager().getByLoc(((Player) sender).getLocation());
        }
        if (res == null) {
            lm.Invalid_Residence.sendMessage(sender);
            return true;
        }
        if (!isAdmin && (!(sender instanceof Player) || !res.isOwner((Player) sender))) {
            lm.General_NoPermission.sendMessage(sender);
            return true;
        }

        if (plugin.getLockdownManager().isLocked(res.getName())) {
            plugin.getLockdownManager().unlock(res, sender);
            sender.sendMessage(CMIChatColor.translate("&a[鎖定管理] 已解除領地 &6" + res.getName() + " &a的鎖定並還原原有旗標。"));
        } else {
            String reason = reasonStartIdx < args.length
                    ? String.join(" ", Arrays.copyOfRange(args, reasonStartIdx, args.length))
                    : "緊急鎖定";
            plugin.getLockdownManager().lock(res, sender, reason, true);
            sender.sendMessage(CMIChatColor.translate("&c[鎖定管理] 已鎖定領地 &6" + res.getName() + " &7(" + reason + ")"));
        }
        return true;
    }

    @Override
    public void getLocale() {
        ConfigReader c = Residence.getInstance().getLocaleManager().getLocaleConfig();
        c.get("Description", "緊急鎖定／解鎖領地（保留並可還原原旗標）");
        c.get("Info", Arrays.asList("&e用法：&6/res lockdown [領地名|list] [原因]"));
        LocaleManager.addTabCompleteMain(this, "[residence]%%list");
    }
}

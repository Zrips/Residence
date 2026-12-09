package com.bekvon.bukkit.residence.commands;

import java.util.Arrays;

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

public class flagundo implements cmd {

    @Override
    @CommandAnnotation(simple = true, priority = 380)
    public Boolean perform(Residence plugin, CommandSender sender, String[] args, boolean resadmin) {
        ClaimedResidence res = null;
        if (args.length > 0) {
            res = plugin.getResidenceManager().getByName(args[0]);
            if (res == null) {
                lm.Invalid_Residence.sendMessage(sender);
                return true;
            }
        } else if (sender instanceof Player) {
            res = plugin.getResidenceManager().getByLoc(((Player) sender).getLocation());
        }
        if (res == null) {
            lm.Invalid_Residence.sendMessage(sender);
            return true;
        }
        if (sender instanceof Player && !resadmin && !res.getPermissions().hasResidencePermission((Player) sender, false)) {
            lm.General_NoPermission.sendMessage(sender);
            return true;
        }
        if (plugin.getFlagSnapshotManager().undoLastChange(res, sender, resadmin)) {
            int left = plugin.getFlagSnapshotManager().getSnapshotCount(res.getName());
            sender.sendMessage(CMIChatColor.translate("&a[旗標復原] 已將領地 &6" + res.getName() + " &a還原至上一次旗標設定（剩餘可復原紀錄：" + left + " 筆）。"));
        } else {
            sender.sendMessage(CMIChatColor.translate("&e[旗標復原] 領地 &6" + res.getName() + " &e目前沒有可復原的旗標變更紀錄。"));
        }
        return true;
    }

    @Override
    public void getLocale() {
        ConfigReader c = Residence.getInstance().getLocaleManager().getLocaleConfig();
        c.get("Description", "將領地區域旗標還原至上一次修改前狀態");
        c.get("Info", Arrays.asList("&e用法：&6/res flagundo [領地名]"));
        LocaleManager.addTabCompleteMain(this, "[residence]");
    }
}

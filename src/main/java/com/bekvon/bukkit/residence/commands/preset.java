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

public class preset implements cmd {

    @Override
    @CommandAnnotation(simple = true, priority = 350)
    public Boolean perform(Residence plugin, CommandSender sender, String[] args, boolean resadmin) {
        if (!(sender instanceof Player))
            return false;
        Player player = (Player) sender;

        String presetKey = null;
        ClaimedResidence res = null;
        String unresolvedArg = null;
        for (String arg : args) {
            if (presetKey == null && isKnownPreset(arg)) {
                presetKey = arg.toLowerCase();
            } else if (res == null && unresolvedArg == null) {
                ClaimedResidence found = plugin.getResidenceManager().getByName(arg);
                if (found != null) {
                    res = found;
                } else {
                    unresolvedArg = arg;
                }
            }
        }
        if (unresolvedArg != null) {
            if (presetKey == null && args.length == 1) {
                player.sendMessage(CMIChatColor.translate("&c未知模板或領地：&e" + unresolvedArg + " &7(可用模板: public, private, shop, farm, guild, arena, museum, reset)"));
            } else {
                lm.Invalid_Residence.sendMessage(player);
            }
            return true;
        }
        if (res == null) {
            res = plugin.getResidenceManager().getByLoc(player.getLocation());
        }
        if (res == null) {
            lm.Invalid_Residence.sendMessage(player);
            return true;
        }
        if (!resadmin && !res.getPermissions().hasResidencePermission(player, false)) {
            lm.General_NoPermission.sendMessage(player);
            return true;
        }

        if (presetKey == null) {
            plugin.getFlagUtilManager().openResidencePresetGui(player, res, resadmin, null);
            return true;
        }

        plugin.getFlagUtilManager().applyResidencePreset(player, res, presetKey, resadmin);
        return true;
    }

    private static boolean isKnownPreset(String key) {
        if (key == null)
            return false;
        switch (key.toLowerCase()) {
        case "public":
        case "private":
        case "shop":
        case "farm":
        case "guild":
        case "arena":
        case "museum":
        case "reset":
            return true;
        default:
            return false;
        }
    }

    @Override
    public void getLocale() {
        ConfigReader c = Residence.getInstance().getLocaleManager().getLocaleConfig();
        c.get("Description", "一鍵套用領地場景權限模板");
        c.get("Info", Arrays.asList("&e用法：&6/res preset [public|private|shop|farm|guild|arena|museum|reset] [領地名]"));
        LocaleManager.addTabCompleteMain(this, "public%%private%%shop%%farm%%guild%%arena%%museum%%reset", "[residence]");
    }
}

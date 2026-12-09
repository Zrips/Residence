package com.bekvon.bukkit.residence.commands;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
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
import com.bekvon.bukkit.residence.protection.ResidenceDiagnostics;
import com.bekvon.bukkit.residence.protection.ResidenceDiagnostics.DiagnosticItem;
import com.bekvon.bukkit.residence.protection.ResidenceDiagnostics.PlayerPermCheck;

public class diagnose implements cmd {

    @Override
    @CommandAnnotation(simple = true, priority = 330)
    public Boolean perform(Residence plugin, CommandSender sender, String[] args, boolean resadmin) {
        ClaimedResidence res = null;
        UUID targetUuid = null;
        String targetName = null;
        boolean textOnly = !(sender instanceof Player);
        boolean fixAll = false;
        boolean explicitUnresolvedRes = false;

        for (String arg : args) {
            if ("text".equalsIgnoreCase(arg)) {
                textOnly = true;
            } else if ("gui".equalsIgnoreCase(arg) && sender instanceof Player) {
                textOnly = false;
            } else if ("fix".equalsIgnoreCase(arg)) {
                fixAll = true;
            } else if (res == null) {
                ClaimedResidence candidate = plugin.getResidenceManager().getByName(arg);
                if (candidate != null) {
                    res = candidate;
                    continue;
                }
                OfflinePlayer op = Bukkit.getPlayerExact(arg);
                if (op != null && targetUuid == null) {
                    targetUuid = op.getUniqueId();
                    targetName = op.getName();
                } else {
                    explicitUnresolvedRes = true;
                }
            } else {
                OfflinePlayer op = Bukkit.getPlayerExact(arg);
                if (op != null) {
                    targetUuid = op.getUniqueId();
                    targetName = op.getName();
                }
            }
        }

        if (explicitUnresolvedRes) {
            lm.Invalid_Residence.sendMessage(sender);
            return true;
        }
        if (res == null && sender instanceof Player) {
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

        if (fixAll) {
            Player actor = sender instanceof Player ? (Player) sender : null;
            int fixed = ResidenceDiagnostics.applyAllSafeFixes(res, actor, resadmin);
            sender.sendMessage(CMIChatColor.translate("&a[診斷儀] 已對 &6" + res.getName() + " &a套用 &e" + fixed + " &a項安全修復。"));
            return true;
        }

        if (!textOnly && sender instanceof Player) {
            plugin.getToolkitGui().openDiagnoseGui((Player) sender, res, targetUuid, resadmin, null);
            return true;
        }

        List<DiagnosticItem> items = ResidenceDiagnostics.analyze(res);
        sender.sendMessage(CMIChatColor.translate("&e[領地診斷報告] &6" + res.getName()));
        for (DiagnosticItem d : items) {
            sender.sendMessage(CMIChatColor.translate(
                    d.getSeverity().getColor() + "[" + d.getSeverity().getLabel() + "] &f" + d.getTitle() + " &8- &7" + d.getDetail()));
        }
        if (targetUuid != null) {
            StringBuilder sb = new StringBuilder("&b[玩家模擬: ").append(targetName).append("] ");
            for (PlayerPermCheck chk : ResidenceDiagnostics.analyzePlayer(res, targetUuid)) {
                sb.append(chk.isAllowed() ? "&a✔" : "&c✖").append(chk.getFlag()).append(" ");
            }
            sender.sendMessage(CMIChatColor.translate(sb.toString()));
        }
        return true;
    }

    @Override
    public void getLocale() {
        ConfigReader c = Residence.getInstance().getLocaleManager().getLocaleConfig();
        c.get("Description", "領地權限安全體檢與一鍵修復");
        c.get("Info", Arrays.asList("&e用法：&6/res diagnose [領地名|text|gui|fix] [玩家名]"));
        LocaleManager.addTabCompleteMain(this, "[residence]%%text%%gui%%fix", "[playername]%%text%%gui%%fix");
    }
}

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
import com.bekvon.bukkit.residence.protection.FlagSnapshotManager;
import com.bekvon.bukkit.residence.protection.FlagSnapshotManager.FlagDiffEntry;

public class flagdiff implements cmd {

    @Override
    @CommandAnnotation(simple = true, priority = 385)
    public Boolean perform(Residence plugin, CommandSender sender, String[] args, boolean resadmin) {
        if (args.length < 2)
            return false;
        ClaimedResidence a = plugin.getResidenceManager().getByName(args[0]);
        ClaimedResidence b = plugin.getResidenceManager().getByName(args[1]);
        if (a == null || b == null) {
            lm.Invalid_Residence.sendMessage(sender);
            return true;
        }
        if (sender instanceof Player && !resadmin) {
            Player p = (Player) sender;
            boolean hideA = a.getPermissions().has(com.bekvon.bukkit.residence.containers.Flags.hidden,
                    com.bekvon.bukkit.residence.protection.FlagPermissions.FlagCombo.OnlyTrue) && !a.isOwner(p);
            boolean hideB = b.getPermissions().has(com.bekvon.bukkit.residence.containers.Flags.hidden,
                    com.bekvon.bukkit.residence.protection.FlagPermissions.FlagCombo.OnlyTrue) && !b.isOwner(p);
            if (hideA || hideB) {
                lm.General_NoPermission.sendMessage(sender);
                return true;
            }
        }
        boolean textOnly = !(sender instanceof Player) || (args.length >= 3 && "text".equalsIgnoreCase(args[2]));
        if (!textOnly && sender instanceof Player) {
            plugin.getAdminToolsGui().openFlagDiffGui((Player) sender, a, b, 1);
            return true;
        }

        List<FlagDiffEntry> diffs = FlagSnapshotManager.computeDiff(a, b);
        sender.sendMessage(CMIChatColor.translate("&b[旗標比對] &6" + a.getName() + " &7vs &e" + b.getName() + " &7(差異 " + diffs.size() + " 項)"));
        for (FlagDiffEntry d : diffs) {
            sender.sendMessage(CMIChatColor.translate("&e- " + d.getFlagName() + "&7: A=" + d.getValueA() + ", B=" + d.getValueB()));
        }
        return true;
    }

    @Override
    public void getLocale() {
        ConfigReader c = Residence.getInstance().getLocaleManager().getLocaleConfig();
        c.get("Description", "比對兩塊領地的區域旗標差異並支援一鍵同步");
        c.get("Info", Arrays.asList("&e用法：&6/res flagdiff <領地A> <領地B> [gui|text]"));
        LocaleManager.addTabCompleteMain(this, "[residence]", "[residence]", "gui%%text");
    }
}

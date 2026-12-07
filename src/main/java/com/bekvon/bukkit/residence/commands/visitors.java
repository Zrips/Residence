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
import com.bekvon.bukkit.residence.gui.ResidenceToolkitGui;
import com.bekvon.bukkit.residence.protection.ClaimedResidence;

public class visitors implements cmd {

    @Override
    @CommandAnnotation(simple = true, priority = 360)
    public Boolean perform(Residence plugin, CommandSender sender, String[] args, boolean resadmin) {
        ClaimedResidence res = null;
        boolean textOnly = !(sender instanceof Player);
        for (String arg : args) {
            if ("text".equalsIgnoreCase(arg)) {
                textOnly = true;
            } else if ("gui".equalsIgnoreCase(arg) && sender instanceof Player) {
                textOnly = false;
            } else if (res == null) {
                res = plugin.getResidenceManager().getByName(arg);
            }
        }
        if (res == null && sender instanceof Player) {
            res = plugin.getResidenceManager().getByLoc(((Player) sender).getLocation());
        }
        if (res == null) {
            lm.Invalid_Residence.sendMessage(sender);
            return true;
        }
        if (sender instanceof Player && !resadmin && !res.isOwner((Player) sender)) {
            lm.Residence_NotOwner.sendMessage(sender);
            return true;
        }

        if (!textOnly && sender instanceof Player) {
            plugin.getToolkitGui().openVisitorsGui((Player) sender, res, resadmin, 1, null);
            return true;
        }

        List<Player> inside = ResidenceToolkitGui.getPlayersInsideResidence(res);
        sender.sendMessage(CMIChatColor.translate("&b[領地訪客] &6" + res.getName() + " &7目前在內人數：&a" + inside.size()));
        for (Player p : inside) {
            sender.sendMessage(CMIChatColor.translate("&e- &f" + p.getName()
                    + (res.isOwner(p) ? " &6(領主)" : "")));
        }
        return true;
    }

    @Override
    public void getLocale() {
        ConfigReader c = Residence.getInstance().getLocaleManager().getLocaleConfig();
        c.get("Description", "查看與管理領地即時在線訪客");
        c.get("Info", Arrays.asList("&e用法：&6/res visitors [領地名|text|gui]"));
        LocaleManager.addTabCompleteMain(this, "[residence]%%text%%gui", "text%%gui");
    }
}

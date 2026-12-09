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
import com.bekvon.bukkit.residence.protection.ClaimedResidence;
import com.bekvon.bukkit.residence.protection.ResidenceManager.NearbyResidence;

public class nearby implements cmd {

    @Override
    @CommandAnnotation(simple = true, priority = 320)
    public Boolean perform(Residence plugin, CommandSender sender, String[] args, boolean resadmin) {
        if (!(sender instanceof Player))
            return false;
        Player player = (Player) sender;

        int radius = 64;
        boolean textOnly = false;
        for (String arg : args) {
            if ("text".equalsIgnoreCase(arg)) {
                textOnly = true;
            } else if ("gui".equalsIgnoreCase(arg)) {
                textOnly = false;
            } else {
                try {
                    radius = Math.max(8, Math.min(512, Integer.parseInt(arg)));
                } catch (NumberFormatException ignored) {
                }
            }
        }

        if (!textOnly) {
            plugin.getToolkitGui().openNearbyGui(player, radius, resadmin, 1);
            return true;
        }

        List<NearbyResidence> list = plugin.getResidenceManager().getNearbyResidences(player.getLocation(), radius, resadmin);
        player.sendMessage(CMIChatColor.translate("&9[附近領地雷達] &7半徑 &e" + radius + "m &7共找到 &a" + list.size() + " &7個領地："));
        if (list.isEmpty()) {
            player.sendMessage(CMIChatColor.translate("&7（無符合條件的領地）"));
            return true;
        }
        int shown = 0;
        for (NearbyResidence nr : list) {
            if (shown >= 15)
                break;
            ClaimedResidence res = nr.getResidence();
            player.sendMessage(CMIChatColor.translate(String.format(
                    "&e- &6%s &8| &b%s %s &e%dm &8| &7領主: &f%s",
                    res.getName(), nr.getDirectionArrow(), nr.getDirectionName(),
                    Math.round(nr.getDistance()), res.getOwner())));
            shown++;
        }
        return true;
    }

    @Override
    public void getLocale() {
        ConfigReader c = Residence.getInstance().getLocaleManager().getLocaleConfig();
        c.get("Description", "附近領地雷達（GUI 或文字清單）");
        c.get("Info", Arrays.asList("&e用法：&6/res nearby [半徑|text|gui]"));
        LocaleManager.addTabCompleteMain(this, "32%%64%%128%%256%%text%%gui", "text%%gui");
    }
}

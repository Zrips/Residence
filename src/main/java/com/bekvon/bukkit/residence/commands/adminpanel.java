package com.bekvon.bukkit.residence.commands;

import java.util.Arrays;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import com.bekvon.bukkit.residence.LocaleManager;
import com.bekvon.bukkit.residence.Residence;
import com.bekvon.bukkit.residence.compat.ConfigReader;
import com.bekvon.bukkit.residence.containers.CommandAnnotation;
import com.bekvon.bukkit.residence.containers.cmd;
import com.bekvon.bukkit.residence.containers.lm;

public class adminpanel implements cmd {

    @Override
    @CommandAnnotation(simple = false, priority = 980)
    public Boolean perform(Residence plugin, CommandSender sender, String[] args, boolean resadmin) {
        if (!(sender instanceof Player))
            return false;
        Player player = (Player) sender;
        if (!resadmin && !plugin.getPermissionManager().isResidenceAdmin(player)) {
            lm.General_AdminOnly.sendMessage(player);
            return true;
        }
        plugin.getAdminToolsGui().openAdminPanelGui(player);
        return true;
    }

    @Override
    public void getLocale() {
        ConfigReader c = Residence.getInstance().getLocaleManager().getLocaleConfig();
        c.get("Description", "開啟管理員綜合管理總台 GUI");
        c.get("Info", Arrays.asList("&e用法：&6/res adminpanel"));
        LocaleManager.addTabCompleteMain(this);
    }
}

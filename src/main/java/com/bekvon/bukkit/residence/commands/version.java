package com.bekvon.bukkit.residence.commands;

import java.util.Arrays;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;

import com.bekvon.bukkit.residence.LocaleManager;
import com.bekvon.bukkit.residence.Residence;
import com.bekvon.bukkit.residence.containers.CommandAnnotation;
import com.bekvon.bukkit.residence.containers.cmd;

import com.bekvon.bukkit.residence.compat.CMIText;
import com.bekvon.bukkit.residence.compat.ConfigReader;
import com.bekvon.bukkit.residence.compat.LC;
import com.bekvon.bukkit.residence.compat.CMIMessages;
import com.bekvon.bukkit.residence.compat.Version;

public class version implements cmd {

    @Override
    @CommandAnnotation(simple = false, priority = 5900)
    public Boolean perform(Residence plugin, CommandSender sender, String[] args, boolean resadmin) {

        final String version = plugin.getDescription().getVersion();
        String build = null;

        String[] split = Bukkit.getVersion().split("-");
        final String serverType = split.length > 1 ? split[1] : split[0];

        try {
            if (serverType.equalsIgnoreCase("Paper") || serverType.equalsIgnoreCase("purpur") || Version.isPaperBranch()) {
                if (Version.isCurrentEqualOrHigher(Version.v1_20_R4))
                    build = Bukkit.getVersion().split("-")[1].split(" ")[0];
                else
                    build = Bukkit.getVersion().split("-")[2].split(" ")[0];
            } else if (Version.isSpigot())
                build = Bukkit.getVersion().split("-", 2)[0];
            Integer.parseInt(build);
        } catch (Throwable e) {
            build = null;
        }

        final String buildVersion = build == null ? "" : "(" + build + ")";
        String javaVersion = System.getProperty("java.version");

        LC.info_Spliter.sendMessage(sender);

        CMIMessages.sendMessage(sender, "&fResidence version: &7" + version);
        CMIMessages.sendMessage(sender, "&fCMILib mode: &7Standalone (Built-in Compat)");
        if (build != null)
            CMIMessages.sendMessage(sender, "&fServer version: &7" + CMIText.firstToUpperCase(Version.getPlatform().toString()) + buildVersion);
        CMIMessages.sendMessage(sender, "&fJava version: &7" + javaVersion);

        LC.info_Spliter.sendMessage(sender);
        return true;
    }

    @Override
    public void getLocale() {
        ConfigReader c = Residence.getInstance().getLocaleManager().getLocaleConfig();
        c.get("Description", "how residence version");
        c.get("Info", Arrays.asList("&eUsage: &6/res version"));
        LocaleManager.addTabCompleteMain(this);
    }
}

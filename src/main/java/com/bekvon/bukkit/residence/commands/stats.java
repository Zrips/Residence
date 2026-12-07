package com.bekvon.bukkit.residence.commands;

import java.util.Arrays;
import java.util.Map;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import com.bekvon.bukkit.residence.LocaleManager;
import com.bekvon.bukkit.residence.Residence;
import com.bekvon.bukkit.residence.compat.CMIChatColor;
import com.bekvon.bukkit.residence.compat.ConfigReader;
import com.bekvon.bukkit.residence.containers.CommandAnnotation;
import com.bekvon.bukkit.residence.containers.cmd;
import com.bekvon.bukkit.residence.protection.ClaimedResidence;

public class stats implements cmd {

    @Override
    @CommandAnnotation(simple = true, priority = 370)
    public Boolean perform(Residence plugin, CommandSender sender, String[] args, boolean resadmin) {
        boolean textOnly = !(sender instanceof Player);
        if (args.length > 0 && "text".equalsIgnoreCase(args[0])) {
            textOnly = true;
        } else if (args.length > 0 && "gui".equalsIgnoreCase(args[0]) && sender instanceof Player) {
            textOnly = false;
        }

        if (!textOnly && sender instanceof Player) {
            plugin.getToolkitGui().openStatsGui((Player) sender, resadmin);
            return true;
        }

        Map<String, ClaimedResidence> all = plugin.getResidenceManager().getResidences();
        int subzones = 0;
        long totalBlocks = 0L;
        for (ClaimedResidence res : all.values()) {
            subzones += res.getSubzonesMap().size();
            totalBlocks += res.getTotalSize();
        }
        sender.sendMessage(CMIChatColor.translate("&6[Residence 全服統計] &7主領地: &a" + all.size()
                + " &7| 子領地: &b" + subzones
                + " &7| 受保護方塊: &e" + totalBlocks
                + " &7| FastChunkGrid 區塊: &d" + plugin.getResidenceManager().getTotalIndexedChunks()
                + " &7| 模式: &aStandalone (無 CMILib)"));
        return true;
    }

    @Override
    public void getLocale() {
        ConfigReader c = Residence.getInstance().getLocaleManager().getLocaleConfig();
        c.get("Description", "查看全服領地與空間索引統計儀表板");
        c.get("Info", Arrays.asList("&e用法：&6/res stats [gui|text]"));
        LocaleManager.addTabCompleteMain(this, "gui%%text");
    }
}

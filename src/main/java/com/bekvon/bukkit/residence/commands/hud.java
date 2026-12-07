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
import com.bekvon.bukkit.residence.utils.ResidenceHudManager.HudMode;

public class hud implements cmd {

    @Override
    @CommandAnnotation(simple = true, priority = 340)
    public Boolean perform(Residence plugin, CommandSender sender, String[] args, boolean resadmin) {
        if (!(sender instanceof Player))
            return false;
        Player player = (Player) sender;
        HudMode next;
        if (args.length == 0) {
            next = plugin.getHudManager().cycleMode(player);
        } else {
            switch (args[0].toLowerCase()) {
            case "actionbar":
            case "bar":
                next = HudMode.ACTIONBAR;
                break;
            case "bossbar":
            case "boss":
                next = HudMode.BOSSBAR;
                break;
            case "off":
            case "close":
            case "disable":
                next = HudMode.OFF;
                break;
            default:
                return false;
            }
            plugin.getHudManager().setMode(player, next);
        }
        player.sendMessage(CMIChatColor.translate("&a[領地 HUD] 已切換為：&e" + next.getDisplayName()));
        return true;
    }

    @Override
    public void getLocale() {
        ConfigReader c = Residence.getInstance().getLocaleManager().getLocaleConfig();
        c.get("Description", "切換即時領地 HUD 狀態列");
        c.get("Info", Arrays.asList("&e用法：&6/res hud [actionbar|bossbar|off]"));
        LocaleManager.addTabCompleteMain(this, "actionbar%%bossbar%%off");
    }
}

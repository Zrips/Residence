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
import com.bekvon.bukkit.residence.discord.ResidenceDiscordManager;
import com.bekvon.bukkit.residence.discord.ResidenceDiscordManager.EventType;

public class discord implements cmd {

    @Override
    @CommandAnnotation(simple = false, priority = 970)
    public Boolean perform(Residence plugin, CommandSender sender, String[] args, boolean resadmin) {
        if (!resadmin && !plugin.getPermissionManager().isResidenceAdmin(sender)) {
            lm.General_AdminOnly.sendMessage(sender);
            return true;
        }
        ResidenceDiscordManager dm = plugin.getDiscordManager();
        if (args.length == 0) {
            if (sender instanceof Player) {
                plugin.getAdminToolsGui().openDiscordConsoleGui((Player) sender);
                return true;
            }
            printStatus(plugin, sender, dm);
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
        case "gui":
            if (sender instanceof Player) {
                plugin.getAdminToolsGui().openDiscordConsoleGui((Player) sender);
                return true;
            }
            printStatus(plugin, sender, dm);
            return true;
        case "status":
            printStatus(plugin, sender, dm);
            return true;
        case "test":
            String channel = args.length >= 2 ? args[1] : null;
            sender.sendMessage(CMIChatColor.translate("&d[Discord] " + dm.sendTestMessage(sender, channel)));
            return true;
        case "toggle":
            if (args.length < 2) {
                dm.setEnabled(!dm.isEnabled());
                sender.sendMessage(CMIChatColor.translate("&d[Discord] 總開關已切換為：" + (dm.isEnabled() ? "&a啟用" : "&c停用")));
                return true;
            }
            if ("dm".equalsIgnoreCase(args[1])) {
                dm.setDmEnabled(!dm.isDmEnabled());
                sender.sendMessage(CMIChatColor.translate("&d[Discord] 玩家私訊 (DM) 已切換為：" + (dm.isDmEnabled() ? "&a啟用" : "&c停用")));
                return true;
            }
            EventType et = EventType.fromKey(args[1]);
            if (et == null) {
                sender.sendMessage(CMIChatColor.translate("&c未知事件類型，可用：create, delete, ownerchange, raid, lagalert, adminaction, dm"));
                return true;
            }
            boolean next = dm.toggleEvent(et);
            sender.sendMessage(CMIChatColor.translate("&d[Discord] 事件 &e" + et.getDisplayName() + " &d已切換為：" + (next ? "&a啟用" : "&c停用")));
            return true;
        default:
            return false;
        }
    }

    private static void printStatus(Residence plugin, CommandSender sender, ResidenceDiscordManager dm) {
        sender.sendMessage(CMIChatColor.translate("&5[Residence DiscordSRV 狀態] &7安裝: "
                + (dm.isDiscordSrvInstalled() ? "&a是" : "&c否")
                + " &7| 總開關: " + (dm.isEnabled() ? "&a開" : "&c關")
                + " &7| 頻道: &e#" + plugin.getConfigManager().getDiscordChannel()
                + " &7/ &e#" + plugin.getConfigManager().getDiscordAdminChannel()
                + " &7| 成功/失敗: &a" + dm.getSentCount() + "&7/&c" + dm.getFailedCount()));
    }

    @Override
    public void getLocale() {
        ConfigReader c = Residence.getInstance().getLocaleManager().getLocaleConfig();
        c.get("Description", "管理員 DiscordSRV 連動控制台與測試工具");
        c.get("Info", Arrays.asList("&e用法：&6/res discord [gui|status|test|toggle] [事件]"));
        LocaleManager.addTabCompleteMain(this, "gui%%status%%test%%toggle", "create%%delete%%ownerchange%%raid%%lagalert%%adminaction%%dm");
    }
}

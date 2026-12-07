package com.bekvon.bukkit.residence.commands;

import java.text.DecimalFormat;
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
import com.bekvon.bukkit.residence.utils.ResidenceLagScanner;
import com.bekvon.bukkit.residence.utils.ResidenceLagScanner.ResidenceHeatEntry;

public class lagcheck implements cmd {

    private static final DecimalFormat DEC2 = new DecimalFormat("0.00");

    @Override
    @CommandAnnotation(simple = false, priority = 975)
    public Boolean perform(Residence plugin, CommandSender sender, String[] args, boolean resadmin) {
        if (!resadmin && !plugin.getPermissionManager().isResidenceAdmin(sender)) {
            lm.General_AdminOnly.sendMessage(sender);
            return true;
        }

        boolean textOnly = !(sender instanceof Player);
        boolean pushAlert = false;
        String worldFilter = null;

        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if ("text".equalsIgnoreCase(arg)) {
                textOnly = true;
            } else if ("gui".equalsIgnoreCase(arg) && sender instanceof Player) {
                textOnly = false;
            } else if ("alert".equalsIgnoreCase(arg)) {
                pushAlert = true;
                textOnly = true;
            } else if ("world".equalsIgnoreCase(arg) && i + 1 < args.length) {
                worldFilter = args[++i];
            }
        }

        if (!textOnly && sender instanceof Player) {
            plugin.getAdminToolsGui().openLagCheckAsync((Player) sender, worldFilter);
            return true;
        }

        final boolean sendAlert = pushAlert;
        ResidenceLagScanner.scanLoadedChunksAsync(plugin, worldFilter).thenAccept(report -> {
            Runnable sendReport = () -> {
                sender.sendMessage(CMIChatColor.translate("&c[LagCheck] &7TPS(1m): &a" + DEC2.format(report.getTps1m())
                        + " &7| MSPT: &e" + DEC2.format(report.getMspt()) + "ms"
                        + " &7| 區塊: &f" + report.getLoadedChunks()
                        + " &7| 耗時: &b" + report.getScanDurationMs() + "ms"));
                int limit = Math.min(10, report.getEntries().size());
                for (int i = 0; i < limit; i++) {
                    ResidenceHeatEntry e = report.getEntries().get(i);
                    sender.sendMessage(CMIChatColor.translate(String.format(
                            "&7#%d %s%s &8| &7Score: %s%d &8| &e漏斗 %d &7箱 %d &b村民 %d &7礦車 %d &c掉落物 %d",
                            i + 1, e.getSeverity().getColor(), e.getResName(),
                            e.getSeverity().getColor(), e.getHeatScore(),
                            e.getHoppers(), e.getContainers(), e.getVillagers(), e.getMinecarts(), e.getDroppedItems())));
                }
                if (report.getEntries().isEmpty()) {
                    sender.sendMessage(CMIChatColor.translate("&a目前已載入區塊內沒有負載異常的領地。"));
                }
                if (sendAlert) {
                    plugin.getDiscordManager().sendLagAlert(report);
                    sender.sendMessage(CMIChatColor.translate("&d[Discord] 已排程推播負載熱點警報。"));
                }
            };
            if (sender instanceof Player && plugin.isEnabled()) {
                com.bekvon.bukkit.residence.compat.Schedulers.CMIScheduler.runAtEntity(plugin, (Player) sender, sendReport);
            } else {
                sendReport.run();
            }
        });
        return true;
    }

    @Override
    public void getLocale() {
        ConfigReader c = Residence.getInstance().getLocaleManager().getLocaleConfig();
        c.get("Description", "掃描已載入區塊內的領地負載熱點（漏斗／生物／掉落物）");
        c.get("Info", Arrays.asList("&e用法：&6/res lagcheck [gui|text|world <世界名>|alert]"));
        LocaleManager.addTabCompleteMain(this, "gui%%text%%world%%alert", "[worldname]");
    }
}

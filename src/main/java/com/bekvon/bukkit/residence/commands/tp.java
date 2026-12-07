package com.bekvon.bukkit.residence.commands;

import java.util.Arrays;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import com.bekvon.bukkit.residence.LocaleManager;
import com.bekvon.bukkit.residence.Residence;
import com.bekvon.bukkit.residence.containers.CommandAnnotation;
import com.bekvon.bukkit.residence.containers.cmd;
import com.bekvon.bukkit.residence.containers.lm;
import com.bekvon.bukkit.residence.protection.ClaimedResidence;

import com.bekvon.bukkit.residence.compat.ConfigReader;

public class tp implements cmd {

    @Override
    @CommandAnnotation(simple = true, priority = 1400)
    public Boolean perform(Residence plugin, CommandSender sender, String[] args, boolean resadmin) {
        if (!(sender instanceof Player))
            return false;

        Player player = (Player) sender;
        if (args.length != 1 && args.length != 0)
            return false;

        ClaimedResidence res = null;
        if (args.length > 0) {
            String targetName = args[0];
            int colon = targetName.indexOf(':');
            if (colon > 0 && colon < targetName.length() - 1) {
                String prefixServer = targetName.substring(0, colon);
                if (plugin.getConfigManager().matchesCrossServerName(prefixServer, plugin.getStorageServerName())) {
                    targetName = targetName.substring(colon + 1);
                }
            }
            res = plugin.getResidenceManager().getByName(targetName);
        }

        if (res == null && args.length == 0) {
            res = plugin.getPlayerManager().getResidencePlayer(player).getMainResidence();
        }

        if (res == null) {
            if (args.length > 0 && plugin.getCrossServerManager() != null
                    && plugin.getCrossServerManager().tryCrossServerTeleport(player, args[0], resadmin)) {
                return true;
            }
            lm.Invalid_Residence.sendMessage(sender);
            return true;
        }

        if (res.getRaid().isRaidInitialized() && res.getRaid().isAttacker(player)) {
            lm.Raid_cantDo.sendMessage(sender);
            return true;
        }

        if (plugin.getConfigManager().getTeleportBlockedWorlds().contains(res.getPermissions().getWorldName().toLowerCase())) {
            lm.Residence_TeleportBlockedWorlds.sendMessage(sender);
            return true;
        }

        plugin.getTeleportMap().remove(player.getUniqueId());
        res.tpToResidence(player, player, resadmin);
        return true;
    }

    @Override
    public void getLocale() {
        ConfigReader c = Residence.getInstance().getLocaleManager().getLocaleConfig();
        c.get("Description", "Teleport to a residence");
        c.get("Info", Arrays.asList("&eUsage: &6/res tp [residence]", "Teleports you to a residence, you must have +tp flag access or be the owner.",
                "Your permission group must also be allowed to teleport by the server admin."));
        LocaleManager.addTabCompleteMain(this, "[residence]");
    }
}

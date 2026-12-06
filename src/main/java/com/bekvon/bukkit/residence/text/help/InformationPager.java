package com.bekvon.bukkit.residence.text.help;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map.Entry;
import java.util.TreeMap;
import java.util.UUID;

import org.bukkit.ChatColor;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import com.bekvon.bukkit.residence.Residence;
import com.bekvon.bukkit.residence.containers.Flags;
import com.bekvon.bukkit.residence.containers.ResidencePlayer;
import com.bekvon.bukkit.residence.containers.lm;
import com.bekvon.bukkit.residence.crossserver.RemoteResidenceEntry;
import com.bekvon.bukkit.residence.economy.rent.RentableLand;
import com.bekvon.bukkit.residence.protection.ClaimedResidence;
import com.bekvon.bukkit.residence.protection.CuboidArea;
import com.bekvon.bukkit.residence.protection.FlagPermissions.FlagCombo;
import com.bekvon.bukkit.residence.utils.GetTime;

import net.Zrips.CMILib.Colors.CMIChatColor;
import net.Zrips.CMILib.Container.PageInfo;
import net.Zrips.CMILib.RawMessages.RawMessage;
import net.Zrips.CMILib.Version.Schedulers.CMIScheduler;

public class InformationPager {
    Residence plugin;

    public static final class TextListItem {
        private final ClaimedResidence local;
        private final RemoteResidenceEntry remote;

        public TextListItem(ClaimedResidence local) {
            this.local = local;
            this.remote = null;
        }

        public TextListItem(RemoteResidenceEntry remote) {
            this.local = null;
            this.remote = remote;
        }

        public boolean isLocal() {
            return local != null;
        }

        public ClaimedResidence getLocal() {
            return local;
        }

        public RemoteResidenceEntry getRemote() {
            return remote;
        }
    }

    public static List<TextListItem> buildOrderedUnifiedList(
            TreeMap<String, ClaimedResidence> localResidences,
            List<RemoteResidenceEntry> remoteResidences,
            World world) {
        List<TextListItem> merged = new ArrayList<>();
        if (localResidences != null) {
            for (ClaimedResidence res : localResidences.values()) {
                if (res == null)
                    continue;
                if (world != null && !world.getName().equalsIgnoreCase(res.getWorldName()))
                    continue;
                merged.add(new TextListItem(res));
            }
        }
        if (remoteResidences != null && !remoteResidences.isEmpty()) {
            List<RemoteResidenceEntry> sortedRemote = new ArrayList<>();
            for (RemoteResidenceEntry entry : remoteResidences) {
                if (entry == null || entry.isSubzone())
                    continue;
                if (world != null && !world.getName().equalsIgnoreCase(entry.getWorldName()))
                    continue;
                sortedRemote.add(entry);
            }
            sortedRemote.sort(Comparator.comparing(RemoteResidenceEntry::getServerName, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(RemoteResidenceEntry::getResName, String.CASE_INSENSITIVE_ORDER));
            for (RemoteResidenceEntry entry : sortedRemote) {
                merged.add(new TextListItem(entry));
            }
        }
        return merged;
    }

    public InformationPager(Residence plugin) {
        this.plugin = plugin;
    }

    public void printInfo(CommandSender sender, String command, String title, String[] lines, int page) {
        printInfo(sender, command, title, Arrays.asList(lines), page);
    }

    public void printInfo(CommandSender sender, String command, String title, List<String> lines, int page) {

        PageInfo pi = new PageInfo(6, lines.size(), page);

        if (!pi.isPageOk()) {
            lm.Invalid_Page.sendMessage(sender);
            return;
        }
        lm.InformationPage_TopSingle.sendMessage(sender, title);

        for (int i = pi.getStart(); i <= pi.getEnd(); i++) {
            if (lines.size() > i)
                sender.sendMessage(ChatColor.GREEN + lines.get(i));
        }

        pi.autoPagination(sender, command);

    }

    public void printListInfo(CommandSender sender, UUID uuid, TreeMap<String, ClaimedResidence> ownedResidences, int page, boolean resadmin, World world) {
        String targetPlayer = resolveTargetPlayerName(uuid);
        printListInfoForTargetName(sender, targetPlayer, ownedResidences, page, resadmin, world);
    }

    public String resolveTargetPlayerName(UUID uuid) {
        if (uuid == null)
            return null;
        String targetPlayer = ResidencePlayer.getName(uuid);
        if ((targetPlayer == null || targetPlayer.isEmpty()) && plugin.getCleanupReclaimManager() != null) {
            targetPlayer = plugin.getCleanupReclaimManager().findOriginalOwnerName(uuid);
        }
        if ((targetPlayer == null || targetPlayer.isEmpty()) && plugin.getCrossServerManager() != null) {
            targetPlayer = plugin.getCrossServerManager().getCachedPlayerName(uuid);
        }
        if (targetPlayer == null || targetPlayer.isEmpty()) {
            targetPlayer = uuid.toString().substring(0, 8);
        }
        return targetPlayer;
    }

    public void printListInfoForTargetName(CommandSender sender, String targetPlayer, TreeMap<String, ClaimedResidence> ownedResidences, int page, boolean resadmin, World world) {
        String cmd = resadmin ? "resadmin" : "res";
        String worldName = world != null ? " " + world.getName() : "";
        String paginationCmd = targetPlayer != null
                ? cmd + " list text " + targetPlayer + worldName
                : cmd + " listall text" + worldName;
        printUnifiedListInfo(sender, targetPlayer, ownedResidences, null, page, resadmin, world, paginationCmd);
    }

    public void printUnifiedListInfo(
            CommandSender sender,
            String targetPlayer,
            TreeMap<String, ClaimedResidence> ownedResidences,
            List<RemoteResidenceEntry> remoteResidences,
            int page,
            boolean resadmin,
            World world,
            String paginationBaseCmd) {

        int perPage = 20;
        if (sender instanceof Player)
            perPage = 10;

        if (!(sender instanceof Player) && page == -1) {
            if (ownedResidences == null || ownedResidences.isEmpty()) {
                lm.Residence_DontOwn.sendMessage(sender, targetPlayer);
                return;
            }
            printListWithDelay(sender, ownedResidences, 0, resadmin);
            return;
        }
        if (!(sender instanceof Player) && page == -2) {
            if (ownedResidences == null || ownedResidences.isEmpty()) {
                lm.Residence_DontOwn.sendMessage(sender, targetPlayer);
                return;
            }
            printListToFile(ownedResidences, resadmin);
            return;
        }

        List<TextListItem> merged = buildOrderedUnifiedList(ownedResidences, remoteResidences, world);
        if (merged.isEmpty()) {
            lm.Residence_DontOwn.sendMessage(sender, targetPlayer);
            return;
        }

        PageInfo pi = new PageInfo(perPage, merged.size(), page);

        if (!pi.isPageOk()) {
            lm.Invalid_Page.sendMessage(sender);
            return;
        }

        if (targetPlayer != null)
            lm.InformationPage_Top.sendMessage(sender, lm.General_Residences.getMessage(), targetPlayer);

        String cmd = resadmin ? "resadmin" : "res";
        boolean showServerTag = plugin.getCrossServerManager() != null && plugin.getCrossServerManager().isEnabled();
        String localServerTag = showServerTag
                ? CMIChatColor.translate("&6[" + plugin.getCrossServerManager().getServerDisplayName(plugin.getStorageServerName()) + "&6] ")
                : "";

        int y = -1;

        for (TextListItem item : merged) {

            y++;
            if (y > pi.getEnd())
                break;
            if (!pi.isInRange(y))
                continue;

            if (item.isLocal()) {
                ClaimedResidence res = item.getLocal();
                StringBuilder StringB = new StringBuilder();
                String ExtraString = "";

                boolean isArchived = plugin.getCleanupReclaimManager() != null
                        && plugin.getCleanupReclaimManager().isArchivedHolder(res.getOwner());
                if (isArchived) {
                    String archivedLine = plugin.getCleanupReclaimManager().formatArchivedInfoLine(res);
                    StringB.append(archivedLine != null ? archivedLine : lm.General_Owner.getMessage(res.getOwner()));
                    com.bekvon.bukkit.residence.storage.CleanupReclaimManager.ReclaimEntry arc = plugin.getCleanupReclaimManager().getArchivedEntry(res);
                    if (arc != null && arc.getOriginalOwnerUuid() != null) {
                        String fullSeen = plugin.getCrossServerManager() != null
                                ? plugin.getCrossServerManager().formatLastSeenValue(arc.getOriginalOwnerUuid(), true)
                                : lm.Residence_LastSeenUnknown.getMessage();
                        String shortSeen = plugin.getCrossServerManager() != null
                                ? plugin.getCrossServerManager().formatLastSeenValue(arc.getOriginalOwnerUuid(), false)
                                : lm.Residence_LastSeenUnknown.getMessage();
                        StringB.append("\n").append(lm.Residence_ArchivedOwnerLastSeen.getMessage(fullSeen));
                        ExtraString += lm.Residence_ListArchivedSuffix.getMessage(arc.getOriginalOwnerName(), shortSeen);
                    } else {
                        StringB.append("\n").append(lm.Residence_ArchivedOwnerUnset.getMessage(res.getName()));
                        ExtraString += lm.Residence_ListArchivedUnknownSuffix.getMessage();
                    }
                } else {
                    StringB.append(lm.General_Owner.getMessage(res.getOwner()));
                    if (res.getOwnerUUID() != null
                            && !res.getOwnerUUID().equals(plugin.getServerUUID())
                            && !res.getOwner().equalsIgnoreCase("Server Land")
                            && !res.getOwner().equalsIgnoreCase(plugin.getServerLandName())) {
                        String fullSeen = plugin.getCrossServerManager() != null
                                ? plugin.getCrossServerManager().formatLastSeenValue(res.getOwnerUUID(), true)
                                : lm.Residence_LastSeenUnknown.getMessage();
                        StringB.append("\n").append(lm.Residence_OwnerLastSeen.getMessage(fullSeen));
                        if (!res.isOwner(sender)) {
                            String shortSeen = plugin.getCrossServerManager() != null
                                    ? plugin.getCrossServerManager().formatLastSeenValue(res.getOwnerUUID(), false)
                                    : lm.Residence_LastSeenUnknown.getMessage();
                            ExtraString += lm.Residence_ListLastSeenSuffix.getMessage(shortSeen);
                        }
                    }
                }

                if (res.getAreaArray().length > 0 && (res.getPermissions().has(Flags.hidden, FlagCombo.FalseOrNone) && res.getPermissions().has(Flags.coords, FlagCombo.TrueOrNone) || resadmin)) {
                    StringB.append("\n");
                    CuboidArea area = res.getAreaArray()[0];
                    String cord1 = lm.General_CoordsTop.getMessage(area.getHighVector().getBlockX(), area.getHighVector().getBlockY(), area.getHighVector().getBlockZ());
                    String cord2 = lm.General_CoordsBottom.getMessage(area.getLowVector().getBlockX(), area.getLowVector().getBlockY(), area.getLowVector().getBlockZ());
                    String worldInfo = lm.General_CoordsLiner.getMessage(cord1, cord2);
                    StringB.append(worldInfo);
                }

                StringB.append("\n").append(lm.General_CreatedOn.getMessage(GetTime.getTime(res.getCreateTime())));

                if (res.isForRent()) {
                    if (res.isRented()) {
                        ExtraString += " " + lm.Residence_IsRented.getMessage();
                        StringB.append("\n").append(lm.Residence_RentedBy.getMessage(res.getRentedLand().getRenterName()));
                    } else {
                        ExtraString += " " + lm.Residence_IsForRent.getMessage();
                    }
                    RentableLand rentable = res.getRentable();
                    StringB.append("\n").append(lm.General_Cost.getMessage(rentable.cost, rentable.days));
                    StringB.append("\n").append(lm.Rentable_AllowRenewing.getMessage(rentable.AllowRenewing));
                    StringB.append("\n").append(lm.Rentable_StayInMarket.getMessage(rentable.StayInMarket));
                    StringB.append("\n").append(lm.Rentable_AllowAutoPay.getMessage(rentable.AllowAutoPay));
                }

                if (res.isForSell()) {
                    ExtraString += " " + lm.Residence_IsForSale.getMessage();
                    StringB.append("\n " + lm.Economy_LandForSale.getMessage() + " " + res.getSellPrice());
                }

                String tpFlag = "";
                String moveFlag = "";
                String msg = lm.Residence_ResList.getMessage(y + 1, res.getName(), res.getWorldName(), tpFlag + moveFlag, ExtraString);

                if (sender instanceof Player && !res.isOwner(sender)) {
                    tpFlag = res.getPermissions().playerHas((Player) sender, Flags.tp, true) ? lm.General_AllowedTeleportIcon.getMessage() : lm.General_BlockedTeleportIcon.getMessage();
                    moveFlag = res.getPermissions().playerHas(sender.getName(), Flags.move, true) ? lm.General_AllowedMovementIcon.getMessage() : lm.General_BlockedMovementIcon.getMessage();

                    if (res.isTrusted((Player) sender))
                        msg = lm.Residence_TrustedResList.getMessage(y + 1, res.getName(), res.getWorldName(), tpFlag + moveFlag, ExtraString);
                }

                String finalMsg = localServerTag + msg;
                RawMessage rm = new RawMessage();
                if (sender instanceof Player)
                    rm.addText(finalMsg).addHover(StringB.toString()).addCommand(cmd + " tp " + res.getName());
                else
                    rm.addText(finalMsg + " " + StringB.toString().replace("\n", ""));

                rm.show(sender);
            } else {
                RemoteResidenceEntry e = item.getRemote();
                String serverLabel = plugin.getCrossServerManager() != null
                        ? plugin.getCrossServerManager().getServerDisplayName(e.getServerName())
                        : e.getServerName();
                StringBuilder hover = new StringBuilder();
                String extraString = "";

                if (plugin.getCleanupReclaimManager() != null && plugin.getCleanupReclaimManager().isArchivedHolder(e.getOwnerName())) {
                    com.bekvon.bukkit.residence.storage.CleanupReclaimManager.ReclaimEntry arc = plugin.getCleanupReclaimManager()
                            .getArchivedEntry(e.getServerName(), e.getResName(), e.getResUuid());
                    hover.append(lm.General_Owner.getMessage(e.getOwnerName()));
                    if (arc != null && arc.getOriginalOwnerUuid() != null) {
                        String fullSeen = plugin.getCrossServerManager() != null
                                ? plugin.getCrossServerManager().formatLastSeenValue(arc.getOriginalOwnerUuid(), true)
                                : lm.Residence_LastSeenUnknown.getMessage();
                        String shortSeen = plugin.getCrossServerManager() != null
                                ? plugin.getCrossServerManager().formatLastSeenValue(arc.getOriginalOwnerUuid(), false)
                                : lm.Residence_LastSeenUnknown.getMessage();
                        hover.append("\n").append(lm.Residence_ArchivedOwnerLastSeen.getMessage(fullSeen));
                        extraString += lm.Residence_ListArchivedSuffix.getMessage(arc.getOriginalOwnerName(), shortSeen);
                    } else {
                        hover.append("\n").append(lm.Residence_ArchivedOwnerUnset.getMessage(e.getResName()));
                        extraString += lm.Residence_ListArchivedUnknownSuffix.getMessage();
                    }
                } else {
                    hover.append(lm.General_Owner.getMessage(e.getOwnerName()));
                    if (e.getOwnerUuid() != null && !e.getOwnerUuid().equals(plugin.getServerUUID())) {
                        String fullSeen = plugin.getCrossServerManager() != null
                                ? plugin.getCrossServerManager().formatLastSeenValue(e.getOwnerUuid(), true)
                                : lm.Residence_LastSeenUnknown.getMessage();
                        hover.append("\n").append(lm.Residence_OwnerLastSeen.getMessage(fullSeen));
                        if (!(sender instanceof Player) || !e.isOwner(((Player) sender).getUniqueId())) {
                            String shortSeen = plugin.getCrossServerManager() != null
                                    ? plugin.getCrossServerManager().formatLastSeenValue(e.getOwnerUuid(), false)
                                    : lm.Residence_LastSeenUnknown.getMessage();
                            extraString += lm.Residence_ListLastSeenSuffix.getMessage(shortSeen);
                        }
                    }
                }

                if (e.getCreateTime() > 0L) {
                    hover.append("\n").append(lm.General_CreatedOn.getMessage(GetTime.getTime(e.getCreateTime())));
                }
                hover.append("\n").append(CMIChatColor.translate("&e/res tp " + e.getQualifiedName()));

                String remoteTag = showServerTag ? CMIChatColor.translate("&6[" + serverLabel + "&6] ") : "";
                String msg = lm.Residence_ResList.getMessage(y + 1, e.getDisplayName(), e.getWorldName(), "", extraString);
                String finalMsg = remoteTag + msg;
                RawMessage rm = new RawMessage();
                if (sender instanceof Player) {
                    rm.addText(finalMsg).addHover(hover.toString()).addCommand(cmd + " tp " + e.getQualifiedName());
                } else {
                    rm.addText(finalMsg + " " + hover.toString().replace("\n", ""));
                }
                rm.show(sender);
            }
        }

        if (paginationBaseCmd != null && !paginationBaseCmd.isEmpty()) {
            pi.autoPagination(sender, paginationBaseCmd);
        } else {
            String worldName = world != null ? " " + world.getName() : "";
            if (targetPlayer != null)
                pi.autoPagination(sender, cmd + " list text " + targetPlayer + worldName);
            else
                pi.autoPagination(sender, cmd + " listall text" + worldName);
        }
    }

    private void printListWithDelay(final CommandSender sender, final TreeMap<String, ClaimedResidence> ownedResidences, final int start, final boolean resadmin) {

        int i = start;
        int y = 0;
        for (Entry<String, ClaimedResidence> resT : ownedResidences.entrySet()) {
            y++;
            if (y < i)
                continue;
            i++;
            if (i >= start + 100)
                break;
            if (ownedResidences.size() < i)
                break;

            ClaimedResidence res = resT.getValue();
            StringBuilder StringB = new StringBuilder();
            StringB.append(lm.General_Owner.getMessage(res.getOwner()));

            if (res.getAreaArray().length > 0 && (res.getPermissions().has(Flags.hidden, FlagCombo.FalseOrNone) && res.getPermissions().has(Flags.coords, FlagCombo.TrueOrNone) || resadmin)) {
                CuboidArea area = res.getAreaArray()[0];
                String cord1 = lm.General_CoordsTop.getMessage(area.getHighVector().getBlockX(), area.getHighVector().getBlockY(), area.getHighVector().getBlockZ());
                String cord2 = lm.General_CoordsBottom.getMessage(area.getLowVector().getBlockX(), area.getLowVector().getBlockY(), area.getLowVector().getBlockZ());
                String worldInfo = CMIChatColor.translate(lm.General_CoordsLiner.getMessage(cord1, cord2));
                StringB.append("\n" + worldInfo);
            }

            StringB.append("\n" + lm.General_CreatedOn.getMessage(GetTime.getTime(res.getCreateTime())));

            String ExtraString = "";
            if (res.isForRent()) {
                if (res.isRented()) {
                    ExtraString = " " + lm.Residence_IsRented.getMessage();
                    StringB.append("\n " + lm.Residence_RentedBy.getMessage(res.getRentedLand().getRenterName()));
                } else {
                    ExtraString = " " + lm.Residence_IsForRent.getMessage();
                }
                RentableLand rentable = res.getRentable();
                StringB.append("\n" + lm.General_Cost.getMessage(rentable.cost, rentable.days));
                StringB.append("\n" + lm.Rentable_AllowRenewing.getMessage(rentable.AllowRenewing));
                StringB.append("\n" + lm.Rentable_StayInMarket.getMessage(rentable.StayInMarket));
                StringB.append("\n" + lm.Rentable_AllowAutoPay.getMessage(rentable.AllowAutoPay));
            }

            if (res.isForSell()) {
                ExtraString = " " + lm.Residence_IsForSale.getMessage();
                StringB.append("\n" + lm.Economy_LandForSale.getMessage() + " " + res.getSellPrice());
            }

            String msg = lm.Residence_ResList.getMessage(i, res.getName(), res.getWorldName(), "", ExtraString);

            msg = CMIChatColor.stripColor(msg + " " + StringB.toString().replace("\n", ""));
            msg = msg.replaceAll("\\s{2}", " ");
            sender.sendMessage(msg);
        }

        if (ownedResidences.isEmpty()) {
            return;
        }

        CMIScheduler.runTaskLater(plugin, () -> printListWithDelay(sender, ownedResidences, start + 100, resadmin), 5L);

    }

    private void printListToFile(final TreeMap<String, ClaimedResidence> ownedResidences, final boolean resadmin) {

        lm.consoleMessage("Saving");
        CMIScheduler.runTaskAsynchronously(plugin, () -> {
            int y = 0;
            final StringBuilder sb = new StringBuilder();
            for (Entry<String, ClaimedResidence> resT : ownedResidences.entrySet()) {
                y++;
                if (ownedResidences.size() < y)
                    break;

                ClaimedResidence res = resT.getValue();
                StringBuilder StringB = new StringBuilder();
                StringB.append(" " + lm.General_Owner.getMessage(res.getOwner()));

                if (res.getAreaArray().length > 0 && (res.getPermissions().has(Flags.hidden, FlagCombo.FalseOrNone) && res.getPermissions().has(Flags.coords, FlagCombo.TrueOrNone) || resadmin)) {
                    CuboidArea area = res.getAreaArray()[0];
                    String cord1 = lm.General_CoordsTop.getMessage(area.getHighVector().getBlockX(), area.getHighVector().getBlockY(), area.getHighVector().getBlockZ());
                    String cord2 = lm.General_CoordsBottom.getMessage(area.getLowVector().getBlockX(), area.getLowVector().getBlockY(), area.getLowVector().getBlockZ());
                    String worldInfo = CMIChatColor.translate(lm.General_CoordsLiner.getMessage(cord1, cord2));
                    StringB.append("\n" + worldInfo);
                }

                StringB.append("\n " + lm.General_CreatedOn.getMessage(GetTime.getTime(res.getCreateTime())));

                String ExtraString = "";
                if (res.isForRent()) {
                    if (res.isRented()) {
                        ExtraString = " " + lm.Residence_IsRented.getMessage();
                        StringB.append("\n " + lm.Residence_RentedBy.getMessage(res.getRentedLand().getRenterName()));
                    } else {
                        ExtraString = " " + lm.Residence_IsForRent.getMessage();
                    }
                    RentableLand rentable = res.getRentable();
                    StringB.append("\n " + lm.General_Cost.getMessage(rentable.cost, rentable.days));
                    StringB.append("\n " + lm.Rentable_AllowRenewing.getMessage(rentable.AllowRenewing));
                    StringB.append("\n " + lm.Rentable_StayInMarket.getMessage(rentable.StayInMarket));
                    StringB.append("\n " + lm.Rentable_AllowAutoPay.getMessage(rentable.AllowAutoPay));
                }

                if (res.isForSell()) {
                    ExtraString = " " + lm.Residence_IsForSale.getMessage();
                    StringB.append("\n " + lm.Economy_LandForSale.getMessage() + " " + res.getSellPrice());
                }

                String msg = lm.Residence_ResList.getMessage(y, res.getName(), res.getWorldName(), "", ExtraString);

                msg = CMIChatColor.stripColor(msg + " " + StringB.toString().replace("\n", ""));
                msg = msg.replaceAll("\\s{2}", " ");

                sb.append(msg);
                sb.append(" \n");
            }

            File BackupDir = new File(Residence.getInstance().getDataLocation(), "FullLists");
            if (!BackupDir.isDirectory())
                BackupDir.mkdir();
            Date date = new Date();
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH-mm-ss");

            File file = new File(BackupDir, dateFormat.format(date) + ".txt");
            try (
                    BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file, true), StandardCharsets.UTF_8));) {
                writer.append(sb.toString());
                writer.flush();
            } catch (Exception e) {
                e.printStackTrace();
            }

            lm.consoleMessage("Saved file to FullLists folder with " + file.getName() + " name");
        });
    }
}

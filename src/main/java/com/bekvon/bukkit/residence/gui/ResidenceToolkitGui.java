package com.bekvon.bukkit.residence.gui;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import com.bekvon.bukkit.residence.Residence;
import com.bekvon.bukkit.residence.commands.padd;
import com.bekvon.bukkit.residence.compat.CMIChatColor;
import com.bekvon.bukkit.residence.compat.CMIMaterial;
import com.bekvon.bukkit.residence.compat.PageInfo;
import com.bekvon.bukkit.residence.compat.GUI.CMIGui;
import com.bekvon.bukkit.residence.compat.GUI.CMIGuiButton;
import com.bekvon.bukkit.residence.compat.GUI.GUIManager.GUIClickType;
import com.bekvon.bukkit.residence.compat.GUI.GUIManager.GUIRows;
import com.bekvon.bukkit.residence.compat.Schedulers.CMIScheduler;
import com.bekvon.bukkit.residence.containers.Flags;
import com.bekvon.bukkit.residence.containers.ResAdmin;
import com.bekvon.bukkit.residence.containers.ResidencePlayer;
import com.bekvon.bukkit.residence.containers.Visualizer;
import com.bekvon.bukkit.residence.containers.lm;
import com.bekvon.bukkit.residence.permissions.PermissionGroup;
import com.bekvon.bukkit.residence.permissions.PermissionManager.ResPerm;
import com.bekvon.bukkit.residence.protection.ClaimedResidence;
import com.bekvon.bukkit.residence.protection.FlagPermissions;
import com.bekvon.bukkit.residence.protection.FlagPermissions.FlagCombo;
import com.bekvon.bukkit.residence.protection.FlagPermissions.FlagState;
import com.bekvon.bukkit.residence.protection.ResidenceDiagnostics;
import com.bekvon.bukkit.residence.protection.ResidenceDiagnostics.DiagnosticItem;
import com.bekvon.bukkit.residence.protection.ResidenceDiagnostics.PlayerPermCheck;
import com.bekvon.bukkit.residence.protection.ResidenceDiagnostics.Severity;
import com.bekvon.bukkit.residence.protection.ResidenceManager.NearbyResidence;
import com.bekvon.bukkit.residence.protection.ResidencePermissions;
import com.bekvon.bukkit.residence.utils.ResidenceHudManager;

/**
 * 領地進階工具箱 GUI：附近領地雷達、權限診斷儀、即時訪客管理中心、全服統計儀表板。
 */
public final class ResidenceToolkitGui {

    private static final DecimalFormat NUM_FMT = new DecimalFormat("#,###");
    private static final int[] RADAR_RADII = { 32, 64, 128, 256 };

    private final Residence plugin;

    public ResidenceToolkitGui(Residence plugin) {
        this.plugin = plugin;
    }

    private boolean effectiveAdmin(Player player, boolean requestedResadmin) {
        if (!requestedResadmin || player == null)
            return false;
        return ResAdmin.isResAdmin(player) || plugin.getPermissionManager().isResidenceAdmin(player);
    }

    private boolean checkCommandPerm(Player player, String node, boolean effAdmin) {
        if (player == null)
            return false;
        if (effAdmin || player.hasPermission(node))
            return true;
        lm.General_NoPermission.sendMessage(player);
        return false;
    }

    // ==================== 1. 附近領地雷達 ====================

    public void openNearbyGui(Player player, int radiusBlocks, boolean resadmin, int page) {
        boolean effAdmin = effectiveAdmin(player, resadmin);
        if (!checkCommandPerm(player, "residence.command.nearby", effAdmin))
            return;
        CMIGui gui = buildNearbyGui(player, radiusBlocks, effAdmin, page);
        if (gui != null) {
            gui.open();
        }
    }

    public CMIGui buildNearbyGui(Player player, int radiusBlocks, boolean resadmin, int page) {
        if (player == null)
            return null;
        final int radius = Math.max(8, Math.min(512, radiusBlocks));
        List<NearbyResidence> list = plugin.getResidenceManager().getNearbyResidences(player.getLocation(), radius, resadmin);
        PageInfo pi = new PageInfo(36, list.size(), Math.max(1, page));

        CMIGui gui = new CMIGui(player) {
            @Override
            public void pageChange(int newPage) {
                openNearbyGui(player, radius, resadmin, newPage);
            }
        };
        gui.setTitle("&9附近領地雷達 &8[" + radius + "m · " + list.size() + " 筆]");
        gui.setInvSize(GUIRows.r6);

        gui.addButton(new CMIGuiButton(4, item(CMIMaterial.COMPASS,
                "&b📡 附近領地雷達",
                Arrays.asList(
                        "&7搜尋半徑：&e" + radius + " 格",
                        "&7找到領地：&a" + list.size() + " 個",
                        "&7左鍵：傳送至領地",
                        "&7右鍵：查看詳細資訊",
                        "&7Shift+左鍵：顯示粒子邊界"))));

        int[] radiusSlots = { 46, 47, 48, 49 };
        for (int i = 0; i < RADAR_RADII.length; i++) {
            final int r = RADAR_RADII[i];
            boolean active = r == radius;
            gui.addButton(new CMIGuiButton(radiusSlots[i], item(
                    active ? CMIMaterial.ENDER_EYE : CMIMaterial.ENDER_PEARL,
                    (active ? "&a▶ " : "&e") + "半徑 " + r + "m",
                    Arrays.asList(active ? "&a目前搜尋半徑" : "&7點擊切換搜尋半徑為 " + r + " 格"))) {
                @Override
                public void click(GUIClickType type) {
                    openNearbyGui(player, r, resadmin, 1);
                }
            });
        }

        if (list.isEmpty()) {
            gui.addButton(new CMIGuiButton(22, item(CMIMaterial.BARRIER,
                    "&e附近 " + radius + " 格內沒有領地",
                    Arrays.asList("&7嘗試點擊下方切換更大的搜尋半徑"))));
        } else {
            int slot = 9;
            for (NearbyResidence nr : list) {
                if (pi.isContinue())
                    continue;
                if (pi.isBreak())
                    break;
                final ClaimedResidence res = nr.getResidence();
                final String resName = res.getName();
                boolean canTp = resadmin || res.isOwner(player) || res.getPermissions().playerHas(player, Flags.tp, true);
                boolean isShop = res.getPermissions().has(Flags.shop, FlagCombo.OnlyTrue);
                boolean pvp = res.getPermissions().has(Flags.pvp, FlagCombo.OnlyTrue);

                CMIMaterial iconMat = isShop ? CMIMaterial.EMERALD
                        : (res.isOwner(player) ? CMIMaterial.GOLD_BLOCK : CMIMaterial.GRASS_BLOCK);

                List<String> lore = new ArrayList<>();
                lore.add("&7距離：&e" + Math.round(nr.getDistance()) + "m &b" + nr.getDirectionArrow() + " " + nr.getDirectionName());
                lore.add("&7領主：&f" + res.getOwner());
                lore.add("&7世界：&f" + res.getWorld() + " &8(" + NUM_FMT.format(res.getTotalSize()) + " 格)");
                lore.add("&7傳送：" + (canTp ? "&a✔ 開放" : "&c✖ 禁止") + " &8| &7PvP：" + (pvp ? "&c⚔ 開" : "&a🛡 關"));
                if (isShop) {
                    lore.add("&a🏪 商店領地");
                }
                lore.add("");
                lore.add("&e左鍵 &7傳送  &b右鍵 &7查看詳情  &dShift+左鍵 &7邊界粒子");

                gui.addButton(new CMIGuiButton(slot++, item(iconMat, "&6" + resName, lore)) {
                    @Override
                    public void click(GUIClickType type) {
                        boolean effAdmin = effectiveAdmin(player, resadmin);
                        ClaimedResidence live = plugin.getResidenceManager().getByName(resName);
                        if (live == null) {
                            lm.Invalid_Residence.sendMessage(player);
                            player.closeInventory();
                            return;
                        }
                        if (type == GUIClickType.Right) {
                            player.closeInventory();
                            plugin.getResidenceManager().printAreaInfo(live, player, effAdmin);
                            return;
                        }
                        if (type == GUIClickType.LeftShift) {
                            Visualizer v = new Visualizer(player);
                            v.setAreas(live.getAreaArray());
                            plugin.getSelectionManager().showBounds(player, v);
                            return;
                        }
                        player.closeInventory();
                        if (!effAdmin && !player.hasPermission("residence.command.tp")) {
                            lm.General_NoPermission.sendMessage(player);
                            return;
                        }
                        if (live.getRaid().isRaidInitialized() && live.getRaid().isAttacker(player)) {
                            lm.Raid_cantDo.sendMessage(player);
                            return;
                        }
                        String worldName = live.getPermissions().getWorldName();
                        if (worldName != null && plugin.getConfigManager().getTeleportBlockedWorlds()
                                .contains(worldName.toLowerCase())) {
                            lm.Residence_TeleportBlockedWorlds.sendMessage(player);
                            return;
                        }
                        live.tpToResidence(player, player, effAdmin);
                    }
                });
            }
        }

        gui.addPagination(pi);
        gui.fillEmptyButtons();
        return gui;
    }

    // ==================== 2. 領地權限診斷儀 ====================

    public void openDiagnoseGui(Player player, ClaimedResidence res, UUID targetPlayer, boolean resadmin, Runnable backAction) {
        boolean effAdmin = effectiveAdmin(player, resadmin);
        if (!checkCommandPerm(player, "residence.command.diagnose", effAdmin))
            return;
        CMIGui gui = buildDiagnoseGui(player, res, targetPlayer, effAdmin, backAction);
        if (gui != null) {
            gui.open();
        }
    }

    public CMIGui buildDiagnoseGui(Player player, ClaimedResidence res, UUID targetPlayer, boolean resadmin, Runnable backAction) {
        if (player == null || res == null)
            return null;
        final String resName = res.getName();
        List<DiagnosticItem> items = ResidenceDiagnostics.analyze(res);
        int criticalCount = 0;
        int warnCount = 0;
        int bulkFixableCount = 0;
        for (DiagnosticItem d : items) {
            if (d.getSeverity() == Severity.CRITICAL) criticalCount++;
            else if (d.getSeverity() == Severity.WARN) warnCount++;
            if (d.isBulkSafe()) bulkFixableCount++;
        }

        CMIGui gui = new CMIGui(player);
        gui.setTitle("&c權限診斷儀 &8[" + resName + "]");
        gui.setInvSize(GUIRows.r6);

        gui.addButton(new CMIGuiButton(4, item(CMIMaterial.SPYGLASS,
                "&e🩺 領地安全體檢報告",
                Arrays.asList(
                        "&7領地：&6" + resName,
                        "&c嚴重漏洞：" + criticalCount + " 項  &e建議調整：" + warnCount + " 項",
                        "&7點擊任一異常項目即可套用修復"))));

        int slot = 9;
        for (DiagnosticItem d : items) {
            if (slot >= 36)
                break;
            CMIMaterial mat = d.getSeverity() == Severity.CRITICAL ? CMIMaterial.RED_CONCRETE
                    : (d.getSeverity() == Severity.WARN ? CMIMaterial.YELLOW_CONCRETE : CMIMaterial.LIME_CONCRETE);
            List<String> lore = new ArrayList<>();
            lore.add("&7等級：" + d.getSeverity().getColor() + d.getSeverity().getLabel());
            lore.add("&f" + d.getDetail());
            if (d.isFixable()) {
                lore.add("");
                lore.add("&a▶ 點擊修復：將 &e" + d.getFixFlag() + " &a設為 &f" + d.getFixState());
            }
            final DiagnosticItem targetItem = d;
            gui.addButton(new CMIGuiButton(slot++, item(mat, d.getSeverity().getColor() + d.getTitle(), lore)) {
                @Override
                public void click(GUIClickType type) {
                    if (!targetItem.isFixable())
                        return;
                    boolean effAdmin = effectiveAdmin(player, resadmin);
                    ClaimedResidence live = plugin.getResidenceManager().getByName(resName);
                    if (live == null) {
                        lm.Invalid_Residence.sendMessage(player);
                        player.closeInventory();
                        return;
                    }
                    if (!effAdmin && !live.getPermissions().hasResidencePermission(player, false)) {
                        lm.General_NoPermission.sendMessage(player);
                        player.closeInventory();
                        return;
                    }
                    if (ResidenceDiagnostics.applyFix(live, targetItem, player, effAdmin)) {
                        player.sendMessage(CMIChatColor.translate("&a[診斷儀] 已修復 &e" + targetItem.getFixFlag() + " &a→ &f" + targetItem.getFixState()));
                    } else {
                        player.sendMessage(CMIChatColor.translate("&c[診斷儀] 無法套用修復（可能受限於保護規則或權限）。"));
                    }
                    openDiagnoseGui(player, live, targetPlayer, effAdmin, backAction);
                }
            });
        }

        if (targetPlayer != null) {
            List<PlayerPermCheck> checks = ResidenceDiagnostics.analyzePlayer(res, targetPlayer);
            String targetName = Bukkit.getOfflinePlayer(targetPlayer).getName();
            if (targetName == null) targetName = targetPlayer.toString().substring(0, 8);
            int pSlot = 36;
            gui.addButton(new CMIGuiButton(pSlot++, item(CMIMaterial.PLAYER_HEAD,
                    "&b玩家權限模擬：" + targetName,
                    Arrays.asList("&7顯示該玩家在此領地的最終生效權限"))));
            for (PlayerPermCheck chk : checks) {
                if (pSlot >= 45) break;
                gui.addButton(new CMIGuiButton(pSlot++, item(
                        chk.isAllowed() ? CMIMaterial.LIME_DYE : CMIMaterial.RED_DYE,
                        (chk.isAllowed() ? "&a✔ " : "&c✖ ") + chk.getFlag().toString(),
                        Arrays.asList(chk.isAllowed() ? "&a允許操作" : "&c已被拒絕"))));
            }
        }

        if (bulkFixableCount > 0) {
            final int totalFix = bulkFixableCount;
            gui.addButton(new CMIGuiButton(49, item(CMIMaterial.ANVIL,
                    "&a🛠 一鍵套用所有安全修復 &7(" + totalFix + " 項)",
                    Arrays.asList("&7自動修復安全風險（保留刻意封鎖的跨界漏斗防護）"))) {
                @Override
                public void click(GUIClickType type) {
                    boolean effAdmin = effectiveAdmin(player, resadmin);
                    ClaimedResidence live = plugin.getResidenceManager().getByName(resName);
                    if (live == null) {
                        lm.Invalid_Residence.sendMessage(player);
                        player.closeInventory();
                        return;
                    }
                    if (!effAdmin && !live.getPermissions().hasResidencePermission(player, false)) {
                        lm.General_NoPermission.sendMessage(player);
                        player.closeInventory();
                        return;
                    }
                    int fixed = ResidenceDiagnostics.applyAllSafeFixes(live, player, effAdmin);
                    player.sendMessage(CMIChatColor.translate("&a[診斷儀] 共修復 &e" + fixed + " &a項權限問題。"));
                    openDiagnoseGui(player, live, targetPlayer, effAdmin, backAction);
                }
            });
        }

        if (backAction != null) {
            gui.addButton(new CMIGuiButton(45, item(CMIMaterial.ARROW,
                    lm.Gui_Button_Back_Name.getMessage(), null)) {
                @Override
                public void click(GUIClickType type) {
                    backAction.run();
                }
            });
        }

        gui.fillEmptyButtons();
        return gui;
    }

    // ==================== 3. 領地即時訪客管理中心 ====================

    public void openVisitorsGui(Player player, ClaimedResidence res, boolean resadmin, int page, Runnable backAction) {
        boolean effAdmin = effectiveAdmin(player, resadmin);
        if (!checkCommandPerm(player, "residence.command.visitors", effAdmin))
            return;
        CMIGui gui = buildVisitorsGui(player, res, effAdmin, page, backAction);
        if (gui != null) {
            gui.open();
        }
    }

    public CMIGui buildVisitorsGui(Player player, ClaimedResidence res, boolean resadmin, int page, Runnable backAction) {
        if (player == null || res == null)
            return null;
        final String resName = res.getName();
        List<Player> inside = getPlayersInsideResidence(res);
        PageInfo pi = new PageInfo(36, inside.size(), Math.max(1, page));

        CMIGui gui = new CMIGui(player) {
            @Override
            public void pageChange(int newPage) {
                ClaimedResidence live = plugin.getResidenceManager().getByName(resName);
                if (live != null) {
                    openVisitorsGui(player, live, resadmin, newPage, backAction);
                }
            }
        };
        gui.setTitle("&b即時訪客中心 &8[" + resName + " · " + inside.size() + " 人]");
        gui.setInvSize(GUIRows.r6);

        gui.addButton(new CMIGuiButton(4, item(CMIMaterial.OAK_SIGN,
                "&b👥 領地即時在線訪客",
                Arrays.asList(
                        "&7領地：&6" + resName,
                        "&7目前在內人數：&a" + inside.size() + " 人",
                        "&e左鍵 &7請離領地  &cShift+左鍵 &7封鎖並請離",
                        "&a右鍵 &7設為信任成員"))));

        if (inside.isEmpty()) {
            gui.addButton(new CMIGuiButton(22, item(CMIMaterial.GLASS_PANE,
                    "&7目前領地內沒有在線玩家",
                    Arrays.asList("&7當其他玩家進入此領地時將即時顯示於此"))));
        } else {
            int slot = 9;
            for (Player visitor : inside) {
                if (pi.isContinue()) continue;
                if (pi.isBreak()) break;

                boolean isOwner = res.isOwner(visitor);
                boolean isTrusted = !isOwner && res.getPermissions().playerHas(visitor, Flags.build, false);
                boolean isBlocked = !isOwner && res.getPermissions().playerHas(visitor, Flags.move, FlagCombo.OnlyFalse);
                String roleTag = isOwner ? "&6★ 領主" : (isBlocked ? "&c⛔ 已封鎖" : (isTrusted ? "&a✔ 受信任成員" : "&7訪客"));

                List<String> lore = Arrays.asList(
                        "&7身分：" + roleTag,
                        "&7世界：&f" + res.getWorld(),
                        "",
                        "&e左鍵 &7請離 (/res kick)",
                        "&cShift+左鍵 &7封鎖進入並請離",
                        "&a右鍵 &7加入信任成員 (/res padd)");

                final UUID targetUuid = visitor.getUniqueId();
                final String targetName = visitor.getName();
                gui.addButton(new CMIGuiButton(slot++, item(CMIMaterial.PLAYER_HEAD, "&f" + targetName, lore)) {
                    @Override
                    public void click(GUIClickType type) {
                        boolean effAdmin = effectiveAdmin(player, resadmin);
                        ClaimedResidence live = plugin.getResidenceManager().getByName(resName);
                        if (live == null) {
                            lm.Invalid_Residence.sendMessage(player);
                            player.closeInventory();
                            return;
                        }
                        if (!effAdmin && !live.isOwner(player) && !live.getPermissions().playerHas(player, Flags.admin, false)) {
                            lm.Residence_NotOwner.sendMessage(player);
                            return;
                        }
                        if (targetUuid.equals(live.getOwnerUUID())) {
                            player.sendMessage(CMIChatColor.translate("&c無法對領主本人執行此操作。"));
                            return;
                        }
                        Player target = Bukkit.getPlayer(targetUuid);
                        if (type == GUIClickType.Right) {
                            boolean ok = applyTrustedGroupToTarget(player, live.getPermissions(), targetUuid, effAdmin);
                            if (ok) {
                                player.sendMessage(CMIChatColor.translate("&a已將 &e" + targetName + " &a設為受信任成員。"));
                            } else {
                                player.sendMessage(CMIChatColor.translate("&c無法新增信任成員（部分旗標套用失敗）。"));
                            }
                        } else if (type == GUIClickType.LeftShift) {
                            boolean ok = live.getPermissions().setPlayerFlag(player, targetUuid, Flags.move.toString(), FlagState.FALSE, effAdmin, false)
                                    & live.getPermissions().setPlayerFlag(player, targetUuid, Flags.tp.toString(), FlagState.FALSE, effAdmin, false);
                            if (ok) {
                                player.sendMessage(CMIChatColor.translate("&c已封鎖 &e" + targetName + " &c進入領地。"));
                            } else {
                                player.sendMessage(CMIChatColor.translate("&c設定封鎖旗標失敗。"));
                            }
                            if (target != null) {
                                tryKickVisitor(player, target, live, effAdmin);
                            }
                        } else {
                            if (target == null) {
                                lm.General_NotOnline.sendMessage(player);
                            } else {
                                tryKickVisitor(player, target, live, effAdmin);
                            }
                        }
                        openVisitorsGui(player, live, effAdmin, pi.getCurrentPage(), backAction);
                    }
                });
            }
        }

        gui.addButton(new CMIGuiButton(49, item(CMIMaterial.TNT,
                "&c🚨 一鍵清場（請離非信任訪客）",
                Arrays.asList("&7保留領主與受信任成員，將其餘訪客傳送至領地外"))) {
            @Override
            public void click(GUIClickType type) {
                boolean effAdmin = effectiveAdmin(player, resadmin);
                ClaimedResidence live = plugin.getResidenceManager().getByName(resName);
                if (live == null) {
                    lm.Invalid_Residence.sendMessage(player);
                    player.closeInventory();
                    return;
                }
                if (!effAdmin && !live.isOwner(player) && !live.getPermissions().playerHas(player, Flags.admin, false)) {
                    lm.Residence_NotOwner.sendMessage(player);
                    return;
                }
                if (!canActorKick(player, live, effAdmin)) {
                    return;
                }
                int kicked = 0;
                for (Player v : getPlayersInsideResidence(live)) {
                    if (v.getUniqueId().equals(player.getUniqueId()) || live.isOwner(v))
                        continue;
                    if (live.getPermissions().playerHas(v, Flags.build, false))
                        continue;
                    if (tryKickVisitor(player, v, live, effAdmin)) {
                        kicked++;
                    }
                }
                player.sendMessage(CMIChatColor.translate("&e[訪客中心] 已嘗試請離 &f" + kicked + " &e位非信任訪客。"));
                openVisitorsGui(player, live, effAdmin, 1, backAction);
            }
        });

        if (backAction != null) {
            gui.addButton(new CMIGuiButton(45, item(CMIMaterial.ARROW,
                    lm.Gui_Button_Back_Name.getMessage(), null)) {
                @Override
                public void click(GUIClickType type) {
                    backAction.run();
                }
            });
        }

        gui.addPagination(pi);
        gui.fillEmptyButtons();
        return gui;
    }

    private boolean canActorKick(Player actor, ClaimedResidence res, boolean effAdmin) {
        if (!effAdmin && !actor.hasPermission("residence.command.kick")) {
            lm.General_NoPermission.sendMessage(actor);
            return false;
        }
        ResidencePlayer rPlayer = plugin.getPlayerManager().getResidencePlayer(actor);
        PermissionGroup group = rPlayer != null ? rPlayer.getGroup() : null;
        if (!effAdmin && (group == null || !group.hasKickAccess())) {
            lm.General_NoPermission.sendMessage(actor);
            return false;
        }
        if (res.getRaid().isRaidInitialized()) {
            lm.Raid_cantDo.sendMessage(actor);
            return false;
        }
        return true;
    }

    private boolean tryKickVisitor(Player actor, Player target, ClaimedResidence res, boolean effAdmin) {
        if (!canActorKick(actor, res, effAdmin))
            return false;
        if (target == null || !target.isOnline() || !actor.canSee(target)) {
            lm.General_NotOnline.sendMessage(actor);
            return false;
        }
        if (ResPerm.command_kick_bypass.hasPermission(target)) {
            lm.Residence_CantKick.sendMessage(actor);
            return false;
        }
        final String resName = res.getName();
        CMIScheduler.runAtEntity(plugin, target, () -> {
            ClaimedResidence live = plugin.getResidenceManager().getByName(resName);
            if (live != null && target.isOnline() && live.containsLoc(target.getLocation())) {
                live.kickFromResidence(target);
            }
        });
        return true;
    }

    private boolean applyTrustedGroupToTarget(Player actor, ResidencePermissions perms, UUID targetUuid, boolean effAdmin) {
        Map<String, FlagState> trustedFlags = FlagPermissions.getValidFlagGroups().get(padd.groupedFlag);
        boolean allOk = true;
        if (trustedFlags != null && !trustedFlags.isEmpty()) {
            for (Map.Entry<String, FlagState> entry : trustedFlags.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    allOk &= perms.setPlayerFlag(actor, targetUuid, entry.getKey(), entry.getValue(), effAdmin, false);
                }
            }
        } else {
            for (String f : Arrays.asList("build", "destroy", "container", "use", "move", "tp", "harvest", "trade")) {
                allOk &= perms.setPlayerFlag(actor, targetUuid, f, FlagState.TRUE, effAdmin, false);
            }
        }
        return allOk;
    }

    public static List<Player> getPlayersInsideResidence(ClaimedResidence res) {
        List<Player> inside = new ArrayList<>();
        if (res == null)
            return inside;
        Residence plugin = Residence.getInstance();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p == null || !p.isOnline())
                continue;
            boolean isInside = false;
            try {
                if (Bukkit.isOwnedByCurrentRegion(p)) {
                    isInside = res.containsLoc(p.getLocation());
                } else if (plugin != null && plugin.getPlayerListener() != null) {
                    ClaimedResidence current = plugin.getPlayerListener().getCurrentResidence(p.getUniqueId());
                    while (current != null) {
                        if (current == res) {
                            isInside = true;
                            break;
                        }
                        current = current.getParent();
                    }
                }
            } catch (Throwable ignored) {
                isInside = res.containsLoc(p.getLocation());
            }
            if (isInside) {
                inside.add(p);
            }
        }
        return inside;
    }

    // ==================== 4. 全服領地統計儀表板 ====================

    public void openStatsGui(Player player, boolean resadmin) {
        boolean effAdmin = effectiveAdmin(player, resadmin);
        if (!checkCommandPerm(player, "residence.command.stats", effAdmin))
            return;
        CMIGui gui = buildStatsGui(player, effAdmin);
        if (gui != null) {
            gui.open();
        }
    }

    public CMIGui buildStatsGui(Player player, boolean resadmin) {
        if (player == null)
            return null;
        Map<String, ClaimedResidence> all = plugin.getResidenceManager().getResidences();
        int totalTopRes = all.size();
        int totalSubzones = 0;
        long totalBlocks = 0L;
        Map<String, Integer> perWorldCount = new LinkedHashMap<>();
        List<ClaimedResidence> visibleSortedBySize = new ArrayList<>();

        for (ClaimedResidence res : all.values()) {
            totalSubzones += res.getSubzonesMap().size();
            totalBlocks += res.getTotalSize();
            String w = res.getWorld() == null ? "unknown" : res.getWorld();
            perWorldCount.put(w, perWorldCount.getOrDefault(w, 0) + 1);
            if (resadmin || res.isOwner(player) || res.getPermissions().has(Flags.hidden, FlagCombo.FalseOrNone)) {
                visibleSortedBySize.add(res);
            }
        }
        visibleSortedBySize.sort(Comparator.comparingLong(ClaimedResidence::getTotalSize).reversed());

        int indexedChunks = plugin.getResidenceManager().getTotalIndexedChunks();
        boolean dbEnabled = plugin.getDatabaseStorageManager() != null && plugin.getDatabaseStorageManager().isInitialized();
        boolean redisConnected = plugin.getRedisSyncBus() != null && plugin.getRedisSyncBus().isConnected();

        CMIGui gui = new CMIGui(player);
        gui.setTitle("&6全服領地統計儀表板");
        gui.setInvSize(GUIRows.r6);

        gui.addButton(new CMIGuiButton(10, item(CMIMaterial.BEACON,
                "&e📊 全服領地總覽",
                Arrays.asList(
                        "&7主領地數量：&a" + NUM_FMT.format(totalTopRes),
                        "&7子領地數量：&b" + NUM_FMT.format(totalSubzones),
                        "&7受保護總方塊：&6" + NUM_FMT.format(totalBlocks) + " 格"))));

        gui.addButton(new CMIGuiButton(12, item(CMIMaterial.REDSTONE_BLOCK,
                "&a⚡ 空間索引與運行狀態",
                Arrays.asList(
                        "&7CMILib 依賴：&aStandalone（無外部依賴）",
                        "&7FastChunkGrid 索引區塊：&e" + NUM_FMT.format(indexedChunks) + " chunks",
                        "&7儲存引擎：&f" + (dbEnabled ? "MariaDB / SQL" : "YAML 檔案"),
                        "&7Redis 跨服同步：" + (redisConnected ? "&a● 已連線" : "&7○ 單機／備援")))));

        ResidencePlayer rPlayer = plugin.getPlayerManager().getResidencePlayer(player);
        int ownedCount = rPlayer != null ? rPlayer.getResAmount() : 0;
        int maxCount = rPlayer != null ? rPlayer.getMaxRes() : 0;
        gui.addButton(new CMIGuiButton(14, item(CMIMaterial.PLAYER_HEAD,
                "&b👤 個人領地統計：" + player.getName(),
                Arrays.asList(
                        "&7已擁有領地：&e" + ownedCount + " / " + maxCount,
                        "&7目前 HUD 模式：&f" + (plugin.getHudManager() != null
                                ? plugin.getHudManager().getMode(player.getUniqueId()).getDisplayName()
                                : ResidenceHudManager.HudMode.OFF.getDisplayName())))));

        List<String> worldLore = new ArrayList<>();
        if (perWorldCount.isEmpty()) {
            worldLore.add("&7尚無世界資料");
        } else {
            for (Map.Entry<String, Integer> e : perWorldCount.entrySet()) {
                worldLore.add("&7" + e.getKey() + "：&e" + e.getValue() + " 個領地");
            }
        }
        gui.addButton(new CMIGuiButton(16, item(CMIMaterial.GRASS_BLOCK, "&2🌍 各世界領地分佈", worldLore)));

        int[] topSlots = { 29, 30, 31, 32, 33 };
        for (int i = 0; i < topSlots.length; i++) {
            if (i < visibleSortedBySize.size()) {
                ClaimedResidence top = visibleSortedBySize.get(i);
                gui.addButton(new CMIGuiButton(topSlots[i], item(
                        i == 0 ? CMIMaterial.NETHER_STAR : CMIMaterial.GOLD_INGOT,
                        "&6#" + (i + 1) + " " + top.getName(),
                        Arrays.asList(
                                "&7領主：&f" + top.getOwner(),
                                "&7面積：&e" + NUM_FMT.format(top.getTotalSize()) + " 格",
                                "&7子領地：&b" + top.getSubzonesMap().size() + " 個"))));
            } else {
                gui.addButton(new CMIGuiButton(topSlots[i], item(CMIMaterial.GRAY_STAINED_GLASS_PANE,
                        "&8#" + (i + 1) + " 暫無資料", null)));
            }
        }

        if (resadmin || player.hasPermission("residence.command.nearby")) {
            gui.addButton(new CMIGuiButton(48, item(CMIMaterial.COMPASS,
                    "&b📡 開啟附近領地雷達",
                    Arrays.asList("&7點擊查看周圍 64 格內領地"))) {
                @Override
                public void click(GUIClickType type) {
                    openNearbyGui(player, 64, resadmin, 1);
                }
            });
        }
        if (resadmin || player.hasPermission("residence.command.hud")) {
            gui.addButton(new CMIGuiButton(50, item(CMIMaterial.NAME_TAG,
                    "&e🔔 切換即時 HUD 顯示",
                    Arrays.asList("&7在 關閉 / ActionBar / BossBar 間切換"))) {
                @Override
                public void click(GUIClickType type) {
                    if (plugin.getHudManager() != null) {
                        ResidenceHudManager.HudMode next = plugin.getHudManager().cycleMode(player);
                        player.sendMessage(CMIChatColor.translate("&a[HUD] 已切換為：&e" + next.getDisplayName()));
                    }
                    openStatsGui(player, resadmin);
                }
            });
        }

        gui.fillEmptyButtons();
        return gui;
    }

    private static ItemStack item(CMIMaterial mat, String name, List<String> lore) {
        ItemStack stack = (mat != null ? mat : CMIMaterial.STONE).newItemStack();
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            if (name != null) {
                meta.setDisplayName(CMIChatColor.translate(name));
            }
            if (lore != null && !lore.isEmpty()) {
                List<String> colored = new ArrayList<>(lore.size());
                for (String line : lore) {
                    colored.add(CMIChatColor.translate(line));
                }
                meta.setLore(colored);
            }
            meta.addItemFlags(ItemFlag.values());
            stack.setItemMeta(meta);
        }
        return stack;
    }
}

package com.bekvon.bukkit.residence.gui;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import com.bekvon.bukkit.residence.Residence;
import com.bekvon.bukkit.residence.compat.CMIChatColor;
import com.bekvon.bukkit.residence.compat.CMIMaterial;
import com.bekvon.bukkit.residence.compat.PageInfo;
import com.bekvon.bukkit.residence.compat.GUI.CMIGui;
import com.bekvon.bukkit.residence.compat.GUI.CMIGuiButton;
import com.bekvon.bukkit.residence.compat.GUI.GUIManager.GUIClickType;
import com.bekvon.bukkit.residence.compat.GUI.GUIManager.GUIRows;
import com.bekvon.bukkit.residence.compat.Schedulers.CMIScheduler;
import com.bekvon.bukkit.residence.containers.lm;
import com.bekvon.bukkit.residence.discord.ResidenceDiscordManager;
import com.bekvon.bukkit.residence.discord.ResidenceDiscordManager.DispatchRecord;
import com.bekvon.bukkit.residence.discord.ResidenceDiscordManager.EventType;
import com.bekvon.bukkit.residence.gui.ResidenceListGui.FilterMode;
import com.bekvon.bukkit.residence.gui.ResidenceListGui.SortMode;
import com.bekvon.bukkit.residence.protection.ClaimedResidence;
import com.bekvon.bukkit.residence.protection.FlagPermissions.FlagState;
import com.bekvon.bukkit.residence.protection.FlagSnapshotManager;
import com.bekvon.bukkit.residence.protection.FlagSnapshotManager.FlagDiffEntry;
import com.bekvon.bukkit.residence.protection.ResidenceLockdownManager.LockdownRecord;
import com.bekvon.bukkit.residence.utils.ResidenceLagScanner;
import com.bekvon.bukkit.residence.utils.ResidenceLagScanner.LagReport;
import com.bekvon.bukkit.residence.utils.ResidenceLagScanner.ResidenceHeatEntry;
import com.bekvon.bukkit.residence.utils.ResidenceLagScanner.Severity;

/**
 * 管理員進階工具 GUI 中心：
 * 1) DiscordSRV 連動控制台
 * 2) 領地效能與負載熱點掃描器
 * 3) 管理員綜合管理總台 (/res adminpanel)
 * 4) 領地緊急鎖定清單 (/res lockdown list)
 * 5) 雙領地旗標差異比對器 (/res flagdiff)
 */
public final class AdminToolsGui {

    private static final DecimalFormat DEC2 = new DecimalFormat("0.00");
    private static final DecimalFormat INT_FMT = new DecimalFormat("#,###");

    private final Residence plugin;

    public AdminToolsGui(Residence plugin) {
        this.plugin = plugin;
    }

    private boolean checkAdmin(Player player) {
        if (player == null)
            return false;
        if (plugin.getPermissionManager().isResidenceAdmin(player))
            return true;
        lm.General_AdminOnly.sendMessage(player);
        return false;
    }

    // ==================== 1. DiscordSRV 連動控制台 ====================

    public void openDiscordConsoleGui(Player player) {
        if (!checkAdmin(player))
            return;
        CMIGui gui = buildDiscordConsoleGui(player);
        if (gui != null) {
            gui.open();
        }
    }

    public CMIGui buildDiscordConsoleGui(Player player) {
        if (player == null)
            return null;
        ResidenceDiscordManager dm = plugin.getDiscordManager();
        boolean installed = dm.isDiscordSrvInstalled();
        boolean enabled = dm.isEnabled();

        CMIGui gui = new CMIGui(player);
        gui.setTitle("&5DiscordSRV 連動控制台");
        gui.setInvSize(GUIRows.r6);

        // Slot 4: 狀態總覽卡
        gui.addButton(new CMIGuiButton(4, item(
                installed ? CMIMaterial.EMERALD_BLOCK : CMIMaterial.REDSTONE_BLOCK,
                "&d📡 DiscordSRV 連線狀態",
                Arrays.asList(
                        "&7DiscordSRV 插件：" + (installed ? "&a✔ 已安裝" : "&c✖ 未安裝（離線模擬紀錄）"),
                        "&7整合總開關：" + (enabled ? "&a✔ 啟用中" : "&c✖ 已停用"),
                        "&7公開通知頻道：&e#" + plugin.getConfigManager().getDiscordChannel(),
                        "&7管理警報頻道：&e#" + plugin.getConfigManager().getDiscordAdminChannel(),
                        "&7累計派送：&a" + dm.getSentCount() + " 成功 &8/ &c" + dm.getFailedCount() + " 失敗",
                        "",
                        "&e點擊切換總開關"))) {
            @Override
            public void click(GUIClickType type) {
                if (!checkAdmin(player)) {
                    player.closeInventory();
                    return;
                }
                dm.setEnabled(!dm.isEnabled());
                openDiscordConsoleGui(player);
            }
        });

        // Row 3 (slots 19..25): 6 事件開關 + 私訊 DM 開關
        EventType[] types = EventType.values();
        CMIMaterial[] typeMats = {
                CMIMaterial.GRASS_BLOCK, CMIMaterial.BARRIER, CMIMaterial.NAME_TAG,
                CMIMaterial.IRON_SWORD, CMIMaterial.REDSTONE, CMIMaterial.ANVIL
        };
        for (int i = 0; i < types.length; i++) {
            final EventType et = types[i];
            boolean on = dm.isEventEnabled(et);
            gui.addButton(new CMIGuiButton(19 + i, item(
                    typeMats[i],
                    (on ? "&a✔ " : "&c✖ ") + et.getDisplayName(),
                    Arrays.asList(
                            "&7事件代碼：&f" + et.getKey(),
                            "&7目前狀態：" + (on ? "&a啟用" : "&c停用"),
                            "&e點擊即時切換"))) {
                @Override
                public void click(GUIClickType type) {
                    if (!checkAdmin(player)) {
                        player.closeInventory();
                        return;
                    }
                    dm.toggleEvent(et);
                    openDiscordConsoleGui(player);
                }
            });
        }

        boolean dmOn = dm.isDmEnabled();
        gui.addButton(new CMIGuiButton(25, item(
                dmOn ? CMIMaterial.PAPER : CMIMaterial.GRAY_DYE,
                (dmOn ? "&a✔ " : "&c✖ ") + "綁定玩家私訊 (DM)",
                Arrays.asList(
                        "&7突襲、權限轉移與領地鎖定時私訊領主",
                        "&7目前狀態：" + (dmOn ? "&a啟用" : "&c停用"),
                        "&e點擊切換私訊通知"))) {
            @Override
            public void click(GUIClickType type) {
                if (!checkAdmin(player)) {
                    player.closeInventory();
                    return;
                }
                dm.setDmEnabled(!dm.isDmEnabled());
                openDiscordConsoleGui(player);
            }
        });

        // Slot 31: 最近派送紀錄卡
        List<DispatchRecord> history = dm.getRecentDispatches();
        List<String> histLore = new ArrayList<>();
        if (history.isEmpty()) {
            histLore.add("&7尚無推播紀錄");
        } else {
            SimpleDateFormat fmt = new SimpleDateFormat("HH:mm:ss");
            int start = Math.max(0, history.size() - 6);
            for (int i = history.size() - 1; i >= start; i--) {
                DispatchRecord r = history.get(i);
                histLore.add((r.isDelivered() ? "&a✔ " : "&e○ ") + "&7[" + fmt.format(new Date(r.getTimestampMs()))
                        + "] &f" + r.getTarget() + " &8- &7" + r.getNote());
            }
        }
        gui.addButton(new CMIGuiButton(31, item(CMIMaterial.BOOK, "&b📜 最近 Discord 派送紀錄", histLore)));

        // Row 6: 發送測試通知 & 返回總台
        gui.addButton(new CMIGuiButton(49, item(CMIMaterial.BELL,
                "&a🔔 發送測試 Embed 通知",
                Arrays.asList("&7向頻道 #" + plugin.getConfigManager().getDiscordChannel() + " 發送測試訊息"))) {
            @Override
            public void click(GUIClickType type) {
                if (!checkAdmin(player)) {
                    player.closeInventory();
                    return;
                }
                String msg = dm.sendTestMessage(player, null);
                player.sendMessage(CMIChatColor.translate("&d[Discord] " + msg));
                openDiscordConsoleGui(player);
            }
        });

        gui.addButton(new CMIGuiButton(45, item(CMIMaterial.ARROW, "&e« 返回管理員總台", null)) {
            @Override
            public void click(GUIClickType type) {
                openAdminPanelGui(player);
            }
        });

        gui.fillEmptyButtons();
        return gui;
    }

    // ==================== 2. 領地負載熱點掃描器 ====================

    public void openLagCheckAsync(Player player, String worldFilter) {
        if (!checkAdmin(player))
            return;
        player.sendMessage(CMIChatColor.translate("&e[LagCheck] 正在非同步掃描已載入區塊中的領地負載熱點..."));
        ResidenceLagScanner.scanLoadedChunksAsync(plugin, worldFilter).thenAccept(report -> {
            if (plugin.isEnabled()) {
                CMIScheduler.runAtEntity(plugin, player, () -> {
                    if (player.isOnline() && checkAdmin(player)) {
                        CMIGui gui = buildLagCheckGui(player, report, 1);
                        if (gui != null)
                            gui.open();
                    }
                });
            }
        });
    }

    public CMIGui buildLagCheckGui(Player player, LagReport report, int page) {
        if (player == null || report == null)
            return null;
        List<ResidenceHeatEntry> entries = report.getEntries();
        PageInfo pi = new PageInfo(36, entries.size(), Math.max(1, page));

        CMIGui gui = new CMIGui(player) {
            @Override
            public void pageChange(int newPage) {
                if (checkAdmin(player)) {
                    CMIGui next = buildLagCheckGui(player, report, newPage);
                    if (next != null)
                        next.open();
                }
            }
        };
        gui.setTitle("&c領地負載熱點掃描 &8[" + entries.size() + " 筆 · " + report.getScanDurationMs() + "ms]");
        gui.setInvSize(GUIRows.r6);

        gui.addButton(new CMIGuiButton(4, item(CMIMaterial.CLOCK,
                "&e⚡ 伺服器即時效能與掃描總覽",
                Arrays.asList(
                        "&7TPS (1m/5m/15m)：&a" + DEC2.format(report.getTps1m()) + " / "
                                + DEC2.format(report.getTps5m()) + " / " + DEC2.format(report.getTps15m()),
                        "&7平均 MSPT：&e" + DEC2.format(report.getMspt()) + " ms",
                        "&7記憶體使用：&b" + report.getUsedMemoryMb() + " / " + report.getMaxMemoryMb() + " MB",
                        "&7掃描已載入區塊：&f" + INT_FMT.format(report.getLoadedChunks()) + " chunks（耗時 " + report.getScanDurationMs() + "ms）"))));

        if (entries.isEmpty()) {
            gui.addButton(new CMIGuiButton(22, item(CMIMaterial.LIME_CONCRETE,
                    "&a✔ 已載入區塊內沒有高負載領地",
                    Arrays.asList("&7未發現漏斗、生電箱或實體異常集中之領地"))));
        } else {
            int slot = 9;
            for (ResidenceHeatEntry e : entries) {
                if (pi.isContinue()) continue;
                if (pi.isBreak()) break;

                CMIMaterial mat = e.getSeverity() == Severity.CRITICAL ? CMIMaterial.RED_CONCRETE
                        : (e.getSeverity() == Severity.WARN ? CMIMaterial.YELLOW_CONCRETE : CMIMaterial.LIME_CONCRETE);
                List<String> lore = new ArrayList<>();
                lore.add("&7領主：&f" + e.getOwner() + " &8| &7世界：&f" + e.getWorld());
                lore.add("&7熱度評分：" + e.getSeverity().getColor() + e.getHeatScore() + " (" + e.getSeverity().getLabel() + ")");
                lore.add("&7方塊實體：&e漏斗 " + e.getHoppers() + " &7| 箱桶 " + e.getContainers()
                        + " | 熔爐 " + e.getFurnaces() + " | 刷怪籠 " + e.getSpawners());
                lore.add("&7生物實體：&b村民 " + e.getVillagers() + " &7| 動物 " + e.getAnimals()
                        + " | 怪物 " + e.getMonsters() + " | 礦車 " + e.getMinecarts());
                lore.add("&7掉落物：&c" + e.getDroppedItems() + " &7| 展示框/盔甲座：" + e.getFramesAndStands());
                lore.add("");
                lore.add("&e左鍵 &7傳送前往  &b右鍵 &7開啟診斷儀  &cShift+左鍵 &7清理掉落物");

                final String resName = e.getResName();
                gui.addButton(new CMIGuiButton(slot++, item(mat, e.getSeverity().getColor() + resName, lore)) {
                    @Override
                    public void click(GUIClickType type) {
                        if (!checkAdmin(player)) {
                            player.closeInventory();
                            return;
                        }
                        ClaimedResidence live = plugin.getResidenceManager().getByName(resName);
                        if (live == null) {
                            lm.Invalid_Residence.sendMessage(player);
                            return;
                        }
                        if (type == GUIClickType.Right) {
                            plugin.getToolkitGui().openDiagnoseGui(player, live, null, true,
                                    () -> openLagCheckAsync(player, null));
                            return;
                        }
                        if (type == GUIClickType.LeftShift) {
                            ResidenceLagScanner.clearDroppedItemsInResidence(plugin, live).thenAccept(removed ->
                                    CMIScheduler.runAtEntity(plugin, player, () -> {
                                        player.sendMessage(CMIChatColor.translate("&a[LagCheck] 已清理 &6" + resName + " &a內 &e" + removed + " &a個掉落物。"));
                                        openLagCheckAsync(player, null);
                                    }));
                            return;
                        }
                        player.closeInventory();
                        live.tpToResidence(player, player, true);
                    }
                });
            }
        }

        gui.addButton(new CMIGuiButton(45, item(CMIMaterial.ARROW, "&e« 返回管理員總台", null)) {
            @Override
            public void click(GUIClickType type) {
                openAdminPanelGui(player);
            }
        });
        gui.addButton(new CMIGuiButton(48, item(CMIMaterial.COMPASS, "&a🔄 重新掃描全服熱點",
                Arrays.asList("&7重新掃描已載入區塊並更新排行"))) {
            @Override
            public void click(GUIClickType type) {
                openLagCheckAsync(player, null);
            }
        });
        gui.addButton(new CMIGuiButton(50, item(CMIMaterial.BELL, "&d📣 推播警報至 Discord",
                Arrays.asList("&7將本次熱點報告送至管理員 Discord 頻道"))) {
            @Override
            public void click(GUIClickType type) {
                if (!checkAdmin(player)) {
                    player.closeInventory();
                    return;
                }
                plugin.getDiscordManager().sendLagAlert(report);
                player.sendMessage(CMIChatColor.translate("&d[Discord] 已排程發送負載熱點警報。"));
            }
        });

        gui.addPagination(pi);
        gui.fillEmptyButtons();
        return gui;
    }

    // ==================== 3. 管理員綜合管理總台 ====================

    public void openAdminPanelGui(Player player) {
        if (!checkAdmin(player))
            return;
        CMIGui gui = buildAdminPanelGui(player);
        if (gui != null) {
            gui.open();
        }
    }

    public CMIGui buildAdminPanelGui(Player player) {
        if (player == null)
            return null;
        CMIGui gui = new CMIGui(player);
        gui.setTitle("&4管理員綜合管理總台");
        gui.setInvSize(GUIRows.r6);

        int resCount = plugin.getResidenceManager().getResidences().size();
        int lockedCount = plugin.getLockdownManager().getLockedResidences().size();

        gui.addButton(new CMIGuiButton(4, item(CMIMaterial.NETHER_STAR,
                "&4🛡 Residence 管理員控制台",
                Arrays.asList(
                        "&7全服主領地：&e" + INT_FMT.format(resCount) + " 個",
                        "&7目前緊急鎖定：&c" + lockedCount + " 個",
                        "&7DiscordSRV：" + (plugin.getDiscordManager().isDiscordSrvInstalled() ? "&a已連線" : "&7未安裝"),
                        "&7核心架構：&aStandalone（無 CMILib）"))));

        // Row 2: 監控與外部整合
        gui.addButton(new CMIGuiButton(10, item(CMIMaterial.REDSTONE_BLOCK,
                "&c🔥 負載熱點掃描器",
                Arrays.asList("&7掃描已載入區塊內的漏斗、生物與掉落物熱點"))) {
            @Override
            public void click(GUIClickType type) {
                openLagCheckAsync(player, null);
            }
        });
        gui.addButton(new CMIGuiButton(12, item(CMIMaterial.BELL,
                "&5📡 DiscordSRV 控制台",
                Arrays.asList("&7管理事件開關、查看派送紀錄、發送測試通知"))) {
            @Override
            public void click(GUIClickType type) {
                openDiscordConsoleGui(player);
            }
        });
        gui.addButton(new CMIGuiButton(14, item(CMIMaterial.BEACON,
                "&6📊 全服領地統計儀表板",
                Arrays.asList("&7查看空間索引、儲存引擎、世界分佈與排行"))) {
            @Override
            public void click(GUIClickType type) {
                plugin.getToolkitGui().openStatsGui(player, true);
            }
        });
        gui.addButton(new CMIGuiButton(16, item(CMIMaterial.COMPASS,
                "&b📡 附近領地雷達",
                Arrays.asList("&7含隱藏領地的管理員全覽雷達"))) {
            @Override
            public void click(GUIClickType type) {
                plugin.getToolkitGui().openNearbyGui(player, 128, true, 1);
            }
        });

        // Row 4: 批次與安全處理
        gui.addButton(new CMIGuiButton(28, item(CMIMaterial.CHEST,
                "&e📦 批次領地管理選單",
                Arrays.asList("&7跨領地批次套用旗標或清理暫管領地"))) {
            @Override
            public void click(GUIClickType type) {
                if (!checkAdmin(player)) {
                    player.closeInventory();
                    return;
                }
                plugin.getResidenceListGui().openBatchBrowser(player, FilterMode.ALL, SortMode.DEFAULT, null, true, 1);
            }
        });
        gui.addButton(new CMIGuiButton(30, item(CMIMaterial.IRON_DOOR,
                "&c🔒 緊急鎖定管理中心 &7(" + lockedCount + ")",
                Arrays.asList("&7檢視所有鎖定中領地並一鍵解鎖還原"))) {
            @Override
            public void click(GUIClickType type) {
                openLockdownListGui(player, 1);
            }
        });
        gui.addButton(new CMIGuiButton(32, item(CMIMaterial.SPYGLASS,
                "&a🩺 腳下領地安全體檢",
                Arrays.asList("&7立即診斷目前所在領地並修復漏洞"))) {
            @Override
            public void click(GUIClickType type) {
                ClaimedResidence cur = plugin.getResidenceManager().getByLoc(player.getLocation());
                if (cur == null) {
                    lm.Invalid_Residence.sendMessage(player);
                    return;
                }
                plugin.getToolkitGui().openDiagnoseGui(player, cur, null, true, () -> openAdminPanelGui(player));
            }
        });
        gui.addButton(new CMIGuiButton(34, item(CMIMaterial.WRITABLE_BOOK,
                "&d🔍 切換稽核檢查器",
                Arrays.asList("&7執行 /res co inspect 快速查核方塊領地變更"))) {
            @Override
            public void click(GUIClickType type) {
                player.closeInventory();
                player.performCommand("resadmin co inspect");
            }
        });

        // Row 6: 系統維護快捷
        gui.addButton(new CMIGuiButton(48, item(CMIMaterial.ANVIL,
                "&a💾 立即存檔所有領地資料",
                Arrays.asList("&7執行 /resadmin save"))) {
            @Override
            public void click(GUIClickType type) {
                if (!checkAdmin(player)) {
                    player.closeInventory();
                    return;
                }
                player.closeInventory();
                Bukkit.dispatchCommand(player, "resadmin save");
            }
        });
        gui.addButton(new CMIGuiButton(50, item(CMIMaterial.REPEATER,
                "&e♻ 重新載入設定檔",
                Arrays.asList("&7執行 /resadmin reload config"))) {
            @Override
            public void click(GUIClickType type) {
                if (!checkAdmin(player)) {
                    player.closeInventory();
                    return;
                }
                player.closeInventory();
                Bukkit.dispatchCommand(player, "resadmin reload config");
            }
        });

        gui.fillEmptyButtons();
        return gui;
    }

    // ==================== 4. 緊急鎖定管理中心 ====================

    public void openLockdownListGui(Player player, int page) {
        if (!checkAdmin(player))
            return;
        CMIGui gui = buildLockdownListGui(player, page);
        if (gui != null) {
            gui.open();
        }
    }

    public CMIGui buildLockdownListGui(Player player, int page) {
        if (player == null)
            return null;
        List<LockdownRecord> list = plugin.getLockdownManager().getLockedResidences();
        PageInfo pi = new PageInfo(36, list.size(), Math.max(1, page));

        CMIGui gui = new CMIGui(player) {
            @Override
            public void pageChange(int newPage) {
                openLockdownListGui(player, newPage);
            }
        };
        gui.setTitle("&c緊急鎖定管理中心 &8[" + list.size() + " 筆]");
        gui.setInvSize(GUIRows.r6);

        gui.addButton(new CMIGuiButton(4, item(CMIMaterial.IRON_DOOR,
                "&c🔒 領地緊急鎖定清單",
                Arrays.asList(
                        "&7目前鎖定數量：&c" + list.size(),
                        "&7左鍵：立即解鎖並還原原旗標",
                        "&7右鍵：傳送至該領地"))));

        if (list.isEmpty()) {
            gui.addButton(new CMIGuiButton(22, item(CMIMaterial.LIME_CONCRETE,
                    "&a目前沒有鎖定中的領地",
                    Arrays.asList("&7可點擊下方按鈕鎖定腳下所在領地"))));
        } else {
            SimpleDateFormat fmt = new SimpleDateFormat("MM-dd HH:mm:ss");
            int slot = 9;
            for (LockdownRecord rec : list) {
                if (pi.isContinue()) continue;
                if (pi.isBreak()) break;
                final String resName = rec.getResName();
                gui.addButton(new CMIGuiButton(slot++, item(CMIMaterial.RED_CONCRETE,
                        "&c🔒 " + resName,
                        Arrays.asList(
                                "&7鎖定者：&f" + rec.getLockedBy(),
                                "&7原因：&e" + rec.getReason(),
                                "&7時間：&7" + fmt.format(new Date(rec.getLockedAtMs())),
                                "",
                                "&a左鍵 &7解除鎖定並還原旗標  &b右鍵 &7傳送"))) {
                    @Override
                    public void click(GUIClickType type) {
                        if (!checkAdmin(player)) {
                            player.closeInventory();
                            return;
                        }
                        ClaimedResidence live = plugin.getResidenceManager().getByName(resName);
                        if (live == null) {
                            lm.Invalid_Residence.sendMessage(player);
                            return;
                        }
                        if (type == GUIClickType.Right) {
                            player.closeInventory();
                            live.tpToResidence(player, player, true);
                            return;
                        }
                        if (plugin.getLockdownManager().unlock(live, player)) {
                            player.sendMessage(CMIChatColor.translate("&a[鎖定管理] 已解除 &6" + resName + " &a的鎖定並還原旗標。"));
                        }
                        openLockdownListGui(player, pi.getCurrentPage());
                    }
                });
            }
        }

        gui.addButton(new CMIGuiButton(45, item(CMIMaterial.ARROW, "&e« 返回管理員總台", null)) {
            @Override
            public void click(GUIClickType type) {
                openAdminPanelGui(player);
            }
        });
        gui.addButton(new CMIGuiButton(49, item(CMIMaterial.BARRIER,
                "&c🔒 緊急鎖定腳下領地",
                Arrays.asList("&7鎖定目前所在領地並請離非信任訪客"))) {
            @Override
            public void click(GUIClickType type) {
                if (!checkAdmin(player)) {
                    player.closeInventory();
                    return;
                }
                ClaimedResidence cur = plugin.getResidenceManager().getByLoc(player.getLocation());
                if (cur == null) {
                    lm.Invalid_Residence.sendMessage(player);
                    return;
                }
                if (plugin.getLockdownManager().lock(cur, player, "管理員透過控制台鎖定", true)) {
                    player.sendMessage(CMIChatColor.translate("&c[鎖定管理] 已鎖定領地 &6" + cur.getName()));
                } else {
                    player.sendMessage(CMIChatColor.translate("&e[鎖定管理] 領地 &6" + cur.getName() + " &e已在鎖定狀態中。"));
                }
                openLockdownListGui(player, 1);
            }
        });

        gui.addPagination(pi);
        gui.fillEmptyButtons();
        return gui;
    }

    // ==================== 5. 雙領地旗標差異比對器 ====================

    public void openFlagDiffGui(Player player, ClaimedResidence a, ClaimedResidence b, int page) {
        if (player == null || a == null || b == null)
            return;
        CMIGui gui = buildFlagDiffGui(player, a, b, page);
        if (gui != null) {
            gui.open();
        }
    }

    public CMIGui buildFlagDiffGui(Player player, ClaimedResidence a, ClaimedResidence b, int page) {
        if (player == null || a == null || b == null)
            return null;
        List<FlagDiffEntry> diffs = FlagSnapshotManager.computeDiff(a, b);
        PageInfo pi = new PageInfo(36, diffs.size(), Math.max(1, page));
        final String nameA = a.getName();
        final String nameB = b.getName();

        CMIGui gui = new CMIGui(player) {
            @Override
            public void pageChange(int newPage) {
                ClaimedResidence la = plugin.getResidenceManager().getByName(nameA);
                ClaimedResidence lb = plugin.getResidenceManager().getByName(nameB);
                if (la != null && lb != null) {
                    openFlagDiffGui(player, la, lb, newPage);
                }
            }
        };
        gui.setTitle("&b旗標差異比對 &8[" + nameA + " vs " + nameB + "]");
        gui.setInvSize(GUIRows.r6);

        gui.addButton(new CMIGuiButton(4, item(CMIMaterial.COMPARATOR,
                "&b⚖ 領地旗標差異比對",
                Arrays.asList(
                        "&7領地 A：&6" + nameA,
                        "&7領地 B：&e" + nameB,
                        "&7差異旗標數量：&c" + diffs.size() + " 項",
                        "&e左鍵 &7將 A 的設定同步到 B  &b右鍵 &7將 B 同步到 A"))));

        if (diffs.isEmpty()) {
            gui.addButton(new CMIGuiButton(22, item(CMIMaterial.LIME_CONCRETE,
                    "&a✔ 兩塊領地的區域旗標完全一致",
                    Arrays.asList("&7沒有任何差異項目"))));
        } else {
            int slot = 9;
            for (FlagDiffEntry diff : diffs) {
                if (pi.isContinue()) continue;
                if (pi.isBreak()) break;
                final String flagName = diff.getFlagName();
                final Boolean valA = diff.getValueA();
                final Boolean valB = diff.getValueB();

                gui.addButton(new CMIGuiButton(slot++, item(CMIMaterial.WRITABLE_BOOK,
                        "&e" + flagName,
                        Arrays.asList(
                                "&7" + nameA + "：" + formatFlagValue(valA),
                                "&7" + nameB + "：" + formatFlagValue(valB),
                                "",
                                "&e左鍵 &7套用 A → B  &b右鍵 &7套用 B → A"))) {
                    @Override
                    public void click(GUIClickType type) {
                        ClaimedResidence la = plugin.getResidenceManager().getByName(nameA);
                        ClaimedResidence lb = plugin.getResidenceManager().getByName(nameB);
                        if (la == null || lb == null) {
                            lm.Invalid_Residence.sendMessage(player);
                            player.closeInventory();
                            return;
                        }
                        boolean isAdmin = plugin.getPermissionManager().isResidenceAdmin(player);
                        if (type == GUIClickType.Right) {
                            if (!isAdmin && !la.getPermissions().hasResidencePermission(player, false)) {
                                lm.General_NoPermission.sendMessage(player);
                                return;
                            }
                            FlagState st = valB == null ? FlagState.NEITHER : (valB ? FlagState.TRUE : FlagState.FALSE);
                            la.getPermissions().setFlag(player, flagName, st, isAdmin, false);
                        } else {
                            if (!isAdmin && !lb.getPermissions().hasResidencePermission(player, false)) {
                                lm.General_NoPermission.sendMessage(player);
                                return;
                            }
                            FlagState st = valA == null ? FlagState.NEITHER : (valA ? FlagState.TRUE : FlagState.FALSE);
                            lb.getPermissions().setFlag(player, flagName, st, isAdmin, false);
                        }
                        openFlagDiffGui(player, la, lb, pi.getCurrentPage());
                    }
                });
            }
        }

        gui.addPagination(pi);
        gui.fillEmptyButtons();
        return gui;
    }

    private static String formatFlagValue(Boolean val) {
        if (val == null)
            return "&7未設定 (預設)";
        return val ? "&a✔ true" : "&c✖ false";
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

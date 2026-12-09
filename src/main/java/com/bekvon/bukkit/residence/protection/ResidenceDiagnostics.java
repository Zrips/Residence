package com.bekvon.bukkit.residence.protection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import org.bukkit.entity.Player;

import com.bekvon.bukkit.residence.containers.Flags;
import com.bekvon.bukkit.residence.protection.FlagPermissions.FlagCombo;
import com.bekvon.bukkit.residence.protection.FlagPermissions.FlagState;

/**
 * 領地權限安全體檢引擎：偵測常見防禦漏洞、自動化阻斷與商業設定衝突，並支援一鍵修復。
 */
public final class ResidenceDiagnostics {

    public enum Severity {
        CRITICAL("嚴重漏洞", "&c"),
        WARN("建議調整", "&e"),
        OK("正常", "&a");

        private final String label;
        private final String color;

        Severity(String label, String color) {
            this.label = label;
            this.color = color;
        }

        public String getLabel() {
            return label;
        }

        public String getColor() {
            return color;
        }
    }

    public static final class DiagnosticItem {
        private final Severity severity;
        private final String id;
        private final String title;
        private final String detail;
        private final Flags fixFlag;
        private final FlagState fixState;
        private final boolean fixable;
        private final boolean bulkSafe;

        public DiagnosticItem(Severity severity, String id, String title, String detail,
                Flags fixFlag, FlagState fixState, boolean fixable) {
            this(severity, id, title, detail, fixFlag, fixState, fixable, fixable);
        }

        public DiagnosticItem(Severity severity, String id, String title, String detail,
                Flags fixFlag, FlagState fixState, boolean fixable, boolean bulkSafe) {
            this.severity = severity;
            this.id = id;
            this.title = title;
            this.detail = detail;
            this.fixFlag = fixFlag;
            this.fixState = fixState;
            this.fixable = fixable;
            this.bulkSafe = fixable && bulkSafe;
        }

        public Severity getSeverity() {
            return severity;
        }

        public String getId() {
            return id;
        }

        public String getTitle() {
            return title;
        }

        public String getDetail() {
            return detail;
        }

        public Flags getFixFlag() {
            return fixFlag;
        }

        public FlagState getFixState() {
            return fixState;
        }

        public boolean isFixable() {
            return fixable && fixFlag != null && fixState != null;
        }

        public boolean isBulkSafe() {
            return isFixable() && bulkSafe;
        }
    }

    public static final class PlayerPermCheck {
        private final Flags flag;
        private final boolean allowed;

        public PlayerPermCheck(Flags flag, boolean allowed) {
            this.flag = flag;
            this.allowed = allowed;
        }

        public Flags getFlag() {
            return flag;
        }

        public boolean isAllowed() {
            return allowed;
        }
    }

    private ResidenceDiagnostics() {
    }

    public static List<DiagnosticItem> analyze(ClaimedResidence res) {
        if (res == null || res.getPermissions() == null) {
            return Collections.emptyList();
        }
        ResidencePermissions perms = res.getPermissions();
        List<DiagnosticItem> items = new ArrayList<>();

        // 1. 陌生人破壞/建造/容器暴露檢查
        if (perms.has(Flags.build, FlagCombo.OnlyTrue)) {
            items.add(new DiagnosticItem(Severity.CRITICAL, "public-build",
                    "領地對陌生人開放 build",
                    "任何非信任玩家皆可放置或破壞方塊，建議改為 false 並改用 /res padd 授權特定成員。",
                    Flags.build, FlagState.FALSE, true));
        }
        if (perms.has(Flags.destroy, FlagCombo.OnlyTrue)) {
            items.add(new DiagnosticItem(Severity.CRITICAL, "public-destroy",
                    "領地對陌生人開放 destroy",
                    "陌生人可直接破壞領地內方塊。",
                    Flags.destroy, FlagState.FALSE, true));
        }
        if (perms.has(Flags.place, FlagCombo.OnlyTrue)) {
            items.add(new DiagnosticItem(Severity.CRITICAL, "public-place",
                    "領地對陌生人開放 place",
                    "陌生人可在領地內放置方塊或方塊實體。",
                    Flags.place, FlagState.FALSE, true));
        }
        if (perms.has(Flags.container, FlagCombo.OnlyTrue)) {
            items.add(new DiagnosticItem(Severity.CRITICAL, "public-container",
                    "領地對陌生人開放 container",
                    "陌生人可開啟箱子、木桶、漏斗與工作站容器。",
                    Flags.container, FlagState.FALSE, true));
        }

        // 2. 災害防護檢查
        if (perms.has(Flags.tnt, FlagCombo.OnlyTrue)) {
            items.add(new DiagnosticItem(Severity.CRITICAL, "tnt-open",
                    "TNT 爆炸防護未關閉 (tnt: true)",
                    "TNT 可炸毀領地建築。",
                    Flags.tnt, FlagState.FALSE, true));
        }
        if (perms.has(Flags.explode, FlagCombo.OnlyTrue)) {
            items.add(new DiagnosticItem(Severity.CRITICAL, "explosion-open",
                    "通用爆炸防護未關閉 (explode: true)",
                    "爆炸物可炸毀領地建築。",
                    Flags.explode, FlagState.FALSE, true));
        }
        if (perms.has(Flags.creeper, FlagCombo.OnlyTrue)) {
            items.add(new DiagnosticItem(Severity.WARN, "creeper-open",
                    "苦力怕爆炸未阻擋 (creeper: true)",
                    "苦力怕在領地內引爆時可能造成破壞。",
                    Flags.creeper, FlagState.FALSE, true));
        }
        if (perms.has(Flags.firespread, FlagCombo.OnlyTrue)) {
            items.add(new DiagnosticItem(Severity.WARN, "firespread-open",
                    "火焰蔓延已開啟 (firespread: true)",
                    "木質建築可能因火焰或雷擊延燒。",
                    Flags.firespread, FlagState.FALSE, true));
        }
        if (perms.has(Flags.pistonprotection, FlagCombo.OnlyFalse)) {
            items.add(new DiagnosticItem(Severity.WARN, "piston-cross-open",
                    "跨界活塞保護已關閉 (pistonprotection: false)",
                    "領地外活塞可能將方塊推入或拉出領地邊界。",
                    Flags.pistonprotection, FlagState.TRUE, true));
        }
        if (perms.has(Flags.flowinprotection, FlagCombo.OnlyFalse)) {
            items.add(new DiagnosticItem(Severity.WARN, "flowin-open",
                    "外部液體流入保護已關閉 (flowinprotection: false)",
                    "領地外水或岩漿可能流入領地內。",
                    Flags.flowinprotection, FlagState.TRUE, true));
        }

        // 3. 自動化裝置阻斷提醒（跨界旗標屬於邊界防護策略，僅建議手動調整而不納入一鍵批修）
        for (Flags autoFlag : Arrays.asList(
                Flags.hopper_in, Flags.hopper_out,
                Flags.hopper_cross_in, Flags.hopper_cross_out,
                Flags.dispense)) {
            if (perms.has(autoFlag, FlagCombo.OnlyFalse)) {
                boolean isCrossBorder = (autoFlag == Flags.hopper_cross_in || autoFlag == Flags.hopper_cross_out);
                items.add(new DiagnosticItem(Severity.WARN, "auto-blocked-" + autoFlag,
                        "自動化裝置受阻：" + autoFlag + " = false",
                        "漏斗、投擲器或合成器可能無法正常傳輸物品；若非刻意封鎖可恢復允許。",
                        autoFlag, FlagState.TRUE, true, !isCrossBorder));
            }
        }

        // 4. 商店 / 傳送設定衝突
        boolean isShop = perms.has(Flags.shop, FlagCombo.OnlyTrue);
        if (isShop && perms.has(Flags.tp, FlagCombo.OnlyFalse)) {
            items.add(new DiagnosticItem(Severity.WARN, "shop-tp-conflict",
                    "商店領地關閉了 tp 傳送",
                    "已標記 shop: true 但 tp: false，顧客無法透過商店清單傳送前來。",
                    Flags.tp, FlagState.TRUE, true));
        }
        if (isShop && perms.has(Flags.move, FlagCombo.OnlyFalse)) {
            items.add(new DiagnosticItem(Severity.CRITICAL, "shop-move-conflict",
                    "商店領地關閉了 move 移動",
                    "已標記 shop: true 但 move: false，顧客進入後會被阻擋或踢出。",
                    Flags.move, FlagState.TRUE, true));
        }
        if (isShop && perms.has(Flags.pvp, FlagCombo.OnlyTrue)) {
            items.add(new DiagnosticItem(Severity.CRITICAL, "shop-pvp-conflict",
                    "商店領地開啟了 PvP",
                    "公共商店開啟 PvP 易導致交易途中遭偷襲。",
                    Flags.pvp, FlagState.FALSE, true));
        }

        if (items.isEmpty()) {
            items.add(new DiagnosticItem(Severity.OK, "all-healthy",
                    "領地權限健康無異常",
                    "防破壞、災害防護、自動化傳輸與訪問設定均處於安全狀態。",
                    null, null, false));
        }
        return items;
    }

    public static List<PlayerPermCheck> analyzePlayer(ClaimedResidence res, UUID targetUuid) {
        if (res == null || res.getPermissions() == null || targetUuid == null) {
            return Collections.emptyList();
        }
        ResidencePermissions perms = res.getPermissions();
        boolean isOwner = res.isOwner(targetUuid);
        List<Flags> matrix = Arrays.asList(
                Flags.build, Flags.container, Flags.use,
                Flags.door, Flags.move, Flags.tp, Flags.pvp);
        List<PlayerPermCheck> checks = new ArrayList<>(matrix.size());
        for (Flags f : matrix) {
            boolean allowed;
            if (isOwner && f != Flags.pvp) {
                allowed = true;
            } else {
                boolean def = (f == Flags.move || f == Flags.tp || f == Flags.use || f == Flags.door);
                allowed = perms.playerHas(targetUuid, res.getWorld(), f, def);
            }
            checks.add(new PlayerPermCheck(f, allowed));
        }
        return checks;
    }

    public static boolean applyFix(ClaimedResidence res, DiagnosticItem item, Player actor, boolean resadmin) {
        if (res == null || item == null || !item.isFixable()) {
            return false;
        }
        ResidencePermissions perms = res.getPermissions();
        if (actor != null && !resadmin && !perms.hasResidencePermission(actor, false)) {
            return false;
        }
        return perms.setFlag(actor, item.getFixFlag().toString(), item.getFixState(), resadmin, false);
    }

    public static int applyAllSafeFixes(ClaimedResidence res, Player actor, boolean resadmin) {
        if (res == null) {
            return 0;
        }
        int fixed = 0;
        for (DiagnosticItem item : analyze(res)) {
            if (item.isBulkSafe() && applyFix(res, item, actor, resadmin)) {
                fixed++;
            }
        }
        return fixed;
    }
}

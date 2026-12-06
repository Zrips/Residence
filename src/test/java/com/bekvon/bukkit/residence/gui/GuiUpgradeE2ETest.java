package com.bekvon.bukkit.residence.gui;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.bekvon.bukkit.residence.ConfigManager;
import com.bekvon.bukkit.residence.containers.Flags;
import com.bekvon.bukkit.residence.containers.lm;
import com.bekvon.bukkit.residence.crossserver.RemoteResidenceEntry;
import com.bekvon.bukkit.residence.gui.ResidenceListGui.FilterMode;
import com.bekvon.bukkit.residence.gui.ResidenceListGui.SortMode;
import com.bekvon.bukkit.residence.protection.ClaimedResidence;
import com.bekvon.bukkit.residence.protection.SharedAccessPolicy;
import com.bekvon.bukkit.residence.protection.SharedAccessPolicy.MemberRole;
import com.bekvon.bukkit.residence.storage.DatabaseStorageManager;
import com.bekvon.bukkit.residence.storage.StorageType;
import com.bekvon.bukkit.residence.text.help.InformationPager;
import com.bekvon.bukkit.residence.text.help.InformationPager.TextListItem;

/**
 * 權限旗標 GUI、成員角色管理、跨服授權領地瀏覽、預設可 TP 過濾、關鍵字搜尋與繁中語系的端到端（E2E）測試。
 */
class GuiUpgradeE2ETest {

    private static final UUID OWNER_A = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID OWNER_B = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID FRIEND_U = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID BLOCKED_U = UUID.fromString("44444444-4444-4444-4444-444444444444");

    @Test
    void e2eCrossServerSqliteMigrationSharedHiddenPinRevocationTpFilterAndSearch(@TempDir Path tempDir) throws Exception {
        File dbFile = tempDir.resolve("e2e_cross_server.db").toFile();

        // 1. 先模擬舊版不含 shared_uuids 欄位的 residence_index 表，驗證自動冪等遷移
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());
                Statement st = conn.createStatement()) {
            st.executeUpdate("CREATE TABLE res_residence_index ("
                    + "server_name VARCHAR(64) NOT NULL,"
                    + "res_key VARCHAR(128) NOT NULL,"
                    + "res_name VARCHAR(128) NOT NULL,"
                    + "res_uuid VARCHAR(36),"
                    + "world_name VARCHAR(128) NOT NULL,"
                    + "owner_uuid VARCHAR(36),"
                    + "owner_name VARCHAR(64) NOT NULL,"
                    + "tp_x DOUBLE PRECISION NOT NULL,"
                    + "tp_y DOUBLE PRECISION NOT NULL,"
                    + "tp_z DOUBLE PRECISION NOT NULL,"
                    + "tp_yaw REAL NOT NULL,"
                    + "tp_pitch REAL NOT NULL,"
                    + "hidden SMALLINT NOT NULL,"
                    + "tp_public SMALLINT NOT NULL,"
                    + "listed SMALLINT NOT NULL,"
                    + "alias VARCHAR(128),"
                    + "description VARCHAR(512),"
                    + "icon VARCHAR(64),"
                    + "likes INT NOT NULL DEFAULT 0,"
                    + "create_time BIGINT NOT NULL,"
                    + "updated_at BIGINT NOT NULL,"
                    + "PRIMARY KEY (server_name, res_key))");
        }

        DatabaseStorageManager storage = new DatabaseStorageManager(
                StorageType.SQLITE, tempDir.toFile(), "e2e_cross_server.db",
                "", 0, "", "", "", "res_", "");
        storage.initialize();

        // 2. 分流 survival-1 上傳 3 筆領地索引：
        //    - PublicShop: 公開可傳送
        //    - PrivateVault: 私人不可傳送（未授權給任何人）
        //    - HiddenBase: hidden=true, tpPublic=false，但授權給 FRIEND_U
        RemoteResidenceEntry publicShop = new RemoteResidenceEntry(
                "survival-1", "publicshop", "PublicShop", UUID.randomUUID(), "world",
                OWNER_A, "Alice", 10, 64, 10, 0f, 0f,
                false, true, true, "大廳商店街", "歡迎來買東西", "EMERALD", 12, 1_700_000_000_000L, false);

        RemoteResidenceEntry privateVault = new RemoteResidenceEntry(
                "survival-1", "privatevault", "PrivateVault", UUID.randomUUID(), "world",
                OWNER_B, "Bob", 100, 64, 100, 0f, 0f,
                false, false, true, "波波金庫", "非請勿入", "IRON_DOOR", 1, 1_700_100_000_000L, false);

        RemoteResidenceEntry hiddenBase = new RemoteResidenceEntry(
                "survival-1", "hiddenbase", "HiddenBase", UUID.randomUUID(), "world_nether",
                OWNER_A, "Alice", -50, 70, -50, 0f, 0f,
                true, false, true, "秘密基地", "只給朋友進來", "NETHER_STAR", 3, 1_700_200_000_000L, false,
                Collections.singleton(FRIEND_U));

        storage.syncLocalServerIndex("survival-1", Arrays.asList(publicShop, privateVault, hiddenBase));

        // 3. 從另一個分流 survival-2 讀取全服索引並執行瀏覽查詢
        List<RemoteResidenceEntry> indexed = storage.fetchAllIndexedResidences("survival-2");
        assertEquals(3, indexed.size());

        Set<String> friendPins = new HashSet<>();
        Map<UUID, Long> lastSeenMap = new HashMap<>();
        lastSeenMap.put(OWNER_A, 1_750_000_000_000L);
        lastSeenMap.put(OWNER_B, 1_760_000_000_000L); // Bob 較晚近活躍

        // 3a. ALL 分頁預設 tpOnly=true：只看得到 PublicShop（PrivateVault 不可 TP、HiddenBase 為 hidden）
        List<RemoteResidenceEntry> defaultPublic = ResidenceBrowserQuery.filterAndSort(
                indexed, FRIEND_U, FilterMode.ALL, SortMode.DEFAULT, null, null, false,
                true, null, false, true,
                e -> friendPins.contains(e.getQualifiedKey()), e -> false, e -> null,
                RemoteResidenceEntry::getLikes, e -> lastSeenMap.getOrDefault(e.getOwnerUuid(), 0L));
        assertEquals(1, defaultPublic.size());
        assertEquals("PublicShop", defaultPublic.get(0).getResName());

        // 3b. ALL 分頁關閉 tpOnly=false：看得到 PublicShop 與 PrivateVault（仍看不到 hidden）
        List<RemoteResidenceEntry> allWithNonTp = ResidenceBrowserQuery.filterAndSort(
                indexed, FRIEND_U, FilterMode.ALL, SortMode.NEWEST, null, null, false,
                false, null, false, true,
                e -> friendPins.contains(e.getQualifiedKey()), e -> false, e -> null,
                RemoteResidenceEntry::getLikes, e -> lastSeenMap.getOrDefault(e.getOwnerUuid(), 0L));
        assertEquals(2, allWithNonTp.size());
        assertEquals("PrivateVault", allWithNonTp.get(0).getResName()); // NEWEST 排序

        // 3c. SHARED 分頁（授權給我）：FRIEND_U 看得到 HiddenBase，BLOCKED_U 看不到任何領地
        List<RemoteResidenceEntry> friendShared = ResidenceBrowserQuery.filterAndSort(
                indexed, FRIEND_U, FilterMode.SHARED, SortMode.DEFAULT, null, null, false,
                true, null, false, true,
                e -> friendPins.contains(e.getQualifiedKey()), e -> false, e -> null,
                RemoteResidenceEntry::getLikes, e -> lastSeenMap.getOrDefault(e.getOwnerUuid(), 0L));
        assertEquals(1, friendShared.size());
        assertEquals("HiddenBase", friendShared.get(0).getResName());
        assertTrue(friendShared.get(0).canViewerTeleport(FRIEND_U, false));

        List<RemoteResidenceEntry> blockedShared = ResidenceBrowserQuery.filterAndSort(
                indexed, BLOCKED_U, FilterMode.SHARED, SortMode.DEFAULT, null, null, false,
                true, null, false, true,
                e -> false, e -> false, e -> null,
                RemoteResidenceEntry::getLikes, e -> 0L);
        assertTrue(blockedShared.isEmpty());

        // 3d. 收藏 hidden 領地後可在 PINNED 看到；一旦 Alice 撤銷 FRIEND_U 權限並重新同步，PINNED 立即隱藏！
        friendPins.add(hiddenBase.getQualifiedKey());
        List<RemoteResidenceEntry> pinnedBeforeRevoke = ResidenceBrowserQuery.filterAndSort(
                indexed, FRIEND_U, FilterMode.PINNED, SortMode.DEFAULT, null, null, false,
                true, null, false, true,
                e -> friendPins.contains(e.getQualifiedKey()), e -> false, e -> null,
                RemoteResidenceEntry::getLikes, e -> 0L);
        assertEquals(1, pinnedBeforeRevoke.size());

        RemoteResidenceEntry hiddenBaseRevoked = new RemoteResidenceEntry(
                "survival-1", "hiddenbase", "HiddenBase", hiddenBase.getResUuid(), "world_nether",
                OWNER_A, "Alice", -50, 70, -50, 0f, 0f,
                true, false, true, "秘密基地", "只給朋友進來", "NETHER_STAR", 3, 1_700_200_000_000L, false,
                Collections.emptySet());
        storage.syncLocalServerIndex("survival-1", Arrays.asList(publicShop, privateVault, hiddenBaseRevoked));
        List<RemoteResidenceEntry> indexedAfterRevoke = storage.fetchAllIndexedResidences("survival-2");

        List<RemoteResidenceEntry> pinnedAfterRevoke = ResidenceBrowserQuery.filterAndSort(
                indexedAfterRevoke, FRIEND_U, FilterMode.PINNED, SortMode.DEFAULT, null, null, false,
                true, null, false, true,
                e -> friendPins.contains(e.getQualifiedKey()), e -> false, e -> null,
                RemoteResidenceEntry::getLikes, e -> 0L);
        assertTrue(pinnedAfterRevoke.isEmpty(), "Revoked friend must no longer see hidden residence in PINNED");

        // 3e. 關鍵字搜尋（中文別名／英文名／擁有者）與最近活躍排序
        List<RemoteResidenceEntry> searchHit = ResidenceBrowserQuery.filterAndSort(
                indexedAfterRevoke, FRIEND_U, FilterMode.ALL, SortMode.ACTIVE, null, null, false,
                false, "金庫", false, true,
                e -> false, e -> false, e -> null,
                RemoteResidenceEntry::getLikes, e -> lastSeenMap.getOrDefault(e.getOwnerUuid(), 0L));
        assertEquals(1, searchHit.size());
        assertEquals("PrivateVault", searchHit.get(0).getResName());

        List<RemoteResidenceEntry> activeSorted = ResidenceBrowserQuery.filterAndSort(
                indexedAfterRevoke, FRIEND_U, FilterMode.ALL, SortMode.ACTIVE, null, null, false,
                false, null, false, true,
                e -> false, e -> false, e -> null,
                RemoteResidenceEntry::getLikes, e -> lastSeenMap.getOrDefault(e.getOwnerUuid(), 0L));
        assertEquals("PrivateVault", activeSorted.get(0).getResName()); // OWNER_B 較活躍
        assertEquals("PublicShop", activeSorted.get(1).getResName());
    }

    @Test
    void verifiesSharedAccessPolicyAndRoleClassification() {
        Map<String, Boolean> privateResFlags = new HashMap<>();
        privateResFlags.put("tp", false);
        privateResFlags.put("move", true);
        privateResFlags.put("build", false);

        // 有 build:true 與 tp:true -> 有效授權、角色為 BUILDER
        Map<String, Boolean> builderFlags = new HashMap<>();
        builderFlags.put("build", true);
        builderFlags.put("tp", true);
        assertTrue(SharedAccessPolicy.isSharedAccessible(privateResFlags, builderFlags));
        assertEquals(MemberRole.BUILDER, SharedAccessPolicy.classifyMemberRole(privateResFlags, builderFlags));

        // 僅有 build:true 但領地 tp:false 且未開個人 tp -> 不可傳送，不列入授權給我
        Map<String, Boolean> noTpFlags = Collections.singletonMap("build", true);
        assertFalse(SharedAccessPolicy.isSharedAccessible(privateResFlags, noTpFlags));

        // 被設 tp:false 與 move:false 的黑名單（即使曾有遺留 use:true）-> 排除授權，歸類 BLOCKED
        Map<String, Boolean> blockedFlags = new HashMap<>();
        blockedFlags.put("use", true);
        blockedFlags.put("tp", false);
        blockedFlags.put("move", false);
        assertFalse(SharedAccessPolicy.isSharedAccessible(privateResFlags, blockedFlags));
        assertTrue(SharedAccessPolicy.isBlockedMember(blockedFlags));
        assertEquals(MemberRole.BLOCKED, SharedAccessPolicy.classifyMemberRole(privateResFlags, blockedFlags));

        // 完整信任好友 -> TRUSTED
        Map<String, Boolean> trustedFlags = new HashMap<>();
        trustedFlags.put("build", true);
        trustedFlags.put("container", true);
        trustedFlags.put("use", true);
        trustedFlags.put("tp", true);
        trustedFlags.put("move", true);
        assertTrue(SharedAccessPolicy.isSharedAccessible(privateResFlags, trustedFlags));
        assertEquals(MemberRole.TRUSTED, SharedAccessPolicy.classifyMemberRole(privateResFlags, trustedFlags));

        // 協管 -> ADMIN；鄰居 -> NEIGHBOR；訪客 -> VISITOR
        Map<String, Boolean> adminFlags = new HashMap<>(trustedFlags);
        adminFlags.put("admin", true);
        assertEquals(MemberRole.ADMIN, SharedAccessPolicy.classifyMemberRole(privateResFlags, adminFlags));

        Map<String, Boolean> neighborFlags = new HashMap<>();
        neighborFlags.put("neighbor", true);
        neighborFlags.put("tp", true);
        assertEquals(MemberRole.NEIGHBOR, SharedAccessPolicy.classifyMemberRole(privateResFlags, neighborFlags));

        Map<String, Boolean> visitorFlags = new HashMap<>();
        visitorFlags.put("move", true);
        visitorFlags.put("tp", true);
        visitorFlags.put("use", true);
        assertEquals(MemberRole.VISITOR, SharedAccessPolicy.classifyMemberRole(privateResFlags, visitorFlags));
    }

    @Test
    void verifiesFlagCategoryCoverageAndBilingualSearch() {
        for (Flags f : Flags.values()) {
            FlagCategory primary = FlagCategory.primaryCategoryOf(f.toString());
            assertNotNull(primary, "Primary category must exist for " + f);
            assertTrue(FlagCategory.matchesCategory(FlagCategory.ALL, f.toString(), false));
        }
        assertTrue(FlagCategory.matchesCategory(FlagCategory.CORE, "container", false));
        assertTrue(FlagCategory.matchesCategory(FlagCategory.MODIFIED, "pvp", true));
        assertFalse(FlagCategory.matchesCategory(FlagCategory.MODIFIED, "pvp", false));

        assertTrue(FlagCategory.matchesSearch("container", "使用容器（container）", "Allows container access", "箱子")
                || FlagCategory.matchesSearch("container", "開啟箱子容器（container）", "Allows container access", "箱子"));
        assertTrue(FlagCategory.matchesSearch("nocleanup", "永久保存／永不暫管（nocleanup）", "Prevents auto cleanup", "nocleanup"));
        assertFalse(FlagCategory.matchesSearch("pvp", "戰鬥（pvp）", "Allow pvp", "箱子"));
    }

    @Test
    void validatesAllNewGuiUpgradeKeysInChineseTwYaml() {
        File ymlFile = new File("src/main/resources/Language/ChineseTW.yml");
        assertTrue(ymlFile.isFile(), "ChineseTW.yml should exist");
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(ymlFile);

        lm[] requiredKeys = new lm[] {
                lm.Gui_Filter_Shared,
                lm.Gui_Sort_Active,
                lm.Gui_Entry_SharedBadge,
                lm.Gui_Button_TpOnly_Name,
                lm.Gui_Button_TpOnly_On,
                lm.Gui_Button_TpOnly_Off,
                lm.Gui_Button_TpOnly_Lore,
                lm.Gui_Button_Search_Name,
                lm.Gui_Button_Search_Current,
                lm.Gui_Button_Search_Lore,
                lm.Gui_Msg_BrowserSearchPrompt,
                lm.Gui_Browser_EmptyName,
                lm.Gui_Browser_EmptyLore,
                lm.Gui_Browser_Tab_Selected,
                lm.Gui_Browser_Tab_Click,
                lm.Gui_Flags_Cat_Core,
                lm.Gui_Flags_Cat_Building,
                lm.Gui_Flags_Cat_Mobs,
                lm.Gui_Flags_Cat_Environment,
                lm.Gui_Flags_Cat_Admin,
                lm.Gui_Flags_Cat_Modified,
                lm.Gui_Flags_Cat_All,
                lm.Gui_Flags_Tab_Selected,
                lm.Gui_Flags_Tab_Click,
                lm.Gui_Flags_Search_Name,
                lm.Gui_Flags_Search_Current,
                lm.Gui_Flags_Search_Lore,
                lm.Gui_Flags_Search_Prompt,
                lm.Gui_Flags_Empty_Name,
                lm.Gui_Flags_Empty_Lore,
                lm.Gui_Flags_Preset_BtnName,
                lm.Gui_Flags_Preset_BtnLore,
                lm.Gui_Flags_Preset_ResTitle,
                lm.Gui_Flags_Preset_PlayerTitle,
                lm.Gui_Flags_Preset_Applied,
                lm.Gui_Flags_Preset_ResPublicName,
                lm.Gui_Flags_Preset_ResPrivateName,
                lm.Gui_Flags_Preset_ResShopName,
                lm.Gui_Flags_Preset_ResResetName,
                lm.Gui_Members_Filter_All,
                lm.Gui_Members_Filter_Trusted,
                lm.Gui_Members_Filter_Blocked,
                lm.Gui_Members_Role_Admin,
                lm.Gui_Members_Role_Trusted,
                lm.Gui_Members_Role_Builder,
                lm.Gui_Members_Role_Neighbor,
                lm.Gui_Members_Role_Visitor,
                lm.Gui_Members_Role_Blocked,
                lm.Gui_Members_Role_Custom,
                lm.Gui_Members_RoleLine,
                lm.Gui_Members_FlagCounts,
                lm.Gui_Members_ClickManage,
                lm.Gui_Members_ClickDirectPset,
                lm.Gui_Members_Detail_Title,
                lm.Gui_Members_Detail_FineTuneName,
                lm.Gui_Members_Detail_MirrorName,
                lm.Gui_Members_Mirror_Title,
                lm.Gui_Members_Mirror_EmptyName,
                lm.Gui_Members_Mirror_Click,
                lm.Gui_Members_Mirror_Applied,
                lm.Gui_Members_Preset_TrustedName,
                lm.Gui_Members_Preset_VisitorName,
                lm.Gui_Members_Preset_AdminName,
                lm.Gui_Members_Preset_NeighborName,
                lm.Gui_Members_Preset_BlockedName,
                lm.Gui_Members_Preset_ClearName,
                lm.Gui_Members_Preset_Applied,
                lm.Residence_SharedList_Header,
                lm.Residence_SharedList_Empty,
                lm.Residence_SharedList_Line,
                lm.Residence_SharedList_OpenGui,
                lm.Residence_AlreadyExistsCrossServer,
                lm.Residence_CrossServerAmbiguous,
                lm.Residence_ListSharedShortcut,
                lm.Residence_SharedList_SubzonesBtn,
                lm.Residence_SharedList_BackMainBtn,
                lm.Residence_SharedList_SubzonesHeader,
                lm.Residence_SharedList_SubzonesEmpty,
                lm.Gui_Shared_SubzoneFolder_Name,
                lm.Gui_Shared_SubzoneFolder_Lore,
                lm.Gui_Shared_BackMain_Name,
                lm.Gui_Shared_BackMain_Lore
        };

        for (lm key : requiredKeys) {
            String path = key.getPath();
            assertTrue(yml.contains(path), "Missing ChineseTW translation for " + path);
        }
    }

    @Test
    void e2eGlobalUniqueNamesSubzoneQuotaExemptionAndPlayerGuiPrefs(@TempDir Path tempDir) throws Exception {
        DatabaseStorageManager storage = new DatabaseStorageManager(
                StorageType.SQLITE, tempDir.toFile(), "e2e_v6050.db",
                "", 0, "", "", "", "res_", "");
        storage.initialize();

        RemoteResidenceEntry topRes = new RemoteResidenceEntry(
                "survival-1", "town", "Town", UUID.randomUUID(), "world",
                OWNER_A, "Alice", 0, 64, 0, 0f, 0f,
                false, true, true, null, null, null, 0, 1_700_000_000_000L, false);
        RemoteResidenceEntry subzoneRes = new RemoteResidenceEntry(
                "survival-1", "town.shop1", "Town.Shop1", UUID.randomUUID(), "world",
                OWNER_A, "Alice", 5, 64, 5, 0f, 0f,
                false, true, true, null, null, null, 0, 1_700_000_000_000L, false,
                Collections.singleton(FRIEND_U));

        assertFalse(topRes.isSubzone());
        assertTrue(subzoneRes.isSubzone());

        storage.syncLocalServerIndex("survival-1", Arrays.asList(topRes, subzoneRes));

        // Subzone must NOT count toward owner's remote quota!
        assertEquals(1, storage.countRemoteResidencesForOwner(OWNER_A, "survival-2"));
        assertTrue(storage.reserveResidence(OWNER_A, "survival-2", "secondhome", 2));
        assertFalse(storage.reserveResidence(OWNER_A, "survival-2", "thirdhome", 2));

        // Top-level conflict detection across servers (residence_index + quota_reservations)
        assertEquals("survival-1", storage.findConflictingServerForName("TOWN", "survival-2"));
        assertNull(storage.findConflictingServerForName("town", "survival-1"));
        assertEquals("survival-2", storage.findConflictingServerForName("SecondHome", "survival-1"));
        assertNull(storage.findConflictingServerForName("town.shop1", "survival-2"));

        // Per-player GUI preferences round-trip
        PlayerGuiPrefs updated = new PlayerGuiPrefs(false, SortMode.ACTIVE, FlagCategory.MOBS);
        storage.upsertPlayerGuiPrefs(FRIEND_U, updated);
        Map<UUID, PlayerGuiPrefs> loaded = storage.loadAllPlayerGuiPrefs();
        assertTrue(loaded.containsKey(FRIEND_U));
        assertFalse(loaded.get(FRIEND_U).isTpOnly());
        assertEquals(SortMode.ACTIVE, loaded.get(FRIEND_U).getSortMode());
        assertEquals(FlagCategory.MOBS, loaded.get(FRIEND_U).getFlagCategory());

        // InformationPager unified list ordering: local first, remote second, skips subzones
        TreeMap<String, ClaimedResidence> localMap = new TreeMap<>();
        List<TextListItem> ordered = InformationPager.buildOrderedUnifiedList(
                localMap, Arrays.asList(subzoneRes, topRes), null);
        assertEquals(1, ordered.size());
        assertFalse(ordered.get(0).isLocal());
        assertEquals("Town", ordered.get(0).getRemote().getResName());
    }

    @Test
    void bankFlagAutomaticallyHidesWhenBankDisabled() {
        try {
            ConfigManager.applyGlobalFlagStates(Collections.emptySet(), false);
            assertFalse(Flags.bank.isGlobalyEnabled());
            assertTrue(Flags.build.isGlobalyEnabled());

            ConfigManager.applyGlobalFlagStates(Collections.emptySet(), true);
            assertTrue(Flags.bank.isGlobalyEnabled());

            ConfigManager.applyGlobalFlagStates(Collections.singleton(Flags.bank), true);
            assertFalse(Flags.bank.isGlobalyEnabled());
        } finally {
            ConfigManager.applyGlobalFlagStates(Collections.emptySet(), true);
        }
    }
}

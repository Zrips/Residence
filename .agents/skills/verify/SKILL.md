---
name: verify
description: Residence 專案專屬提交前驗證流程。涵蓋 Diff 範圍與紅線檢查、Maven 建置與 JUnit 測試、shaded JAR 結構檢查，以及隔離式真實 Paper / Leaf + MariaDB 11.8 + Redis 7 雙重開機冒煙驗證（無 CMILib 依賴）。
---

# Residence 專案專屬驗證流程

任何非純文件改動，在 `git commit` 前必須依序走完本流程。核心原則：**單元測試全綠不等於真實 Paper / MariaDB / Redis 環境沒壞；必須以實際打包與真實伺服器啟動日誌作為驗證證據。**

---

## Step 0｜Diff 範圍與紅線檢查

先檢查目前變更範圍：

```bash
git status --short
git diff --name-only
git diff --cached --name-only
```

- **純文件跳過條件**：若**僅修改** `*.md`、`README*`、註解或無執行影響的純文件，可跳過編譯與真實伺服器啟動，只需確認 Markdown 格式、連結與規格敘述一致。
- **專案防禦紅線（不可擅改或踩雷）**：
  1. **`pom.xml` `<version>` 自動發版**：`.github/workflows/build-and-release.yml` 在 `master`/`main` 偵測到 `pom.xml` 版本號變更時會自動建立 Tag 與 GitHub Release；非發版任務禁止擅改 `<version>`。
  2. **`plugin.yml` 循環載入紅線**：禁止將 `DiscordSRV`、`Plan`、`HuskSync`、`QuickShop-Hikari` 加入 `softdepend`（曾導致 Paper `Circular plugin loading`，見 `2e20d5d6`）。必須保留 `folia-supported: true`，且不得依賴 `CMILib`。
  3. **`Residence.java` 公開簽名反射安全**：`Residence.class.getMethod(...)` 不可在公開方法簽名直接曝露選配插件型別（如 `WorldGuardPlugin`、`WorldEditPlugin`），避免未裝選配插件時觸發 `NoClassDefFoundError`（見 `bfec59a8`）。
  4. **MariaDB Schema / 索引冪等性**：建表與建索引（`CREATE INDEX` 前須查 `information_schema`）必須支援重複開機而不噴 `ErrorPacket` 或 `SQLException`（見 `e6f74335`）。
  5. **公開 API 合約 (`api/`)**：`src/main/java/com/bekvon/bukkit/residence/api/` 為外部插件（如 Compat-Residence）依賴介面，非明確需求不可破壞既有方法簽名。
  6. **語系與旗標同步**：新增/修改旗標或指令提示時，須同步檢查 `src/main/resources/flags.yml` 與 `src/main/resources/Language/ChineseTW.yml`。
  7. **獨立禁止觸碰原則**：本專案不觸碰任何無關工作區或本機既有服務容器（如 `endercart-*`、`termsgate-*`）。

---

## Step 1｜快速靜態、單元與封裝檢查

> 本環境 `mvn` 由 `mise` 管理，請使用 `mise x maven@3.10.1 -- mvn`（若系統已有全域 `mvn` 亦可，但不得使用 `-DskipTests` 或 `-x test` 略過測試；CI 雖用 `-DskipTests` 加速發版，本地驗證必須完整跑過單元測試）。

```bash
mise x maven@3.10.1 -- mvn -B package
bash .agents/skills/verify/scripts/check-jar.sh
```

- **預期結果**：
  - `mvn -B package` exit code `0`，全部 JUnit 5 測試通過（無 Failures / Errors / Skipped），並產出 `target/Residence<version>.jar`。
  - `check-jar.sh` exit code `0`，確認：
    - `org/mariadb`、`org/postgresql`、`META-INF/versions` 未重定位條目數為 `0`。
    - `META-INF/services/java.sql.Driver` 含重定位後的 `com.bekvon.bukkit.residence.libs.mariadb.Driver` 與 `com.bekvon.bukkit.residence.libs.postgresql.Driver`。
    - `plugin.yml` 含 `folia-supported: true`、不含 `CMILib` 依賴，且 `softdepend` 不含循環載入插件。
- **開發內迴圈快速單測**（僅限修正途中快速複測，提交前仍須跑完整 `mvn -B package`）：
  ```bash
  mise x maven@3.10.1 -- mvn -B test -Dtest=<TestClassName>
  ```

---

## Step 2｜Diff 觸發路由表與 Feature Map

依 `git diff --name-only` 命中的路徑決定必跑測試與真實伺服器模式，避免無差別重跑過重流程，同時確保受影響閉環完整覆蓋：

### Diff 觸發路由表

| 命中路徑（`git diff --name-only`） | 必跑單元測試重點 | 真實 Paper 冒煙模式 |
|---|---|---|
| `src/main/java/.../protection/**` | `AutomationTransferPolicyTest`, `PerformanceBenchmarkTest`, `RangeGapPolicyTest` | `paper-smoke.sh --mode yaml` |
| `src/main/java/.../listeners/**` | `AutomationTransferPolicyTest`, `PerformanceBenchmarkTest` | `paper-smoke.sh --mode yaml` |
| `src/main/java/.../gui/**` | `GuiUpgradeE2ETest` | `paper-smoke.sh --mode yaml` |
| `src/main/java/.../commands/**`, `ConfigManager.java`, `Residence.java` | `ResidenceReflectionSafetyTest`, `GuiUpgradeE2ETest` | `paper-smoke.sh --mode yaml` |
| `src/main/java/.../storage/**`, `crossserver/**` | `RedisSyncBusTest`, `GuiUpgradeE2ETest` | **`paper-smoke.sh --mode mariadb`**（雙重開機） |
| `src/main/java/.../auction/**` | `AuctionCoreTest`, `RedisSyncBusTest` | **`paper-smoke.sh --mode mariadb`**（雙重開機） |
| `src/main/java/.../audit/**` | `AuditSystemTest` | **`paper-smoke.sh --mode mariadb`**（雙重開機） |
| `src/main/java/.../utils/**` | `PlayerActivityImporterTest` | `paper-smoke.sh --mode yaml` |
| `src/main/resources/plugin.yml`, `pom.xml` | `ResidenceReflectionSafetyTest` + `check-jar.sh` | **`paper-smoke.sh --mode mariadb`**（雙重開機） |
| `src/main/resources/flags.yml`, `Language/*.yml` | `AutomationTransferPolicyTest`, `AuditSystemTest`, `GuiUpgradeE2ETest` | `paper-smoke.sh --mode yaml` |

### 核心 Feature Map（操作與預期結果）

| 功能面向 | 驗證指令 / 檢查項目 | 預期結果 |
|---|---|---|
| 插件啟動與依賴載入 | RCON `plugins` | RCON plugins 要列出 `Residence`，而且不可列出 `CMILib`（輸出含 `CMILib` 就失敗，沒有 `Residence` 也失敗），日誌無 `Circular plugin loading` 或 `NoClassDefFoundError` |
| 核心版本與旗標查詢 | RCON `res version`、`res flags`、`res listall` | 正常回傳版本與清單，無 `Unhandled exception executing command` |
| 熱重載穩定性 | RCON `resadmin reload config`、`resreload` | 正常完成重載，無 NPE 或背景任務重複註冊異常 |
| 拍賣與稽核指令入口 | RCON `res auction`、`res co` | 指令可解析並回應（Console 提示或幫助訊息），無例外堆疊 |
| MariaDB Schema 與雙重開機 | `SHOW TABLES;` + Boot 2 日誌 | Boot 1 自動建立完整 `res_*` 資料表；Boot 2 重啟無重複索引 `ErrorPacket` 或 `SQLException` |
| Redis 即時匯流排 | Boot 1 / Boot 2 日誌 | 出現 `已連線至 Redis`，啟用即時跨服同步 |

---

## Step 3｜真實 Paper 系統啟動、Healthcheck、日誌檢查與強制清理

本專案使用 Docker 啟動完全隔離的真實 Paper `1.21.8`（`itzg/minecraft-server:java25`）。Paper 1.21.8 的冒煙驗證仍要求本機有 `CMILib-1.5.9.6.jar`，但伺服器不會載入它。搭配 `--mode yaml` 或 `--mode mariadb`（含 `mariadb:11.8` + `redis:7` 雙重開機）：

```bash
# YAML 模式（一般保護、指令、旗標、GUI、資源改動）
bash .agents/skills/verify/scripts/paper-smoke.sh --mode yaml

# MariaDB + Redis 雙重開機模式（storage / crossserver / auction / audit / pom.xml / plugin.yml 改動）
bash .agents/skills/verify/scripts/paper-smoke.sh --mode mariadb
```

- **環境隔離規則**：
  - 腳本**絕不綁定任何 host port（不使用 `-p`）**，所有指令透過 `docker exec`（`rcon-cli`、`mariadb`、`redis-cli`）與獨立 Docker bridge 網路 `res-verify-net-<RUN_ID>` 溝通。
  - 嚴禁停止、修改或連接任何既有容器（如 `endercart-*`、`termsgate-test-db`）。
  - Paper JAR 會自動快取於 `${XDG_CACHE_HOME:-$HOME/.cache}/residence-verify`，避免重複下載。
- **強制清理確認**：腳本內建 `trap cleanup EXIT INT TERM` 會自動清除 `res-verify-*` 容器、網路與 `/tmp/res-verify-*`。執行完畢後務必補跑以下檢查確認零殘留：
  ```bash
  docker ps -a --filter "name=res-verify-"
  docker network ls --filter "name=res-verify-"
  ```
  兩者皆須為空輸出（僅標題列或無輸出）。

---

## Step 4｜可選的獨立驗證者（Codex）與額度降級

若本次屬於大型重構、跨服同步／金流拍賣／資料遷移／`plugin.yml` 或權限安全相關變更，且環境具備 `codex` CLI，可請 Codex 以**唯讀不改碼**身分複驗：

- **環境隔離**：務必指定 `--tag codex`（例如 `bash .agents/skills/verify/scripts/paper-smoke.sh --mode mariadb --tag codex`），確保容器與網路名稱完全隔離。
- **唯讀提示詞範例**：
  > 請以唯讀不改碼身分對 `/home/tw527e/Projects/Residence` 執行驗證：檢查 `git diff` 是否觸及 `plugin.yml` / `api/` / `pom.xml` 紅線，執行 `mise x maven@3.10.1 -- mvn -B package`、`bash .agents/skills/verify/scripts/check-jar.sh`，並依 diff 路由執行 `bash .agents/skills/verify/scripts/paper-smoke.sh --mode mariadb --tag codex`。只回報指令輸出、日誌結果與發現的問題，禁止修改任何檔案。
- **額度不足自動降級**：若 Codex 回報額度用盡（quota / credits exhausted）或未登入，**不重試、不阻塞提交**，在結果記為 `codex-verify: skipped (quota)`，由主 Agent 完整走完 Step 1～3 並附齊證據即可。

---

## Step 5｜止損、防作弊規則與證據輸出格式

### 防作弊與止損規則
- **禁止修改考卷**：嚴禁為了讓驗證通過而放寬 JUnit 斷言、加入 `@Disabled`、在 Maven 傳入 `-DskipTests`、或修改 `check-jar.sh` / `paper-smoke.sh` / 本 `SKILL.md` 的日誌錯誤過濾條件來掩蓋真問題。
- **禁止糊弄 Flaky Test**：禁止靠盲目增加 `sleep` 或無限重跑來掩蓋時序問題；非同步等待必須基於明確狀態（如 `Done (`、`mariadb-admin ping`、`redis-cli ping`）。
- **3 輪止損**：同一項檢查連續修復超過 3 輪仍失敗，立即停手並確認環境清理完畢，向使用者清楚回報：
  1. 失敗的精確指令與步驟
  2. 錯誤輸出、RCON 回應或關鍵日誌片段
  3. 已排除的原因與根因假設

### 必備證據格式（回報或 Commit 前摘要）
不接受只說「已測試、沒問題」，必須附上可核對證據：
- **Diff 範圍與紅線**：命中的檔案模組、是否觸及紅線
- **靜態、單元與 JAR 檢查**：`mise x maven@3.10.1 -- mvn -B package` exit code 與測試數（例：`38/38 passed`）、`check-jar.sh` 結果
- **真實 Paper 實測**：執行的模式（`yaml` / `mariadb`）、RCON 指令結果、MariaDB 資料表／Redis 連線狀態、日誌致命錯誤掃描結果
- **清理確認**：`docker ps -a --filter "name=res-verify-"` 與 `docker network ls --filter "name=res-verify-"` 無殘留
- **Codex 獨立複驗**：通過、發現清單，或 `skipped (原因)`

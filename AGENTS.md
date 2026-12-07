# Residence 開發與驗證規範

## 提交前強制驗證

- **非純文件改動**（任何程式碼、設定、資源檔或建置腳本異動），在 `git commit` 前須完成專案專屬 `verify` skill（[`.agents/skills/verify/SKILL.md`](.agents/skills/verify/SKILL.md)）並附上可核對的執行證據。
- 建置與單元測試：`mise x maven@3.10.1 -- mvn -B package`（禁止使用 `-DskipTests`）與 `bash .agents/skills/verify/scripts/check-jar.sh`。
- 真實伺服器冒煙：`bash .agents/skills/verify/scripts/paper-smoke.sh --mode yaml` 或 `--mode mariadb`（雙重開機驗證）。

## 開發規範與紅線

1. **語言與提交**：程式碼註解與 commit 訊息使用繁體中文。
2. **版本號保護**：非發版需求禁止修改 `pom.xml` `<version>`（推上 `master` / `main` 會透過 `.github/workflows/build-and-release.yml` 自動建立 Tag 與 GitHub Release）。
3. **`plugin.yml` 循環載入紅線**：禁止將 `DiscordSRV`、`Plan`、`HuskSync`、`QuickShop-Hikari` 加入 `src/main/resources/plugin.yml` 的 `softdepend`（會導致 Paper 循環載入），並須維持 `folia-supported: true` 與無 `CMILib` 依賴。
4. **`Residence.java` 反射安全**：主類公開方法簽名不可直接曝露選配插件型別（如 `WorldGuardPlugin`、`WorldEditPlugin`），避免未安裝選配插件時觸發 `NoClassDefFoundError`。
5. **MariaDB Schema 冪等性**：建表與建索引（`CREATE INDEX` 前須查 `information_schema`）須可重複執行，重啟不可出現 `ErrorPacket` 或 `SQLException`。
6. **公開 API 與語系同步**：不可任意破壞 `src/main/java/com/bekvon/bukkit/residence/api/` 既有公開介面；新增或調整旗標與訊息時，須同步更新 `src/main/resources/flags.yml` 與 `src/main/resources/Language/ChineseTW.yml`。
7. **測試環境隔離**：驗證容器與網路僅限 `res-verify-*` 前綴，嚴禁觸碰本機其他既有服務容器（如 `endercart-*`）。

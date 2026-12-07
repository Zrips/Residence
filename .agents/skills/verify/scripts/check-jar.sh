#!/usr/bin/env bash
set -euo pipefail

# 驗證 Residence 打包後的 shaded JAR 結構、驅動程式重定位與 plugin.yml 紅線。
REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../../.." && pwd)"
cd "$REPO_ROOT"

if [[ ! -f pom.xml ]]; then
  echo "[FAIL] 找不到 pom.xml (cwd=$REPO_ROOT)" >&2
  exit 1
fi

VERSION="$(python3 - <<'PY'
import xml.etree.ElementTree as ET
root = ET.parse("pom.xml").getroot()
ns = root.tag.split("}")[0] + "}" if root.tag.startswith("{") else ""
el = root.find(f"{ns}version")
if el is None or not el.text:
    raise SystemExit("無法從 pom.xml 解析 <version>")
print(el.text.strip())
PY
)"

JAR="target/Residence${VERSION}.jar"
if [[ ! -f "$JAR" ]]; then
  echo "[FAIL] 找不到建置產物: $JAR (請先執行 mise x maven@3.10.1 -- mvn -B package)" >&2
  exit 1
fi

echo "[INFO] 檢查 JAR: $JAR"

# 1. 檢查未重定位的 MariaDB / PostgreSQL / META-INF/versions
UNRELOCATED_LIST="$(jar tf "$JAR" | grep -E '^(org/mariadb|org/postgresql|META-INF/versions)' || true)"
UNRELOCATED_COUNT=0
if [[ -n "$UNRELOCATED_LIST" ]]; then
  UNRELOCATED_COUNT="$(printf '%s\n' "$UNRELOCATED_LIST" | wc -l | tr -d ' ')"
fi
if [[ "$UNRELOCATED_COUNT" -ne 0 ]]; then
  echo "[FAIL] 發現 $UNRELOCATED_COUNT 個未重定位或 multi-release 項目:" >&2
  printf '%s\n' "$UNRELOCATED_LIST" | head -n 20 >&2
  exit 1
fi
echo "[PASS] 無未重定位的 org/mariadb、org/postgresql 或 META-INF/versions 項目"

# 2. 檢查 META-INF/services/java.sql.Driver 是否包含重定位後的驅動程式
DRIVER_SPI="$(unzip -p "$JAR" META-INF/services/java.sql.Driver 2>/dev/null || true)"
if ! grep -q 'com\.bekvon\.bukkit\.residence\.libs\.mariadb\.Driver' <<<"$DRIVER_SPI"; then
  echo "[FAIL] META-INF/services/java.sql.Driver 缺少 com.bekvon.bukkit.residence.libs.mariadb.Driver" >&2
  exit 1
fi
if ! grep -q 'com\.bekvon\.bukkit\.residence\.libs\.postgresql\.Driver' <<<"$DRIVER_SPI"; then
  echo "[FAIL] META-INF/services/java.sql.Driver 缺少 com.bekvon.bukkit.residence.libs.postgresql.Driver" >&2
  exit 1
fi
echo "[PASS] META-INF/services/java.sql.Driver 包含重定位後的 MariaDB 與 PostgreSQL Driver"

# 3. 檢查 JAR 內的 plugin.yml 紅線
PLUGIN_YML="$(unzip -p "$JAR" plugin.yml 2>/dev/null || true)"
if [[ -z "$PLUGIN_YML" ]]; then
  echo "[FAIL] JAR 內找不到 plugin.yml" >&2
  exit 1
fi

if ! grep -Eq '^folia-supported:\s*true\b' <<<"$PLUGIN_YML"; then
  echo "[FAIL] plugin.yml 缺少 folia-supported: true" >&2
  exit 1
fi

if grep -Eq '^depend:.*\bCMILib\b' <<<"$PLUGIN_YML"; then
  echo "[FAIL] plugin.yml depend 不可包含 CMILib（已內建 compat 層）" >&2
  exit 1
fi

if jar tf "$JAR" | grep -q '^net/Zrips/CMILib/'; then
  echo "[FAIL] JAR 內不應包含外部 net/Zrips/CMILib 類別" >&2
  exit 1
fi

SOFTDEPEND_LINE="$(grep -E '^softdepend:' <<<"$PLUGIN_YML" || true)"
for FORBIDDEN in DiscordSRV Plan HuskSync QuickShop-Hikari; do
  if grep -qE "(^|[^A-Za-z0-9_-])${FORBIDDEN}([^A-Za-z0-9_-]|$)" <<<"$SOFTDEPEND_LINE"; then
    echo "[FAIL] plugin.yml softdepend 不可包含 $FORBIDDEN（會導致 Paper 循環載入）" >&2
    exit 1
  fi
done
echo "[PASS] plugin.yml 符合 folia-supported、無 CMILib 依賴與無循環 softdepend 紅線"

echo "[OK] check-jar.sh 全部檢查通過 ($JAR)"

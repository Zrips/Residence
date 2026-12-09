#!/usr/bin/env bash
set -euo pipefail

# Residence 真實 Paper 伺服器冒煙驗證腳本（支援 yaml 與 mariadb+redis 雙重開機模式）。
# 完全隔離：不使用 host port (-p)，所有容器與網路皆以 res-verify-<RUN_ID> 命名並於結束時強制清理。

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../../.." && pwd)"
cd "$REPO_ROOT"

MODE="yaml"
TAG="main"
E2E=0
PAPER_VERSION="${PAPER_VERSION:-1.21.8}"
CMILIB_JAR="${CMILIB_JAR:-$HOME/.m2/repository/com/github/Zrips/CMILib/1.5.9.6/CMILib-1.5.9.6.jar}"
PAPER_CACHE_DIR="${PAPER_CACHE_DIR:-${XDG_CACHE_HOME:-$HOME/.cache}/residence-verify}"

while [[ $# -gt 0 ]]; do
  case "$1" in
    --mode)
      MODE="${2:-}"
      shift 2
      ;;
    --tag)
      TAG="${2:-}"
      shift 2
      ;;
    --paper-version)
      PAPER_VERSION="${2:-}"
      shift 2
      ;;
    --e2e)
      E2E=1
      shift
      ;;
    -h|--help)
      echo "用法: $0 [--mode yaml|mariadb] [--tag <name>] [--paper-version <ver>] [--e2e]"
      echo "  --e2e  額外啟動 mineflayer 真實玩家機器人，操作新增指令與 GUI 並做點擊巡檢"
      exit 0
      ;;
    *)
      echo "[FAIL] 未知參數: $1" >&2
      exit 2
      ;;
  esac
done

if [[ "$MODE" != "yaml" && "$MODE" != "mariadb" ]]; then
  echo "[FAIL] --mode 僅支援 yaml 或 mariadb，收到: $MODE" >&2
  exit 2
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

RES_JAR="$REPO_ROOT/target/Residence${VERSION}.jar"
if [[ ! -f "$RES_JAR" ]]; then
  echo "[FAIL] 找不到 $RES_JAR，請先執行 mise x maven@3.10.1 -- mvn -B package" >&2
  exit 1
fi
if [[ ! -f "$CMILIB_JAR" ]]; then
  echo "[FAIL] 找不到 CMILib JAR: $CMILIB_JAR" >&2
  exit 1
fi

RUN_ID="${TAG}-$$-$(date +%s)"
PREFIX="res-verify-${RUN_ID}"
NET_NAME="res-verify-net-${RUN_ID}"
PAPER_CTN="${PREFIX}-paper"
DB_CTN="${PREFIX}-db"
REDIS_CTN="${PREFIX}-redis"
BOT_CTN="${PREFIX}-bot"
BOT_NAME="ResBot"
E2E_DIR="$REPO_ROOT/.agents/skills/verify/scripts/e2e"
E2E_NODE_IMAGE="${E2E_NODE_IMAGE:-node:22-alpine}"
TMP_DIR="/tmp/${PREFIX}"
TMP_DATA="${TMP_DIR}/data"

cleanup() {
  local rc=$?
  set +e
  for ctn in "$BOT_CTN" "$PAPER_CTN" "$DB_CTN" "$REDIS_CTN"; do
    docker rm -f "$ctn" >/dev/null 2>&1 || true
  done
  docker network rm "$NET_NAME" >/dev/null 2>&1 || true
  rm -rf "$TMP_DIR" >/dev/null 2>&1 || true
  exit "$rc"
}
trap cleanup EXIT INT TERM

mkdir -p "$TMP_DATA/plugins" "$PAPER_CACHE_DIR"
cp "$RES_JAR" "$TMP_DATA/plugins/Residence.jar"

# 若有快取的 Paper JAR，先放入 $TMP_DATA 避免每次重複下載
CACHED_PAPER="$(find "$PAPER_CACHE_DIR" -maxdepth 1 -type f -name "paper-${PAPER_VERSION}*.jar" | head -n 1 || true)"
if [[ -n "$CACHED_PAPER" ]]; then
  cp "$CACHED_PAPER" "$TMP_DATA/"
  echo "[INFO] 使用快取 Paper JAR: $(basename "$CACHED_PAPER")"
fi

start_paper() {
  local extra_args=()
  if [[ "$MODE" == "mariadb" || "$E2E" -eq 1 ]]; then
    extra_args+=(--network "$NET_NAME")
  fi
  docker rm -f "$PAPER_CTN" >/dev/null 2>&1 || true
  rm -f "$TMP_DATA/logs/latest.log"
  docker run -d \
    --name "$PAPER_CTN" \
    "${extra_args[@]}" \
    -v "$TMP_DATA:/data" \
    -e EULA=TRUE \
    -e TYPE=PAPER \
    -e VERSION="$PAPER_VERSION" \
    -e ONLINE_MODE=FALSE \
    -e ENABLE_RCON=TRUE \
    -e RCON_PASSWORD=verifyrcon \
    -e LEVEL_TYPE=flat \
    -e GENERATE_STRUCTURES=false \
    -e ALLOW_NETHER="$([[ "$E2E" -eq 1 ]] && echo true || echo false)" \
    -e ALLOW_END=false \
    -e SPAWN_PROTECTION=0 \
    -e VIEW_DISTANCE=4 \
    -e SIMULATION_DISTANCE=4 \
    -e MEMORY=1G \
    -e USE_AIKAR_FLAGS=false \
    -e ENABLE_ROLLING_LOGS=false \
    -e SKIP_SERVER_PROPERTIES=false \
    -e OVERRIDE_SERVER_PROPERTIES=false \
    itzg/minecraft-server:java25 >/dev/null
}

wait_paper_ready() {
  local timeout_sec=180
  local elapsed=0
  local log_file="$TMP_DATA/logs/latest.log"
  while (( elapsed < timeout_sec )); do
    local state
    state="$(docker inspect -f '{{.State.Running}}' "$PAPER_CTN" 2>/dev/null || echo "false")"
    if [[ "$state" != "true" ]]; then
      echo "[FAIL] Paper 容器提前退出，最後 80 行日誌：" >&2
      docker logs --tail 80 "$PAPER_CTN" >&2 || true
      return 1
    fi
    if [[ -f "$log_file" ]] && grep -qE 'Done \([0-9.]+s\)!' "$log_file"; then
      return 0
    fi
    sleep 2
    elapsed=$((elapsed + 2))
  done
  echo "[FAIL] Paper 在 ${timeout_sec}s 內未就緒，最後 80 行日誌：" >&2
  docker logs --tail 80 "$PAPER_CTN" >&2 || true
  return 1
}

cache_paper_jar() {
  if [[ -z "$CACHED_PAPER" ]]; then
    local found
    found="$(find "$TMP_DATA" -maxdepth 1 -type f -name "paper-${PAPER_VERSION}*.jar" | head -n 1 || true)"
    if [[ -n "$found" ]]; then
      cp "$found" "$PAPER_CACHE_DIR/"
      CACHED_PAPER="$PAPER_CACHE_DIR/$(basename "$found")"
      echo "[INFO] 已快取 Paper JAR 至 $CACHED_PAPER"
    fi
  fi
}

run_rcon() {
  local cmd="$1"
  local out
  out="$(docker exec "$PAPER_CTN" rcon-cli --password verifyrcon "$cmd" 2>&1)"
  echo "  > $cmd"
  if [[ -n "$out" ]]; then
    printf '%s\n' "$out" | sed 's/^/    /'
  fi
  RCON_LAST_OUT="$out"
}

stop_paper_gracefully() {
  docker exec "$PAPER_CTN" rcon-cli --password verifyrcon "stop" >/dev/null 2>&1 || true
  local wait_sec=0
  while (( wait_sec < 45 )); do
    local running
    running="$(docker inspect -f '{{.State.Running}}' "$PAPER_CTN" 2>/dev/null || echo "false")"
    if [[ "$running" != "true" ]]; then
      return 0
    fi
    sleep 1
    wait_sec=$((wait_sec + 1))
  done
  docker stop -t 10 "$PAPER_CTN" >/dev/null 2>&1 || true
}

scan_log_fatal() {
  local log_path="$1"
  local label="$2"
  local hits
  hits="$(grep -nE 'Circular plugin loading|NoClassDefFoundError|ClassNotFoundException|NoSuchMethodError|ErrorPacket|SQLException|Error occurred while enabling Residence|Error occurred while disabling Residence|Unhandled exception executing command' "$log_path" || true)"
  if [[ -n "$hits" ]]; then
    echo "[FAIL] ${label} 日誌發現致命錯誤：" >&2
    printf '%s\n' "$hits" >&2
    return 1
  fi
  local res_traces
  res_traces="$(grep -nE '^\s*at com\.bekvon\.bukkit\.residence\.' "$log_path" || true)"
  if [[ -n "$res_traces" ]]; then
    echo "[FAIL] ${label} 日誌發現 Residence 例外堆疊：" >&2
    printf '%s\n' "$res_traces" | head -n 20 >&2
    return 1
  fi
  echo "[PASS] ${label} 日誌零致命錯誤與零 Residence 例外"
}

assert_plugins_loaded() {
  run_rcon "plugins"
  if grep -q "CMILib" <<<"$RCON_LAST_OUT"; then
    echo "[FAIL] plugins 輸出仍包含 CMILib（應無 CMILib 依賴）" >&2
    exit 1
  fi
  if ! grep -q "Residence" <<<"$RCON_LAST_OUT"; then
    echo "[FAIL] plugins 輸出未包含 Residence" >&2
    exit 1
  fi
}

# RCON 指令輸出必須符合指定 regex，否則判定失敗
assert_rcon_contains() {
  local cmd="$1"
  local pattern="$2"
  run_rcon "$cmd"
  if ! grep -qE "$pattern" <<<"$RCON_LAST_OUT"; then
    echo "[FAIL] RCON '$cmd' 輸出未符合 /$pattern/" >&2
    exit 1
  fi
  echo "  [PASS] $cmd"
}

# 新增指令的 Console 端冒煙（不需玩家與領地）
console_new_commands_smoke() {
  echo "[INFO] === 新增指令 Console 冒煙 ==="
  assert_rcon_contains "res stats" "全服統計"
  assert_rcon_contains "res lagcheck" "LagCheck|負載"
  assert_rcon_contains "res discord status" "DiscordSRV 狀態"
  assert_rcon_contains "res lockdown list" "緊急鎖定清單"
}

# 真實玩家 E2E：mineflayer 機器人連入同一隔離網路，建立領地並操作新增指令 / GUI
run_player_e2e() {
  echo "[INFO] === 真實玩家 E2E (mineflayer, $BOT_NAME) ==="
  local pkg_hash deps_dir
  pkg_hash="$(sha256sum "$E2E_DIR/package.json" | cut -c1-12)"
  deps_dir="$PAPER_CACHE_DIR/e2e-deps-$pkg_hash"
  if [[ ! -d "$deps_dir/node_modules/mineflayer" ]]; then
    echo "[INFO] 安裝 E2E 依賴至 $deps_dir"
    mkdir -p "$deps_dir"
    cp "$E2E_DIR/package.json" "$deps_dir/package.json"
    docker run --rm --user "$(id -u):$(id -g)" -e HOME=/tmp -e npm_config_cache=/tmp/.npm \
      -v "$deps_dir:/deps" -w /deps "$E2E_NODE_IMAGE" \
      npm install --no-audit --no-fund --omit=dev --loglevel=error
  fi

  docker run -d --name "$BOT_CTN" --network "$NET_NAME" --user "$(id -u):$(id -g)" \
    -v "$deps_dir:/deps:ro" -v "$E2E_DIR:/e2e:ro" \
    -e NODE_PATH=/deps/node_modules -e MC_HOST="$PAPER_CTN" -e MC_VERSION="$PAPER_VERSION" \
    -e BOT_NAME="$BOT_NAME" -e E2E_FUZZ="${E2E_FUZZ:-1}" \
    "$E2E_NODE_IMAGE" node /e2e/bot.js >/dev/null

  local waited=0
  until docker logs "$BOT_CTN" 2>&1 | grep -q "READY_FOR_OP"; do
    if [[ "$(docker inspect -f '{{.State.Running}}' "$BOT_CTN" 2>/dev/null)" != "true" ]] || (( waited >= 90 )); then
      echo "[FAIL] E2E 機器人未能連入伺服器：" >&2
      docker logs --tail 60 "$BOT_CTN" >&2 || true
      exit 1
    fi
    sleep 1
    waited=$((waited + 1))
  done
  run_rcon "op $BOT_NAME"

  waited=0
  while [[ "$(docker inspect -f '{{.State.Running}}' "$BOT_CTN" 2>/dev/null)" == "true" ]]; do
    if (( waited >= 900 )); then
      echo "[FAIL] E2E 機器人 900s 內未結束" >&2
      docker logs --tail 80 "$BOT_CTN" >&2 || true
      exit 1
    fi
    sleep 2
    waited=$((waited + 2))
  done
  local bot_rc
  bot_rc="$(docker inspect -f '{{.State.ExitCode}}' "$BOT_CTN")"
  docker logs "$BOT_CTN" 2>&1 | grep '^\[E2E\]' | sed 's/^/  /'
  if [[ "$bot_rc" != "0" ]]; then
    echo "[FAIL] E2E 機器人結束碼 $bot_rc" >&2
    exit 1
  fi
  docker rm -f "$BOT_CTN" >/dev/null 2>&1 || true

  echo "[INFO] === E2E 後 Console 端對真實領地的指令檢查 ==="
  assert_rcon_contains "res diagnose e2eA" "領地診斷報告"
  assert_rcon_contains "res visitors e2eA" "領地訪客"
  assert_rcon_contains "res flagdiff e2eA e2eB" "旗標比對"
  assert_rcon_contains "res flagundo e2eA" "旗標復原"
  echo "[PASS] 真實玩家 E2E 全部通過"
}

echo "[INFO] 啟動 Residence 真實 Paper 冒煙測試 (mode=$MODE, tag=$TAG, paper=$PAPER_VERSION, e2e=$E2E, run_id=$RUN_ID)"

if [[ "$MODE" == "yaml" && "$E2E" -eq 1 ]]; then
  docker network create "$NET_NAME" >/dev/null
fi

if [[ "$MODE" == "yaml" ]]; then
  start_paper
  wait_paper_ready
  cache_paper_jar

  assert_plugins_loaded
  run_rcon "res version"
  run_rcon "res flags"
  run_rcon "res listall"
  run_rcon "resadmin reload config"
  run_rcon "resreload"
  run_rcon "res co"
  run_rcon "res auction"
  console_new_commands_smoke
  if [[ "$E2E" -eq 1 ]]; then
    run_player_e2e
  fi

  stop_paper_gracefully
  cp "$TMP_DATA/logs/latest.log" "$TMP_DIR/boot1.log"
  scan_log_fatal "$TMP_DIR/boot1.log" "YAML Boot"
  echo "[OK] paper-smoke.sh --mode yaml 通過"
  exit 0
fi

# === MariaDB + Redis 雙重開機模式 ===
docker network create "$NET_NAME" >/dev/null

docker run -d \
  --name "$DB_CTN" \
  --network "$NET_NAME" \
  -e MARIADB_ROOT_PASSWORD=verifyroot \
  -e MARIADB_DATABASE=residence \
  -e MARIADB_USER=residence \
  -e MARIADB_PASSWORD=verifypass \
  mariadb:11.8 >/dev/null

docker run -d \
  --name "$REDIS_CTN" \
  --network "$NET_NAME" \
  redis:7 >/dev/null

echo "[INFO] 等待 MariaDB 與 Redis 就緒..."
db_ready=0
for _ in $(seq 1 30); do
  if docker exec "$DB_CTN" mariadb-admin ping -h 127.0.0.1 -uresidence -pverifypass --silent >/dev/null 2>&1; then
    db_ready=1
    break
  fi
  sleep 2
done
if [[ "$db_ready" -ne 1 ]]; then
  echo "[FAIL] MariaDB 未在 60s 內就緒" >&2
  exit 1
fi

redis_ready=0
for _ in $(seq 1 15); do
  if docker exec "$REDIS_CTN" redis-cli ping 2>/dev/null | grep -q "PONG"; then
    redis_ready=1
    break
  fi
  sleep 2
done
if [[ "$redis_ready" -ne 1 ]]; then
  echo "[FAIL] Redis 未在 30s 內就緒" >&2
  exit 1
fi

# 預先寫入精簡 config.yml（Residence ConfigManager 會自動補齊其餘預設欄位）
mkdir -p "$TMP_DATA/plugins/Residence"
cat > "$TMP_DATA/plugins/Residence/config.yml" <<EOF
Global:
  Language: ChineseTW
Storage:
  Type: MARIADB
  Host: ${DB_CTN}
  Port: 3306
  Database: residence
  Username: residence
  Password: verifypass
  TablePrefix: res_
CrossServer:
  Enabled: true
  ServerName: verify-1
Redis:
  Enabled: true
  Host: ${REDIS_CTN}
  Port: 6379
  Password: ''
  Database: 0
  ChannelPrefix: 'residence:'
  TimeoutMs: 3000
Auction:
  Enabled: true
EOF

echo "[INFO] === Boot 1: 初始化 MariaDB Schema 與 Redis 連線 ==="
start_paper
wait_paper_ready
cache_paper_jar

assert_plugins_loaded
run_rcon "res version"
run_rcon "res listall"
run_rcon "resadmin reload config"
run_rcon "resreload"
run_rcon "res co"
run_rcon "res auction"
console_new_commands_smoke
if [[ "$E2E" -eq 1 ]]; then
  run_player_e2e
fi

TABLES="$(docker exec "$DB_CTN" mariadb -uresidence -pverifypass residence -N -e "SHOW TABLES;")"
echo "[INFO] MariaDB 已建立資料表："
printf '%s\n' "$TABLES" | sed 's/^/  - /'
if [[ -z "$TABLES" ]]; then
  echo "[FAIL] MariaDB 未建立任何資料表" >&2
  exit 1
fi
for REQ_TABLE in res_world_data res_residence_index res_player_activity res_cleanup_reclaim res_auctions res_audit_log; do
  if ! grep -qx "$REQ_TABLE" <<<"$TABLES"; then
    echo "[FAIL] MariaDB 缺少必要資料表: $REQ_TABLE" >&2
    exit 1
  fi
done

stop_paper_gracefully
cp "$TMP_DATA/logs/latest.log" "$TMP_DIR/boot1.log"
scan_log_fatal "$TMP_DIR/boot1.log" "MariaDB Boot 1"

if ! grep -q "已連線至 Redis" "$TMP_DIR/boot1.log"; then
  echo "[FAIL] Boot 1 日誌未確認 Redis 連線成功" >&2
  exit 1
fi
echo "[PASS] Boot 1 已確認 Redis 連線成功"

echo "[INFO] === Boot 2: 重啟驗證 Schema / 索引冪等性 (無 ErrorPacket) ==="
start_paper
wait_paper_ready
assert_plugins_loaded
run_rcon "res version"
run_rcon "resreload"
stop_paper_gracefully
cp "$TMP_DATA/logs/latest.log" "$TMP_DIR/boot2.log"
scan_log_fatal "$TMP_DIR/boot2.log" "MariaDB Boot 2"
if ! grep -q "已連線至 Redis" "$TMP_DIR/boot2.log"; then
  echo "[FAIL] Boot 2 日誌未確認 Redis 連線成功" >&2
  exit 1
fi
echo "[PASS] Boot 2 已確認 Redis 連線成功"

echo "[OK] paper-smoke.sh --mode mariadb 雙重開機驗證全部通過"

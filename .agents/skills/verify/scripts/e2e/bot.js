'use strict';
// Residence 真實玩家 E2E 機器人：以離線模式玩家身分連入隔離的 Paper 測試伺服器，
// 建立測試領地後逐一操作新增指令與 GUI，並對每個 GUI 的每個可點擊格子做點擊巡檢。
// 結果以 [E2E] 前綴輸出；任何 FAIL、被踢出或逾時皆以非 0 結束碼回報。

const mineflayer = require('mineflayer');

const HOST = process.env.MC_HOST || '127.0.0.1';
const PORT = Number(process.env.MC_PORT || 25565);
const VERSION = process.env.MC_VERSION || '1.21.8';
const NAME = process.env.BOT_NAME || 'ResBot';
const FUZZ = process.env.E2E_FUZZ !== '0';
const GLOBAL_TIMEOUT_MS = Number(process.env.E2E_TIMEOUT_MS || 12 * 60 * 1000);

const results = [];
let failed = 0;
let finished = false;
let opLevel = 0;
const chatBuf = [];

const log = (...a) => console.log('[E2E]', ...a);
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const short = (msgs) => JSON.stringify(msgs.slice(0, 4).map((m) => m.slice(0, 160)));

function pass(name, detail) {
  results.push({ name, ok: true });
  log('PASS', name, detail || '');
}
function fail(name, detail) {
  results.push({ name, ok: false });
  failed++;
  log('FAIL', name, detail || '');
}

function finish(code) {
  if (finished) return;
  finished = true;
  const okCount = results.filter((r) => r.ok).length;
  log(`SUMMARY passed=${okCount} failed=${failed} total=${results.length}`);
  try { bot.quit(); } catch (_) { /* ignore */ }
  setTimeout(() => process.exit(code), 500);
}

setTimeout(() => { log('FAIL global-timeout'); failed++; finish(4); }, GLOBAL_TIMEOUT_MS).unref();

const bot = mineflayer.createBot({ host: HOST, port: PORT, username: NAME, version: VERSION, auth: 'offline' });

const actionBuf = [];
bot.on('messagestr', (m, pos) => { if (pos !== 'game_info') chatBuf.push(m); else actionBuf.push(m); });
bot.on('actionBar', (j) => { try { actionBuf.push(j.toString()); } catch (_) { /* ignore */ } });
bot.on('kicked', (r) => { log('FAIL kicked', typeof r === 'string' ? r : JSON.stringify(r)); failed++; finish(3); });
bot.on('error', (e) => log('WARN client-error', e && e.message));
bot.on('end', (r) => { if (!finished) { log('FAIL disconnected', r); failed++; finish(3); } });
bot._client.on('entity_status', (p) => {
  if (bot.entity && p.entityId === bot.entity.id && p.entityStatus >= 24 && p.entityStatus <= 28) {
    opLevel = p.entityStatus - 24;
  }
});

// ---- 文字元件攤平（容錯處理 JSON 字串、NBT 與 ChatMessage） ----
function flatten(c) {
  if (c == null) return '';
  if (typeof c === 'string') {
    const s = c.trim();
    if (s.startsWith('{') || s.startsWith('[') || s.startsWith('"')) {
      try { return flatten(JSON.parse(s)); } catch (_) { return c; }
    }
    return c;
  }
  if (typeof c.toString === 'function' && c.constructor && c.constructor.name === 'ChatMessage') return c.toString();
  if (Array.isArray(c)) return c.map(flatten).join('');
  if (typeof c === 'object') {
    if (c.type && c.value !== undefined) return flatten(c.value);
    let s = '';
    if (c.text !== undefined) s += flatten(c.text);
    if (c[''] !== undefined) s += flatten(c['']);
    if (c.translate) s += flatten(c.translate);
    if (c.extra) s += flatten(c.extra);
    return s;
  }
  return String(c);
}
const titleOf = (w) => flatten(w && w.title).replace(/§./g, '').slice(0, 60);
const labelOf = (it) => flatten(it.customName || it.displayName || it.name).replace(/§./g, '').slice(0, 40);

function guiSlots(win) {
  const out = [];
  const end = typeof win.inventoryStart === 'number' ? win.inventoryStart : win.slots.length;
  for (let i = 0; i < end; i++) {
    const it = win.slots[i];
    if (it) out.push({ slot: i, label: labelOf(it), item: it.name });
  }
  return out;
}

async function closeCurrent() {
  if (bot.currentWindow) {
    try { bot.closeWindow(bot.currentWindow); } catch (_) { /* ignore */ }
    await sleep(250);
  }
}

// 送出指令並等待：GUI 開啟或聊天訊息符合 pattern
async function run(cmd, { window = false, chat = null, timeout = 6000, settle = 700 } = {}) {
  await closeCurrent();
  chatBuf.length = 0;
  let opened = null;
  const onWin = (w) => { opened = w; };
  bot.on('windowOpen', onWin);
  bot.chat(cmd);
  const t0 = Date.now();
  while (Date.now() - t0 < timeout) {
    if (window && opened) break;
    if (chat && chatBuf.some((m) => chat.test(m))) break;
    await sleep(100);
  }
  if (!window && !chat) await sleep(settle);
  else await sleep(200);
  bot.removeListener('windowOpen', onWin);
  return { win: opened, msgs: chatBuf.slice() };
}

async function expectChat(name, cmd, re, opts = {}) {
  const r = await run(cmd, { chat: re, ...opts });
  if (r.msgs.some((m) => re.test(m))) pass(name, short(r.msgs));
  else fail(name, `cmd=${cmd} msgs=${JSON.stringify(r.msgs)}`);
  await closeCurrent();
  return r;
}

const guiInventory = {};
async function expectGui(name, cmd, opts = {}) {
  const r = await run(cmd, { window: true, ...opts });
  if (!r.win) {
    fail(name, `cmd=${cmd} 未開啟 GUI msgs=${JSON.stringify(r.msgs)}`);
    return null;
  }
  const slots = guiSlots(r.win);
  guiInventory[cmd] = slots;
  if (slots.length === 0) fail(name, `GUI「${titleOf(r.win)}」沒有任何物品`);
  else pass(name, `title="${titleOf(r.win)}" items=${slots.length} sample=${JSON.stringify(slots.slice(0, 5).map((s) => s.label))}`);
  await closeCurrent();
  return r.win;
}

function withTimeout(p, ms) {
  return Promise.race([p, sleep(ms).then(() => 'timeout')]);
}

async function waitOp() {
  log('READY_FOR_OP');
  const t0 = Date.now();
  while (Date.now() - t0 < 60000) {
    if (opLevel >= 2) return true;
    await sleep(250);
  }
  return false;
}

async function createResidence(name, x, z) {
  await run(`/tp @s ${x} -60 ${z}`, { settle: 1200 });
  await run('/res select 8 8 8', { settle: 800 });
  await run(`/resadmin create ${name}`, { settle: 1200 });
  const r = await run(`/res info ${name}`, { settle: 1200 });
  const ok = r.msgs.some((m) => m.includes(name)) && !r.msgs.some((m) => /無效|Invalid|不存在|找不到/.test(m));
  if (ok) pass(`setup:create ${name}`, short(r.msgs));
  else fail(`setup:create ${name}`, `msgs=${JSON.stringify(r.msgs)}`);
}

async function functionalTests() {
  // --- 前置：建立兩塊測試領地 ---
  await createResidence('e2eA', 200, 200);
  await createResidence('e2eB', 400, 400);
  await run('/tp @s 200 -60 200', { settle: 1500 });

  // --- nearby ---
  const nb = await expectChat('nearby text', '/res nearby 512 text', /附近領地雷達/);
  if (nb.msgs.some((m) => m.includes('e2eA'))) pass('nearby text 列出 e2eA');
  else fail('nearby text 列出 e2eA', short(nb.msgs));
  await expectGui('nearby gui', '/res nearby 512');

  // --- diagnose ---
  await expectChat('diagnose text', '/res diagnose e2eA text', /領地診斷報告/);
  await expectGui('diagnose gui', '/res diagnose e2eA gui');

  // --- hud ---
  await expectChat('hud actionbar', '/res hud actionbar', /領地 HUD/);
  await expectChat('hud bossbar', '/res hud bossbar', /領地 HUD/);
  await expectChat('hud off', '/res hud off', /領地 HUD/);

  // --- preset + flagundo（以 flagundo 成功還原作為 preset 確實寫入快照的證據）---
  await run('/res preset shop e2eA', { settle: 1200 });
  await expectChat('preset shop → flagundo 還原', '/res flagundo e2eA', /已將領地 e2eA 還原/);
  await expectChat('flagundo 再次執行', '/res flagundo e2eA', /旗標復原/);
  await expectGui('preset gui', '/res preset e2eA');

  // --- visitors ---
  const vis = await expectChat('visitors text', '/res visitors e2eA text', /領地訪客/);
  if (vis.msgs.some((m) => m.includes(NAME))) pass('visitors text 列出機器人本身');
  else fail('visitors text 列出機器人本身', short(vis.msgs));
  await expectGui('visitors gui', '/res visitors e2eA gui');

  // --- stats ---
  await expectChat('stats text', '/res stats text', /全服統計/);
  await expectGui('stats gui', '/res stats gui');

  // --- flagdiff ---
  await expectChat('flagdiff text', '/res flagdiff e2eA e2eB text', /旗標比對/);
  await expectGui('flagdiff gui', '/res flagdiff e2eA e2eB gui');

  // --- lockdown ---
  await expectChat('lockdown 鎖定', '/res lockdown e2eA e2e測試', /已鎖定領地/);
  await expectGui('lockdown list gui', '/res lockdown list');
  await expectChat('lockdown 解鎖', '/res lockdown e2eA', /已解除領地/);

  // --- lagcheck（非同步掃描，給較長逾時）---
  await expectChat('lagcheck text', '/res lagcheck text', /LagCheck|負載/, { timeout: 15000 });
  await expectGui('lagcheck gui', '/res lagcheck gui', { timeout: 15000 });

  // --- adminpanel / discord ---
  await expectGui('adminpanel gui', '/res adminpanel');
  await expectChat('discord status', '/res discord status', /DiscordSRV 狀態/);
  await expectGui('discord gui', '/res discord');
}

// ---- 床爆炸判斷回歸：1.21.11 起 isBedWorks() 白天在主世界回傳 false，曾被誤判為「床會爆炸」 ----
const Vec3 = require('vec3');
const DENY_RE = /你沒有.*權限|don't have .*permission/;

async function placeBed(x, y, z) {
  // 床頭朝北：腳在 z、頭在 z-1
  await run(`/setblock ${x} ${y} ${z} minecraft:red_bed[facing=north,part=foot]`, { settle: 300 });
  await run(`/setblock ${x} ${y} ${z - 1} minecraft:red_bed[facing=north,part=head]`, { settle: 500 });
}

// expect: { vanilla: 須出現的原版回應（代表互動未被擋下）或 null, blocked: 是否應被擋下（床保留且沒有睡著） }
async function clickBed(name, pos, expect) {
  const block = bot.blockAt(pos);
  if (!block || !/_bed$/.test(block.name)) { fail(name, `找不到床 block=${block && block.name}`); return; }
  chatBuf.length = 0;
  actionBuf.length = 0;
  log('INFO bed click', name, `time=${bot.time.timeOfDay}`, `dim=${bot.game.dimension}`,
    `dist=${bot.entity.position.distanceTo(pos.offset(0.5, 0.5, 0.5)).toFixed(2)}`, block.name);
  await withTimeout(bot.activateBlock(block).catch(() => {}), 2000);
  await sleep(1500);
  const all = chatBuf.concat(actionBuf);
  const slept = bot.isSleeping || all.some((m) => /Respawn point set|Sleeping through this night/.test(m));
  if (bot.isSleeping) { try { await bot.wake(); } catch (_) { /* ignore */ } await sleep(500); }
  const after = bot.blockAt(pos);
  const bedLeft = !!(after && /_bed$/.test(after.name));
  const denyMsg = all.some((m) => DENY_RE.test(m));
  const vanillaOk = expect.vanilla ? all.some((m) => expect.vanilla.test(m)) : true;
  const blockedOk = expect.blocked ? (bedLeft && !slept) : (bedLeft && !denyMsg);
  const detail = `slept=${slept} bedLeft=${bedLeft} denyMsg=${denyMsg} msgs=${JSON.stringify(all.slice(0, 4))}`;
  if (vanillaOk && blockedOk) pass(name, detail);
  else fail(name, `vanillaOk=${vanillaOk} blockedOk=${blockedOk} ${detail}`);
}

async function bedTests() {
  await run('/difficulty peaceful', { settle: 500 });
  // 主世界：e2eA 關閉 explode，白天與夜晚點床都不該出現爆炸權限拒絕
  const setA = await run('/resadmin set e2eA explode false', { settle: 800 });
  log('INFO bed set e2eA', short(setA.msgs));
  await placeBed(202, -60, 202);
  await run('/tp @s 202.5 -60 204.5 180 30', { settle: 1200 });
  const owPos = new Vec3(202, -60, 202);
  await run('/time set day', { settle: 600 });
  await clickBed('bed overworld day 不誤判爆炸', owPos, { vanilla: /sleep only at night|only sleep at night/i, blocked: false });
  await run('/time set midnight', { settle: 600 });
  await clickBed('bed overworld night 不誤判爆炸', owPos, { vanilla: /Respawn point set|Sleeping through this night/, blocked: false });
  await run('/time set day', { settle: 400 });

  // 地獄：床會爆炸，關閉 explode 的領地必須擋下且床保留
  const tpN = await run('/execute in minecraft:the_nether run tp @s 100.5 120 100.5', { settle: 2500 });
  log('INFO bed nether tp', bot.game.dimension, short(tpN.msgs));
  await run('/fill 90 116 80 110 126 110 minecraft:air', { settle: 600 });
  await run('/fill 90 115 80 110 115 110 minecraft:stone', { settle: 600 });
  await run('/tp @s 100.5 116 100.5', { settle: 1000 });
  await run('/res select 8 8 8', { settle: 800 });
  await run('/resadmin create e2eN', { settle: 1200 });
  const setN = await run('/resadmin set e2eN explode false', { settle: 800 });
  log('INFO bed set e2eN', bot.game.dimension, JSON.stringify(bot.entity.position), short(setN.msgs));
  await placeBed(100, 116, 98);
  await run('/tp @s 100.5 116 100.5 180 30', { settle: 1000 });
  await clickBed('bed nether 仍擋下爆炸', new Vec3(100, 116, 98), { vanilla: null, blocked: true });

  // 對照組：領地外的地獄床必須真的爆炸，證明上面的「床保留」來自 Residence 攔截而非點擊無效
  await run('/effect give @s minecraft:resistance 30 4 true', { settle: 400 });
  await placeBed(100, 116, 84);
  await run('/tp @s 100.5 116 86.5 180 30', { settle: 1000 });
  const ctl = bot.blockAt(new Vec3(100, 116, 84));
  if (!ctl || !/_bed$/.test(ctl.name)) fail('bed nether 對照組爆炸', `找不到床 block=${ctl && ctl.name}`);
  else {
    await withTimeout(bot.activateBlock(ctl).catch(() => {}), 2000);
    await sleep(1500);
    const gone = !/_bed$/.test((bot.blockAt(new Vec3(100, 116, 84)) || {}).name || '');
    if (gone) pass('bed nether 對照組爆炸', '領地外床已爆炸');
    else fail('bed nether 對照組爆炸', '領地外的地獄床沒有爆炸，點擊可能未生效');
  }

  await run('/execute in minecraft:overworld run tp @s 200 -60 200', { settle: 2000 });
}

// 裝飾用填充格（玻璃板等、空白名稱）不具互動意義，巡檢時略過
const isFiller = (s) => /glass_pane$/.test(s.item || '') || s.label.trim() === '';

// 對每個 GUI 的每個互動格子：開啟 → 左鍵點擊 → 觀察，確認不會踢出或卡死
async function fuzzGuis() {
  const order = [
    '/res nearby 512', '/res diagnose e2eA gui', '/res visitors e2eA gui', '/res stats gui',
    '/res preset e2eA', '/res flagdiff e2eA e2eB gui', '/res lockdown list', '/res discord',
    '/res lagcheck gui', '/res adminpanel',
  ];
  let clicks = 0;
  let reopenMiss = 0;
  for (const cmd of order) {
    const slots = (guiInventory[cmd] || []).filter((s) => !isFiller(s));
    const t0 = Date.now();
    for (const s of slots) {
      let r = await run(cmd, { window: true, timeout: cmd.includes('lagcheck') ? 10000 : 3000 });
      if (!r.win) {
        // 可能上一次點擊傳送離開領地或進入輸入模式：取消並回到 e2eA 後重試一次
        bot.chat('cancel');
        await run('/tp @s 200 -60 200', { settle: 400 });
        r = await run(cmd, { window: true, timeout: 3000 });
      }
      if (!r.win) { reopenMiss++; log('INFO reopen-miss', cmd, `slot=${s.slot}`, short(r.msgs)); continue; }
      chatBuf.length = 0;
      const res = await withTimeout(bot.clickWindow(s.slot, 0, 0).catch((e) => `err:${e.message}`), 2000);
      clicks++;
      await sleep(350);
      if (typeof res === 'string' && res.startsWith('err:')) log('INFO click', cmd, s.slot, res);
      await closeCurrent();
    }
    log('INFO fuzz', cmd, `clicked=${slots.length}`, `${Date.now() - t0}ms`);
  }
  if (reopenMiss > clicks) fail('gui click fuzz', `clicks=${clicks} reopenMiss=${reopenMiss}`);
  else pass('gui click fuzz', `clicks=${clicks} reopenMiss=${reopenMiss}`);
}

bot.once('spawn', async () => {
  try {
    log('spawned', bot.version, JSON.stringify(bot.entity.position));
    if (!(await waitOp())) { fail('setup:op', '60s 內未取得 OP'); return finish(2); }
    pass('setup:op', `level=${opLevel}`);
    await sleep(1500);
    await functionalTests();
    await bedTests();
    if (FUZZ) await fuzzGuis();
    finish(failed ? 1 : 0);
  } catch (e) {
    fail('exception', e && e.stack);
    finish(1);
  }
});

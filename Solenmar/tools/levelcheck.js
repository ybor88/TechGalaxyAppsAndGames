// Solenmar — verifica dei livelli: esplora con la vera fisica di Tock tutte le posizioni raggiungibili
// e controlla che oggetti, pietre di rilievo, leve, attrezzo, arena e frammento siano raggiungibili. © Roberto Di Flumeri
const fs = require('fs'), path = require('path');
const read = f => fs.readFileSync(path.join(__dirname, '../web/src/', f), 'utf8');
const core = read('01_core.js'), isl = read('04_island.js'), data = read('06_levels.js');
const SM = { T: 16, DT: 1 / 60 };
new Function('SM', core.slice(core.indexOf('// ---------- utilità'), core.indexOf('// ---------- input')))(SM);
new Function('SM', 'const T = SM.T; const I = (SM.Island = {});\n' + isl.slice(isl.indexOf('  // ---------- livello'), isl.indexOf('  // ---------- boss ambientali')))(SM);
global.window = { SM }; new Function('window', data)(global.window);
const I = SM.Island, T = 16;

function explore(def, tools) {
  const L = I.parse(def); L.tools = tools; L.on = [false, true, true, true];
  const seen = new Set(), touched = new Set(), queue = [];
  const key = p => Math.round(p.x / 3) + ',' + Math.round(p.y) + ',' + (p.state === 'hang' ? 'h' : '');
  const push = p => { const k = key(p); if (!seen.has(k)) { seen.add(k); queue.push(p); } };
  const touch = p => { touched.add(Math.floor((p.x + 4) / T) + ',' + Math.floor((p.y + 7) / T)); };
  const st0 = I.newPlayer(L.start.x, L.start.y);
  // lascia cadere fino a terra
  for (let i = 0; i < 120 && !st0.ground; i++) I.stepPlayer(st0, L, {});
  push(st0);
  const progs = [];
  for (const dir of [-1, 0, 1]) for (const jf of [0, 3, 8, 14, 30]) for (const glide of [0, 1]) for (const sw of [1, 0, -1]) for (const delay of [0, 20, 45, 70]) for (const gr of [0, 1]) {
    if (jf === 0 && dir === 0 && !gr && !delay) continue;
    if (delay && jf) continue;
    progs.push({ dir, jf, glide, sw, delay, gr });
  }
  const t0 = Date.now(); let steps = 0;
  while (queue.length) {
    const s = queue.pop();
    for (const pr of progs) {
      if (s.state === 'hang' && !pr.jf && !pr.gr) continue;
      const p = Object.assign({}, s); let f = 0, ok = true, grabbed = false;
      for (; f < 260; f++) {
        let d = f < pr.delay ? 0 : pr.dir; const apex = p.vy >= 0 && f > 2;
        if (apex && pr.sw !== 1) d = pr.dir * pr.sw;
        const inp = { left: d < 0, right: d > 0, jump: f < pr.jf || (pr.glide && apex), jumpPressed: f === 0 && pr.jf > 0, down: false, grapple: pr.gr && !grabbed && (f === 0 || (apex && f > 6)) };
        const ev = I.stepPlayer(p, L, inp); steps++;
        if (ev.includes('grapple')) grabbed = true;
        if (ev.includes('spike') || ev.includes('fall')) { ok = false; break; }
        touch(p);
        if (p.state === 'hang' && grabbed) break;
        if (p.ground && f > 0 && (pr.jf || f > 6)) break;
        if (p.ground && !pr.jf && pr.dir === 0) break;
      }
      if (!ok || f >= 260) continue;
      if (p.state === 'zip') continue;
      const n = Object.assign({}, p, { buffer: 0, coyote: 0, jumping: false, glide: false, dropT: 0, vx: p.state === 'hang' ? 0 : p.vx });
      if (n.ground || n.state === 'hang') push(n);
    }
  }
  // camminare (piccoli passi) e lasciarsi cadere dalle passerelle è già coperto dai salti brevi
  return { L, touched, states: seen.size, ms: Date.now() - t0, steps };
}
function near(touched, x, y, r = 1) { const tx = Math.floor(x / T), ty = Math.floor(y / T); for (let dy = -r; dy <= r; dy++) for (let dx = -r; dx <= r; dx++) if (touched.has((tx + dx) + ',' + (ty + dy))) return true; return false; }

function check(def, prevTools) {
  const out = [];
  // fase 1: con gli attrezzi delle isole precedenti si deve arrivare all'attrezzo dell'isola
  const tl = def.tool;
  if (tl) {
    const r1 = explore(def, prevTools);
    const tp = r1.L.picks.find(k => k.kind === 'tool');
    if (!tp) out.push('manca T'); else if (!near(r1.touched, tp.x + 8, tp.y + 8, 0)) out.push('attrezzo NON raggiungibile senza ' + tl);
  }
  const all = Object.assign({}, prevTools, tl ? { [tl]: true } : {});
  const r = explore(def, all), L = r.L;
  const miss = (what, x, y, rad = 0) => { if (!near(r.touched, x, y, rad)) out.push(what + ' @' + Math.floor(x / T) + ',' + Math.floor(y / T)); };
  for (const k of L.picks) miss('oggetto ' + k.kind, k.x + 8, k.y + 8);
  for (const s of L.surveys) miss('rilievo', s.x + 8, s.y + 8);
  for (const s of L.checkpoints) miss('lanterna', s.x + 8, s.y + 8);
  for (const s of L.levers) miss('leva', s.x + 8, s.y + 8);
  for (const s of L.valves) miss('valvola', s.x + 8, s.y + 8);
  for (const s of L.btrig) miss('leva boss', s.x + 8, s.y + 8);
  for (const s of L.signs) miss('cartello', s.x + 8, s.y + 8, 1);
  // mappa: celle esplorabili toccate
  let n = 0; const cells = new Set(); for (const k of r.touched) { const [x, y] = k.split(',').map(Number); cells.add(((x / 8) | 0) + ',' + ((y / 8) | 0)); }
  for (const k in L.explorable) if (cells.has(k)) n++;
  const pct = n / L.nExplorable;
  if (pct < 0.8) out.push('mappa raggiungibile solo ' + Math.round(pct * 100) + '%');
  return { out, pct, ms: r.ms, states: r.states };
}
const only = process.argv[2];
let tools = { grapple: false, lantern: false, key: false };
for (const def of SM.DATA.levels) {
  if (!only || only === def.id) {
    const res = check(def, def.secret ? { grapple: true, lantern: true, key: true } : tools);
    console.log(def.id.padEnd(4), (res.out.length ? 'PROBLEMI: ' + res.out.join(' | ') : 'ok'), `mappa ${Math.round(res.pct * 100)}%  stati ${res.states}  ${res.ms}ms`);
  }
  if (def.tool) tools = Object.assign({}, tools, { [def.tool]: true });
}

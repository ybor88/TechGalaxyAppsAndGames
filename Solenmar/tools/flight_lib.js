// Solenmar — strumenti di sviluppo: carica il motore di volo dal sorgente del gioco (senza browser). © Roberto Di Flumeri
const fs = require('fs'), path = require('path');
const src = fs.readFileSync(path.join(__dirname, '../web/src/03_flight.js'), 'utf8');
const core = fs.readFileSync(path.join(__dirname, '../web/src/01_core.js'), 'utf8');
const a = src.indexOf('  // ---------- motore deterministico'), b = src.indexOf('  // ---------- modalità di gioco');
const SM = {};
const coreUtil = core.slice(core.indexOf('// ---------- utilità'), core.indexOf('// ---------- input'));
new Function('SM', coreUtil)(SM);
new Function('SM', 'const G = {}; const F = (SM.Flight = {});\n' + src.slice(a, b))(SM);
// Bot: ricerca a fascio sulle sequenze di comandi (un comando ogni 6 passi).
function solve(course, upg = {}, beam = 160, seg = 6) {
  const F = SM.Flight, S = F.stats(upg);
  let pop = [{ st: F.init(course), log: [[0, 0]], p: 0 }];
  for (let round = 0; round < 4000; round++) {
    const next = [];
    for (const n of pop) for (const p of [1, 0, -1]) {
      const st = Object.assign({}, n.st); const log = p !== n.p ? n.log.concat([[st.tick, p]]) : n.log;
      let ok = true;
      for (let k = 0; k < seg; k++) { F.step(st, course, p, S); if (st.crash) { ok = false; break; } if (st.done) break; }
      if (!ok) continue;
      if (st.done) return { st, log };
      // obiettivo: la quota dell'anello successivo (interpolata dal precedente)
      const nr = course.rings[st.ring], pr = course.rings[st.ring - 1] || [course.start[0], course.start[1]];
      const ty = nr ? pr[1] + (nr[1] - pr[1]) * SM.clamp((st.x - pr[0]) / Math.max(1, nr[0] - pr[0]), 0, 1) : st.y;
      next.push({ st, log, p, score: st.x - st.missed * 2000 - Math.abs(st.y - ty) * 1.5 });
    }
    if (!next.length) return null;
    next.sort((x, y) => y.score - x.score);
    pop = next.slice(0, beam);
  }
  return null;
}
module.exports = { SM, solve };

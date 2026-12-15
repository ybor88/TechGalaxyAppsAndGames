// Solenmar — genera registri di prova (bot + varianti casuali) con il risultato atteso dal motore JS. © Roberto Di Flumeri
const { SM, solve } = require('./flight_lib');
const F = SM.Flight, courses = require('../web/data/courses.json');
const out = [];
const sim = (c, changes, maxT = 36000) => {
  const S = F.stats({}), st = F.init(c); let p = 0, i = 0;
  while (st.tick < maxT) {
    while (i < changes.length && changes[i][0] === st.tick) p = changes[i++][1];
    const ev = F.step(st, c, p, S);
    if (ev.includes('finish')) return { ok: true, t: st.finishTick, ms: F.timeMs(st), missed: st.missed };
    if (st.crash) return { ok: false, t: st.tick };
  }
  return { ok: false, t: st.tick };
};
let rnd = 12345; const R = () => (rnd = (rnd * 1103515245 + 12345) >>> 0) / 4294967296;
for (const id of ['r1', 'r2', 'r3']) {
  const c = courses[id], sol = solve(c, {}, 200);
  for (let k = 0; k < 40; k++) {
    let log = sol.log.map(x => x.slice());
    if (k > 0) { // varianti: sposta qualche cambio di qualche passo
      log = log.map(([t, p], i) => [i === 0 ? 0 : Math.max(0, t + Math.round((R() - 0.5) * (k % 5) * 4)), p]).sort((a, b) => a[0] - b[0]);
    }
    const r = sim(c, log);
    out.push({ mode: id, log: { p: log.filter(x => x[0] <= r.t), t: r.t }, expect: r.ok ? r.ms : null, missed: r.missed });
  }
  // registro truccato: tick dichiarato diverso
  const r = sim(c, sol.log);
  out.push({ mode: id, log: { p: sol.log, t: r.t - 30 }, expect: null });
}
require('fs').writeFileSync(process.argv[2], JSON.stringify(out));
console.log('casi', out.length, 'arrivati', out.filter(o => o.expect !== null).length);

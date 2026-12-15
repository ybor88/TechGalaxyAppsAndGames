const { SM, solve } = require('./flight_lib');
const F = SM.Flight;
// planata libera: quanto scende e a che velocità
const c = { zones: [], rects: [], circles: [], movers: [], rings: [], floor: 99999, ceil: -99999, finish: 1e9, start: [0, 300, 230] };
for (const p of [0, 1, -1]) { const st = F.init(c); const S = F.stats({}); for (let i = 0; i < 300; i++) F.step(st, c, p, S); console.log('pitch', p, '5s: x', st.x.toFixed(0), 'y', st.y.toFixed(0), 'vx', st.vx.toFixed(0), 'vy', st.vy.toFixed(0)); }
for (const [name, opt] of Object.entries({
  facile: { len: 5000, theme: 'bells' }, medio: { len: 6500, theme: 'grove', movers: 0.5 }, tempesta: { len: 7000, theme: 'storm', storm: true, movers: 0.6, drones: 0.5, wind: -60 },
})) {
  let ok = 0, miss = 0, tot = 0; const t0 = Date.now();
  for (let s = 1; s <= 8; s++) { const course = F.generate(s * 977, opt); const r = solve(course); tot++; if (r) { ok++; miss += r.st.missed; } }
  console.log(name, 'risolti', ok + '/' + tot, 'anelli mancati', miss, (Date.now() - t0) + 'ms');
}

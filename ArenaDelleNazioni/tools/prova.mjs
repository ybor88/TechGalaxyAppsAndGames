// Arena delle Nazioni — prova delle regole: ogni disciplina contro ogni disciplina, con due intelligenze. © Roberto Di Flumeri
import { Incontro, Mente, fighter } from '../../AIForge/pwa/ArenaDelleNazioni/lotta.js';
import { STILI, MOVES } from '../../AIForge/pwa/ArenaDelleNazioni/mosse.js';
for (const [k, s] of Object.entries(STILI)) for (const m of [...s.L, ...s.K, ...s.F, s.av, s.ind, s.P, ...s.S]) if (!MOVES[m]) console.log('mossa mancante', k, m);
const N = +process.argv[2] || 3, la = +process.argv[3] || .5, lb = +process.argv[4] || .5, K = Object.keys(STILI), W = {}, usate = new Set(); let T = 0, n = 0, tk = 0, err = 0, aw = 0;
for (const a of K) W[a] = [0, 0];
for (const a of K) for (const b of K) for (let i = 0; i < N; i++) {
  const A = fighter({ stile: a }), B = fighter({ stile: b }), m = new Incontro(A, B), x = new Mente(m, A, la), y = new Mente(m, B, lb); m.via(); let t = 0;
  while (t < 90 && m.fase === 'lotta') { x.passo(1 / 60); y.passo(1 / 60); m.passo(1 / 60); t += 1 / 60; for (const e of m.ev) if (e.k === 'tempo') tk++; m.ev.length = 0; if (![A.x, A.z, B.x, B.z, A.hp, B.hp].every(Number.isFinite)) { err++; break; } }
  if (m.fase === 'lotta') { err++; console.log('bloccato', a, b, A.st, B.st); }
  for (const p of [A, B]) for (const q in p.mosse) usate.add(q);
  T += t; n++; W[a][1]++; W[b][1]++; if (m.ultimo === A) { W[a][0]++; aw++; } else W[b][0]++;
}
console.log('incontri', n, 'durata media', (T / n).toFixed(1), 's, a tempo', tk, 'errori', err, 'vince A', (aw / n * 100).toFixed(0) + '%');
console.log(Object.entries(W).map(([k, [w, t]]) => [k, w / t]).sort((a, b) => b[1] - a[1]).map(([k, v]) => k + ' ' + (v * 100).toFixed(0)).join('  '));
console.log('mosse mai usate:', Object.keys(MOVES).filter((m) => !usate.has(m) && !MOVES[m].gesto).join(' ') || 'nessuna');

// Arena delle Nazioni — bilancia le discipline: ripete il torneo e corregge il peso dei colpi finché nessuna domina. © Roberto Di Flumeri
import { Incontro, Mente, fighter } from '../../AIForge/pwa/ArenaDelleNazioni/lotta.js';
import { STILI, EQ } from '../../AIForge/pwa/ArenaDelleNazioni/mosse.js';
const K = Object.keys(STILI);
for (let g = 0; g < 14; g++) {
  const W = Object.fromEntries(K.map((k) => [k, [0, 0]])); let T = 0, n = 0;
  for (const a of K) for (const b of K) for (let i = 0; i < 2; i++) { const A = fighter({ stile: a }), B = fighter({ stile: b }), m = new Incontro(A, B), x = new Mente(m, A, .55), y = new Mente(m, B, .55); m.via(); let t = 0; while (m.fase === 'lotta') { x.passo(1 / 60); y.passo(1 / 60); m.passo(1 / 60); m.ev.length = 0; t += 1 / 60; } T += t; n++; W[a][1]++; W[b][1]++; W[m.ultimo === A ? a : b][0]++; }
  const r = K.map((k) => W[k][0] / W[k][1]); console.log(g, 'min', Math.min(...r).toFixed(2), 'max', Math.max(...r).toFixed(2), 'durata', (T / n).toFixed(1)); K.forEach((k, i) => { EQ[k] = Math.max(.7, Math.min(1.6, EQ[k] * (1 - (r[i] - .5) * (g > 8 ? .22 : .5)))); });
}
console.log('export const EQ = ' + JSON.stringify(Object.fromEntries(K.map((k) => [k, +EQ[k].toFixed(2)]))) + ';');

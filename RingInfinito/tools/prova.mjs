// Ring Infinito — prova del regolamento: centinaia di incontri tra due intelligenze, senza grafica. © Roberto Di Flumeri
import { Match, Mente, atleta } from '../../AIForge/pwa/RingInfinito/match.js';
import { MOVES } from '../../AIForge/pwa/RingInfinito/colpi.js';
import { avversario, inAtleta } from '../../AIForge/pwa/RingInfinito/avversari.js';
const N = +process.argv[2] || 300; let err = 0, T = 0, S = 0, conti = 0, bri = 0, tutte = new Set(), tuffi = 0, min = 1e9, max = 0; const nomi = new Set(), arch = {};
for (let i = 1; i <= N; i++) {
  const A = avversario(7, i), B = avversario(99, i), a = atleta(inAtleta(A)), b = atleta(inAtleta(B)), m = new Match(a, b), x = new Mente(m, a, A.lv, A.car), y = new Mente(m, b, B.lv, B.car); nomi.add(A.nome); arch[A.tipo] = (arch[A.tipo] || 0) + 1;
  for (const p of [...A.prese, A.corsaMv, A.finaleMv, ...A.colpi, A.forte]) if (!MOVES[p]) { console.log('mossa mancante', p); err++; }
  m.via(); while (m.fase === 'lotta' && m.tempo < 900) { x.passo(1 / 60); y.passo(1 / 60); m.passo(1 / 60); m.ev.length = 0; if (![a.x, a.z, b.x, b.z, a.hp].every(Number.isFinite)) { err++; break; } }
  if (m.fase === 'lotta') { err++; console.log('mai finito', i, A.nome, B.nome, a.st, b.st, a.hp, b.hp); } T += m.tempo; min = Math.min(min, m.tempo); max = Math.max(max, m.tempo); S += m.stelle(); conti += m.conti; bri += m.brividi; tuffi += (a.usate.tuffo || 0) + (b.usate.tuffo || 0); for (const p of [a, b]) for (const q in p.usate) tutte.add(q);
}
console.log('incontri', N, 'errori', err, 'durata', (T / N).toFixed(0), `(${min.toFixed(0)}-${max.toFixed(0)})`, 'stelle', (S / N).toFixed(2), 'schienamenti', (conti / N).toFixed(1), 'quasi tre', (bri / N).toFixed(2), 'tuffi', (tuffi / N).toFixed(2), 'nomi diversi', nomi.size, '\nmosse viste', [...tutte].join(' '), '\n', arch);
// quanto vince chi gioca (capacità media) man mano che si sale
for (const lv of [1, 5, 10, 20, 40, 80]) { let w = 0; for (let k = 0; k < 60; k++) { const B = avversario(k, lv), g = Math.min(10, 2 + lv * .16), a = atleta({ forza: g, velocita: g, resistenza: g, tecnica: g, carisma: g, colpi: ['schiaffo', 'palmo', 'gomito'], forte: 'tettsui', prese: ['suplex', 'schianto', 'bomba'], corsaMv: 'lariat', finaleMv: 'cielo' }), b = atleta(inAtleta(B)), m = new Match(a, b), x = new Mente(m, a, .55), y = new Mente(m, b, B.lv, B.car); m.via(); while (m.fase === 'lotta' && m.tempo < 900) { x.passo(1 / 60); y.passo(1 / 60); m.passo(1 / 60); m.ev.length = 0; } if (m.vinto === a) w++; } console.log('livello', lv, 'vittorie giocatore medio', Math.round(w / .6) + '%'); }

// Arena delle Nazioni — carriera simulata: tre livelli di bravura affrontano tutte le nazioni nell'ordine consigliato. © Roberto Di Flumeri
import { readFileSync } from 'node:fs';
import { Incontro, Mente, fighter } from '../../AIForge/pwa/ArenaDelleNazioni/lotta.js';
import { PER } from '../../AIForge/pwa/ArenaDelleNazioni/nazioni.js';
import { STILI } from '../../AIForge/pwa/ArenaDelleNazioni/mosse.js';
import { COSTUMI } from '../../AIForge/pwa/ArenaDelleNazioni/costumi.js';
import * as S from '../../AIForge/pwa/ArenaDelleNazioni/salvataggio.js';
const POS = JSON.parse(readFileSync(new URL('../../AIForge/pwa/ArenaDelleNazioni/assets/mondo.json', import.meta.url))).pos;
const ord = ['forza', 'difesa', 'velocita', 'spirito'];
for (const [nome, liv, diff] of [['alle prime armi', .3, 0], ['alle prime armi', .3, 1], ['medio', .55, 1], ['bravo', .8, 1], ['bravo', .8, 2]]) {
  let s = S.nuovo(); s.me = S.lottatore0(); s = S.valido(JSON.parse(JSON.stringify(s))); const Q = [0, 1, 2, 3].map(() => [0, 0]); let bloccato = null, durata = 0, tot = 0, fine = false;
  for (let g = 0; g < 195 && !bloccato; g++) {
    for (let i = 0; s.punti > 0 && i < 40; i++) { const k = ord[i % 4]; if (s.stat[k] < S.MAXA) { s.stat[k]++; s.punti--; } }
    const c = S.consigli(s, POS)[0], n = PER[c]; let v = false;
    for (let t = 0; t < 40 && !v; t++) {
      const f = S.avversario(n, s, diff), A = fighter({ stile: s.me.stile, hp: 165, ...s.stat }), B = fighter(f), m = new Incontro(A, B, { round: 2 }), x = new Mente(m, A, liv), y = new Mente(m, B, f.liv); let r = 0;
      while (A.wins < 2 && B.wins < 2) { if (r++) m.nuovo(); m.via(); let k = 0; while (m.fase === 'lotta' && k++ < 6000) { x.passo(1 / 60); y.passo(1 / 60); m.passo(1 / 60); m.ev.length = 0; } durata += k / 60; }
      tot++; const q = Q[Math.min(3, g / 48.75 | 0)]; q[1]++; if (A.wins === 2) { v = true; q[0]++; fine = S.vittoria(s, n, 1).tutte; } else S.sconfitta(s, n);
    } if (!v) bloccato = c + ' dopo ' + g;
  }
  console.log(nome, 'difficoltà', diff, '| vittorie per quarto', Q.map(([a, b]) => b ? Math.round(a / b * 100) + '%' : '-').join(' '), '| incontri', tot, '| ore', (durata / 3600).toFixed(1), '| completato', fine, bloccato || '', '| stili', s.stili.length, 'costumi', s.costumi.length, fine ? '(mancano ' + Object.keys(STILI).filter((k) => !s.stili.includes(k)) + ' / ' + Object.keys(COSTUMI).filter((k) => !s.costumi.includes(k)) + ')' : '', 'punti', s.punti);
}

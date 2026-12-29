// Arena delle Nazioni — esordio: quanto resiste chi non fa nulla e quanto vince chi preme a caso nei primi incontri. © Roberto Di Flumeri
import { Incontro, Mente, fighter } from '../../AIForge/pwa/ArenaDelleNazioni/lotta.js';
import { PER } from '../../AIForge/pwa/ArenaDelleNazioni/nazioni.js';
import * as S from '../../AIForge/pwa/ArenaDelleNazioni/salvataggio.js';
for (const diff of [0, 1, 2]) for (const q of [0, 3, 6, 10]) {
  const s = S.nuovo(); s.me = S.lottatore0(); Object.keys(PER).filter((c) => c !== 'li').slice(0, q).forEach((c) => { s.vinte[c] = 1; });
  const prova = (caso) => { let vinti = 0, tempo = 0, N = 60; for (let i = 0; i < N; i++) {
    const f = S.avversario(PER.li, s, diff), A = fighter({ stile: s.me.stile, hp: 165, ...s.stat }), B = fighter(f), m = new Incontro(A, B, { round: 2 }), y = new Mente(m, B, f.liv, f.calma); m.via(); let k = 0, t = 0;
    while (m.fase === 'lotta' && k++ < 6000) { if (caso && (t -= 1 / 60) <= 0) { t = .3 + Math.random() * .3; const r = Math.random(); A.iz = m.dist() > 1.2 ? 1 : 0; m.tasto(A, r < .5 ? 'L' : r < .75 ? 'K' : 'F'); } y.passo(1 / 60); m.passo(1 / 60); m.ev.length = 0; }
    tempo += k / 60; vinti += A.wins; } return [Math.round(vinti / N * 100), (tempo / N).toFixed(0)]; };
  const a = prova(false), b = prova(true); console.log('difficoltà', diff, 'vittorie', q, '| fermo: K.O. in', a[1], 's | tasti a caso: round vinti', b[0] + '%');
}

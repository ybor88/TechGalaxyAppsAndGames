// Carla – Il gioco: partite automatiche per controllare l'equilibrio. node tools/prova.mjs  © Roberto Di Flumeri
import * as E from '../../AIForge/pwa/CarlaIlGioco/economia.js'; import { PRODOTTI, LOTTI, NEGOZI, SQUADRA, EVENTI, COLORI, MOTIVI, LETTERE } from '../../AIForge/pwa/CarlaIlGioco/dati.js';
const r = (l) => l[Math.floor(Math.random() * l.length)];
function gioca(bravo, max = 400) {
  const S = E.nuovo(Math.random() * 1e9 >>> 0), tappe = {}; S.marchio = { nome: 'Prova', colori: ['#f6efe4', '#1d1a1c'] }; let prestiti = 0;
  while (S.giorno < max) {
    if (S.lettera !== null) E.rispondi(S, bravo ? 0 : Math.floor(Math.random() * LETTERE[S.lettera].s.length));
    while (E.passaNegozio(S)) tappe['negozio' + S.negozio] = S.giorno; if (bravo) for (const q of SQUADRA) if (!S.squadra.includes(q.id) && S.liv >= q.liv && (S.storia.at(-1) || 0) > E.fisse(S) * 3 + q.paga * 4) E.assumi(S, q.id);
    for (let g = 0; S.azioni > 0 && g < 9; g++) {
      const viv = S.prodotti.filter((p) => p.vend); const vuoto = viv.find((p) => p.pezzi < E.domanda(S, p) * 1.2); if (vuoto) { if (vuoto.freschezza < .55 || !bravo) { vuoto.vend = false; continue; } const l = [...LOTTI.keys()].reverse().find((l) => E.costo(S, vuoto.id, vuoto.mat, l) < S.soldi * .5 && LOTTI[l][0] < E.domanda(S, vuoto) * 14); if (l !== undefined && E.rifornisci(S, vuoto.k, l)) continue; }
      if (viv.length < NEGOZI[S.negozio].posti) { const t = r(PRODOTTI.filter((p) => p.liv <= S.liv).slice(bravo ? -4 : 0)), p = { id: t.id, nome: 'x', c1: bravo ? '#f6efe4' : r(COLORI)[1], c2: bravo ? S.trend.colore : r(COLORI)[1], motivo: bravo ? S.trend.motivo : r(MOTIVI)[0], logo: bravo ? '#1d1a1c' : r(['#c9a04a', '#1d1a1c', '#ffffff']), mat: bravo ? 1 : Math.floor(Math.random() * 3) }; const v = E.giudizio(S, p).voto, l = [...LOTTI.keys()].reverse().find((l) => E.costo(S, p.id, p.mat, l) < S.soldi * .55); if (l !== undefined) { p.lotto = l; p.prezzo = Math.round(E.giusto(S, p.id, p.mat, v) * (bravo ? 1.05 : .5 + Math.random() * 1.2)); if (E.crea(S, p)) continue; } }
      const ev = EVENTI.filter((e) => e.liv <= S.liv && e.costo < S.soldi * .25).at(-1); if (ev && Math.random() < .3 && E.evento(S, ev.id)) continue;
      E.pubblica(S, viv[0]?.k, bravo ? S.umore.formato : 'foto', bravo ? S.umore.tono : 'elegante');
    }
    const n = E.notte(S); if (n.prestito) prestiti++; for (const l of n.livelli) tappe['liv' + l] = S.giorno; if (!Number.isFinite(S.soldi)) throw Error('NaN'); if (E.impero(S)) { tappe.IMPERO = S.giorno; break; }
  }
  return { S, tappe, prestiti };
}
for (const b of [true, false]) { const l = Array.from({ length: 20 }, () => gioca(b)); console.log(b ? 'attento' : 'a caso'); for (const k of ['liv2', 'liv3', 'liv5', 'negozio1', 'negozio2', 'negozio3', 'liv9', 'negozio4', 'liv12', 'negozio5', 'IMPERO']) { const v = l.map((x) => x.tappe[k]).filter(Boolean).sort((a, b) => a - b); console.log(' ', k.padEnd(9), v.length + '/20', 'giorno', v[v.length >> 1] ?? '-'); } const z = l[0].S; console.log('  soldi', Math.round(z.soldi), 'fan', z.fan, 'fiducia', Math.round(z.fid), 'prestiti medi', l.reduce((a, x) => a + x.prestiti, 0) / 20); }

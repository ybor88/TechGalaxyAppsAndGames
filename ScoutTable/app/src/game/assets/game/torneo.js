// ScoutTable Game — il torneo a eliminazione diretta: tabellone da 4 o 8 squadre, partite giocate o simulate, coppa finale.
// Ogni partita ha già il suo seme: vederla o simularla dà lo stesso risultato. © Roberto Di Flumeri
import { simulaCalcio, simulaBasket } from './motore.js'; import { valore } from './mvp.js';
const seme = () => (Math.random() * 2 ** 31) | 0, mischia = (l) => { const a = l.slice(); for (let i = a.length - 1; i > 0; i--) { const j = (Math.random() * (i + 1)) | 0; [a[i], a[j]] = [a[j], a[i]]; } return a; };
export const FASI = { 4: ['Quarti', 'Quarti di finale'], 2: ['Semifinali', 'Semifinale'], 1: ['Finale', 'Finale'] };

/** squadre: elenco completo delle squadre (4 o 8); mia: id di quella che si segue, o null. */
export function crea(sport, squadre, mia, nome, modo) {
  const l = mischia(squadre), n = l.length, turni = []; for (let k = n / 2; k >= 1; k /= 2) turni.push(Array.from({ length: k }, () => ({ a: null, b: null, seme: seme(), ris: null }))); turni[0].forEach((p, i) => { p.a = i * 2; p.b = i * 2 + 1; }); return { id: Date.now(), sport, nome: nome || 'Coppa ScoutTable', squadre: l, mia: mia ? l.findIndex((q) => q.id === mia) : -1, turni, modo, vince: null };
}
export const fase = (t, r) => FASI[t.turni[r].length];
/** La prossima partita da decidere: prima quelle delle altre squadre, poi la propria; null a torneo finito. */
export function prossima(t) { for (let r = 0; r < t.turni.length; r++) { const l = t.turni[r].map((p, i) => ({ p, r, i })).filter((x) => !x.p.ris); if (l.length) return l.find((x) => x.p.a === t.mia || x.p.b === t.mia) || l[0]; } return null; }
export const turnoAttuale = (t) => { const r = t.turni.findIndex((l) => l.some((p) => !p.ris)); return r < 0 ? t.turni.length - 1 : r; };

/** Il risultato da scrivere nel tabellone, dal riassunto della partita. */
export function risultato(sim) {
  const top = [0, 1].map((s) => { const l = Object.entries(sim.perG[s]).map(([i, q]) => ({ i: +i, v: sim.sport === 'calcio' ? q.gol : q.pti })).filter((x) => x.v > 0).sort((a, b) => b.v - a.v); return sim.sport === 'calcio' ? l : l.slice(0, 4); });
  return { P: sim.punti.slice(), R: sim.rigori, s: !!sim.supplementari, v: sim.vince, top, mv: [0, 1].map((s) => Object.entries(sim.perG[s]).map(([i, q]) => ({ i: +i, v: Math.round(valore(sim.sport, q) * 10) / 10 })).sort((a, b) => b.v - a.v).slice(0, 5)) };
}
export function simula(t, r, i) { const p = t.turni[r][i], A = t.squadre[p.a], B = t.squadre[p.b]; registra(t, r, i, risultato((t.sport === 'calcio' ? simulaCalcio : simulaBasket)(A, B, p.seme, { secca: true }))); return p.ris; }
export function registra(t, r, i, ris) { const p = t.turni[r][i]; if (!p || p.ris) return; p.ris = ris; const v = ris.v ? p.b : p.a; if (r + 1 < t.turni.length) t.turni[r + 1][i >> 1][i % 2 ? 'b' : 'a'] = v; else t.vince = v; }
/** L'MVP del torneo: somma di quanto ha inciso in ogni partita, con un premio per chi ha vinto la coppa. Null se il torneo non è finito. */
export function mvp(t) { if (t.vince == null) return null; const m = new Map(); for (const l of t.turni) for (const p of l) if (p.ris && p.ris.mv) p.ris.mv.forEach((x, s) => { const q = s ? p.b : p.a; for (const y of x) { const k = q + '|' + y.i, o = m.get(k) || { i: y.i, q, v: 0, n: 0 }; o.v += y.v * (q === t.vince ? 1.2 : 1); o.n++; m.set(k, o); } }); return [...m.values()].sort((a, b) => b.v - a.v)[0] || null; }
/** Marcatori del torneo (gol o punti), sommati tra le partite. */
export function marcatori(t, n = 5) { const m = new Map(); for (const l of t.turni) for (const p of l) if (p.ris) p.ris.top.forEach((x, s) => { const q = s ? p.b : p.a; for (const y of x) { const k = q + '|' + y.i, o = m.get(k) || { i: y.i, q, v: 0 }; o.v += y.v; m.set(k, o); } }); return [...m.values()].sort((a, b) => b.v - a.v).slice(0, n); }

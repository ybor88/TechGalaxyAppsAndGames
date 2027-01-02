// ScoutTable Game — il copione: decide COME si vede ogni azione (post, arresto e tiro, blocco, schiacciata, punizione, rigore…) e quali azioni
// mostrare, perché la partita sia varia. Il risultato e i punti restano quelli del motore. © Roberto Di Flumeri
import { caso } from './motore.js';
const clamp = (v, a, b) => (v < a ? a : v > b ? b : v);

/** Completa gli eventi di una partita simulata. Stesso seme, stesso copione: si può sospendere e riprendere. */
export function copione(p, sq, seme) { const r = caso((seme ^ 0x3c6ef372) >>> 0); (p.sport === 'calcio' ? calcio : basket)(p, sq, r); return p; }

function basket(p, sq, r) {
  let prima = '', sch = 0; const scegli = (l) => { const t = l.filter((x) => x[1] > 0).map((x) => [x[0], x[1] * (x[0] === prima ? .25 : 1)]); let q = r() * t.reduce((a, x) => a + x[1], 0); for (const [k, w] of t) if ((q -= w) <= 0) return (prima = k); return t[0][0]; };
  p.eventi.forEach((e, i) => {
    if (e.tipo !== 'azione' || e.fine !== 'tiro') return; const g = sq[e.sq].giocatori[e.tiratore], t = g.taglia ?? 3, off = e.inizio === 'rimbalzo off';
    // un canestro da sotto può essere una schiacciata: vale sempre due punti
    if (e.modo === 'entrata' && e.dentro && e.stoppa == null && !sq[e.sq].femminile && r() < clamp((t - 1.4) * .13 + (e.contro ? .3 : 0) + (sch < 4 ? .1 : 0), .03, .6)) { e.modo = 'schiacciata'; e.importanza += 5; } if (e.modo === 'schiacciata') sch++;
    const alto = t >= 3.3, medio = t >= 2.3; if (off) { e.gioco = 'rimbalzo'; return; }
    if (e.contro) { e.gioco = e.modo === 'tiro' ? 'arresto' : 'contropiede'; return; }
    if (e.modo === 'gancio') { e.gioco = 'post'; return; }
    if (e.modo === 'tiro') e.gioco = e.tre ? scegli([['scarico', e.assist != null ? 3 : 0], ['uscita', e.assist != null ? 2.4 : 0], ['indietro', 2], ['arresto', 1.2], ['blocco', 1.4]]) : scegli([['post', e.dist < 5.3 ? (alto ? 3.4 : medio ? 1.5 : .5) : 0], ['arresto', 2.6], ['indietro', 1.3], ['blocco', 1.3], ['uscita', e.assist != null ? 1.2 : 0]]);
    else e.gioco = scegli([['post', alto ? 2.2 : medio ? .7 : .1], ['uno', alto ? 1 : 2.4], ['blocco', alto ? .5 : 1.8], ['taglio', e.assist != null ? 2 : 0]]);
  });
}

function calcio(p, sq, r) {
  const E = p.eventi, tiri = E.filter((e) => e.tipo === 'azione' && !e.serie && e.fine === 'tiro'), vere = tiri.filter((e) => e.modo === 'punizione').length; let pun = Math.max(0, 2 + r.int(2) - vere), rig = tiri.some((e) => e.modo === 'rigore') ? 0 : r() < .5 ? 1 : 0;
  const fallo = (e) => { const s = e.sq, o = 1 - s, campo = (q, t) => { const c = new Set(p.formazioni[q].titolari); for (const x of E) { if (x === e) break; if (x.tipo === 'cambio' && x.sq === q) { c.delete(x.esce); c.add(x.entra); } else if (x.cartellino && x.cartellino !== 'giallo' && 1 - x.sq === q) c.delete(x.falloDi); } return [...c].filter((i) => sq[q].giocatori[i].ruolo !== 'P' && t(sq[q].giocatori[i])); }; const D = campo(o, (g) => g.ruolo !== 'A'), A = campo(s, (g) => g.ruolo !== 'D'); if (!D.length || !A.length) return false; e.primaFallo = { falloDi: r.scegli(D), su: r.scegli(A) }; p.stat[o].falli++; return true; };
  const buoni = tiri.filter((e) => e.modo === 'piede' && e.assist == null && e.esito !== 'murato' && e.inizio !== 'corner' && e.inizio !== 'calcio inizio'); for (let i = buoni.length - 1; i > 0; i--) { const j = r.int(i + 1); [buoni[i], buoni[j]] = [buoni[j], buoni[i]]; }
  for (const e of buoni) { if (rig && e.dist < 15 && fallo(e)) { rig--; Object.assign(e, { modo: 'rigore', inizio: 'rigore', dist: 11, latoTiro: 0, passaggi: 0, cross: false }); e.importanza = Math.max(9, e.importanza); } else if (pun && e.dist >= 14 && fallo(e)) { pun--; Object.assign(e, { modo: 'punizione', inizio: 'punizione', dist: clamp(e.dist + 3, 18.5, 27), passaggi: 0, cross: false }); } }
  for (const e of E) if (e.tipo === 'azione' && e.fine === 'contrasto') e.scivola = r() < .7;
}

/** Le azioni da mostrare: le decisive, e poi un po' di tutto, in ordine di importanza dentro ogni genere. */
export function scelta(p) {
  const calcio = p.sport === 'calcio', E = p.eventi, s = new Set(), gen = {}; E.forEach((e, i) => { if (e.tipo !== 'azione' || e.serie) { if (e.serie || ['inizio', 'intervallo', 'quarto', 'fine'].includes(e.tipo)) s.add(i); return; } for (const k of calcio ? genereC(e) : genereB(e, E[i + 1])) (gen[k] ??= []).push(i); });
  const quote = calcio ? { gol: 99, rigore: 3, rosso: 2, punizione: 3, palo: 2, parata: 4, scivolata: 2, giallo: 2, testa: 2, angolo: 1, tiro: 2 } : { finale: 8, schiacciata: 8, rubata: 3, post: 5, stoppata: 4, arresto: 4, indietro: 3, tripla: 4, blocco: 2, gioco3: 2, entrata: 3 };
  for (const k in quote) (gen[k] || []).filter((i) => !s.has(i)).sort((a, b) => E[b].importanza - E[a].importanza).slice(0, quote[k]).forEach((i) => { s.add(i); if (k === 'rubata') s.add(i + 1); if (calcio && E[i].fine === 'fallo' && E[i + 1] && E[i + 1].fine === 'tiro') s.add(i + 1); if (calcio && E[i].modo === 'rigore' && E[i - 1] && E[i - 1].fine === 'fallo') s.add(i - 1); });
  E.map((e, i) => [e, i]).filter((x) => x[0].tipo === 'timeout').sort((a, b) => b[0].importanza - a[0].importanza).slice(0, calcio ? 4 : 2).forEach((x) => s.add(x[1])); return [...s].sort((a, b) => a - b);
}
const genereC = (e) => (e.fine === 'tiro' ? [e.esito === 'gol' && 'gol', e.modo === 'rigore' && 'rigore', e.modo === 'punizione' && 'punizione', e.esito === 'palo' && 'palo', e.esito === 'parata' && 'parata', e.modo === 'testa' && 'testa', e.esito !== 'murato' && 'tiro'] : e.fine === 'fallo' ? [e.cartellino && (e.cartellino === 'giallo' ? 'giallo' : 'rosso'), e.importanza >= 9 && 'rigore'] : [e.fine === 'contrasto' && e.scivola && 'scivolata', e.inizio === 'corner' && 'angolo']).filter(Boolean);
const genereB = (e, dopo) => (e.fine === 'rubata' ? [dopo && dopo.tipo === 'azione' && dopo.contro && dopo.dentro && 'rubata'] : e.fine !== 'tiro' ? [] : [e.importanza >= 9.5 && e.modo !== 'schiacciata' && 'finale', e.modo === 'schiacciata' && 'schiacciata', e.stoppa != null && 'stoppata', ...(e.dentro ? [e.fallo && 'gioco3', ['post', 'arresto', 'indietro', 'blocco'].includes(e.gioco) && e.gioco, e.tre && 'tripla', e.modo === 'entrata' && 'entrata'] : [])]).filter(Boolean);

// ScoutTable Game — il motore della partita: dalle statistiche dei giocatori alla sequenza completa delle azioni.
// Con lo stesso seme la partita è sempre la stessa: così si può sospendere e riprendere da qualsiasi azione.
// © Roberto Di Flumeri
import { undici, quintetto } from './dati.js';
export function caso(seme) { let a = seme >>> 0; const r = () => { a = (a + 0x6D2B79F5) | 0; let t = Math.imul(a ^ (a >>> 15), 1 | a); t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t; return ((t ^ (t >>> 14)) >>> 0) / 4294967296; }; r.tra = (x, y) => x + (y - x) * r(); r.int = (n) => (r() * n) | 0; r.scegli = (l, peso) => { let s = 0; const p = l.map((x) => { const w = Math.max(0, peso ? peso(x) : 1); s += w; return w; }); if (s <= 0) return l[(r() * l.length) | 0]; let k = r() * s; for (let i = 0; i < l.length; i++) if ((k -= p[i]) <= 0) return l[i]; return l[l.length - 1]; }; r.gauss = () => Math.sqrt(-2 * Math.log(1 - r())) * Math.cos(6.2832 * r()); return r; }
const clamp = (v, a, b) => (v < a ? a : v > b ? b : v), som = (l, f) => l.reduce((a, x) => a + (f(x) || 0), 0);

// ================================================================ CALCIO
const MEDIA_GOL = 1.35;
/** Forza d'attacco e di difesa rispetto alla media, dai gol fatti e subiti e da chi va in campo. */
export function forzaCalcio(sq, T) {
  const G = T.titolari.map((i) => sq.giocatori[i]), g11 = som(G, (g) => g.g90), att = clamp(((sq.gf * .55 + g11 * .45) || 1) / MEDIA_GOL, .4, 2.6) ** .8, gs = sq.gs ?? MEDIA_GOL / att ** .5, dif = clamp(gs / MEDIA_GOL, .35, 2.4) ** .8;
  return { att, dif, controllo: (att / dif) ** .5 };
}
/** opz.secca: gara a eliminazione diretta, con supplementari e rigori se serve. opz.pause === false: regole della versione 0.4, per le partite sospese allora. */
export function simulaCalcio(A, B, seme, opz = {}) {
  const r = caso(seme), sq = [A, B], T = [undici(A), undici(B)], F = [forzaCalcio(A, T[0]), forzaCalcio(B, T[1])], lam = [0, 1].map((i) => clamp(MEDIA_GOL * F[i].att * F[1 - i].dif, .2, 5.2)), poss = clamp(F[0].controllo / (F[0].controllo + F[1].controllo), .33, .67);
  const campo = T.map((t) => t.titolari.slice()), pan = T.map((t) => t.panchina.slice()), g = (s, i) => sq[s].giocatori[i], ev = [], P = [0, 0], recuperi = [1 + r.int(3), 2 + r.int(4)], fasi = 146;
  const stat = [0, 1].map(() => ({ tiri: 0, porta: 0, angoli: 0, falli: 0, gialli: 0, rossi: 0, fuorigioco: 0, passaggi: 0, possesso: 0 })), perG = [{}, {}], di = (s, i) => (perG[s][i] ??= { gol: 0, assist: 0, tiri: 0, parate: 0, giallo: 0, rosso: 0, min: 0 });
  const tiriAttesi = lam.map((l) => clamp(l / .108, 5, 24)), quota = [poss, 1 - poss];
  // sostituzioni previste
  const cambi = []; for (const s of [0, 1]) { const n = Math.min(3 + r.int(3), pan[s].length); for (let k = 0; k < n; k++) cambi.push({ t: 60 * r.tra(54, 86), s }); } cambi.sort((a, b) => a.t - b.t);
  // regole vere: tre finestre a testa durante il gioco, più l'intervallo; si cambia a gioco fermo
  const pause = opz.pause !== false, rp = caso(seme ^ 0x5bd1e995); if (pause) { for (const s of [0, 1]) { const l = cambi.filter((c) => c.s === s), tt = l.map((c) => c.t), n = l.length; l.forEach((c, k) => { c.t = tt[n > 3 ? [0, Math.ceil(n / 3), Math.ceil(n * 2 / 3)][Math.floor(k * 3 / n)] : k]; }); } cambi.sort((a, b) => a.t - b.t || a.s - b.s); }
  const sostituisci = (s, t, altro) => { if (!pan[s].length) return null; const esce = r.scegli(sulCampo(s), (i) => 1 + (perG[s][i]?.giallo ? 1.5 : 0) + (g(s, i).ruolo === 'A' ? .6 : 0)); if (esce == null) return null; const ru = g(s, esce).ruolo, entra = r.scegli(pan[s], (i) => (g(s, i).ruolo === ru ? 6 : 1) * (g(s, i).min + 200)); pan[s].splice(pan[s].indexOf(entra), 1); campo[s][campo[s].indexOf(esce)] = entra; const c = { tipo: 'cambio', t, sq: s, esce, entra, P: P.slice(), ...altro }; ev.push(c); return c; };
  let palla = 0, inizio = 'calcio inizio', t = 0, tempo = 1, x0 = .5, lato = 0;
  const fine = [45 * 60 + recuperi[0] * 60, 90 * 60 + recuperi[1] * 60], sulCampo = (s, f) => campo[s].filter((i) => (f ? f(g(s, i)) : g(s, i).ruolo !== 'P'));
  const tiratoreDi = (s, testa) => r.scegli(sulCampo(s), (i) => { const p = g(s, i); return (p.g90 + .015) * (testa && p.ruolo === 'D' ? 2.4 : 1) * (p.ruolo === 'A' ? 1.15 : 1); }), assistDi = (s, no) => r.scegli(sulCampo(s).filter((i) => i !== no), (i) => g(s, i).a90 + .02), portiere = (s) => campo[s].find((i) => g(s, i).ruolo === 'P') ?? campo[s][0];
  ev.push({ tipo: 'inizio', t: 0, sq: 0, P: [0, 0] });
  while (true) {
    if (!pause || !['recupero', 'portiere', 'rigore'].includes(inizio)) while (cambi.length && cambi[0].t <= t) sostituisci(cambi.shift().s, t, pause ? { tempo } : null);
    const s = palla, o = 1 - s, dur = r.tra(22, 62) * (inizio === 'corner' ? .6 : 1) * (inizio === 'rigore' ? .7 : 1), e = { tipo: 'azione', t, dur, sq: s, inizio, x0, lato, passaggi: 0, tempo };
    let pTiro = tiriAttesi[s] / (fasi * quota[s]) * (tempo === 2 && P[s] < P[o] && t > 75 * 60 ? 1.35 : 1) * (campo[s].length / 11) * (11 / campo[o].length); if (inizio === 'corner') pTiro = .3; if (inizio === 'punizione' && x0 > .62) pTiro *= 2; if (inizio === 'rigore') pTiro = 1; if (inizio === 'recupero' && x0 > .5) pTiro *= 1.5;
    stat[s].possesso += dur;
    if (r() < pTiro) {
      // tipo di occasione: probabilità di gol di base, poi forza di tiratore, difesa e portiere
      const rig = inizio === 'rigore', dir = inizio === 'punizione' && x0 > .7 && r() < .45, testa = !rig && !dir && (inizio === 'corner' ? r() < .72 : r() < .16), [q, dm] = rig ? [.77, 11] : dir ? [.07, r.tra(19, 27)] : testa ? [.105, r.tra(5, 10)] : r.scegli([[.36, r.tra(5, 8), 1.1], [.17, r.tra(9, 14), 3.2], [.075, r.tra(15, 19), 2.6], [.035, r.tra(20, 29), 2]], (x) => x[2]);
      const ti = tiratoreDi(s, testa), as = rig || dir || r() > .78 ? null : assistDi(s, ti), k = rig ? 1 : Math.max(.1, lam[s] - .1) / (tiriAttesi[s] * .152), pg = clamp(q * k * clamp((g(s, ti).g90 / .22) ** .12, .8, 1.2), .01, .92), u = r();
      const esito = u < pg ? 'gol' : u < pg + (1 - pg) * (rig ? .72 : .36) ? 'parata' : u < pg + (1 - pg) * (rig ? .78 : .4) ? 'palo' : rig || u < pg + (1 - pg) * .8 ? 'fuori' : 'murato';
      Object.assign(e, { fine: 'tiro', tiratore: ti, assist: as, modo: rig ? 'rigore' : dir ? 'punizione' : testa ? 'testa' : 'piede', cross: testa || (as != null && r() < .25), dist: dm, latoTiro: r.tra(-1, 1), esito, mira: [r.tra(-1, 1), r()], passaggi: rig || dir ? 0 : inizio === 'corner' ? 1 : 2 + r.int(5), portiere: portiere(o) });
      stat[s].tiri++; di(s, ti).tiri++; if (esito === 'gol' || esito === 'parata') stat[s].porta++; if (esito === 'parata') di(o, e.portiere).parate++;
      if (esito === 'gol') { P[s]++; di(s, ti).gol++; if (as != null) di(s, as).assist++; palla = o; inizio = 'calcio inizio'; x0 = .5; }
      else if (esito === 'parata') { e.deviata = r() < .45; if (e.deviata) { palla = s; inizio = 'corner'; stat[s].angoli++; x0 = 1; } else { palla = o; inizio = 'portiere'; x0 = .06; } }
      else if (esito === 'murato') { if (r() < .45) { palla = s; inizio = 'corner'; stat[s].angoli++; x0 = 1; } else { palla = o; inizio = 'recupero'; x0 = .18; } }
      else { palla = o; inizio = 'rinvio'; x0 = .06; }
      e.importanza = esito === 'gol' ? 10 : esito === 'palo' ? 7 : rig ? 9 : esito === 'parata' ? 3 + q * 9 : q > .3 ? 4 : 1 + q * 5;
    } else {
      const v = r(); e.passaggi = 1 + r.int(5); e.xf = clamp(r.tra(.42, .9) * (x0 > .6 ? 1.05 : 1), .3, .93); e.latoF = r.tra(-1, 1);
      if (v < .17) { // fallo
        const chi = r.scegli(sulCampo(o), (i) => (g(o, i).ruolo === 'A' ? .5 : 1) * (1 + (g(o, i).falli || g(o, i).gialli) / Math.max(3, g(o, i).pres))), su = r.scegli(sulCampo(s), (i) => (g(s, i).ruolo === 'D' ? .5 : 1)), area = e.xf > .85 && Math.abs(e.latoF) < .5 && r() < .3, c = r(), pc = clamp((g(o, chi).gialli / Math.max(4, g(o, chi).pres)) * .9 + .07, .05, .34), rosso = c < .006 + g(o, chi).rossi * .004;
        Object.assign(e, { fine: 'fallo', falloDi: chi, su }); stat[o].falli++; const S = di(o, chi); if (rosso) e.cartellino = 'rosso'; else if (c < pc) { e.cartellino = S.giallo ? 'secondo giallo' : 'giallo'; S.giallo++; stat[o].gialli++; } if (e.cartellino && e.cartellino !== 'giallo') { S.rosso = 1; stat[o].rossi++; campo[o] = campo[o].filter((i) => i !== chi); e.importanza = 8; }
        if (area) { inizio = 'rigore'; x0 = .895; e.xf = .9; e.importanza = Math.max(e.importanza || 0, 9); } else { inizio = 'punizione'; x0 = e.xf; }
      } else if (v < .21) { e.fine = 'fuorigioco'; e.xf = clamp(e.xf, .66, .88); stat[s].fuorigioco++; palla = o; inizio = 'punizione'; x0 = 1 - e.xf; }
      else if (v < .34) { e.fine = 'rimessa'; e.latoF = r() < .5 ? -1 : 1; palla = r() < .55 ? o : s; inizio = 'rimessa'; x0 = palla === s ? e.xf : 1 - e.xf; }
      else if (v < .375 && e.xf > .6) { e.fine = 'angolo'; palla = s; inizio = 'corner'; x0 = 1; stat[s].angoli++; }
      else { e.fine = r() < .55 ? 'intercetto' : 'contrasto'; palla = o; inizio = 'recupero'; x0 = 1 - e.xf; }
      e.importanza ??= 0;
    }
    stat[s].passaggi += Math.round(e.passaggi + dur / 7); lato = e.fine === 'tiro' ? 0 : inizio === 'corner' ? (r() < .5 ? -1 : 1) : e.latoF ?? 0; if (palla !== s && inizio !== 'rimessa') lato = -lato; e.poi = { palla, inizio, x0, lato }; e.P = P.slice(); ev.push(e); t += dur;
    if (tempo === 1 && t >= fine[0] && inizio !== 'rigore') { const iv = { tipo: 'intervallo', t: 45 * 60, P: P.slice(), rec: recuperi[0], poi: 2 }; ev.push(iv);
      // qualche cambio si fa già negli spogliatoi, più spesso se si perde
      if (pause) { iv.cambiIn = []; for (const s of [0, 1]) { const u = rp(), sotto = P[s] < P[1 - s], n = u < (sotto ? .22 : .06) ? 2 : u < (sotto ? .65 : .32) ? 1 : 0; for (let k = 0; k < n; k++) { const q = cambi.findIndex((c) => c.s === s); if (q < 0) break; cambi.splice(q, 1); const c = sostituisci(s, 45 * 60, { spogliatoio: true, tempo: 2 }); if (c) iv.cambiIn.push(c); } } }
      tempo = 2; t = 45 * 60; palla = 1; inizio = 'calcio inizio'; x0 = .5; lato = 0; }
    else if (tempo === 2 && t >= fine[1] && inizio !== 'rigore' && inizio !== 'corner') { if (!opz.secca || P[0] !== P[1]) break; ev.push({ tipo: 'intervallo', t: 5400, P: P.slice(), poi: 3 }); tempo = 3; t = 5400; palla = r.int(2); inizio = 'calcio inizio'; x0 = .5; lato = 0; }
    else if (tempo === 3 && t >= 6300 && inizio !== 'rigore') { ev.push({ tipo: 'intervallo', t: 6300, P: P.slice(), poi: 4 }); tempo = 4; t = 6300; palla = 1 - palla; inizio = 'calcio inizio'; x0 = .5; lato = 0; }
    else if (tempo === 4 && t >= 7200 && inizio !== 'rigore' && inizio !== 'corner') break;
  }
  // tiri di rigore: cinque a testa, poi a oltranza; si ferma quando il risultato è deciso
  let R = null; if (opz.secca && P[0] === P[1]) {
    R = [0, 0]; const chi = [0, 1].map((s) => campo[s].slice().sort((a, b) => (g(s, a).ruolo === 'P') - (g(s, b).ruolo === 'P') || g(s, b).g90 - g(s, a).g90)), n = [0, 0]; let s = r.int(2); ev.push({ tipo: 'intervallo', t: 7200, P: P.slice(), poi: 5 }); tempo = 5;
    const deciso = () => { const [a, b] = R, ra = Math.max(0, 5 - n[0]), rb = Math.max(0, 5 - n[1]); return n[0] >= 5 && n[1] >= 5 ? n[0] === n[1] && a !== b : a > b + rb || b > a + ra; };
    while (!deciso()) { const o = 1 - s, ti = chi[s][n[s] % chi[s].length], pg = clamp(.75 + (g(s, ti).g90 - .15) * .15 - (g(s, ti).ruolo === 'P' ? .12 : 0), .55, .88), u = r(), esito = u < pg ? 'gol' : u < pg + (1 - pg) * .62 ? 'parata' : u < pg + (1 - pg) * .74 ? 'palo' : 'fuori', prima = R.slice(); if (esito === 'gol') R[s]++; n[s]++; ev.push({ tipo: 'azione', serie: true, n: n[s], t: 7200, dur: 20, tempo: 5, sq: s, inizio: 'rigore', fine: 'tiro', modo: 'rigore', x0: .895, lato: 0, passaggi: 0, tiratore: ti, assist: null, cross: false, dist: 11, latoTiro: 0, esito, mira: [r.tra(-1, 1), r()], deviata: true, portiere: portiere(o), importanza: 9, P: P.slice(), R0: prima, R: R.slice(), poi: { palla: o, inizio: 'rigore', x0: .895, lato: 0 } }); s = o; }
  }
  const v = R || P; ev.push({ tipo: 'fine', t: tempo > 2 ? 7200 : fine[1], P: P.slice(), R });
  return { sport: 'calcio', eventi: ev, formazioni: T, punti: P, rigori: R, supplementari: tempo > 2, vince: v[0] === v[1] ? -1 : v[0] > v[1] ? 0 : 1, stat, perG, lam, recuperi };
}

// ================================================================ BASKET
/** Le pause che ha chi allena: FIBA (due nella prima metà, tre nella seconda, una a supplementare) o NBA (sette, al massimo quattro nell'ultimo quarto). */
export const pauseRimaste = (usati, s, q, nba) => { const l = usati.filter((x) => x.s === s); if (q > 4) return (nba ? 2 : 1) - l.filter((x) => x.q === q).length; if (nba) return Math.min(7 - l.length, q === 4 ? 4 - l.filter((x) => x.q === 4).length : 9); return q <= 2 ? 2 - l.filter((x) => x.q <= 2).length : 3 - l.filter((x) => x.q > 2).length; };
export function simulaBasket(A, B, seme, opz = {}) {
  const r = caso(seme), sq = [A, B], g = (s, i) => sq[s].giocatori[i], Q = Math.max(A.quarto || 10, B.quarto || 10) * 60, per40 = Q * 4 / 60 / 48, ids = sq.map((q) => q.giocatori.map((_, i) => i).slice(0, 11));
  const poss1 = (q) => { const m = som(q.giocatori, (p) => p.min) || 240, k = 240 / m; return clamp(k * som(q.giocatori, (p) => p.a2 + p.a3 + .44 * p.al + p.perse - p.off * .9), 76, 112) * (som(q.giocatori, (p) => p.min) > 222 ? 1 : 1.05); }, passo = (poss1(A) + poss1(B)) / 2 * per40, durM = Q * 4 / (passo * 2);
  const dif = sq.map((q) => { const m = 240 / (som(q.giocatori, (p) => p.min) || 240); return clamp(1 - (som(q.giocatori, (p) => p.stop + p.rec) * m - 12.5) * .007 - (som(q.giocatori, (p) => p.dif) * m - 32) * .003, .92, 1.08); });
  // minuti obiettivo: 5 giocatori × durata, in proporzione alla media di stagione
  const obiettivo = sq.map((q, s) => { const w = ids[s].map((i) => Math.max(0, g(s, i).min - 3) ** 1.15), tot = som(w, (x) => x), o = {}; ids[s].forEach((i, k) => { o[i] = Math.min(Q * 4 * .88, w[k] / tot * 5 * Q * 4); }); return o; }), giocati = [{}, {}];
  const stat = [0, 1].map(() => ({ t2: 0, m2: 0, t3: 0, m3: 0, tl: 0, ml: 0, rimbalzi: 0, assist: 0, recuperi: 0, stoppate: 0, perse: 0, falli: 0, quarti: [] })), perG = [{}, {}], di = (s, i) => (perG[s][i] ??= { pti: 0, rimb: 0, assist: 0, rec: 0, stop: 0, perse: 0, falli: 0, m: 0, t: 0, m3: 0, t3: 0, min: 0 });
  const scegliCinque = (s, resta, ultimi) => { const fuori = (i) => (perG[s][i]?.falli || 0) >= (Q >= 720 ? 6 : 5); const v = ids[s].filter((i) => !fuori(i)).map((i) => ({ i, p: ultimi ? g(s, i).min : (obiettivo[s][i] - (giocati[s][i] || 0)) / resta + g(s, i).min * .004 })).sort((a, b) => b.p - a.p), c = v.slice(0, 5); // non più di tre lunghi o tre piccoli
    for (const [t0, t1] of [[4, 6], [0, 2.4]]) { const gr = c.filter((x) => g(s, x.i).taglia >= t0 && g(s, x.i).taglia <= t1); if (gr.length > 3) { const q = v.slice(5).find((x) => !(g(s, x.i).taglia >= t0 && g(s, x.i).taglia <= t1)); if (q) c[c.indexOf(gr[gr.length - 1])] = q; } } return quintetto(sq[s], c.map((x) => x.i)); };
  let campo = [0, 1].map((s) => quintetto(sq[s], ids[s].slice(0, 5))); const P = [0, 0], ev = [], inizioC = campo.map((c) => c.slice());
  ev.push({ tipo: 'inizio', t: 0, q: 1, clock: Q, campo: campo.map((c) => c.slice()), P: [0, 0] });
  let palla = r() < .5 ? 0 : 1, primo = palla, inizio = 'palla due', q = 1, clock = Q, segm = 0;
  const cambia = () => { const resta = Math.max(60, (4 - q) * Q + clock), finale = q >= 4 && clock < Q * .45; const n = [0, 1].map((s) => scegliCinque(s, resta, finale)), c = []; for (const s of [0, 1]) { const esc = campo[s].filter((i) => !n[s].includes(i)), ent = n[s].filter((i) => !campo[s].includes(i)); if (esc.length) c.push({ s, esc, ent }); } campo = n; return c; };
  const libero = (s, i, n, e) => { const x = []; for (let k = 0; k < n; k++) { const d = r() < g(s, i).pl; x.push(d); stat[s].tl++; if (d) { stat[s].ml++; P[s]++; di(s, i).pti++; e.punti = (e.punti || 0) + 1; } } e.liberi = x; e.lunetta = i; };
  // ---------- timeout: chi subisce un parziale lo spezza, nel finale si disegna l'azione, ogni tanto si rifiata ----------
  const pause = opz.pause !== false, rp = caso(seme ^ 0x5bd1e995), usati = [], corsa = [0, 0]; let ultimoTo = -999;
  const chiama = (e, ora) => {
    if (!pause || inizio !== 'rimessa' || clock < 2) return null; const s = palla, nba = Q >= 720, rim = pauseRimaste(usati, s, q, nba); if (rim < 1) return null; const d = P[s] - P[1 - s], sub = corsa[1 - s], fin = q >= 4 && clock < 150 && Math.abs(d) <= 7; if (fin && usati.filter((x) => x.s === s && x.q === q && x.clock < 120).length >= 2) return null; if (ora - ultimoTo < (fin ? 25 : 75)) return null; let m = null; const u = rp();
    if (fin && d <= 2 && u < (clock < 45 ? .8 : .42)) m = 'finale'; else if (sub >= 8 && u < (sub >= 11 ? .95 : .65)) m = 'parziale'; else if (d <= -12 && q < 4 && u < .05) m = 'distacco'; else if (clock > 60 && clock < Q * .6 && u < .02) m = 'fiato'; if (!m) return null;
    usati.push({ s, q, clock }); ultimoTo = ora; const parziale = corsa.slice(); corsa[0] = corsa[1] = 0; return { tipo: 'timeout', t: ora, q, clock, sq: s, motivo: m, subito: parziale[1 - s], restano: rim - 1, P: P.slice(), importanza: { finale: 5, parziale: 4, distacco: 2, fiato: 1 }[m] + parziale[1 - s] * .1 + (m === 'finale' ? 2 - clock / 100 : 0) };
  };
  while (true) {
    const s = palla, o = 1 - s, C = campo[s], D = campo[o], G = (i) => g(s, i), O = (i) => g(o, i), per = (p, k) => p[k] / Math.max(8, p.min), seguito = inizio === 'rimbalzo off', dur = Math.min(clock, clamp(seguito ? r.tra(3, 11) : durM + r.gauss() * 4.2, 3, 24));
    const e = { tipo: 'azione', t: (q - 1) * Q + Q - clock, q, clock, dur, sq: s, inizio, passaggi: seguito ? r.int(2) : r.int(4) + (dur > 11 ? 1 : 0), campo: campo.map((c) => c.slice()) };
    clock -= dur; for (const z of [0, 1]) for (const i of campo[z]) { giocati[z][i] = (giocati[z][i] || 0) + dur; di(z, i).min += dur / 60; }
    const vol = (i) => per(G(i), 'a2') + per(G(i), 'a3') + .44 * per(G(i), 'al'), tot = som(C, vol) + som(C, (i) => per(G(i), 'perse')), pPersa = clamp(som(C, (i) => per(G(i), 'perse')) / tot * (.9 + (som(D, (i) => per(O(i), 'rec')) / 5 - .032) * 4), .05, .24);
    if (r() < pPersa) {
      const chi = r.scegli(C, (i) => per(G(i), 'perse')), ruba = r() < .55 ? r.scegli(D, (i) => per(O(i), 'rec') + .01) : null; e.fine = ruba != null ? 'rubata' : 'persa'; e.tiratore = chi; e.ruba = ruba; di(s, chi).perse++; stat[s].perse++; if (ruba != null) { di(o, ruba).rec++; stat[o].recuperi++; } palla = o; inizio = ruba != null ? 'recupero' : 'rimessa'; e.importanza = ruba != null ? 1.5 : 0;
    } else {
      const ti = r.scegli(C, vol), p = G(ti), pTre = p.a3 / Math.max(.1, p.a2 + p.a3), tre = !(seguito && r() < .7) && r() < pTre, contro = inizio === 'recupero' || (inizio === 'rimbalzo' && r() < .16), lungo = p.taglia >= 3.4;
      const ferro = !tre && r() < clamp((p.p2 - .3) * 1.7 + (lungo ? .12 : 0) + (contro ? .35 : 0) + (seguito ? .25 : 0), .22, .9), pf = clamp(p.al / Math.max(1, p.a2 + p.a3) * .43 * (tre ? .12 : ferro ? 1.35 : .7), 0, .4);
      const pr = clamp((tre ? p.p3 : p.p2 + (ferro ? .085 : -.075) * (1 - (p.p2 - .48))) * dif[o] * (contro ? 1.08 : 1) + (.5 * pf * (tre ? .3 : .55)), .08, .86), fallo = r() < pf, sig = r() < pr && !(fallo && r() < .6), stp = !sig && !fallo && !tre && r() < clamp(som(D, (i) => per(O(i), 'stop')) * .62, .02, .28), schiaccia = ferro && sig && r() < clamp((p.taglia - 1.2) * .13 + (contro ? .25 : 0) + (p.p2 - .5), .02, .75) * (sq[s].femminile ? .04 : 1);
      const dA = tre ? r.scegli([-1.45, -.75, -.05, .75, 1.45].map((x) => x + r.tra(-.18, .18))) : r.tra(-1.4, 1.4);
      Object.assign(e, { fine: 'tiro', tiratore: ti, tre, modo: schiaccia ? 'schiacciata' : ferro ? (lungo && r() < .3 ? 'gancio' : 'entrata') : 'tiro', ang: dA, dist: tre ? r.tra(7.05, 7.7) : ferro ? r.tra(.8, 1.6) : r.tra(3, 5.9), contro, dentro: sig, fallo });
      if (!fallo || sig) { di(s, ti).t++; if (tre) { stat[s].t3++; di(s, ti).t3++; } else stat[s].t2++; }
      if (sig) { const v = tre ? 3 : 2; e.punti = v; P[s] += v; di(s, ti).pti += v; di(s, ti).m++; if (tre) { stat[s].m3++; di(s, ti).m3++; } else stat[s].m2++; if (r() < (tre ? .82 : contro ? .5 : .56) && !seguito) { e.assist = r.scegli(C.filter((i) => i !== ti), (i) => per(G(i), 'assist') + .005); di(s, e.assist).assist++; stat[s].assist++; e.passaggi = Math.max(1, e.passaggi); } }
      if (fallo) { e.falloDi = r.scegli(D, (i) => per(O(i), 'falli') + .02); di(o, e.falloDi).falli++; stat[o].falli++; libero(s, ti, sig ? 1 : tre ? 3 : 2, e); }
      if (stp) { e.stoppa = r.scegli(D, (i) => per(O(i), 'stop') ** 1.2 + .002); di(o, e.stoppa).stop++; stat[o].stoppate++; }
      const ultimoFuori = e.liberi ? !e.liberi[e.liberi.length - 1] : !sig;
      if (ultimoFuori) { const po = clamp(som(C, (i) => per(G(i), 'off')) / (som(C, (i) => per(G(i), 'off')) + som(D, (i) => per(O(i), 'dif'))), .12, .4) * (e.liberi ? .5 : 1), off = r() < po, z = off ? s : o; e.rimb = { s: z, off, i: r.scegli(campo[z], (i) => g(z, i)[off ? 'off' : 'dif'] / Math.max(8, g(z, i).min) + .01) }; di(z, e.rimb.i).rimb++; stat[z].rimbalzi++; palla = z; inizio = off ? 'rimbalzo off' : 'rimbalzo'; } else { palla = o; inizio = 'rimessa'; }
      const stretta = Math.abs(P[0] - P[1]) <= 6 && q >= 4 && clock < 180; e.importanza = (schiaccia ? 6 : 0) + (stp ? 4.5 : 0) + (sig && tre ? 2.6 : sig ? 1 : 0) + (fallo && sig ? 1.5 : 0) + (stretta && (sig || stp) ? 5 : 0) + (contro && sig ? 1 : 0) + r() * 1.5;
    }
    e.P = P.slice(); ev.push(e); if (e.punti) { corsa[s] += e.punti; corsa[o] = 0; } let to = null;
    if (clock <= .01) {
      for (const z of [0, 1]) stat[z].quarti.push(P[z] - som(stat[z].quarti, (x) => x)); e.sirena = true;
      if (q >= 4 && P[0] !== P[1]) break; ev.push({ tipo: 'quarto', q, t: q * Q, P: P.slice(), clock: 0 }); q++; segm = 0; clock = q > 4 ? 300 : Q; const c = cambia(); if (c.length) ev[ev.length - 1].cambi = c; palla = q > 4 ? r.int(2) : q === 4 ? primo : 1 - primo; inizio = 'rimessa';
    } else if ((to = chiama(e, e.t + dur))) { if (clock < Q * .7) segm = 1; const c = cambia(); if (c.length) to.cambi = c; to.campo = campo.map((x) => x.slice()); ev.push(to); }
    else if (segm === 0 && clock < Q * .5 && inizio === 'rimessa' && q <= 4) { segm = 1; const c = cambia(); if (c.length) ev.push({ tipo: 'cambio', t: e.t + dur, q, clock, cambi: c, campo: campo.map((x) => x.slice()), P: P.slice() }); }
    else if (campo.some((c, z) => c.some((i) => (perG[z][i]?.falli || 0) >= (Q >= 720 ? 6 : 5)))) { const c = cambia(); if (c.length) ev.push({ tipo: 'cambio', t: e.t + dur, q, clock, cambi: c, campo: campo.map((x) => x.slice()), P: P.slice() }); }
  }
  ev.push({ tipo: 'fine', t: (q - 1) * Q + Q, q, clock: 0, P: P.slice() });
  return { sport: 'basket', eventi: ev, quintetti: inizioC, punti: P, rigori: null, supplementari: q > 4, vince: P[0] > P[1] ? 0 : 1, stat, perG, Q, passo, timeout: usati };
}

/** Le azioni da mostrare: tutte, oppure solo le più importanti (gol, parate e pali; schiacciate, stoppate, triple e finale punto a punto). */
export function salienti(p) {
  const n = p.sport === 'calcio' ? 16 : 26, a = p.eventi.map((e, i) => ({ e, i })).filter((x) => x.e.tipo === 'azione' && !x.e.serie && x.e.importanza > 1.2), sempre = a.filter((x) => (p.sport === 'calcio' ? x.e.importanza >= 7 : x.e.importanza >= 9.5)).slice(-n), altri = a.filter((x) => !sempre.includes(x)).sort((x, y) => y.e.importanza - x.e.importanza).slice(0, Math.max(0, n - sempre.length)), pause = new Set(p.eventi.filter((e) => e.tipo === 'timeout').sort((x, y) => y.importanza - x.importanza).slice(0, 4));
  const s = new Set([...sempre, ...altri].map((x) => x.i)); p.eventi.forEach((e, i) => { if (e.serie || e.tipo === 'timeout' && pause.has(e) || !['azione', 'cambio', 'timeout'].includes(e.tipo)) s.add(i); }); return [...s].sort((x, y) => x - y);
}

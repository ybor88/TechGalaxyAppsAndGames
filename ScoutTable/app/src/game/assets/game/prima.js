// ScoutTable Game — «Gioca tu»: la partita vista dagli occhi di un giocatore. Nei momenti decisivi il tempo rallenta
// e scegli il gesto tecnico, in attacco e in difesa; quello che succede dipende dalla scelta, dal giocatore e dagli avversari.
// © Roberto Di Flumeri
import { clamp, lerp, sm, dist, TAU } from './vista.js';
import { premiaMvp } from './mvp.js';
import { premia } from './premiazione.js';
import { faseCalcio, rigore as tiraRigore, inPorta } from './prima_calcio.js';
import { faseBasket } from './prima_basket.js';

/** Mette chi gioca dentro la testa di V.io e sostituisce il copione della partita. o: {s: squadra, i: giocatore} */
export function primaPersona(V, o) {
  const calcio = !V.basket, T = V.T, v = new T.Vector3(), S0 = V.sim, c = V.cam, zero = () => (calcio ? { tiri: 0, porta: 0, angoli: 0, falli: 0, gialli: 0, rossi: 0, fuorigioco: 0, passaggi: 0, possesso: 0 } : { t2: 0, m2: 0, t3: 0, m3: 0, tl: 0, ml: 0, rimbalzi: 0, assist: 0, recuperi: 0, stoppate: 0, perse: 0, falli: 0, quarti: [] });
  V.io = V.chi(o.s, o.i) || V.di(o.s)[0]; V.coppaSe = o.coppaSe || null; V.sim = { ...S0, prima: true, eventi: [S0.eventi[0], { tipo: 'fine', t: calcio ? 5400 : S0.Q * 4, q: 4, clock: 0, P: [0, 0] }], punti: [0, 0], rigori: null, supplementari: false, vince: -1, stat: [zero(), zero()], perG: [{}, {}] };
  const io = V.io, g = V.squadre[io.s].giocatori[io.i], L = V.libro = { scelte: 0, buone: 0, voto: 6, gesti: [], forma: 0 };
  // ---------- occhi ----------
  const E = { y: 0, a: io.yaw, b: -.12, su: null, t: 0 }; V.sguardo = E;
  V.prima = function (P, M) {
    const G = V.io, b = V.b, dt = Math.min(.1, V.dtReale || .016), ho = b.G === G, d = V.dir(G.s), h = G.f.bones.Head.getWorldPosition(v), q = V.taglioCam ? 1 : Math.min(1, dt * 7); let tx, ty, tz; const aria = h.y < 1.2 || G.alt > .15;
    const Q = E.su && (E.su.pos || E.su); if (Q) { tx = Q.x; tz = Q.z; ty = E.su.pos ? 1.15 : Q.y ?? .6; } else if (ho) { const gx = (calcio ? 50 : 12.4) * d, ax = gx - G.pos.x, az = -G.pos.z * (calcio ? .55 : 1), l = Math.hypot(ax, az) || 1, s = Math.min(1, G.speed / 5) * .5; tx = G.pos.x + ax / l * 9 * (1 - s) + (G.speed > .5 ? G.vx / G.speed : 0) * 9 * s; tz = G.pos.z + az / l * 9 * (1 - s) + (G.speed > .5 ? G.vz / G.speed : 0) * 9 * s; ty = calcio ? -.9 : lerp(1.1, 2.6, clamp(1 - l / 7, 0, 1)); } else { tx = V.p.x; tz = V.p.z; ty = clamp(V.p.y, .2, 3.4) * .75 + .15; }
    const y = h.y + .085 * G.H; E.y = V.taglioCam || Math.abs(y - E.y) > .8 ? y : lerp(E.y, y, Math.min(1, dt * (aria ? 22 : 9))); let dx = tx - h.x, dz = tz - h.z, l = Math.hypot(dx, dz); if (l < .6) { dx = Math.sin(E.a) * .6; dz = Math.cos(E.a) * .6; l = .6; } let a = Math.atan2(dx, dz) - E.a; a = Math.atan2(Math.sin(a), Math.cos(a)); E.a += a * q; const giu = Math.atan2(ty - E.y, l), mia = ho && calcio && !aria; E.b += (clamp(mia ? Math.min(giu, -.4) : giu, -.62, .7) - E.b) * q; const co = Math.cos(E.b), sx = Math.sin(E.a), cz = Math.cos(E.a), av = .15 + .05 * Math.max(0, -E.b); P.set(h.x + sx * av, E.y, h.z + cz * av); M.set(P.x + sx * co * 8, P.y + Math.sin(E.b) * 8, P.z + cz * co * 8); return { fov: calcio ? (mia ? 74 : 66) : 74, k: 1e5 };
  };
  const vic = () => { const f = V.prima && !V.replay ? .09 : .3; if (c.near !== f) { c.near = f; c.updateProjectionMatrix(); } }, rip = V.riprendi; V.riprendi = function (dt) { vic(); rip.call(V, dt); };
  /** Domanda: il tempo quasi si ferma finché non scegli (o finché scade). opz: [{id, n: nome, s: spiegazione, p: probabilità}] */
  V.chiedi = function* (titolo, sotto, opz, tempo = 9) {
    opz = opz.filter(Boolean).slice(0, 6); const q = { titolo, sotto, opz, tempo, resta: tempo, scelta: null }; V.domanda = q; V.lento = .045; V.ui.scelta(q); while (!q.scelta && q.resta > 0) { yield; q.resta -= V.dtReale || .016; if (!q.ferma) V.ui.resta(Math.max(0, q.resta / tempo)); } const x = opz.find((z) => z.id === q.scelta) || opz.slice().sort((a, b) => (b.p || 0) - (a.p || 0))[0]; V.domanda = null; V.ui.scelta(null, x); V.lento = 1; L.scelte++; return x;
  };
  /** Esito di una scelta, e quanto pesa sul voto. */
  V.riesce = (x, peso = 1) => { const ok = Math.random() < (x.p ?? 1); V.ui.esito(ok, x.n); L.gesti.push([x.n, ok]); if (ok) { L.buone++; L.forma = Math.min(.08, L.forma + .025); L.voto += .13 * peso * (1.25 - (x.p ?? 1)) * 1.6; } else { L.forma = Math.max(-.06, L.forma - .03); L.voto -= .13 * peso * (.35 + (x.p ?? 1)); } L.voto = clamp(L.voto, 3.5, 10); return ok; };
  V.prob = (p) => clamp(Math.round((p + L.forma) * 20) / 20, .05, .95);
  V.pagella = () => { const n = L.gesti.length, m = {}; for (const [k, ok] of L.gesti) if (ok && !/^(Fallo|Temporeggia|Fidati|Resta|Aspetta)/.test(k)) m[k] = (m[k] || 0) + 1; const top = Object.entries(m).sort((a, b) => b[1] - a[1])[0]; return { io: true, nome: io.info.nome, voto: L.voto, testo: `${L.buone} gesti riusciti su ${n}${top ? `. Il tuo colpo: ${top[0].toLowerCase()}` : ''}.` }; };
  // ---------- registro degli eventi ----------
  const di = (s, i) => (V.sim.perG[s][i] ??= calcio ? { gol: 0, assist: 0, tiri: 0, parate: 0, giallo: 0, rosso: 0, min: 90 } : { pti: 0, rimb: 0, assist: 0, rec: 0, stop: 0, perse: 0, falli: 0, m: 0, t: 0, m3: 0, t3: 0, min: 0 }); V.diGiocatore = di; for (const G of V.g) { di(G.s, G.i); if (!calcio) di(G.s, G.i).min = G === io ? (o.min || S0.Q * 4 / 60 * .8) : S0.perG[G.s][G.i]?.min || S0.Q * 4 / 60 * .6; }
  if (!calcio) for (const s of [0, 1]) for (const i in S0.perG[s]) if (!V.sim.perG[s][i]) di(s, +i).min = S0.perG[s][i].min;
  /** Nuovo evento in corso: lo leggono tabellone, cronaca e statistiche. */
  V.nuovo = (e) => { const E2 = V.sim.eventi; e = { tipo: 'azione', P: V.sim.punti.slice(), dur: 30, importanza: 5, ...e }; E2.splice(E2.length - 1, 0, e); V.indice = E2.length - 2; V.evento = e; V.t0 = V.t; V.ui.avanza(V.indice, e); return e; };
  /** Chiude l'evento: punti e statistiche di squadra e dei giocatori. */
  V.chiudi = (e) => { V.conta(e); V.indice = V.sim.eventi.length - 1; V.ui.risolto(e); };
  V.conta = (e) => {
    if (V.serie) return; const s = e.sq, A = V.sim.stat[s], B = V.sim.stat[1 - s]; V.t0 = null; if (calcio) { if (e.inizio === 'corner') A.angoli++; A.possesso += e.dur; A.passaggi += 6; B.passaggi += 2; if (e.fine === 'tiro') { const q = di(s, e.tiratore); A.tiri++; q.tiri++; if (e.esito === 'gol' || e.esito === 'parata') A.porta++; if (e.esito === 'gol') { q.gol++; if (e.assist != null) di(s, e.assist).assist++; } if (e.esito === 'parata') di(1 - s, e.portiere).parate++; } if (e.fine === 'fallo') { B.falli++; if (e.cartellino) { B.gialli++; di(1 - s, e.falloDi).giallo++; } } }
    else { if (e.fine === 'tiro') { const q = di(s, e.tiratore); if (!e.fallo || e.dentro) { q.t++; if (e.tre) { A.t3++; q.t3++; } else A.t2++; } if (e.dentro) { q.m++; q.pti += e.tre ? 3 : 2; if (e.tre) { A.m3++; q.m3++; } else A.m2++; if (e.assist != null) { di(s, e.assist).assist++; A.assist++; } } if (e.liberi) for (const k of e.liberi) { A.tl++; if (k) { A.ml++; di(s, e.lunetta).pti++; } } if (e.stoppa != null) { di(1 - s, e.stoppa).stop++; B.stoppate++; } if (e.fallo) { B.falli++; di(1 - s, e.falloDi).falli++; } if (e.rimb) { di(e.rimb.s, e.rimb.i).rimb++; V.sim.stat[e.rimb.s].rimbalzi++; } } else { A.perse++; if (e.tiratore != null) di(s, e.tiratore).perse++; if (e.ruba != null) { di(1 - s, e.ruba).rec++; B.recuperi++; } } }
  };
  V.segna = (s, n) => { if (V.serie) { V.serie[s] += n; return V.sim.punti.slice(); } V.sim.punti[s] += n; return V.sim.punti.slice(); };
  // tutto il resto della partita: la regia televisiva resta per presentazione, replay e premiazione
  const occhi = V.prima; V.fuoriCampo = (on) => { V.prima = on ? null : occhi; V.taglioCam = true; };
  V.saltaEvento = () => { if (V.domanda) { const q = V.domanda, x = q.opz.slice().sort((a, b) => (b.p || 0) - (a.p || 0))[0]; q.scelta = x.id; } else if (V.evento && V.evento.tipo === 'fine') V.basta = true; else if (V.salta) { const f = V.salta; V.salta = null; f(); } };
  V.vaiAllaFine = () => { V.serie = null; if (!calcio) V.avanti(1e9); if (V.sim.punti[0] === V.sim.punti[1] && (!calcio || o.secca)) { if (calcio) { const a = Math.random() < .5; V.sim.rigori = a ? [4, 3] : [3, 4]; } else { const z = Math.random() < .5 ? 0 : 1, G = V.di(z).find((x) => x !== io); V.segna(z, 2); const q = di(z, G.i); q.pti += 2; q.m++; q.t++; V.sim.stat[z].t2++; V.sim.stat[z].m2++; } } V.domanda = null; V.ui.scelta(null); rimetti(V); V.gen = chiusura(V, calcio); };
  // basket: fra una tua azione e l'altra la partita va avanti con le azioni degli altri nove
  const altre = calcio ? [] : S0.eventi.filter((e) => e.tipo === 'azione' && e.q <= 4 && !(e.sq === io.s && e.tiratore === io.i)); if (!calcio) for (const z of [0, 1]) { const mie = z === io.s ? S0.eventi.filter((e) => e.tipo === 'azione' && e.q <= 4 && e.sq === z && e.tiratore === io.i).length : 0, L2 = altre.filter((e) => e.sq === z), m = Math.max(0, 12 - mie); for (let k = 0; k < m; k++) { const e = L2[Math.floor((k + .5) * L2.length / m)]; if (e) altre.splice(altre.indexOf(e), 1); } } V.avanti = (t) => { const n = V.sim.punti.slice(); while (altre.length && altre[0].t < t) { const e = altre.shift(); V.conta(e); if (e.punti) V.segna(e.sq, e.punti); } return n[0] !== V.sim.punti[0] || n[1] !== V.sim.punti[1]; };
  V.copione0 = S0.eventi; V.gen = gara(V, { ...o, calcio, g }); V.copioneRotto = () => { V.domanda = null; V.ui.scelta(null); rimetti(V); V.gen = gara(V, { ...o, calcio, g, da: (V.fase || 0) + 1 }); };
}
export function rimetti(V) { V.replay = null; V.ui.replay(false); V.vista = null; V.lento = 1; V.stretta = 0; V.gol = false; V.dopoGol = V.fuori = false; V.fermi = false; V.sguardo.su = null; V.sbarra = null; if (V.arb && V.arb.libera) V.arb.libera(); for (const G of V.g) { G.guida = G.fissa = G.fermo = G.blocca = false; if (V.basket) G.taglia = false; G.occhi = null; G.tappe = null; G.inPost = false; G.contatto = null; G.giro = 0; G.sviato = G.scatto = G.copre = 0; G.g.visible = true; G.stile(null); } V.liberaTutti(); }

/** Il filo della partita: presentazione, fasi di attacco e di difesa alternate, intervalli, finale. */
function* gara(V, o) {
  const { calcio } = o, io = V.io, s = io.s, ui = V.ui, S = V.sim; if (o.da == null) { V.fuoriCampo(true); V.evento = S.eventi[0]; yield* V.presenta(S.eventi[0]); V.fuoriCampo(false); ui.ripresaMia(io); if (o.entra) { for (const e of V.copione0) { if (e.tipo !== 'azione' || e.t > 5400 * o.entra / 18) continue; V.conta(e); if (e.esito === 'gol') V.segna(e.sq, 1); } S.minMio = Math.round(90 * (1 - o.entra / 18)); ui.detto(`Entri al ${90 - S.minMio}’ sul ${S.punti[0]} – ${S.punti[1]}. Tocca a te.`); } }
  const por = calcio && io.riga === 'P', TOT = calcio ? 18 : 24, forza = calcio ? clamp(S.lam[s] / (S.lam[0] + S.lam[1]), .36, .64) : .5;
  let fineGara = TOT; if (o.da == null && S.minMio) V.tempo = 2; for (let n = o.da ?? o.entra ?? 0; n < fineGara || (!calcio || o.secca) && S.punti[0] === S.punti[1] && n < TOT + (calcio ? 4 : 40); n++) {
    if (n === TOT || !calcio && n > TOT && (n - TOT) % 4 === 0) { S.supplementari = true; const e = calcio ? { tipo: 'intervallo', t: 5400, P: S.punti.slice(), poi: 3 } : { tipo: 'quarto', q: 4 + (n - TOT) / 4, t: S.Q * 4, P: S.punti.slice(), clock: 0 }; if (!calcio) quarto(S); fineGara = n + 4; rimetti(V); ui.pausa(e); V.suona(calcio ? 'fischioLungo' : 'sirena'); V.fuoriCampo(true); yield* V.asp(2.4); ui.pausa(null); V.fuoriCampo(false); }
    V.fase = n; if (calcio && n === TOT / 2 || !calcio && n && n < TOT && n % 6 === 0) { if (!calcio) { V.avanti(S.Q * n / 6); quarto(S); } const P = S.punti.slice(), e = calcio ? { tipo: 'intervallo', t: 2700, P, poi: 2 } : { tipo: 'quarto', q: n / 6, t: S.Q * n / 6, P, clock: 0 }; S.eventi.splice(S.eventi.length - 1, 0, e); V.evento = e; V.indice = S.eventi.length - 2; rimetti(V); if (calcio) V.tempo = 2; ui.pausa(e); V.suona(calcio ? 'fischioLungo' : 'sirena'); V.fuoriCampo(true); V.vista = calcio ? (P2, M) => { P2.set(Math.sin(V.t * .1) * 20, 9, 34); M.set(0, 1, 0); return { fov: 34 }; } : (P2, M) => { P2.set(Math.sin(V.t * .2) * 8, 4, 12); M.set(0, 1.2, 0); return { fov: 40 }; }; yield* V.asp(2.6); ui.pausa(null); V.vista = null; V.fuoriCampo(false); }
    const attacco = por ? n % 2 === 1 : calcio ? Math.random() < forza * .55 + (n % 2 ? .05 : .4) : n % 2 === 0; rimetti(V);
    const quando = n >= TOT ? (calcio ? { t: 5400 + (n - TOT + .5) * 450, tempo: 3 } : { q: 5 + ((n - TOT) / 4 | 0), clock: 290 - ((n - TOT) % 4) * 70, t: S.Q * 4 + 10, dur: 16 }) : calcio ? { t: ((n + .25 + Math.random() * .5) / TOT) * 5400, tempo: n < TOT / 2 ? 1 : 2 } : (() => { const q = (n / 6 | 0) + 1, k = n % 6, clock = S.Q * (1 - (k + .15 + Math.random() * .6) / 6); return { q, clock, t: (q - 1) * S.Q + S.Q - clock, dur: 16 }; })(); if (!calcio) { V.q = Math.min(4, quando.q); if (n < TOT) V.avanti(quando.t); } else V.tempo = Math.min(2, quando.tempo);
    yield* (calcio ? faseCalcio(V, io, attacco, quando) : faseBasket(V, io, attacco, quando)); if (V.domanda) V.domanda = null; yield* V.asp(.3); if (!calcio && n === TOT - 1) V.avanti(1e9);
  }
  if (calcio && o.secca && S.punti[0] === S.punti[1]) yield* serieRigori(V, io);
  yield* chiusura(V, calcio);
}
const quarto = (S) => { for (const z of [0, 1]) { const l = S.stat[z].quarti; l.push(S.punti[z] - l.reduce((a, x) => a + x, 0)); } };
/** Tiri di rigore: i tuoi li tiri (o li pari) tu, gli altri li racconta il tabellone. */
function* serieRigori(V, io) {
  const S = V.sim, s = io.s, por = io.riga === 'P', R = [0, 0]; V.serie = R; V.ui.pausa({ tipo: 'intervallo', t: 7200, P: S.punti.slice(), poi: 5 }); V.fuoriCampo(true); yield* V.asp(2.4); V.ui.pausa(null); V.fuoriCampo(false); const q = { t: 7200, tempo: 5 };
  const tirati = [0, 0], deciso = () => { const [a, b] = R, ra = Math.max(0, 5 - tirati[0]), rb = Math.max(0, 5 - tirati[1]); return tirati[0] >= 5 && tirati[1] >= 5 ? tirati[0] === tirati[1] && a !== b : a > b + rb || b > a + ra; };
  for (let k = 0; k < 24 && !deciso(); k++) { const z = k % 2 ? 1 - s : s, n = tirati[z]++; if (z === s && !por && n % 11 === 2) { rimetti(V); yield* tiraRigore(V, io, q, { tiro: 0 }); } else if (z !== s && por) { rimetti(V); yield* inPorta(V, io, q, true); } else if (Math.random() < .76) R[z]++; V.ui.detto(`Rigori: ${R[0]} – ${R[1]}`); yield* V.asp(.6); }
  if (R[0] === R[1]) R[Math.random() < .5 ? 0 : 1]++; V.serie = null; S.rigori = R; S.supplementari = true;
}
function* chiusura(V, calcio) {
  const S = V.sim, e = S.eventi[S.eventi.length - 1]; e.P = S.punti.slice(); const a = S.rigori || S.punti; S.votoMio = V.libro.voto; S.vince = a[0] === a[1] ? -1 : a[0] > a[1] ? 0 : 1; if (!calcio) quarto(S); V.evento = e; V.indice = S.eventi.length - 1; V.prima = null; V.taglioCam = true; rimetti(V); if (calcio) { V.tempo = 2; V.suona('fischioLungo'); V.piazza(0, 0, 0); } yield* V.finale(e); yield* premiaMvp(V); if (V.coppaSe && V.coppaSe[S.vince]) yield* premia(V, V.coppaSe[S.vince]); V.ui.fine(e);
}
/** Mescola e prende n voci, tenendo sempre quelle obbligate. */
export const mazzo = (l, n, fisse = []) => { const a = l.filter(Boolean).slice(); for (let i = a.length - 1; i > 0; i--) { const j = Math.random() * (i + 1) | 0; [a[i], a[j]] = [a[j], a[i]]; } return [...a.slice(0, Math.max(0, n - fisse.filter(Boolean).length)), ...fisse.filter(Boolean)]; };
export { clamp, lerp, sm, dist, TAU };

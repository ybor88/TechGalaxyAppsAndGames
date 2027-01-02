// ScoutTable Game — prepara la partita in 3D: divise che non si confondono, aspetto dei giocatori, squadre in campo; poi recita gli eventi del motore.
// © Roberto Di Flumeri
import { Giocatore, alleggerisci, caricaMosse } from './giocatore.js';
import { creaStadio, creaPalazzetto, lumi } from './campo.js';
import { PartitaCalcio } from './calcio.js';
import { PartitaBasket } from './basket.js';
import { simulaCalcio, simulaBasket } from './motore.js';
import { copione, scelta } from './copione.js';
import { applicaVolto } from './volto.js';
import { divisaDi, divisaDaColori, coloriStemma } from '../avatar/squadre.js';
import { aspettoNoto, COLORI } from '../avatar/giocatori.js';
import { scudetto, caricaFont } from '../avatar/divisa.js';
import { norm, undici, quintetto } from './dati.js';
import { premia } from './premiazione.js'; import { premiaMvp } from './mvp.js';
import { corredo, equipaggia } from './equipaggia.js';
import { direttore } from './arbitro.js'; import { sagoma, fondi } from './leggero.js';
import { timeout, spogliatoio, sostituzione, applica, pulisci, allena } from './pause.js';
import { primaPersona } from './prima.js';

const hash = (s) => { let h = 7; for (const c of s) h = (h * 31 + c.charCodeAt(0)) >>> 0; return h; }, rgb = (h) => { const n = parseInt(h.slice(1), 16); return [n >> 16, (n >> 8) & 255, n & 255]; }, lontani = (a, b) => { const p = rgb(a), q = rgb(b); return Math.hypot(p[0] - q[0], p[1] - q[1], p[2] - q[2]); };
const TINTE = [['#0B3D91', '#ffffff'], ['#B3131B', '#ffffff'], ['#0E7A43', '#ffffff'], ['#5B2A86', '#F2C230'], ['#E8720C', '#14213D'], ['#111418', '#E8C15A'], ['#1192C8', '#ffffff'], ['#7A1F3D', '#7FC4F2']];

/** Divisa di casa: quella del club se è nota, altrimenti dai colori dello stemma, altrimenti una fissa scelta dal nome. */
export function divisaCasa(sq, img) { const n = divisaDi(sq.nome, sq.sport); if (n) return n; const c = img ? coloriStemma(img) : []; return divisaDaColori(c.length ? c : TINTE[hash(sq.nome) % TINTE.length], sq.nome, sq.sport); }
/** Seconda divisa quando i colori si somigliano (anche la stessa squadra di anni diversi). */
export function divise(A, B, ia, ib) {
  const a = divisaCasa(A, ia), b = divisaCasa(B, ib); if (lontani(a.maglia, b.maglia) > 150) return [a, b]; const c = { ...b }, base = [b.altro, b.bordo, b.testo, '#ffffff', '#15181f'].filter(Boolean).find((x) => lontani(x, a.maglia) > 190) || (lumi(a.maglia) > .5 ? '#15181f' : '#ffffff'), scr = lontani(b.maglia, base) > 150 ? b.maglia : lumi(base) > .5 ? '#15181f' : '#ffffff';
  c.maglia = base; c.testo = scr; c.nota = false; c.contorno = null; if (A.sport === 'basket') { c.bordo = scr; c.short = ''; c.disegno = ''; } else { c.altro = scr; c.disegno = 'unita'; c.pantaloni = lontani(a.pantaloni || a.altro, base) > 120 ? base : scr; c.calze = base; } return [a, c];
}
const SCARPE = ['#15171c', '#f2f2f0', '#e8481f', '#c9e52b', '#1c9fe0', '#15171c', '#e9b52a'], scarpe = (calcio, d, h) => (calcio ? SCARPE[h % 7] : [d.maglia, '#f2f2f0', '#17191e', d.bordo || d.testo][h % 4]);
export const tinta = (d) => (lumi(d.maglia) > .86 && (d.altro || d.bordo) ? [d.maglia, d.altro || d.bordo] : [d.maglia, d.altro || d.bordo || '#ffffff']);

/** I titolari, nell'ordine in cui scendono in campo: servono a scegliere chi si vuole essere. */
export const titolari = (sq) => (sq.sport === 'calcio' ? undici(sq).titolari : quintetto(sq, sq.giocatori.map((_, i) => i).slice(0, 5)));
const CHIAVE = 'stg_aspetti'; let memo = null; const leggi = () => (memo ??= (() => { try { return JSON.parse(localStorage.getItem(CHIAVE)) || {}; } catch (e) { return {}; } })());
/** Aspetto dei giocatori: archivio, ricerca nelle fonti pubbliche (una volta sola, poi resta sul telefono), altrimenti neutro e vario. */
export async function aspetti(sq, chi, cerca, avanza) {
  const m = leggi(), da = []; for (const i of chi) { const g = sq.giocatori[i], k = norm(g.nome) + '|' + sq.sport; if (!aspettoNoto(g.nome) && !(k in m) && !/^esempio:/.test(sq.link || '')) da.push([g, k]); }
  let n = 0; if (cerca && da.length) { const stop = Date.now() + 14000, coda = da.slice(), lav = async () => { while (coda.length && Date.now() < stop) { const [g, k] = coda.shift(); try { const a = await Promise.race([cerca({ nome: g.nome, sport: sq.sport, anno: 0 }), new Promise((r) => setTimeout(() => r(undefined), 7000))]); if (a !== undefined) m[k] = a || 0; } catch (e) { return; } avanza && avanza(++n / da.length); } }; await Promise.all([0, 1, 2, 3, 4].map(lav)); try { localStorage.setItem(CHIAVE, JSON.stringify(m)); } catch (e) { /* spazio finito: si cercano di nuovo */ } }
  const presi = new Set(sq.giocatori.filter((g) => g.numOk).map((g) => g.num)); return Object.fromEntries(chi.map((i) => { const g = sq.giocatori[i]; const a = aspettoDi(sq, g, m), nn = parseInt(a.numero, 10); if (g.numOk || !(nn >= 0) || presi.has(nn)) a.numero = g.num; else { a.numero = a.numero; presi.add(nn); } return [i, a]; }));
}
function aspettoDi(sq, g, m) {
  const h = hash(g.nome), f = sq.femminile, base = { pelle: .9 + (h % 5) * .28, capelli: (f ? ['coda', 'lunghi', 'chignon', 'coda'] : ['corti', 'corti', 'rasati', 'ricci', 'corti'])[(h >> 3) % (f ? 4 : 5)], colore: [COLORI.n, COLORI.c, COLORI.m, COLORI.c][(h >> 6) % 4], barba: f ? 0 : [0, 1, 0, 2, 0][(h >> 8) % 5], altezza: 0, numero: '', belly: 0, muscle: .3 + (h % 3) * .1 }, n = g.aspetto || aspettoNoto(g.nome) || m[norm(g.nome) + '|' + sq.sport] || {}; const a = { ...base }; for (const k in n) if (n[k] != null && n[k] !== '' && n[k] !== 0) a[k] = n[k]; if (n.pelle != null) { a.pelle = n.pelle; a.barba = n.barba ?? a.barba; }
  if (!a.altezza) a.altezza = sq.sport === 'basket' ? [185, 193, 200, 205, 211][Math.max(0, Math.min(4, Math.round((g.taglia ?? 3) - 1)))] - (f ? 13 : 0) + (h % 5) - 2 : (g.ruolo === 'P' ? 189 : 180) - (f ? 12 : 0) + (h % 9) - 4; return a;
}

/** Il giocatore della carriera da solo, con divisa, stemma e accessori uguali a quelli della partita. */
export async function figuraDi(T, o) {
  await Promise.all([caricaMosse(), caricaFont()]); const calcio = o.sport === 'calcio', img = o.stemma ? await new Promise((r) => { const i = new Image(); i.crossOrigin = 'anonymous'; i.onload = () => r(i); i.onerror = () => r(null); i.src = o.stemma; }) : null, sq = { nome: o.club, sport: o.sport, femminile: o.femminile }, divisa = divisaCasa(sq, img), a = { ...aspettoDi(sq, { nome: o.nome, aspetto: o.aspetto, ruolo: o.portiere ? 'P' : 'C' }, {}), numero: o.numero }; if (o.foto && a.barba == 1) a.barba = 0;
  const G = await Giocatore.crea(T, { nome: o.nome, sport: o.sport, club: o.club, femminile: o.femminile, portiere: o.portiere }, a, divisa, { gara: true, scarpe: scarpe(calcio, divisa, hash(o.nome)), stemma: img || scudetto(o.club, divisa), misura: 1024, semplice: null }); if (o.foto) await applicaVolto(T, G, o.foto, o.femminile); equipaggia(T, G.f, corredo(o.nome, o.sport, divisa, false, lumi(divisa.maglia) > .7)); return { G, divisa, img };
}

/** Cerchio dorato a terra e freccia sopra la testa: il giocatore che si rappresenta si trova subito. */
function segnaMio(T, G) { G.mio = true; const m = (o) => new T.MeshBasicMaterial({ color: '#ffc93c', transparent: true, opacity: o, depthWrite: false, toneMapped: false, side: T.DoubleSide }), a = new T.Mesh(new T.RingGeometry(.43, .52, 48), m(.9)), b = new T.Mesh(new T.CircleGeometry(.43, 40), m(.16)), f = new T.Mesh(new T.ConeGeometry(.085, .15, 4), m(.95)); a.rotation.x = b.rotation.x = -Math.PI / 2; a.position.y = b.position.y = .022; f.rotation.x = Math.PI; f.position.y = (G.H || 1) / .53 + .24; a.renderOrder = b.renderOrder = 2; G.g.add(a, b, f); const giu = a.onBeforeRender; a.onBeforeRender = (...k) => { const y = .022 - G.g.position.y; a.position.y = b.position.y = y; f.scale.setScalar(G.g.position.y > .3 ? .001 : 1); giu.apply(a, k); }; }

/** Crea tutto. o: {T, R, sport, A, B, seme, modo: 'salienti'|'intera', da: indice evento, stemmi:[img,img], ui, cerca, qualita, avanza(testo,k)} */
export async function creaPartita(o) {
  const { T, R, A, B, sport, ui } = o, calcio = sport === 'calcio', sim = (calcio ? simulaCalcio : simulaBasket)(A, B, o.seme, { secca: !!o.secca, pause: o.pause !== false }), sq = [A, B], _c = copione(sim, sq, o.seme), ist = o.stemmi || [], va = o.avanza || (() => {});
  if (o.prima) inCampo(sim, sq, o.prima, calcio); va('campo', .02); await Promise.all([caricaMosse(), caricaFont()]); const dv = divise(A, B, ist[0], ist[1]), D = o.divisione || (calcio ? .02 : (o.livello ?? 1) < 2 ? .009 : 0), campo = await (calcio ? creaStadio : creaPalazzetto)(T, R, { colori: dv.map(tinta), nomi: sq.map((q) => q.nome), stemmi: ist, ente: o.ente || null, notte: calcio ? (o.seme || 1) % 4 !== 0 : true, pioggia: calcio && (o.pioggia ?? ((o.seme || 1) % 4 !== 0 && ((o.seme >>> 3) % 5) < 2)) }); va('aspetto', .2);
  const V = new (calcio ? PartitaCalcio : PartitaBasket)({ T, R, campo, ui, camera: o.camera, basket: !calcio, rp: calcio ? .112 : .121, qualita: o.qualita, livello: o.livello }); V.sim = sim; V.divise = dv; V.squadre = sq;
  const gioca = [0, 1].map((s) => { if (calcio) { const x = new Set(sim.formazioni[s].titolari); sim.eventi.forEach((e) => e.tipo === 'cambio' && e.sq === s && x.add(e.entra)); return [...x]; } const x = new Set(sim.quintetti[s]); sim.eventi.forEach((e) => e.campo && e.campo[s].forEach((i) => x.add(i))); return [...x]; });
  const asp = []; for (const s of [0, 1]) asp.push(await aspetti(sq[s], gioca[s], o.cerca, (k) => va('aspetto', .2 + (s + k) * .15))); const st = [0, 1].map((s) => ist[s] || scudetto(sq[s].nome, dv[s]));
  const capitani = [0, 1].map((s) => (calcio ? sim.formazioni[s].titolari[Math.min(4, sim.formazioni[s].titolari.length - 1)] : -1));
  const pronti = new Map(); V.crea = (s, i) => { const k = s + ':' + i; if (!pronti.has(k)) pronti.set(k, fai(s, i).then((G) => { G.riserva = { s }; (V.riserve ??= []).push(G); return G; })); return pronti.get(k); };
  const fai = async (s, i) => { const g = sq[s].giocatori[i], vis = g.mio && o.foto; if (vis) asp[s][i] = { ...asp[s][i], barba: asp[s][i].barba == 2 ? 2 : 0 }; const G = await Giocatore.crea(T, { nome: g.nome, sport, club: sq[s].nome, femminile: !!sq[s].femminile, portiere: calcio && g.ruolo === 'P' }, asp[s][i], dv[s], { gara: true, scarpe: scarpe(calcio, dv[s], hash(g.nome)), stemma: st[s], misura: calcio ? 512 : o.qualita ? 1024 : 512, semplice: D && !vis ? alleggerisci(T, D) : null }); if (vis) await applicaVolto(T, G, o.foto, sq[s].femminile); equipaggia(T, G.f, corredo(g.nome, sport, dv[s], calcio && i === capitani[s], lumi(dv[s].maglia) > .7)); G.s = s; G.i = i; G.numero = asp[s][i].numero; G.taglia = g.taglia; if (g.mio) segnaMio(T, G); return G; };
  V.persona = (info, aspetto, divisa, s, x) => Giocatore.crea(T, info, aspetto, divisa, { gara: true, stemma: st[s], misura: 512, semplice: D ? alleggerisci(T, D) : null, ...x });
  // chi è in campo all'evento da cui si riprende
  const da = o.da || 0; let camp; if (calcio) { camp = [0, 1].map((s) => { const [d, c, a] = sim.formazioni[s].modulo; return sim.formazioni[s].titolari.map((i, k) => ({ i, riga: k === 0 ? 'P' : k <= d ? 'D' : k <= d + c ? 'C' : 'A', posto: k })); }); for (let j = 0; j < da; j++) { const e = sim.eventi[j]; if (e.tipo === 'cambio') { const x = camp[e.sq].find((q) => q.i === e.esce); if (x) x.i = e.entra; } else if (e.cartellino && e.cartellino !== 'giallo') camp[1 - e.sq] = camp[1 - e.sq].filter((q) => q.i !== e.falloDi); else if (e.tipo === 'intervallo') V.tempo = e.poi || 2; } }
  else { let c = sim.quintetti; for (let j = Math.min(da, sim.eventi.length - 1); j >= 0; j--) if (sim.eventi[j].campo && !(j === da && sim.eventi[j].cambi)) { c = sim.eventi[j].campo; break; } camp = c.map((l) => l.map((i, k) => ({ i, posto: k }))); }
  let n = 0; const tot = camp[0].length + camp[1].length; for (const s of [0, 1]) for (const c of camp[s]) { const G = V.entra(await V.crea(s, c.i)); Object.assign(G, c); va('giocatori', .5 + .3 * ++n / tot); await new Promise((r) => setTimeout(r)); } // chi entrerà più avanti e chi allena si preparano adesso, non a partita in corso
  const altri = [0, 1].flatMap((s) => gioca[s].filter((i) => !V.chi(s, i)).map((i) => [s, i])); let na = 0; for (const [s, i] of altri) { await V.crea(s, i).catch(() => {}); va('giocatori', .8 + .17 * ++na / altri.length); await new Promise((r) => setTimeout(r)); } for (const s of [0, 1]) await allena(V, s).catch(() => {});
  V.schiera && V.schiera(); try { V.arb = await direttore(V, calcio); sagoma(T, V.arb.G, { maglia: '#2b2f3a', pantaloni: '#14161c' }); fondi(T, V.arb.G); } catch (e) { console.warn('niente arbitro', e); }
  V.indice = da; V.modo = o.modo; V.lista = new Set(o.modo === 'salienti' ? scelta(sim) : sim.eventi.map((_, i) => i)); V.gen = recita(V, o); V.saltaEvento = () => { if (V.evento && V.evento.tipo === 'fine') V.basta = true; if (V.attende || !V.evento || V.evento.tipo === 'fine') return; const e = V.evento, E = sim.eventi; if (e.cartellino && e.cartellino !== 'giallo') { const G = V.chi(1 - e.sq, e.falloDi); if (G) { V.esce(G); V.schiera(); } } if (e.tipo === 'intervallo') V.tempo = e.poi || 2; if (e.cambi && V.cambiati !== e) { V.cambiati = e; V.attende = V.cambi(e); } pulisci(V); ui.presenta(false); ui.pausa(null); V.vista = null; V.portatore = null; V.t0 = null; V.dopoGol = V.fuori = false; for (const G of V.g) { G.guida = G.fissa = G.fermo = G.taglia = G.blocca = false; G.occhi = null; G.tappe = null; G.giro = 0; G.sviato = G.scatto = 0; G.stile(null); } V.lento = 1; V.stretta = 0; V.liberaTutti(); if (e.P) ui.risolto(e); V.indice = Math.min(V.sim.eventi.indexOf(e) + 1, E.length - 1); V.gen = recita(V, { ...o, muto: 1 }); }; V.vaiAllaFine = () => { if (!V.evento || V.evento.tipo === 'fine') { V.basta = true; return; } V.saltaEvento(); V.indice = sim.eventi.length - 1; V.gen = recita(V, { ...o, muto: 1 }); }; if (o.prima) primaPersona(V, o.prima); va('pronti', 1); return V;
}

/** In prima persona chi gioca è in campo dall'inizio: prende il posto del compagno di ruolo. */
function inCampo(sim, sq, { s, i }, calcio) { const L = calcio ? sim.formazioni[s].titolari : sim.quintetti[s]; if (L.includes(i)) return; const g = sq[s].giocatori, io = g[i]; let k = -1, m = 1e9; L.forEach((j, n) => { const q = calcio ? (g[j].ruolo === io.ruolo ? 0 : g[j].ruolo === 'P' || io.ruolo === 'P' ? 90 : 9) + (g[j].min || 0) / 1e5 : Math.abs((g[j].taglia ?? 3) - (io.taglia ?? 3)); if (q < m) { m = q; k = n; } }); L[k] = i; if (!calcio && sim.eventi[0].campo) sim.eventi[0].campo[s] = L.slice(); }

/** Scorre gli eventi: racconta i momenti fuori dal gioco, affida le azioni alla regia dello sport. */
function* recita(V, o) {
  const E = V.sim.eventi, calcio = V.sim.sport === 'calcio', ui = V.ui; let cont = false; while (V.attende) yield; pulisci(V); if (V.indice > 0 && !o.muto) { ui.ripresa(E[V.indice]); }
  for (let i = V.indice; i < E.length; i++) {
    const e = E[i]; V.indice = i; V.evento = e; if (e.tipo === 'cambio') { const L = [e]; while (calcio && E[i + 1].tipo === 'cambio' && E[i + 1].t === e.t && !E[i + 1].spogliatoio === !e.spogliatoio) L.push(E[++i]); V.indice = i; V.evento = E[i]; if (V.modo === 'intera') ui.avanza(i, e, true); yield* sostituzione(V, L, V.modo === 'intera' && !e.spogliatoio); cont = false; continue; }
    if (e.tipo === 'timeout' && !V.lista.has(i)) { yield* applica(V, e); cont = false; continue; }
    if (!V.lista.has(i)) { cont = false; continue; } ui.avanza(i, e);
    if (e.tipo === 'inizio') { yield* V.presenta(e); cont = false; continue; } if (e.tipo === 'fine') { yield* V.finale(e); yield* premiaMvp(V); if (o.coppa) yield* premia(V, o.coppa); ui.fine(e); return; }
    if (e.tipo === 'intervallo' || e.tipo === 'quarto') { if (e.tipo === 'intervallo') { V.tempo = e.poi || 2; } ui.pausa(e); V.suona(calcio ? 'fischioLungo' : 'sirena'); yield* V.asp(V.modo === 'intera' ? 3 : 2.6); ui.pausa(null); if (calcio && e.poi === 2) { const p = e.P[0] < e.P[1] ? 0 : e.P[1] < e.P[0] ? 1 : 0; for (const s of [p, 1 - p]) yield* spogliatoio(V, e, s, V.modo !== 'intera'); } else if (!calcio && V.modo === 'intera') yield* timeout(V, e, e.P[0] < e.P[1] ? 0 : 1, true); yield* applica(V, e); cont = false; continue; }
    if (e.tipo === 'timeout') { V.suona('fischio', .7); yield* timeout(V, e, e.sq, V.modo !== 'intera'); cont = false; continue; }
    V.t0 = V.t; V.durata = e.dur; yield* V.azione(e, cont, V.modo === 'salienti'); V.t0 = null; ui.risolto(e); cont = !V.dopoGol && !V.fuori; V.dopoGol = V.fuori = false; V.indice = i + 1; if (V.modo === 'salienti') { yield* V.asp(.35); }
  }
}

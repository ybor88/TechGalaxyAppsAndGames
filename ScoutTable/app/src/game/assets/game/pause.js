// ScoutTable Game — quello che succede a gioco fermo: il timeout con la lavagnetta, l'intervallo negli spogliatoi e i cambi a bordo campo.
// © Roberto Di Flumeri
import { lerp, sm, clamp } from './vista.js';
import { parlaBasket, parlaCalcio, schema } from './discorsi.js';
import { lavagnaBasket, lavagnaCalcio } from './lavagna.js';
const hash = (s) => { let h = 7; for (const c of s) h = (h * 31 + c.charCodeAt(0)) >>> 0; return h; }, scuro = (h) => { const n = parseInt(h.slice(1), 16); return (n >> 16) * .3 + ((n >> 8) & 255) * .59 + (n & 255) * .11 < 150; };

// ---------- comparse: persone in scena che non giocano (chi allena, chi è appena uscito) ----------
const comparsa = (V, G) => { G.s0 = G.s0 ?? G.s; G.s = 2; G.fissa = true; (V.comparse ??= []).push(G); return G; };
/** Chi esce: durante una scena resta visibile fino alla fine, altrimenti sparisce subito. */
export function congeda(V, G) { if (V.inScena) comparsa(V, G); else V.esce(G); }
/** Riporta tutto com'era prima della scena; si può chiamare in qualsiasi momento, anche se la scena viene saltata. */
export function pulisci(V) {
  V.inScena = false; for (const G of V.comparse || []) V.esce(G); V.comparse = []; if (V.set) { V.scena.remove(V.set.g); V.set.g.traverse((m) => { if (m.isMesh) { m.geometry.dispose(); m.material.map && m.material.map.dispose(); m.material.dispose(); } }); V.set.lav && V.set.lav.togli(); if (V.set.ombra) { Object.assign(V.sole.shadow.camera, V.set.ombra); V.sole.shadow.camera.updateProjectionMatrix(); } V.set = null; V.campo.g.visible = true; V.vista = null; V.liberaTutti(); V.reg.length = 0; for (const G of V.g) { G.fissa = G.fermo = false; G.occhi = null; G.g.visible = true; G.stile(null); } V.palla.visible = true; V.taglioCam = true; }
  V.ui.parla(null); V.ui.cambi(null);
}
/** Applica una volta sola i cambi di un evento, aspettando che chi entra sia pronto. */
export function* applica(V, e) { if (!e.cambi || V.cambiati === e) return; V.cambiati = e; V.attende = V.cambi(e); while (V.attende) yield; }

/** Chi allena: persona inventata, sempre la stessa per la stessa squadra; polo e pantaloni lunghi nei colori del club. */
export function allena(V, s) { return ((V.panca ??= [])[s] ??= prepara(V, s).then((G) => { G.riserva = { s }; (V.riserve ??= []).push(G); return G; })); }
async function prepara(V, s) {
  const q = V.squadre[s], d = V.divise[s], h = hash(q.nome + q.stagione + 'panca'), fem = h % 10 < (q.femminile ? 6 : 2), lum = (h) => { const n = parseInt(h.slice(1), 16); return (n >> 16) * .3 + ((n >> 8) & 255) * .59 + (n & 255) * .11; }, polo = lum(d.maglia) < 45 ? '#e9ecf2' : '#1b2233', altro = d.maglia; // mai uguale alla maglia di chi gioca
  const G = await V.persona({ nome: '', sport: 'calcio', club: q.nome, femminile: fem }, { pelle: .9 + (h % 5) * .5, capelli: fem ? ['coda', 'chignon', 'lunghi'][h % 3] : ['corti', 'rasati', 'corti'][h % 3], colore: ['#6f7076', '#3a2a1e', '#1b1512', '#9a9aa0'][(h >> 4) % 4], barba: fem ? 0 : (h >> 6) % 3, altezza: fem ? 172 : 180 + h % 7, numero: '', muscle: .22, belly: fem ? .05 : .12 + (h % 4) * .08 }, { sport: 'calcio', disegno: 'unita', n: 7, maglia: polo, altro, pantaloni: '#1a1f2a', calze: '#1a1f2a', testo: altro }, s, { mister: true, scarpe: '#14161b' });
  G.s = s; return G;
}
/** Porta in scena chi allena; durante l'attesa la partita resta ferma. */
function* chiamaCoach(V, s) { let C = null; V.attende = allena(V, s).then((G) => { C = G; }).catch(() => {}).then(() => { V.attende = null; }); while (V.attende) yield; if (C) { V.entra(C); comparsa(V, C); } return C; }

const pezzo = (V, g, geo, col, x, y, z, o = {}) => { const m = new V.T.Mesh(geo, new V.T.MeshStandardMaterial({ color: col, roughness: o.ruvido ?? .7, metalness: o.metallo || 0, ...(o.mat || {}) })); m.position.set(x, y, z); m.castShadow = o.ombra !== false; m.receiveShadow = true; if (o.ry) m.rotation.y = o.ry; g.add(m); return m; };
/** Ferma una persona in un punto, rivolta verso (gx, gz). */
const posto = (V, G, x, z, gx, gz, stile) => { G.metti(x, z, Math.atan2(gx - x, gz - z)); G.fissa = G.fermo = true; G.occhi = { x: gx, z: gz }; V.ordine(G, x, z, 0, G.occhi); G.stile(stile); };
const nascondi = (V, L) => L.forEach((G, i) => { G.metti(60 + i * 2, 60, 0); G.g.visible = false; G.fissa = G.fermo = true; V.ordine(G, G.pos.x, G.pos.z, 0); });

// ================================================================ TIMEOUT
/** Il timeout (o la pausa tra i quarti): i cinque in panchina ascoltano, la lavagnetta mostra l'azione che giocheranno. breve: meno frasi. */
export function* timeout(V, e, s, breve) {
  pulisci(V); V.inScena = true; yield* applica(V, e); const T = V.T, C = yield* chiamaCoach(V, s); V.ui.porta(null); V.portatore = null; V.reg.length = 0; V.fermi = true; V.lento = 1; V.stretta = 0; V.giri = 0;
  const S = new T.Group(), cx = s ? 6 : -6, ZP = -8.35, ZC = -6.72, tin = V.divise[s], L = V.chiude(s), set = V.set = { g: S }; V.posa(0, 0);
  // sedie della panchina, ad arco
  L.forEach((G, i) => { const k = i - (L.length - 1) / 2, x = cx + k * .8, z = ZP + Math.abs(k) * Math.abs(k) * .13, a = Math.atan2(cx - x, ZC - z) * .55, q = new T.Group(), y = .46 * G.H; q.position.set(x, 0, z); q.rotation.y = a; pezzo(V, q, new T.BoxGeometry(.5, .06, .48), tin.maglia, 0, y - .06, -.02); pezzo(V, q, new T.BoxGeometry(.5, .46, .05), tin.maglia, 0, y + .28, -.3); for (const [px, pz] of [[-.21, .18], [.21, .18], [-.21, -.24], [.21, -.24]]) pezzo(V, q, new T.CylinderGeometry(.016, .016, y - .08, 8), '#c9ced8', px, (y - .08) / 2, pz, { metallo: .6, ruvido: .35 }); S.add(q); posto(V, G, x, z, x + Math.sin(a) * 3, z + Math.cos(a) * 3, i % 2 ? 'sedutoB' : 'seduto'); });
  // chi è appena uscito resta in piedi dietro, l'altra squadra si raccoglie davanti alla sua panchina
  (V.comparse || []).filter((G) => G !== C).forEach((G, j) => { if (G.s0 === s) posto(V, G, cx + (j - 1) * .95 + .4, ZP - .98, cx, ZC, j % 2 ? 'fianchi' : 'conserte'); else posto(V, G, -cx + 1.9 + j * .7, ZP, -cx, -7, 'fianchi'); });
  V.di(1 - s).forEach((G, i) => { const a = i / 5 * 6.283; posto(V, G, -cx + Math.sin(a) * 1.05, -7.2 + Math.cos(a) * 1.05, -cx, -7.2, i % 2 ? 'fianchi' : 'pronto'); });
  const sc = schema(V, e, s), righe = parlaBasket(V, e, s, sc), num = (i) => (V.chi(s, i) || {}).numero ?? V.squadre[s].giocatori[i].num ?? '', frasi = breve ? [righe[0], ...righe.slice(-2)] : righe;
  // la lavagnetta, inclinata tra chi allena e chi ascolta
  const lav = set.lav = lavagnaBasket(T, sc, num, V.gioco), W = .56, H = .42, bo = new T.Group(); if (C) posto(V, C, cx, ZC, cx, ZP, 'lavagna'); const cy = .93 * (C ? C.H : 1); bo.position.set(cx, cy, ZC - .53); bo.rotation.set(-1.02, 0, 0); pezzo(V, bo, new T.BoxGeometry(W + .03, H + .03, .014), '#20262f', 0, 0, -.009); const fo = new T.Mesh(new T.PlaneGeometry(W, H), new T.MeshBasicMaterial({ map: lav.t, toneMapped: false })); fo.material.color.setScalar(.94); bo.add(fo); const pen = pezzo(V, bo, new T.CylinderGeometry(.008, .008, .13, 8), '#d3202b', 0, 0, .06); pen.rotation.set(1.1, 0, -.5); S.add(bo); lav.disegna(0); V.scena.add(S);
  const t0 = V.t, ini = { v: 0 }; let dove = 'arrivo', td = V.t, inq = 0; V.taglioCam = true; V.ui.taglio();
  V.vista = (P, M) => { const t = V.t - td; if (dove === 'lavagna') { P.set(cx, cy + 1.12, ZC - .33); M.set(cx, cy, ZC - .46); return { fov: 38, k: 7 }; } if (dove === 'coach') { P.set(cx - 1.15 + t * .05, 1.42, ZP + .5); M.set(cx + .12, 1.24, ZC); return { fov: 36, k: 7 }; } if (dove === 'squadra') { P.set(cx + 2.3 - t * .14, 1.4, ZC + .5); M.set(cx - .35, 1.0, ZP); return { fov: 34, k: 7 }; } if (dove === 'insieme') { P.set(cx + 1.4, 1.95, ZC + 2.9); M.set(cx, 1.3, ZP + .9); return { fov: 34, k: 7 }; } P.set(cx + (s ? -1 : 1) * (4.2 - t * .35), 2.5, ZC + 4.3 - t * .3); M.set(cx, .95, ZP + .5); return { fov: 34, k: 6 }; };
  if (e.tipo === 'timeout') V.ui.timeout(e); if (e.cambi) V.ui.cambi(e.cambi.flatMap((c) => c.ent.map((i, k) => ({ s: c.s, entra: i, esce: c.esc[k] })))); yield* V.asp(breve ? 1.6 : 2);
  const pos = C && C.posaV, base = pos && pos.slice();
  for (const f of frasi) {
    if (f.dove !== dove) { dove = f.dove; td = V.t; V.taglioCam = true; if (inq++) V.ui.taglio(); } V.ui.parla(s, f.t); const dur = clamp(1.3 + f.t.length * .036, 2.2, 4.4) + (dove === 'lavagna' ? 1 : 0), ti = V.t;
    if (dove === 'insieme') { // tutti in piedi, mani al centro
      bo.visible = false; const Z = ZP + 1.05; if (C) posto(V, C, cx, Z + .72, cx, Z, 'unisce'); L.forEach((G, i) => { const a = Math.PI + (i - (L.length - 1) / 2) * .92; posto(V, G, cx + Math.sin(a) * .74, Z + Math.cos(a) * .74, cx, Z, 'unisce'); }); yield* V.asp(dur * .62); V.suona('boato', .5); V.campo.F.esulta(s, .4); for (const G of [...L, C]) if (G) G.stile('alza'); yield* V.asp(dur * .38); continue; }
    while (V.t - ti < dur) { // la mano destra segue il tratto che si sta disegnando
      if (dove === 'lavagna') lav.disegna(((V.t - ti) - .3) / (dur - 1.1)); const p = lav.punta; pen.visible = !!p; if (p) pen.position.set((p[0] - .5) * W, (.5 - p[1]) * H, .05); if (C && C.posaV && C.posaN === 'lavagna' && base) { const R = V.canale('R'), k = Math.min(1, V.dt * 12), v = C.posaV; if (p) { const u = (.5 - p[1]) * H; v[R] += ((.5 - p[0]) * W - v[R]) * k; v[R + 1] += (.93 + u * .52 + .1 - v[R + 1]) * k; v[R + 2] += (.53 + u * .85 - v[R + 2]) * k; } else for (let i = 0; i < 3; i++) v[R + i] += (base[R + i] - v[R + i]) * k; if (dove === 'coach') { v[R + 1] += Math.sin(V.t * 5.2) * .012; } } yield; }
  }
  pulisci(V); V.fermi = false; V.fuori = true; V.suona('fischio', .5);
}

// ================================================================ SPOGLIATOI
function maglia(x, X, Y, w, d, n, nome) { // maglia appesa, disegnata
  x.save(); x.translate(X, Y); x.scale(w / 100, w / 100); x.strokeStyle = '#8c93a0'; x.lineWidth = 3; x.beginPath(); x.moveTo(-16, -6); x.lineTo(0, -16); x.lineTo(16, -6); x.moveTo(0, -16); x.lineTo(0, -24); x.stroke(); x.beginPath(); for (const [a, b] of [[-14, -6], [-30, -2], [-50, 22], [-36, 34], [-28, 26], [-28, 88], [28, 88], [28, 26], [36, 34], [50, 22], [30, -2], [14, -6], [0, 4]]) x.lineTo(a, b); x.closePath(); x.fillStyle = d.maglia; x.fill(); x.lineWidth = 2; x.strokeStyle = 'rgba(0,0,0,.35)'; x.stroke(); x.fillStyle = d.testo; x.textAlign = 'center'; x.textBaseline = 'middle'; x.font = '400 40px Anton'; x.fillText(n, 0, 50, 48); x.font = '700 9px system-ui'; x.fillText(nome.toUpperCase(), 0, 20, 50); x.restore();
}
function parete(V, w, h, posti, d, s) { // armadietti aperti con maglia, numero e nome; posti: [{x, G}]
  const T = V.T, K = 150, c = document.createElement('canvas'); c.width = w * K; c.height = h * K; const x = c.getContext('2d'); x.fillStyle = '#dfe3ea'; x.fillRect(0, 0, c.width, c.height); x.fillStyle = d.maglia; x.fillRect(0, 0, c.width, .42 * K); x.fillStyle = scuro(d.maglia) ? '#ffffff' : '#141a26'; x.font = `400 ${.27 * K | 0}px Anton`; x.textAlign = 'center'; x.textBaseline = 'middle'; x.fillText(V.squadre[s].nome.toUpperCase(), c.width / 2, .225 * K, c.width * .9);
  for (const p of posti) { const X = (p.x + w / 2) * K, W = .84 * K; x.fillStyle = '#7b5a3c'; x.fillRect(X - W / 2, .6 * K, W, (h - .6) * K); x.fillStyle = '#4b3524'; x.fillRect(X - W / 2 + 6, .6 * K + 6, W - 12, (h - .6) * K); if (p.G) { const n = V.ui.nome(s, p.G.i); x.fillStyle = '#f4f5f8'; x.fillRect(X - W * .4, .66 * K, W * .8, .14 * K); x.fillStyle = '#141a26'; x.font = `700 ${.09 * K | 0}px system-ui`; x.fillText(n, X, .735 * K, W * .74); maglia(x, X, 1.05 * K, W * .74, p.G.f.colP ? { maglia: p.G.f.colP, testo: '#15171c' } : d, p.G.numero, n); } }
  const t = new T.CanvasTexture(c); t.colorSpace = T.SRGBColorSpace; t.anisotropy = 8; return new T.Mesh(new T.PlaneGeometry(w, h), new T.MeshStandardMaterial({ map: t, roughness: .8 }));
}
/** L'intervallo di una squadra: seduti sulle panche ascoltano, la lavagna mostra il piano per il secondo tempo. */
export function* spogliatoio(V, e, s, breve) {
  pulisci(V); V.inScena = true; const T = V.T, C = yield* chiamaCoach(V, s); V.ui.porta(null); V.portatore = null; V.reg.length = 0; V.pressa = false; V.lento = 1; V.stretta = 0;
  const S = new T.Group(), d = V.divise[s], set = V.set = { g: S }, L = V.di(s).slice().sort((a, b) => 'PDCA'.indexOf(a.riga) - 'PDCA'.indexOf(b.riga) || a.posto - b.posto), RW = 9, RD = 7.6, RH = 3, FO = -RD / 2, n = L.length, fondo = Math.min(5, n), lati = n - fondo, sx = Math.ceil(lati / 2);
  V.campo.g.visible = false; V.palla.visible = false; V.posa(0, 40); nascondi(V, V.di(1 - s)); const oc = V.sole.shadow.camera; set.ombra = { left: oc.left, right: oc.right, top: oc.top, bottom: oc.bottom }; Object.assign(oc, { left: -7, right: 7, top: 7, bottom: -7 }); oc.updateProjectionMatrix();
  // stanza: pavimento, soffitto con le luci, pareti con gli armadietti
  pezzo(V, S, new T.PlaneGeometry(RW, RD).rotateX(-Math.PI / 2), '#59616e', 0, 0, 0, { ombra: false, ruvido: .55 }); const so = new T.Mesh(new T.PlaneGeometry(RW, RD).rotateX(Math.PI / 2), new T.MeshBasicMaterial({ color: '#aeb4bf' })); so.position.y = RH; S.add(so); for (const x of [-2.4, 0, 2.4]) { const l = new T.Mesh(new T.PlaneGeometry(.35, 4.6).rotateX(Math.PI / 2), new T.MeshBasicMaterial({ color: '#ffffff' })); l.position.set(x, RH - .01, 0); S.add(l); }
  const posti = L.map((G, i) => (i < fondo ? { G, x: (i - (fondo - 1) / 2) * 1.3, w: 0 } : i < fondo + sx ? { G, x: (i - fondo - (sx - 1) / 2) * 1.25, w: 1 } : { G, x: (i - fondo - sx - (lati - sx - 1) / 2) * 1.25, w: 2 })), pa = (w, r, x, z, ry) => { const m = parete(V, w, RH, r, d, s); m.position.set(x, RH / 2, z); m.rotation.y = ry; m.receiveShadow = true; S.add(m); };
  pa(RW, posti.filter((p) => p.w === 0), 0, FO, 0); pa(RD, posti.filter((p) => p.w === 1).map((p) => ({ ...p, x: -p.x + .5 })), -RW / 2, 0, Math.PI / 2); pa(RD, posti.filter((p) => p.w === 2).map((p) => ({ ...p, x: p.x - .5 })), RW / 2, 0, -Math.PI / 2); pezzo(V, S, new T.PlaneGeometry(RW, RH).rotateY(Math.PI), '#d3d8e1', 0, RH / 2, -FO, { ombra: false, mat: { emissive: '#8d8a80', emissiveIntensity: .45 } }); pezzo(V, S, new T.BoxGeometry(1, 2.15, .06), '#2b3547', -3.1, 1.07, -FO - .04);
  const legno = '#c69a63', pan = (w, x, z, ry) => { pezzo(V, S, new T.BoxGeometry(w, .06, .44), legno, x, .43, z, { ry }); for (const k of [-.42, 0, .42]) pezzo(V, S, new T.BoxGeometry(.06, .4, .36), '#39424f', x + Math.cos(ry) * w * k, .2, z - Math.sin(ry) * w * k, { ry }); }; pan(6.8, 0, FO + .3, 0); if (sx) pan(4, -RW / 2 + .3, -.5, Math.PI / 2); if (lati - sx) pan(4, RW / 2 - .3, -.5, -Math.PI / 2);
  const CX0 = -.75, CZ = 1.75; posti.forEach((p, i) => { const x = p.w === 0 ? p.x : p.w === 1 ? -RW / 2 + .36 : RW / 2 - .36, z = p.w === 0 ? FO + .36 : p.x - .5, vx = p.w === 0 ? 0 : p.w === 1 ? 1 : -1, vz = p.w === 0 ? 1 : 0, l = Math.hypot(.2 - x, CZ - z), gx = vx + (.2 - x) / l * .6, gz = vz + (CZ - z) / l * .6; posto(V, p.G, x, z, x + gx * 4, z + gz * 4, i % 3 === 1 ? 'sedutoB' : i % 5 === 4 ? 'sedutoC' : 'seduto'); }); // borracce per terra
  for (const [x, z] of [[-1.9, -2.75], [.75, -2.7], [3.55, .6], [-3.6, -1.1]]) { pezzo(V, S, new T.CylinderGeometry(.036, .036, .2, 12), d.maglia, x, .1, z, { ruvido: .35 }); pezzo(V, S, new T.CylinderGeometry(.018, .024, .04, 10), '#f4f5f8', x, .22, z); }
  // lavagna su cavalletto, accanto a chi allena
  const { L: righe, piano } = parlaCalcio(V, e, s), lav = set.lav = lavagnaCalcio(T, L.map((G) => ({ n: G.numero, riga: G.riga, lz: G.lz || 0 })), piano, d.maglia, scuro(d.maglia) ? '#ffffff' : '#141a26'), bw = 1.02, bh = 1.43, bo = new T.Group(); bo.position.set(.72, 1.42, 2.05); bo.rotation.set(0, Math.PI - .12, 0); pezzo(V, bo, new T.BoxGeometry(bw + .08, bh + .08, .04), '#e7eaf0', 0, 0, -.025, { metallo: .3 }); const fo = new T.Mesh(new T.PlaneGeometry(bw, bh), new T.MeshBasicMaterial({ map: lav.t, toneMapped: false })); fo.material.color.setScalar(.92); bo.add(fo); for (const k of [-1, 1]) pezzo(V, bo, new T.CylinderGeometry(.02, .02, 1.5, 8), '#aeb5c1', k * .42, -.68, -.08, { metallo: .6 }); S.add(bo); lav.disegna(0); V.scena.add(S);
  if (C) posto(V, C, CX0, CZ, CX0 + .25, -3, 'spiega');
  let dove = 'arrivo', td = V.t; V.taglioCam = true; V.ui.taglio(); V.vista = (P, M) => { const t = V.t - td; if (dove === 'lavagna') { P.set(.12 - t * .02, 1.5, -1.05); M.set(.2, 1.2, 2.05); return { fov: 42, k: 7 }; } if (dove === 'mister') { P.set(.3 + t * .05, 1.6, -.55); M.set(CX0 + .32, 1.46, CZ); return { fov: 38, k: 7 }; } if (dove === 'squadra') { const k = sm(t / 4); P.set(lerp(1.7, -1.5, k), 1.45, .75); M.set(lerp(-1.6, 1.3, k), .98, FO + .5); return { fov: 40, k: 9 }; } if (dove === 'insieme') { P.set(2.7 - t * .1, 1.8, 2.9); M.set(-.3, 1.05, -2.2); return { fov: 48, k: 7 }; } P.set(-3 + t * .3, 2.25, 3.4); M.set(.25, .95, -1.6); return { fov: 52, k: 6 }; };
  V.ui.intervallo(s); yield* V.asp(breve ? 1.5 : 2.2); const frasi = breve ? righe.filter((f, i) => i === 0 || f.dove === 'lavagna' || f.cambi || f.dove === 'insieme') : righe;
  for (const f of frasi) {
    if (f.dove !== dove) { dove = f.dove; td = V.t; V.taglioCam = true; V.ui.taglio(); } V.ui.parla(s, f.t); if (f.cambi) V.ui.cambi(f.cambi.map((c) => ({ s, entra: c.entra, esce: c.esce }))); if (C) C.stile({ lavagna: 'indica', mister: 'spiega', squadra: 'calma', insieme: 'convinto' }[dove]); const dur = clamp(1.3 + f.t.length * .036, 2.2, 4.4) + (dove === 'lavagna' ? 1 : 0), ti = V.t;
    if (dove === 'insieme') { posti.forEach((p) => { const G = p.G, x = G.pos.x * .84, z = p.w === 0 ? G.pos.z + .55 : G.pos.z; posto(V, G, x, z, .1, CZ, 'applaude'); }); yield* V.asp(dur * .55); V.suona('boato', .35); for (const G of L) { G.stile(G.seme < .5 ? 'alza' : 'gioia'); } yield* V.asp(dur * .45); continue; }
    while (V.t - ti < dur) { if (dove === 'lavagna') lav.disegna(((V.t - ti) - .4) / (dur - 1.3)); if (C && C.posa && C.posaV) { const R = V.canale('R'); C.posaV[R + 1] += Math.cos(V.t * 4.4) * .006; C.posaV[R] += Math.cos(V.t * 2.7) * .003; } yield; }
  }
  pulisci(V);
}

// ================================================================ CAMBI
/** Cambi a bordo campo: chi esce arriva alla linea, si batte il cinque con chi entra. L: eventi di cambio dello stesso momento. */
export function* sostituzione(V, L, mostra) {
  const calcio = !V.basket, lista = calcio ? L.map((e) => ({ s: e.sq, entra: e.entra, esce: e.esce })) : L.flatMap((e) => e.cambi.flatMap((c) => c.ent.map((i, k) => ({ s: c.s, entra: i, esce: c.esc[k] })))); pulisci(V); V.inScena = !!mostra;
  for (const e of L) if (calcio) { V.attende = V.cambi(e); while (V.attende) yield; } else yield* applica(V, e);
  if (!mostra) { V.inScena = false; V.ui.cambi(lista); return; }
  V.ui.porta(null); V.portatore = null; V.fermi = true; V.pressa = false; V.lento = 1; V.stretta = 0; V.reg.length = 0; V.set = { g: new V.T.Group() }; V.scena.add(V.set.g); V.liberaTutti(); const Z = calcio ? -32 : -7.5, passo = calcio ? 1.9 : 1, cop = lista.map((c) => ({ ...c, N: V.chi(c.s, c.entra), G: (V.comparse || []).find((G) => G.s0 === c.s && G.i === c.esce) })).filter((c) => c.N && c.G), tutti = new Set(cop.flatMap((c) => [c.N, c.G]));
  const dueS = new Set(cop.map((c) => c.s)).size > 1, per = [0, 0]; for (const c of cop) { const m = cop.filter((x) => x.s === c.s).length, k = per[c.s]++ - (m - 1) / 2; c.x = (dueS ? (c.s ? 1 : -1) * (calcio ? 3 : 2.9) : 0) + k * passo; c.G.metti(c.x + .15, Z + (calcio ? 9 : 5.2), Math.PI); c.G.fermo = c.N.fermo = false; c.G.fissa = c.N.fissa = true; c.N.metti(c.x, Z - .75, 0); c.N.occhi = { x: c.x, z: Z + 9 }; c.G.occhi = { x: c.x, z: Z - 4 }; V.ordine(c.N, c.x, Z - .75, 0, c.N.occhi); V.ordine(c.G, c.x + .1, Z + .35, calcio ? 4.4 : 3.2, c.G.occhi); c.N.stile('applaude'); }
  // gli altri aspettano, lontani dalla linea
  let j = 0; for (const G of V.g) if (!tutti.has(G)) { if (G.pos.z < Z + (calcio ? 12 : 6.5)) G.metti((j % 2 ? 1 : -1) * (calcio ? 9 + j * 2 : 4.2 + j * .8), Z + (calcio ? 13 : 7) + (j % 3), Math.PI); j++; G.fissa = true; V.ordine(G, G.pos.x, G.pos.z, 0, { x: 0, z: Z }); G.stile(j % 3 ? 'fianchi' : null); }
  V.posa(calcio ? 6 : 3, Z + (calcio ? 16 : 9)); const larga = Math.max(...cop.map((c) => Math.abs(c.x)), 0), t0 = V.t; V.taglioCam = true; V.ui.taglio(); V.vista = (P, M) => { const t = V.t - t0; P.set(larga + 3.6 - t * .12, 1.75, Z + 4.6 + larga * .8 - t * .15); M.set(-.1, 1.0, Z + .3); return { fov: calcio && larga < 2 ? 31 : 38, k: 6 }; };
  V.suona('fischio', .5); V.ui.cambi(lista); for (const c of cop) V.campo.F.esulta(c.s, .3);
  yield* V.finche(() => cop.every((c) => c.G.pos.z < Z + .7), 3.6); for (const c of cop) { c.N.stile('cinque'); c.G.stile('cinque'); } yield* V.asp(.6); V.suona('presa', .5);
  for (const c of cop) { c.N.stile(null); c.G.stile(null); c.N.occhi = false; c.G.occhi = false; V.ordine(c.N, c.x - .75, Z + 9, calcio ? 5.4 : 4.2, false); V.ordine(c.G, c.x + .75, Z - 2.1, 1.6, false); } yield* V.asp(1.7);
  pulisci(V); V.fermi = false; V.fuori = true;
}

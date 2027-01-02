// ScoutTable Game — la base della partita in 3D: palla, ordini ai giocatori, registrazione per il rallentatore, telecamera e luci.
// © Roberto Di Flumeri
import { sagoma, fondi, ombreLeggere, lontano, unaPassata, accorpa } from './leggero.js';
import { palla as materialePalla } from '../avatar/figura.js';
import { AT } from '../avatar/rig.js';
import { BORDO } from './giocatore.js';
import { Resa, Scia, Particelle } from './resa.js';
export const clamp = (v, a, b) => (v < a ? a : v > b ? b : v), lerp = (a, b, k) => a + (b - a) * k, sm = (k) => (k = clamp(k, 0, 1)) * k * (3 - 2 * k), dist = (a, b) => Math.hypot(a.x - b.x, a.z - b.z), TAU = Math.PI * 2;
const HZ = 20, SEC = 8;
const ERBA = ['#4d8a35', '#6fa843', '#2f5e22', '#6b5a34'];
/** Riflessi dell'impianto (fari, tribune, campo) su pelle, stoffa, scarpe e coppa. */
export function ambiente(T, R, basket) {
  const S = new T.Scene(), m = (c, k) => new T.MeshBasicMaterial({ color: new T.Color(c).multiplyScalar(k), side: T.DoubleSide }), via = [], box = (w, h, d, x, y, z, mat) => { const q = new T.Mesh(new T.BoxGeometry(w, h, d), mat); q.position.set(x, y, z); S.add(q); via.push(q); };
  box(40, 24, 40, 0, 10, 0, m(basket ? '#2a3040' : '#4a6288', 1)); box(38, .2, 38, 0, -1, 0, m(basket ? '#a9753f' : '#3f7a34', .8)); for (const x of [-12, 0, 12]) for (const z of [-9, 9]) box(5, .3, 2.4, x, 17, z, m('#fff6e4', 14)); for (const x of [-18, 18]) box(.3, 3, 16, x, 9, 0, m('#cfe0ff', 3));
  const P = new T.PMREMGenerator(R), t = P.fromScene(S, .03); P.dispose(); via.forEach((q) => { q.geometry.dispose(); q.material.dispose(); }); return t;
}
/** Nel parquet si specchiano solo i vicini. */
const l2 = (G, V) => Math.hypot(G.pos.x - V.occhio.x, G.pos.z - V.occhio.z) < 13 || !V.prima;
function sfumo(T) { const c = document.createElement('canvas'); c.width = c.height = 64; const g = c.getContext('2d'), q = g.createRadialGradient(32, 32, 0, 32, 32, 32); q.addColorStop(0, '#fff'); q.addColorStop(.35, '#999'); q.addColorStop(1, '#000'); g.fillStyle = q; g.fillRect(0, 0, 64, 64); return new T.CanvasTexture(c); }

export class Vista {
  /** o: {T, R, campo, rp raggio palla, basket, ui, qualita} */
  constructor(o) {
    Object.assign(this, o); const T = o.T; this.t = 0; this.g = []; this.scena = new T.Scene(); this.scena.background = new T.Color(o.campo.sfondo); this.scena.add(o.campo.g); this.cam = new T.PerspectiveCamera(24, 1, .3, 420);
    const L = o.campo.luci; const he = new T.HemisphereLight(...L.hemi); this.scena.add(he); const s = this.sole = new T.DirectionalLight(L.sole[0], L.sole[1]); s.castShadow = true; s.shadow.mapSize.setScalar((o.livello ?? 1) > 1 ? 2048 : 1024); const m = L.ombra; Object.assign(s.shadow.camera, { left: -m, right: m, top: m, bottom: -m, near: 1, far: 110 }); s.shadow.normalBias = o.basket ? .03 : .06; s.shadow.bias = -.0006; this.dirSole = new T.Vector3(...L.sole[2]); this.scena.add(s, s.target);
    const c = new T.DirectionalLight(L.contro[0], L.contro[1]); c.position.set(...L.contro[2]); this.scena.add(c); BORDO.value = new T.Color(L.bordo[0]).multiplyScalar(L.bordo[1]);
    const nb = o.campo.nebbia; this.foschia = nb ? new T.FogExp2(nb.colore, nb.densita * .55) : null; if ((o.livello ?? 1) < 2) this.scena.fog = this.foschia;
    /** Buio in sala: k da 0 (luci di gara) a 1 (solo i fari colorati). */
    this.buio = (k) => { this.buioK = k; this.resa.neb?.forEach((n) => n.U.li.value.copy(n.li0).multiplyScalar(1 - k * .85)); he.intensity = L.hemi[2] * (1 - k * .78); s.intensity = L.sole[1] * (1 - k * .8); c.intensity = L.contro[1] * (1 - k * .25); this.campo.show?.(this.t, k); };
    this.resa = new Resa(T, o.R, o.livello ?? 1, { basket: o.basket, specchia: !!o.campo.specchio, nebbia: o.campo.nebbia, ...o.campo.resa }); this.scia = new Scia(T, o.basket); this.part = new Particelle(T); this.scena.add(this.scia.m, this.part.m);
    this.palla = new T.Mesh(new T.SphereGeometry(o.rp, 28, 18), materialePalla(T, o.basket)); this.palla.castShadow = true; this.palla.layers.enable(1); for (const q of o.campo.riflette || []) q.traverse((x) => x.layers.enable(1)); this.scena.traverse((x) => x.isLight && x.layers.enable(1)); this.scena.add(this.palla); this.p = this.palla.position; this.p.set(0, o.rp, 0); this.pv = new T.Vector3(); this.b = { tipo: 'ferma' }; this.prec = new T.Vector3(); this.asse = new T.Vector3(); this.tmp = new T.Vector3(); this.tmp2 = new T.Vector3();
    this.riflessi = ambiente(T, o.R, o.basket); ombreLeggere(o.R); accorpa(T, o.campo.g, o.campo.mobili || []); if (o.campo.can) for (const c of Object.values(o.campo.can)) accorpa(T, c.q, [c.an, c.net, c.lu.m]);
    const om = this.piedi = new T.InstancedMesh(new T.PlaneGeometry(.44, .44).rotateX(-Math.PI / 2), new T.MeshBasicMaterial({ color: '#000000', alphaMap: sfumo(T), transparent: true, opacity: .62, depthWrite: false, polygonOffset: true, polygonOffsetFactor: -4, polygonOffsetUnits: -4 }), 64); om.frustumCulled = false; om.count = 0; om.renderOrder = 2; this.scena.add(om); this.mat = new T.Matrix4();
    this.gen = null; this.reg = []; this.regT = 0; this.replay = null; this.mira = new T.Vector3(); this.occhio = new T.Vector3(); this.fov = 24; this.veloce = 1; this.lento = 1; this.lentoV = 1; this.stretta = 0; this.strettaV = 0; this.camera = o.camera || 'tv'; this.taglioCam = true; this.vista = null;
  }
  entra(G) { if (G.riserva) { G.s = G.riserva.s; G.s0 = undefined; G.fissa = G.fermo = G.guida = G.taglia = G.blocca = G.inPost = false; G.ord = G.meta = G.contatto = G.occhi = G.scia = G.tappe = null; G.sviato = G.scatto = G.copre = 0; G.g.visible = true; G.stile(null); } this.g.push(G); this.scena.add(G.g); sagoma(this.T, G, this.divise && this.divise[G.s]); fondi(this.T, G); unaPassata(G.g); G.pigro(); G.lista = this; G.sporco = true; G.g.traverse((m) => { if (m.isMesh && m.material) { if (m.material.transparent) m.castShadow = false; if (m.material.isMeshStandardMaterial && !m.receiveShadow && m.material.vertexColors) { m.material.envMap = this.riflessi.texture; m.material.envMapIntensity = .42; } } }); return G; }
  /** Indice di un canale della posa ('R': mano destra…), per muoverla fotogramma per fotogramma. */
  canale(k) { return AT[k]; }
  esce(G) { G.lista = null; lontano(G, false); this.g = this.g.filter((x) => x !== G); if (G.riserva) G.g.removeFromParent(); else G.togli(); this.reg.length = 0; }
  di(s) { return this.g.filter((x) => x.s === s); }
  chi(s, i) { return this.g.find((x) => x.s === s && x.i === i); }

  // ---------- copione: ogni azione è un generatore che avanza un fotogramma alla volta ----------
  *asp(s) { let t = 0; while (t < s) { yield; t += this.dt; } }
  *finche(f, max = 5) { let t = 0; while (!f() && t < max) { yield; t += this.dt; } return t < max; }
  /** Ordine diretto a un giocatore: dove andare, a che velocità, cosa guardare. null: torna a pensare alla squadra. */
  ordine(G, x, z, v = 5, guarda = null, acc = 9) { G.ord = { x, z, v, guarda, acc }; }
  libera(G) { G.ord = null; }
  liberaTutti() { for (const G of this.g) { G.ord = null; G.contatto = null; G.inPost = false; } }

  // ---------- palla ----------
  porta(G) { this.b = { tipo: 'piede', G }; this.portatore = G; }
  inMano(G, m = 'm') { this.b = { tipo: 'mano', G, m, k: 0 }; this.portatore = G; }
  palleggia(G, m = 'r') { this.b = { tipo: 'palleggio', G, m, m2: m, f: 0, k: 0 }; this.portatore = G; }
  /** Volo verso un punto in T secondi, con gobba h; `poi` all'arrivo, `curva` devia di lato. */
  volo(x, y, z, T, h, o = {}) { this.b = { tipo: 'volo', a: this.p.clone(), x, y, z, T: Math.max(.05, T), h, t: 0, ...o }; this.portatore = null; return T; }
  gioca(vx, vy, vz) { this.b = { tipo: 'libera' }; this.pv.set(vx, vy, vz); this.portatore = null; }
  posa(x, z, y = this.rp) { this.p.set(x, y, z); this.pv.set(0, 0, 0); this.b = { tipo: 'ferma' }; this.portatore = null; this.prec.copy(this.p); }
  muoviPalla(dt) {
    const b = this.b, p = this.p, r = this.rp; this.prec.copy(p);
    if (b.tipo === 'volo') {
      b.t += dt; const k = Math.min(1, b.t / b.T), q = b.terra ? 1 - (1 - k) ** 1.35 : k, c = b.curva ? Math.sin(k * Math.PI) * b.curva : 0, dx = b.x - b.a.x, dz = b.z - b.a.z, l = Math.hypot(dx, dz) || 1;
      p.set(b.a.x + dx * q - dz / l * c, lerp(b.a.y, b.y, q) + 4 * b.h * k * (1 - k), b.a.z + dz * q + dx / l * c); if (p.y < r) p.y = r;
      if (k >= 1) { const v = 1 / b.T; this.pv.set(dx * v * (b.terra ? .32 : 1), (b.y - b.a.y) * v - 4 * b.h * v, dz * v * (b.terra ? .32 : 1)); this.b = { tipo: 'libera' }; b.poi && b.poi(); }
    } else if (b.tipo === 'libera') {
      this.pv.y -= 9.81 * dt; p.addScaledVector(this.pv, dt); if (p.y < r) { p.y = r; if (this.pv.y < -1.1) { this.pv.y *= this.basket ? -.72 : -.55; this.pv.x *= .82; this.pv.z *= .82; this.rimbalza && this.rimbalza(); } else this.pv.y = 0; } if (p.y <= r + .01) { const f = Math.exp(-dt * .75); this.pv.x *= f; this.pv.z *= f; } this.limiti && this.limiti(dt);
    } else if (b.tipo === 'piede') { // conduzione: tocchi a ritmo di corsa, palla sempre poco avanti
      const G = b.G, s = G.speed, a = s > .6 ? Math.atan2(G.vx, G.vz) : G.yaw, d = (this.prima && G === this.io ? 1.15 : .42) + Math.min(.42, s * .07) + Math.max(0, Math.sin(G.fase * TAU * 2)) * Math.min(.34, s * .06), k = Math.min(1, dt * 16); let vic = null, vd = 2.3; for (const Q of this.g) if (Q.s !== G.s) { const q = dist(Q.pos, G.pos); if (q < vd) { vd = q; vic = Q; } } const la = vic ? -Math.sign((vic.pos.x - G.pos.x) * Math.cos(a) - (vic.pos.z - G.pos.z) * Math.sin(a) || 1) * .2 : -.08; b.lato = (b.lato ?? -.08) + (la - (b.lato ?? -.08)) * Math.min(1, dt * 5); const lx = Math.cos(a) * b.lato, lz = -Math.sin(a) * b.lato; p.x += (G.pos.x + Math.sin(a) * d + lx - p.x) * k; p.z += (G.pos.z + Math.cos(a) * d + lz - p.z) * k; p.y += (r - p.y) * Math.min(1, dt * 14);
    } else if (b.tipo === 'mano') { b.k = Math.min(1, b.k + dt * 9); const v = b.G.manoDi(b.m, this.tmp); if (b.m === 'm') { const a = b.G.yaw; v.x += Math.sin(a) * .05; v.z += Math.cos(a) * .05; } else { const o = b.G.f.bones['lowerarm_' + b.m].getWorldPosition(this.tmp2); o.subVectors(v, o).normalize(); v.addScaledVector(o, .07); v.y += .05; } p.lerp(v, b.k); }
    else if (b.tipo === 'palleggio') { // la mano spinge la palla e la riprende; nel cambio di mano la palla rimbalza davanti e passa dall'altra parte
      const G = b.G, a = G.yaw + G.giro, s = G.speed; b.m2 ??= b.m; b.k = Math.min(1, b.k + dt * 7); const incrocio = b.m2 !== b.m; b.f += dt * (1.5 + Math.min(.55, s * .08) + (b.ritmo || 0) + (incrocio ? .9 : 0)); let f = b.f % 1; const prima = b.pf || 0; b.pf = f;
      if (prima < .5 && f >= .5) this.rimbalza && this.rimbalza(); if (f < prima) { b.m = b.m2; if (b.cambia) { b.m2 = b.cambia; b.cambia = null; b.come = b.modo || 'incrocio'; b.modo = null; if (b.m2 !== b.m) { b.tm = this.t; if (!G.gesto && !G.clip) G.fai(b.come + (b.m === 'r' ? '' : '_s'), { corre: 1, v: 1.12 }); } } }
      const u = Math.abs(f * 2 - 1); G.pal = -.17 * (1 - u) * (1 - u) - (u > .75 ? 0 : .03); const v = G.manoDi(b.m, this.tmp), av = incrocio ? (b.come === 'dietro' ? -.34 : b.come === 'sottoGamba' ? .02 : .3) : .09, y0 = v.y; let x = v.x, z = v.z, y1 = y0; if (b.m2 !== b.m) { G.manoDi(b.m2, this.tmp2); x = lerp(x, this.tmp2.x, sm(f)); z = lerp(z, this.tmp2.z, sm(f)); y1 = lerp(y0, this.tmp2.y, f); }
      const alt = Math.max(r * 3, y1 - G.pal * (1 - u) - .1), y = r + (alt - r) * (1 - (1 - u) ** 2); this.tmp2.set(x + Math.sin(a) * av + G.vx * .03, y, z + Math.cos(a) * av + G.vz * .03); p.lerp(this.tmp2, b.k);
    }
    // chi prende la palla la raggiunge a velocità credibile: mai un salto da un punto all'altro
    if ((b.tipo === 'piede' || b.tipo === 'mano' || b.tipo === 'palleggio') && !this.taglioCam && !b.k0) { const l = p.distanceTo(this.prec), mx = 19 * dt; if (l > mx) p.lerpVectors(this.prec, p, mx / l); }
    const mx = p.x - this.prec.x, mz = p.z - this.prec.z, m = Math.hypot(mx, mz); if (m > 1e-4 && b.tipo !== 'mano') { this.asse.set(mz / m, 0, -mx / m); this.palla.rotateOnWorldAxis(this.asse, Math.min(.9, m / r)); }
  }

  /** Fa avanzare la scena; se un'azione si inceppa si passa alla successiva senza fermare la partita. */
  copione() { if (!this.gen) return; try { if (this.gen.next().done) this.gen = null; } catch (e) { console.error('azione saltata', e.stack || e); this.gen = null; this.replay = null; this.ui.replay(false); this.attende = null; if (this.copioneRotto) this.copioneRotto(); else this.saltaEvento && this.saltaEvento(); } }

  // ---------- un passo di simulazione ----------
  sub(dt, ultimo = true) {
    this.dt = dt; this.t += dt; this.copione(); this.pensa(dt);
    for (const G of this.g) { const o = G.ord || G.meta; if (o && !(G.clip && !G.clip.esci && !G.clip.o.muove)) { this.muove(G, o, dt); } else if (G.clip) { const f = Math.exp(-dt * (G.clip.n === 'slide' ? 1.6 : 6)); G.vx *= f; G.vz *= f; } if (G.gesto && !G.gesto.o.corre) { const f = Math.exp(-dt * 7); G.vx *= f; G.vz *= f; } let q = (o && o.guarda) ?? G.occhi; if (q === this.p && (this.portatore === G || dist(G.pos, this.p) < .8)) q = null; G.preciso = !!q; if (q === false) G.guarda = null; else if (q) G.guardaVerso(q.x, q.z); else if (this.portatore === G || dist(G.pos, this.p) < .9) { const d = this.dir(G.s); G.guardaVerso(this.basket ? 12.4 * d : G.pos.x + d * 9, this.basket ? 0 : G.pos.z * .9); } else G.guardaVerso(this.p.x, this.p.z); if (G.speed > 5.6 && !q) G.guarda = null; }
    const L = this.g; for (const G of L) if (G.scia) { const s = G.scia; if (this.t >= s.a) G.scia = null; else if (this.t >= s.da) { G.pos.x += s.x * dt; G.pos.z += s.z * dt; } } this.contatti(dt); if (this.arb) this.arb.passo(dt);
    const c = this.cam.position; this.giro2 = (this.giro2 || 0) + 1; for (let i = 0; i < L.length; i++) { const G = L[i]; G.muoviti(dt); if (!ultimo) continue; const lon = Math.hypot(G.pos.x - c.x, G.pos.z - c.z), vivo = G === this.io || this.b.G === G || G.contatto || this.inScena, ogni = vivo ? 0 : G.gesto || G.clip ? (G.lontano ? .03 : 0) : G.fuori ? .1 : G.lontano ? .046 : lon > 9 ? .03 : 0; if (G.dtp < ogni - .004) { if (!G.lontano && !G.fuori && G.speed > .05) { G.g.position.x = G.pos.x; G.g.position.z = G.pos.z; G.sporco = true; } continue; } const t = G.dtp; G.dtp = 0; G.aggiorna(t, G.fuori || G.lontano, true); } this.muoviPalla(dt); if (ultimo) this.contattiFini(dt * 1);
    this.regT += dt; if (this.regT > 1 / HZ) { this.regT = Math.min(1 / HZ, this.regT - 1 / HZ); this.registra(); }
  }
  // ---------- coordinazione: strade che si evitano, cambi di direzione con il piede piantato, corpi che si toccano senza attraversarsi ----------
  /** Un passo verso il punto dell'ordine: si aggira chi sta in mezzo e, se la direzione cambia di netto, prima si frena sul piede esterno. */
  muove(G, o, dt) {
    const dx = o.x - G.pos.x, dz = o.z - G.pos.z, d = Math.hypot(dx, dz); if (d < .12) { G.devia = 0; G.verso(o.x, o.z, 0, dt, o.acc || 8); return; } if (this.inScena) { G.verso(o.x, o.z, o.v, dt, o.acc || 8); return; }
    let ux = dx / d, uz = dz / d, v = o.v; const lat = this.schiva(G, o, ux, uz, d, v); G.devia += (lat - G.devia) * Math.min(1, dt * 9); if (Math.abs(G.devia) > .02) { const x = ux + uz * G.devia, z = uz - ux * G.devia, l = Math.hypot(x, z); ux = x / l; uz = z / l; }
    const sp = G.speed; if (sp > 2.7 && d > 1.3 && v > 2.4 && !G.gesto && !G.clip && !G.guida && !(G.svolta > this.t)) { let a = Math.atan2(ux, uz) - Math.atan2(G.vx, G.vz); a = Math.atan2(Math.sin(a), Math.cos(a)); if (Math.abs(a) > 1.2) this.taglia(G, a); }
    if (G.frena > this.t) v = Math.min(v, Math.max(.8, sp * .45)); G.verso(G.pos.x + ux * d, G.pos.z + uz * d, v, dt, G.frena > this.t ? Math.max(o.acc || 8, 13) : o.acc || 8);
  }
  /** Cambio netto di direzione (a > 0: verso la sinistra di chi corre). Gli sport aggiungono quello che succede alla palla. */
  taglia(G, a) { G.svolta = this.t + 1.1; G.frena = this.t + .15; if (this.svoltaPalla && this.b.G === G && this.svoltaPalla(G, a)) return; const dir = Math.atan2(G.vx, G.vz); if (G.speed < 3.6 || G.piantato > this.t || G.guarda != null && Math.abs(Math.atan2(Math.sin(G.yaw - dir), Math.cos(G.yaw - dir))) > .9) return; G.piantato = this.t + 2.6; G.fai('pianta' + (a > 0 ? '' : '_s'), { corre: 1, v: 1 + Math.min(.25, G.speed * .03) }); }
  /** Quanto spostarsi di lato per non finire addosso a chi si troverà sulla strada tra poco. */
  schiva(G, o, ux, uz, d, v) {
    let lat = 0; const port = this.portatore === G; for (const Q of this.g) {
      if (Q === G || G.contatto === Q || !Q.g.visible) continue; const rx = Q.pos.x - G.pos.x, rz = Q.pos.z - G.pos.z, D = Math.hypot(rx, rz); if (D > 4.2 || D < .05) continue; if (Math.hypot(Q.pos.x - o.x, Q.pos.z - o.z) < 1.05 && d < 2.4) continue; // è proprio lui che si vuole raggiungere
      const av = rx * ux + rz * uz; if (av < .05) continue; const wx = ux * v - Q.vx, wz = uz * v - Q.vz, w2 = wx * wx + wz * wz; if (w2 < .3) continue; const t = clamp((rx * wx + rz * wz) / w2, 0, 1.15); if (t * v > d + .3) continue;
      const mx = rx - wx * t, mz = rz - wz * t, m = Math.hypot(mx, mz), R = 1.12; if (m >= R) continue; const l = mx * uz - mz * ux, s = Math.abs(l) > .06 ? Math.sign(l) : 1; lat -= s * (1 - m / R) * (1.25 - t) * (port ? .75 : 1.25);
    } return clamp(lat, -1.15, 1.15);
  }
  raggio(G) { return G.gesto && G.gesto.aria ? .34 : this.basket && (G.posa === 'difende' || G.posa === 'marca' || G.posa === 'blocco' || G.posa === 'taglia') ? .43 : .39; }
  /** I corpi si toccano, si spostano e assorbono l'urto: nessuno passa attraverso un altro. */
  contatti(dt) {
    const L = this.g, sc = this.inScena; for (let i = 0; i < L.length; i++) for (let j = i + 1; j < L.length; j++) {
      const a = L[i], b = L[j]; let dx = b.pos.x - a.pos.x, dz = b.pos.z - a.pos.z; if (Math.abs(dx) > .95 || Math.abs(dz) > .95) continue; let d = Math.hypot(dx, dz); const legati = a.contatto === b || b.contatto === a, rr = sc ? .62 : legati ? .56 : this.raggio(a) + this.raggio(b); if (d >= rr) continue; if (d < .02) { dx = Math.sin(a.seme * 6); dz = Math.cos(a.seme * 6); d = 1; }
      const fa = a.fermo || a.guida ? 0 : 1, fb = b.fermo || b.guida ? 0 : 1; if (!fa && !fb) continue; const nx = dx / d, nz = dz / d, pen = rr - (d === 1 ? 0 : d), q = Math.min(pen, dt * Math.min(5.5, 1 + pen * 16)) / (fa + fb); a.pos.x -= nx * q * fa; a.pos.z -= nz * q * fa; b.pos.x += nx * q * fb; b.pos.z += nz * q * fb;
      const vn = (b.vx - a.vx) * nx + (b.vz - a.vz) * nz; if (vn < 0 && !sc) { const k = -vn * (1 - Math.exp(-dt * 13)) / (fa + fb); a.vx -= nx * k * fa; a.vz -= nz * k * fa; b.vx += nx * k * fb; b.vz += nz * k * fb; if (vn < -1.6 && a.s !== b.s) { const u = Math.min(.16, -vn * .035); a.urtoX -= nx * u * fa; a.urtoZ -= nz * u * fa; b.urtoX += nx * u * fb; b.urtoZ += nz * u * fb; } }
    }
  }
  /**
   * Mani e piedi sul bersaglio: chi tiene la palla la stringe davvero ai lati, chi palleggia la spinge dall'alto, il piede che calcia arriva sul pallone,
   * portieri, stoppatori e rimbalzisti allungano il braccio verso la palla, chi difende in post appoggia le mani.
   */
  contattiFini(dt) {
    const b = this.b, p = this.p, r = this.rp, v = this.tmp, fly = b.tipo === 'volo' || b.tipo === 'libera'; for (const G of this.g) {
      if (G.fuori || !G.g.visible) continue; const q = G.gesto, mia = b.G === G && !fly, d3 = Math.hypot(G.pos.x - p.x, G.pos.z - p.z), c = Math.cos(G.yaw + G.giro), n = Math.sin(G.yaw + G.giro); if (d3 > 2.6 && !(G.ik && G.ik.vivo > 0) && !G.contatto) continue; let l = 0, R = 0, tl = null, tr = null, pi = 0, lato = 'r';
      if (mia && b.tipo === 'mano') { if (b.m === 'm') { l = R = b.k; const k = r * .93; tl = [p.x + c * k, p.y - .01, p.z - n * k]; tr = [p.x - c * k, p.y - .01, p.z + n * k]; } }
      else if (mia && b.tipo === 'palleggio') { const f = b.f % 1, k = sm((Math.abs(f * 2 - 1) - .55) / .35), t = [p.x, p.y + r * .95, p.z]; if (f > .5 ? b.m2 === 'l' : b.m === 'l') { l = k; tl = t; } else { R = k; tr = t; } }
      else if (fly && q && /^(tuffo|presa|stoppa|contesta|rimbalzo|ruba|schiaccia|alley|tapin|pugno)/.test(q.n) && Math.abs(q.t - q.G.via) < .3) { for (const s of ['l', 'r']) { const o = G.manoDi(s, v), D = o.distanceTo(p), k = sm((.95 - D) / .6) * (1 - Math.abs(q.t - q.G.via) / .3); if (k > .05) { const e = s === 'l' ? 1 : -1, t = [p.x + c * r * .7 * e, p.y, p.z - n * r * .7 * e]; if (s === 'l') { l = k; tl = t; } else { R = k; tr = t; } } } }
      if (!this.basket && q && !q.G.aria && /^(tira|passa|alVolo|tacco|rabona|rientro|suola|stop)/.test(q.n)) { const k = 1 - Math.abs(q.t - q.G.via) / .1; if (k > 0 && p.y < 1.1) { const a = G.piede(v, 'r').distanceTo(p), z = G.piede(this.tmp2, 'l').distanceTo(p); lato = a <= z ? 'r' : 'l'; if (Math.min(a, z) < .6) pi = sm(k); } }
      if (G.contatto && G.posa === 'reggePost') { const A = G.contatto; l = R = .8; const x = A.pos.x - G.pos.x, z = A.pos.z - G.pos.z, L = Math.hypot(x, z) || 1, y = 1.18 * A.H, k = L - .17; tl = [G.pos.x + x / L * k + c * .15, y, G.pos.z + z / L * k - n * .15]; tr = [G.pos.x + x / L * k - c * .15, y - .12, G.pos.z + z / L * k + n * .15]; }
      const I = G.ik ??= {}; I.L = tl || I.L; I.R = tr || I.R; const wl = G.presa('l', l, dt), wr = G.presa('r', R, dt); I.vivo = wl + wr > .03 || pi ? 1 : 0; if (I.L && wl > .03 && (tl || wl > .1)) G.raggiungi('l', 'mano', ...I.L, tl ? wl : wl * .5); if (I.R && wr > .03 && (tr || wr > .1)) G.raggiungi('r', 'mano', ...I.R, tr ? wr : wr * .5); if (pi) G.raggiungi(lato, 'piede', p.x - n * r * .9, Math.max(.05, p.y - .03), p.z - c * r * .9, pi);
    }
  }
  attori() { return this.arb && this.arb.G.g.visible ? [...this.g, this.arb.G] : this.g; }
  registra() {
    const L = this.attori(), f = this.reg.length >= HZ * SEC ? this.reg.shift() : {}; f.t = this.t; f.p = (f.p || this.p.clone()).copy(this.p); f.q = (f.q || this.palla.quaternion.clone()).copy(this.palla.quaternion); f.ev = null; f.g ??= new Map(); for (const k of f.g.keys()) if (!L.includes(k)) f.g.delete(k);
    for (const G of L) { const n = G.ossa.length; let a = f.g.get(G); if (!a) f.g.set(G, a = new Float32Array(n * 4 + 9)); for (let i = 0, k = 0; i < n; i++) { const q = G.ossa[i].quaternion; a[k++] = q._x; a[k++] = q._y; a[k++] = q._z; a[k++] = q._w; } const b = G.f.bones.pelvis.position; a.set([b.x, b.y, b.z, G.pos.x, G.pos.y, G.pos.z, G.yaw + G.giro, G.pend[0], G.pend[1]], n * 4); } this.reg.push(f);
  }
  segnaReplay(f) { if (this.reg.length) this.reg[this.reg.length - 1].ev = f; }
  /** Rivede gli ultimi secondi al rallentatore. vista: funzione (palla, k) che sposta la telecamera. */
  *rivedi(da, a, vel, vista) {
    if (this.senzaReplay || this.reg.length < 20) return; const fine = this.t - a, ini = this.t - da, F = this.reg.filter((f) => f.t >= ini && f.t <= fine); if (F.length < 10) return; this.ui.replay(true); this.taglioCam = true; const R = this.replay = { F, t: F[0].t, v: vel, i: 0, vista }; while (this.replay === R && R.t < F[F.length - 1].t) yield; this.replay = null; this.taglioCam = true; this.ui.replay(false); this.reg.length = 0;
  }
  passoReplay(dt) {
    const R = this.replay, F = R.F; R.t += dt * R.v; while (R.i < F.length - 2 && F[R.i + 1].t <= R.t) { R.i++; F[R.i].ev && F[R.i].ev(); } const A = F[R.i], B = F[R.i + 1], k = clamp((R.t - A.t) / Math.max(.001, B.t - A.t), 0, 1); this.p.lerpVectors(A.p, B.p, k); this.palla.quaternion.slerpQuaternions(A.q, B.q, k);
    for (const [G, a] of A.g) { const b = B.g.get(G) || a, n = G.ossa.length; if (!G.g.parent) continue; G.sporco = true; for (let i = 0; i < n; i++) { const q = G.ossa[i].quaternion, j = i * 4, s = a[j] * b[j] + a[j + 1] * b[j + 1] + a[j + 2] * b[j + 2] + a[j + 3] * b[j + 3] < 0 ? -1 : 1; q.set(lerp(a[j], s * b[j], k), lerp(a[j + 1], s * b[j + 1], k), lerp(a[j + 2], s * b[j + 2], k), lerp(a[j + 3], s * b[j + 3], k)).normalize(); } const m = n * 4; G.f.bones.pelvis.position.set(lerp(a[m], b[m], k), lerp(a[m + 1], b[m + 1], k), lerp(a[m + 2], b[m + 2], k)); G.g.position.set(lerp(a[m + 3], b[m + 3], k), lerp(a[m + 4], b[m + 4], k), lerp(a[m + 5], b[m + 5], k)); let d = (b[m + 6] - a[m + 6]) % TAU; if (d > Math.PI) d -= TAU; if (d < -Math.PI) d += TAU; G.g.rotation.set(lerp(a[m + 7], b[m + 7], k), a[m + 6] + d * k, lerp(a[m + 8], b[m + 8], k)); }
  }
  /** Avanza la scena di dt secondi reali. */
  passo(dt) {
    this.dtReale = dt; this.lentoV += ((this.veloce > 1 || this.replay ? 1 : this.lento || 1) - this.lentoV) * Math.min(1, dt * 9); const d = dt * this.veloce * this.lentoV; if (this.replay) { this.passoReplay(d); this.dt = d; this.copione(); } else { const n = Math.max(1, Math.ceil(d / .036)); for (let i = 0; i < n && !this.replay; i++) this.sub(d / n, i === n - 1); }
    const B = this.corpoPalla ??= { a: new this.T.Vector3().copy(this.p), b: this.p, r: this.rp }; this.campo.tick(this.t, d, B); B.a.copy(this.p); this.riprendi(dt, d); this.part.U.t.value = this.t; const f = this.b.tipo === 'volo' || this.b.tipo === 'libera'; this.scia.passo(this.p, this.cam, (this.replay ? this.vp > 11 : f && this.vp > (this.basket ? 99 : 14)), dt); this.vp = this.pp ? this.pp.distanceTo(this.p) / Math.max(.001, d) : 0; (this.pp ??= this.p.clone()).copy(this.p);
  }
  // ---------- telecamera ----------
  riprendi(dt) {
    const o = this.tmp, m = this.tmp2, q = (this.replay ? this.replay.vista : this.prima || this.vista || this.regia).call(this, o, m, this.replay ? (this.replay.t - this.replay.F[0].t) / (this.replay.F[this.replay.F.length - 1].t - this.replay.F[0].t) : 0) || {}; const k = this.taglioCam ? 1 : 1 - Math.exp(-dt * (q.k || 2.6) * Math.min(2, .6 + this.veloce * .4)); this.taglioCam = false; this.occhio.lerp(o, k); this.mira.lerp(m, k); this.fov += ((q.fov || 24) - this.fov) * (k === 1 ? 1 : 1 - Math.exp(-dt * 1.8));
    this.cam.position.copy(this.occhio); this.cam.lookAt(this.mira); const asp = this.cam.aspect, f = asp < 1.5 ? 2 * Math.atan(Math.tan(this.fov * Math.PI / 360) * Math.min(1.7, 1.5 / asp)) * 180 / Math.PI : this.fov; if (Math.abs(f - this.cam.fov) > .01) { this.cam.fov = f; this.cam.updateProjectionMatrix(); }
    const s = this.sole, c = this.replay ? this.p : this.mira, g = this.basket ? 1 : 2; s.target.position.set(Math.round(c.x / g) * g, 0, Math.round(c.z / g) * g); s.position.copy(s.target.position).add(this.dirSole); s.target.updateMatrixWorld();
  }
  misura(w, h) { this.cam.aspect = w / h; this.cam.updateProjectionMatrix(); this.resa.misura(w, h); }
  livelloGrafica(q) { this.resa.livello(q); this.scena.fog = q < 2 ? this.foschia : null; const v = this.R.getSize(new this.T.Vector2()); this.resa.misura(v.x, v.y); }
  /** Zolle che schizzano quando un piede morde il prato. */
  zolle(x, z, vx, vz, n = 10) { if (!this.basket) this.part.getta(n, x, .04, z, { colori: ERBA, lato: .045, vx, vz, su: 2, apre: .9, vita: .9, tipo: 1, raggio: .25 }); }
  /** Ombra morbida dove il piede tocca terra: si stringe e svanisce quando si alza. */
  disegna() {
    const om = this.R.shadowMap; if (this.resa.q < 2) { om.autoUpdate = false; om.needsUpdate = (this.nOm = (this.nOm || 0) + 1) % 2 === 0; } else om.autoUpdate = true;
    const C = this.campo, q2 = this.resa.q; if (C.pioggia) C.pioggia.segui(this.cam, this.mira, performance.now() / 1e3); if (C.erba) { C.erba.segui(this.cam, this.t, q2 > 0); C.erba.m.geometry.instanceCount = q2 > 1 ? 26000 : 13000; } if (C.fasci) C.fasci.visible = q2 < 2 && !(this.buioK > .9);
    const S = this.scena, M = this.mat, e = M.elements, I = this.piedi; this.cam.updateMatrixWorld(); this.fr ??= new this.T.Frustum(); this.sf ??= new this.T.Sphere(); this.fr.setFromProjectionMatrix(M.multiplyMatrices(this.cam.projectionMatrix, this.cam.matrixWorldInverse)); for (const G of this.attori()) { const q = G.g.position; this.sf.center.set(q.x, q.y + 1, q.z); this.sf.radius = 2; const fu = !this.fr.intersectsSphere(this.sf); if (G.fuori && !fu) G.sporco = true; G.fuori = fu; G.f.root.visible = !G.fuori; if (G.sagoma && q2 < 2) { const l = Math.hypot(q.x - this.occhio.x, q.z - this.occhio.z) * Math.tan(this.cam.fov * Math.PI / 360), s = this.basket ? 8.5 : 7.5; lontano(G, G !== this.io && !this.replay && !this.inScena && l > (G.lontano ? s - .8 : s)); } else lontano(G, false); if (G.occhi3d) G.occhi3d.visible = Math.hypot(q.x - this.occhio.x, q.z - this.occhio.z) * Math.tan(this.cam.fov * Math.PI / 360) < 3.2; if (G.sagoma) { if (this.basket && l2(G, this) || q2 > 1) G.sagoma.layers.enable(1); else G.sagoma.layers.disable(1); } } this.matrici(S); S.matrixWorldAutoUpdate = false; let n = 0;
    for (const G of this.attori()) if (!G.fuori) for (const l of ['ball_l', 'ball_r']) { const b = G.f.bones[l]; if (!b || !G.g.visible || n >= 64) continue; const w = b.matrixWorld.elements, f = G.f.bones['foot_' + l[5]].matrixWorld.elements, h = Math.max(0, w[13] - .03), k = Math.max(0, 1 - h / .45); if (k <= .02) continue; const dx = w[12] - f[12], dz = w[14] - f[14], d = Math.hypot(dx, dz) || 1, c = dz / d, s = dx / d, a = k * (.55 + .45 * k), z = k * 1.05; e[0] = c * a; e[1] = 0; e[2] = -s * a; e[4] = 0; e[5] = 1; e[6] = 0; e[8] = s * z; e[9] = 0; e[10] = c * z; e[12] = (w[12] + f[12]) / 2; e[13] = .012; e[14] = (w[14] + f[14]) / 2; e[15] = 1; I.setMatrixAt(n++, M); }
    I.count = n; I.instanceMatrix.needsUpdate = true; this.resa.rendi(S, this.cam, this.inScena && !this.campo.g.visible ? null : this.campo.specchio, !!this.replay); S.matrixWorldAutoUpdate = true;
  }
  /** Aggiorna le posizioni nel mondo solo di ciò che si vede: lo scheletro di chi è fuori campo resta fermo. */
  matrici(S) { const f = new Set(); for (const G of this.attori()) if (G.fuori) f.add(G.g); for (const G of this.g) { if (G.fuori) continue; if (G.sporco || this.replay || this.inScena) { G.sporco = false; G.fresco = false; } else f.add(G.g); } S.updateMatrix(); S.matrixWorld.copy(S.matrix); for (const o of S.children) if (!f.has(o)) o.updateMatrixWorld(); }
  /** Disegna una volta tutto quello che servirà più avanti (riserve, chi allena): così la partita non si ferma a prepararlo. */
  scalda() { const L = [...(this.riserve || [])].filter((G) => !this.g.includes(G)); for (const G of L) { this.scena.add(G.g); G.g.position.copy(this.mira); sagoma(this.T, G, this.divise && G.riserva && this.divise[G.riserva.s]); fondi(this.T, G); G.f.root.visible = true; } const u = this.scia.m; u.visible = true; this.part.getta(3, this.mira.x, 1, this.mira.z, { colori: ['#ffffff'], lato: .01 }); unaPassata(this.scena); for (const G of this.attori()) if (G.sagoma) G.sagoma.layers.enable(0); const tolti = []; this.scena.traverse((m) => { if (m.frustumCulled) { m.frustumCulled = false; tolti.push(m); } }); this.disegna(); for (const m of tolti) m.frustumCulled = true; for (const G of this.attori()) if (G.sagoma && !G.lontano) G.sagoma.layers.disable(0); u.visible = false; for (const G of L) G.g.removeFromParent(); }
  distruggi() { for (const G of this.riserve || []) if (!this.g.includes(G)) G.togli(); this.gen = null; this.arb && this.arb.togli(); this.g.forEach((G) => G.togli()); this.g = []; this.campo.togli(); this.resa.togli(); this.scia.togli(); this.part.togli(); this.sole.shadow.map && this.sole.shadow.map.dispose(); this.riflessi.dispose(); this.piedi.material.alphaMap.dispose(); this.piedi.dispose(); this.scena.traverse((m) => { if (m.isMesh && m.geometry) m.geometry.dispose(); }); }
}

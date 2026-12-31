// ScoutTable Game — la base della partita in 3D: palla, ordini ai giocatori, registrazione per il rallentatore, telecamera e luci.
// © Roberto Di Flumeri
import { palla as materialePalla } from '../avatar/figura.js';
import { AT } from '../avatar/rig.js';
export const clamp = (v, a, b) => (v < a ? a : v > b ? b : v), lerp = (a, b, k) => a + (b - a) * k, sm = (k) => (k = clamp(k, 0, 1)) * k * (3 - 2 * k), dist = (a, b) => Math.hypot(a.x - b.x, a.z - b.z), TAU = Math.PI * 2;
const HZ = 30, SEC = 8;
/** Riflessi dell'impianto (fari, tribune, campo) su pelle, stoffa, scarpe e coppa. */
export function ambiente(T, R, basket) {
  const S = new T.Scene(), m = (c, k) => new T.MeshBasicMaterial({ color: new T.Color(c).multiplyScalar(k), side: T.DoubleSide }), via = [], box = (w, h, d, x, y, z, mat) => { const q = new T.Mesh(new T.BoxGeometry(w, h, d), mat); q.position.set(x, y, z); S.add(q); via.push(q); };
  box(40, 24, 40, 0, 10, 0, m(basket ? '#2a3040' : '#4a6288', 1)); box(38, .2, 38, 0, -1, 0, m(basket ? '#a9753f' : '#3f7a34', .8)); for (const x of [-12, 0, 12]) for (const z of [-9, 9]) box(5, .3, 2.4, x, 17, z, m('#fff6e4', 14)); for (const x of [-18, 18]) box(.3, 3, 16, x, 9, 0, m('#cfe0ff', 3));
  const P = new T.PMREMGenerator(R), t = P.fromScene(S, .03); P.dispose(); via.forEach((q) => { q.geometry.dispose(); q.material.dispose(); }); return t;
}
function sfumo(T) { const c = document.createElement('canvas'); c.width = c.height = 64; const g = c.getContext('2d'), q = g.createRadialGradient(32, 32, 0, 32, 32, 32); q.addColorStop(0, '#fff'); q.addColorStop(.35, '#999'); q.addColorStop(1, '#000'); g.fillStyle = q; g.fillRect(0, 0, 64, 64); return new T.CanvasTexture(c); }

export class Vista {
  /** o: {T, R, campo, rp raggio palla, basket, ui, qualita} */
  constructor(o) {
    Object.assign(this, o); const T = o.T; this.t = 0; this.g = []; this.scena = new T.Scene(); this.scena.background = new T.Color(o.campo.sfondo); this.scena.add(o.campo.g); this.cam = new T.PerspectiveCamera(24, 1, .3, 420);
    const L = o.campo.luci; this.scena.add(new T.HemisphereLight(...L.hemi)); const s = this.sole = new T.DirectionalLight(L.sole[0], L.sole[1]); s.castShadow = true; s.shadow.mapSize.setScalar(o.qualita ? 2048 : 1024); const m = L.ombra; Object.assign(s.shadow.camera, { left: -m, right: m, top: m, bottom: -m, near: 1, far: 110 }); s.shadow.normalBias = o.basket ? .03 : .06; s.shadow.bias = -.0006; this.dirSole = new T.Vector3(...L.sole[2]); this.scena.add(s, s.target);
    const c = new T.DirectionalLight('#cfe0ff', o.basket ? 1 : 1.1); c.position.set(-this.dirSole.x, 14, -this.dirSole.z * 1.4 - 8); this.scena.add(c);
    this.palla = new T.Mesh(new T.SphereGeometry(o.rp, 28, 18), materialePalla(T, o.basket)); this.palla.castShadow = true; this.scena.add(this.palla); this.p = this.palla.position; this.p.set(0, o.rp, 0); this.pv = new T.Vector3(); this.b = { tipo: 'ferma' }; this.prec = new T.Vector3(); this.asse = new T.Vector3(); this.tmp = new T.Vector3(); this.tmp2 = new T.Vector3();
    this.riflessi = ambiente(T, o.R, o.basket);
    const om = this.piedi = new T.InstancedMesh(new T.PlaneGeometry(.44, .44).rotateX(-Math.PI / 2), new T.MeshBasicMaterial({ color: '#000000', alphaMap: sfumo(T), transparent: true, opacity: .62, depthWrite: false, polygonOffset: true, polygonOffsetFactor: -4, polygonOffsetUnits: -4 }), 64); om.frustumCulled = false; om.count = 0; om.renderOrder = 2; this.scena.add(om); this.mat = new T.Matrix4();
    this.gen = null; this.reg = []; this.regT = 0; this.replay = null; this.mira = new T.Vector3(); this.occhio = new T.Vector3(); this.fov = 24; this.veloce = 1; this.lento = 1; this.lentoV = 1; this.stretta = 0; this.strettaV = 0; this.camera = o.camera || 'tv'; this.taglioCam = true; this.vista = null;
  }
  entra(G) { this.g.push(G); this.scena.add(G.g); G.g.traverse((m) => { if (m.isMesh && m.material) { if (m.material.transparent) m.castShadow = false; if (m.material.isMeshStandardMaterial && !m.receiveShadow && m.material.vertexColors) { m.material.envMap = this.riflessi.texture; m.material.envMapIntensity = .42; } } }); return G; }
  /** Indice di un canale della posa ('R': mano destra…), per muoverla fotogramma per fotogramma. */
  canale(k) { return AT[k]; }
  esce(G) { this.g = this.g.filter((x) => x !== G); G.togli(); this.reg.length = 0; }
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
      const G = b.G, s = G.speed, a = s > .6 ? Math.atan2(G.vx, G.vz) : G.yaw, d = .42 + Math.min(.42, s * .07) + Math.max(0, Math.sin(G.fase * TAU * 2)) * Math.min(.34, s * .06), k = Math.min(1, dt * 16), lx = Math.cos(a) * -.08, lz = Math.sin(a) * .08; p.x += (G.pos.x + Math.sin(a) * d + lx - p.x) * k; p.z += (G.pos.z + Math.cos(a) * d + lz - p.z) * k; p.y += (r - p.y) * Math.min(1, dt * 14);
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
  copione() { if (!this.gen) return; try { if (this.gen.next().done) this.gen = null; } catch (e) { console.error('azione saltata', e.stack || e); this.gen = null; this.replay = null; this.ui.replay(false); this.attende = null; this.saltaEvento && this.saltaEvento(); } }

  // ---------- un passo di simulazione ----------
  sub(dt) {
    this.dt = dt; this.t += dt; this.copione(); this.pensa(dt);
    for (const G of this.g) { const o = G.ord || G.meta; if (o && !(G.clip && !G.clip.esci && !G.clip.o.muove)) { this.muove(G, o, dt); } else if (G.clip) { const f = Math.exp(-dt * (G.clip.n === 'slide' ? 1.6 : 6)); G.vx *= f; G.vz *= f; } if (G.gesto && !G.gesto.o.corre) { const f = Math.exp(-dt * 7); G.vx *= f; G.vz *= f; } const q = (o && o.guarda) ?? G.occhi; if (q === false) G.guarda = null; else if (q) G.guardaVerso(q.x, q.z); else G.guardaVerso(this.p.x, this.p.z); if (G.speed > 5.6 && !q) G.guarda = null; }
    const L = this.g; this.contatti(dt);
    const c = this.cam.position; for (const G of L) G.aggiorna(dt, !this.basket && Math.hypot(G.pos.x - c.x, G.pos.z - c.z) > 70); this.muoviPalla(dt);
    this.regT += dt; if (this.regT > 1 / HZ) { this.regT = Math.min(1 / HZ, this.regT - 1 / HZ); this.registra(); }
  }
  // ---------- coordinazione: strade che si evitano, cambi di direzione con il piede piantato, corpi che si toccano senza attraversarsi ----------
  /** Un passo verso il punto dell'ordine: si aggira chi sta in mezzo e, se la direzione cambia di netto, prima si frena sul piede esterno. */
  muove(G, o, dt) {
    const dx = o.x - G.pos.x, dz = o.z - G.pos.z, d = Math.hypot(dx, dz); if (d < .12) { G.devia = 0; G.verso(o.x, o.z, 0, dt, o.acc || 8); return; } if (this.inScena) { G.verso(o.x, o.z, o.v, dt, o.acc || 8); return; }
    let ux = dx / d, uz = dz / d, v = o.v; const lat = this.schiva(G, o, ux, uz, d, v); G.devia += (lat - G.devia) * Math.min(1, dt * 9); if (Math.abs(G.devia) > .02) { const x = ux + uz * G.devia, z = uz - ux * G.devia, l = Math.hypot(x, z); ux = x / l; uz = z / l; }
    const sp = G.speed; if (sp > 2.7 && d > 1.3 && v > 2.4 && !G.gesto && !G.clip && !G.guida && !(G.svolta > this.t)) { let a = Math.atan2(ux, uz) - Math.atan2(G.vx, G.vz); a = Math.atan2(Math.sin(a), Math.cos(a)); if (Math.abs(a) > .95) this.taglia(G, a); }
    if (G.frena > this.t) v = Math.min(v, Math.max(.8, sp * .45)); G.verso(G.pos.x + ux * d, G.pos.z + uz * d, v, dt, G.frena > this.t ? Math.max(o.acc || 8, 13) : o.acc || 8);
  }
  /** Cambio netto di direzione (a > 0: verso la sinistra di chi corre). Gli sport aggiungono quello che succede alla palla. */
  taglia(G, a) { G.svolta = this.t + 1; G.frena = this.t + .15; if (this.svoltaPalla && this.b.G === G && this.svoltaPalla(G, a)) return; const dir = Math.atan2(G.vx, G.vz); if (G.guarda != null && Math.abs(Math.atan2(Math.sin(G.yaw - dir), Math.cos(G.yaw - dir))) > .9) return; G.fai('pianta' + (a > 0 ? '' : '_s'), { corre: 1, v: 1 + Math.min(.25, G.speed * .03) }); }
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
      const vn = (b.vx - a.vx) * nx + (b.vz - a.vz) * nz; if (vn < 0 && !sc) { const k = -vn * .92 / (fa + fb); a.vx -= nx * k * fa; a.vz -= nz * k * fa; b.vx += nx * k * fb; b.vz += nz * k * fb; if (vn < -1.6 && a.s !== b.s) { const u = Math.min(.16, -vn * .035); a.urtoX -= nx * u * fa; a.urtoZ -= nz * u * fa; b.urtoX += nx * u * fb; b.urtoZ += nz * u * fb; } }
    }
  }
  registra() {
    const f = this.reg.length >= HZ * SEC ? this.reg.shift() : {}; f.t = this.t; f.p = (f.p || this.p.clone()).copy(this.p); f.q = (f.q || this.palla.quaternion.clone()).copy(this.palla.quaternion); f.ev = null; f.g ??= new Map(); for (const k of f.g.keys()) if (!this.g.includes(k)) f.g.delete(k);
    for (const G of this.g) { const n = G.ossa.length; let a = f.g.get(G); if (!a) f.g.set(G, a = new Float32Array(n * 4 + 9)); for (let i = 0; i < n; i++) G.ossa[i].quaternion.toArray(a, i * 4); const b = G.f.bones.pelvis.position; a.set([b.x, b.y, b.z, G.pos.x, G.pos.y, G.pos.z, G.yaw + G.giro, G.pend[0], G.pend[1]], n * 4); } this.reg.push(f);
  }
  segnaReplay(f) { if (this.reg.length) this.reg[this.reg.length - 1].ev = f; }
  /** Rivede gli ultimi secondi al rallentatore. vista: funzione (palla, k) che sposta la telecamera. */
  *rivedi(da, a, vel, vista) {
    if (this.senzaReplay || this.reg.length < 20) return; const fine = this.t - a, ini = this.t - da, F = this.reg.filter((f) => f.t >= ini && f.t <= fine); if (F.length < 10) return; this.ui.replay(true); this.taglioCam = true; const R = this.replay = { F, t: F[0].t, v: vel, i: 0, vista }; while (this.replay === R && R.t < F[F.length - 1].t) yield; this.replay = null; this.taglioCam = true; this.ui.replay(false); this.reg.length = 0;
  }
  passoReplay(dt) {
    const R = this.replay, F = R.F; R.t += dt * R.v; while (R.i < F.length - 2 && F[R.i + 1].t <= R.t) { R.i++; F[R.i].ev && F[R.i].ev(); } const A = F[R.i], B = F[R.i + 1], k = clamp((R.t - A.t) / Math.max(.001, B.t - A.t), 0, 1); this.p.lerpVectors(A.p, B.p, k); this.palla.quaternion.slerpQuaternions(A.q, B.q, k);
    for (const [G, a] of A.g) { const b = B.g.get(G) || a, n = G.ossa.length; if (!G.g.parent) continue; for (let i = 0; i < n; i++) { const q = G.ossa[i].quaternion, j = i * 4, s = a[j] * b[j] + a[j + 1] * b[j + 1] + a[j + 2] * b[j + 2] + a[j + 3] * b[j + 3] < 0 ? -1 : 1; q.set(lerp(a[j], s * b[j], k), lerp(a[j + 1], s * b[j + 1], k), lerp(a[j + 2], s * b[j + 2], k), lerp(a[j + 3], s * b[j + 3], k)).normalize(); } const m = n * 4; G.f.bones.pelvis.position.set(lerp(a[m], b[m], k), lerp(a[m + 1], b[m + 1], k), lerp(a[m + 2], b[m + 2], k)); G.g.position.set(lerp(a[m + 3], b[m + 3], k), lerp(a[m + 4], b[m + 4], k), lerp(a[m + 5], b[m + 5], k)); let d = (b[m + 6] - a[m + 6]) % TAU; if (d > Math.PI) d -= TAU; if (d < -Math.PI) d += TAU; G.g.rotation.set(lerp(a[m + 7], b[m + 7], k), a[m + 6] + d * k, lerp(a[m + 8], b[m + 8], k)); }
  }
  /** Avanza la scena di dt secondi reali. */
  passo(dt) {
    this.lentoV += ((this.veloce > 1 || this.replay ? 1 : this.lento || 1) - this.lentoV) * Math.min(1, dt * 9); const d = dt * this.veloce * this.lentoV; if (this.replay) { this.passoReplay(d); this.dt = d; this.copione(); } else { const n = Math.max(1, Math.ceil(d / .036)); for (let i = 0; i < n && !this.replay; i++) this.sub(d / n); }
    this.campo.tick(this.t, d); this.riprendi(dt, d);
  }
  // ---------- telecamera ----------
  riprendi(dt) {
    const o = this.tmp, m = this.tmp2, q = (this.replay ? this.replay.vista : this.vista || this.regia).call(this, o, m, this.replay ? (this.replay.t - this.replay.F[0].t) / (this.replay.F[this.replay.F.length - 1].t - this.replay.F[0].t) : 0) || {}; const k = this.taglioCam ? 1 : 1 - Math.exp(-dt * (q.k || 2.6) * Math.min(2, .6 + this.veloce * .4)); this.taglioCam = false; this.occhio.lerp(o, k); this.mira.lerp(m, k); this.fov += ((q.fov || 24) - this.fov) * (k === 1 ? 1 : 1 - Math.exp(-dt * 1.8));
    this.cam.position.copy(this.occhio); this.cam.lookAt(this.mira); const asp = this.cam.aspect, f = asp < 1.5 ? 2 * Math.atan(Math.tan(this.fov * Math.PI / 360) * Math.min(1.7, 1.5 / asp)) * 180 / Math.PI : this.fov; if (Math.abs(f - this.cam.fov) > .01) { this.cam.fov = f; this.cam.updateProjectionMatrix(); }
    const s = this.sole, c = this.replay ? this.p : this.mira, g = this.basket ? 1 : 2; s.target.position.set(Math.round(c.x / g) * g, 0, Math.round(c.z / g) * g); s.position.copy(s.target.position).add(this.dirSole); s.target.updateMatrixWorld();
  }
  misura(w, h) { this.cam.aspect = w / h; this.cam.updateProjectionMatrix(); }
  /** Ombra morbida dove il piede tocca terra: si stringe e svanisce quando si alza. */
  disegna() {
    const S = this.scena, M = this.mat, e = M.elements, I = this.piedi; S.updateMatrixWorld(); S.matrixWorldAutoUpdate = false; let n = 0;
    for (const G of this.g) for (const l of ['ball_l', 'ball_r']) { const b = G.f.bones[l]; if (!b || !G.g.visible || n >= 64) continue; const w = b.matrixWorld.elements, f = G.f.bones['foot_' + l[5]].matrixWorld.elements, h = Math.max(0, w[13] - .03), k = Math.max(0, 1 - h / .45); if (k <= .02) continue; const dx = w[12] - f[12], dz = w[14] - f[14], d = Math.hypot(dx, dz) || 1, c = dz / d, s = dx / d, a = k * (.55 + .45 * k), z = k * 1.05; e[0] = c * a; e[1] = 0; e[2] = -s * a; e[4] = 0; e[5] = 1; e[6] = 0; e[8] = s * z; e[9] = 0; e[10] = c * z; e[12] = (w[12] + f[12]) / 2; e[13] = .012; e[14] = (w[14] + f[14]) / 2; e[15] = 1; I.setMatrixAt(n++, M); }
    I.count = n; I.instanceMatrix.needsUpdate = true; this.R.render(S, this.cam); S.matrixWorldAutoUpdate = true;
  }
  distruggi() { this.gen = null; this.g.forEach((G) => G.togli()); this.g = []; this.campo.togli(); this.sole.shadow.map && this.sole.shadow.map.dispose(); this.riflessi.dispose(); this.piedi.material.alphaMap.dispose(); this.piedi.dispose(); this.scena.traverse((m) => { if (m.isMesh && m.geometry) m.geometry.dispose(); }); }
}

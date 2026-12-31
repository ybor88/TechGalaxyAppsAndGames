// ScoutTable Game — un giocatore in campo: corsa in motion capture regolata sulla velocità vera, gesti tecnici e pose del busto.
// © Roberto Di Flumeri
import { GLTFLoader } from '../avatar/lib/GLTFLoader.js';
import { creaFigura, pelle } from '../avatar/figura.js';
import { vec, track, bind, sample, AT } from '../avatar/rig.js';
import { GESTI, POSE } from './gesti.js';

const clamp = (v, a, b) => (v < a ? a : v > b ? b : v), sm = (k) => (k = clamp(k, 0, 1)) * k * (3 - 2 * k), TAU = Math.PI * 2, giro = (a) => { a = (a + Math.PI) % TAU; return a < 0 ? a + Math.PI : a - Math.PI; };
let CLIP = null;
export async function caricaMosse() {
  if (CLIP) return CLIP; const L = new GLTFLoader(), base = new URL('./', import.meta.url).href, [a, b] = await Promise.all([L.loadAsync(base + 'anim_a.glb'), L.loadAsync(base + 'anim_b.glb')]), c = {}; for (const x of [...a.animations, ...b.animations]) c[x.name] = x; return (CLIP = c);
}
/** Forme più leggere per le scene affollate: i vertici vicini diventano uno solo. */
const LEGGERE = new WeakMap();
export function alleggerisci(THREE, cella) {
  return (geo) => {
    const k = LEGGERE.get(geo) || {}; if (k[cella]) return k[cella];
    const P = geo.attributes.position, I = geo.index, m = new Map(), a = new Uint32Array(P.count), K = geo.attributes.capo; for (let i = 0; i < P.count; i++) { const x = P.getX(i), y = P.getY(i), z = P.getZ(i), c = y > 1.5 || Math.abs(x) > .62 ? cella * .55 : cella, q = `${Math.round(x / c)},${Math.round(y / c)},${Math.round(z / c)},${c},${K ? K.getX(i) : 0}`; if (!m.has(q)) m.set(q, i); a[i] = m.get(q); }
    const idx = []; for (let i = 0; i < I.count; i += 3) { const x = a[I.getX(i)], y = a[I.getX(i + 1)], z = a[I.getX(i + 2)]; if (x !== y && y !== z && x !== z) idx.push(x, y, z); }
    // si tengono solo i vertici usati
    const uso = new Map(), nuovo = idx.map((i) => { if (!uso.has(i)) uso.set(i, uso.size); return uso.get(i); }), g = new THREE.BufferGeometry(); for (const [n, at] of Object.entries(geo.attributes)) { const s = at.itemSize, o = new at.array.constructor(uso.size * s); if (at.isInterleavedBufferAttribute) { const f = new Float32Array(uso.size * s); for (const [i, j] of uso) for (let c = 0; c < s; c++) f[j * s + c] = at.getComponent(i, c); g.setAttribute(n, new THREE.BufferAttribute(f, s)); continue; } for (const [i, j] of uso) for (let c = 0; c < s; c++) o[j * s + c] = at.array[i * s + c]; g.setAttribute(n, new THREE.BufferAttribute(o, s, at.normalized)); }
    g.setIndex(nuovo); k[cella] = g; LEGGERE.set(geo, k); return g;
  };
}
// velocità naturale e fase di ogni andatura, misurate dai piedi della registrazione
let PASSI = null;
function misura(THREE, fig, mixer) {
  if (PASSI) return PASSI; PASSI = {}; const v = new THREE.Vector3(), N = 40;
  for (const n of ['walk', 'jog', 'sprint']) { const c = CLIP[n], a = mixer.clipAction(c); mixer.stopAllAction(); a.reset().play(); let best = -9, fase = 0; for (let i = 0; i <= N; i++) { a.time = c.duration * (i % N) / N; mixer.update(0); fig.root.updateMatrixWorld(true); const l = fig.bones.foot_l.getWorldPosition(v).z; if (l > best) { best = l; fase = (i % N) / N; } } PASSI[n] = { fase, vel: { walk: 1.3, jog: 3.5, sprint: 6.4 }[n], dur: c.duration }; }
  mixer.stopAllAction(); return PASSI;
}

export class Giocatore {
  static async crea(THREE, info, aspetto, divisa, o) { const fig = await creaFigura(THREE, info, aspetto, divisa, o); return new Giocatore(THREE, fig, info); }
  constructor(THREE, fig, info) {
    this.T = THREE; this.f = fig; this.info = info; this.g = fig.g; this.pos = new THREE.Vector3(); this.vx = 0; this.vz = 0; this.yaw = 0; this.guarda = null; this.H = fig.H; this.fase = Math.random(); this.vel = 0; this.gesto = null; this.posa = null; this.posaK = 0; this.posaV = null; this.mano = 1; this.alt = 0; this.fatica = 0; this.tw = 0; this.seme = Math.random();
    this.mx = new THREE.AnimationMixer(fig.root); this.passi = misura(THREE, fig, this.mx); this.A = {}; for (const n of ['idle', 'walk', 'jog', 'sprint']) { const a = this.mx.clipAction(CLIP[n]); a.play(); a.setEffectiveWeight(n === 'idle' ? 1 : 0); a.time = Math.random() * a.getClip().duration; this.A[n] = a; }
    this.ossa = Object.values(fig.bones); this.raw = this.ossa.map((o) => o.quaternion.clone()); this.rawP = fig.bones.pelvis.position.clone();
    this.cur = vec({}); this.base = vec({ p: [0, -.05, 0], L: [.32, 1.1, .16], R: [-.32, 1.1, .16], l: [.12, .09, .03], r: [-.12, .09, -.03], ly: 8, ry: -8, gl: .4, gr: .4, lk: 0 }); this.v1 = new THREE.Vector3(); this.q1 = new THREE.Quaternion(); this.q2 = new THREE.Quaternion(); this.q3 = new THREE.Quaternion(); this.Y = new THREE.Vector3(0, 1, 0); this.pw = 0; this.spW = 0; this.clip = null; this.ax = this.az = this.pvx = this.pvz = 0; this.pend = [0, 0]; this.passoF = Math.random(); this.pal = 0; this.giro = 0; this.urtoX = this.urtoZ = 0; this.devia = 0; this.frena = this.svolta = 0; this.g.rotation.order = 'YXZ'; this.vento = fig.vento || null;
  }
  get speed() { return Math.hypot(this.vx, this.vz); }
  metti(x, z, yaw) { this.pos.set(x, 0, z); this.vx = this.vz = 0; if (yaw != null) this.yaw = yaw; this.gesto = null; this.clip && this.fermaClip(0); this.posa = null; this.tw = 0; this.pvx = this.pvz = this.ax = this.az = 0; this.pend[0] = this.pend[1] = 0; this.giro = 0; this.urtoX = this.urtoZ = 0; this.devia = 0; this.frena = 0; }
  /** Accelera verso un punto con i limiti di un atleta; vMax in m/s. */
  verso(x, z, vMax, dt, acc = 9) {
    const dx = x - this.pos.x, dz = z - this.pos.z, d = Math.hypot(dx, dz), v = d < .06 ? 0 : Math.min(vMax, Math.sqrt(2 * acc * .55 * d)), tx = d ? dx / d * v : 0, tz = d ? dz / d * v : 0; let ax = tx - this.vx, az = tz - this.vz; const m = Math.hypot(ax, az), lim = acc * dt; if (m > lim) { ax *= lim / m; az *= lim / m; } this.vx += ax; this.vz += az; return d;
  }
  guardaVerso(x, z) { this.guarda = Math.atan2(x - this.pos.x, z - this.pos.z); }
  /** Esegue un gesto; ritorna tra quanto tocca la palla. o: {v: velocità, spinta: spostamento laterale, poi} */
  fai(nome, o = {}) { const G = GESTI[nome], v = o.v || 1, tr = track(G.k, G.dur); const q = this.gesto = { n: nome, G, t: o.da || 0, da: o.da || 0, v, c: bind(tr, this.base, this.base), o, via: G.via / v, fatto: false }; if (G.aria) q.aria = this.arco(G, q); if (this.clip) this.fermaClip(.1); return (G.via - (o.da || 0)) / v; }
  /** Volo vero: quota massima dai fotogrammi o, per le schiacciate, dall'altezza del ferro; `z` è quanto la mano sta davanti al corpo. */
  arco(G, q) {
    const A = G.aria, o = { ...A, h: (q.o.alto || A.h || 0) / this.H, z: .4 * this.H }, rig = this.f.rig; if (A.ferro) { const m = G.mani === 'l' ? 'l' : 'r'; const quota = (t, y) => { this.cur.set(this.base); sample(q.c, t, this.cur); this.cur[AT.p + 1] = y; rig.solve(this.cur, { yaw: 0, pitch: 0 }, 0); return rig.gripPos[m]; }; let g = quota(G.via, 0); o.h = Math.max(.25, (3.05 + .15) / this.H - g.y); o.z = g.z * this.H; o.x = G.mani === 'm' ? 0 : g.x * this.H; }
    return o;
  }
  /** Quota del bacino durante il volo, null quando i piedi sono a terra. */
  quota(q, t) { const A = q.aria; if (t < A.su) return null; if (t < A.ap) { const k = 1 - (t - A.su) / (A.ap - A.su); return A.h * (1 - k * k); } if (A.app && t < A.app) return null; const t0 = A.app || A.ap, h = A.app ? A.hf ?? A.h : A.h, y = h - .5 * (A.app ? 9.4 : 2 * A.h / (A.ap - A.su) ** 2) * (t - t0) ** 2; return y > 0 ? y : null; }
  registra(nome, o = {}) { const c = CLIP[nome]; if (!c) return 0; if (this.clip) this.clip.a.stop(); const a = this.mx.clipAction(c); a.reset(); a.setLoop(o.gira ? this.T.LoopRepeat : this.T.LoopOnce); a.clampWhenFinished = true; a.timeScale = o.v || 1; a.play(); this.clip = { n: nome, a, w: 0, o, dur: c.duration / (o.v || 1), t: 0, via: false }; return this.clip.dur; }
  fermaClip(f = .2) { if (this.clip) { this.clip.esci = f || .001; } }
  impegnato() { return !!this.gesto || (this.clip && !this.clip.esci && !this.clip.o.gira); }
  stile(n) { if (this.posa !== n) { if (n && this.posa) this.posaK *= .3; if (n) { this.posaV = vec(POSE[n].k, this.base); this.posaN = n; } this.posa = n; } }

  aggiorna(dt, semplice) {
    const f = this.f, b = f.bones, A = this.A; this.pos.x += this.vx * dt; this.pos.z += this.vz * dt; const sp = this.speed; this.vel += (sp - this.vel) * Math.min(1, dt * 12);
    // direzione del corpo: le gambe vanno dove si corre, il busto guarda la palla o l'avversario
    const dir = sp > .35 ? Math.atan2(this.vx, this.vz) : this.yaw, vuole = this.guarda ?? dir; let ind = 1, corpo = vuole;
    const guardia = this.posa && POSE[this.posaN].passi && sp < 4.4; if (sp > .5 && this.guarda != null && !guardia) { const d = giro(dir - vuole); if (Math.abs(d) < 1.75) corpo = vuole + d * clamp((sp - .5) / 2.2, 0, 1); else { ind = -1; corpo = vuole + giro(d + Math.PI) * clamp((sp - .5) / 2.2, 0, 1); } }
    // il corpo si inclina quando accelera, frena e curva
    if (dt > 0) { const kx = clamp((this.vx - this.pvx) / dt, -14, 14), kz = clamp((this.vz - this.pvz) / dt, -14, 14), q = Math.min(1, dt * 7); this.ax += (kx - this.ax) * q; this.az += (kz - this.az) * q; this.pvx = this.vx; this.pvz = this.vz; this.urtoX *= 1 - Math.min(1, dt * 6); this.urtoZ *= 1 - Math.min(1, dt * 6); const c = Math.cos(this.yaw), n = Math.sin(this.yaw), av = this.ax * n + this.az * c, la = this.ax * c - this.az * n, w = this.gesto || this.clip ? 0 : clamp(sp / 1.5, 0, 1); this.pend[0] += (clamp(av * .017, -.15, .17) * w + (this.urtoX * n + this.urtoZ * c) - this.pend[0]) * Math.min(1, dt * 9); this.pend[1] += (clamp(-la * .024, -.24, .24) * w - (this.urtoX * c - this.urtoZ * n) - this.pend[1]) * Math.min(1, dt * 9); }
    const gd = giro(corpo - this.yaw), rit = this.gesto ? (this.gesto.G.resta && this.gesto.t > .12 && this.gesto.t < this.gesto.G.dur - .3 ? 0 : 5) : this.clip && /^(slide|getUp|ko)$/.test(this.clip.n) ? 1 : 10; this.yaw += clamp(gd * Math.min(1, dt * rit), -9 * dt, 9 * dt); this.tw += (clamp(giro(vuole - this.yaw), -1.15, 1.15) - this.tw) * Math.min(1, dt * 8);
    // andature mescolate alla velocità, con i passi in fase
    const s = this.vel / this.H, P = this.passi, vw = P.walk.vel, vj = P.jog.vel, vs = P.sprint.vel; let wi = clamp(1 - s / (vw * .55), 0, 1), ww = 0, wj = 0, ws = 0; const k = 1 - wi; if (s < vj) { const q = clamp((s - vw) / (vj - vw), 0, 1); ww = k * (1 - q); wj = k * q; } else { const q = clamp((s - vj) / (vs - vj), 0, 1); wj = k * (1 - q); ws = k * q; }
    const nat = (ww * P.walk.vel + wj * P.jog.vel + ws * P.sprint.vel) / Math.max(.001, k), dur = (ww * P.walk.dur + wj * P.jog.dur + ws * P.sprint.dur) / Math.max(.001, k) || 1; this.fase = (this.fase + ind * dt / dur * clamp(s / Math.max(.3, nat), .55, 1.5) + 1) % 1;
    const cw = this.clip ? this.clip.w : 0; A.idle.setEffectiveWeight(wi * (1 - cw)); for (const [n, w] of [['walk', ww], ['jog', wj], ['sprint', ws]]) { A[n].setEffectiveWeight(w * (1 - cw)); A[n].time = ((this.fase + P[n].fase) % 1) * P[n].dur; A[n].timeScale = 0; }
    if (this.clip) { const c = this.clip, len = c.n === 'slide' && c.t > c.dur * .72 ? .5 : 1; c.a.timeScale = (c.o.v || 1) * len; c.t += dt * len;  if (c.esci) c.w = Math.max(0, c.w - dt / c.esci); else c.w = Math.min(1, c.w + dt / .12); c.a.setEffectiveWeight(c.w); if (!c.o.gira && !c.esci && c.t > c.dur - .16) { c.esci = .22; c.o.poi && c.o.poi(); } if (c.esci && c.w <= 0) { c.a.stop(); this.clip = null; } }
    // il mixer scrive solo ciò che cambia: si riparte dalla registrazione pura, senza le correzioni del fotogramma prima
    const L = this.ossa, Rw = this.raw; for (let i = 0; i < L.length; i++) L[i].quaternion.copy(Rw[i]); b.pelvis.position.copy(this.rawP); this.mx.update(dt); for (let i = 0; i < L.length; i++) Rw[i].copy(L[i].quaternion); this.rawP.copy(b.pelvis.position); this.alt = 0;
    // pose del busto o di guardia; in guardia i piedi scivolano di lato senza incrociarsi
    if (this.posa) this.posaK = Math.min(1, this.posaK + dt * 6); else this.posaK = Math.max(0, this.posaK - dt * 6);
    if (this.posaK > .01 && this.posaV && !(this.gesto && this.gesto.t - this.gesto.da > .12)) {
      const p = POSE[this.posaN], K = sm(this.posaK), C = this.cur; let wc = p.solo && !p.corpo ? 0 : clamp(1 - s / (p.lim || 2.4), 0, 1); C.set(this.posaV);
      if (p.passi) {
        const c = Math.cos(this.yaw), n = Math.sin(this.yaw), lx = this.vx * c - this.vz * n, lz = this.vx * n + this.vz * c; wc = clamp((4.7 - s) / 1.1, 0, 1) * (lz > 2 ? clamp((3.6 - lz) / 1.4, 0, 1) : 1);
        const f = 1.7 + s * .5; this.passoF = (this.passoF + (s > .15 ? f : 0) * dt) % 1; const L = s > .15 ? .6 * s / f : 0, ux = sp > .05 ? lx / sp : 0, uz = sp > .05 ? lz / sp : 0;
        for (const [k, o, b0] of [[AT.l, 0, AT.lp], [AT.r, .5, AT.rp]]) { const h = (this.passoF + o) % 1; let u, y = 0; if (h < .6) u = .5 - h / .6; else { const q = (h - .6) / .4; u = -.5 + sm(q); y = Math.sin(q * Math.PI) * .075; } C[k] += ux * L * u; C[k + 2] += uz * L * u; C[k + 1] += L > .02 ? y : 0; if (L > .02) C[b0] = y * 190; }
        C[AT.p + 1] -= Math.min(.05, s * .015) - Math.abs(Math.sin(this.passoF * TAU)) * .015 * Math.min(1, s); C[AT.s + 2] -= ux * Math.min(8, s * 3);
      }
      if (wc > 0) C[AT.p + 1] += Math.sin(performance.now() * .004 + this.seme * 9) * .012; if (this.pal && p.mano) C[AT[p.mano] + 1] += this.pal;
      if (wc > .02 || p.solo) { f.rig.solve(C, { yaw: 0, pitch: 0 }, 0); if (p.mano) f.rig.sopra(p.mano === 'L' ? 'l' : 'r'); else f.rig.accosta(); if (wc > .02) f.rig.apply(K * wc * .96, C); if (p.solo) f.rig.apply(K * .96, C, p.solo); }
    }
    // busto girato verso chi si guarda
    const tw = this.tw * (this.gesto ? 0 : 1); this.g.position.copy(this.pos); this.g.rotation.set(this.pend[0], this.yaw + this.giro, this.pend[1]);
    if (Math.abs(tw) > .06 && !semplice) { f.root.updateWorldMatrix(true, false); for (const [n, q] of [['spine_01', .2], ['spine_02', .22], ['spine_03', .22], ['neck_01', .16], ['Head', .2]]) { const o = b[n]; o.parent.updateWorldMatrix(true, false); o.parent.getWorldQuaternion(this.q1); this.q2.setFromAxisAngle(this.Y, tw * q); this.q3.copy(this.q1).invert().multiply(this.q2).multiply(this.q1); o.quaternion.premultiply(this.q3); o.updateMatrixWorld(true); } }
    if (this.vento) { const c = Math.cos(this.yaw), n = Math.sin(this.yaw), q = Math.min(1, dt * 5), v = this.vento, k = this.alt > .1 ? .05 : 0; v.x += ((-(this.vx * c - this.vz * n) * .007 - this.pend[1] * .06) - v.x) * q; v.z += (-(this.vx * n + this.vz * c) * .0075 - v.z) * q; v.y += (k - v.y) * q; v.w = this.fase; }
    // gesto tecnico: tutto il corpo
    const G = this.gesto; if (G) {
      G.t += dt * G.v; const t = Math.min(G.t, G.G.dur); this.cur.set(this.base); sample(G.c, t, this.cur); const w = sm((G.t - G.da) / .09) * (G.G.resta ? 1 : sm((G.G.dur - t) / .2)); const am = G.o.spinta != null ? G.o.spinta / 1.72 : 1; if (G.o.spinta != null) { const q = this.cur[AT.p] * (am - 1); this.cur[AT.p] += q; if (G.G.terra && t > G.G.terra) { this.cur[AT.l] += q * (1 - this.cur[AT.fl]); this.cur[AT.r] += q * (1 - this.cur[AT.fr]); } } if (G.o.salto != null && this.cur[AT.p + 1] > 0) { const d = this.cur[AT.p + 1] * (1 - G.o.salto); this.cur[AT.p + 1] -= d; this.cur[AT.l + 1] = Math.max(.09, this.cur[AT.l + 1] - d); this.cur[AT.r + 1] = Math.max(.09, this.cur[AT.r + 1] - d); }
      if (G.aria) { const y = this.quota(G, G.t); if (y != null) { this.cur[AT.p + 1] = y; } else if (G.aria.app && G.t >= G.aria.ap && G.t < G.aria.app) { const m = G.G.mani === 'l' ? 'l' : 'r'; let yp = G.aria.yp ?? G.aria.h; for (let i = 0; i < 2; i++) { this.cur[AT.p + 1] = yp; f.rig.solve(this.cur, { yaw: 0, pitch: 0 }, 0); yp += ((3.05 + (G.t < G.G.via + .07 ? .15 - (G.t - G.G.via) * 1.6 : .03)) / this.H - f.rig.gripPos[m].y); } G.aria.yp = G.aria.hf = yp; this.cur[AT.p + 1] = yp; } }
      f.rig.solve(this.cur, { yaw: 0, pitch: 0 }, 0); f.rig.accosta(); f.rig.apply(w, this.cur); this.alt = Math.max(0, this.cur[AT.p + 1]) * this.H;
      if (!G.fatto && G.t >= G.G.via) { G.fatto = true; G.o.via && G.o.via(); }
      if (G.t >= G.G.dur) { if (G.G.resta) { const x = this.cur[AT.p] * this.H, z = G.G.avanti ? this.cur[AT.p + 2] * this.H : 0; this.pos.x += Math.cos(this.yaw) * x + Math.sin(this.yaw) * z; this.pos.z += Math.cos(this.yaw) * z - Math.sin(this.yaw) * x; this.g.position.copy(this.pos); } this.gesto = null; if (G.G.resta && !G.G.inPiedi) { this.registra('getUp', { v: 1.5 }); this.clip.w = 1; } G.o.poi && G.o.poi(); }
    }
  }
  /** Posizione nel mondo di una mano ('l' o 'r') o del punto tra le due ('m'). */
  manoDi(l, out) { const b = this.f.bones; this.g.updateMatrixWorld(true); if (l === 'm') { b.middle_01_l ? b.middle_01_l.getWorldPosition(out) : b.hand_l.getWorldPosition(out); (b.middle_01_r || b.hand_r).getWorldPosition(this.v1); return out.add(this.v1).multiplyScalar(.5); } return (b['middle_01_' + l] || b['hand_' + l]).getWorldPosition(out); }
  piede(out, l = 'r') { this.g.updateMatrixWorld(true); return this.f.bones['ball_' + l].getWorldPosition(out); }
  togli() { this.g.parent && this.g.parent.remove(this.g); this.mx.stopAllAction(); this.mx.uncacheRoot(this.f.root); this.f.libera.forEach((x) => x.dispose()); this.f.skel.dispose && this.f.skel.dispose(); }
}
export { pelle };

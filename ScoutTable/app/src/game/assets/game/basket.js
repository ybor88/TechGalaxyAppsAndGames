// ScoutTable Game — la partita di basket in 3D: attacco e difesa a uomo, palleggio, tiri, entrate, schiacciate, stoppate, rimbalzi, contropiede e liberi.
// © Roberto Di Flumeri
import { Vista, clamp, lerp, sm, dist } from './vista.js';
import { BASKET } from './campo.js';
import { GESTI } from './gesti.js';
import { congeda } from './pause.js';
const { L, W, CX, CH } = BASKET, LX = L / 2, LZ = W / 2;
// posizioni d'attacco (angolo, distanza dal canestro) per i cinque ruoli
const GIOCHI = [[[.05, 8.5], [-.85, 7.5], [.85, 7.5], [-1.42, 6.9], [.62, 4.3]], [[-.25, 8.4], [.75, 7.6], [1.43, 6.9], [-.95, 6.2], [-.45, 3.6]], [[.3, 8.5], [-.7, 7.6], [-1.43, 6.9], [1.35, 6.9], [.1, 5]], [[0, 8.6], [1.43, 7], [-1.43, 7], [.7, 5.2], [-.7, 4]]];
// tutti larghi: l'area resta libera per chi gioca spalle a canestro o uno contro uno
const LARGO = [[.05, 8.6], [-.8, 7.7], [.8, 7.7], [-1.44, 7.1], [1.44, 7.1]];

export class PartitaBasket extends Vista {
  constructor(o) { super(o); this.poss = 0; this.q = 1; this.gioco = GIOCHI[0]; this.r = Math.random; this.posti = [0, 1, 2, 3, 4]; this.tagli = 0; }
  dir(s) { return (s === 0 ? 1 : -1) * (this.q >= 3 ? -1 : 1); }
  polare(d, a, r) { return { x: clamp(CX - Math.cos(a) * r, -LX, LX - .5) * d, z: clamp(Math.sin(a) * r, -LZ + .4, LZ - .4) * d }; }
  suona(n, v = 1) { this.ui.suona(n, v); }
  rimbalza() { const b = this.b; this.suona('palleggio', b.tipo === 'palleggio' ? .5 : .35); }
  limiti() { const p = this.p, v = this.pv; if (Math.abs(p.x) > LX + 4) { p.x = Math.sign(p.x) * (LX + 4); v.x *= -.4; } if (Math.abs(p.z) > LZ + 2.6) { p.z = Math.sign(p.z) * (LZ + 2.6); v.z *= -.4; } }
  nome(G) { this.ui.porta(G ? { s: G.s, nome: G.info.nome, num: G.numero } : null); }
  chiude(s) { return this.di(s).sort((a, b) => a.posto - b.posto); }

  // ---------- pensiero: attacco che si muove senza palla, difesa a uomo con aiuti ----------
  /** Sceglie un movimento senza palla: scambio di posizioni, taglio a canestro, blocco lontano dalla palla. */
  muovi(s, d, port) {
    const L = this.di(s).filter((G) => G.posto > 0 && G !== port && !G.ord && !(G.tappe && G.tappe.length)); if (L.length < 2) return; const a = L[this.r() * L.length | 0], b = L.filter((x) => x !== a)[this.r() * (L.length - 1) | 0], q = this.r(), swap = () => { [this.posti[a.posto], this.posti[b.posto]] = [this.posti[b.posto], this.posti[a.posto]]; };
    if (q < .38) { const z = Math.sign(a.pos.z || 1); a.tappe = [{ x: (CX - .9) * d, z: z * .7, v: 6.2 }, { x: (CX - .4) * d, z: -z * 3.2, v: 5 }]; swap(); } // taglio e uscita sull'altro lato
    else if (q < .7) { const D = this.di(1 - s).find((x) => x.posto === b.posto); if (D) a.tappe = [{ x: D.pos.x, z: D.pos.z + (D.pos.z > 0 ? -.7 : .7), v: 5, resta: .9 }]; b.tappe = [{ x: lerp(b.pos.x, CX * d, .35), z: b.pos.z * .55, v: 3 }, { x: b.pos.x - d * .6, z: b.pos.z * 1.05, v: 6.2 }]; } // blocco: il compagno esce per ricevere
    else swap();
  }
  pensa(dt) {
    this.manoGiusta(); const s = this.poss, d = this.dir(s), hx = CX * d, port = this.portatore, t = this.t; if (t > this.tagli && !this.fermi) { this.tagli = t + 1.5 + this.r() * 1.3; this.muovi(s, d, port); }
    // aiuto: se il portatore ha superato il suo uomo e punta il ferro, il compagno più vicino al canestro chiude la strada
    let aiuto = null; if (port && port.s === s && !this.fermi) { const lp = Math.hypot(hx - port.pos.x, port.pos.z), M = this.di(1 - s).find((x) => x.posto === port.posto); if (lp < 6.2 && lp > 1.6 && M && Math.hypot(hx - M.pos.x, M.pos.z) > lp - .1) aiuto = this.di(1 - s).filter((x) => x !== M && !x.ord && !x.gesto).sort((a, b) => Math.hypot(hx - a.pos.x, a.pos.z) - Math.hypot(hx - b.pos.x, b.pos.z))[0]; }
    for (const G of this.g) {
      this.guardia(G); if (G.ord || G.guida) { G.meta = null; continue; } if (G.sviato > t) { G.meta = null; G.occhi = null; G.vx *= .93; G.vz *= .93; continue; } const m = G.m0 ??= {}; let v;
      if (G.s === s) {
        const Q = G.tappe && G.tappe[0]; if (Q) { const D = Math.hypot(Q.x - G.pos.x, Q.z - G.pos.z); if (D < .7) { Q.t = (Q.t || 0) + dt; if (Q.t > (Q.resta || 0)) { G.tappe.shift(); G.blocca = false; } else if (Q.resta) G.blocca = true; } m.x = Q.x; m.z = Q.z; m.guarda = G.blocca ? port && port.pos : null; G.sp = null; G.occhi = null; m.v = D < .5 ? 0 : Q.v; m.acc = 11; G.meta = m; continue; }
        const k = this.gioco[this.posti[G.posto]] || this.gioco[0], q = this.polare(d, k[0] + Math.sin(t * .5 + G.seme * 30) * .05, k[1] + Math.sin(t * .7 + G.seme * 50) * .3); m.x = q.x; m.z = q.z; const D = Math.hypot(m.x - G.pos.x, m.z - G.pos.z); v = D > 6 ? 6.4 : D > 1.5 ? 4.6 : 1.8; m.guarda = null; G.sp = q; if (D < .5) { G.meta = null; G.vx *= .85; G.vz *= .85; continue; }
      } else {
        const A = this.di(s).find((x) => x.posto === G.posto) || this.di(s)[0]; if (!A) continue; const palla = A === port, V0 = G.visto ??= { x: A.pos.x, z: A.pos.z, A }; if (V0.A !== A || Math.hypot(V0.x - A.pos.x, V0.z - A.pos.z) > 3) { V0.x = A.pos.x; V0.z = A.pos.z; V0.A = A; } { const k = Math.min(1, dt * (palla ? 9 : 6)); V0.x += (A.pos.x + A.vx * .2 - V0.x) * k; V0.z += (A.pos.z + A.vz * .2 - V0.z) * k; } let bx = V0.x, bz = V0.z;
        if (G.contatto === A && A.inPost) { const l = Math.hypot(hx - A.pos.x, A.pos.z) || 1; m.x = A.pos.x + (hx - A.pos.x) / l * .62; m.z = A.pos.z - A.pos.z / l * .62; m.guarda = A.pos; G.occhi = A.pos; m.v = 3.4; m.acc = 12; G.meta = m; continue; }
        if (G === aiuto) { const lp = Math.hypot(hx - port.pos.x, port.pos.z) || 1, k = Math.min(1.9, lp * .45); m.x = hx - (hx - port.pos.x) / lp * k; m.z = port.pos.z / lp * k; m.guarda = port.pos; }
        else {
          if (bx * d < 1.5) { bx = 1.5 * d; bz = lerp(bz, 0, .3); } const l = Math.hypot(hx - bx, bz) || 1, lon = dist(A.pos, this.p), corre = palla && A.speed > 3.6, gap = palla ? Math.min(l * .5, this.b.tipo === 'mano' ? 1 : corre ? .95 : 1.3) : Math.min(l * .5, lon < 6 ? 1.3 : 2.1); m.x = bx + (hx - bx) / l * gap; m.z = bz - bz / l * gap;
          if (!palla) { const q = lon < 6 ? .14 : .26; m.x = lerp(m.x, lerp(this.p.x, hx, lon < 6 ? 0 : .55), q); m.z = lerp(m.z, this.p.z * (lon < 6 ? 1 : .4), q); } if (corre) { const q = (G.pos.x - A.pos.x) * -bz / l - (G.pos.z - A.pos.z) * (hx - bx) / l, f = Math.sign(q || 1) * .42; m.x += -bz / l * f; m.z += -(hx - bx) / l * f; } m.guarda = palla ? A.pos : { x: lerp(A.pos.x, this.p.x, .55), z: lerp(A.pos.z, this.p.z, .55) };
        }
        const D = Math.hypot(m.x - G.pos.x, m.z - G.pos.z); v = D > 4 ? 6.6 : D > 1.6 ? 5 : D > .7 ? 3.6 : 2.2; if (D < .22) { G.meta = null; G.occhi = m.guarda; G.vx *= .8; G.vz *= .8; continue; }
      }
      G.occhi = null; m.v = v; m.acc = 11; G.meta = m;
    }
  }
  guardia(G) {
    if (G.fissa) return; const b = this.b; if (G.inPost) { G.stile(b.G === G && b.tipo === 'palleggio' ? (b.m2 === 'l' ? 'spalleS' : 'spalle') : 'spalleT'); return; } if (G.contatto && G.contatto.inPost) { G.stile('reggePost'); return; } if (b.G === G) { G.stile(b.tipo === 'palleggio' ? (b.m2 === 'l' ? 'palmoS' : 'palmo') : G.speed < 1.4 && !G.gesto ? 'triplice' : 'tiene'); return; } const vic = Math.abs(G.pos.x - CX * this.dir(this.poss)) < 12.5;
    if (G.taglia) { G.stile('taglia'); return; } if (G.s === this.poss) { G.stile(G.blocca ? 'blocco' : vic && G.speed < 1.6 && !this.fermi ? 'pronto' : null); return; } const l = dist(G.pos, this.p); G.sotto = l < (G.sotto ? 4.6 : 3.7); G.stile(vic ? (G.sotto ? 'difende' : 'marca') : null);
  }
  /** Decide da sola quando cambiare mano: per proteggere la palla o perché si gira dall'altra parte. */
  manoGiusta() {
    const b = this.b, G = b.G; if (b.tipo !== 'palleggio' || b.m2 !== b.m || b.cambia || G.gesto || G.inPost || this.t - (b.tm || 0) < .75) return; const D = this.difensori(G.s, G.pos, 2)[0]; if (!D) return; const c = Math.cos(G.yaw), n = Math.sin(G.yaw), dx = D.pos.x - G.pos.x, dz = D.pos.z - G.pos.z, lat = dx * c - dz * n, av = dx * n + dz * c, lato = b.m === 'l' ? 1 : -1;
    if (lat * lato > .3) { b.lm = (b.lm || 0) + this.dt; if (b.lm > .16) { b.lm = 0; this.cambiaMano(av > .5 && G.speed < 5 ? (this.r() < .5 ? 'dietro' : 'sottoGamba') : 'incrocio'); } } else b.lm = 0;
  }
  cambiaMano(modo) { const b = this.b; b.cambia = b.m === 'l' ? 'r' : 'l'; b.modo = modo; b.ritmo = Math.max(b.ritmo || 0, .35); }
  /** Chi palleggia e cambia direzione: la palla passa subito dall'altra mano, poi si riparte. */
  svoltaPalla(G, a) { const b = this.b; if (b.tipo !== 'palleggio') return false; const vuole = a > 0 ? 'l' : 'r'; if (b.m2 === b.m && b.m !== vuole && !b.cambia) { const D = this.difensori(G.s, G.pos, 1.7)[0]; this.cambiaMano(D && this.r() < .55 ? (this.r() < .5 ? 'dietro' : 'sottoGamba') : 'incrocio'); if (b.f % 1 > .25 && b.f % 1 < .5) b.f += .12; G.frena = this.t + .26; } else G.frena = this.t + .12; return true; }
  prendi(G, m = 'mano') { this.poss = G.s; if (m === 'mano') this.inMano(G); else this.palleggia(G); this.nome(G); }

  // ---------- tecnica ----------
  *passa(a, b, pt, o = {}) {
    if (this.b.G !== a || this.b.tipo !== 'mano') { this.inMano(a); } const q = pt || b.pos; a.occhi = null; this.ordine(a, a.pos.x, a.pos.z, 0, q); this.ordine(b, q.x, q.z, 5.5, this.p, 12); yield* this.asp(.13); let D = dist(a.pos, q); const alto = D > 7.5 || o.alto, l = a.fai(alto ? 'passaAlto' : 'passaPetto'); yield* this.asp(l); const T = clamp(D / 11.5, .2, 1.1), R = pt ? pt : { x: b.pos.x + b.vx * T * .5, z: b.pos.z + b.vz * T * .5 }, av = Math.atan2(this.p.x - R.x, this.p.z - R.z); this.ordine(b, R.x, R.z, 5.5, this.p, 12); this.suona('passaggio', .4);
    const X = R.x + Math.sin(av) * .35, Z = R.z + Math.cos(av) * .35;
    if (!alto && D > 2.5 && D < 6.5 && this.r() < .3) { const k = .62, gx = lerp(this.p.x, X, k), gz = lerp(this.p.z, Z, k); this.volo(gx, this.rp, gz, T * k * 1.1, .02, { poi: () => { this.rimbalza(); this.volo(X, 1.15 * b.H, Z, T * (1 - k) * 1.25, .06); } }); } // schiacciata a terra
    else this.volo(X, 1.32 * b.H, Z, T, alto ? .25 + D * .035 : .08);
    a.ord = null; if (a.posto < 4 && !o.fermo && this.r() < .4) { const d = this.dir(a.s), z = Math.sign(a.pos.z || 1); a.tappe = [{ x: (CX - 1.1) * d, z: z * .8, v: 6.4 }, { x: (CX - .6) * d, z: z * (this.r() < .5 ? 5.6 : -4.6), v: 5.2 }]; } // dai e vai
    yield* this.finche(() => this.b.tipo !== 'volo', 1.6); if (!b.gesto) { b.occhi = null; } yield* this.finche(() => { const q = dist(b.pos, this.p); if (q < .75 && this.p.y < 2.2) return true; this.ordine(b, this.p.x + this.pv.x * .1, this.p.z + this.pv.z * .1, 6.5, this.p, 14); return false; }, 1.2); this.suona('presa', .3); this.prendi(b);
  }
  *porta2(G, x, z, v = 5.2, max = 5, vic = .7) { if (this.b.G !== G || this.b.tipo !== 'palleggio') this.palleggia(G); this.ordine(G, x, z, v, false, 9); yield* this.finche(() => Math.hypot(G.pos.x - x, G.pos.z - z) < vic, max); }
  difensori(s, p, r) { return this.di(1 - s).filter((G) => !G.gesto && dist(G.pos, p) < r).sort((a, b) => dist(a.pos, p) - dist(b.pos, p)); }
  /** Punta l'avversario e lo salta: incrocio, doppio incrocio, esitazione o giro. */
  *supera(g, D, x, z) {
    const l = Math.hypot(x - g.pos.x, z - g.pos.z) || 1, ux = (x - g.pos.x) / l, uz = (z - g.pos.z) / l, lx = uz, lz = -ux, b = this.b, q = this.r(), F = { x: CX * this.dir(g.s), z: 0 }; let lato = this.r() < .5 ? 1 : -1; if (Math.abs(g.pos.z + lz * lato * 1.4) > LZ - .8) lato = -lato;
    const P = (a, c) => ({ x: g.pos.x + ux * a + lx * c * lato, z: g.pos.z + uz * a + lz * c * lato }), va = (p, v, acc = 13) => this.ordine(g, p.x, p.z, v, F, acc), ma = lato > 0 ? 'l' : 'r', altra = ma === 'l' ? 'r' : 'l', cede = (seg = lato) => { if (D.gesto || dist(D.pos, g.pos) > 3) return; const yaw = D.yaw, s2 = Math.cos(yaw) * lx * -seg - Math.sin(yaw) * lz * -seg; D.sviato = this.t + .62; D.ord = null; D.fai('sbilancia' + (s2 > 0 ? '' : '_s'), { corre: 1 }); D.vx = lx * -seg * 1.6; D.vz = lz * -seg * 1.6; };
    b.ritmo = .55; if (b.m !== altra) { b.cambia = altra; b.modo = 'incrocio'; } va(P(.5, -.25), 1.8); yield* this.asp(.42);
    if (q < .3) { va(P(.35, -.8), 4); yield* this.asp(.24); b.cambia = ma; b.modo = this.r() < .6 ? 'incrocio' : 'dietro'; cede(); yield* this.asp(.14); } // incrocio
    else if (q < .52) { va(P(.2, -.6), 3.6); b.ritmo = 1; b.cambia = ma; b.modo = 'sottoGamba'; yield* this.asp(.42); lato = -lato; va(P(.2, -.6), 3.6); b.cambia = altra; b.modo = 'incrocio'; yield* this.asp(.34); cede(lato); } // doppio incrocio
    else if (q < .74) { va(P(.1, 0), .4, 16); g.fai(altra === 'r' ? 'esita' : 'esita_s', { corre: 1 }); yield* this.asp(.32); cede(); } // esitazione
    else { b.cambia = ma; const t0 = this.t, dur = .52, seg = -lato; va(P(1.1, .9), 4.4, 16); D.sviato = this.t + .8; while (this.t - t0 < dur) { g.giro = seg * 6.2832 * sm((this.t - t0) / dur); yield; } g.giro = 0; } // giro sul perno
    b.ritmo = .2; this.ordine(g, g.pos.x + ux * 1.7 + lx * lato * 1.05, g.pos.z + uz * 1.7 + lz * lato * 1.05, 6.6, false, 15); yield* this.asp(.4); b.ritmo = 0;
  }
  /** Va verso il punto in palleggio; se c'è un difensore davanti lo punta. */
  *attacca(g, x, z, v, max = 3.4, vic = .5) { if (this.b.G !== g || this.b.tipo !== 'palleggio') this.palleggia(g); const M = this.di(1 - g.s).find((G) => G.posto === g.posto), D = M && dist(M.pos, g.pos) < 2.6 ? M : this.difensori(g.s, g.pos, 2.4)[0]; if (D && !D.ord && Math.hypot(x - g.pos.x, z - g.pos.z) > 2) yield* this.supera(g, D, x, z); yield* this.porta2(g, x, z, v, max, vic); }

  /** Sposta un giocatore di peso, in sincronia con un gesto in volo. o: {zig: passo di lato, fatti: [[istante, azione], …]} */
  *slitta(G, x, z, t, o = {}) {
    const a = G.pos.x, b = G.pos.z, L = Math.hypot(x - a, z - b) || 1, nx = (z - b) / L, nz = -(x - a) / L, v0 = clamp(G.speed * t / L, .6, 1.35); let k = 0; const F = (o.fatti || []).slice(); G.guida = true; G.ord = null; G.meta = null; G.vx = G.vz = 0;
    while (k < t) { while (F.length && k >= F[0][0]) F.shift()[1](); const q = k / t, e = q + (v0 - 1) * q * (1 - q) * .8, w = o.zig ? o.zig * Math.sin(q * 6.2832) * (1 - q * .5) : 0; G.pos.x = lerp(a, x, e) + nx * w; G.pos.z = lerp(b, z, e) + nz * w; yield; k += this.dt; } G.pos.x = x; G.pos.z = z;
  }

  /** Passo indietro (o di lato): due palleggi forti verso il ferro, piede piantato, salto all'indietro fino a F. Chi difende scivola via. */
  *passoIndietro(g, F, d) {
    const hx = CX * d, l = Math.hypot(hx - F.x, F.z) || 1, ux = (hx - F.x) / l, uz = -F.z / l, fianco = this.r() < .35 ? (this.r() < .5 ? 1 : -1) : 0, lun = fianco ? 1.25 : 1.4, bx = F.x + (fianco ? uz * fianco * lun + ux * .25 : ux * lun), bz = F.z + (fianco ? -ux * fianco * lun + uz * .25 : uz * lun); if (Math.abs(bz) > LZ - .5) return false;
    if (this.b.G !== g || this.b.tipo !== 'palleggio') this.palleggia(g); const D = this.di(1 - g.s).find((x) => x.posto === g.posto); this.b.ritmo = .5; yield* this.porta2(g, bx, bz, 5.4, 3, .4); const vx = g.vx, vz = g.vz; if (D) D.contatto = null;
    g.occhi = { x: hx, z: 0 }; this.inMano(g); this.suona('palleggio', .4); g.fai('passoIndietro', { corre: 1 }); if (D && !D.gesto && dist(D.pos, g.pos) < 2.4) { D.ord = null; D.sviato = this.t + .75; D.vx = vx * .55 + ux * 1.1; D.vz = vz * .55 + uz * 1.1; D.fai('sbilancia' + (this.r() < .5 ? '' : '_s'), { corre: 1, v: .95 }); }
    this.stretta = .7; yield* this.asp(.13); yield* this.slitta(g, F.x, F.z, clamp(Math.hypot(F.x - g.pos.x, F.z - g.pos.z) / 5, .37, .9)); g.guida = false; this.ordine(g, F.x, F.z, 0, { x: hx, z: 0 }); yield* this.asp(.05); this.stretta = 0; return true;
  }
  /** Spalle a canestro: riceve, si appoggia al difensore e guadagna terreno; poi perno verso il lato libero. Finisce rivolto al ferro. */
  *post(e, g, d) {
    const hx = CX * d, D = this.di(1 - g.s).find((x) => x.posto === g.posto) || this.difensori(g.s, g.pos, 3)[0]; if (!D) return false; const L = () => Math.hypot(hx - g.pos.x, g.pos.z) || 1, via = () => ({ x: g.pos.x * 2 - hx, z: g.pos.z * 2 }), fine = e.modo === 'tiro' ? clamp(e.dist, 2.7, 5) : e.modo === 'gancio' ? 2.5 : 2.3;
    D.ord = null; D.sviato = 0; D.gesto || (g.contatto = D, D.contatto = g); g.contatto = D; D.contatto = g; g.inPost = true; g.occhi = null; this.ordine(g, g.pos.x, g.pos.z, 0, via(), 12); this.ui.dice('manovra', e); yield* this.asp(.42); this.palleggia(g, g.pos.z * d > 0 ? 'l' : 'r'); this.b.ritmo = -.1; this.stretta = .55;
    for (let k = 0; k < 4 && (k < 2 || L() > fine + .25); k++) { const l = L(), p = Math.min(.55, Math.max(.12, l - fine)), x = g.pos.x + (hx - g.pos.x) / l * p, z = g.pos.z - g.pos.z / l * p; this.ordine(g, x, z, 1.9, via(), 10); yield* this.asp(.2); const n = Math.hypot(D.pos.x - g.pos.x, D.pos.z - g.pos.z) || 1, ax = (D.pos.x - g.pos.x) / n, az = (D.pos.z - g.pos.z) / n; D.urtoX += ax * .14; D.urtoZ += az * .14; g.urtoX -= ax * .06; g.urtoZ -= az * .06; if (!D.gesto && this.r() < .6) D.fai('urtato', { corre: 1 }); yield* this.asp(.3 + this.r() * .12); }
    // finta di spalla da un lato, perno dall'altro
    const l = L(), ux = (hx - g.pos.x) / l, uz = -g.pos.z / l, lato = this.b.m2 === 'l' ? 1 : -1; this.inMano(g); this.b.k = .3; g.urtoX += uz * -lato * .1; g.urtoZ += -ux * -lato * .1; yield* this.asp(.2); g.inPost = false; g.contatto = D.contatto = null; g.stile('tiene'); if (!D.gesto) { D.sviato = this.t + .5; D.vx = uz * -lato * 1.5; D.vz = -ux * -lato * 1.5; D.fai('sbilancia' + (lato > 0 ? '_s' : ''), { corre: 1, v: 1.1 }); }
    const T = .4, bersaglio = { x: hx, z: 0 }, entra = e.modo !== 'tiro' && e.modo !== 'gancio', av = entra ? .35 : e.modo === 'gancio' ? .1 : -.35, la = entra ? .75 : .45, x = g.pos.x + ux * av + uz * lato * la, z = g.pos.z + uz * av - ux * lato * la, y0 = g.yaw; g.fai('perno' + (lato > 0 ? '' : '_s'), { corre: 1, v: 1.1 }); g.occhi = bersaglio; g.guida = true; const px = g.pos.x, pz = g.pos.z; g.ord = null; g.meta = null; g.vx = g.vz = 0;
    for (let t = 0; t < T; t += this.dt) { const k = sm(t / T), yf = Math.atan2(hx - g.pos.x, -g.pos.z); let q = yf - y0; q = Math.atan2(Math.sin(q), Math.cos(q)); if (q * lato < 0) q += lato * 6.2832; g.pos.x = lerp(px, x, k); g.pos.z = lerp(pz, z, k); g.yaw = yf; g.giro = -q * (1 - k); yield; } g.giro = 0; g.guida = false; this.stretta = 0; e.post = true; return true;
  }

  /** Schiacciata: il tipo dipende da chi la fa, da dove arriva e da quanto spazio ha. passa: chi alza la palla per l'alley-oop. */
  *schiaccia(e, g, oppo, passa) {
    const d = this.dir(e.sq), hx = CX * d, l = Math.hypot(hx - g.pos.x, g.pos.z) || 1, ux = (hx - g.pos.x) / l, uz = -g.pos.z / l, lungo = (g.taglia ?? 3) >= 3.6, solo = !oppo || dist(oppo.pos, g.pos) > 2.2;
    const scelte = passa ? [['alley', 1]] : [['schiaccia', lungo ? 3 : 1.2], ['tomahawk', lungo ? 1.4 : 3], ['mulino', solo ? (lungo ? .8 : 2.4) : .3], ['rovescia', Math.abs(uz) > .62 ? (solo ? 2.2 : .8) : 0]]; let q = this.r() * scelte.reduce((a, x) => a + x[1], 0), n = 'schiaccia'; for (const [k, w] of scelte) if ((q -= w) <= 0) { n = k; break; }
    const manc = (n === 'tomahawk' || n === 'mulino') && g.pos.z * d < -.8 && this.r() < .45; e.schiaccia = n; if (manc) n += '_s'; g.fissa = false; const da = l < 2 && !passa ? .2 : 0, via = g.fai(n, { corre: 1, da }), A = g.gesto.aria, m = g.gesto.G.mani, grande = e.importanza > 5; g.occhi = { x: hx, z: 0 };
    const stacco = A.su - da, fatti = [[Math.max(0, stacco - .05), () => { if (this.b.tipo === 'mano' && this.b.G === g) this.b.m = m; if (grande && !this.senzaReplay) { this.lento = .5; } this.stretta = 1; }]];
    if (passa) { const P = this.p; this.b = { tipo: 'mano', G: passa, m: 'm', k: 1 }; fatti.unshift([.04, () => { this.volo(hx - ux * .42, 2.98, -uz * .42, .62, .75); this.suona('passaggio', .4); }]); fatti.push([.68, () => { this.inMano(g, 'm'); this.b.k = .5; this.suona('presa', .4); }]); }
    if (oppo && this.r() < .65) fatti.push([stacco + .08, () => { if (!oppo.gesto) { oppo.ord = null; oppo.fai('contesta', { corre: 1 }); } }]); fatti.sort((a, b) => a[0] - b[0]);
    yield* this.slitta(g, hx - ux * A.z - uz * (A.x || 0), -uz * A.z + ux * (A.x || 0), via, { fatti }); if (this.b.G !== g) this.inMano(g, m); this.volo(hx, CH + .05, 0, .06, 0); yield* this.asp(.06); this.suona('schiacciata'); this.dentro(e, d, -6); this.campo.urta(d, 2); this.scossa = 1; yield* this.asp(.16); this.lento = 1; yield* this.asp(Math.max(.1, A.app - g.gesto?.t || 0) + .5); this.stretta = 0; g.guida = false; if (grande) { g.fissa = true; g.stile(this.r() < .5 ? 'gioia' : 'alza'); this.poiLibera = [g, this.t + 1.2]; }
  }
  *tiro(e, g) {
    const s = e.sq, d = this.dir(s), hx = CX * d, ferro = { x: hx, z: 0 }, P = this.p, dif = this.difensori(s, g.pos, 2.6), st = e.stoppa != null ? this.chi(1 - s, e.stoppa) : null, lb = Math.hypot(hx - g.pos.x, g.pos.z) || 1, ux = (hx - g.pos.x) / lb, uz = -g.pos.z / lb; this.occasione = this.t; this.nome(g); g.fissa = false; g.occhi = ferro; let T, h, via; this.ui.dice(e.modo === 'schiacciata' ? 'vola' : e.tre ? 'tripla' : 'tenta', e);
    if (this.b.G !== g || this.b.tipo !== 'mano') { this.inMano(g); this.b.k = .4; }
    const oppo = st || dif[0]; if (oppo) { const gx = g.pos.x + ux * (e.modo === 'tiro' ? .95 : 1), gz = g.pos.z + uz * (e.modo === 'tiro' ? .95 : 1); if (st && e.modo === 'tiro') this.ordine(st, gx, gz, 7.5, g.pos, 14); }
    if (e.modo === 'schiacciata') { yield* this.schiaccia(e, g, oppo, e.alley); return true; }
    if (e.modo === 'entrata') {
      const fianco = Math.abs(uz) > .68 && !st, n0 = fianco && this.r() < .55 ? 'rovesciata' : this.r() < .4 ? 'sottomano' : 'entrata', sin = g.pos.z * d < -.4 && this.r() < .75, n = n0 + (sin ? '_s' : ''), da = lb < 1.9 ? .2 : 0; via = g.fai(n, { corre: 1, da }); const A = g.gesto.aria, r = n0 === 'rovesciata' ? -.5 : st ? 1 : .72, zig = !da && oppo && !st && this.r() < .45 ? (sin ? -1 : 1) * .5 : 0; this.stretta = .6;
      if (oppo) { oppo.ord = null; oppo.occhi = g.pos; if (st) { this.ordine(st, hx - ux * (r - .7), -uz * (r - .7), 6, g.pos, 14); } }
      yield* this.slitta(g, hx - ux * r, -uz * r, via, { zig, fatti: [[Math.max(0, via - .34), () => { if (this.b.G === g) this.b.m = sin ? 'l' : 'r'; if (oppo && !oppo.gesto) { oppo.ord = null; oppo.fai(st ? 'stoppa' : 'contesta', { corre: 1, v: 1.05 }); } }]] }); g.guida = false; this.stretta = 0; T = n0 === 'sottomano' ? .46 : .5; h = n0 === 'sottomano' ? .3 : .42;
    }
    else if (e.modo === 'gancio') { this.ordine(g, g.pos.x, g.pos.z, 0, ferro); yield* this.asp(.12); via = g.fai('gancio'); oppo && oppo.fai(st ? 'stoppa' : 'contesta', { v: .85 }); yield* this.asp(via); T = .62; h = .55; }
    else {
      const q = this.r(), vic = oppo && dist(oppo.pos, g.pos) < 1.8 && !e.alVolo && !e.post; this.ordine(g, g.pos.x, g.pos.z, 0, ferro);
      if (vic && !st && q < .3) { const L = lb + 1.15; g.fai('indietro', { corre: 1 }); this.suona('palleggio', .3); if (Math.abs(g.pos.x - ux * 1.1) < LX - .3 && Math.abs(g.pos.z - uz * 1.1) < LZ - .3 && (!e.tre || lb > 6.9) && (e.tre || L < 6.5)) yield* this.slitta(g, g.pos.x - ux * 1.1, g.pos.z - uz * 1.1, .36); else yield* this.asp(.36); g.guida = false; if (oppo) oppo.sviato = this.t + .3; } // passo indietro
      else if (vic && !st && q < .5) { g.fai('finta'); yield* this.asp(.2); if (!oppo.gesto) { oppo.ord = null; oppo.fai('contesta', { corre: 1 }); oppo.sviato = this.t + .7; } yield* this.asp(.42); } // finta di tiro
      else yield* this.asp(.1);
      const svita = e.post && !e.indietro; via = g.fai(svita ? 'svitato' : 'tiro'); yield* this.asp(.13); if (oppo) oppo.fai(st ? 'stoppa' : 'contesta', { corre: 1, v: st ? 1 : 1 }); yield* this.asp(via - .13); { const l2 = Math.hypot(hx - g.pos.x, g.pos.z); T = .78 + l2 * .056; } h = 9.8 * T * T / 8 + .15; }
    this.suona('rilascio', .3);
    if (st) { const v = st.manoDi('r', this.tmp2.clone()); this.volo(lerp(P.x, v.x, .7), Math.max(P.y, v.y) + .05, lerp(P.z, v.z, .7), .09, 0); yield* this.asp(.09); this.suona('stoppata'); this.ui.dice('stoppata', e); this.campo.F.esulta(1 - s, .7); this.gioca(-ux * 3.5 + (this.r() - .5) * 3, 2.2, -uz * 3 + (this.r() - .5) * 4); g.ord = null; return false; }
    if (e.fallo) { this.suona('fischio', .7); }
    if (e.dentro) { this.volo(hx, CH + .02, 0, T, h); this.vaiARimbalzo(e, d); yield* this.finche(() => this.b.tipo !== 'volo', T + .2); this.dentro(e, d, -2.4); if (e.importanza > 6 || e.tre) { g.fissa = true; g.stile('gioia'); this.poiLibera = [g, this.t + 1.3]; } g.ord = null; return true; }
    const a = this.r() * 6.28, bx = hx + Math.cos(a) * .24, bz = Math.sin(a) * .24; this.volo(bx, CH + .1, bz, T, h); this.vaiARimbalzo(e, d); yield* this.finche(() => this.b.tipo !== 'volo', T + .2); this.suona('ferro'); this.campo.urta(d, 1); g.ord = null; return false;
  }
  dentro(e, d, vy) { this.p.set(CX * d, Math.min(this.p.y, CH), 0); this.gioca((this.r() - .5) * .4, vy, (this.r() - .5) * .4); this.campo.segna(d); this.segnaReplay(() => this.campo.segna(d)); this.suona('retina'); const k = e.modo === 'schiacciata' ? 1 : e.tre ? .8 : .4; this.campo.F.esulta(e.sq, k * (e.importanza > 7 ? 1.15 : 1)); if (k > .6) this.suona('boato', k); this.ui.canestro(e); }
  /** Tutti a rimbalzo: chi lo prende si trova nel punto giusto. */
  vaiARimbalzo(e, d) { const R = e.rimb && !e.liberi ? this.chi(e.rimb.s, e.rimb.i) : null; this.punR = this.polare(d, (this.r() - .5) * 2.4, 1.7 + this.r() * 1.5); if (R) { this.ordine(R, this.punR.x, this.punR.z, 6, this.p, 12); } const hx = CX * d;
    for (const A of this.di(e.sq)) if (A !== R && A.posto >= 2 && !A.gesto && !A.ord) { const q = this.polare(d, clamp(Math.atan2(A.pos.z * d, CX - A.pos.x * d), -1.4, 1.4) * .8, 2.3 + this.r() * 1.2); this.ordine(A, q.x, q.z, 5, this.p); }
    for (const D of this.di(1 - e.sq)) if (D !== R && D.posto >= 1 && !D.gesto && !D.ord) { const A = this.di(e.sq).find((x) => x.posto === D.posto); if (!A) continue; const m = A.ord || A.pos, l = Math.hypot(hx - m.x, m.z) || 1; D.taglia = true; this.ordine(D, m.x + (hx - m.x) / l * .85, m.z - m.z / l * .85, 4.8, this.p, 11); } }
  *rimbalzo(e, d) {
    const R = this.chi(e.rimb.s, e.rimb.i); if (!R) return; const q = this.punR || this.polare(d, 0, 2), via = GESTI.rimbalzo.via; R.guida = false;
    if (e.stoppa != null) { yield* this.asp(.35); this.ordine(R, this.p.x, this.p.z, 7, this.p, 13); yield* this.finche(() => { this.ordine(R, this.p.x + this.pv.x * .2, this.p.z + this.pv.z * .2, 7, this.p, 13); return dist(R.pos, this.p) < .9 && this.p.y < 1.9; }, 3); }
    else { const far = dist(R.pos, q), pt = far > 2.6 ? { x: lerp(q.x, R.pos.x, .6), z: lerp(q.z, R.pos.z, .6) } : q; this.ordine(R, pt.x, pt.z, 6, this.p, 13); const T = clamp(.62 + far * .07, .62, .95); this.volo(pt.x + (CX * d - pt.x) * .08, 2.45 * R.H, pt.z * .92, T, .55); yield* this.asp(Math.max(0, T - via)); R.fai('rimbalzo', { corre: 1 }); const O = this.di(1 - R.s).filter((G) => !G.gesto && dist(G.pos, pt) < 2.2)[0]; O && O.fai('rimbalzo', { corre: 1, salto: .7, v: .92 }); yield* this.finche(() => this.b.tipo !== 'volo', T); }
    this.suona('presa', .4); for (const G of this.g) G.taglia = false; this.liberaTutti(); this.prendi(R); this.ui.dice(e.rimb.off ? 'rimbOff' : 'rimb', e); yield* this.asp(.3);
  }

  /** Schiera le squadre con uno stacco. fase: 'meta' (palla a metà campo), 'attacco', 'fondo' */
  piazza(s, fase) {
    this.poss = s; this.liberaTutti(); this.reg.length = 0; const d = this.dir(s); this.posti = [0, 1, 2, 3, 4]; this.gioco = GIOCHI[this.r() * GIOCHI.length | 0]; this.lento = 1; this.stretta = 0; for (const G of this.g) { G.guida = false; G.fissa = false; G.occhi = null; G.fermo = false; G.sp = null; G.tappe = null; G.taglia = G.blocca = false; G.sviato = 0; G.giro = 0; const k = this.gioco[G.posto] || this.gioco[0], q = this.polare(d, k[0], k[1]); let x = q.x, z = q.z; if (G.s !== s) { x += (CX * d - x) * .24; z *= .76; } if (fase !== 'attacco') { const f = fase === 'fondo' ? 9 : 4.5; x -= d * f * (G.s === s ? 1 : .5) * (G.posto === 0 ? 1.1 : .8); } G.metti(x, z, Math.atan2(G.s === s ? d : -d, 0)); } this.ui.taglio(); this.taglioCam = true;
  }

  // ================================================================ una azione
  *azione(e, cont, breve) {
    const s = e.sq, o = 1 - s; this.q = e.q; const d = this.dir(s), hx = CX * d; this.vista = null; this.fermi = false; const tir = this.chi(s, e.tiratore), as = e.assist != null ? this.chi(s, e.assist) : null, pg = this.chiude(s)[0]; let port = this.portatore && this.portatore.s === s ? this.portatore : null, n = e.passaggi; if (!tir) return; e.alley = null; e.post = e.indietro = false; e.alVolo = false; this.lento = 1; this.stretta = 0; for (const G of this.g) { G.guida = false; G.taglia = false; G.giro = 0; G.inPost = false; G.contatto = null; if (G.s !== s) { G.tappe = null; G.blocca = false; } if (G.s === s && G.fissa) G.fissa = false; }
    // ---------- inizio ----------
    if (e.inizio === 'palla due' && !breve) { yield* this.pallaDue(e, pg); port = pg; }
    else if (breve || !cont || !(['rimbalzo', 'rimbalzo off', 'recupero', 'rimessa'].includes(e.inizio))) { this.piazza(s, e.contro ? 'meta' : 'attacco'); port = e.contro ? as || tir : n || !tir ? pg : tir; if (port === tir && as && as !== tir) port = as; if (e.contro) { const v = this.di(o).sort((a, b) => a.posto - b.posto); v.forEach((G, i) => i > 1 && G.metti(-d * (1 + i), G.pos.z, Math.atan2(d, 0))); port.metti(-1.5 * d, port === tir ? 1 : -2.5, Math.atan2(d, 0)); if (port !== tir) tir.metti(1 * d, 3, Math.atan2(d, 0)); } this.posa(port.pos.x, port.pos.z, 1); this.prendi(port, 'palleggio'); yield* this.asp(e.contro ? .1 : .5); }
    else if (e.inizio === 'rimessa') { // dal fondo dopo il canestro
      this.poss = s; this.gioco = GIOCHI[this.r() * GIOCHI.length | 0]; const I = this.di(s).filter((G) => G !== pg).sort((a, b) => dist(a.pos, this.p) - dist(b.pos, this.p))[0]; yield* this.finche(() => { this.ordine(I, this.p.x, this.p.z, 6, this.p, 12); this.ordine(pg, -7.2 * d, 1.5, 5.5, this.p); return dist(I.pos, this.p) < .9 && this.p.y < 1.8; }, 3); this.prendi(I); this.ordine(I, -(LX + .45) * d, clamp(I.pos.z, -4, 4) + 1.2, 4, false); yield* this.asp(.55); yield* this.passa(I, pg, null); I.ord = null; port = pg; }
    if (!port) { port = tir; this.prendi(port); } this.poss = s; if (e.inizio !== 'rimbalzo off') this.tagli = this.t + 2;
    // ---------- contropiede ----------
    if (e.contro && e.fine === 'tiro') { const F = e.modo === 'tiro' ? this.polare(d, e.ang, e.dist) : this.polare(d, clamp(e.ang, -.9, .9), 3.4); if (as && as !== tir) { if (port !== as) yield* this.passa(port, as); this.ordine(tir, F.x, F.z, 6.8, false, 11); this.ordine(as, 5 * d, -Math.sign(F.z || 1) * 2.5, 6.2, false, 10); this.palleggia(as); yield* this.finche(() => dist(tir.pos, F) < (e.modo === 'schiacciata' ? 1.2 : 3.4), 4); if (e.modo === 'schiacciata' && this.r() < .75) { e.alley = as; this.ordine(as, as.pos.x + d * .6, as.pos.z, 2, tir.pos); this.inMano(as); yield* this.asp(as.fai('passaAlto') - .06); yield* this.conclude(e, tir, d, breve); as.ord = null; return; } const q = { x: lerp(tir.pos.x, F.x, .85), z: lerp(tir.pos.z, F.z, .85) }; yield* this.passa(as, tir, q, { alto: 1 }); } else { if (port !== tir) yield* this.passa(port, tir); yield* this.attacca(tir, F.x, F.z, 6.8, 5, .7); } yield* this.conclude(e, tir, d, breve); return; }
    // ---------- si porta su la palla ----------
    if (e.inizio === 'rimbalzo off' && this.b.G === port) { if (port === tir && e.modo !== 'tiro') { yield* this.asp(.2); yield* this.conclude(e, tir, d, breve); return; } }
    else { if (port.pos.x * d < 1) { if (port !== pg && port.posto >= 2 && e.inizio !== 'recupero') { this.ordine(pg, port.pos.x + d * 3, clamp(port.pos.z * .4, -3, 3) + 2.4, 5.5, port.pos); yield* this.asp(.45); yield* this.passa(port, pg); port.ord = null; port = pg; } const k = this.gioco[0], q = this.polare(d, k[0], k[1] + .4); yield* this.porta2(port, q.x, q.z, 5.4, 6, 1); } port.ord = null; }
    this.ui.dice('manovra', e); if (this.b.tipo !== 'palleggio') this.palleggia(port);
    // ---------- giro palla ----------
    const via = as && as !== tir; let k = n - (via ? 2 : port === tir ? 0 : 1); if (port === tir && !via) k = 0; for (; k > 0; k--) { const l = this.di(s).filter((G) => G !== port && (k > 1 || G !== tir) && (G !== as || k > 1)); const b = l[this.r() * l.length | 0]; if (!b) break; yield* this.tieni(port, .35 + this.r() * .6); yield* this.passa(port, b); port.ord = null; port = b; }
    if (e.fine === 'tiro') {
      const alto = (tir.taglia ?? 3) >= 3.3, spalle = !e.tre && e.inizio !== 'rimbalzo off' && (e.modo === 'gancio' || (e.modo === 'tiro' ? e.dist < 5.2 && this.r() < (alto ? .65 : .18) : this.r() < (alto ? .42 : .08))), indietro = !spalle && e.modo === 'tiro' && this.r() < (via ? .14 : e.tre ? .5 : .42);
      if (spalle) { // gioco in post: si prende posizione, la palla arriva dentro, il resto lo fa lui
        this.gioco = LARGO; this.tagli = this.t + 9; for (const G of this.di(s)) if (G !== tir) { G.tappe = null; G.blocca = false; }
        const P = this.polare(d, (Math.sign(e.ang) || 1) * (.85 + this.r() * .4), e.modo === 'tiro' ? clamp(e.dist + .8, 3.6, 5) : 3.7); this.ordine(tir, P.x, P.z, 5.4, false, 11); if (port !== tir) { yield* this.tieni(port, .25); this.palleggia(port); this.ordine(port, port.pos.x, port.pos.z, .6, tir.pos); yield* this.finche(() => dist(tir.pos, P) < .7, 3); this.ordine(tir, P.x, P.z, 1, this.p); yield* this.asp(.2); yield* this.passa(port, tir, { x: P.x, z: P.z }, { fermo: 1, alto: this.r() < .5 ? 1 : 0 }); port.ord = null; } else { yield* this.porta2(tir, P.x, P.z, 4.6, 3.2, .5); this.inMano(tir); }
        yield* this.post(e, tir, d); yield* this.conclude(e, tir, d, breve); return;
      }
      const F = e.modo === 'tiro' ? this.polare(d, e.ang, e.dist) : this.polare(d, clamp(e.ang, -1.1, 1.1), 3.1);
      if (via) { if (port !== as) { yield* this.tieni(port, .4); yield* this.passa(port, as); port.ord = null; port = as; } this.ordine(tir, F.x, F.z, 5.6, false, 11); this.palleggia(as); const pen = this.r() < .45 && e.modo === 'tiro'; if (pen) { const q = this.polare(d, clamp(e.ang * -.3, -.5, .5), 4.6); this.ordine(as, q.x, q.z, 4.6, false); } yield* this.finche(() => dist(tir.pos, F) < (e.modo === 'tiro' ? .5 : 1.8), 3.4); if (e.modo === 'schiacciata' && this.r() < .5) { e.alley = as; this.ordine(as, as.pos.x, as.pos.z, 1, tir.pos); this.inMano(as); yield* this.asp(as.fai('passaAlto') - .06); } else { e.alVolo = e.modo === 'tiro' && !indietro && this.r() < .75; yield* this.passa(as, tir, { x: F.x, z: F.z }); if (indietro) { yield* this.tieni(tir, .3); if (yield* this.passoIndietro(tir, F, d)) e.post = e.indietro = true; } } as.ord = null; }
      else { if (port !== tir) { yield* this.tieni(port, .35); yield* this.passa(port, tir); port.ord = null; } if (indietro) { this.gioco = LARGO; this.tagli = this.t + 6; for (const G of this.di(s)) if (G !== tir) { G.tappe = null; G.blocca = false; } yield* this.tieni(tir, .4); this.palleggia(tir); const D = this.difensori(s, tir.pos, 2.4)[0]; if (D && !D.ord && this.r() < .5) yield* this.supera(tir, D, F.x, F.z); if (yield* this.passoIndietro(tir, F, d)) { e.post = e.indietro = true; yield* this.conclude(e, tir, d, breve); return; } } const cen = this.di(s).find((G) => G.posto === 4 && G !== tir), D = this.difensori(s, tir.pos, 3)[0]; if (cen && D && this.r() < .5 && e.modo !== 'gancio') { cen.fissa = false; this.ordine(cen, D.pos.x + .3, D.pos.z + (F.z > tir.pos.z ? .7 : -.7), 5.5, tir.pos); this.palleggia(tir); this.b.ritmo = .4; yield* this.asp(.9); cen.fermo = true; cen.blocca = true; D.sviato = this.t + .9; yield* this.porta2(tir, lerp(tir.pos.x, cen.pos.x, .8), cen.pos.z + (cen.pos.z > tir.pos.z ? .75 : -.75), 5.6, 1.2, .6); cen.fermo = cen.blocca = false; cen.ord = null; cen.tappe = [{ x: (CX - 1.4) * d, z: -Math.sign(F.z || 1) * 1.6, v: 6.2 }]; yield* this.porta2(tir, F.x, F.z, e.modo === 'tiro' ? 5.2 : 6.3, 3.4, .5); } else { yield* this.tieni(tir, .35); yield* this.attacca(tir, F.x, F.z, e.modo === 'tiro' ? 5 : 6.2, 3.4, .5); } }
      yield* this.conclude(e, tir, d, breve); return;
    }
    // ---------- palla persa ----------
    if (port !== tir) { yield* this.tieni(port, .3); yield* this.passa(port, tir); port.ord = null; }
    if (e.fine === 'rubata') { const R = this.chi(o, e.ruba); this.palleggia(tir); this.ordine(tir, tir.pos.x + d * 2.5, tir.pos.z * .8, 3.6, false); yield* this.finche(() => { this.ordine(R, tir.pos.x + d * .7, tir.pos.z + .25, 7, tir.pos, 14); return dist(R.pos, tir.pos) < 1.05; }, 2.6); yield* this.asp(R.fai('ruba', { corre: 1 })); this.suona('stoppata', .4); this.ui.dice('rubata', e); this.gioca(-d * 4.2, 1.2, (R.pos.z > tir.pos.z ? 1 : -1) * 1.4); this.poss = o; tir.ord = null; this.campo.F.esulta(o, .35); yield* this.asp(.2); yield* this.finche(() => { this.ordine(R, this.p.x + this.pv.x * .25, this.p.z + this.pv.z * .25, 7, this.p, 14); return dist(R.pos, this.p) < .9; }, 3); R.ord = null; this.prendi(R, 'palleggio'); return; }
    const z = Math.sign(tir.pos.z || 1); this.ordine(tir, tir.pos.x, tir.pos.z, 0, { x: tir.pos.x + d * 2, z: z * 9 }); yield* this.asp(.3); this.inMano(tir); yield* this.asp(tir.fai('passaPetto')); this.volo(tir.pos.x + d * 3, .6, z * (LZ + 1.6), .55, .3); this.ui.dice('persa', e); yield* this.asp(.6); this.suona('fischio', .6); yield* this.asp(.8); tir.ord = null; this.portatore = null; this.poss = o; this.fuori = true;
  }
  *tieni(G, t) { G.ord = null; if (this.b.G !== G || this.b.tipo !== 'palleggio') { this.inMano(G); } else { this.b.ritmo = .3; if (this.r() < .6) this.b.cambia = this.b.m2 === 'l' ? 'r' : 'l'; } G.guida = false; G.tappe = null; this.ordine(G, G.pos.x, G.pos.z, 0, { x: CX * this.dir(G.s), z: 0 }); yield* this.asp(t); G.ord = null; }
  *conclude(e, g, d, breve) {
    const ok = yield* this.tiro(e, g), el = () => this.t - this.occasione, bello = e.importanza >= 6.5 || e.stoppa != null || e.modo === 'schiacciata';
    if (e.fallo) { yield* this.asp(.5); this.ui.dice('fallo', e); const f = this.chi(1 - e.sq, e.falloDi); if (f) { f.fissa = true; f.stile('mani'); } yield* this.asp(1); if (f) f.fissa = false; if (bello && (breve || e.importanza > 7)) yield* this.rivedi(el() + .9, Math.max(.1, el() - 1.9), .42, this.dietro(d)); if (!breve) yield* this.liberi(e, d); else { this.ui.liberi(e); yield* this.asp(1.2); } this.fuoriSe(e); return; }
    if (ok) { yield* this.asp(bello ? 1.1 : .55); if (bello && (breve || e.importanza > 7.4)) { yield* this.rivedi(el() + 1, Math.max(.1, el() - 1.9), .42, this.dietro(d)); this.fuori = true; } }
    else if (e.rimb) { yield* this.rimbalzo(e, d); if (e.stoppa != null && breve) { yield* this.rivedi(el() + .9, Math.max(.1, el() - 1.5), .42, this.dietro(d)); this.fuori = true; } }
    this.liberaTutti(); for (const G of this.g) G.taglia = false; g.guida = false; g.fissa = false; g.occhi = null;
  }
  fuoriSe(e) { this.liberaTutti(); this.lento = 1; this.stretta = 0; for (const G of this.g) { G.guida = G.fissa = G.taglia = false; G.occhi = null; } }
  *liberi(e, d) {
    const s = e.sq, G = this.chi(s, e.lunetta), pos = [[11.5, 1], [11.5, -1], [10.5, 1], [10.5, -1], [9.6, 1]]; this.piazza(s, 'attacco'); this.fermi = true; let i = 0, j = 0; const lung = this.g.filter((x) => x !== G).sort((a, b) => b.posto - a.posto); for (const x of lung) { if (i < 5 && (x.s !== s ? 1 : j++ < 2)) { const q = pos[i++]; x.metti(q[0] * d, q[1] * 2.75, q[1] > 0 ? Math.PI : 0); } else x.metti(4.8 * d - x.posto * .4 * d, (x.s === s ? 1 : -1) * (2 + x.posto), Math.atan2(d, 0)); this.ordine(x, x.pos.x, x.pos.z, 0, { x: 12 * d, z: 0 }); }
    const fx = (LX - 5.95) * d; G.metti(fx, 0, Math.atan2(d, 0)); this.ordine(G, fx, 0, 0, { x: CX * d, z: 0 }); this.nome(G); this.vista = (P, M) => { P.set(d * 2.2, 3.1, 4.6); M.set(d * 10.6, 2, -.3); return { fov: 34, k: 1.6 }; };
    for (let n = 0; n < e.liberi.length; n++) { const ok = e.liberi[n], ult = n === e.liberi.length - 1; if (!n) { this.posa(fx, .3, 1.2); this.palleggia(G); this.b.k = 1; } else { // chi è più vicino raccoglie e restituisce la palla in lunetta
        const R = lung.reduce((a, b) => (dist(a.pos, this.p) < dist(b.pos, this.p) ? a : b)); this.ordine(R, this.p.x, this.p.z, 4.5, this.p); yield* this.finche(() => dist(R.pos, this.p) < .8 && this.p.y < 2, 1.6); this.inMano(R); this.ordine(R, R.pos.x, R.pos.z, 0, G.pos); yield* this.asp(.25); yield* this.asp(R.fai('passaPetto')); this.suona('passaggio', .4); yield* this.asp(this.volo(fx + .35 * d, 1.25, 0, .5, .25)); this.suona('presa', .4); this.palleggia(G); this.b.k = .5; }
      yield* this.asp(.75); this.inMano(G); yield* this.asp(.4); yield* this.asp(G.fai('libero')); this.suona('rilascio', .3); const a = this.r() * 6.28; this.volo(CX * d + (ok ? 0 : Math.cos(a) * .24), CH + (ok ? .02 : .1), ok ? 0 : Math.sin(a) * .24, .98, 1.32); if (ult && !ok) { this.punR = this.polare(d, (this.r() - .5) * 2, 1.8); const R = e.rimb && this.chi(e.rimb.s, e.rimb.i); if (R) this.ordine(R, this.punR.x, this.punR.z, 4, this.p); } yield* this.finche(() => this.b.tipo !== 'volo', 1.3); if (ok) { this.gioca(0, -2.4, 0); this.campo.segna(d); this.suona('retina'); this.campo.F.esulta(s, .3); } else { this.suona('ferro'); this.campo.urta(d, 1); if (!(ult && e.rimb)) this.gioca(-d * 1.5, 1.5, (this.r() - .5) * 3); } this.ui.libero(e, n, ok); if (ult && !ok && e.rimb) { this.vista = null; this.fermi = false; yield* this.rimbalzo(e, d); return; } yield* this.asp(.7); }
    this.vista = null; this.fermi = false; this.liberaTutti();
  }
  *pallaDue(e, pg) {
    const s = e.sq; this.piazza(s, 'fondo'); this.fermi = true; const C = [0, 1].map((k) => this.chiude(k)[this.di(k).length - 1]); for (const G of this.g) { const c = C.indexOf(G), a = (G.posto + (G.s ? .5 : 0)) / 4 * 6.283, ds = this.dir(G.s); if (c >= 0) G.metti(-ds * .5, 0, Math.atan2(ds, 0)); else G.metti(Math.cos(a) * 2.9 - ds * .4, Math.sin(a) * 2.9, Math.atan2(-Math.cos(a), -Math.sin(a))); this.ordine(G, G.pos.x, G.pos.z, 0, { x: 0, z: 0 }); } this.posa(0, .12, 1.3); this.vista = (P, M) => { P.set(2.5, 2.3, 8.5); M.set(0, 1.7, 0); return { fov: 30 }; }; yield* this.asp(1); this.suona('fischio', .6); this.volo(0, 3.15, .05, .6, .35); yield* this.asp(.3); C[s].fai('stoppa'); C[1 - s].fai('stoppa', { salto: .75, v: .95 }); yield* this.asp(.36); this.suona('passaggio'); this.volo(pg.pos.x, 1.2, pg.pos.z, .45, .2); yield* this.finche(() => this.b.tipo !== 'volo', .8); this.prendi(pg, 'palleggio'); this.liberaTutti(); this.fermi = false; this.vista = null;
  }
  cambi(e) { return Promise.all(e.cambi.flatMap((c) => { const L0 = this.di(c.s), post = (i) => { const f = e.campo || (this.sim.eventi.slice(this.sim.eventi.indexOf(e)).find((x) => x.campo) || {}).campo; return f ? f[c.s].indexOf(i) : -1; }; return c.ent.map((i, k) => this.crea(c.s, i).then((N) => { const G = L0.find((x) => x.i === c.esc[k]); if (G) { N.metti(G.pos.x, G.pos.z, G.yaw); if (this.portatore === G) { this.portatore = null; this.posa(G.pos.x, G.pos.z); } congeda(this, G); } this.entra(N); N.posto = post(i); for (const x of this.di(c.s)) { const p = post(x.i); if (p >= 0) x.posto = p; } })); })).catch(() => {}).then(() => { this.attende = null; this.fuori = true; }); }
  *presenta() { this.q = 1; this.piazza(0, 'meta'); this.fermi = true; this.posa(0, 0, .12); for (const G of this.g) { const d = this.dir(G.s); G.metti(-d * 2.4, (G.posto - 2) * 1.5, Math.atan2(0, 1)); this.ordine(G, G.pos.x, G.pos.z, 0, { x: G.pos.x * .7, z: 30 }); G.fissa = true; G.stile(G.posto % 2 ? 'fianchi' : null); } const t0 = this.t; this.vista = (P, M) => { const k = sm((this.t - t0) / 5.4); P.set(lerp(-6.5, 5, k), lerp(1.7, 3.2, k), lerp(6.4, 9.5, k)); M.set(lerp(-2.6, 1, k), 1.35, 0); return { fov: 34, k: 7 }; }; this.campo.F.esulta(0, .5); this.ui.presenta(true); yield* this.asp(5.4); this.ui.presenta(false); this.vista = null; this.fermi = false; }
  *finale() { this.suona('sirena'); const p = this.sim.punti, v = p[0] > p[1] ? 0 : 1; this.campo.F.esulta(v, 1.2); this.suona('gol'); const C = this.chiude(v)[0]; for (const G of this.g) { G.fissa = true; G.guida = false; G.occhi = null; if (G.s === v) { this.ordine(G, C.pos.x + Math.cos(G.posto * 1.6) * (G === C ? 0 : 1.2), C.pos.z + Math.sin(G.posto * 1.6) * (G === C ? 0 : 1.2), 5, C.pos); G.stile('alza'); } else { this.ordine(G, G.pos.x, G.pos.z, 1); G.stile('fianchi'); } } this.vista = (P, M) => { const a = this.t * .3; P.set(C.pos.x + Math.sin(a) * 5.5, 2, C.pos.z + Math.abs(Math.cos(a)) * 5.5 + 1); M.set(C.pos.x, 1.4, C.pos.z); return { fov: 34 }; }; yield* this.asp(4.2); }

  // ---------- telecamere ----------
  regia(P, M) {
    const p = this.p, x = clamp(p.x, -9.4, 9.4), sot = sm((Math.abs(p.x) - 5) / 6), sg = Math.sign(p.x) || 1; this.strettaV += (this.stretta - this.strettaV) * .06; const q = this.strettaV; this.scossa = (this.scossa || 0) * .9; const tr = Math.sin(this.t * 70) * this.scossa * .05;
    if (this.camera === 'campo') { P.set(x * .82 - sg * 1.5, 2.1, 10.6); M.set(x + sg * 1.4, 1.35 + Math.max(0, p.y - 2) * .3 + tr, p.z * .45); return { fov: lerp(34, 28, q), k: 3 }; }
    if (this.camera === 'alta') { P.set(x * .6, 15.5, 15); M.set(x * .92, .4, p.z * .3 - .4); return { fov: 30, k: 3 }; }
    P.set(x * .74 + sg * q * 1.6, 7 - q * 2.6, 17.4 - q * 4); M.set(x, 1.05 + Math.max(0, p.y - 2) * .12 + q * .3 + tr, p.z * .3); return { fov: lerp(lerp(27, 25, sot), 23.5, q), k: 3 + q * 2 };
  }
  dietro(d) { const f = this.r(); let folla = 0; for (const G of this.g) folla += Math.sign(G.pos.z) * (Math.abs(CX * d - G.pos.x) < 6 ? 1 : 0); const lato = folla > 0 ? -1 : 1; return (P, M) => { const p = this.p; if (f < .4) { P.set(d * (CX + 2.1), 3.9, 2.3); M.set(lerp(p.x, CX * d, .45), lerp(p.y, 2.4, .4), p.z * .6); return { fov: 44, k: 6 }; } P.set(d * (CX - 1.6), 2.9, lato * 7); M.set(lerp(p.x, CX * d, .4), lerp(p.y, 2.2, .45), p.z * .55); return { fov: 40, k: 6 }; }; }
}

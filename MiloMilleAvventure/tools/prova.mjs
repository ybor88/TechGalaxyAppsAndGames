// Milo e le Mille Avventure — il robot gioca tutti i livelli con le stesse regole del gioco e dice quali non si finiscono. © Roberto Di Flumeri
// node tools/prova.mjs            → 28 capitoli + 1000 avventure      node tools/prova.mjs 0.2 a37  → solo quelli, con i dettagli
import { crea, MONDI, NC, NA, VEL } from '../../AIForge/pwa/MiloMilleAvventure/livelli.js';
import { gara, PASSO } from '../../AIForge/pwa/MiloMilleAvventure/fisica.js';
const { hypot, abs, sin, cos, PI, min, max } = Math;
export function robot(L, parla = false, maxT = 420) {
  const G = gara(L), P = G.P, V = L.via; let i = 0, tot = 0, salt = 0, att = 0, blocco = 0, ult = 0; const I = { mx: 0, mz: 0, salta: false, tieni: false, coda: false }, log = (...a) => parla && console.log(P.t.toFixed(1), i, ...a);
  const pos = (v, dt = 0) => { const s = G.so[v.s]; let x = s.x, z = s.z; if (s.mo && dt) { const k0 = s.mo.lat ? sin((G.t + dt) / s.mo.per * 2 * PI + s.mo.fase * 2 * PI) : G.fermate((G.t + dt) / s.mo.per + s.mo.fase); x = s.x0 + s.mo.x * k0; z = s.z0 + s.mo.z * k0; } return [x + v.dx, z + v.dz, s]; };
  while (P.t < maxT && !P.vinto) {
    I.salta = I.coda = false; const v = V[i], [tx, tz, s] = pos(v); let dx = tx - P.x, dz = tz - P.z, d = hypot(dx, dz), vai = 1;
    if (P.stato === 'gioco') {
      const T = P.terra, arr = v.es || (v.og !== undefined ? .45 : .5); let ok = T && T.id === s.id && d < arr; if (s.k === 'fungo') ok = P.boing && hypot(P.x - s.x, P.z - s.z) < 1.8; if (v.fine) ok = false;
      if (ok) { if (v.pend !== undefined) { const p = G.pe[v.pend], tt = 2.4 / VEL + .1; let lib = true; for (let k = 0; k < 1.0; k += .05) if (abs(G.pend(p, G.t + k)) < 1.25 && k > .05 && k < tt + .1) lib = false; if (!lib) ok = false; } if (v.getto !== undefined) { const g = G.getto(G.pe[v.getto]); if (g.on || g.resta < .75) ok = false; } if (v.aperta !== undefined && G.por[v.aperta].apri < 1) ok = false; if (v.og !== undefined && !G.og[v.og].preso) ok = false; if (s.mo && !s.mo.lat) { const n = pos(V[i + 1]); if (hypot(n[0] - P.x, n[1] - P.z) > 1.5 + (n[2].r || 1.5) + 2) ok = false; } if (!ok) vai = 0; }
      if (ok) { i++; log('→', V[i] && G.so[V[i].s].k); ult = P.t; continue; }
      if (P.t - ult > 25) { log('BLOCCATO su', s.k, JSON.stringify(v), 'a', P.x.toFixed(1), P.y.toFixed(1), P.z.toFixed(1), 'meta', tx.toFixed(1), s.y.toFixed(1), tz.toFixed(1), T?.k); blocco++; if (blocco > 3) break; ult = P.t; i = L.tot[P.tot].via; }
      const ux = dx / (d || 1), uz = dz / (d || 1);
      if (T) { // a terra
        if (vai) { const lo = T.gh ? .95 : .5, x1 = P.x + ux * lo, z1 = P.z + uz * lo, sot = G.sotto(x1, P.y, z1, .33), stesso = T.id === s.id;
          if (!stesso && !sot || !stesso && s.y > P.y + .33 && G.vicino(s, P.x, P.z).d < 1.5) { // orlo: si salta se la meta è a portata
            const q = pos(v, .75), e = s.f === 'c' ? hypot(q[0] - v.dx - P.x, q[1] - v.dz - P.z) - s.r : G.vicino({ ...s, x: q[0] - v.dx, z: q[1] - v.dz }, P.x, P.z).d, dy = s.y - P.y, por = v.vento !== undefined ? 99 : dy > 2.5 ? 0 : 6.2; if (e < por && !(s.mo && e > 3.4) && !(s.off)) { I.salta = true; salt = P.t; I.tieni = true; } else vai = 0; }
          if (!s.off && T.id !== s.id && s.k === 'cade' && s.tc > .3) vai = 0; }
        for (const p of G.pe) { if (p.via) continue; if (p.t === 'rullo' && p.s === T.id) { const r = hypot(P.x - p.x, P.z - p.z), a = Math.atan2(P.x - p.x, P.z - p.z); for (let b = 0; b < p.br; b++) { const q = G.rullo(p) + b * 2 * PI / p.br; let f = ((a - q) * Math.sign(p.w) % (2 * PI) + 2 * PI) % (2 * PI); const te = f / abs(p.w) - .5 / max(.5, r * abs(p.w)); if (te < .18 && te > -.1 && r > .3) { I.salta = true; I.tieni = true; salt = P.t; } } }
          if (p.t === 'riccio' && p.s === T.id) { const c = G.riccio(p); if (hypot(c.x - P.x, c.z - P.z) < 1.6) I.coda = true; }
          if (p.t === 'masso' && p.s === T.id) { const f = (q) => { const k = G.masso(p, G.t + q); return [p.x + (p.bx - p.x) * k, p.z + (p.bz - p.z) * k, k]; }, c = f(0), w = f(.25); if (c[2] < .97 && hypot(w[0] - P.x - P.vx * .25, w[1] - P.z - P.vz * .25) < 1.75 && hypot(w[0] - P.x, w[1] - P.z) < hypot(c[0] - P.x, c[1] - P.z)) { I.salta = true; I.tieni = true; salt = P.t; } } }
      } else { // in aria
        const e = G.vicino(s, P.x, P.z).d, dy = P.y - s.y, t1 = P.t - salt; I.tieni = false; const ca = P.vy < 2, res = (P.vy + Math.sqrt(max(0, P.vy * P.vy + 2 * 24 * dy))) / 24; if (v.vento !== undefined) { const p = G.pe[v.vento]; I.tieni = true; if (P.y < s.y + 2.6 && e > 0) { const a = p.x - P.x, b = p.z - P.z, l = hypot(a, b); const passato = (P.x - p.x) * (s.x - p.x) + (P.z - p.z) * (s.z - p.z) > 0 && l > p.r; if (!passato) { dx = a; dz = b; d = l; vai = l < .6 ? 0 : 1; } } if (P.salti < 2 && P.vy < 0 && hypot(P.x - p.x, P.z - p.z) > p.r + 1) I.salta = true; }
        else if (s.k === 'fungo') { if (P.salti < 2 && P.vy < -1 && e > res * VEL) I.salta = true; }
        else { if (ca && P.salti < 2 && t1 > .22 && (e > -.15 && (e + .5 > res * VEL || dy < .15 && P.vy < 1) )) I.salta = true; if (e > -.3 && P.vy < 0 && (P.salti >= 2 || e > 0)) I.tieni = true; if (P.vy > 0) I.tieni = true; for (const p of G.pe) if (p.t === 'rullo' && P.terra == null && hypot(P.x - p.x, P.z - p.z) < p.l + .5 && P.y < p.y + 1.6) I.tieni = false; for (const p of G.pe) if (p.t === 'masso' && p.s === s.id && P.vy < 1 && P.salti < 2) { const k = G.masso(p); if (k < .97 && hypot(p.x + (p.bx - p.x) * k - P.x, p.z + (p.bz - p.z) * k - P.z) < 1.9) I.salta = true; } }
      }
      const fr = (P.terra?.gh ? max(.0, min(1, d / 2.2)) : min(1, d / .6)); const l = hypot(dx, dz) || 1; I.mx = vai ? dx / l * max(.15, fr) : 0; I.mz = vai ? dz / l * max(.15, fr) : 0; if (!vai && P.terra?.gh) { I.mx = -P.vx * .15; I.mz = -P.vz * .15; }
      if (!vai && P.terra && P.terra.id === s.id && d > .3) { I.mx = dx / l * .4; I.mz = dz / l * .4; }
    }
    G.ev.length = 0; G.passo(I, PASSO); for (const e of G.ev) { if (['colpo', 'torna', 'apre', 'sbaglia'].includes(e.n)) log(e.n, e.perche || ''); if (e.n === 'rinasce') { i = L.tot[P.tot].via; ult = P.t; } }
  }
  return { ok: P.vinto, t: P.t, colpi: P.colpi, cadute: P.cadute, ghi: P.ghiande, su: L.ghiande, i, n: V.length, dove: P.vinto ? '' : G.so[V[i]?.s]?.k };
}
if (process.argv[1]?.endsWith('prova.mjs')) {
  const A = process.argv.slice(2), L = A.length ? A.map((x) => x[0] === 'a' ? { a: +x.slice(1) } : { m: +x.split('.')[0], k: +x.split('.')[1] }) : []; if (!A.length) { for (let m = 0; m < MONDI.length; m++) for (let k = 0; k < NC; k++) L.push({ m, k }); for (let a = 1; a <= NA; a++) L.push({ a }); }
  let no = 0, tt = 0, c = 0, ca = 0, lu = 0, map = 0; for (const q of L) { let l, r; try { l = crea(q); r = robot(l, A.length > 0); } catch (e) { console.log(JSON.stringify(q), e.stack.slice(0, 300)); no++; continue; } if (l.og.filter((o) => o.t === 'mappa').length !== 3) map++; tt += r.t; c += r.colpi; ca += r.cadute; lu = max(lu, r.t); if (!r.ok || A.length || q.m !== undefined) console.log(JSON.stringify(q), l.nome, r.ok ? 'ok' : 'NO', r.t.toFixed(0) + 's', 'colpi', r.colpi, 'cadute', r.cadute, 'ghiande', l.ghiande, 'via', r.i + '/' + r.n, r.dove); if (!r.ok) no++; }
  console.log(`\n${L.length} livelli, ${no} non finiti, senza 3 mappe ${map}; media ${(tt / L.length).toFixed(0)} s, massimo ${lu.toFixed(0)} s, colpi ${(c / L.length).toFixed(2)}, cadute ${(ca / L.length).toFixed(2)}`); process.exitCode = no ? 1 : 0;
}

// Milo e le Mille Avventure — scolpisce Milo: campi di distanza → maglia con ossa, colori e lunghezza del pelo. © Roberto Di Flumeri
// node tools/scolpisci.mjs   → AIForge/pwa/MiloMilleAvventure/figure/milo.bin
import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';
const OUT = path.join(path.dirname(fileURLToPath(import.meta.url)), '../../AIForge/pwa/MiloMilleAvventure/figure/milo.bin');
const { sin, cos, sqrt, abs, min, max, hypot, exp, floor, PI } = Math, cl = (x, a = 0, b = 1) => min(b, max(a, x)), sm = (a, b, x) => { x = cl((x - a) / (b - a)); return x * x * (3 - 2 * x); }, mix = (a, b, k) => a + (b - a) * k;
const hex = (h) => [1, 3, 5].map((i) => { const c = parseInt(h.slice(i, i + 2), 16) / 255; return c <= .04045 ? c / 12.92 : ((c + .055) / 1.055) ** 2.4; }), mc = (a, b, k) => a.map((x, i) => mix(x, b[i], cl(k)));

// ---------- ossa (posizione a riposo, in metri; Milo guarda verso +z) ----------
export const OSSA = [['bacino', -1, 0, .40, 0], ['petto', 0, 0, .53, 0], ['testa', 1, 0, .74, 0], ['orL', 2, .165, 1.11, -.02], ['orR', 2, -.165, 1.11, -.02],
  ['brL', 1, .125, .655, 0], ['avL', 5, .235, .54, .01], ['maL', 6, .325, .435, .03], ['brR', 1, -.125, .655, 0], ['avR', 8, -.235, .54, .01], ['maR', 9, -.325, .435, .03],
  ['cosL', 0, .085, .36, 0], ['gaL', 11, .1, .205, .02], ['piL', 12, .1, .07, -.01], ['cosR', 0, -.085, .36, 0], ['gaR', 14, -.1, .205, .02], ['piR', 15, -.1, .07, -.01],
  ['co1', 0, 0, .36, -.1], ['co2', 17, 0, .375, -.24], ['co3', 18, 0, .405, -.39], ['co4', 19, 0, .445, -.54], ['co5', 20, 0, .49, -.68]];
const I = Object.fromEntries(OSSA.map((o, i) => [o[0], i])), P = (n) => OSSA[I[n]].slice(2);

// ---------- forme ----------
const ell = (c, r) => (x, y, z) => { const a = (x - c[0]) / r[0], b = (y - c[1]) / r[1], d = (z - c[2]) / r[2], k0 = hypot(a, b, d), k1 = hypot(a / r[0], b / r[1], d / r[2]); return k0 < 1e-6 ? -min(...r) : k0 * (k0 - 1) / k1; };
const cono = (a, b, r1, r2) => { const d = [b[0] - a[0], b[1] - a[1], b[2] - a[2]], l = d[0] ** 2 + d[1] ** 2 + d[2] ** 2; return (x, y, z) => { const px = x - a[0], py = y - a[1], pz = z - a[2], t = cl((px * d[0] + py * d[1] + pz * d[2]) / l); return hypot(px - d[0] * t, py - d[1] * t, pz - d[2] * t) - mix(r1, r2, t); }; };
const smin = (a, b, k) => { const h = max(k - abs(a - b), 0) / k; return min(a, b) - h * h * k * .25; };
const nrm = (v) => { const l = hypot(...v); return v.map((x) => x / l); }, cr = (a, b) => [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]];
function orecchio(s) { // coppa triangolare, aperta in avanti
  const B = [s * .150, 1.085, -.015], U = nrm([s * .42, 1, -.03]), L = .345, F0 = nrm([s * .30, .05, 1]), V = nrm(cr(U, F0)), F = nrm(cr(V, U));
  const loc = (x, y, z) => { const q = [x - B[0], y - B[1], z - B[2]], d = (e) => q[0] * e[0] + q[1] * e[1] + q[2] * e[2]; return [d(U) / L, d(V), d(F)]; };
  const hw = (u) => .118 * (1 - cl(u) ** 1.45) ** .72 * (1 + .1 * sin(cl(u) * PI)) + .0005;
  return { loc, hw, f: (x, y, z) => { const [u, v, w] = loc(x, y, z); if (u < -.3 || u > 1.25 || abs(v) > .25) return max(.05, hypot(max(0, u - 1) * L, max(0, -u) * L, v) - .2); const h = hw(u), k = cl(abs(v) / h, 0, 1.3), w0 = .052 * k * k - .03 + .03 * u, th = .015 * (1 - .35 * cl(u)) + .012 * (1 - cl(u * 2.4)); return max((abs(v) - h) * .85, (abs(w - w0) - th) * .8, (-u - .12) * L, (u - .95) * L) - .004; } };
}
const OR = { L: orecchio(1), R: orecchio(-1) };
const coda = ['co1', 'co2', 'co3', 'co4', 'co5'].map(P).concat([[0, .565, -.855]]), rc = [.052, .098, .142, .152, .112, .012];
// [osso, funzione, raccordo]
const C = [];
const met = (o, f, k = .05) => C.push([I[o], f, k]);
met('bacino', ell([0, .405, .0], [.155, .135, .135]), .07); met('petto', ell([0, .545, .005], [.142, .15, .122]), .08); met('petto', ell([0, .665, 0], [.105, .08, .09]), .06); met('petto', ell([0, .57, .06], [.095, .12, .075]), .05);
for (const s of ['L', 'R']) { const k = s === 'L' ? 1 : -1, A = P('br' + s), B = P('av' + s), M = P('ma' + s), c = P('cos' + s), g = P('ga' + s), p = P('pi' + s);
  met('br' + s, cono(A, B, .064, .055), .05); met('av' + s, cono(B, M, .054, .05), .03); const mz = [M[0] + k * .03, M[1] - .035, M[2] + .005]; met('ma' + s, ell(mz, [.058, .056, .056]), .025); for (let i = 0; i < 4; i++) { const a = (i - 1.5) * .027; met('ma' + s, cono([mz[0] + k * .012, mz[1] - .012, mz[2] + a * .9], [mz[0] + k * .036, mz[1] - .036, mz[2] + a * 1.15], .022, .019), .008); } met('ma' + s, cono([mz[0] - k * .01, mz[1] - .01, mz[2] + .035], [mz[0] - k * .008, mz[1] - .034, mz[2] + .058], .02, .016), .01);
  met('cos' + s, cono(c, g, .1, .066), .06); met('ga' + s, cono(g, p, .064, .05), .03); met('pi' + s, ell([p[0] + k * .006, .05, p[2] + .035], [.064, .05, .09]), .03); for (let i = 0; i < 3; i++) met('pi' + s, ell([p[0] + k * .006 + (i - 1) * .037, .04, p[2] + .105 - abs(i - 1) * .012], [.026, .034, .036]), .012); }
for (let i = 0; i < 5; i++) met('co' + (i + 1), cono(coda[i], coda[i + 1], rc[i], rc[i + 1]), i ? .06 : .03);
// testa
met('testa', ell([0, .965, -.01], [.262, .228, .225]), .03); for (const k of [1, -1]) { met('testa', ell([k * .15, .872, .045], [.135, .105, .13]), .07); met('testa', cono([k * .21, .875, .01], [k * .318, .84, -.035], .075, .012), .06); met('testa', cono([k * .19, .835, .02], [k * .27, .775, -.02], .06, .012), .05); met('testa', ell([k * .045, .872, .262], [.062, .042, .058]), .035); met('testa', ell([k * .122, .872, .178], [.05, .042, .05]), .05); }
met('testa', ell([0, .885, .185], [.098, .078, .12]), .06); met('testa', ell([0, .792, .145], [.088, .05, .098]), .05); met('testa', cono([0, .94, .2], [0, .915, .29], .05, .036), .05); met('testa', cono([0, 1.19, .02], [.02, 1.235, .0], .045, .008), .05);
met('orL', OR.L.f, .035); met('orR', OR.R.f, .035);
const occhio = (k) => [k * .121, .978, .139], RO = .081;
// la bocca: sorriso aperto
const bocca = (x, y, z) => { const a = abs(x) / .104, u = .848 + 4.1 * x * x - .010 * exp(-((x / .018) ** 2)), l = .772 + .050 * a * a + .075 * a ** 4; return max((abs(x) - .104) * .8, (y - u) * .85, (l - y) * .8, .17 + .25 * a * a * .1 - z) * .9; };
function corpo(x, y, z) { let d = 9; for (const [, f, k] of C) { const v = f(x, y, z); if (v < d + k) d = d > 8 ? v : smin(d, v, k); } if (z > .1 && y > .7) { d = -smin(-d, bocca(x, y, z), .012); for (const k of [1, -1]) { const o = occhio(k); d = max(d, RO + .001 - hypot(x - o[0], y - o[1], (z - o[2]))); } } return d; }

const COL = { ar: hex('#ee7a17'), sc: hex('#cf5a0e'), cr: hex('#ffe6c0'), br: hex('#3d1a0c'), or: hex('#d9824a'), bo: hex('#5e1113'), cu: hex('#a04a26') };
function colore(x, y, z, n) { // colore lineare + lunghezza del pelo + 1 se coda
  const ax = abs(x); let c = COL.ar, p = .024, t = 0;
  if (z < -.13 && y < .8 || z < -.1 && y < .5) { // coda
    const k = cl((-z - .1) / .755), zig = .035 * sin(Math.atan2(y - .45, x) * 7) + .02 * sin(Math.atan2(y - .45, x) * 13 + 1); c = mc(COL.ar, COL.sc, .5 * sm(.5, 0, k)); c = mc(c, COL.cr, sm(.60, .68, k + zig)); return [c, mix(.022, .055, sm(0, .35, k)), 1]; }
  if (y > .70) { // testa
    for (const s of ['L', 'R']) { const [u, v, w] = OR[s].loc(x, y, z), h = OR[s].hw(u); if (u > .02 && u < 1.1 && abs(v) < .2 && y > 1.09) { const k = cl(abs(v) / h, 0, 1.3), w0 = .052 * k * k - .03 + .03 * u, den = w > w0 && k < .84 && u < .9 && u > .10 + .05 * sin(v * 90), bordo = max(sm(.55, .85, u), sm(.80, .97, k) * sm(.12, .4, u)); if (den) return [mc(COL.or, COL.cr, sm(.35, .8, k + .12 * sin(u * 40) - .5 * max(0, u - .55)) * .9), .02 * sm(0, .2, .9 - u) + .006, 0]; c = mc(COL.ar, COL.br, bordo); return [c, mix(.014, .005, sm(.3, .8, u)), 0]; } }
    if (bocca(x, y, z) < .0035 && z > .16) return [COL.bo, 0, 0];
    const lim = .925 + .32 * max(0, ax - .17) - .9 * max(0, .07 - ax) * sm(.33, .2, z), q = sm(.018, -.022, y - lim - .012 * sin(x * 60) * sm(.1, .2, ax)) * sm(.30, .245, ax + .1 * max(0, -z)) * sm(-.06, .03, z + (y < .8 ? .1 : 0));
    c = mc(c, COL.cr, q); c = mc(c, COL.sc, .35 * sm(1.0, 1.2, y)); for (const k of [1, -1]) { const o = occhio(k), d = hypot(x - o[0], y - o[1], z - o[2]); if (z > .1) c = mc(c, COL.br, sm(RO + .009, RO + .002, d) * .95); }
    p = mix(.014, .034, sm(.12, .27, ax + max(0, -z))); if (z > .2) p = mix(.0045, .012, cl((.3 - z) * 10)); for (const k of [1, -1]) { const o = occhio(k); p *= sm(RO - .002, RO + .04, hypot(x - o[0], y - o[1], z - o[2])); } p *= sm(.004, .05, bocca(x, y, z)) * .9 + .1; return [c, p, 0]; }
  const davanti = sm(.02, .07, z) * sm(.105, .06, ax + .01 * sin(y * 70)); if (ax < .2) c = mc(c, COL.cr, davanti * sm(.30, .36, y));
  if (ax > .18 && y > .33) { const k = sm(.22, .315, ax); c = mc(c, COL.br, k); p = mix(.02, .006, k); } else if (y < .3) { const k = sm(.24, .12, y); c = mc(c, COL.br, k); p = mix(.022, .006, k); }
  return [c, p, 0];
}
// ---------- dal campo alla maglia (reti di superficie) ----------
function maglia(f, lo, hi, h) {
  const n = lo.map((a, i) => Math.ceil((hi[i] - a) / h) + 1), [X, Y, Z] = n, g = new Float32Array(X * Y * Z), id = (i, j, k) => i + X * (j + Y * k); for (let k = 0; k < Z; k++) for (let j = 0; j < Y; j++) for (let i = 0; i < X; i++) g[id(i, j, k)] = f(lo[0] + i * h, lo[1] + j * h, lo[2] + k * h);
  const ce = new Int32Array(X * Y * Z).fill(-1), v = [], t = []; const E = [[0, 1], [2, 3], [4, 5], [6, 7], [0, 2], [1, 3], [4, 6], [5, 7], [0, 4], [1, 5], [2, 6], [3, 7]];
  for (let k = 0; k < Z - 1; k++) for (let j = 0; j < Y - 1; j++) for (let i = 0; i < X - 1; i++) { const q = []; let m = 0; for (let b = 0; b < 8; b++) { q[b] = g[id(i + (b & 1), j + (b >> 1 & 1), k + (b >> 2))]; if (q[b] < 0) m |= 1 << b; } if (!m || m === 255) continue; let x = 0, y = 0, z = 0, c = 0; for (const [a, b] of E) { if ((q[a] < 0) === (q[b] < 0)) continue; const s = q[a] / (q[a] - q[b]); x += mix(a & 1, b & 1, s); y += mix(a >> 1 & 1, b >> 1 & 1, s); z += mix(a >> 2, b >> 2, s); c++; } ce[id(i, j, k)] = v.length; v.push([lo[0] + (i + x / c) * h, lo[1] + (j + y / c) * h, lo[2] + (k + z / c) * h]); }
  const quad = (a, b, c, d, r) => { if (min(a, b, c, d) < 0) return; if (r) t.push(a, b, c, a, c, d); else t.push(a, c, b, a, d, c); };
  for (let k = 1; k < Z - 1; k++) for (let j = 1; j < Y - 1; j++) for (let i = 1; i < X - 1; i++) { const a = g[id(i, j, k)] < 0; if (a !== g[id(i + 1, j, k)] < 0) quad(ce[id(i, j - 1, k - 1)], ce[id(i, j, k - 1)], ce[id(i, j, k)], ce[id(i, j - 1, k)], a); if (a !== g[id(i, j + 1, k)] < 0) quad(ce[id(i - 1, j, k - 1)], ce[id(i - 1, j, k)], ce[id(i, j, k)], ce[id(i, j, k - 1)], a); if (a !== g[id(i, j, k + 1)] < 0) quad(ce[id(i - 1, j - 1, k)], ce[id(i, j - 1, k)], ce[id(i, j, k)], ce[id(i - 1, j, k)], a); }
  const e = h * .6, no = []; for (const p of v) { for (let r = 0; r < 2; r++) { const d = f(...p), q = [f(p[0] + e, p[1], p[2]) - f(p[0] - e, p[1], p[2]), f(p[0], p[1] + e, p[2]) - f(p[0], p[1] - e, p[2]), f(p[0], p[1], p[2] + e) - f(p[0], p[1], p[2] - e)], l = hypot(...q) || 1, s = cl(d * 2 * e / l, -h * .3, h * .3); if (!r) { p[0] -= q[0] / l * s; p[1] -= q[1] / l * s; p[2] -= q[2] / l * s; } else no.push(q.map((x) => x / l)); } }
  return { v, t, no };
}
const pesi = (x, y, z, pr = C, k = .016) => { const w = {}; let m = 9; const d = pr.map(([o, f]) => { const q = f(x, y, z); m = min(m, q); return [o, q]; }); for (const [o, q] of d) { const e = exp(-(q - m) / k); w[o] = max(w[o] || 0, e); } return quattro(w); };
const quattro = (w) => { const a = Object.entries(w).sort((p, q) => q[1] - p[1]).slice(0, 4), s = a.reduce((n, q) => n + q[1], 0); while (a.length < 4) a.push([0, 0]); return [a.map((q) => +q[0]), a.map((q) => q[1] / s)]; };
function parte(m, col, pes) { const n = m.v.length, o = { n, t: m.t.length, pos: new Float32Array(n * 3), nor: new Int8Array(n * 4), col: new Uint8Array(n * 4), pelo: new Uint8Array(n * 4), oss: new Uint8Array(n * 4), pes: new Uint8Array(n * 4), idx: new Uint16Array(m.t) }; if (n > 65535) throw Error('troppi vertici'); m.v.forEach((p, i) => { o.pos.set(p, i * 3); o.nor.set(m.no[i].map((x) => Math.round(x * 127)), i * 4); const [c, l, t] = col(...p, m.no[i]); o.col.set([...c.map((x) => Math.round(sqrt(cl(x)) * 255)), 255], i * 4); o.pelo.set([Math.round(cl(l / .06) * 255), t * 255, 0, 0], i * 4); const [b, w] = pes(...p); o.oss.set(b, i * 4); o.pes.set(w.map((x) => Math.round(x * 255)), i * 4); }); return o; }

// ---------- vesti: gilet di cuoio, sciarpa, zaino ----------
const busto = (x, y, z) => { let d = ell([0, .545, .005], [.142, .15, .122])(x, y, z); d = smin(d, ell([0, .665, 0], [.108, .08, .095])(x, y, z), .07); d = smin(d, ell([0, .57, .05], [.1, .12, .08])(x, y, z), .05); return smin(d, ell([0, .43, 0], [.15, .11, .13])(x, y, z), .06); };
const gilet = (x, y, z) => { const ax = abs(x), b = busto(x, y, z), ap = .052 + .05 * sm(.62, .45, y) + .03 * sm(.62, .7, y), fr = z > 0 ? (ap - ax) * .8 : -1, br = (.066 - hypot(y - .655, z * 1.05)) * (ax > .07 ? 1 : 0) - (ax > .07 ? 0 : 1); return max(abs(b - .016) - .0085, .455 - y, y - .72, fr, br) - .003; };
const SC = (x, y, z) => { const a = Math.atan2(x, z), cy = .735 - .045 * max(0, cos(a)) ** 1.5 - .006 * sin(a * 2), R = .122 + .022 * max(0, cos(a)) + .008 * abs(sin(a)); const r = hypot(x, z * 1.04) - R, yy = y - cy, pi = .007 * sin(a * 3 + yy * 95 + 1.5) + .004 * sin(a * 7 - yy * 120), d1 = hypot(r * .95, max(0, abs(yy) - .022)) - .038 - pi; const no = ell([-.10, .735, -.115], [.042, .038, .035])(x, y, z); return smin(d1, no, .025) * .8; };
const zainoF = (x, y, z) => { const q = (c, s, r) => { const a = abs(x - c[0]) - s[0] + r, b = abs(y - c[1]) - s[1] + r, d = abs(z - c[2]) - s[2] + r; return hypot(max(a, 0), max(b, 0), max(d, 0)) + min(max(a, b, d), 0) - r; }; const gon = .012 * cos((y - .55) * 9); let d = q([0, .56, -.195], [.108 + gon, .125, .07], .045); const fa = q([0, .645, -.205], [.118, .05, .085], .035), t1 = q([0, .505, -.27], [.066, .058, .03], .025), ta = q([.118, .51, -.19], [.03, .05, .045], .02), tb = q([-.118, .51, -.19], [.03, .05, .045], .02); d = min(d, fa, t1); d = min(d, ta, tb); return smin(d, cono([-.095, .712, -.19], [.095, .712, -.19], .04, .04)(x, y, z), .01); };
const cuoio = hex('#5a3019'), cu2 = hex('#8a4f26'), teal = hex('#0d8f86'), fodera = hex('#36563a'); const tipo = { v: 0 };
const vesti = [[gilet, [-.24, .42, -.2], [.24, .76, .22], .0108, (x, y, z) => [mc(cuoio, cu2, sm(.47, .458, y) + sm(.016, .0, abs(abs(x) - (.06 + .05 * sm(.62, .45, y)))) * (z > 0 ? .7 : 0)), 0, 0], () => [[1, 0, 0, 0], [1, 0, 0, 0]], 1],
  [SC, [-.24, .62, -.24], [.24, .83, .24], .0108, (x, y, z) => [teal, 0, .5], () => [[1, 2, 0, 0], [.75, .25, 0, 0]], 2],
  [zainoF, [-.19, .41, -.33], [.19, .78, -.1], .0108, (x, y, z) => { const ro = y > .69 && hypot(y - .712, z + .19) < .0435, bo = abs(y - .598) < .008 || abs(abs(x) - .06) < .009 && y > .58 && z < -.2; return [ro ? fodera : mc(cuoio, cu2, bo ? 1 : .25 + .2 * sin(x * 30) * sin(y * 26)), 0, 0]; }, () => [[1, 0, 0, 0], [1, 0, 0, 0]], 3]];
// ---------- scrittura ----------
const t0 = Date.now(), lo = [-.42, -.02, -.92], hi = [.42, 1.52, .36], parti = [];
// la testa più fitta del resto
const fit = (y) => 0; const base = maglia(corpo, lo, hi, .0112), rada = maglia(corpo, lo, hi, .0215);
parti.push(parte(base, colore, pesi), parte(rada, colore, pesi)); { const m = { v: [], t: [], no: [] }, cc = [], pp = []; for (const [f, a, b, h, c, p] of vesti) { const g = maglia(f, a, b, h), o = m.v.length; m.v.push(...g.v); m.no.push(...g.no); m.t.push(...g.t.map((i) => i + o)); g.v.forEach((q) => { cc.push(c(...q)); pp.push(p(...q)); }); } let i = 0, j = 0; parti.push(parte(m, () => cc[i++], () => pp[j++])); }
const te = { ossa: OSSA, occhi: [occhio(1), occhio(-1)], ro: RO, parti: [] }, pezzi = []; let of = 0; for (const p of parti) { const d = { n: p.n, t: p.t }; for (const k of ['pos', 'nor', 'col', 'pelo', 'oss', 'pes', 'idx']) { const b = Buffer.from(p[k].buffer, p[k].byteOffset, p[k].byteLength), r = (4 - b.length % 4) % 4; d[k] = of; pezzi.push(b, Buffer.alloc(r)); of += b.length + r; } te.parti.push(d); console.log(p.n, 'vertici', p.t / 3, 'triangoli'); }
let j = Buffer.from(JSON.stringify(te)); j = Buffer.concat([j, Buffer.alloc((4 - j.length % 4) % 4, 32)]); const u = Buffer.alloc(4); u.writeUInt32LE(j.length); fs.writeFileSync(OUT, Buffer.concat([u, j, ...pezzi])); console.log((fs.statSync(OUT).size / 1024 | 0) + ' KB in ' + (Date.now() - t0) / 1000 + ' s');

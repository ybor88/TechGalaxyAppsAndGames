// ScoutTable Game — quello che si indossa in gara oltre alla divisa: fasce, polsini, manicotti, ginocchiere, calzamaglia, fascia da capitano.
// © Roberto Di Flumeri
import { guscio, fascia } from '../avatar/capelli.js';

const hash = (s) => { let h = 11; for (const c of s) h = (h * 33 + c.charCodeAt(0)) >>> 0; return h; };
/** Sempre lo stesso equipaggiamento per lo stesso nome; circa due giocatori su tre portano qualcosa in più dei polsini. */
export function corredo(nome, sport, d, capitano, chiaro) {
  const h = hash(nome), q = (n, k) => (h >>> k) % n; if (sport === 'calcio') return { fascia: q(14, 3) === 0 ? '#f2f2f0' : '', capitano, polsoL: q(7, 6) === 0 ? '#f2f2f0' : '', sotto: q(9, 9) === 0 };
  const col = [d.bordo || d.testo, '#f2f2f0', '#15171c'][q(3, 2)], g = q(10, 5), m = q(10, 9); return { fascia: q(3, 13) === 0 ? col : '', polsoL: q(3, 16) < 2 ? col : '', bicipite: q(6, 19) === 0 ? col : '', ginL: g < 3 || g === 6, ginR: g > 1 && g < 5 || g === 6, calza: g === 8 ? 'l' : g === 9 ? 'r' : '', manica: m < 2 ? 'r' : m === 2 ? 'l' : '', gomito: m === 3 ? 'l' : m === 4 ? 'r' : '', col, scuro: chiaro ? '#f0f1f3' : '#17191f' };
}
/** Mette addosso i pezzi: gusci ricavati dal corpo, quindi seguono la gamba e il braccio senza staccarsi. */
export function equipaggia(T, fig, e) {
  const { B, rig, skel, root, libera, basket } = fig, P = rig.P0, mat = new Map(), sm = (a, b, x) => { const k = Math.max(0, Math.min(1, (x - a) / (b - a))); return k * k * (3 - 2 * k); };
  const pezzo = (n, f, off, col, div = 0) => { const k = 'gx_' + n; if (!B.plates.has(k)) B.plates.set(k, guscio(T, B, f, off, div)); let m = mat.get(col); if (!m) { m = new T.MeshStandardMaterial({ color: col, roughness: .74, side: T.DoubleSide }); libera.push(m); mat.set(col, m); } const h = new T.SkinnedMesh(B.plates.get(k), m); h.castShadow = false; h.receiveShadow = true; h.frustumCulled = false; root.add(h); h.bind(skel, new T.Matrix4()); return h; };
  const gy = P.calf_l.y, mano = Math.abs(P.hand_l.x), go = Math.abs(P.lowerarm_l.x), sp = Math.abs(P.upperarm_l.x), gam = (s, a, b) => (x, y) => Math.min(s * x - .012, y - a, b - y), bra = (s, a, b) => (x, y) => Math.min(s * x - a, b - s * x, y - 1.1);
  if (e.fascia && !root.children.some((c) => c.geometry === B.plates.get('fas'))) { const g = fascia(T, B, P.Head); B.plates.set('gx_fas', g); pezzo('fas', null, null, e.fascia); }
  if (e.polsoL) pezzo('polL', bra(1, mano - .055, mano - .004), () => .0075, e.polsoL);
  if (e.capitano) pezzo('cap', bra(1, sp + .1, sp + .155), () => .021, '#f4c81e');
  if (e.sotto) for (const s of [1, -1]) pezzo('man' + s, bra(s, sp + .11, mano - .02), () => .004, '#f2f2f0');
  if (!basket) return;
  if (e.bicipite) pezzo('bic', bra(-1, sp + .12, sp + .15), () => .006, e.bicipite);
  for (const [k, s] of [['l', 1], ['r', -1]]) {
    if (e[k === 'l' ? 'ginL' : 'ginR']) pezzo('gin' + k, gam(s, gy - .105, gy + .1), (p, v) => .005 + .011 * sm(0, .03, v) * sm(-.02, .05, p[2] - P['calf_' + k].z), e.scuro, 1);
    if (e.calza === k) pezzo('cal' + k, gam(s, .2, gy + .16), () => .0045, e.scuro);
    if (e.manica === k) pezzo('mbr' + k, bra(s, sp + .07, mano - .01), () => .0045, e.scuro);
    if (e.gomito === k) pezzo('gom' + k, bra(s, go - .075, go + .075), (p, v) => .004 + .006 * sm(0, .02, v), e.scuro);
  }
}

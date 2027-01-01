// ScoutTable Game — il migliore in campo: chi è, con quali numeri, e il suo momento in 3D a fine partita.
// © Roberto Di Flumeri
import { lerp, sm } from './vista.js';

/** Quanto ha inciso un giocatore, dalle sue statistiche della partita. */
export const valore = (sport, q) => (sport === 'calcio' ? q.gol * 3 + q.assist * 2 + q.parate * .7 + q.tiri * .1 - q.rosso * 3 : q.pti + q.rimb * 1.2 + q.assist * 1.5 + (q.rec + q.stop) * 2.5 - q.perse);
const conta = (n, uno, tanti) => (n ? [n, n === 1 ? uno : tanti] : null);
/** Le voci da mostrare: [numero, nome], al massimo quattro. */
export function voci(sport, q) {
  const l = sport === 'calcio' ? [conta(q.gol, 'gol', 'gol'), conta(q.assist, 'assist', 'assist'), conta(q.parate, 'parata', 'parate'), conta(q.tiri, 'tiro', 'tiri')] : [conta(q.pti, 'punto', 'punti'), conta(q.rimb, 'rimbalzo', 'rimbalzi'), conta(q.assist, 'assist', 'assist'), conta(q.rec, 'recupero', 'recuperi'), conta(q.stop, 'stoppata', 'stoppate')];
  return l.filter(Boolean).slice(0, 4);
}
/** L'MVP della partita: {s: squadra, i: giocatore, q: statistiche, voci}; a parità di numeri conta la squadra che ha vinto. */
export function mvpPartita(sim) {
  let m = null; for (const s of [0, 1]) for (const [i, q] of Object.entries(sim.perG[s])) { const v = valore(sim.sport, q) + (s === sim.vince ? (sim.sport === 'calcio' ? .5 : 4) : 0); if (!m || v > m.v) m = { v, s, i: +i, q }; }
  return m && m.v >= 1 ? { ...m, voci: voci(sim.sport, m.q) } : null;
}

/** Trofeo del migliore: stella dorata su base scura. */
function trofeo(T, env) {
  const g = new T.Group(), oro = new T.MeshStandardMaterial({ color: '#f3c14b', metalness: 1, roughness: .22, envMap: env, envMapIntensity: 1.5, emissive: '#b8791c', emissiveIntensity: .38 }), scuro = new T.MeshStandardMaterial({ color: '#15110d', roughness: .35, metalness: .3, envMap: env }); const metti = (geo, m, y) => { const q = new T.Mesh(geo, m); q.position.y = y; q.castShadow = true; g.add(q); return q; };
  metti(new T.CylinderGeometry(.062, .07, .06, 28), scuro, .03); metti(new T.CylinderGeometry(.064, .064, .008, 28), oro, .064); metti(new T.CylinderGeometry(.013, .024, .12, 16), oro, .125);
  const st = new T.Shape(); for (let i = 0; i < 10; i++) { const a = i * Math.PI / 5, r = i % 2 ? .046 : .108; st[i ? 'lineTo' : 'moveTo'](Math.sin(a) * r, Math.cos(a) * r); } metti(new T.ExtrudeGeometry(st, { depth: .022, bevelEnabled: true, bevelSize: .007, bevelThickness: .008, bevelSegments: 2 }), oro, .275).position.z = -.011; g.scale.setScalar(1.15); return g;
}
/** Copione: il migliore al centro con il trofeo, i compagni lo applaudono. Si salta con V.basta. */
export function* premiaMvp(V) {
  const T = V.T, m = mvpPartita(V.sim); if (!m) return; let G = V.chi(m.s, m.i); if (!G) { G = (V.riserve || []).find((x) => x.riserva.s === m.s && x.i === m.i); if (!G) return; const via = V.di(m.s).filter((x) => x.riga !== 'P').pop(); if (via) V.esce(via); V.entra(G); }
  const calcio = !V.basket, tin = V.divise[m.s], S = new T.Group(), Z = calcio ? 6 : 2.2, colori = [tin.maglia, tin.altro || tin.bordo || '#ffffff', '#f3c14b', '#ffffff'], mano = new T.Vector3(); V.basta = false; V.liberaTutti(); V.gen0 = null; V.reg.length = 0; V.fermi = true; V.pressa = false; V.lento = 1; V.coppaInScena = true; V.portatore = null; V.ui.porta(null); V.posa(0, calcio ? -30 : -7); V.palla.visible = false;
  const disco = new T.Mesh(new T.CylinderGeometry(1.05, 1.18, .16, 56), new T.MeshStandardMaterial({ color: '#141a2a', roughness: .4 })), anello = new T.Mesh(new T.TorusGeometry(1.06, .018, 8, 72).rotateX(Math.PI / 2), new T.MeshBasicMaterial({ color: new T.Color('#f3c14b').multiplyScalar(1.9) })); disco.position.set(0, .08, Z); disco.castShadow = disco.receiveShadow = true; anello.position.set(0, .162, Z); const C = trofeo(T, V.riflessi.texture); C.visible = false; S.add(disco, anello, C); V.scena.add(S);
  const ferma = (Q, x, z, y, posa) => { Q.metti(x, z, y); Q.fissa = Q.fermo = true; Q.guida = false; Q.gesto = Q.clip = null; Q.occhi = { x: 0, z: Z + 20 }; V.ordine(Q, x, z, 0, Q.occhi); Q.stile(posa); };
  ferma(G, 0, Z, 0, 'tiene'); G.pos.y = .16; const amici = V.di(m.s).filter((x) => x !== G); amici.forEach((Q, k) => { const l = k % 2 ? 1 : -1, r = k >> 1; ferma(Q, l * (1.75 + r * .82), Z - .75 - r * .62, -l * .45, 'applaude'); Q.occhi = { x: 0, z: Z }; Q.ord.guarda = Q.occhi; }); V.di(1 - m.s).forEach((Q, k) => { ferma(Q, (k % 2 ? 1 : -1) * (7 + (k >> 1) * 1.3), Z - 7 - (k % 3), 0, k % 3 ? 'fianchi' : 'applaude'); });
  const t0 = V.t, tt = () => V.t - t0; let su = false; V.taglioCam = true; V.campo.F.esulta(m.s, .9); V.suona('fanfara'); V.ui.mvp(m);
  V.vista = (P, M) => { const t = tt(), k = sm(t / 6), a = lerp(-.42, .3, k), r = lerp(3.5, 4.5, k); P.set(Math.sin(a) * r, lerp(1.35, 1.72, k), Z + Math.cos(a) * r); M.set(-.62, 1.42, Z); return { fov: 34, k: 7 }; };
  while (tt() < 7.5 && !V.basta) {
    const t = tt(); if (t > 1.7 && !su) { su = true; G.stile('coppa'); V.suona('boato', .9); V.campo.F.esulta(m.s, 1.2); for (const l of [-1, 1]) V.part.getta(70, l * 2.3, .3, Z - .4, { colori, lato: .06, su: 6.4, apre: 1.5, vx: -l * .9, tipo: 2, vita: 4.5, raggio: .3 }); for (const Q of amici) if (Q.seme < .5) Q.fai('pugno', { v: .95 }); }
    G.manoDi('m', mano); C.visible = t > .2; C.position.set(mano.x, mano.y - (su ? .02 : .07), mano.z + (su ? 0 : .04)); C.rotation.y = Math.sin(t * 1.4) * .35; yield;
  }
  V.ui.mvp(null); V.vista = null; V.palla.visible = true; V.coppaInScena = false; G.pos.y = 0; S.removeFromParent(); S.traverse((x) => { if (x.isMesh) { x.geometry.dispose(); x.material.dispose(); } }); for (const Q of V.g) { Q.fissa = Q.fermo = false; Q.occhi = null; Q.stile(null); } V.liberaTutti(); V.basta = false; V.taglioCam = true;
}

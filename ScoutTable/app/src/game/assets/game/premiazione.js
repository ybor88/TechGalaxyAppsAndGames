// ScoutTable Game — la premiazione del torneo: pedana, coppa alzata dal capitano, coriandoli e compagni in festa.
// © Roberto Di Flumeri
import { lerp, sm } from './vista.js';
const TAU = Math.PI * 2;

/** Coppa originale, disegnata per il gioco: base scura, stelo, calice e due manici. */
export function coppa(T) {
  const g = new T.Group(), oro = new T.MeshStandardMaterial({ color: '#f3c14b', metalness: 1, roughness: .2, envMapIntensity: 1.4, emissive: '#b8791c', emissiveIntensity: .38 }), scuro = new T.MeshStandardMaterial({ color: '#17120d', roughness: .35, metalness: .3 });
  const giro = (p, m) => { const q = new T.Mesh(new T.LatheGeometry(p.map(([x, y]) => new T.Vector2(x, y)), 40), m); q.castShadow = true; g.add(q); return q; };
  giro([[0, 0], [.092, 0], [.092, .03], [.08, .035], [.08, .075], [.07, .08], [0, .08]], scuro); giro([[.083, .045], [.0835, .065]], oro);
  giro([[0, .08], [.055, .082], [.03, .1], [.017, .125], [.024, .15], [.015, .17], [.02, .19], [.06, .22], [.095, .28], [.112, .35], [.108, .41], [.118, .43], [.112, .432], [.1, .41], [.102, .35], [.085, .29], [.04, .24], [0, .235]], oro);
  for (const s of [-1, 1]) { const c = new T.CatmullRomCurve3([[.1, .39], [.165, .41], [.175, .34], [.13, .28], [.07, .245]].map(([x, y]) => new T.Vector3(x * s, y, 0))), m = new T.Mesh(new T.TubeGeometry(c, 24, .0085, 8), oro); m.castShadow = true; g.add(m); }
  const st = new T.Shape(); for (let i = 0; i < 10; i++) { const a = i * Math.PI / 5, r = i % 2 ? .014 : .034; st[i ? 'lineTo' : 'moveTo'](Math.sin(a) * r, Math.cos(a) * r); } const m = new T.Mesh(new T.ExtrudeGeometry(st, { depth: .006, bevelEnabled: false }), oro); m.position.set(0, .345, .108); g.add(m);
  g.scale.setScalar(1.25); return g;
}
function coriandoli(T, colori, centro, n = 900) {
  const G = new T.InstancedBufferGeometry(); G.setAttribute('position', new T.Float32BufferAttribute([-.5, -.5, 0, .5, -.5, 0, .5, .5, 0, -.5, .5, 0], 3)); G.setIndex([0, 1, 2, 0, 2, 3]); const o = new Float32Array(n * 4), c = new Float32Array(n * 3), k = new T.Color(); for (let i = 0; i < n; i++) { o.set([Math.random(), Math.random(), Math.random(), Math.random()], i * 4); k.set(colori[i % colori.length]).toArray(c, i * 3); } G.setAttribute('s', new T.InstancedBufferAttribute(o, 4)); G.setAttribute('c', new T.InstancedBufferAttribute(c, 3)); G.instanceCount = n;
  const U = { t: { value: 0 }, p: { value: new T.Vector3(...centro) } }, M = new T.ShaderMaterial({ side: T.DoubleSide, uniforms: U, vertexShader: `attribute vec4 s; attribute vec3 c; uniform float t; uniform vec3 p; varying vec3 vC; varying float vL; void main(){ float r = s.x * 6.283, tt = max(0., t - s.w * 2.5), e = 1. - exp(-tt * 1.7); float lato = s.y < .5 ? -1. : 1.; vec3 q = p + vec3(lato * 4.6, .3, .6) + vec3(-lato * (1.2 + s.z * 5.) , 0., (s.x - .5) * 6.) * e; float su = (3.2 + s.y * 4.2) * e, giu = .95 * tt * (.7 + s.z * .6); q.y += su - max(0., giu - .4); q.x += sin(tt * 2. + r) * .22; q.y = max(q.y, .02 + s.x * .01);
    float a = tt * (3. + s.x * 6.) + r, b = tt * (2. + s.z * 5.); vec3 v = position * vec3(.075, .05, 1.); if (q.y < .05) { v = vec3(v.x, 0., v.y); } else { v = vec3(v.x * cos(b), v.y * cos(a), v.x * sin(b) + v.y * sin(a)); } vL = q.y < .05 ? .8 : .62 + .38 * abs(cos(a) * cos(b)); vC = c; if (tt <= 0.) v *= 0.; gl_Position = projectionMatrix * modelViewMatrix * vec4(q + v, 1.); }`, fragmentShader: 'varying vec3 vC; varying float vL; void main(){ gl_FragColor = vec4(vC * vL, 1.);\n#include <colorspace_fragment>\n}' });
  const m = new T.Mesh(G, M); m.frustumCulled = false; return { m, U };
}

/** Copione della premiazione; o: {titolo, nome}. Si può saltare con V.basta. */
export function* premia(V, o) {
  const T = V.T, v = V.sim.vince; if (v < 0) return; V.coppaInScena = true; const calcio = !V.basket, tin = V.divise[v], S = new T.Group(), ALT = .42; V.liberaTutti(); V.gen0 = null; V.reg.length = 0; V.fermi = true; V.pressa = false; V.lento = 1;
  const ped = new T.Mesh(new T.BoxGeometry(8.4, ALT, 3.4), new T.MeshStandardMaterial({ color: '#141a2a', roughness: .45 })); ped.position.set(0, ALT / 2, 0); ped.castShadow = ped.receiveShadow = true; S.add(ped);
  const tela = document.createElement('canvas'); tela.width = 1024; tela.height = 52; const x = tela.getContext('2d'); x.fillStyle = tin.maglia; x.fillRect(0, 0, 1024, 52); x.fillStyle = '#f3c14b'; x.fillRect(0, 0, 1024, 4); x.fillRect(0, 48, 1024, 4); x.font = '400 34px Anton'; x.textAlign = 'center'; x.textBaseline = 'middle'; const n = parseInt(tin.maglia.slice(1), 16); x.fillStyle = (n >> 16) * .3 + ((n >> 8) & 255) * .59 + (n & 255) * .11 > 150 ? '#101522' : '#ffffff'; x.fillText(`${o.titolo} · CAMPIONI`.toUpperCase(), 512, 28, 960); const tx = new T.CanvasTexture(tela); tx.colorSpace = T.SRGBColorSpace; const fr = new T.Mesh(new T.PlaneGeometry(8.4, ALT), new T.MeshBasicMaterial({ map: tx, toneMapped: false })); fr.position.set(0, ALT / 2, 1.702); S.add(fr);
  const C = coppa(T), plinto = new T.Mesh(new T.CylinderGeometry(.24, .28, .95, 28), new T.MeshStandardMaterial({ color: '#e9edf5', roughness: .4 })); plinto.position.set(0, ALT + .475, 1.05); plinto.castShadow = true; C.traverse((m) => { if (m.isMesh) m.material.envMap = V.riflessi.texture; }); C.position.set(0, ALT + .95, 1.05); S.add(plinto, C); const K = coriandoli(T, [tin.maglia, tin.altro || tin.bordo || '#ffffff', '#f3c14b', '#ffffff'], [0, 0, 1]); S.add(K.m); V.scena.add(S);
  // i campioni sulla pedana, gli altri di lato che applaudono
  const L = V.di(v).slice().sort((a, b) => (b.riga === 'C') - (a.riga === 'C') || a.posto - b.posto), cap = L[0], mano = new T.Vector3(); L.forEach((G, i) => { let px = 0, pz = .35; if (i) { const k = i - 1, fila = k < 4 ? 0 : 1, m = fila ? L.length - 5 : Math.min(4, L.length - 1), j = fila ? k - 4 : k; px = fila ? (j - (m - 1) / 2) * 1.05 : [-1, 1, -2, 2][j] * 1.02; pz = fila ? -1.05 : .1; } G.metti(px, pz, 0); G.pos.y = ALT; G.fissa = true; G.fermo = true; G.occhi = { x: px * .4, z: 30 }; V.ordine(G, px, pz, 0, G.occhi); G.stile(i ? 'applaude' : null); });
  V.di(1 - v).forEach((G, i) => { G.metti(-6.4 - (i % 3) * .9, 2.6 - (i / 3 | 0) * 1.3, 1.2); G.fissa = true; G.occhi = { x: 0, z: 0 }; V.ordine(G, G.pos.x, G.pos.z, 0, G.occhi); G.stile('applaude'); }); V.posa(0, calcio ? -30 : -7); V.palla.visible = false; V.portatore = null; V.ui.porta(null); V.ui.taglio(); V.taglioCam = true;
  const t0 = V.t, tt = () => V.t - t0; let alzata = false, presa = false; V.basta = false; V.campo.F.esulta(v, .8);
  V.vista = (P, M) => { const t = tt(); if (t < 3) { const k = sm(t / 3); P.set(lerp(1.7, .5, k), lerp(1.75, 2.05, k), lerp(4.1, 6.4, k)); M.set(0, 1.62, .4); return { fov: 32, k: 8 }; } const a = Math.sin((t - 3) * .22) * .62; P.set(Math.sin(a) * 9.6, 1.9 + sm((t - 3) / 6) * 1.6, 1 + Math.cos(a) * 9.6); M.set(0, 2, 0); return { fov: 33, k: 2.2 }; };
  V.ui.cerimonia(o, false);
  while (tt() < 15 && !V.basta) {
    const t = tt(); if (t > 1.4 && !presa) { presa = true; cap.stile('tiene'); V.suona('boato', .5); } if (t > 3.1 && !alzata) { alzata = true; cap.stile('coppa'); V.suona('gol'); V.suona('fanfara'); V.campo.F.esulta(v, 1.4); V.ui.cerimonia(o, true); for (const G of L) if (G !== cap) G.stile(G.seme < .6 ? 'gioia' : 'alza'); cap.fai('pugno', { v: .9 }); }
    if (alzata) { K.U.t.value = t - 3.1; for (const G of L) if (G !== cap && !G.gesto && Math.random() < V.dt * .55) G.fai('pugno', { v: .9 + Math.random() * .25 }); }
    if (presa) { const k = sm((t - 1.4) / .5); cap.manoDi('m', mano); const y = mano.y - (alzata ? .1 : .16); C.position.set(lerp(0, mano.x, k), lerp(ALT + .95, y, k), lerp(1.05, mano.z + (alzata ? 0 : .12), k)); C.rotation.y = alzata ? Math.sin(t * 1.5) * .25 : 0; plinto.position.y = lerp(ALT + .475, -.6, sm((t - 1.9) / .8)); }
    yield;
  }
  V.palla.visible = true; V.vista = null; V.ui.cerimonia(null, false);
}

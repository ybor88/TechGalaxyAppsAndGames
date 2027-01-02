// ScoutTable Game — la stessa partita con meno lavoro per il processore: una sola sagoma per ombra e riflesso di ogni giocatore.
// © Roberto Di Flumeri
import { alleggerisci, proteggi } from './giocatore.js';
let materiale = null;
/** Fonde i pezzi della figura in una sola maglia leggera con i colori dei vertici: si vede solo allo specchio e nelle ombre. */
export function sagoma(T, G, divisa) {
  if (G.sagoma || !G.f) return; const pezzi = []; G.f.root.traverse((m) => { if (m.isSkinnedMesh) pezzi.push(m); }); if (!pezzi.length) return; const sk = pezzi[0].skeleton, om = [], col = new T.Color(), v = new T.Vector3(), P = [], N = [], C = [], SI = [], SW = [], I = []; let base = 0; const d = divisa || { maglia: '#8890a0' };
  const corpo = pezzi.reduce((a, b) => (b.geometry.attributes.position.count > a.geometry.attributes.position.count ? b : a));
  for (const m of pezzi) {
    if (m.skeleton !== sk || /Eye|brow/i.test(m.name)) continue; if (m.castShadow || m.name === 'Cloth') om.push(m); else continue;
    const g = alleggerisci(T, m === corpo || m.name === 'Cloth' ? .05 : .04)(m.geometry), p = g.attributes.position, n = g.attributes.normal, si = g.attributes.skinIndex, sw = g.attributes.skinWeight, panno = m.name === 'Cloth', pelle = m === corpo, B = m.bindMatrix;
    for (let i = 0; i < p.count; i++) { v.set(p.getX(i), p.getY(i), p.getZ(i)).applyMatrix4(B); P.push(v.x, v.y, v.z); N.push(n ? n.getX(i) : 0, n ? n.getY(i) : 1, n ? n.getZ(i) : 0); const y = v.y; if (panno || pelle && y > 1.02 && y < 1.42 && Math.abs(v.x) < .24) col.set(y > 1.0 ? d.maglia : d.pantaloni || d.maglia); else if (pelle) col.set('#a8765a'); else col.copy(m.material.color || col.set('#333333')); C.push(col.r, col.g, col.b); for (let k = 0; k < 4; k++) { SI.push(si.getComponent(i, k)); SW.push(sw.getComponent(i, k)); } }
    const ix = g.index; for (let i = 0; i < ix.count; i++) I.push(ix.getX(i) + base); base += p.count;
  }
  if (!base) return; const g = new T.BufferGeometry(); g.setAttribute('position', new T.Float32BufferAttribute(P, 3)); g.setAttribute('normal', new T.Float32BufferAttribute(N, 3)); g.setAttribute('color', new T.Float32BufferAttribute(C, 3)); g.setAttribute('skinIndex', new T.Uint16BufferAttribute(SI, 4)); g.setAttribute('skinWeight', new T.Float32BufferAttribute(SW, 4)); g.setIndex(I);
  materiale ??= new T.MeshLambertMaterial({ vertexColors: true }); const s = new T.SkinnedMesh(g, materiale); s.name = 'sagoma'; s.bind(sk, new T.Matrix4()); s.frustumCulled = false; s.castShadow = true; s.layers.set(1); s.layers.enable(2); G.f.root.add(s); for (const m of om) m.castShadow = false; G.g.traverse((m) => { if (m !== s && m.isMesh) m.layers.disable(1); }); G.sagoma = s; G.f.libera && G.f.libera.push(g);
}
/** Scarpe, sopracciglia, guanti e polsini diventano un pezzo solo, con il colore scritto nei vertici. */
export function fondi(T, G) {
  if (G.fuso || !G.f) return; G.fuso = true; const L = [], P = [], N = [], C = [], SI = [], SW = [], I = [], v = new T.Vector3(), q = new T.Matrix3(); let base = 0, sk = null; G.f.root.traverse((m) => { if (!m.isSkinnedMesh || m.name === 'sagoma') return; if (m.name === 'Eyes') { G.occhi3d = m; return; } const a = m.material; if (a.isMeshStandardMaterial && !a.map && !a.normalMap && !a.transparent && !m.isInstancedMesh && m.name !== 'Cloth' && !/capelli/.test(a.customProgramCacheKey())) L.push(m); }); if (L.length < 2) return;
  for (const m of L) { sk ??= m.skeleton; if (m.skeleton !== sk) return; }
  for (const m of L) { const g = m.geometry, p = g.attributes.position, n = g.attributes.normal, si = g.attributes.skinIndex, sw = g.attributes.skinWeight, c = m.name === 'Boots' ? g.attributes.color : null, k = m.material.color; q.getNormalMatrix(m.bindMatrix); for (let i = 0; i < p.count; i++) { v.set(p.getX(i), p.getY(i), p.getZ(i)).applyMatrix4(m.bindMatrix); P.push(v.x, v.y, v.z); v.set(n.getX(i), n.getY(i), n.getZ(i)).applyMatrix3(q).normalize(); N.push(v.x, v.y, v.z); const r = c ? c.getX(i) : 1; C.push(.9 + (k.r - .9) * r, .9 + (k.g - .9) * r, .9 + (k.b - .9) * r); for (let j = 0; j < 4; j++) { SI.push(si.getComponent(i, j)); SW.push(sw.getComponent(i, j)); } } const ix = g.index; if (ix) for (let i = 0; i < ix.count; i++) I.push(ix.getX(i) + base); else for (let i = 0; i < p.count; i++) I.push(i + base); base += p.count; }
  const g = new T.BufferGeometry(); g.setAttribute('position', new T.Float32BufferAttribute(P, 3)); g.setAttribute('normal', new T.Float32BufferAttribute(N, 3)); g.setAttribute('color', new T.Float32BufferAttribute(C, 3)); g.setAttribute('skinIndex', new T.Uint16BufferAttribute(SI, 4)); g.setAttribute('skinWeight', new T.Float32BufferAttribute(SW, 4)); g.setIndex(I);
  const mt = new T.MeshStandardMaterial({ vertexColors: true, roughness: .62, side: T.DoubleSide }); proteggi(mt); const s = new T.SkinnedMesh(g, mt); s.name = 'pezzi'; s.bind(sk, new T.Matrix4()); s.frustumCulled = false; s.receiveShadow = true; G.f.root.add(s); for (const m of L) m.removeFromParent(); G.f.libera && G.f.libera.push(g, mt);
}
/** Durante il disegno delle ombre la telecamera vede anche il livello 2, quello delle sagome. */
export function ombreLeggere(R) { const s = R.shadowMap; if (s.leggera) return; s.leggera = true; const f = s.render; s.render = function (l, S, c) { c.layers.enable(2); f.call(this, l, S, c); c.layers.disable(2); }; }
